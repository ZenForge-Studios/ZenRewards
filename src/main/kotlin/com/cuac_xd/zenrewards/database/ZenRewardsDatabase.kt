package com.cuac_xd.zenrewards.database

import com.cuac_xd.zencore.api.ZenCoreAPI
import com.cuac_xd.zencore.database.ZenDatabaseEngine
import com.cuac_xd.zenrewards.model.DailyGiftsState
import com.cuac_xd.zenrewards.model.PendingReward
import com.cuac_xd.zenrewards.model.PlayerData
import org.bukkit.configuration.file.FileConfiguration
import org.bukkit.plugin.Plugin
import java.io.File
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.logging.Level

class ZenRewardsDatabase(
    private val plugin: Plugin,
    config: FileConfiguration
) {
    val engine: ZenDatabaseEngine
    val typeStr: String = config.getString("database.type", "sqlite")?.lowercase() ?: "sqlite"

    init {
        val dbType = if (typeStr == "mysql") {
            ZenDatabaseEngine.DatabaseType.MYSQL
        } else {
            ZenDatabaseEngine.DatabaseType.SQLITE
        }

        val sqliteFile = File(plugin.dataFolder, "database.db")
        val host = config.getString("database.mysql.host", "localhost") ?: "localhost"
        val port = config.getInt("database.mysql.port", 3306)
        val dbName = config.getString("database.mysql.database", "zenrewards") ?: "zenrewards"
        val user = config.getString("database.mysql.username", "root") ?: "root"
        val pass = config.getString("database.mysql.password", "") ?: ""

        engine = ZenCoreAPI.createDatabase(
            type = dbType,
            sqliteFile = sqliteFile,
            host = host,
            port = port,
            database = dbName,
            user = user,
            pass = pass
        )
    }

    fun connect() {
        engine.connect()
        applyMigrations()
        plugin.logger.info("Connected to database ($typeStr) successfully via ZenCore.")
    }

    private fun applyMigrations() {
        val migrations = arrayOf(
            // 1. Players
            """
            CREATE TABLE IF NOT EXISTS zenrewards_players (
                uuid VARCHAR(36) PRIMARY KEY,
                connection_streak INT NOT NULL DEFAULT 1,
                last_streak_claimed INT NOT NULL DEFAULT 0,
                last_login BIGINT NOT NULL DEFAULT 0,
                total_playtime BIGINT NOT NULL DEFAULT 0,
                notifications INT NOT NULL DEFAULT 1,
                auto_claim INT NOT NULL DEFAULT 0
            );
            """.trimIndent(),

            // 2. Cooldowns
            """
            CREATE TABLE IF NOT EXISTS zenrewards_cooldowns (
                uuid VARCHAR(36) NOT NULL,
                reward_id VARCHAR(64) NOT NULL,
                expire_at BIGINT NOT NULL,
                PRIMARY KEY (uuid, reward_id)
            );
            """.trimIndent(),

            // 3. Referrals
            """
            CREATE TABLE IF NOT EXISTS zenrewards_referrals (
                uuid VARCHAR(36) PRIMARY KEY,
                referrer_uuid VARCHAR(36) NOT NULL
            );
            """.trimIndent(),
            """
            CREATE INDEX IF NOT EXISTS idx_zr_ref_referrer ON zenrewards_referrals(referrer_uuid);
            """.trimIndent(),

            // 4. Referral Codes
            """
            CREATE TABLE IF NOT EXISTS zenrewards_codes (
                uuid VARCHAR(36) PRIMARY KEY,
                code VARCHAR(32) NOT NULL UNIQUE
            );
            """.trimIndent(),
            """
            CREATE INDEX IF NOT EXISTS idx_zr_codes_code ON zenrewards_codes(code);
            """.trimIndent(),

            // 5. Pending Rewards
            """
            CREATE TABLE IF NOT EXISTS zenrewards_pending_rewards (
                id VARCHAR(36) PRIMARY KEY,
                uuid VARCHAR(36) NOT NULL,
                title VARCHAR(128) NOT NULL,
                command TEXT NOT NULL,
                created_at BIGINT NOT NULL
            );
            """.trimIndent(),
            """
            CREATE INDEX IF NOT EXISTS idx_zr_pending_uuid ON zenrewards_pending_rewards(uuid);
            """.trimIndent(),

            // 6. Calendar Claims
            """
            CREATE TABLE IF NOT EXISTS zenrewards_calendar_claims (
                uuid VARCHAR(36) NOT NULL,
                calendar_id VARCHAR(64) NOT NULL,
                day INT NOT NULL,
                claimed_at BIGINT NOT NULL,
                PRIMARY KEY (uuid, calendar_id, day)
            );
            """.trimIndent(),

            // 7. Daily Gifts State
            """
            CREATE TABLE IF NOT EXISTS zenrewards_daily_gifts (
                uuid VARCHAR(36) PRIMARY KEY,
                gifts_claimed INT NOT NULL DEFAULT 0,
                last_claim_time BIGINT NOT NULL DEFAULT 0,
                cycle_start_time BIGINT NOT NULL DEFAULT 0
            );
            """.trimIndent()
        )

        try {
            engine.applyMigrations(*migrations)
            plugin.logger.info("Database migrations applied successfully.")
        } catch (e: Exception) {
            plugin.logger.log(Level.SEVERE, "Failed to apply database migrations", e)
        }
    }

    // ==========================================
    // PLAYER DATA
    // ==========================================

    fun loadPlayerData(uuid: UUID): CompletableFuture<PlayerData?> {
        val sql = "SELECT * FROM zenrewards_players WHERE uuid = ?;"
        return engine.querySingleAsync(sql, uuid.toString()) { rs ->
            PlayerData(
                uuid = uuid,
                connectionStreak = rs.getInt("connection_streak"),
                lastStreakClaimedDay = rs.getInt("last_streak_claimed"),
                lastLogin = rs.getLong("last_login"),
                accumulatedPlaytime = rs.getLong("total_playtime"),
                sessionJoinTime = System.currentTimeMillis(),
                isNotificationsEnabled = rs.getInt("notifications") == 1,
                isAutoClaimEnabled = rs.getInt("auto_claim") == 1
            )
        }.thenCompose { data ->
            if (data == null) {
                CompletableFuture.completedFuture(null)
            } else {
                loadCooldowns(uuid).thenApply { cds ->
                    data.rewardCooldowns.putAll(cds)
                    data
                }
            }
        }
    }

    fun savePlayerData(data: PlayerData): CompletableFuture<Unit> {
        val sql = if (typeStr == "mysql") {
            """
            INSERT INTO zenrewards_players (uuid, connection_streak, last_streak_claimed, last_login, total_playtime, notifications, auto_claim)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                connection_streak = VALUES(connection_streak),
                last_streak_claimed = VALUES(last_streak_claimed),
                last_login = VALUES(last_login),
                total_playtime = VALUES(total_playtime),
                notifications = VALUES(notifications),
                auto_claim = VALUES(auto_claim);
            """.trimIndent()
        } else {
            """
            INSERT OR REPLACE INTO zenrewards_players (uuid, connection_streak, last_streak_claimed, last_login, total_playtime, notifications, auto_claim)
            VALUES (?, ?, ?, ?, ?, ?, ?);
            """.trimIndent()
        }

        return engine.executeAsync(
            sql,
            data.uuid.toString(),
            data.connectionStreak,
            data.lastStreakClaimedDay,
            data.lastLogin,
            data.getTotalPlaytime(),
            if (data.isNotificationsEnabled) 1 else 0,
            if (data.isAutoClaimEnabled) 1 else 0
        ).thenCompose {
            saveAllCooldowns(data.uuid, data.rewardCooldowns)
        }
    }

    private fun loadCooldowns(uuid: UUID): CompletableFuture<Map<String, Long>> {
        val sql = "SELECT reward_id, expire_at FROM zenrewards_cooldowns WHERE uuid = ?;"
        return engine.queryAsync(sql, uuid.toString()) { rs ->
            rs.getString("reward_id").lowercase() to rs.getLong("expire_at")
        }.thenApply { list -> list.toMap() }
    }

    fun saveCooldown(uuid: UUID, rewardId: String, expireAt: Long): CompletableFuture<Unit> {
        val sql = if (typeStr == "mysql") {
            """
            INSERT INTO zenrewards_cooldowns (uuid, reward_id, expire_at)
            VALUES (?, ?, ?)
            ON DUPLICATE KEY UPDATE expire_at = VALUES(expire_at);
            """.trimIndent()
        } else {
            "INSERT OR REPLACE INTO zenrewards_cooldowns (uuid, reward_id, expire_at) VALUES (?, ?, ?);"
        }
        return engine.executeAsync(sql, uuid.toString(), rewardId, expireAt).thenApply { }
    }

    fun clearCooldown(uuid: UUID, rewardId: String): CompletableFuture<Unit> {
        val sql = "DELETE FROM zenrewards_cooldowns WHERE uuid = ? AND reward_id = ?;"
        return engine.executeAsync(sql, uuid.toString(), rewardId).thenApply { }
    }

    fun clearAllCooldowns(uuid: UUID): CompletableFuture<Unit> {
        val sql = "DELETE FROM zenrewards_cooldowns WHERE uuid = ?;"
        return engine.executeAsync(sql, uuid.toString()).thenApply { }
    }

    private fun saveAllCooldowns(uuid: UUID, cooldowns: Map<String, Long>): CompletableFuture<Unit> {
        if (cooldowns.isEmpty()) return CompletableFuture.completedFuture(Unit)
        return engine.withTransactionAsync { conn ->
            val insertSql = if (typeStr == "mysql") {
                "INSERT INTO zenrewards_cooldowns (uuid, reward_id, expire_at) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE expire_at = VALUES(expire_at);"
            } else {
                "INSERT OR REPLACE INTO zenrewards_cooldowns (uuid, reward_id, expire_at) VALUES (?, ?, ?);"
            }
            conn.prepareStatement(insertSql).use { ps ->
                for ((id, expire) in cooldowns) {
                    ps.setString(1, uuid.toString())
                    ps.setString(2, id)
                    ps.setLong(3, expire)
                    ps.addBatch()
                }
                ps.executeBatch()
            }
        }
    }

    // ==========================================
    // PENDING REWARDS (ZERO DUPE ARCHITECTURE)
    // ==========================================

    fun getPendingRewards(uuid: UUID): CompletableFuture<List<PendingReward>> {
        val sql = "SELECT * FROM zenrewards_pending_rewards WHERE uuid = ? ORDER BY created_at ASC;"
        return engine.queryAsync(sql, uuid.toString()) { rs ->
            PendingReward(
                id = rs.getString("id"),
                uuid = uuid,
                title = rs.getString("title"),
                command = rs.getString("command"),
                createdAt = rs.getLong("created_at")
            )
        }
    }

    fun addPendingReward(uuid: UUID, title: String, command: String): CompletableFuture<String> {
        val id = UUID.randomUUID().toString()
        val sql = "INSERT INTO zenrewards_pending_rewards (id, uuid, title, command, created_at) VALUES (?, ?, ?, ?, ?);"
        return engine.executeAsync(sql, id, uuid.toString(), title, command, System.currentTimeMillis()).thenApply { id }
    }

    /**
     * Borrado atómico: retorna true solo si eliminó la fila exactamente una vez en la base de datos.
     * Esto impide al 100% que clics concurrentes ejecuten el comando múltiples veces.
     */
    fun removePendingRewardAtomic(id: String): CompletableFuture<Boolean> {
        val sql = "DELETE FROM zenrewards_pending_rewards WHERE id = ?;"
        return engine.executeAsync(sql, id).thenApply { affected -> affected > 0 }
    }

    // ==========================================
    // CALENDARS
    // ==========================================

    fun hasClaimedCalendarDay(uuid: UUID, calendarId: String, day: Int): CompletableFuture<Boolean> {
        val sql = "SELECT 1 FROM zenrewards_calendar_claims WHERE uuid = ? AND calendar_id = ? AND day = ?;"
        return engine.querySingleAsync(sql, uuid.toString(), calendarId.lowercase(), day) { true }
            .thenApply { it == true }
    }

    fun claimCalendarDay(uuid: UUID, calendarId: String, day: Int): CompletableFuture<Boolean> {
        val sql = if (typeStr == "mysql") {
            "INSERT IGNORE INTO zenrewards_calendar_claims (uuid, calendar_id, day, claimed_at) VALUES (?, ?, ?, ?);"
        } else {
            "INSERT OR IGNORE INTO zenrewards_calendar_claims (uuid, calendar_id, day, claimed_at) VALUES (?, ?, ?, ?);"
        }
        return engine.executeAsync(sql, uuid.toString(), calendarId.lowercase(), day, System.currentTimeMillis()).thenApply { it > 0 }
    }

    fun getClaimedCalendarDays(uuid: UUID, calendarId: String): CompletableFuture<Set<Int>> {
        val sql = "SELECT day FROM zenrewards_calendar_claims WHERE uuid = ? AND calendar_id = ?;"
        return engine.queryAsync(sql, uuid.toString(), calendarId.lowercase()) { rs ->
            rs.getInt("day")
        }.thenApply { it.toSet() }
    }

    // ==========================================
    // DAILY GIFTS
    // ==========================================

    fun loadDailyGiftsState(uuid: UUID): CompletableFuture<DailyGiftsState> {
        val sql = "SELECT * FROM zenrewards_daily_gifts WHERE uuid = ?;"
        return engine.querySingleAsync(sql, uuid.toString()) { rs ->
            DailyGiftsState(
                uuid = uuid,
                giftsClaimed = rs.getInt("gifts_claimed"),
                lastClaimTime = rs.getLong("last_claim_time"),
                cycleStartTime = rs.getLong("cycle_start_time")
            )
        }.thenApply { it ?: DailyGiftsState(uuid) }
    }

    fun saveDailyGiftsState(state: DailyGiftsState): CompletableFuture<Unit> {
        val sql = if (typeStr == "mysql") {
            """
            INSERT INTO zenrewards_daily_gifts (uuid, gifts_claimed, last_claim_time, cycle_start_time)
            VALUES (?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                gifts_claimed = VALUES(gifts_claimed),
                last_claim_time = VALUES(last_claim_time),
                cycle_start_time = VALUES(cycle_start_time);
            """.trimIndent()
        } else {
            "INSERT OR REPLACE INTO zenrewards_daily_gifts (uuid, gifts_claimed, last_claim_time, cycle_start_time) VALUES (?, ?, ?, ?);"
        }
        return engine.executeAsync(sql, state.uuid.toString(), state.giftsClaimed, state.lastClaimTime, state.cycleStartTime).thenApply { }
    }

    // ==========================================
    // REFERRALS
    // ==========================================

    fun getAllReferralCodes(): CompletableFuture<Map<String, UUID>> {
        val sql = "SELECT uuid, code FROM zenrewards_codes;"
        return engine.queryAsync(sql) { rs ->
            rs.getString("code").uppercase() to UUID.fromString(rs.getString("uuid"))
        }.thenApply { it.toMap() }
    }

    fun getReferralCode(uuid: UUID): CompletableFuture<String?> {
        val sql = "SELECT code FROM zenrewards_codes WHERE uuid = ?;"
        return engine.querySingleAsync(sql, uuid.toString()) { rs -> rs.getString("code") }
    }

    fun createReferralCode(uuid: UUID, code: String): CompletableFuture<Boolean> {
        val sql = if (typeStr == "mysql") {
            "INSERT IGNORE INTO zenrewards_codes (uuid, code) VALUES (?, ?);"
        } else {
            "INSERT OR IGNORE INTO zenrewards_codes (uuid, code) VALUES (?, ?);"
        }
        return engine.executeAsync(sql, uuid.toString(), code.uppercase()).thenApply { affected -> affected > 0 }
    }

    fun deleteReferralCode(uuid: UUID): CompletableFuture<Unit> {
        val sql = "DELETE FROM zenrewards_codes WHERE uuid = ?;"
        return engine.executeAsync(sql, uuid.toString()).thenApply { }
    }

    fun getReferralCount(referrerUuid: UUID): CompletableFuture<Int> {
        val sql = "SELECT COUNT(*) as cnt FROM zenrewards_referrals WHERE referrer_uuid = ?;"
        return engine.querySingleAsync(sql, referrerUuid.toString()) { rs -> rs.getInt("cnt") }
            .thenApply { it ?: 0 }
    }

    fun hasBeenReferred(uuid: UUID): CompletableFuture<Boolean> {
        val sql = "SELECT 1 FROM zenrewards_referrals WHERE uuid = ?;"
        return engine.querySingleAsync(sql, uuid.toString()) { true }
            .thenApply { it == true }
    }

    fun getReferrer(uuid: UUID): CompletableFuture<UUID?> {
        val sql = "SELECT referrer_uuid FROM zenrewards_referrals WHERE uuid = ?;"
        return engine.querySingleAsync(sql, uuid.toString()) { rs -> UUID.fromString(rs.getString("referrer_uuid")) }
    }

    fun setReferrer(uuid: UUID, referrerUuid: UUID): CompletableFuture<Boolean> {
        val sql = if (typeStr == "mysql") {
            "INSERT IGNORE INTO zenrewards_referrals (uuid, referrer_uuid) VALUES (?, ?);"
        } else {
            "INSERT OR IGNORE INTO zenrewards_referrals (uuid, referrer_uuid) VALUES (?, ?);"
        }
        return engine.executeAsync(sql, uuid.toString(), referrerUuid.toString()).thenApply { it > 0 }
    }

    fun shiftAllLastLogin(deltaMillis: Long): CompletableFuture<Unit> {
        val sql = "UPDATE zenrewards_players SET last_login = last_login + ? WHERE last_login > 0;"
        return engine.executeAsync(sql, deltaMillis).thenApply { }
    }

    fun close() {
        engine.close()
    }
}
