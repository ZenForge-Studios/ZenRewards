package com.cuac_xd.zenrewards.service

import com.cuac_xd.zencore.integration.IntegrationHub
import com.cuac_xd.zenrewards.database.ZenRewardsDatabase
import com.cuac_xd.zenrewards.model.PlaytimeReward
import com.cuac_xd.zenrewards.utils.TimeUtils
import org.bukkit.Bukkit
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class PlaytimeManager(
    private val plugin: Plugin,
    private val database: ZenRewardsDatabase,
    private val playerDataManager: PlayerDataManager,
    private val configService: ConfigurationService,
    private val effectsService: EffectsService
) {
    private val playtimeRewards = ConcurrentHashMap<String, PlaytimeReward>()
    lateinit var playtimeConfig: YamlConfiguration
        private set

    init {
        loadPlaytimeRewards()
    }

    fun loadPlaytimeRewards() {
        playtimeRewards.clear()
        val file = File(plugin.dataFolder, "playtime.yml")
        if (!file.exists()) {
            file.parentFile?.mkdirs()
            plugin.saveResource("playtime.yml", false)
        }
        playtimeConfig = YamlConfiguration.loadConfiguration(file)

        val section = playtimeConfig.getConfigurationSection("rewards") ?: return
        for (timeKey in section.getKeys(false)) {
            val millis = TimeUtils.parseTime(timeKey)
            if (millis <= 0L) continue

            val path = "rewards.$timeKey"
            val commands = playtimeConfig.getStringList("$path.commands")
            val display = playtimeConfig.getConfigurationSection("$path.display")
            playtimeRewards[timeKey] = PlaytimeReward(timeKey, millis, commands, display)
        }
        plugin.logger.info("Loaded ${playtimeRewards.size} playtime rewards from playtime.yml.")
    }

    fun getPlaytimeRewards(): Map<String, PlaytimeReward> = playtimeRewards

    fun claimPlaytimeReward(player: Player, rewardId: String): Boolean {
        if (!configService.mainConfig.getBoolean("modules.playtime", true)) {
            configService.sendMessage(player, "feature-disabled")
            effectsService.playSound(player, "fail")
            return false
        }

        val reward = playtimeRewards[rewardId] ?: return false
        val data = playerDataManager.getPlayerData(player.uniqueId)
        val cooldownKey = "playtime_$rewardId"

        // Ya reclamado
        if (data.getCooldown(cooldownKey) == -1L) {
            configService.sendMessage(player, "playtime-already-claimed")
            effectsService.playSound(player, "fail")
            return false
        }

        // Playtime suficiente
        val playerPlaytime = data.getTotalPlaytime()
        if (playerPlaytime < reward.milestoneMillis) {
            val timeNeeded = TimeUtils.formatDuration(reward.milestoneMillis)
            configService.sendMessage(player, "playtime-not-enough", "{time}" to timeNeeded)
            effectsService.playSound(player, "fail")
            return false
        }

        // Despachar comandos
        for (cmd in reward.commands) {
            val processed = IntegrationHub.setPlaceholders(player, cmd.replace("%player%", player.name))
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), processed)
        }

        data.setCooldown(cooldownKey, -1L)
        database.saveCooldown(player.uniqueId, cooldownKey, -1L)

        configService.sendMessage(player, "playtime-claimed", "{time}" to rewardId)
        effectsService.playClaimEffects(player, "$rewardId Playtime")
        return true
    }
}
