package com.cuac_xd.zenrewards.managers;

import com.cuac_xd.zenrewards.ZenRewards;
import com.cuac_xd.zenrewards.models.PlayerData;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap; // <-- IMPORT AÑADIDO
import java.util.logging.Level;

public class PlayerDataManager {

    private final ZenRewards plugin;
    // CAMBIO CLAVE AQUÍ: Usamos ConcurrentHashMap en lugar de HashMap
    private final Map<UUID, PlayerData> playerDataMap = new ConcurrentHashMap<>();
    private final File dataFolder;

    public PlayerDataManager(ZenRewards plugin) {
        this.plugin = plugin;
        this.dataFolder = new File(plugin.getDataFolder(), "playerdata");
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
    }

    public PlayerData getPlayerData(UUID uuid) {
        // Esta operación ahora es 100% segura gracias a ConcurrentHashMap
        return playerDataMap.computeIfAbsent(uuid, this::loadPlayerData);
    }

    public PlayerData loadPlayerData(UUID uuid) {
        // Try loading from database first
        PlayerData dbData = plugin.getDatabaseManager().loadPlayerData(uuid);

        if (dbData != null) {
            return dbData;
        }

        // Database returned null (first time), check for legacy YAML migration
        File playerFile = new File(dataFolder, uuid.toString() + ".yml");
        final PlayerData data = new PlayerData(uuid);

        if (playerFile.exists()) {
            plugin.getLogger().info("Migrating data from YAML to database for user: " + uuid);
            FileConfiguration config = YamlConfiguration.loadConfiguration(playerFile);
            data.setLastStreakClaimedDay(config.getInt("data.last-streak-claimed", 0));
            data.setNotificationsEnabled(config.getBoolean("settings.notifications", true));
            data.setAutoClaimEnabled(config.getBoolean("settings.auto-claim", false));

            // Streak data
            data.setConnectionStreak(config.getInt("data.streak", 0));
            data.setLastLogin(config.getLong("data.last-login", 0));

            if (config.isConfigurationSection("cooldowns")) {
                config.getConfigurationSection("cooldowns").getKeys(false).forEach(rewardId -> {
                    long cooldownEnd = config.getLong("cooldowns." + rewardId);
                    if (cooldownEnd > System.currentTimeMillis() || cooldownEnd == -1L) {
                        data.setCooldown(rewardId, cooldownEnd);
                    }
                });
            }

            // Save immediately to the database to complete migration
            plugin.getDatabaseManager().savePlayerData(data);

            // Delete legacy YAML file as requested
            try {
                if (playerFile.delete()) {
                    plugin.getLogger().info("Legacy YAML file deleted for migrated user: " + uuid);
                } else {
                    plugin.getLogger().warning("Could not delete legacy YAML file for: " + uuid);
                }
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Error deleting legacy YAML file for: " + uuid, e);
            }
        } else {
            // New player with no prior legacy data, save their baseline to DB
            plugin.getDatabaseManager().savePlayerData(data);
        }

        return data;
    }

    public void savePlayerData(UUID uuid) {
        PlayerData data = playerDataMap.get(uuid);
        if (data == null) return;

        // Calculate and accumulate playtime for this session up to now
        long now = System.currentTimeMillis();
        long sessionTime = now - data.getSessionJoinTime();
        data.setAccumulatedPlaytime(data.getAccumulatedPlaytime() + sessionTime);
        data.setSessionJoinTime(now); // reset session join time to now

        plugin.getDatabaseManager().savePlayerData(data);
    }

    public void playerLeft(Player player) {
        unloadPlayerData(player.getUniqueId());
    }

    public void unloadPlayerData(UUID uuid) {
        savePlayerData(uuid);
        playerDataMap.remove(uuid);
    }

    public void saveAllPlayerData() {
        playerDataMap.keySet().forEach(this::savePlayerData);
    }

    public void shiftAllLastLogin(long deltaMillis) {
        if (deltaMillis <= 0L) {
            return;
        }

        playerDataMap.values().forEach(data -> {
            if (data.getLastLogin() > 0L) {
                data.setLastLogin(data.getLastLogin() + deltaMillis);
            }
        });

        plugin.getDatabaseManager().shiftAllLastLogin(deltaMillis);
    }
}
