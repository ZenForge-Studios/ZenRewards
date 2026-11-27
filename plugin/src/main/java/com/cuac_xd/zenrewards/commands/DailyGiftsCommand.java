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

public class DailyGiftsCommand implements CommandExecutor, TabCompleter {

    private final ZenRewards plugin;

    public DailyGiftsCommand(ZenRewards plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.daily_gifts", true)) {
            plugin.getConfigManager().sendMessage(sender, "feature-disabled");
            return true;
        }

        if (!(sender instanceof Player)) {
            plugin.getConfigManager().sendMessage(sender, "player-only-command");
            return true;
        }

        Player player = (Player) sender;
        if (args.length > 0 && args[0].equalsIgnoreCase("claim")) {
            plugin.getDailyGiftsManager().claimNextGift(player);
            return true;
        }

        plugin.getDailyGiftsManager().openDailyGiftsMenu(player);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.daily_gifts", true)) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            List<String> list = new ArrayList<>();
            list.add("claim");
            return list;
        }
        return Collections.emptyList();
    }
}
