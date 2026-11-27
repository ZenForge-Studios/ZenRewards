package com.cuac_xd.zenrewards.gui

import com.cuac_xd.zencore.gui.MenuSlot
import com.cuac_xd.zencore.gui.ZenMenu
import com.cuac_xd.zencore.item.ItemBuilder
import com.cuac_xd.zencore.item.ItemParser
import com.cuac_xd.zenrewards.database.ZenRewardsDatabase
import com.cuac_xd.zenrewards.service.CalendarManager
import com.cuac_xd.zenrewards.service.ConfigurationService
import com.cuac_xd.zenrewards.service.EffectsService
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.Plugin
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class CalendarMenu(
    private val plugin: Plugin,
    private val calendarManager: CalendarManager,
    private val database: ZenRewardsDatabase,
    private val configService: ConfigurationService,
    private val effectsService: EffectsService
) {
    fun open(player: Player, calendarId: String) {
        val calendar = calendarManager.getCalendar(calendarId)
        if (calendar == null) {
            configService.sendMessage(player, "calendar-not-found", "{calendar}" to calendarId)
            effectsService.playSound(player, "fail")
            return
        }

        // Cargar días reclamados de forma asíncrona antes de abrir el menú para ZERO bloqueo en hilo principal
        database.getClaimedCalendarDays(player.uniqueId, calendar.id).thenAccept { claimedDays ->
            com.cuac_xd.zencore.scheduler.ZenScheduler.runSync {
                if (!player.isOnline) return@runSync

                val config = calendar.fullConfig
                val title = calendar.title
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

                // Renderizar días
                val rewardSlots = calendar.rewardSlots
                val dayEntries = calendar.days.entries.toList()
                val today = LocalDate.now()

                for (i in 0 until minOf(rewardSlots.size, dayEntries.size)) {
                    val slot = rewardSlots[i]
                    val (dayNum, calendarDay) = dayEntries[i]

                    menu.setSlot(slot, MenuSlot { viewer ->
                        val isClaimed = claimedDays.contains(dayNum)

                        val targetDate = runCatching {
                            LocalDate.parse(calendarDay.dateString, DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                        }.getOrNull()

                        val isUnlocked = targetDate != null && (today.isEqual(targetDate) || (today.isAfter(targetDate) && calendar.isAllowPastClaims))

                        val appearanceSec = when {
                            isClaimed -> config.getConfigurationSection("day_item.claimed")
                            isUnlocked -> config.getConfigurationSection("day_item.unlocked")
                            else -> config.getConfigurationSection("day_item.locked")
                        } ?: return@MenuSlot null

                        val builder = ItemParser.parseSection(appearanceSec)
                        val rawName = appearanceSec.getString("name", "&eDay $dayNum") ?: "&eDay $dayNum"
                        builder.name(rawName.replace("{day}", dayNum.toString()).replace("{date}", calendarDay.dateString))

                        val rawLore = appearanceSec.getStringList("lore")
                        builder.lore(rawLore.map { it.replace("{day}", dayNum.toString()).replace("{date}", calendarDay.dateString) })
                        builder.build()
                    }.onClick { clicker, _ ->
                        calendarManager.claimCalendarDay(clicker, calendar.id, dayNum).thenAccept { success ->
                            if (success) {
                                com.cuac_xd.zencore.scheduler.ZenScheduler.runSync {
                                    if (clicker.isOnline) {
                                        open(clicker, calendarId)
                                    }
                                }
                            }
                        }
                    })
                }

                // Other items
                val otherItemsSec = config.getConfigurationSection("other_items")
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
    }
}
