package com.cuac_xd.zenrewards.models;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Calendar {

    private final String id;
    private final String title;
    private final int rows;
    private final boolean allowPastClaims;
    private final List<Integer> rewardSlots;
    private final Map<Integer, CalendarDay> days = new HashMap<>();
    private final FileConfiguration fullConfig;

    public Calendar(String id, FileConfiguration config) {
        this.id = id;
        this.fullConfig = config;
        this.title = config.getString("title", "&8Calendar");
        this.rows = config.getInt("rows", 4);
        this.allowPastClaims = config.getBoolean("allow-past-claims", false);
        this.rewardSlots = config.getIntegerList("reward_slots");

        ConfigurationSection daysSection = config.getConfigurationSection("days");
        if (daysSection != null) {
            for (String dayKey : daysSection.getKeys(false)) {
                try {
                    int dayNum = Integer.parseInt(dayKey);
                    String path = "days." + dayKey;
                    String dateString = config.getString(path + ".date", "");
                    List<String> commands = config.getStringList(path + ".commands");
                    ConfigurationSection displaySection = config.getConfigurationSection(path + ".display");

                    CalendarDay calendarDay = new CalendarDay(dayNum, dateString, commands, displaySection);
                    days.put(dayNum, calendarDay);
                } catch (NumberFormatException ignored) {}
            }
        }
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public int getRows() { return rows; }
    public boolean isAllowPastClaims() { return allowPastClaims; }
    public List<Integer> getRewardSlots() { return rewardSlots; }
    public Map<Integer, CalendarDay> getDays() { return days; }
    public FileConfiguration getFullConfig() { return fullConfig; }
}
