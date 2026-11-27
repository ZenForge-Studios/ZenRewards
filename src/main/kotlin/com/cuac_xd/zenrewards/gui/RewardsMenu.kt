package com.cuac_xd.zenrewards.gui

import com.cuac_xd.zencore.gui.MenuSlot
import com.cuac_xd.zencore.gui.ZenMenu
import com.cuac_xd.zencore.item.ItemBuilder
import com.cuac_xd.zencore.item.ItemParser
import com.cuac_xd.zencore.util.AdventureUtil
import com.cuac_xd.zenrewards.service.ConfigurationService
import com.cuac_xd.zenrewards.service.EffectsService
import com.cuac_xd.zenrewards.service.PlayerDataManager
import com.cuac_xd.zenrewards.service.RewardManager
import com.cuac_xd.zenrewards.utils.TimeUtils
import org.bukkit.Bukkit
import org.bukkit.configuration.ConfigurationSection
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.Plugin
import java.io.File

class RewardsMenu(
    private val plugin: Plugin,
    private val rewardManager: RewardManager,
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
        val file = File(plugin.dataFolder, "menus/menu.yml")
        if (!file.exists()) {
            file.parentFile?.mkdirs()
            plugin.saveResource("menus/menu.yml", false)
        }
        menuConfig = YamlConfiguration.loadConfiguration(file)
    }

    fun open(player: Player) {
        val title = menuConfig.getString("title", "&8Reward Menu") ?: "&8Reward Menu"
        val rows = menuConfig.getInt("rows", 6).coerceIn(1, 6)
        val menu = ZenMenu(rows, title)

        // 1. Filler
        val fillerSec = menuConfig.getConfigurationSection("filler_item")
        val fillerItem: ItemStack = if (fillerSec != null) {
            ItemParser.parseSection(fillerSec).name(" ").build()
        } else {
            ItemBuilder(ItemParser.parseSimple("BLACK_STAINED_GLASS_PANE")).name(" ").build()
        }

        for (i in 0 until menu.size) {
            menu.setItem(i, fillerItem)
        }

        // 2. Items
        val itemsSec = menuConfig.getConfigurationSection("items") ?: return
        val msgConf = configService.messagesConfig
        val statusEnabled = msgConf.getString("menu-variables.status-enabled", "&aActivated") ?: "&aActivated"
        val statusDisabled = msgConf.getString("menu-variables.status-disabled", "&cDisabled") ?: "&cDisabled"

        for (key in itemsSec.getKeys(false)) {
            val itemSec = itemsSec.getConfigurationSection(key) ?: continue
            val slot = itemSec.getInt("slot")
            val rewardId = itemSec.getString("reward_id")
            val type = itemSec.getString("type", "") ?: ""

            if (rewardId != null) {
                val reward = rewardManager.getReward(rewardId) ?: continue

                menu.setSlot(slot, MenuSlot { viewer ->
                    val data = playerDataManager.getPlayerData(viewer.uniqueId)
                    val statusText: String
                    val displaySec: ConfigurationSection?

                    if (!reward.permission.isNullOrBlank() && !viewer.hasPermission(reward.permission)) {
                        statusText = msgConf.getString("reward-status.no_permission", "&cLocked") ?: "&cLocked"
                        displaySec = itemSec.getConfigurationSection("no-permission-item")
                    } else if (rewardManager.isOnCooldown(viewer, reward)) {
                        statusText = msgConf.getString("reward-status.cooldown", "&eCooldown") ?: "&eCooldown"
                        displaySec = itemSec.getConfigurationSection("cooldown-item")
                    } else if (reward.type == "UNIQUE" && data.hasClaimedUnique(reward.id)) {
                        statusText = msgConf.getString("reward-status.claimed", "&aClaimed") ?: "&aClaimed"
                        displaySec = itemSec.getConfigurationSection("unique-claimed-item")
                    } else {
                        statusText = msgConf.getString("reward-status.available", "&aAvailable") ?: "&aAvailable"
                        displaySec = itemSec.getConfigurationSection("claimable-item")
                    }

                    if (displaySec == null) return@MenuSlot null

                    val cooldownEnd = data.getCooldown(reward.id)
                    val cooldownFormatted = TimeUtils.formatDuration(cooldownEnd - System.currentTimeMillis())

                    val builder = ItemParser.parseSection(displaySec)
                    val rawName = displaySec.getString("name") ?: displaySec.getString("display-name") ?: reward.name
                    builder.name(rawName.replace("%status%", statusText).replace("%cooldown_status%", cooldownFormatted))

                    val rawLore = displaySec.getStringList("lore")
                    if (rawLore.isNotEmpty()) {
                        builder.lore(rawLore.map { line ->
                            line.replace("%status%", statusText)
                                .replace("%cooldown_status%", cooldownFormatted)
                        })
                    }
                    builder.build()
                }.onClick { clicker, _ ->
                    rewardManager.claimReward(clicker, rewardId)
                    menu.refresh(clicker)
                })
            } else if (type.equals("OPTION_TOGGLE_NOTIFICATIONS", ignoreCase = true)) {
                menu.setSlot(slot, MenuSlot { viewer ->
                    val data = playerDataManager.getPlayerData(viewer.uniqueId)
                    val display = itemSec.getConfigurationSection("has-permission-item") ?: itemSec
                    val builder = ItemParser.parseSection(display)
                    val notifyStatus = if (data.isNotificationsEnabled) statusEnabled else statusDisabled

                    val rawLore = display.getStringList("lore")
                    if (rawLore.isNotEmpty()) {
                        builder.lore(rawLore.map { it.replace("%player_notify_status%", notifyStatus) })
                    }
                    builder.build()
                }.onClick { clicker, _ ->
                    val data = playerDataManager.getPlayerData(clicker.uniqueId)
                    data.isNotificationsEnabled = !data.isNotificationsEnabled
                    playerDataManager.savePlayer(clicker.uniqueId)
                    configService.sendMessage(clicker, if (data.isNotificationsEnabled) "notifications-on" else "notifications-off")
                    effectsService.playSound(clicker, "success")
                    menu.refresh(clicker)
                })
            } else if (type.equals("OPTION_TOGGLE_AUTOCLAIM", ignoreCase = true)) {
                menu.setSlot(slot, MenuSlot { viewer ->
                    val data = playerDataManager.getPlayerData(viewer.uniqueId)
                    val display = itemSec.getConfigurationSection("has-permission-item") ?: itemSec
                    val builder = ItemParser.parseSection(display)
                    val autoStatus = if (data.isAutoClaimEnabled) statusEnabled else statusDisabled

                    val rawLore = display.getStringList("lore")
                    if (rawLore.isNotEmpty()) {
                        builder.lore(rawLore.map { it.replace("%player_autoclaim_status%", autoStatus) })
                    }
                    builder.build()
                }.onClick { clicker, _ ->
                    val data = playerDataManager.getPlayerData(clicker.uniqueId)
                    data.isAutoClaimEnabled = !data.isAutoClaimEnabled
                    playerDataManager.savePlayer(clicker.uniqueId)
                    configService.sendMessage(clicker, if (data.isAutoClaimEnabled) "autoclaim-on" else "autoclaim-off")
                    effectsService.playSound(clicker, "success")
                    menu.refresh(clicker)
                })
            } else {
                // Item normal / botón de acción
                menu.setSlot(slot, MenuSlot { viewer ->
                    val permission = itemSec.getString("permission")
                    val hasPerm = permission.isNullOrBlank() || viewer.hasPermission(permission)
                    val display = if (hasPerm) {
                        itemSec.getConfigurationSection("has-permission-item") ?: itemSec
                    } else {
                        itemSec.getConfigurationSection("no-permission-item") ?: itemSec
                    }
                    ItemParser.parseSection(display).build()
                }.onClick { clicker, _ ->
                    val commands = itemSec.getStringList("commands")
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
