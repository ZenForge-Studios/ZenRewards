package com.cuac_xd.zenrewards.commands;

import com.cuac_xd.zenrewards.ZenRewards;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PlaytimeCommand implements CommandExecutor, TabCompleter {

    private final ZenRewards plugin;

    public PlaytimeCommand(ZenRewards plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.playtime", true)) {
            plugin.getConfigManager().sendMessage(sender, "feature-disabled");
            return true;
        }

        if (!(sender instanceof Player)) {
            if (args.length >= 3 && args[0].equalsIgnoreCase("claim")) {
                String playerName = args[1];
                String milestone = args[2];
                Player target = org.bukkit.Bukkit.getPlayer(playerName);
                if (target == null || !target.isOnline()) {
                    plugin.getConfigManager().sendMessage(sender, "playtime-player-offline");
                    return true;
                }
                plugin.getPlaytimeManager().claimPlaytimeReward(target, milestone);
                plugin.getConfigManager().sendMessage(sender, "playtime-console-claimed", "{milestone}", milestone, "{player}", playerName);
                return true;
            }
            plugin.getConfigManager().sendMessage(sender, "playtime-console-usage");
            return true;
        }

        Player player = (Player) sender;
        plugin.getPlaytimeMenuManager().openPlaytimeMenu(player);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.playtime", true)) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            List<String> list = new ArrayList<>();
            list.add("claim");
            return list;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("claim")) {
            List<String> players = new ArrayList<>();
            for (Player p : org.bukkit.Bukkit.getOnlinePlayers()) {
                players.add(p.getName());
            }
            return players;
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("claim")) {
            return new ArrayList<>(plugin.getPlaytimeManager().getPlaytimeRewards().keySet());
        }
        return Collections.emptyList();
    }
}
