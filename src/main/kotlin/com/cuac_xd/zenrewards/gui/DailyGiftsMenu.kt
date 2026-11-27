package com.cuac_xd.zenrewards.gui

import com.cuac_xd.zencore.gui.MenuSlot
import com.cuac_xd.zencore.gui.ZenMenu
import com.cuac_xd.zencore.item.ItemBuilder
import com.cuac_xd.zencore.item.ItemParser
import com.cuac_xd.zenrewards.service.ConfigurationService
import com.cuac_xd.zenrewards.service.DailyGiftsManager
import com.cuac_xd.zenrewards.service.EffectsService
import com.cuac_xd.zenrewards.utils.TimeUtils
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.Plugin

class DailyGiftsMenu(
    private val plugin: Plugin,
    private val dailyGiftsManager: DailyGiftsManager,
    private val configService: ConfigurationService,
    private val effectsService: EffectsService
) {
    fun open(player: Player) {
        val config = dailyGiftsManager.dailyGiftsMenuConfig
        dailyGiftsManager.checkAndResetCycle(player.uniqueId)

        val title = config.getString("title", "&8Daily Gifts Progression") ?: "&8Daily Gifts Progression"
        val rows = config.getInt("rows", 6).coerceIn(1, 6)
        val menu = ZenMenu(rows, title)

        // Filler
        val fillerSec = config.getConfigurationSection("filler_item")
        val fillerItem: ItemStack = if (fillerSec != null) {
            ItemParser.parseSection(fillerSec).name(" ").build()
        } else {
            ItemBuilder(ItemParser.parseSimple("BLACK_STAINED_GLASS_PANE")).name(" ").build()
        }
        for (i in 0 until menu.size) {
            menu.setItem(i, fillerItem)
        }

        // Render gift slots
        val giftSlots = config.getIntegerList("reward_slots")
        val giftsSec = dailyGiftsManager.dailyGiftsConfig.getConfigurationSection("gifts")

        if (giftsSec != null) {
            val giftKeys = giftsSec.getKeys(false).mapNotNull { it.toIntOrNull() }.sorted()

            for (i in 0 until minOf(giftSlots.size, giftKeys.size)) {
                val giftNum = giftKeys[i]
                val slot = giftSlots[i]
                val giftData = giftsSec.getConfigurationSection(giftNum.toString()) ?: continue

                menu.setSlot(slot, MenuSlot { viewer ->
                    val state = dailyGiftsManager.getPlayerState(viewer.uniqueId)
                    val giftsClaimed = state.giftsClaimed
                    val cooldownBetween = TimeUtils.parseTime(dailyGiftsManager.dailyGiftsConfig.getString("cooldown_between_gifts", "24h"))
                    val nextClaimTime = state.lastClaimTime + cooldownBetween
                    val onCooldown = System.currentTimeMillis() < nextClaimTime

                    val itemAppearance = when {
                        giftNum <= giftsClaimed -> config.getConfigurationSection("gift_item.claimed")
                        giftNum == giftsClaimed + 1 -> {
                            if (onCooldown) config.getConfigurationSection("gift_item.cooldown")
                            else config.getConfigurationSection("gift_item.claimable")
                        }
                        else -> config.getConfigurationSection("gift_item.locked")
                    } ?: return@MenuSlot null

                    val texture = giftData.getString("texture")
                    val displayName = giftData.getString("display_name", "&eDaily Gift #$giftNum") ?: "&eDaily Gift #$giftNum"

                    val builder = if (!texture.isNullOrBlank()) {
                        ItemBuilder(ItemParser.parseSimple("head:$texture"))
                    } else {
                        ItemParser.parseSection(itemAppearance)
                    }

                    val rawName = itemAppearance.getString("name", "{display_name}") ?: "{display_name}"
                    builder.name(rawName.replace("{gift_num}", giftNum.toString()).replace("{display_name}", displayName))

                    val timeFormatted = TimeUtils.formatDuration(nextClaimTime - System.currentTimeMillis())
                    val rawLore = itemAppearance.getStringList("lore")
                    builder.lore(rawLore.map { line ->
                        line.replace("{gift_num}", giftNum.toString())
                            .replace("{display_name}", displayName)
                            .replace("%cooldown%", timeFormatted)
                    })

                    builder.build()
                }.onClick { clicker, _ ->
                    val state = dailyGiftsManager.getPlayerState(clicker.uniqueId)
                    if (giftNum == state.giftsClaimed + 1) {
                        dailyGiftsManager.claimNextGift(clicker)
                        menu.refresh(clicker)
                    } else {
                        effectsService.playSound(clicker, "fail")
                    }
                })
            }
        }

        // Other items (clock / decorations)
        val otherItemsSec = config.getConfigurationSection("other_items")
        if (otherItemsSec != null) {
            for (key in otherItemsSec.getKeys(false)) {
                val sec = otherItemsSec.getConfigurationSection(key) ?: continue
                val slot = sec.getInt("slot")
                val commands = sec.getStringList("commands")

                menu.setSlot(slot, MenuSlot { viewer ->
                    val state = dailyGiftsManager.getPlayerState(viewer.uniqueId)
                    val totalGifts = dailyGiftsManager.getTotalGifts()
                    val giftsClaimed = state.giftsClaimed

                    val cycleCooldown = TimeUtils.parseTime(dailyGiftsManager.dailyGiftsConfig.getString("cycle_cooldown", "24h"))
                    val cooldownBetween = TimeUtils.parseTime(dailyGiftsManager.dailyGiftsConfig.getString("cooldown_between_gifts", "24h"))
                    val nextResetTime = if (giftsClaimed >= totalGifts) state.lastClaimTime + cycleCooldown else state.lastClaimTime + cooldownBetween
                    val timeFormatted = TimeUtils.formatDuration(nextResetTime - System.currentTimeMillis())
                    val progressStr = "$giftsClaimed/$totalGifts"

                    val builder = ItemParser.parseSection(sec)
                    val rawName = sec.getString("name")
                    if (rawName != null) {
                        builder.name(
                            rawName.replace("%progress%", progressStr)
                                .replace("%gifts_claimed%", giftsClaimed.toString())
                                .replace("%total_gifts%", totalGifts.toString())
                                .replace("%cooldown%", timeFormatted)
                        )
                    }

                    val rawLore = sec.getStringList("lore")
                    if (rawLore.isNotEmpty()) {
                        builder.lore(rawLore.map { line ->
                            line.replace("%progress%", progressStr)
                                .replace("%gifts_claimed%", giftsClaimed.toString())
                                .replace("%total_gifts%", totalGifts.toString())
                                .replace("%cooldown%", timeFormatted)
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
