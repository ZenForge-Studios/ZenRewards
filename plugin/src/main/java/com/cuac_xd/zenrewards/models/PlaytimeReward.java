package com.cuac_xd.zenrewards.models;

import org.bukkit.configuration.ConfigurationSection;
import java.util.List;

public class PlaytimeReward {

    private final String timeString;
    private final long milestoneMillis;
    private final List<String> commands;
    private final ConfigurationSection displayConfig;

    public PlaytimeReward(String timeString, long milestoneMillis, List<String> commands, ConfigurationSection displayConfig) {
        this.timeString = timeString;
        this.milestoneMillis = milestoneMillis;
        this.commands = commands;
        this.displayConfig = displayConfig;
    }

    public String getTimeString() { return timeString; }
    public long getMilestoneMillis() { return milestoneMillis; }
    public List<String> getCommands() { return commands; }
    public ConfigurationSection getDisplayConfig() { return displayConfig; }
}
