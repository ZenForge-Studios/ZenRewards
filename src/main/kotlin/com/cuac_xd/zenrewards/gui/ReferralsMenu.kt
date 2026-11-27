package com.cuac_xd.zenrewards.gui

import com.cuac_xd.zencore.gui.MenuSlot
import com.cuac_xd.zencore.gui.ZenMenu
import com.cuac_xd.zencore.item.ItemBuilder
import com.cuac_xd.zencore.item.ItemParser
import com.cuac_xd.zencore.scheduler.ZenScheduler
import com.cuac_xd.zenrewards.database.ZenRewardsDatabase
import com.cuac_xd.zenrewards.service.ConfigurationService
import com.cuac_xd.zenrewards.service.EffectsService
import com.cuac_xd.zenrewards.service.PlayerDataManager
import com.cuac_xd.zenrewards.service.ReferralManager
import org.bukkit.Bukkit
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.Plugin
import java.io.File

class ReferralsMenu(
    private val plugin: Plugin,
    private val referralManager: ReferralManager,
    private val database: ZenRewardsDatabase,
    private val playerDataManager: PlayerDataManager,
    private val configService: ConfigurationService,
    private val effectsService: EffectsService
) {
    lateinit var menuConfig: YamlConfiguration
        private set

    init {
        loadConfig()
    }

    fun loadConfig() {
        val file = File(plugin.dataFolder, "menus/referrals-menu.yml")
        if (!file.exists()) {
            file.parentFile?.mkdirs()
            plugin.saveResource("menus/referrals-menu.yml", false)
        }
        menuConfig = YamlConfiguration.loadConfiguration(file)
    }

    fun open(player: Player) {
        // Cargar conteo de referidos y referente de forma asíncrona
        database.getReferralCount(player.uniqueId).thenAccept { inviteCount ->
            database.getReferrer(player.uniqueId).thenAccept { referrerUuid ->
                val referrerName = if (referrerUuid != null) {
                    Bukkit.getOfflinePlayer(referrerUuid).name ?: "Unknown"
                } else {
                    "None"
                }
                val myCode = referralManager.getReferralCode(player.uniqueId) ?: "None"

                ZenScheduler.runSync {
                    if (!player.isOnline) return@runSync

                    val title = menuConfig.getString("title", "&8Referral Milestones") ?: "&8Referral Milestones"
                    val rows = menuConfig.getInt("rows", 4).coerceIn(1, 6)
                    val menu = ZenMenu(rows, title)

                    // Filler
                    val fillerSec = menuConfig.getConfigurationSection("filler_item")
                    val fillerItem: ItemStack = if (fillerSec != null) {
                        ItemParser.parseSection(fillerSec).name(" ").build()
                    } else {
                        ItemBuilder(ItemParser.parseSimple("BLACK_STAINED_GLASS_PANE")).name(" ").build()
                    }
                    for (i in 0 until menu.size) {
                        menu.setItem(i, fillerItem)
                    }

                    // Milestones
                    val rewardSlots = menuConfig.getIntegerList("reward_slots")
                    val milestonesSec = referralManager.referralsConfig.getConfigurationSection("milestones")
                    val milestoneKeys = milestonesSec?.getKeys(false)?.mapNotNull { it.toIntOrNull() }?.sorted() ?: emptyList()

                    for (i in 0 until minOf(rewardSlots.size, milestoneKeys.size)) {
                        val milestoneCount = milestoneKeys[i]
                        val slot = rewardSlots[i]
                        val mSec = milestonesSec?.getConfigurationSection(milestoneCount.toString())

                        menu.setSlot(slot, MenuSlot { viewer ->
                            val data = playerDataManager.getPlayerData(viewer.uniqueId)
                            val cooldownKey = "referral_milestone_$milestoneCount"
                            val isClaimed = data.getCooldown(cooldownKey) == -1L
                            val isEligible = inviteCount >= milestoneCount

                            val itemSec = when {
                                isClaimed -> menuConfig.getConfigurationSection("reward_item.claimed")
                                isEligible -> menuConfig.getConfigurationSection("reward_item.claimable")
                                else -> menuConfig.getConfigurationSection("reward_item.locked")
                            } ?: return@MenuSlot null

                            val builder = ItemParser.parseSection(itemSec)
                            val rawName = itemSec.getString("name", "&e{count} Invites") ?: "&e{count} Invites"
                            val rewName = mSec?.getConfigurationSection("display")?.getString("name", "$milestoneCount Invites") ?: "$milestoneCount Invites"
                            val rewLore = mSec?.getConfigurationSection("display")?.getStringList("lore") ?: emptyList()

                            builder.name(rawName.replace("{count}", milestoneCount.toString()).replace("{reward_name}", rewName))

                            val rawLore = itemSec.getStringList("lore")
                            val finalLore = mutableListOf<String>()
                            for (line in rawLore) {
                                if (line.contains("{reward_lore}")) {
                                    finalLore.addAll(rewLore)
                                } else {
                                    finalLore.add(
                                        line.replace("{count}", milestoneCount.toString())
                                            .replace("{reward_name}", rewName)
                                            .replace("{player_invites}", inviteCount.toString())
                                    )
                                }
                            }
                            builder.lore(finalLore)
                            builder.build()
                        }.onClick { clicker, _ ->
                            referralManager.claimMilestone(clicker, milestoneCount)
                            open(clicker)
                        })
                    }

                    // Other items (stats_display, etc.)
                    val otherItemsSec = menuConfig.getConfigurationSection("other_items")
                    if (otherItemsSec != null) {
                        for (key in otherItemsSec.getKeys(false)) {
                            val sec = otherItemsSec.getConfigurationSection(key) ?: continue
                            val slot = sec.getInt("slot")
                            val commands = sec.getStringList("commands")

                            menu.setSlot(slot, MenuSlot { _ ->
                                val builder = ItemParser.parseSection(sec)
                                val rawName = sec.getString("name")
                                if (rawName != null) {
                                    builder.name(
                                        rawName.replace("%code%", myCode)
                                            .replace("%invites%", inviteCount.toString())
                                            .replace("%referrer%", referrerName)
                                    )
                                }
                                val rawLore = sec.getStringList("lore")
                                if (rawLore.isNotEmpty()) {
                                    builder.lore(rawLore.map { line ->
                                        line.replace("%code%", myCode)
                                            .replace("%invites%", inviteCount.toString())
                                            .replace("%referrer%", referrerName)
                                    })
                                }
                                builder.build()
                            }.onClick { clicker, _ ->
                                for (cmd in commands) {
                                    when {
                                        cmd.equals("[close]", ignoreCase = true) -> clicker.closeInventory()
                                        cmd.startsWith("[player]", ignoreCase = true) -> clicker.performCommand(cmd.substring(8).trim())
                                        cmd.startsWith("[console]", ignoreCase = true) -> {
                                            val c = cmd.substring(9).trim().replace("%player%", clicker.name)
                                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c)
                                        }
                                    }
                                }
                            })
                        }
                    }

                    menu.open(player)
                    effectsService.playSound(player, "open")
                }
            }
        }
    }
}
