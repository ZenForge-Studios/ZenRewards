package com.cuac_xd.zenrewards.command

import com.cuac_xd.zenrewards.gui.StreakMenu
import com.cuac_xd.zenrewards.service.ConfigurationService
import com.cuac_xd.zenrewards.service.StreakManager
import org.bukkit.Bukkit
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter
import org.bukkit.entity.Player

class StreakCommand(
    private val streakMenu: StreakMenu,
    private val streakManager: StreakManager,
    private val configService: ConfigurationService
) : CommandExecutor, TabCompleter {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (!configService.mainConfig.getBoolean("modules.streak", true)) {
            configService.sendMessage(sender, "feature-disabled")
            return true
        }

        if (sender !is Player) {
            if (args.size >= 3 && args[0].equals("claim", ignoreCase = true)) {
                val target = Bukkit.getPlayer(args[1])
                if (target == null || !target.isOnline) {
                    configService.sendMessage(sender, "streak-player-offline")
                    return true
                }
                val day = args[2].toIntOrNull()
                if (day == null) {
                    configService.sendMessage(sender, "streak-invalid-day", "{day}" to args[2])
                    return true
                }

                val success = streakManager.claimStreak(target, day)
                if (success) {
                    configService.sendMessage(sender, "streak-console-claimed", "{day}" to day.toString(), "{player}" to target.name)
                } else {
                    configService.sendMessage(sender, "streak-not-eligible", "{day}" to day.toString())
                }
                return true
            }
            configService.sendMessage(sender, "streak-console-usage")
            return true
        }

        streakMenu.open(sender)
        return true
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String> {
        if (!configService.mainConfig.getBoolean("modules.streak", true)) return emptyList()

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
            return (1..30).map { it.toString() }.filter { it.startsWith(args[2]) }
        }
        return emptyList()
    }
}
