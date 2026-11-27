package com.cuac_xd.zenrewards.service

import com.cuac_xd.zencore.api.ZenCoreAPI
import com.cuac_xd.zencore.gui.MenuMask
import com.cuac_xd.zencore.gui.MenuSlot
import com.cuac_xd.zencore.gui.ZenMenu
import com.cuac_xd.zencore.integration.IntegrationHub
import com.cuac_xd.zencore.item.ItemBuilder
import com.cuac_xd.zencore.item.ItemParser
import com.cuac_xd.zencore.scheduler.ZenScheduler
import com.cuac_xd.zencore.util.AdventureUtil
import com.cuac_xd.zenrewards.database.ZenRewardsDatabase
import com.cuac_xd.zenrewards.model.PendingReward
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.Plugin
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class PendingRewardsManager(
    private val plugin: Plugin,
    private val database: ZenRewardsDatabase,
    private val configService: ConfigurationService,
    private val effectsService: EffectsService
) {
    // Candado en memoria para evitar exploits de doble clic / autoclicker
    private val activeClaimLocks = ConcurrentHashMap.newKeySet<String>()
    lateinit var pendingMenuConfig: YamlConfiguration
        private set

    init {
        loadConfig()
    }

    fun loadConfig() {
        val file = File(plugin.dataFolder, "menus/pending-menu.yml")
        if (!file.exists()) {
            file.parentFile?.mkdirs()
            plugin.saveResource("menus/pending-menu.yml", false)
        }
        pendingMenuConfig = YamlConfiguration.loadConfiguration(file)
    }

    fun openPendingMenu(player: Player) {
        database.getPendingRewards(player.uniqueId).thenAccept { rewards ->
            ZenScheduler.runSync {
                if (!player.isOnline) return@runSync

                val title = pendingMenuConfig.getString("title", "&8Pending Offline Rewards") ?: "&8Pending Offline Rewards"
                val rows = pendingMenuConfig.getInt("rows", 4).coerceIn(1, 6)
                val menu = ZenMenu(rows, title)

                // 1. Relleno
                val fillerMat = pendingMenuConfig.getString("filler_item.material", "BLACK_STAINED_GLASS_PANE") ?: "BLACK_STAINED_GLASS_PANE"
                val fillerItem = ItemBuilder(ItemParser.parseSimple(fillerMat)).name(" ").build()
                for (i in 0 until menu.size) {
                    menu.setItem(i, fillerItem)
                }

                // 2. Renderizar recompensas pendientes en slots
                val slots = pendingMenuConfig.getIntegerList("reward_slots").ifEmpty {
                    listOf(10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25)
                }

                for ((idx, reward) in rewards.withIndex()) {
                    if (idx >= slots.size) break
                    val slot = slots[idx]

                    val itemMat = pendingMenuConfig.getString("item.material", "CHEST") ?: "CHEST"
                    val nameFormat = pendingMenuConfig.getString("item.name", "&a&l{title}") ?: "&a&l{title}"
                    val rawLore = pendingMenuConfig.getStringList("item.lore").ifEmpty {
                        listOf("&7Claim your pending offline reward.", "", "&e▶ Click to claim!")
                    }

                    val builder = ItemBuilder(ItemParser.parseSimple(itemMat))
                        .name(nameFormat.replace("{title}", reward.title))

                    val lore = rawLore.map { it.replace("{title}", reward.title) }
                    builder.lore(lore)

                    menu.setSlot(slot, MenuSlot(builder.build()).onClick { clicker, _ ->
                        claimPendingReward(clicker, reward)
                    })
                }

                // 3. Botones adicionales / Botón de volver
                val otherItemsSec = pendingMenuConfig.getConfigurationSection("other_items")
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

    /**
     * Proceso de Reclamo 100% Blindado contra Dupes y Clics Concurrentes.
     */
    fun claimPendingReward(player: Player, reward: PendingReward) {
        // Bloqueo preventivo en memoria
        if (!activeClaimLocks.add(reward.id)) {
            return
        }

        // 1. Ejecutar el borrado atómico en BD PRIMERO
        database.removePendingRewardAtomic(reward.id).thenAccept { deleted ->
            try {
                if (deleted) {
                    // Solo si la fila fue borrada atómicamente exactamente una vez, se despacha el premio
                    ZenScheduler.runSync {
                        val replaced = reward.command.replace("%player%", player.name)
                        val finalCmd = IntegrationHub.setPlaceholders(player, replaced)
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), finalCmd)

                        configService.sendMessage(player, "pending-claimed", "{reward}" to reward.title)
                        effectsService.playSound(player, "success")

                        // Refrescar menú si sigue abierto
                        if (player.isOnline) {
                            openPendingMenu(player)
                        }
                    }
                }
            } finally {
                activeClaimLocks.remove(reward.id)
            }
        }.exceptionally { ex ->
            activeClaimLocks.remove(reward.id)
            plugin.logger.severe("Error claiming pending reward ${reward.id}: ${ex.message}")
            null
        }
    }
}
