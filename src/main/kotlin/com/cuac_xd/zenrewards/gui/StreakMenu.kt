package com.cuac_xd.zenrewards.gui

import com.cuac_xd.zencore.gui.MenuSlot
import com.cuac_xd.zencore.gui.ZenMenu
import com.cuac_xd.zencore.item.ItemBuilder
import com.cuac_xd.zencore.item.ItemParser
import com.cuac_xd.zenrewards.service.ConfigurationService
import com.cuac_xd.zenrewards.service.EffectsService
import com.cuac_xd.zenrewards.service.PlayerDataManager
import com.cuac_xd.zenrewards.service.StreakManager
import org.bukkit.Bukkit
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.Plugin
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date

class StreakMenu(
    private val plugin: Plugin,
    private val streakManager: StreakManager,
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
        val file = File(plugin.dataFolder, "menus/streak-menu.yml")
        if (!file.exists()) {
            file.parentFile?.mkdirs()
            plugin.saveResource("menus/streak-menu.yml", false)
        }
        menuConfig = YamlConfiguration.loadConfiguration(file)
    }

    fun open(player: Player) {
        val title = menuConfig.getString("title", "&8Login Streak") ?: "&8Login Streak"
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

        // Reward slots
        val rewardSlots = menuConfig.getIntegerList("reward_slots")

        for ((idx, slot) in rewardSlots.withIndex()) {
            val day = idx + 1
            menu.setSlot(slot, MenuSlot { viewer ->
                val data = playerDataManager.getPlayerData(viewer.uniqueId)
                val streakReward = streakManager.getRewardForDay(day)

                val itemSec = when {
                    streakReward == null -> menuConfig.getConfigurationSection("reward_item.unconfigured")
                    day <= data.lastStreakClaimedDay -> menuConfig.getConfigurationSection("reward_item.claimed")
                    day <= data.connectionStreak -> menuConfig.getConfigurationSection("reward_item.claimable")
                    else -> menuConfig.getConfigurationSection("reward_item.locked")
                } ?: return@MenuSlot null

                val builder = ItemParser.parseSection(itemSec)
                val rawName = itemSec.getString("name", "&eDay $day") ?: "&eDay $day"
                val rewName = streakReward?.displaySection?.getString("name", "Reward") ?: "Reward"
                val rewLore = streakReward?.displaySection?.getStringList("lore") ?: emptyList()

                builder.name(rawName.replace("{day}", day.toString()).replace("{reward_name}", rewName))

                val rawLore = itemSec.getStringList("lore")
                val finalLore = mutableListOf<String>()
                for (line in rawLore) {
                    if (line.contains("{reward_lore}")) {
                        finalLore.addAll(rewLore)
                    } else {
                        finalLore.add(line.replace("{day}", day.toString()).replace("{reward_name}", rewName))
                    }
                }
                builder.lore(finalLore)
                builder.build()
            }.onClick { clicker, _ ->
                val data = playerDataManager.getPlayerData(clicker.uniqueId)
                if (day <= data.connectionStreak && day > data.lastStreakClaimedDay) {
                    streakManager.claimStreak(clicker, day)
                    menu.refresh(clicker)
                } else {
                    effectsService.playSound(clicker, "fail")
                }
            })
        }

        // Pause notice
        if (streakManager.isStreakPaused()) {
            val pauseSlot = menuConfig.getInt("pause_notice.slot", 4)
            val pauseSec = menuConfig.getConfigurationSection("pause_notice")
            if (pauseSec != null) {
                menu.setSlot(pauseSlot, MenuSlot { viewer ->
                    val data = playerDataManager.getPlayerData(viewer.uniqueId)
                    val dateFormatted = if (data.lastLogin > 0) {
                        SimpleDateFormat("yyyy-MM-dd HH:mm").format(Date(data.lastLogin))
                    } else {
                        "N/A"
                    }
                    val builder = ItemParser.parseSection(pauseSec)
                    val rawLore = pauseSec.getStringList("lore")
                    builder.lore(rawLore.map { it.replace("{last_login}", dateFormatted) })
                    builder.build()
                })
            }
        }

        // Other items
        val otherItemsSec = menuConfig.getConfigurationSection("other_items")
        if (otherItemsSec != null) {
            for (key in otherItemsSec.getKeys(false)) {
                val sec = otherItemsSec.getConfigurationSection(key) ?: continue
                val slot = sec.getInt("slot")
                val item = ItemParser.parseSection(sec).build()
                val commands = sec.getStringList("commands")

                menu.setSlot(slot, MenuSlot(item).onClick { clicker, _ ->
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
