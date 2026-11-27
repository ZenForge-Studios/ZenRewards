package com.cuac_xd.zenrewards.command

import com.cuac_xd.zenrewards.ZenRewardsPlugin
import com.cuac_xd.zenrewards.service.*
import org.bukkit.Bukkit
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter

class ZenRewardsAdminCommand(
    private val plugin: ZenRewardsPlugin,
    private val configService: ConfigurationService,
    private val rewardManager: RewardManager,
    private val streakManager: StreakManager,
    private val playtimeManager: PlaytimeManager,
    private val calendarManager: CalendarManager,
    private val referralManager: ReferralManager,
    private val dailyGiftsManager: DailyGiftsManager,
    private val playerDataManager: PlayerDataManager
) : CommandExecutor, TabCompleter {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (!sender.hasPermission("zenrewards.admin")) {
            configService.sendMessage(sender, "no-permission")
            return true
        }

        if (args.isEmpty()) {
            configService.sendMessage(sender, "admin-help-header")
            configService.sendMessage(sender, "admin-help-reload")
            configService.sendMessage(sender, "admin-help-reset")
            configService.sendMessage(sender, "admin-help-streakpause")
            return true
        }

        when (args[0].lowercase()) {
            "reload" -> {
                configService.reload()
                rewardManager.loadRewards()
                streakManager.loadStreaks()
                playtimeManager.loadPlaytimeRewards()
                calendarManager.loadCalendars()
                referralManager.loadReferralsConfig()
                dailyGiftsManager.loadConfigs()
                plugin.reloadMenus()
                configService.sendMessage(sender, "reload-success")
            }
            "reset" -> {
                if (args.size < 3) {
                    configService.sendMessage(sender, "admin-usage-reset")
                    return true
                }

                val target = Bukkit.getPlayer(args[1])
                if (target == null) {
                    configService.sendMessage(sender, "player-not-found")
                    return true
                }

                val data = playerDataManager.getPlayerData(target.uniqueId)
                val rewardId = args[2]

                if (rewardId.equals("all", ignoreCase = true)) {
                    data.rewardCooldowns.clear()
                    playerDataManager.savePlayer(target.uniqueId)
                    configService.sendMessage(sender, "all-rewards-reset", "{player}" to target.name)
                } else {
                    val reward = rewardManager.getReward(rewardId)
                    if (reward == null) {
                        configService.sendMessage(sender, "reward-not-found", "{reward}" to rewardId)
                        return true
                    }
                    data.clearCooldown(reward.id)
                    playerDataManager.savePlayer(target.uniqueId)
                    configService.sendMessage(sender, "reward-reset", "{reward}" to reward.name, "{player}" to target.name)
                }
            }
            "streakpause" -> {
                if (args.size == 1 || args[1].equals("status", ignoreCase = true)) {
                    val paused = streakManager.isStreakPaused()
                    configService.sendMessage(sender, if (paused) "streak-pause-status-on" else "streak-pause-status-off")
                    return true
                }

                when (args[1].lowercase()) {
                    "on", "enable" -> {
                        if (streakManager.isStreakPaused()) {
                            configService.sendMessage(sender, "streak-pause-already-on")
                            return true
                        }
                        streakManager.setStreakPaused(true)
                        configService.sendMessage(sender, "streak-pause-enabled")
                    }
                    "off", "disable" -> {
                        if (!streakManager.isStreakPaused()) {
                            configService.sendMessage(sender, "streak-pause-already-off")
                            return true
                        }
                        streakManager.setStreakPaused(false)
                        configService.sendMessage(sender, "streak-pause-disabled")
                    }
                    "toggle" -> {
                        val paused = streakManager.isStreakPaused()
                        streakManager.setStreakPaused(!paused)
                        configService.sendMessage(sender, if (!paused) "streak-pause-enabled" else "streak-pause-disabled")
                    }
                    else -> configService.sendMessage(sender, "admin-usage-streakpause")
                }
            }
            else -> {
                configService.sendMessage(sender, "admin-help-header")
            }
        }
        return true
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String> {
        if (!sender.hasPermission("zenrewards.admin")) return emptyList()

        if (args.size == 1) {
            return listOf("reload", "reset", "streakpause").filter { it.startsWith(args[0], ignoreCase = true) }
        }
        if (args.size == 2) {
            if (args[0].equals("reset", ignoreCase = true)) {
                return Bukkit.getOnlinePlayers().map { it.name }.filter { it.startsWith(args[1], ignoreCase = true) }
            }
            if (args[0].equals("streakpause", ignoreCase = true)) {
                return listOf("status", "on", "off", "toggle").filter { it.startsWith(args[1], ignoreCase = true) }
            }
        }
        if (args.size == 3 && args[0].equals("reset", ignoreCase = true)) {
            val list = mutableListOf("all")
            list.addAll(rewardManager.getRewards().keys)
            return list.filter { it.startsWith(args[2], ignoreCase = true) }
        }
        return emptyList()
    }
}
