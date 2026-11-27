package com.cuac_xd.zenrewards.models;

import org.bukkit.configuration.ConfigurationSection;
import java.util.List;

public class CalendarDay {

    private final int day;
    private final String dateString;
    private final List<String> commands;
    private final ConfigurationSection displayConfig;

    public CalendarDay(int day, String dateString, List<String> commands, ConfigurationSection displayConfig) {
        this.day = day;
        this.dateString = dateString;
        this.commands = commands;
        this.displayConfig = displayConfig;
    }

    public int getDay() { return day; }
    public String getDateString() { return dateString; }
    public List<String> getCommands() { return commands; }
    public ConfigurationSection getDisplayConfig() { return displayConfig; }
}
