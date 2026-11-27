package com.cuac_xd.zenrewards.service

import com.cuac_xd.zencore.integration.IntegrationHub
import com.cuac_xd.zenrewards.database.ZenRewardsDatabase
import com.cuac_xd.zenrewards.model.StreakReward
import org.bukkit.Bukkit
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap

class StreakManager(
    private val plugin: Plugin,
    private val database: ZenRewardsDatabase,
    private val playerDataManager: PlayerDataManager,
    private val configService: ConfigurationService,
    private val effectsService: EffectsService
) {
    private val streakRewards = ConcurrentHashMap<Int, StreakReward>()
    lateinit var streaksConfig: YamlConfiguration
        private set

    init {
        loadStreaks()
    }

    fun loadStreaks() {
        streakRewards.clear()
        val file = File(plugin.dataFolder, "streaks.yml")
        if (!file.exists()) {
            file.parentFile?.mkdirs()
            plugin.saveResource("streaks.yml", false)
        }
        streaksConfig = YamlConfiguration.loadConfiguration(file)

        val section = streaksConfig.getConfigurationSection("rewards") ?: return
        for (dayKey in section.getKeys(false)) {
            val day = dayKey.toIntOrNull() ?: continue
            val commands = streaksConfig.getStringList("rewards.$dayKey.commands")
            val display = streaksConfig.getConfigurationSection("rewards.$dayKey.display")
            streakRewards[day] = StreakReward(day, commands, display)
        }
        plugin.logger.info("Loaded ${streakRewards.size} streak rewards from streaks.yml.")
    }

    fun getRewardForDay(day: Int): StreakReward? = streakRewards[day]

    fun getStreakRewards(): Map<Int, StreakReward> = streakRewards

    fun isStreakPaused(): Boolean {
        return configService.mainConfig.getBoolean("streak.pause.enabled", false)
    }

    fun setStreakPaused(paused: Boolean) {
        val currentlyPaused = isStreakPaused()
        if (paused == currentlyPaused) return

        if (paused) {
            configService.mainConfig.set("streak.pause.enabled", true)
            configService.mainConfig.set("streak.pause.started_at", System.currentTimeMillis())
            configService.mainConfig.save()
            return
        }

        val startedAt = configService.mainConfig.config.getLong("streak.pause.started_at", 0L)
        val pausedMillis = if (startedAt > 0L) Math.max(0L, System.currentTimeMillis() - startedAt) else 0L

        if (pausedMillis > 0L) {
            playerDataManager.shiftAllLastLogin(pausedMillis)
        }

        configService.mainConfig.set("streak.pause.enabled", false)
        configService.mainConfig.set("streak.pause.started_at", 0L)
        configService.mainConfig.save()
    }

    fun updateStreakOnLogin(player: Player) {
        if (!configService.mainConfig.getBoolean("modules.streak", true) || isStreakPaused()) {
            return
        }

        val data = playerDataManager.getPlayerData(player.uniqueId)
        val zoneId = runCatching {
            ZoneId.of(configService.mainConfig.getString("timezone", ZoneId.systemDefault().id))
        }.getOrDefault(ZoneId.systemDefault())

        val today = LocalDate.now(zoneId)
        var lastLoginDate = LocalDate.ofEpochDay(0)

        if (data.lastLogin > 0) {
            lastLoginDate = Instant.ofEpochMilli(data.lastLogin).atZone(zoneId).toLocalDate()
        }

        if (lastLoginDate.isEqual(today)) {
            // Ya se conectó hoy
            return
        }

        if (lastLoginDate.isEqual(today.minusDays(1))) {
            // Se conectó ayer: incrementa la racha
            data.connectionStreak += 1
        } else {
            // Faltó un día o más: reinicia la racha y REINICIA el día reclamado
            data.connectionStreak = 1
            data.lastStreakClaimedDay = 0
        }

        data.lastLogin = System.currentTimeMillis()
        database.savePlayerData(data)
    }

    fun claimStreak(player: Player, day: Int): Boolean {
        if (!configService.mainConfig.getBoolean("modules.streak", true)) {
            configService.sendMessage(player, "feature-disabled")
            effectsService.playSound(player, "fail")
            return false
        }

        val data = playerDataManager.getPlayerData(player.uniqueId)
        val reward = getRewardForDay(day)
        if (reward == null) {
            effectsService.playSound(player, "fail")
            return false
        }

        // Validación secuencial justa: debe estar dentro de la racha alcanzada y no haber sido reclamado
        if (day <= data.connectionStreak && day > data.lastStreakClaimedDay) {
            // Despachar comandos
            for (cmd in reward.commands) {
                val processed = IntegrationHub.setPlaceholders(player, cmd.replace("%player%", player.name))
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), processed)
            }

            data.lastStreakClaimedDay = day
            database.savePlayerData(data)

            val claimMessage = streaksConfig.getString("claim-message", "%prefix%&aRecompensa de racha reclamada!") ?: ""
            configService.sendMessage(player, "custom", "{message}" to claimMessage.replace("{day}", day.toString()))
            effectsService.playClaimEffects(player, "Day $day Streak")
            return true
        } else {
            effectsService.playSound(player, "fail")
            return false
        }
    }
}
