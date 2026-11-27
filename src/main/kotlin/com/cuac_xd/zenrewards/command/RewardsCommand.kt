package com.cuac_xd.zenrewards.command

import com.cuac_xd.zenrewards.gui.RewardsMenu
import com.cuac_xd.zenrewards.service.ConfigurationService
import com.cuac_xd.zenrewards.service.PendingRewardsManager
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter
import org.bukkit.entity.Player

class RewardsCommand(
    private val rewardsMenu: RewardsMenu,
    private val pendingRewardsManager: PendingRewardsManager,
    private val configService: ConfigurationService
) : CommandExecutor, TabCompleter {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (!configService.mainConfig.getBoolean("modules.rewards", true)) {
            configService.sendMessage(sender, "feature-disabled")
            return true
        }

        if (sender !is Player) {
            configService.sendMessage(sender, "player-only-command")
            return true
        }

        if (!sender.hasPermission("zenrewards.use")) {
            configService.sendMessage(sender, "no-permission")
            return true
        }

        if (args.isNotEmpty() && args[0].equals("pending", ignoreCase = true)) {
            pendingRewardsManager.openPendingMenu(sender)
            return true
        }

        rewardsMenu.open(sender)
        return true
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String> {
        if (args.size == 1) {
            return listOf("pending").filter { it.startsWith(args[0], ignoreCase = true) }
        }
        return emptyList()
    }
}
