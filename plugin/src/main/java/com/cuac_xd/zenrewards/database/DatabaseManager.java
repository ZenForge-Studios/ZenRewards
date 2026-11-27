package com.cuac_xd.zenrewards.database;

import com.cuac_xd.zenrewards.ZenRewards;
import com.cuac_xd.zenrewards.models.PlayerData;
import com.cuac_xd.zenrewards.models.PendingReward;
import com.cuac_xd.zenrewards.models.DailyGiftsState;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

public class DatabaseManager {

    private final ZenRewards plugin;
    private HikariDataSource dataSource;
    private String type;

    public DatabaseManager(ZenRewards plugin) {
        this.plugin = plugin;
    }

    public DatabaseManager(ZenRewards plugin, String forceType) {
        this.plugin = plugin;
        this.type = forceType;
    }

    public String getType() {
        return type;
    }

    public synchronized void connect() {
        FileConfiguration config = plugin.getConfigManager().getMainConfig();
        if (type == null) {
            type = config.getString("database.type", "sqlite").toLowerCase();
        }

        HikariConfig hikariConfig = new HikariConfig();

        try {
            if (type.equals("mysql")) {
                String host = config.getString("database.mysql.host", "localhost");
                int port = config.getInt("database.mysql.port", 3306);
                String database = config.getString("database.mysql.database", "zenrewards");
                String username = config.getString("database.mysql.username", "root");
                String password = config.getString("database.mysql.password", "");
                boolean ssl = config.getBoolean("database.mysql.ssl", false);

                String url = "jdbc:mysql://" + host + ":" + port + "/" + database + "?useSSL=" + ssl + "&characterEncoding=utf-8&serverTimezone=UTC";
                
                hikariConfig.setJdbcUrl(url);
                try {
                    Class.forName("com.mysql.cj.jdbc.Driver");
                    hikariConfig.setDriverClassName("com.mysql.cj.jdbc.Driver");
                } catch (ClassNotFoundException e) {
                    Class.forName("com.mysql.jdbc.Driver");
                    hikariConfig.setDriverClassName("com.mysql.jdbc.Driver");
                }

                hikariConfig.setUsername(username);
                hikariConfig.setPassword(password);
                hikariConfig.setMaximumPoolSize(10);
                hikariConfig.setMinimumIdle(2);
                hikariConfig.setConnectionTimeout(5000);
                hikariConfig.setIdleTimeout(600000);
                hikariConfig.setMaxLifetime(1800000);
                hikariConfig.setConnectionTestQuery("SELECT 1");

                plugin.getLogger().info("Connecting to MySQL via HikariCP...");
            } else {
                // SQLite connection
                File dbFile = new File(plugin.getDataFolder(), "zenrewards.db");
                Class.forName("org.sqlite.JDBC");
                hikariConfig.setJdbcUrl("jdbc:sqlite:" + dbFile.getAbsolutePath());
                hikariConfig.setDriverClassName("org.sqlite.JDBC");
                hikariConfig.setConnectionTestQuery("SELECT 1");
                
                // SQLite only supports 1 connection writer at a time safely
                hikariConfig.setMaximumPoolSize(1);
                hikariConfig.setConnectionTimeout(5000);

                plugin.getLogger().info("Connecting to SQLite via HikariCP...");
            }

            dataSource = new HikariDataSource(hikariConfig);
            createTables();

        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Could not connect to database via HikariCP! Defaulting to SQLite.", e);
            if (!type.equals("sqlite")) {
                type = "sqlite";
                if (dataSource != null) {
                    dataSource.close();
                }
                connect();
            }
        }
    }

    private Connection getConnection() throws SQLException {
        if (dataSource == null || dataSource.isClosed()) {
            connect();
        }
        return dataSource.getConnection();
    }

    private void createTables() {
        String createDataQuery = type.equals("mysql") ?
                "CREATE TABLE IF NOT EXISTS zenrewards_player_data (" +
                        "uuid VARCHAR(36) PRIMARY KEY, " +
                        "last_streak_claimed INT DEFAULT 0, " +
                        "notifications BOOLEAN DEFAULT TRUE, " +
                        "auto_claim BOOLEAN DEFAULT FALSE, " +
                        "streak INT DEFAULT 0, " +
                        "last_login BIGINT DEFAULT 0, " +
                        "playtime BIGINT DEFAULT 0" +
                        ")" :
                "CREATE TABLE IF NOT EXISTS zenrewards_player_data (" +
                        "uuid TEXT PRIMARY KEY, " +
                        "last_streak_claimed INTEGER DEFAULT 0, " +
                        "notifications BOOLEAN DEFAULT 1, " +
                        "auto_claim BOOLEAN DEFAULT 0, " +
                        "streak INTEGER DEFAULT 0, " +
                        "last_login BIGINT DEFAULT 0, " +
                        "playtime BIGINT DEFAULT 0" +
                        ")";

        String createCooldownsQuery = type.equals("mysql") ?
                "CREATE TABLE IF NOT EXISTS zenrewards_cooldowns (" +
                        "uuid VARCHAR(36), " +
                        "reward_id VARCHAR(64), " +
                        "cooldown_end BIGINT, " +
                        "PRIMARY KEY (uuid, reward_id)" +
                        ")" :
                "CREATE TABLE IF NOT EXISTS zenrewards_cooldowns (" +
                        "uuid TEXT, " +
                        "reward_id TEXT, " +
                        "cooldown_end BIGINT, " +
                        "PRIMARY KEY (uuid, reward_id)" +
                        ")";

        String createCalendarsQuery = type.equals("mysql") ?
                "CREATE TABLE IF NOT EXISTS zenrewards_claimed_calendars (" +
                        "uuid VARCHAR(36), " +
                        "calendar_id VARCHAR(64), " +
                        "day INT, " +
                        "claimed_at BIGINT, " +
                        "PRIMARY KEY (uuid, calendar_id, day)" +
                        ")" :
                "CREATE TABLE IF NOT EXISTS zenrewards_claimed_calendars (" +
                        "uuid TEXT, " +
                        "calendar_id TEXT, " +
                        "day INTEGER, " +
                        "claimed_at BIGINT, " +
                        "PRIMARY KEY (uuid, calendar_id, day)" +
                        ")";

        String createReferralsQuery = type.equals("mysql") ?
                "CREATE TABLE IF NOT EXISTS zenrewards_referrals (" +
                        "referred_uuid VARCHAR(36) PRIMARY KEY, " +
                        "referrer_uuid VARCHAR(36), " +
                        "claimed_at BIGINT" +
                        ")" :
                "CREATE TABLE IF NOT EXISTS zenrewards_referrals (" +
                        "referred_uuid TEXT PRIMARY KEY, " +
                        "referrer_uuid TEXT, " +
                        "claimed_at BIGINT" +
                        ")";

        String createPendingQuery = type.equals("mysql") ?
                "CREATE TABLE IF NOT EXISTS zenrewards_pending_rewards (" +
                        "id INT AUTO_INCREMENT PRIMARY KEY, " +
                        "uuid VARCHAR(36), " +
                        "title VARCHAR(128), " +
                        "command VARCHAR(256), " +
                        "received_at BIGINT" +
                        ")" :
                "CREATE TABLE IF NOT EXISTS zenrewards_pending_rewards (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "uuid TEXT, " +
                        "title TEXT, " +
                        "command TEXT, " +
                        "received_at BIGINT" +
                        ")";

        String createDailyGiftsQuery = type.equals("mysql") ?
                "CREATE TABLE IF NOT EXISTS zenrewards_daily_gifts (" +
                        "uuid VARCHAR(36) PRIMARY KEY, " +
                        "gifts_claimed INT DEFAULT 0, " +
                        "last_claim_time BIGINT DEFAULT 0, " +
                        "cycle_start_time BIGINT DEFAULT 0" +
                        ")" :
                "CREATE TABLE IF NOT EXISTS zenrewards_daily_gifts (" +
                        "uuid TEXT PRIMARY KEY, " +
                        "gifts_claimed INTEGER DEFAULT 0, " +
                        "last_claim_time BIGINT DEFAULT 0, " +
                        "cycle_start_time BIGINT DEFAULT 0" +
                        ")";

        String createReferralCodesQuery = type.equals("mysql") ?
                "CREATE TABLE IF NOT EXISTS zenrewards_referral_codes (" +
                        "uuid VARCHAR(36) PRIMARY KEY, " +
                        "code VARCHAR(32) UNIQUE NOT NULL, " +
                        "created_at BIGINT" +
                        ")" :
                "CREATE TABLE IF NOT EXISTS zenrewards_referral_codes (" +
                        "uuid TEXT PRIMARY KEY, " +
                        "code TEXT UNIQUE NOT NULL, " +
                        "created_at BIGINT" +
                        ")";

        try (Connection conn = getConnection(); Statement statement = conn.createStatement()) {
            statement.execute(createDataQuery);
            statement.execute(createCooldownsQuery);
            statement.execute(createCalendarsQuery);
            statement.execute(createReferralsQuery);
            statement.execute(createPendingQuery);
            statement.execute(createDailyGiftsQuery);
            statement.execute(createReferralCodesQuery);

            try {
                if (type.equals("mysql")) {
                    statement.execute("ALTER TABLE zenrewards_player_data ADD COLUMN playtime BIGINT DEFAULT 0");
                } else {
                    statement.execute("ALTER TABLE zenrewards_player_data ADD COLUMN playtime INTEGER DEFAULT 0");
                }
            } catch (SQLException ignored) {
                // Column already exists
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not create database tables", e);
        }
    }

    public PlayerData loadPlayerData(UUID uuid) {
        PlayerData data = new PlayerData(uuid);
        String selectData = "SELECT * FROM zenrewards_player_data WHERE uuid = ?";
        String selectCooldowns = "SELECT * FROM zenrewards_cooldowns WHERE uuid = ?";

        try (Connection conn = getConnection();
             PreparedStatement dataStmt = conn.prepareStatement(selectData)) {
            dataStmt.setString(1, uuid.toString());
            try (ResultSet rs = dataStmt.executeQuery()) {
                if (rs.next()) {
                    data.setLastStreakClaimedDay(rs.getInt("last_streak_claimed"));
                    data.setNotificationsEnabled(rs.getBoolean("notifications"));
                    data.setAutoClaimEnabled(rs.getBoolean("auto_claim"));
                    data.setConnectionStreak(rs.getInt("streak"));
                    data.setLastLogin(rs.getLong("last_login"));
                    data.setAccumulatedPlaytime(rs.getLong("playtime"));
                } else {
                    return null;
                }
            }

            try (PreparedStatement coolStmt = conn.prepareStatement(selectCooldowns)) {
                coolStmt.setString(1, uuid.toString());
                try (ResultSet rs = coolStmt.executeQuery()) {
                    while (rs.next()) {
                        long cooldownEnd = rs.getLong("cooldown_end");
                        if (cooldownEnd > System.currentTimeMillis() || cooldownEnd == -1L) {
                            data.setCooldown(rs.getString("reward_id"), cooldownEnd);
                        }
                    }
                }
            }

        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not load player data for " + uuid, e);
        }

        return data;
    }

    public void savePlayerData(PlayerData data) {
        String uuidStr = data.getUuid().toString();
        String replaceData = type.equals("mysql") ?
                "INSERT INTO zenrewards_player_data (uuid, last_streak_claimed, notifications, auto_claim, streak, last_login, playtime) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE " +
                        "last_streak_claimed = VALUES(last_streak_claimed), " +
                        "notifications = VALUES(notifications), " +
                        "auto_claim = VALUES(auto_claim), " +
                        "streak = VALUES(streak), " +
                        "last_login = VALUES(last_login), " +
                        "playtime = VALUES(playtime)" :
                "INSERT OR REPLACE INTO zenrewards_player_data (uuid, last_streak_claimed, notifications, auto_claim, streak, last_login, playtime) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?)";

        String deleteCooldowns = "DELETE FROM zenrewards_cooldowns WHERE uuid = ?";
        String insertCooldown = type.equals("mysql") ?
                "INSERT INTO zenrewards_cooldowns (uuid, reward_id, cooldown_end) VALUES (?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE cooldown_end = VALUES(cooldown_end)" :
                "INSERT OR REPLACE INTO zenrewards_cooldowns (uuid, reward_id, cooldown_end) VALUES (?, ?, ?)";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement dataStmt = conn.prepareStatement(replaceData)) {
                dataStmt.setString(1, uuidStr);
                dataStmt.setInt(2, data.getLastStreakClaimedDay());
                dataStmt.setBoolean(3, data.hasNotificationsEnabled());
                dataStmt.setBoolean(4, data.hasAutoClaimEnabled());
                dataStmt.setInt(5, data.getConnectionStreak());
                dataStmt.setLong(6, data.getLastLogin());
                dataStmt.setLong(7, data.getAccumulatedPlaytime());
                dataStmt.executeUpdate();
            }

            try (PreparedStatement delStmt = conn.prepareStatement(deleteCooldowns)) {
                delStmt.setString(1, uuidStr);
                delStmt.executeUpdate();
            }

            if (!data.getRewardCooldowns().isEmpty()) {
                try (PreparedStatement coolStmt = conn.prepareStatement(insertCooldown)) {
                    for (java.util.Map.Entry<String, Long> entry : data.getRewardCooldowns().entrySet()) {
                        long cooldownEnd = entry.getValue();
                        if (cooldownEnd > System.currentTimeMillis() || cooldownEnd == -1L) {
                            coolStmt.setString(1, uuidStr);
                            coolStmt.setString(2, entry.getKey());
                            coolStmt.setLong(3, cooldownEnd);
                            coolStmt.addBatch();
                        }
                    }
                    coolStmt.executeBatch();
                }
            }

            conn.commit();
            conn.setAutoCommit(true);
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save player data for " + data.getUuid(), e);
        }
    }

    public void shiftAllLastLogin(long deltaMillis) {
        String query = "UPDATE zenrewards_player_data SET last_login = last_login + ? WHERE last_login > 0";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setLong(1, deltaMillis);
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not shift all streak timestamps after pause", e);
        }
    }

    // --- NEW THEMED CALENDAR DATABASE METHODS ---

    public boolean hasClaimedCalendarDay(UUID uuid, String calendarId, int day) {
        String query = "SELECT 1 FROM zenrewards_claimed_calendars WHERE uuid = ? AND calendar_id = ? AND day = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, uuid.toString());
            stmt.setString(2, calendarId);
            stmt.setInt(3, day);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not check calendar day claim for " + uuid, e);
        }
        return false;
    }

    public void claimCalendarDay(UUID uuid, String calendarId, int day) {
        String query = type.equals("mysql") ?
                "INSERT INTO zenrewards_claimed_calendars (uuid, calendar_id, day, claimed_at) VALUES (?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE claimed_at = VALUES(claimed_at)" :
                "INSERT OR REPLACE INTO zenrewards_claimed_calendars (uuid, calendar_id, day, claimed_at) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, uuid.toString());
            stmt.setString(2, calendarId);
            stmt.setInt(3, day);
            stmt.setLong(4, System.currentTimeMillis());
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not claim calendar day for " + uuid, e);
        }
    }

    // --- NEW REFERRALS DATABASE METHODS ---

    public UUID getReferrer(UUID uuid) {
        String query = "SELECT referrer_uuid FROM zenrewards_referrals WHERE referred_uuid = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, uuid.toString());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String refStr = rs.getString("referrer_uuid");
                    if (refStr != null) {
                        return UUID.fromString(refStr);
                    }
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not query referrer for " + uuid, e);
        }
        return null;
    }

    public boolean hasBeenReferred(UUID uuid) {
        return getReferrer(uuid) != null;
    }

    public void setReferrer(UUID referred, UUID referrer) {
        String query = type.equals("mysql") ?
                "INSERT INTO zenrewards_referrals (referred_uuid, referrer_uuid, claimed_at) VALUES (?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE referrer_uuid = VALUES(referrer_uuid)" :
                "INSERT OR REPLACE INTO zenrewards_referrals (referred_uuid, referrer_uuid, claimed_at) VALUES (?, ?, ?)";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, referred.toString());
            stmt.setString(2, referrer.toString());
            stmt.setLong(3, System.currentTimeMillis());
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not set referrer for " + referred, e);
        }
    }

    public int getReferralCount(UUID uuid) {
        String query = "SELECT COUNT(*) FROM zenrewards_referrals WHERE referrer_uuid = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, uuid.toString());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not query referral count for " + uuid, e);
        }
        return 0;
    }

    public void createReferralCode(UUID uuid, String code) {
        String query = type.equals("mysql") ?
                "INSERT INTO zenrewards_referral_codes (uuid, code, created_at) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE code = VALUES(code), created_at = VALUES(created_at)" :
                "INSERT OR REPLACE INTO zenrewards_referral_codes (uuid, code, created_at) VALUES (?, ?, ?)";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, uuid.toString());
            stmt.setString(2, code);
            stmt.setLong(3, System.currentTimeMillis());
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not create referral code for " + uuid, e);
        }
    }

    public void deleteReferralCode(UUID uuid) {
        String query = "DELETE FROM zenrewards_referral_codes WHERE uuid = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, uuid.toString());
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not delete referral code for " + uuid, e);
        }
    }

    public String getReferralCode(UUID uuid) {
        String query = "SELECT code FROM zenrewards_referral_codes WHERE uuid = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, uuid.toString());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("code");
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not get referral code for " + uuid, e);
        }
        return null;
    }

    public UUID getUUIDByReferralCode(String code) {
        String query = "SELECT uuid FROM zenrewards_referral_codes WHERE code = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, code);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return UUID.fromString(rs.getString("uuid"));
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not find UUID for referral code " + code, e);
        }
        return null;
    }

    public boolean hasReferralCode(UUID uuid) {
        return getReferralCode(uuid) != null;
    }

    public void addPendingReward(UUID uuid, String title, String command) {
        String query = "INSERT INTO zenrewards_pending_rewards (uuid, title, command, received_at) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, uuid.toString());
            stmt.setString(2, title);
            stmt.setString(3, command);
            stmt.setLong(4, System.currentTimeMillis());
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not add pending reward for " + uuid, e);
        }
    }

    public List<PendingReward> getPendingRewards(UUID uuid) {
        List<PendingReward> list = new ArrayList<>();
        String query = "SELECT * FROM zenrewards_pending_rewards WHERE uuid = ? ORDER BY id ASC";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, uuid.toString());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    PendingReward r = new PendingReward(
                            rs.getInt("id"),
                            UUID.fromString(rs.getString("uuid")),
                            rs.getString("title"),
                            rs.getString("command"),
                            rs.getLong("received_at")
                    );
                    list.add(r);
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not query pending rewards for " + uuid, e);
        }
        return list;
    }

    public void removePendingReward(int id) {
        String query = "DELETE FROM zenrewards_pending_rewards WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not remove pending reward with id " + id, e);
        }
    }

    public DailyGiftsState loadDailyGiftsState(UUID uuid) {
        String query = "SELECT * FROM zenrewards_daily_gifts WHERE uuid = ?";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, uuid.toString());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new DailyGiftsState(
                            uuid,
                            rs.getInt("gifts_claimed"),
                            rs.getLong("last_claim_time"),
                            rs.getLong("cycle_start_time")
                    );
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not load daily gifts state for " + uuid, e);
        }
        return new DailyGiftsState(uuid, 0, 0L, 0L);
    }

    public void saveDailyGiftsState(DailyGiftsState state) {
        String query = type.equals("mysql") ?
                "INSERT INTO zenrewards_daily_gifts (uuid, gifts_claimed, last_claim_time, cycle_start_time) VALUES (?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE gifts_claimed = VALUES(gifts_claimed), last_claim_time = VALUES(last_claim_time), cycle_start_time = VALUES(cycle_start_time)" :
                "INSERT OR REPLACE INTO zenrewards_daily_gifts (uuid, gifts_claimed, last_claim_time, cycle_start_time) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConnection(); PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, state.getUuid().toString());
            stmt.setInt(2, state.getGiftsClaimed());
            stmt.setLong(3, state.getLastClaimTime());
            stmt.setLong(4, state.getCycleStartTime());
            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save daily gifts state for " + state.getUuid(), e);
        }
    }

    public void migrateTo(DatabaseManager target) throws SQLException {
        // Copy zenrewards_player_data
        try (Connection sourceConn = getConnection();
             Statement sourceStmt = sourceConn.createStatement();
             ResultSet rs = sourceStmt.executeQuery("SELECT * FROM zenrewards_player_data")) {
            
            String insertQuery = "INSERT INTO zenrewards_player_data (uuid, last_streak_claimed, notifications, auto_claim, streak, last_login, playtime) VALUES (?, ?, ?, ?, ?, ?, ?) " +
                    (target.type.equals("mysql") ? "ON DUPLICATE KEY UPDATE streak = VALUES(streak), playtime = VALUES(playtime)" : "ON CONFLICT(uuid) DO UPDATE SET streak = excluded.streak, playtime = excluded.playtime");
            
            try (Connection targetConn = target.getConnection();
                 PreparedStatement targetStmt = targetConn.prepareStatement(insertQuery)) {
                while (rs.next()) {
                    targetStmt.setString(1, rs.getString("uuid"));
                    targetStmt.setInt(2, rs.getInt("last_streak_claimed"));
                    targetStmt.setBoolean(3, rs.getBoolean("notifications"));
                    targetStmt.setBoolean(4, rs.getBoolean("auto_claim"));
                    targetStmt.setInt(5, rs.getInt("streak"));
                    targetStmt.setLong(6, rs.getLong("last_login"));
                    targetStmt.setLong(7, rs.getLong("playtime"));
                    targetStmt.addBatch();
                }
                targetStmt.executeBatch();
            }
        }
        
        // Copy zenrewards_cooldowns
        try (Connection sourceConn = getConnection();
             Statement sourceStmt = sourceConn.createStatement();
             ResultSet rs = sourceStmt.executeQuery("SELECT * FROM zenrewards_cooldowns")) {
            
            String insertQuery = target.type.equals("mysql") ?
                    "INSERT INTO zenrewards_cooldowns (uuid, reward_id, cooldown_end) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE cooldown_end = VALUES(cooldown_end)" :
                    "INSERT OR REPLACE INTO zenrewards_cooldowns (uuid, reward_id, cooldown_end) VALUES (?, ?, ?)";
            
            try (Connection targetConn = target.getConnection();
                 PreparedStatement targetStmt = targetConn.prepareStatement(insertQuery)) {
                while (rs.next()) {
                    targetStmt.setString(1, rs.getString("uuid"));
                    targetStmt.setString(2, rs.getString("reward_id"));
                    targetStmt.setLong(3, rs.getLong("cooldown_end"));
                    targetStmt.addBatch();
                }
                targetStmt.executeBatch();
            }
        }

        // Copy zenrewards_claimed_calendars
        try (Connection sourceConn = getConnection();
             Statement sourceStmt = sourceConn.createStatement();
             ResultSet rs = sourceStmt.executeQuery("SELECT * FROM zenrewards_claimed_calendars")) {
            
            String insertQuery = target.type.equals("mysql") ?
                    "INSERT INTO zenrewards_claimed_calendars (uuid, calendar_id, day, claimed_at) VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE claimed_at = VALUES(claimed_at)" :
                    "INSERT OR REPLACE INTO zenrewards_claimed_calendars (uuid, calendar_id, day, claimed_at) VALUES (?, ?, ?, ?)";
            
            try (Connection targetConn = target.getConnection();
                 PreparedStatement targetStmt = targetConn.prepareStatement(insertQuery)) {
                while (rs.next()) {
                    targetStmt.setString(1, rs.getString("uuid"));
                    targetStmt.setString(2, rs.getString("calendar_id"));
                    targetStmt.setInt(3, rs.getInt("day"));
                    targetStmt.setLong(4, rs.getLong("claimed_at"));
                    targetStmt.addBatch();
                }
                targetStmt.executeBatch();
            }
        }

        // Copy zenrewards_referrals
        try (Connection sourceConn = getConnection();
             Statement sourceStmt = sourceConn.createStatement();
             ResultSet rs = sourceStmt.executeQuery("SELECT * FROM zenrewards_referrals")) {
            
            String insertQuery = target.type.equals("mysql") ?
                    "INSERT INTO zenrewards_referrals (referred_uuid, referrer_uuid, claimed_at) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE referrer_uuid = VALUES(referrer_uuid)" :
                    "INSERT OR REPLACE INTO zenrewards_referrals (referred_uuid, referrer_uuid, claimed_at) VALUES (?, ?, ?)";
            
            try (Connection targetConn = target.getConnection();
                 PreparedStatement targetStmt = targetConn.prepareStatement(insertQuery)) {
                while (rs.next()) {
                    targetStmt.setString(1, rs.getString("referred_uuid"));
                    targetStmt.setString(2, rs.getString("referrer_uuid"));
                    targetStmt.setLong(3, rs.getLong("claimed_at"));
                    targetStmt.addBatch();
                }
                targetStmt.executeBatch();
            }
        }

        // Copy zenrewards_pending_rewards
        try (Connection sourceConn = getConnection();
             Statement sourceStmt = sourceConn.createStatement();
             ResultSet rs = sourceStmt.executeQuery("SELECT * FROM zenrewards_pending_rewards")) {
            
            String insertQuery = "INSERT INTO zenrewards_pending_rewards (uuid, title, command, received_at) VALUES (?, ?, ?, ?)";
            
            try (Connection targetConn = target.getConnection();
                 PreparedStatement targetStmt = targetConn.prepareStatement(insertQuery)) {
                while (rs.next()) {
                    targetStmt.setString(1, rs.getString("uuid"));
                    targetStmt.setString(2, rs.getString("title"));
                    targetStmt.setString(3, rs.getString("command"));
                    targetStmt.setLong(4, rs.getLong("received_at"));
                    targetStmt.addBatch();
                }
                targetStmt.executeBatch();
            }
        }

        // Copy zenrewards_daily_gifts
        try (Connection sourceConn = getConnection();
             Statement sourceStmt = sourceConn.createStatement();
             ResultSet rs = sourceStmt.executeQuery("SELECT * FROM zenrewards_daily_gifts")) {
            
            String insertQuery = target.type.equals("mysql") ?
                    "INSERT INTO zenrewards_daily_gifts (uuid, gifts_claimed, last_claim_time, cycle_start_time) VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE gifts_claimed = VALUES(gifts_claimed), last_claim_time = VALUES(last_claim_time), cycle_start_time = VALUES(cycle_start_time)" :
                    "INSERT OR REPLACE INTO zenrewards_daily_gifts (uuid, gifts_claimed, last_claim_time, cycle_start_time) VALUES (?, ?, ?, ?)";
            
            try (Connection targetConn = target.getConnection();
                 PreparedStatement targetStmt = targetConn.prepareStatement(insertQuery)) {
                while (rs.next()) {
                    targetStmt.setString(1, rs.getString("uuid"));
                    targetStmt.setInt(2, rs.getInt("gifts_claimed"));
                    targetStmt.setLong(3, rs.getLong("last_claim_time"));
                    targetStmt.setLong(4, rs.getLong("cycle_start_time"));
                    targetStmt.addBatch();
                }
                targetStmt.executeBatch();
            }
        }

        // Copy zenrewards_referral_codes
        try (Connection sourceConn = getConnection();
             Statement sourceStmt = sourceConn.createStatement();
             ResultSet rs = sourceStmt.executeQuery("SELECT * FROM zenrewards_referral_codes")) {
            
            String insertQuery = target.type.equals("mysql") ?
                    "INSERT INTO zenrewards_referral_codes (uuid, code, created_at) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE code = VALUES(code), created_at = VALUES(created_at)" :
                    "INSERT OR REPLACE INTO zenrewards_referral_codes (uuid, code, created_at) VALUES (?, ?, ?)";
            
            try (Connection targetConn = target.getConnection();
                 PreparedStatement targetStmt = targetConn.prepareStatement(insertQuery)) {
                while (rs.next()) {
                    targetStmt.setString(1, rs.getString("uuid"));
                    targetStmt.setString(2, rs.getString("code"));
                    targetStmt.setLong(3, rs.getLong("created_at"));
                    targetStmt.addBatch();
                }
                targetStmt.executeBatch();
            }
        }
    }

    public synchronized void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            plugin.getLogger().info("Database connection pool closed.");
        }
    }
}
