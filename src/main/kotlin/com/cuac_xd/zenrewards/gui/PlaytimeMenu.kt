package com.cuac_xd.zenrewards.gui

import com.cuac_xd.zencore.gui.MenuSlot
import com.cuac_xd.zencore.gui.ZenMenu
import com.cuac_xd.zencore.item.ItemBuilder
import com.cuac_xd.zencore.item.ItemParser
import com.cuac_xd.zenrewards.service.ConfigurationService
import com.cuac_xd.zenrewards.service.EffectsService
import com.cuac_xd.zenrewards.service.PlayerDataManager
import com.cuac_xd.zenrewards.service.PlaytimeManager
import com.cuac_xd.zenrewards.utils.TimeUtils
import org.bukkit.Bukkit
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.Plugin
import java.io.File

class PlaytimeMenu(
    private val plugin: Plugin,
    private val playtimeManager: PlaytimeManager,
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
        val file = File(plugin.dataFolder, "menus/playtime-menu.yml")
        if (!file.exists()) {
            file.parentFile?.mkdirs()
            plugin.saveResource("menus/playtime-menu.yml", false)
        }
        menuConfig = YamlConfiguration.loadConfiguration(file)
    }

    fun open(player: Player) {
        val title = menuConfig.getString("title", "&8Playtime Rewards") ?: "&8Playtime Rewards"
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
        val rewardsList = playtimeManager.getPlaytimeRewards().values.toList()

        for ((idx, slot) in rewardSlots.withIndex()) {
            if (idx >= rewardsList.size) break
            val reward = rewardsList[idx]

            menu.setSlot(slot, MenuSlot { viewer ->
                val data = playerDataManager.getPlayerData(viewer.uniqueId)
                val cooldownKey = "playtime_${reward.milestoneKey}"
                val isClaimed = data.getCooldown(cooldownKey) == -1L
                val isEligible = data.getTotalPlaytime() >= reward.milestoneMillis

                val itemSec = when {
                    isClaimed -> menuConfig.getConfigurationSection("reward_item.claimed")
                    isEligible -> menuConfig.getConfigurationSection("reward_item.claimable")
                    else -> menuConfig.getConfigurationSection("reward_item.locked")
                } ?: return@MenuSlot null

                val builder = ItemParser.parseSection(itemSec)
                val rawName = itemSec.getString("name", "&e{time} Playtime") ?: "&e{time} Playtime"
                val rewName = reward.displaySection?.getString("name", reward.milestoneKey) ?: reward.milestoneKey
                val rewLore = reward.displaySection?.getStringList("lore") ?: emptyList()
                val playerPlaytimeStr = TimeUtils.formatDuration(data.getTotalPlaytime())

                builder.name(rawName.replace("{time}", reward.milestoneKey).replace("{reward_name}", rewName))

                val rawLore = itemSec.getStringList("lore")
                val finalLore = mutableListOf<String>()
                for (line in rawLore) {
                    if (line.contains("{reward_lore}")) {
                        finalLore.addAll(rewLore)
                    } else {
                        finalLore.add(
                            line.replace("{time}", reward.milestoneKey)
                                .replace("{reward_name}", rewName)
                                .replace("{player_playtime}", playerPlaytimeStr)
                        )
                    }
                }
                builder.lore(finalLore)
                builder.build()
            }.onClick { clicker, _ ->
                val success = playtimeManager.claimPlaytimeReward(clicker, reward.milestoneKey)
                if (success) {
                    menu.refresh(clicker)
                }
            })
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
