package com.cuac_xd.zenrewards.command

import com.cuac_xd.zenrewards.gui.ReferralsMenu
import com.cuac_xd.zenrewards.service.ConfigurationService
import com.cuac_xd.zenrewards.service.ReferralManager
import org.bukkit.Bukkit
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter
import org.bukkit.entity.Player

class ReferralCommand(
    private val referralsMenu: ReferralsMenu,
    private val referralManager: ReferralManager,
    private val configService: ConfigurationService
) : CommandExecutor, TabCompleter {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (!configService.mainConfig.getBoolean("modules.referrals", true)) {
            configService.sendMessage(sender, "feature-disabled")
            return true
        }

        if (args.isEmpty()) {
            sendHelp(sender)
            return true
        }

        when (args[0].lowercase()) {
            "create" -> {
                if (sender !is Player) {
                    configService.sendMessage(sender, "player-only-command")
                    return true
                }
                referralManager.createCode(sender)
            }
            "delete" -> {
                if (sender !is Player) {
                    if (args.size < 2) {
                        configService.sendMessage(sender, "referral-delete-console-usage")
                        return true
                    }
                    val target = Bukkit.getPlayer(args[1])
                    if (target == null) {
                        configService.sendMessage(sender, "player-not-found")
                        return true
                    }
                    referralManager.deleteCodeByUUID(target.uniqueId)
                    configService.sendMessage(sender, "referral-deleted-admin", "{player}" to target.name)
                    return true
                }
                referralManager.deleteCode(sender)
            }
            "claim" -> {
                if (args.size < 2) {
                    configService.sendMessage(sender, "referral-claim-usage")
                    return true
                }

                if (sender !is Player) {
                    if (args.size < 3) {
                        configService.sendMessage(sender, "referral-claim-console-usage")
                        return true
                    }
                    val target = Bukkit.getPlayer(args[1])
                    if (target == null || !target.isOnline) {
                        configService.sendMessage(sender, "referral-claim-player-offline", "{player}" to args[1])
                        return true
                    }
                    val code = args[2]
                    referralManager.claimReferrerByCode(target, code)
                    configService.sendMessage(sender, "referral-claim-admin-success", "{player}" to target.name, "{code}" to code)
                    return true
                }

                val code = args[1]
                referralManager.claimReferrerByCode(sender, code)
            }
            "info" -> {
                if (sender !is Player) {
                    configService.sendMessage(sender, "player-only-command")
                    return true
                }
                referralManager.showInfo(sender)
            }
            "gui", "menu", "stats" -> {
                if (sender !is Player) {
                    configService.sendMessage(sender, "player-only-command")
                    return true
                }
                referralsMenu.open(sender)
            }
            else -> sendHelp(sender)
        }
        return true
    }

    private fun sendHelp(sender: CommandSender) {
        configService.sendMessage(sender, "referrals-help-header")
        configService.sendMessage(sender, "referrals-help-create")
        configService.sendMessage(sender, "referrals-help-claim")
        configService.sendMessage(sender, "referrals-help-delete")
        configService.sendMessage(sender, "referrals-help-info")
        configService.sendMessage(sender, "referrals-help-gui")
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String> {
        if (!configService.mainConfig.getBoolean("modules.referrals", true)) return emptyList()

        if (args.size == 1) {
            val list = listOf("create", "claim", "delete", "info", "gui")
            return list.filter { it.startsWith(args[0], ignoreCase = true) }
        }
        if (args.size == 2 && (args[0].equals("delete", ignoreCase = true) || args[0].equals("claim", ignoreCase = true))) {
            return Bukkit.getOnlinePlayers().map { it.name }.filter { it.startsWith(args[1], ignoreCase = true) }
        }
        return emptyList()
    }
}
