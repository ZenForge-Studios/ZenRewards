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

public class ReferralCommand implements CommandExecutor, TabCompleter {

    private final ZenRewards plugin;

    public ReferralCommand(ZenRewards plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.referrals", true)) {
            plugin.getConfigManager().sendMessage(sender, "feature-disabled");
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        // --- CREATE ---
        if (args[0].equalsIgnoreCase("create")) {
            if (!(sender instanceof Player)) {
                plugin.getConfigManager().sendMessage(sender, "player-only-command");
                return true;
            }
            Player player = (Player) sender;
            plugin.getReferralManager().createCode(player);
            return true;
        }

        // --- DELETE ---
        if (args[0].equalsIgnoreCase("delete")) {
            if (!(sender instanceof Player)) {
                // Console: /referral delete <player>
                if (args.length < 2) {
                    plugin.getConfigManager().sendMessage(sender, "referral-delete-console-usage");
                    return true;
                }
                org.bukkit.OfflinePlayer target = org.bukkit.Bukkit.getOfflinePlayer(args[1]);
                if (target == null || !target.hasPlayedBefore()) {
                    plugin.getConfigManager().sendMessage(sender, "player-not-found");
                    return true;
                }
                plugin.getReferralManager().deleteCodeByUUID(target.getUniqueId());
                plugin.getConfigManager().sendMessage(sender, "referral-deleted-admin", "{player}", target.getName());
                return true;
            }
            Player player = (Player) sender;
            plugin.getReferralManager().deleteCode(player);
            return true;
        }

        // --- CLAIM ---
        if (args[0].equalsIgnoreCase("claim")) {
            if (args.length < 2) {
                plugin.getConfigManager().sendMessage(sender, "referral-claim-usage");
                return true;
            }

            if (!(sender instanceof Player)) {
                // Console: /referral claim <referred_player> <code>
                if (args.length < 3) {
                    plugin.getConfigManager().sendMessage(sender, "referral-claim-console-usage");
                    return true;
                }
                String referredName = args[1];
                String code = args[2];
                Player referredPlayer = org.bukkit.Bukkit.getPlayer(referredName);
                if (referredPlayer == null || !referredPlayer.isOnline()) {
                    plugin.getConfigManager().sendMessage(sender, "referral-claim-player-offline", "{player}", referredName);
                    return true;
                }
                plugin.getReferralManager().claimReferrerByCode(referredPlayer, code);
                plugin.getConfigManager().sendMessage(sender, "referral-claim-admin-success", "{player}", referredName, "{code}", code);
                return true;
            }

            Player player = (Player) sender;
            String code = args[1];
            plugin.getReferralManager().claimReferrerByCode(player, code);
            return true;
        }

        // --- INFO ---
        if (args[0].equalsIgnoreCase("info")) {
            if (!(sender instanceof Player)) {
                plugin.getConfigManager().sendMessage(sender, "player-only-command");
                return true;
            }
            Player player = (Player) sender;
            plugin.getReferralManager().showInfo(player);
            return true;
        }

        // --- GUI ---
        if (args[0].equalsIgnoreCase("gui") || args[0].equalsIgnoreCase("menu") || args[0].equalsIgnoreCase("stats")) {
            if (!(sender instanceof Player)) {
                plugin.getConfigManager().sendMessage(sender, "player-only-command");
                return true;
            }
            Player player = (Player) sender;
            plugin.getReferralMenuManager().openReferralsMenu(player);
            return true;
        }

        sendHelp(sender);
        return true;
    }

    private void sendHelp(CommandSender sender) {
        plugin.getConfigManager().sendMessage(sender, "referrals-help-header");
        plugin.getConfigManager().sendMessage(sender, "referrals-help-create");
        plugin.getConfigManager().sendMessage(sender, "referrals-help-claim");
        plugin.getConfigManager().sendMessage(sender, "referrals-help-delete");
        plugin.getConfigManager().sendMessage(sender, "referrals-help-info");
        plugin.getConfigManager().sendMessage(sender, "referrals-help-gui");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.referrals", true)) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            List<String> list = new ArrayList<>();
            list.add("create");
            list.add("claim");
            list.add("delete");
            list.add("info");
            list.add("gui");
            return list;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("claim") && !(sender instanceof Player)) {
            // Console: suggest online player names for the referred player arg
            List<String> players = new ArrayList<>();
            for (Player p : org.bukkit.Bukkit.getOnlinePlayers()) {
                players.add(p.getName());
            }
            return players;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("delete") && !(sender instanceof Player)) {
            // Console: suggest online player names
            List<String> players = new ArrayList<>();
            for (Player p : org.bukkit.Bukkit.getOnlinePlayers()) {
                players.add(p.getName());
            }
            return players;
        }
        return Collections.emptyList();
    }
}
