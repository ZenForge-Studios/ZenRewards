package com.cuac_xd.zenrewards.listener

import com.cuac_xd.zencore.scheduler.ZenScheduler
import com.cuac_xd.zenrewards.database.ZenRewardsDatabase
import com.cuac_xd.zenrewards.service.*
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.AsyncPlayerPreLoginEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent

class PlayerJoinListener(
    private val playerDataManager: PlayerDataManager,
    private val streakManager: StreakManager,
    private val dailyGiftsManager: DailyGiftsManager,
    private val rewardManager: RewardManager,
    private val database: ZenRewardsDatabase,
    private val configService: ConfigurationService,
    private val effectsService: EffectsService
) : Listener {

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onPreLogin(event: AsyncPlayerPreLoginEvent) {
        if (event.loginResult != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return
        }
        playerDataManager.loadPlayerDataAsync(event.uniqueId)
        dailyGiftsManager.loadPlayerStateAsync(event.uniqueId)
    }

    @EventHandler(priority = EventPriority.NORMAL)
    fun onJoin(event: PlayerJoinEvent) {
        val player = event.player
        playerDataManager.playerJoined(player)

        // Actualizar racha de conexión
        streakManager.updateStreakOnLogin(player)

        // Notificaciones diferidas (2 segundos después para permitir carga de otros plugins)
        ZenScheduler.runLater(40L) {
            if (!player.isOnline) return@runLater
            checkAndNotify(player)
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    fun onQuit(event: PlayerQuitEvent) {
        val player = event.player
        playerDataManager.playerQuit(player)
        dailyGiftsManager.unloadPlayer(player.uniqueId)
    }

    private fun checkAndNotify(player: org.bukkit.entity.Player) {
        val data = playerDataManager.getPlayerData(player.uniqueId)
        var hasClaimable = false
        var claimableCount = 0

        if (configService.mainConfig.getBoolean("modules.rewards", true)) {
            for ((rewardId, reward) in rewardManager.getRewards()) {
                val hasPerm = reward.permission.isNullOrBlank() || player.hasPermission(reward.permission)
                val canClaim = hasPerm && !rewardManager.isOnCooldown(player, reward) &&
                    !(reward.type == "UNIQUE" && rewardManager.hasClaimedUnique(player, rewardId))

                if (canClaim) {
                    if (data.isAutoClaimEnabled) {
                        rewardManager.claimReward(player, rewardId)
                    } else {
                        hasClaimable = true
                        claimableCount++
                    }
                }
            }
        }

        if (hasClaimable && data.isNotificationsEnabled) {
            configService.sendMessage(
                player,
                "join-notification",
                "%zenrewards_claimable_count%" to claimableCount.toString(),
                "{count}" to claimableCount.toString()
            )
            effectsService.playSound(player, "notify")
        }

        // Revisar recompensas pendientes offline
        database.getPendingRewards(player.uniqueId).thenAccept { pending ->
            if (pending.isNotEmpty() && player.isOnline) {
                ZenScheduler.runSync {
                    if (player.isOnline) {
                        configService.sendMessage(
                            player,
                            "pending-offline-notification",
                            "{count}" to pending.size.toString()
                        )
                        effectsService.playSound(player, "notify")
                    }
                }
            }
        }
    }
}
