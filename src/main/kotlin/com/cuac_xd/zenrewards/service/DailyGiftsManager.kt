package com.cuac_xd.zenrewards.service

import com.cuac_xd.zencore.integration.IntegrationHub
import com.cuac_xd.zenrewards.database.ZenRewardsDatabase
import com.cuac_xd.zenrewards.model.DailyGiftsState
import com.cuac_xd.zenrewards.utils.TimeUtils
import org.bukkit.Bukkit
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class DailyGiftsManager(
    private val plugin: Plugin,
    private val database: ZenRewardsDatabase,
    private val configService: ConfigurationService,
    private val effectsService: EffectsService
) {
    lateinit var dailyGiftsConfig: YamlConfiguration
        private set
    lateinit var dailyGiftsMenuConfig: YamlConfiguration
        private set

    private val playerStates = ConcurrentHashMap<UUID, DailyGiftsState>()

    init {
        loadConfigs()
    }

    fun loadConfigs() {
        val giftsFile = File(plugin.dataFolder, "daily-gifts.yml")
        if (!giftsFile.exists()) {
            giftsFile.parentFile?.mkdirs()
            plugin.saveResource("daily-gifts.yml", false)
        }
        dailyGiftsConfig = YamlConfiguration.loadConfiguration(giftsFile)

        val menuFile = File(plugin.dataFolder, "menus/daily-gifts-menu.yml")
        if (!menuFile.exists()) {
            menuFile.parentFile?.mkdirs()
            plugin.saveResource("menus/daily-gifts-menu.yml", false)
        }
        dailyGiftsMenuConfig = YamlConfiguration.loadConfiguration(menuFile)
    }

    fun getPlayerState(uuid: UUID): DailyGiftsState {
        var state = playerStates[uuid]
        if (state == null) {
            state = DailyGiftsState(uuid)
            playerStates[uuid] = state
            database.loadDailyGiftsState(uuid).thenAccept { loaded ->
                if (loaded != null) {
                    state.giftsClaimed = loaded.giftsClaimed
                    state.lastClaimTime = loaded.lastClaimTime
                    state.cycleStartTime = loaded.cycleStartTime
                }
            }
        }
        return state
    }

    fun loadPlayerStateAsync(uuid: UUID) {
        database.loadDailyGiftsState(uuid).thenAccept { state ->
            playerStates[uuid] = state
        }
    }

    fun unloadPlayer(uuid: UUID) {
        val state = playerStates.remove(uuid) ?: return
        database.saveDailyGiftsState(state)
    }

    fun saveAll() {
        for ((_, state) in playerStates) {
            database.saveDailyGiftsState(state)
        }
    }

    fun getTotalGifts(): Int {
        val sec = dailyGiftsConfig.getConfigurationSection("gifts")
        return sec?.getKeys(false)?.size ?: 0
    }

    fun checkAndResetCycle(uuid: UUID) {
        val total = getTotalGifts()
        if (total <= 0) return

        val state = getPlayerState(uuid)
        if (state.giftsClaimed >= total) {
            val cooldownRaw = dailyGiftsConfig.getString("cycle_cooldown", "24h") ?: "24h"
            val cycleCooldown = TimeUtils.parseTime(cooldownRaw)
            val nextCycleTime = state.lastClaimTime + cycleCooldown

            if (System.currentTimeMillis() >= nextCycleTime) {
                state.giftsClaimed = 0
                state.lastClaimTime = 0L
                state.cycleStartTime = 0L
                database.saveDailyGiftsState(state)
            }
        }
    }

    fun claimNextGift(player: Player): Boolean {
        if (!configService.mainConfig.getBoolean("modules.daily_gifts", true)) {
            configService.sendMessage(player, "feature-disabled")
            effectsService.playSound(player, "fail")
            return false
        }

        checkAndResetCycle(player.uniqueId)

        val state = getPlayerState(player.uniqueId)
        val totalGifts = getTotalGifts()
        val giftsClaimed = state.giftsClaimed

        // 1. All claimed check
        if (giftsClaimed >= totalGifts) {
            val cooldownRaw = dailyGiftsConfig.getString("cycle_cooldown", "24h") ?: "24h"
            val cycleCooldown = TimeUtils.parseTime(cooldownRaw)
            val nextCycleTime = state.lastClaimTime + cycleCooldown
            val timeFormatted = TimeUtils.formatDuration(nextCycleTime - System.currentTimeMillis())

            configService.sendMessage(player, "dailygifts-all-claimed", "{time}" to timeFormatted)
            effectsService.playSound(player, "fail")
            return false
        }

        // 2. Cooldown between gifts check
        val cooldownBetweenRaw = dailyGiftsConfig.getString("cooldown_between_gifts", "24h") ?: "24h"
        val cooldownBetween = TimeUtils.parseTime(cooldownBetweenRaw)
        val nextClaimTime = state.lastClaimTime + cooldownBetween

        if (System.currentTimeMillis() < nextClaimTime) {
            val timeFormatted = TimeUtils.formatDuration(nextClaimTime - System.currentTimeMillis())
            configService.sendMessage(player, "dailygifts-cooldown", "{time}" to timeFormatted)
            effectsService.playSound(player, "fail")
            return false
        }

        val nextGiftNum = giftsClaimed + 1
        val giftData = dailyGiftsConfig.getConfigurationSection("gifts.$nextGiftNum")
        if (giftData == null) {
            configService.sendMessage(player, "dailygifts-error")
            return false
        }

        val now = System.currentTimeMillis()
        var cycleStart = state.cycleStartTime
        if (giftsClaimed == 0) {
            cycleStart = now
        }

        state.giftsClaimed = nextGiftNum
        state.lastClaimTime = now
        state.cycleStartTime = cycleStart
        database.saveDailyGiftsState(state)

        // Execute commands
        val commands = giftData.getStringList("commands")
        for (cmd in commands) {
            val processed = IntegrationHub.setPlaceholders(player, cmd.replace("%player%", player.name))
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), processed)
        }

        // Messages
        val messages = giftData.getStringList("messages")
        for (msg in messages) {
            val processed = msg.replace("%prefix%", configService.getPrefix())
            player.sendMessage(com.cuac_xd.zencore.util.AdventureUtil.parse(processed))
        }

        effectsService.playClaimEffects(player, "Daily Gift #$nextGiftNum")
        return true
    }
}
