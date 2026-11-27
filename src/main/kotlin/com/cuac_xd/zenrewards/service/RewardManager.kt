package com.cuac_xd.zenrewards.service

import com.cuac_xd.zencore.hooks.ZenHooksHub
import com.cuac_xd.zencore.integration.IntegrationHub
import com.cuac_xd.zenrewards.database.ZenRewardsDatabase
import com.cuac_xd.zenrewards.model.Reward
import com.cuac_xd.zenrewards.utils.TimeUtils
import org.bukkit.Bukkit
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class RewardManager(
    private val plugin: Plugin,
    private val database: ZenRewardsDatabase,
    private val playerDataManager: PlayerDataManager,
    private val configService: ConfigurationService,
    private val effectsService: EffectsService
) {
    private val rewards = ConcurrentHashMap<String, Reward>()

    init {
        loadRewards()
    }

    fun loadRewards() {
        rewards.clear()
        val file = File(plugin.dataFolder, "rewards.yml")
        if (!file.exists()) {
            file.parentFile?.mkdirs()
            plugin.saveResource("rewards.yml", false)
        }

        val config = YamlConfiguration.loadConfiguration(file)
        val section = config.getConfigurationSection("rewards") ?: return

        for (key in section.getKeys(false)) {
            val path = "rewards.$key"
            val name = config.getString("$path.name", key) ?: key
            val type = config.getString("$path.type", "DAILY")?.uppercase() ?: "DAILY"
            val cooldownRaw = config.getString("$path.cooldown", "24h") ?: "24h"
            val cooldownMillis = TimeUtils.parseTime(cooldownRaw)
            val permission = config.getString("$path.permission")
            val commands = config.getStringList("$path.commands")
            val displaySection = config.getConfigurationSection("$path.display")

            val reward = Reward(
                id = key,
                name = name,
                type = type,
                cooldownMillis = cooldownMillis,
                permission = permission,
                commands = commands,
                displaySection = displaySection
            )
            rewards[key.lowercase()] = reward
        }
        plugin.logger.info("Loaded ${rewards.size} rewards from rewards.yml.")
    }

    fun getReward(id: String): Reward? = rewards[id.lowercase()]

    fun getRewards(): Map<String, Reward> = rewards

    fun isOnCooldown(player: Player, reward: Reward): Boolean {
        val data = playerDataManager.getPlayerData(player.uniqueId)
        val cooldownEnd = data.getCooldown(reward.id)
        if (cooldownEnd == -1L) return true // Unique claimed
        return System.currentTimeMillis() < cooldownEnd
    }

    fun hasClaimedUnique(player: Player, rewardId: String): Boolean {
        val data = playerDataManager.getPlayerData(player.uniqueId)
        return data.hasClaimedUnique(rewardId)
    }

    fun claimReward(player: Player, rewardId: String): Boolean {
        if (!configService.mainConfig.getBoolean("modules.rewards", true)) {
            configService.sendMessage(player, "feature-disabled")
            effectsService.playSound(player, "fail")
            return false
        }

        val reward = getReward(rewardId) ?: return false

        // 1. Permission check
        if (!reward.permission.isNullOrBlank() && !player.hasPermission(reward.permission)) {
            configService.sendMessage(player, "reward-no-permission")
            effectsService.playSound(player, "fail")
            return false
        }

        val data = playerDataManager.getPlayerData(player.uniqueId)

        // 2. Unique check
        if (reward.type == "UNIQUE" && data.hasClaimedUnique(reward.id)) {
            configService.sendMessage(player, "reward-unique-claimed")
            effectsService.playSound(player, "fail")
            return false
        }

        // 3. Cooldown check
        if (isOnCooldown(player, reward)) {
            configService.sendMessage(player, "reward-on-cooldown")
            effectsService.playSound(player, "fail")
            return false
        }

        // 4. Update state & persist write-through
        val now = System.currentTimeMillis()
        val newExpireAt = if (reward.type == "UNIQUE") -1L else now + reward.cooldownMillis
        data.setCooldown(reward.id, newExpireAt)
        database.saveCooldown(player.uniqueId, reward.id, newExpireAt)

        // 5. Execute commands & rewards
        for (cmd in reward.commands) {
            val processed = IntegrationHub.setPlaceholders(player, cmd.replace("%player%", player.name))
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), processed)
        }

        // 6. Play visual and sound effects
        effectsService.playClaimEffects(player, reward.name)

        // 7. Discord notification
        ZenHooksHub.discord.sendChannelMessage(
            "rewards",
            "**${player.name}** ha reclamado la recompensa **${reward.name}**."
        )

        return true
    }
}
