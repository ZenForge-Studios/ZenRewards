package com.cuac_xd.zenrewards.commands;

import com.cuac_xd.zenrewards.ZenRewards;
import com.cuac_xd.zenrewards.models.PlayerData;
import com.cuac_xd.zenrewards.utils.ChatUtils;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ZenRewardsAdminCommand implements CommandExecutor, TabCompleter {

    private final ZenRewards plugin;
    public ZenRewardsAdminCommand(ZenRewards plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("zenrewards.admin")) {
            plugin.getConfigManager().sendMessage(sender, "no-permission");
            return true;
        }

        if (args.length == 0) {
            plugin.getConfigManager().sendMessage(sender, "admin-help-header");
            plugin.getConfigManager().sendMessage(sender, "admin-help-reload");
            plugin.getConfigManager().sendMessage(sender, "admin-help-reset");
            plugin.getConfigManager().sendMessage(sender, "admin-help-migrate");
            plugin.getConfigManager().sendMessage(sender, "admin-help-streakpause");
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            plugin.getConfigManager().reloadFiles();
            plugin.getConfigManager().sendMessage(sender, "reload-success");
            return true;
        }

        if (args[0].equalsIgnoreCase("reset")) {
            if (args.length < 3) {
                plugin.getConfigManager().sendMessage(sender, "admin-usage-reset");
                return true;
            }

            OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
            if (!target.hasPlayedBefore()) {
                plugin.getConfigManager().sendMessage(sender, "player-not-found");
                return true;
            }

            PlayerData data = plugin.getPlayerDataManager().getPlayerData(target.getUniqueId());
            String rewardId = args[2];

            if (rewardId.equalsIgnoreCase("all")) {
                data.getRewardCooldowns().clear();
                plugin.getConfigManager().sendMessage(sender, "all-rewards-reset", "{player}", target.getName());
            } else {
                if (plugin.getRewardManager().getReward(rewardId) == null) {
                    plugin.getConfigManager().sendMessage(sender, "reward-not-found", "{reward}", rewardId);
                    return true;
                }
                data.clearCooldown(rewardId);
                String displayName = plugin.getRewardManager().getReward(rewardId).getName();
                plugin.getConfigManager().sendMessage(sender, "reward-reset", "{reward}", displayName, "{player}", target.getName());
            }
            if (!target.isOnline()) {
                plugin.getPlayerDataManager().unloadPlayerData(target.getUniqueId());
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("migrate")) {
            if (args.length < 2) {
                plugin.getConfigManager().sendMessage(sender, "admin-migrate-usage");
                return true;
            }

            String targetType = args[1].toLowerCase();
            if (!targetType.equals("sqlite") && !targetType.equals("mysql")) {
                plugin.getConfigManager().sendMessage(sender, "admin-migrate-invalid-type", "{type}", targetType);
                return true;
            }

            String currentType = plugin.getDatabaseManager().getType();
            if (currentType.equalsIgnoreCase(targetType)) {
                plugin.getConfigManager().sendMessage(sender, "admin-migrate-same-type", "{type}", targetType);
                return true;
            }

            plugin.getConfigManager().sendMessage(sender, "admin-migrate-starting", "{from}", currentType, "{to}", targetType);

            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                com.cuac_xd.zenrewards.database.DatabaseManager targetDb = new com.cuac_xd.zenrewards.database.DatabaseManager(plugin, targetType);
                try {
                    targetDb.connect();
                    plugin.getDatabaseManager().migrateTo(targetDb);
                    
                    plugin.getConfigManager().sendMessage(sender, "admin-migrate-success");
                    plugin.getConfigManager().sendMessage(sender, "admin-migrate-note", "{type}", targetType);
                } catch (Exception e) {
                    plugin.getConfigManager().sendMessage(sender, "admin-migrate-error");
                    e.printStackTrace();
                } finally {
                    targetDb.close();
                }
            });
            return true;
        }

        if (args[0].equalsIgnoreCase("streakpause")) {
            if (args.length == 1 || args[1].equalsIgnoreCase("status")) {
                boolean paused = plugin.getStreakManager().isStreakPaused();
                plugin.getConfigManager().sendMessage(sender, paused ? "streak-pause-status-on" : "streak-pause-status-off");
                return true;
            }

            if (args[1].equalsIgnoreCase("on") || args[1].equalsIgnoreCase("enable")) {
                if (plugin.getStreakManager().isStreakPaused()) {
                    plugin.getConfigManager().sendMessage(sender, "streak-pause-already-on");
                    return true;
                }
                plugin.getStreakManager().setStreakPaused(true);
                plugin.getConfigManager().sendMessage(sender, "streak-pause-enabled");
                return true;
            }

            if (args[1].equalsIgnoreCase("off") || args[1].equalsIgnoreCase("disable")) {
                if (!plugin.getStreakManager().isStreakPaused()) {
                    plugin.getConfigManager().sendMessage(sender, "streak-pause-already-off");
                    return true;
                }
                plugin.getStreakManager().setStreakPaused(false);
                plugin.getConfigManager().sendMessage(sender, "streak-pause-disabled");
                return true;
            }

            if (args[1].equalsIgnoreCase("toggle")) {
                boolean paused = plugin.getStreakManager().isStreakPaused();
                plugin.getStreakManager().setStreakPaused(!paused);
                plugin.getConfigManager().sendMessage(sender, paused ? "streak-pause-disabled" : "streak-pause-enabled");
                return true;
            }

            plugin.getConfigManager().sendMessage(sender, "admin-usage-streakpause");
            return true;
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("zenrewards.admin")) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            List<String> list = new ArrayList<>();
            list.add("reload");
            list.add("reset");
            list.add("migrate");
            list.add("streakpause");
            return list;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("streakpause")) {
            List<String> list = new ArrayList<>();
            list.add("status");
            list.add("on");
            list.add("off");
            list.add("toggle");
            return list;
        }
        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("reset")) {
                List<String> players = new ArrayList<>();
                for (OfflinePlayer p : org.bukkit.Bukkit.getOfflinePlayers()) {
                    if (p.getName() != null) {
                        players.add(p.getName());
                    }
                }
                return players;
            }
            if (args[0].equalsIgnoreCase("migrate")) {
                List<String> types = new ArrayList<>();
                types.add("sqlite");
                types.add("mysql");
                return types;
            }
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("reset")) {
            List<String> list = new ArrayList<>();
            list.add("all");
            list.addAll(plugin.getRewardManager().getRewards().keySet());
            return list;
        }
        return Collections.emptyList();
    }
}
