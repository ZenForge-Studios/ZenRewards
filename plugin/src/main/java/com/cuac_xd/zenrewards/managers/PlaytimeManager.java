package com.cuac_xd.zenrewards.managers;

import com.cuac_xd.zenrewards.ZenRewards;
import com.cuac_xd.zenrewards.models.PlayerData;
import com.cuac_xd.zenrewards.models.PlaytimeReward;
import com.cuac_xd.zenrewards.utils.TimeUtils;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PlaytimeManager {

    private final ZenRewards plugin;
    private final Map<String, PlaytimeReward> playtimeRewards = new LinkedHashMap<>();
    private FileConfiguration playtimeConfig;

    public PlaytimeManager(ZenRewards plugin) {
        this.plugin = plugin;
        loadPlaytimeRewards();
    }

    public void loadPlaytimeRewards() {
        File playtimeFile = new File(plugin.getDataFolder(), "playtime.yml");
        if (!playtimeFile.exists()) {
            plugin.saveResource("playtime.yml", false);
        }
        this.playtimeConfig = plugin.getConfigManager().loadYamlWithUTF8(playtimeFile);

        playtimeRewards.clear();

        ConfigurationSection rewardsSection = playtimeConfig.getConfigurationSection("rewards");
        if (rewardsSection == null) {
            plugin.getLogger().warning("La sección 'rewards' no se encuentra en playtime.yml.");
            return;
        }

        for (String timeKey : rewardsSection.getKeys(false)) {
            String path = "rewards." + timeKey;
            long millis = TimeUtils.parseTime(timeKey);

            if (millis <= 0) {
                plugin.getLogger().warning("Tiempo de hito de playtime inválido o cero en playtime.yml: '" + timeKey + "'");
                continue;
            }

            List<String> commands = playtimeConfig.getStringList(path + ".commands");
            ConfigurationSection displayConfig = playtimeConfig.getConfigurationSection(path + ".display");

            if (displayConfig == null) {
                plugin.getLogger().warning("El hito '" + timeKey + "' de playtime no tiene una sección 'display' y será ignorado.");
                continue;
            }

            PlaytimeReward reward = new PlaytimeReward(timeKey, millis, commands, displayConfig);
            playtimeRewards.put(timeKey, reward);
        }
        plugin.getLogger().info("Loaded " + playtimeRewards.size() + " playtime rewards.");
    }

    public void claimPlaytimeReward(Player player, String rewardId) {
        // Safe check: is playtime feature enabled?
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.playtime", true)) {
            plugin.getConfigManager().sendMessage(player, "feature-disabled");
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        PlaytimeReward reward = playtimeRewards.get(rewardId);
        if (reward == null) return;

        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
        String cooldownKey = "playtime_" + rewardId;

        // Check if already claimed
        if (data.getCooldown(cooldownKey) == -1L) {
            plugin.getConfigManager().sendMessage(player, "playtime-already-claimed");
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        // Check if playtime milestone is met
        long playerPlaytime = data.getTotalPlaytime();
        if (playerPlaytime < reward.getMilestoneMillis()) {
            String timeNeeded = TimeUtils.formatDuration(reward.getMilestoneMillis());
            plugin.getConfigManager().sendMessage(player, "playtime-not-enough", "{time}", timeNeeded);
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        // Dispatch rewards commands
        reward.getCommands().forEach(cmd -> {
            String processedCmd = cmd.replace("%player%", player.getName());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), processedCmd);
        });

        // Set claimed cooldown
        data.setCooldown(cooldownKey, -1L);

        // Notify player
        plugin.getConfigManager().sendMessage(player, "playtime-claimed", "{time}", rewardId);
        plugin.getEffectsManager().playClaimEffects(player, rewardId + " Playtime");

        java.util.Map<String, String> placeholders = new java.util.HashMap<>();
        placeholders.put("%player%", player.getName());
        placeholders.put("%time%", rewardId);
        plugin.getDiscordWebhookManager().sendEventWebhook("playtime-milestone", placeholders);

        // Refresh Menu
        player.closeInventory();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            plugin.getPlaytimeMenuManager().openPlaytimeMenu(player);
        }, 1L);
    }

    public Map<String, PlaytimeReward> getPlaytimeRewards() {
        return playtimeRewards;
    }

    public FileConfiguration getPlaytimeConfig() {
        return playtimeConfig;
    }
}
