package com.cuac_xd.zenrewards.service

import com.cuac_xd.zencore.scheduler.ZenScheduler
import com.cuac_xd.zenrewards.database.ZenRewardsDatabase
import com.cuac_xd.zenrewards.model.PlayerData
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.logging.Level

class PlayerDataManager(
    private val plugin: Plugin,
    private val database: ZenRewardsDatabase
) {
    private val cache = ConcurrentHashMap<UUID, PlayerData>()

    init {
        // Autosave periódico cada 5 minutos
        ZenScheduler.runTimer(6000L, 6000L) {
            saveAll(async = true)
        }
    }

    fun getPlayerData(uuid: UUID): PlayerData {
        return cache.computeIfAbsent(uuid) {
            PlayerData(uuid = uuid, sessionJoinTime = System.currentTimeMillis())
        }
    }

    fun getPlayerDataIfPresent(uuid: UUID): PlayerData? {
        return cache[uuid]
    }

    fun loadPlayerDataAsync(uuid: UUID): CompletableFuture<PlayerData> {
        return database.loadPlayerData(uuid).thenApply { loaded ->
            val data = loaded ?: PlayerData(uuid = uuid, sessionJoinTime = System.currentTimeMillis())
            cache[uuid] = data
            data
        }.exceptionally { ex ->
            plugin.logger.log(Level.WARNING, "Failed to load player data for $uuid asynchronously", ex)
            getPlayerData(uuid)
        }
    }

    fun playerJoined(player: Player) {
        val data = getPlayerData(player.uniqueId)
        data.sessionJoinTime = System.currentTimeMillis()
    }

    fun playerQuit(player: Player) {
        val data = cache[player.uniqueId] ?: return
        if (data.sessionJoinTime > 0L) {
            val session = System.currentTimeMillis() - data.sessionJoinTime
            if (session > 0) {
                data.accumulatedPlaytime += session
            }
            data.sessionJoinTime = 0L
        }
        database.savePlayerData(data)
        cache.remove(player.uniqueId)
    }

    fun savePlayer(uuid: UUID, async: Boolean = true): CompletableFuture<Unit> {
        val data = cache[uuid] ?: return CompletableFuture.completedFuture(Unit)
        return if (async) {
            database.savePlayerData(data)
        } else {
            try {
                database.savePlayerData(data).join()
                CompletableFuture.completedFuture(Unit)
            } catch (e: Exception) {
                plugin.logger.log(Level.SEVERE, "Failed to synchronously save data for $uuid", e)
                CompletableFuture.completedFuture(Unit)
            }
        }
    }

    fun saveAll(async: Boolean = true) {
        for ((_, data) in cache) {
            if (async) {
                database.savePlayerData(data)
            } else {
                runCatching { database.savePlayerData(data).join() }
            }
        }
    }

    fun shiftAllLastLogin(deltaMillis: Long) {
        for ((_, data) in cache) {
            if (data.lastLogin > 0) {
                data.lastLogin += deltaMillis
            }
        }
        database.shiftAllLastLogin(deltaMillis)
    }
}
