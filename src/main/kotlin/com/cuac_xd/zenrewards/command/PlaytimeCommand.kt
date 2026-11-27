package com.cuac_xd.zenrewards.command

import com.cuac_xd.zenrewards.gui.PlaytimeMenu
import com.cuac_xd.zenrewards.service.ConfigurationService
import com.cuac_xd.zenrewards.service.PlaytimeManager
import org.bukkit.Bukkit
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter
import org.bukkit.entity.Player

class PlaytimeCommand(
    private val playtimeMenu: PlaytimeMenu,
    private val playtimeManager: PlaytimeManager,
    private val configService: ConfigurationService
) : CommandExecutor, TabCompleter {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (!configService.mainConfig.getBoolean("modules.playtime", true)) {
            configService.sendMessage(sender, "feature-disabled")
            return true
        }

        if (sender !is Player) {
            if (args.size >= 3 && args[0].equals("claim", ignoreCase = true)) {
                val target = Bukkit.getPlayer(args[1])
                if (target == null || !target.isOnline) {
                    configService.sendMessage(sender, "playtime-player-offline")
                    return true
                }
                val milestone = args[2]
                val success = playtimeManager.claimPlaytimeReward(target, milestone)
                if (success) {
                    configService.sendMessage(sender, "playtime-console-claimed", "{milestone}" to milestone, "{player}" to target.name)
                }
                return true
            }
            configService.sendMessage(sender, "playtime-console-usage")
            return true
        }

        playtimeMenu.open(sender)
        return true
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String> {
        if (!configService.mainConfig.getBoolean("modules.playtime", true)) return emptyList()

        if (args.size == 1) {
            val list = mutableListOf<String>()
            if (sender.hasPermission("zenrewards.admin") || sender !is Player) {
                list.add("claim")
            }
            return list.filter { it.startsWith(args[0], ignoreCase = true) }
        }
        if (args.size == 2 && args[0].equals("claim", ignoreCase = true)) {
            return Bukkit.getOnlinePlayers().map { it.name }.filter { it.startsWith(args[1], ignoreCase = true) }
        }
        if (args.size == 3 && args[0].equals("claim", ignoreCase = true)) {
            return playtimeManager.getPlaytimeRewards().keys.filter { it.startsWith(args[2], ignoreCase = true) }
        }
        return emptyList()
    }
}
