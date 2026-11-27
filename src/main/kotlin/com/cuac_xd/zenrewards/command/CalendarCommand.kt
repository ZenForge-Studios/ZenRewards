package com.cuac_xd.zenrewards.command

import com.cuac_xd.zenrewards.gui.CalendarMenu
import com.cuac_xd.zenrewards.service.CalendarManager
import com.cuac_xd.zenrewards.service.ConfigurationService
import org.bukkit.Bukkit
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter
import org.bukkit.entity.Player

class CalendarCommand(
    private val calendarMenu: CalendarMenu,
    private val calendarManager: CalendarManager,
    private val configService: ConfigurationService
) : CommandExecutor, TabCompleter {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (!configService.mainConfig.getBoolean("modules.calendars", true)) {
            configService.sendMessage(sender, "feature-disabled")
            return true
        }

        if (sender !is Player) {
            if (args.size >= 4 && args[0].equals("claim", ignoreCase = true)) {
                val target = Bukkit.getPlayer(args[1])
                if (target == null || !target.isOnline) {
                    configService.sendMessage(sender, "calendar-player-offline")
                    return true
                }
                val calendarId = args[2]
                val day = args[3].toIntOrNull()
                if (day == null) {
                    configService.sendMessage(sender, "calendar-invalid-day", "{day}" to args[3])
                    return true
                }

                calendarManager.claimCalendarDay(target, calendarId, day).thenAccept { success ->
                    if (success) {
                        configService.sendMessage(
                            sender,
                            "calendar-console-claimed",
                            "{day}" to day.toString(),
                            "{calendar}" to calendarId,
                            "{player}" to target.name
                        )
                    }
                }
                return true
            }
            configService.sendMessage(sender, "calendar-console-usage")
            return true
        }

        if (args.isEmpty()) {
            configService.sendMessage(sender, "calendar-usage")
            return true
        }

        val calendarId = args[0]
        calendarMenu.open(sender, calendarId)
        return true
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String> {
        if (!configService.mainConfig.getBoolean("modules.calendars", true)) return emptyList()

        if (args.size == 1) {
            val list = mutableListOf<String>()
            if (sender.hasPermission("zenrewards.admin") || sender !is Player) {
                list.add("claim")
            }
            list.addAll(calendarManager.getCalendars().keys)
            return list.filter { it.startsWith(args[0], ignoreCase = true) }
        }
        if (args.size == 2 && args[0].equals("claim", ignoreCase = true)) {
            return Bukkit.getOnlinePlayers().map { it.name }.filter { it.startsWith(args[1], ignoreCase = true) }
        }
        if (args.size == 3 && args[0].equals("claim", ignoreCase = true)) {
            return calendarManager.getCalendars().keys.filter { it.startsWith(args[2], ignoreCase = true) }
        }
        if (args.size == 4 && args[0].equals("claim", ignoreCase = true)) {
            return (1..31).map { it.toString() }.filter { it.startsWith(args[3]) }
        }
        return emptyList()
    }
}
