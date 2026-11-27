package com.cuac_xd.zenrewards.service

import com.cuac_xd.zencore.integration.IntegrationHub
import com.cuac_xd.zencore.scheduler.ZenScheduler
import com.cuac_xd.zenrewards.database.ZenRewardsDatabase
import com.cuac_xd.zenrewards.model.Calendar
import com.cuac_xd.zenrewards.model.CalendarDay
import org.bukkit.Bukkit
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.TreeMap
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap

class CalendarManager(
    private val plugin: Plugin,
    private val database: ZenRewardsDatabase,
    private val configService: ConfigurationService,
    private val effectsService: EffectsService
) {
    private val calendars = ConcurrentHashMap<String, Calendar>()

    init {
        loadCalendars()
    }

    fun loadCalendars() {
        calendars.clear()
        val calendarFolder = File(plugin.dataFolder, "calendars")
        if (!calendarFolder.exists()) {
            calendarFolder.mkdirs()
            plugin.saveResource("calendars/christmas.yml", false)
        }

        val files = calendarFolder.listFiles { _, name -> name.endsWith(".yml") } ?: return
        for (file in files) {
            val id = file.nameWithoutExtension.lowercase()
            val config = YamlConfiguration.loadConfiguration(file)

            val title = config.getString("title", "Themed Calendar") ?: "Themed Calendar"
            val allowPastClaims = config.getBoolean("allow_past_claims", false)
            val rewardSlots = config.getIntegerList("reward_slots")
            val daysMap = TreeMap<Int, CalendarDay>()

            val daysSec = config.getConfigurationSection("days")
            if (daysSec != null) {
                for (dayKey in daysSec.getKeys(false)) {
                    val dayNum = dayKey.toIntOrNull() ?: continue
                    val path = "days.$dayKey"
                    val dateStr = config.getString("$path.date", "2026-12-01") ?: "2026-12-01"
                    val commands = config.getStringList("$path.commands")
                    val display = config.getConfigurationSection("$path.display")
                    daysMap[dayNum] = CalendarDay(dayNum, dateStr, commands, display)
                }
            }

            calendars[id] = Calendar(
                id = id,
                title = title,
                isAllowPastClaims = allowPastClaims,
                rewardSlots = rewardSlots,
                days = daysMap,
                fullConfig = config
            )
        }
        plugin.logger.info("Loaded ${calendars.size} themed calendars.")
    }

    fun getCalendar(id: String): Calendar? = calendars[id.lowercase()]

    fun getCalendars(): Map<String, Calendar> = calendars

    fun claimCalendarDay(player: Player, calendarId: String, day: Int): CompletableFuture<Boolean> {
        if (!configService.mainConfig.getBoolean("modules.calendars", true)) {
            configService.sendMessage(player, "feature-disabled")
            effectsService.playSound(player, "fail")
            return CompletableFuture.completedFuture(false)
        }

        val calendar = getCalendar(calendarId)
        if (calendar == null) {
            configService.sendMessage(player, "calendar-not-found", "{calendar}" to calendarId)
            effectsService.playSound(player, "fail")
            return CompletableFuture.completedFuture(false)
        }

        val calendarDay = calendar.days[day] ?: return CompletableFuture.completedFuture(false)

        // Check date
        val today = LocalDate.now()
        val targetDate = runCatching {
            LocalDate.parse(calendarDay.dateString, DateTimeFormatter.ofPattern("yyyy-MM-dd"))
        }.getOrNull()

        if (targetDate == null) {
            effectsService.playSound(player, "fail")
            return CompletableFuture.completedFuture(false)
        }

        val canClaim = when {
            today.isEqual(targetDate) -> true
            today.isAfter(targetDate) && calendar.isAllowPastClaims -> true
            else -> false
        }

        if (!canClaim) {
            configService.sendMessage(player, "calendar-locked", "{date}" to calendarDay.dateString)
            effectsService.playSound(player, "fail")
            return CompletableFuture.completedFuture(false)
        }

        return database.claimCalendarDay(player.uniqueId, calendar.id, day).thenApply { inserted ->
            ZenScheduler.runSync {
                if (inserted) {
                    for (cmd in calendarDay.commands) {
                        val processed = IntegrationHub.setPlaceholders(player, cmd.replace("%player%", player.name))
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), processed)
                    }

                    configService.sendMessage(player, "calendar-claimed", "{day}" to day.toString(), "{calendar}" to calendar.title)
                    effectsService.playClaimEffects(player, "Day $day (${calendar.title})")
                } else {
                    configService.sendMessage(player, "calendar-already-claimed")
                    effectsService.playSound(player, "fail")
                }
            }
            inserted
        }
    }
}
