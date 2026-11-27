package com.cuac_xd.zenrewards.managers;

import com.cuac_xd.zenrewards.ZenRewards;
import com.cuac_xd.zenrewards.models.PlayerData;
import com.cuac_xd.zenrewards.models.PlaytimeReward;
import com.cuac_xd.zenrewards.utils.ChatUtils;
import com.cuac_xd.zenrewards.utils.ItemBuilder;
import com.cuac_xd.zenrewards.utils.TimeUtils;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class PlaytimeMenuManager {

    private final ZenRewards plugin;
    private FileConfiguration playtimeMenuConfig;

    public PlaytimeMenuManager(ZenRewards plugin) {
        this.plugin = plugin;
        loadMenuConfig();
    }

    public void loadMenuConfig() {
        File menuFile = new File(plugin.getDataFolder(), "menus/playtime-menu.yml");
        if (!menuFile.exists()) {
            plugin.saveResource("menus/playtime-menu.yml", false);
        }
        this.playtimeMenuConfig = plugin.getConfigManager().loadYamlWithUTF8(menuFile);
    }

    public void openPlaytimeMenu(Player player) {
        // Safe check: is playtime feature enabled?
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.playtime", true)) {
            plugin.getConfigManager().sendMessage(player, "feature-disabled");
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        String title = ChatUtils.colorize(playtimeMenuConfig.getString("title"));
        int rows = playtimeMenuConfig.getInt("rows", 4);
        com.cuac_xd.zenrewards.inventories.MenuHolders.PlaytimeMenuHolder holder = new com.cuac_xd.zenrewards.inventories.MenuHolders.PlaytimeMenuHolder();
        Inventory inv = Bukkit.createInventory(holder, rows * 9, title);
        holder.setInventory(inv);

        populateInventory(player, inv);

        player.openInventory(inv);
        plugin.getConfigManager().playSound(player, "open");
        plugin.getMenuManager().startUpdateTask(player);
    }

    public void populateInventory(Player player, Inventory inv) {
        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
        long totalPlaytime = data.getTotalPlaytime();
        String formattedPlaytime = TimeUtils.formatDuration(totalPlaytime);

        // 1. Fill background
        if (playtimeMenuConfig.isConfigurationSection("filler_item")) {
            ItemStack filler = new ItemBuilder(playtimeMenuConfig.getConfigurationSection("filler_item")).build();
            for (int i = 0; i < inv.getSize(); i++) {
                inv.setItem(i, filler);
            }
        }

        // 2. Place playtime milestone rewards
        List<Integer> rewardSlots = playtimeMenuConfig.getIntegerList("reward_slots");
        List<String> rewardKeys = new ArrayList<>(plugin.getPlaytimeManager().getPlaytimeRewards().keySet());

        for (int i = 0; i < rewardSlots.size() && i < rewardKeys.size(); i++) {
            String timeKey = rewardKeys.get(i);
            int slot = rewardSlots.get(i);

            PlaytimeReward reward = plugin.getPlaytimeManager().getPlaytimeRewards().get(timeKey);
            ConfigurationSection itemAppearanceConfig;

            String cooldownKey = "playtime_" + timeKey;
            long cooldownEnd = data.getCooldown(cooldownKey);

            if (reward == null) {
                itemAppearanceConfig = playtimeMenuConfig.getConfigurationSection("reward_item.unconfigured");
            } else if (cooldownEnd == -1L) {
                itemAppearanceConfig = playtimeMenuConfig.getConfigurationSection("reward_item.claimed");
            } else if (totalPlaytime >= reward.getMilestoneMillis()) {
                itemAppearanceConfig = playtimeMenuConfig.getConfigurationSection("reward_item.claimable");
            } else {
                itemAppearanceConfig = playtimeMenuConfig.getConfigurationSection("reward_item.locked");
            }

            if (itemAppearanceConfig == null) continue;

            ItemStack item = new ItemBuilder(itemAppearanceConfig).build();
            ItemMeta meta = item.getItemMeta();

            if (meta.hasDisplayName()) {
                meta.setDisplayName(meta.getDisplayName().replace("{time}", timeKey));
            }

            if (meta.hasLore()) {
                List<String> finalLore = new ArrayList<>();
                for (String line : meta.getLore()) {
                    if (line.contains("{reward_lore}") && reward != null) {
                        List<String> rewardLore = reward.getDisplayConfig().getStringList("lore");
                        for (String rewardLine : rewardLore) {
                            finalLore.add(ChatUtils.colorize(rewardLine));
                        }
                    } else {
                        finalLore.add(line.replace("{time}", timeKey).replace("{player_playtime}", formattedPlaytime));
                    }
                }
                meta.setLore(finalLore);
            }

            item.setItemMeta(meta);
            inv.setItem(slot, item);
        }

        // 3. Place other items
        ConfigurationSection otherItemsSection = playtimeMenuConfig.getConfigurationSection("other_items");
        if (otherItemsSection != null) {
            for (String key : otherItemsSection.getKeys(false)) {
                ConfigurationSection itemConfig = otherItemsSection.getConfigurationSection(key);
                int slot = itemConfig.getInt("slot");
                ItemStack item = new ItemBuilder(itemConfig).build();
                inv.setItem(slot, item);
            }
        }
    }

    public FileConfiguration getPlaytimeMenuConfig() {
        return playtimeMenuConfig;
    }
}
