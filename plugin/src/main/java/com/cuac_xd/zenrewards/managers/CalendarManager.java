package com.cuac_xd.zenrewards.managers;

import com.cuac_xd.zenrewards.ZenRewards;
import com.cuac_xd.zenrewards.models.Calendar;
import com.cuac_xd.zenrewards.models.CalendarDay;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

public class CalendarManager {

    private final ZenRewards plugin;
    private final Map<String, Calendar> calendars = new HashMap<>();

    public CalendarManager(ZenRewards plugin) {
        this.plugin = plugin;
        loadCalendars();
    }

    public void loadCalendars() {
        calendars.clear();
        File calendarFolder = new File(plugin.getDataFolder(), "calendars");
        if (!calendarFolder.exists()) {
            calendarFolder.mkdirs();
            // Guardar recurso por defecto
            plugin.saveResource("calendars/christmas.yml", false);
        }

        File[] files = calendarFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                String id = file.getName().replace(".yml", "");
                FileConfiguration config = plugin.getConfigManager().loadYamlWithUTF8(file);
                Calendar calendar = new Calendar(id, config);
                calendars.put(id.toLowerCase(), calendar);
            }
        }
        plugin.getLogger().info("Loaded " + calendars.size() + " themed calendars.");
    }

    public Calendar getCalendar(String id) {
        if (id == null) return null;
        return calendars.get(id.toLowerCase());
    }

    public void claimCalendarDay(Player player, String calendarId, int day) {
        // Safe check: is calendars module enabled?
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.calendars", true)) {
            plugin.getConfigManager().sendMessage(player, "feature-disabled");
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        Calendar calendar = getCalendar(calendarId);
        if (calendar == null) {
            plugin.getConfigManager().sendMessage(player, "calendar-not-found", "{calendar}", calendarId);
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        CalendarDay calendarDay = calendar.getDays().get(day);
        if (calendarDay == null) return;

        // Check if already claimed in DB
        if (plugin.getDatabaseManager().hasClaimedCalendarDay(player.getUniqueId(), calendar.getId(), day)) {
            plugin.getConfigManager().sendMessage(player, "calendar-already-claimed");
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        // Validate date
        LocalDate today = LocalDate.now();
        LocalDate targetDate;
        try {
            targetDate = LocalDate.parse(calendarDay.getDateString(), DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        } catch (DateTimeParseException e) {
            plugin.getLogger().log(Level.SEVERE, "Invalid date format for day " + day + " in calendar " + calendarId + ": " + calendarDay.getDateString());
            return;
        }

        boolean canClaim = false;
        if (today.isEqual(targetDate)) {
            canClaim = true;
        } else if (today.isAfter(targetDate) && calendar.isAllowPastClaims()) {
            canClaim = true;
        }

        if (!canClaim) {
            plugin.getConfigManager().sendMessage(player, "calendar-locked", "{date}", calendarDay.getDateString());
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        // Claim and save in DB
        plugin.getDatabaseManager().claimCalendarDay(player.getUniqueId(), calendar.getId(), day);

        // Run rewards commands
        calendarDay.getCommands().forEach(cmd -> {
            String processedCmd = cmd.replace("%player%", player.getName());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), processedCmd);
        });

        // Notify player
        plugin.getConfigManager().sendMessage(player, "calendar-claimed", "{day}", String.valueOf(day), "{calendar}", calendar.getTitle());
        plugin.getEffectsManager().playClaimEffects(player, "Day " + day + " (" + calendar.getTitle() + ")");

        java.util.Map<String, String> placeholders = new java.util.HashMap<>();
        placeholders.put("%player%", player.getName());
        placeholders.put("%reward%", "Day " + day + " (" + calendar.getTitle() + ")");
        plugin.getDiscordWebhookManager().sendEventWebhook("reward-claim", placeholders);

        // Refresh Menu
        player.closeInventory();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            plugin.getCalendarMenuManager().openCalendarMenu(player, calendarId);
        }, 1L);
    }

    public Map<String, Calendar> getCalendars() {
        return calendars;
    }
}
