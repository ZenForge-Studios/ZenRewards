package com.cuac_xd.zenrewards.listeners;

import com.cuac_xd.zenrewards.ZenRewards;
import com.cuac_xd.zenrewards.models.PlayerData;
import com.cuac_xd.zenrewards.models.Reward;
import com.cuac_xd.zenrewards.utils.ChatUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

public class PlayerJoinListener implements Listener {

    private final ZenRewards plugin;

    public PlayerJoinListener(ZenRewards plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerPreLogin(AsyncPlayerPreLoginEvent event) {
        // Carga y cachea los datos del jugador de manera asíncrona antes del login
        plugin.getPlayerDataManager().getPlayerData(event.getUniqueId());
        plugin.getDailyGiftsManager().getPlayerState(event.getUniqueId());
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
        
        // Initialize playtime session start explicitly on connection
        data.setSessionJoinTime(System.currentTimeMillis());
        
        // Only calculate/advance connection streaks if the streak module is enabled
        if (plugin.getConfigManager().getMainConfig().getBoolean("modules.streak", true)
                && !plugin.getStreakManager().isStreakPaused()) {
            updateStreak(player);
        }

        // Retrasar para que otros plugins carguen
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            checkAndNotify(player);
        }, 40L); // 2 segundos
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        plugin.getMenuManager().cancelUpdateTask(event.getPlayer());
        Player player = event.getPlayer();
        
        // Guardamos asíncronamente en la base de datos para no bloquear el hilo principal
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            plugin.getPlayerDataManager().playerLeft(player);
            plugin.getDailyGiftsManager().unloadPlayer(player.getUniqueId());
        });
    }

    private void updateStreak(Player player) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());

        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        LocalDate lastLoginDate = LocalDate.ofEpochDay(0);
        
        if (data.getLastLogin() > 0) {
            lastLoginDate = Instant.ofEpochMilli(data.getLastLogin())
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate();
        }

        if (lastLoginDate.isEqual(today)) {
            // Ya se conectó hoy, no hacer nada.
            return;
        }

        if (lastLoginDate.isEqual(today.minusDays(1))) {
            // Se conectó ayer, aumenta la racha.
            data.setConnectionStreak(data.getConnectionStreak() + 1);
        } else {
            // Faltó un día o más, reinicia la racha a 1.
            data.setConnectionStreak(1);
        }

        data.setLastLogin(System.currentTimeMillis());
    }

    private void checkAndNotify(Player player) {
        // Skip scan/notification/auto-claim checks if the standard rewards module is disabled
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.rewards", true)) {
            return;
        }

        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
        boolean hasClaimable = false;

        for (String rewardId : plugin.getRewardManager().getRewards().keySet()) {
            Reward reward = plugin.getRewardManager().getReward(rewardId);

            boolean canClaim = !plugin.getRewardManager().isOnCooldown(player, reward) &&
                    (reward.getPermission() == null || reward.getPermission().isEmpty() || player.hasPermission(reward.getPermission()));
            if(reward.getType().equalsIgnoreCase("UNIQUE") && plugin.getRewardManager().hasClaimedUnique(player, rewardId)){
                canClaim = false;
            }

            if (canClaim) {
                if (data.hasAutoClaimEnabled()) {
                    plugin.getRewardManager().claimReward(player, rewardId);
                } else {
                    hasClaimable = true;
                }
            }
        }

        if (hasClaimable && data.hasNotificationsEnabled()) {
            plugin.getConfigManager().sendMessage(player, "join-notification");
            plugin.getConfigManager().playSound(player, "notify");
        }

        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            int pendingCount = plugin.getDatabaseManager().getPendingRewards(player.getUniqueId()).size();
            if (pendingCount > 0) {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    plugin.getConfigManager().sendMessage(player, "pending-offline-notification", "{count}", String.valueOf(pendingCount));
                    plugin.getConfigManager().playSound(player, "notify");
                });
            }
        });
    }
}
