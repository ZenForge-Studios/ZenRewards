package com.cuac_xd.zenrewards.commands;

import com.cuac_xd.zenrewards.ZenRewards;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class StreakCommand implements CommandExecutor, TabCompleter {

    private final ZenRewards plugin;

    public StreakCommand(ZenRewards plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.streak", true)) {
            plugin.getConfigManager().sendMessage(sender, "feature-disabled");
            return true;
        }

        if (!(sender instanceof Player)) {
            if (args.length >= 3 && args[0].equalsIgnoreCase("claim")) {
                String playerName = args[1];
                try {
                    int day = Integer.parseInt(args[2]);
                    Player target = org.bukkit.Bukkit.getPlayer(playerName);
                    if (target == null || !target.isOnline()) {
                        plugin.getConfigManager().sendMessage(sender, "streak-player-offline");
                        return true;
                    }
                    
                    com.cuac_xd.zenrewards.models.PlayerData data = plugin.getPlayerDataManager().getPlayerData(target.getUniqueId());
                    com.cuac_xd.zenrewards.models.StreakReward reward = plugin.getStreakManager().getRewardForDay(day);
                    if (reward == null) {
                        plugin.getConfigManager().sendMessage(sender, "streak-no-reward", "{day}", String.valueOf(day));
                        return true;
                    }
                    
                    if (day > data.getLastStreakClaimedDay() && day <= data.getConnectionStreak()) {
                        reward.getCommands().forEach(cmd -> {
                            String processedCmd = cmd.replace("%player%", target.getName());
                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), processedCmd);
                        });
                        data.setLastStreakClaimedDay(day);
                        
                        String claimMessage = plugin.getStreakManager().getStreaksConfig().getString("claim-message", "%prefix%&aRecompensa de racha reclamada!");
                        claimMessage = claimMessage.replace("{day}", String.valueOf(day));
                        plugin.getConfigManager().sendMessage(target, "custom", "{message}", claimMessage);
                        plugin.getEffectsManager().playClaimEffects(target, "Day " + day + " Streak");
                        
                        java.util.Map<String, String> placeholders = new java.util.HashMap<>();
                        placeholders.put("%player%", target.getName());
                        placeholders.put("%streak%", String.valueOf(day));
                        plugin.getDiscordWebhookManager().sendEventWebhook("streak-milestone", placeholders);
                        
                        plugin.getConfigManager().sendMessage(sender, "streak-console-claimed", "{day}", String.valueOf(day), "{player}", playerName);
                    } else {
                        plugin.getConfigManager().sendMessage(sender, "streak-not-eligible", "{day}", String.valueOf(day));
                    }
                } catch (NumberFormatException e) {
                    plugin.getConfigManager().sendMessage(sender, "streak-invalid-day", "{day}", args[2]);
                }
                return true;
            }
            plugin.getConfigManager().sendMessage(sender, "streak-console-usage");
            return true;
        }

        Player player = (Player) sender;
        plugin.getStreakMenuManager().openStreakMenu(player);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.streak", true)) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            List<String> list = new ArrayList<>();
            list.add("claim");
            return list;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("claim")) {
            List<String> players = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                players.add(p.getName());
            }
            return players;
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("claim")) {
            List<String> days = new ArrayList<>();
            for (int i = 1; i <= 30; i++) {
                days.add(String.valueOf(i));
            }
            return days;
        }
        return Collections.emptyList();
    }
}
