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

public class CalendarCommand implements CommandExecutor, TabCompleter {

    private final ZenRewards plugin;

    public CalendarCommand(ZenRewards plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        // Safe check module
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.calendars", true)) {
            plugin.getConfigManager().sendMessage(sender, "feature-disabled");
            return true;
        }

        if (!(sender instanceof Player)) {
            if (args.length >= 4 && args[0].equalsIgnoreCase("claim")) {
                String playerName = args[1];
                String calendarId = args[2];
                try {
                    int day = Integer.parseInt(args[3]);
                    Player target = org.bukkit.Bukkit.getPlayer(playerName);
                    if (target == null || !target.isOnline()) {
                        plugin.getConfigManager().sendMessage(sender, "calendar-player-offline");
                        return true;
                    }
                    plugin.getCalendarManager().claimCalendarDay(target, calendarId, day);
                    plugin.getConfigManager().sendMessage(sender, "calendar-console-claimed", "{day}", String.valueOf(day), "{calendar}", calendarId, "{player}", playerName);
                } catch (NumberFormatException e) {
                    plugin.getConfigManager().sendMessage(sender, "calendar-invalid-day", "{day}", args[3]);
                }
                return true;
            }
            plugin.getConfigManager().sendMessage(sender, "calendar-console-usage");
            return true;
        }

        if (args.length < 1) {
            plugin.getConfigManager().sendMessage(sender, "calendar-usage");
            return true;
        }

        Player player = (Player) sender;
        String calendarId = args[0];
        plugin.getCalendarMenuManager().openCalendarMenu(player, calendarId);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.calendars", true)) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            List<String> list = new ArrayList<>();
            list.add("claim");
            list.addAll(plugin.getCalendarManager().getCalendars().keySet());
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
            return new ArrayList<>(plugin.getCalendarManager().getCalendars().keySet());
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("claim")) {
            List<String> days = new ArrayList<>();
            for (int i = 1; i <= 25; i++) {
                days.add(String.valueOf(i));
            }
            return days;
        }
        return Collections.emptyList();
    }
}
