package com.cuac_xd.zenrewards.command

import com.cuac_xd.zenrewards.gui.DailyGiftsMenu
import com.cuac_xd.zenrewards.service.ConfigurationService
import com.cuac_xd.zenrewards.service.DailyGiftsManager
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter
import org.bukkit.entity.Player

class DailyGiftsCommand(
    private val dailyGiftsMenu: DailyGiftsMenu,
    private val dailyGiftsManager: DailyGiftsManager,
    private val configService: ConfigurationService
) : CommandExecutor, TabCompleter {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (!configService.mainConfig.getBoolean("modules.daily_gifts", true)) {
            configService.sendMessage(sender, "feature-disabled")
            return true
        }

        if (sender !is Player) {
            configService.sendMessage(sender, "player-only-command")
            return true
        }

        if (args.isNotEmpty() && args[0].equals("claim", ignoreCase = true)) {
            dailyGiftsManager.claimNextGift(sender)
            return true
        }

        dailyGiftsMenu.open(sender)
        return true
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String> {
        if (args.size == 1) {
            return listOf("claim").filter { it.startsWith(args[0], ignoreCase = true) }
        }
        return emptyList()
    }
}
