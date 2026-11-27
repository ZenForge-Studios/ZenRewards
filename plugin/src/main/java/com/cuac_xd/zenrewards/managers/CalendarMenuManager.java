package com.cuac_xd.zenrewards.managers;

import com.cuac_xd.zenrewards.ZenRewards;
import com.cuac_xd.zenrewards.models.Calendar;
import com.cuac_xd.zenrewards.models.CalendarDay;
import com.cuac_xd.zenrewards.utils.ChatUtils;
import com.cuac_xd.zenrewards.utils.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class CalendarMenuManager {

    private final ZenRewards plugin;

    public CalendarMenuManager(ZenRewards plugin) {
        this.plugin = plugin;
    }

    public void openCalendarMenu(Player player, String calendarId) {
        // Safe check: is calendars module enabled?
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.calendars", true)) {
            plugin.getConfigManager().sendMessage(player, "feature-disabled");
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        Calendar calendar = plugin.getCalendarManager().getCalendar(calendarId);
        if (calendar == null) {
            plugin.getConfigManager().sendMessage(player, "calendar-not-found", "{calendar}", calendarId);
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        String title = ChatUtils.colorize(calendar.getTitle());
        int rows = calendar.getRows();
        com.cuac_xd.zenrewards.inventories.MenuHolders.CalendarMenuHolder holder = new com.cuac_xd.zenrewards.inventories.MenuHolders.CalendarMenuHolder(calendarId);
        Inventory inv = Bukkit.createInventory(holder, rows * 9, title);
        holder.setInventory(inv);

        populateInventory(player, inv, calendarId);

        player.openInventory(inv);
        plugin.getConfigManager().playSound(player, "open");
        plugin.getMenuManager().startUpdateTask(player);
    }

    public void populateInventory(Player player, Inventory inv, String calendarId) {
        Calendar calendar = plugin.getCalendarManager().getCalendar(calendarId);
        if (calendar == null) return;

        ConfigurationSection fullConfig = calendar.getFullConfig();

        // 1. Fill background
        if (fullConfig.isConfigurationSection("filler_item")) {
            ItemStack filler = new ItemBuilder(fullConfig.getConfigurationSection("filler_item")).build();
            for (int i = 0; i < inv.getSize(); i++) {
                inv.setItem(i, filler);
            }
        }

        // 2. Place calendar days
        List<Integer> rewardSlots = calendar.getRewardSlots();
        List<Integer> dayKeys = new ArrayList<>(calendar.getDays().keySet());

        LocalDate today = LocalDate.now();

        for (int i = 0; i < rewardSlots.size() && i < dayKeys.size(); i++) {
            int dayNum = dayKeys.get(i);
            int slot = rewardSlots.get(i);

            CalendarDay calendarDay = calendar.getDays().get(dayNum);
            ConfigurationSection itemAppearanceConfig;

            boolean claimed = plugin.getDatabaseManager().hasClaimedCalendarDay(player.getUniqueId(), calendar.getId(), dayNum);
            
            LocalDate targetDate = null;
            if (calendarDay != null) {
                try {
                    targetDate = LocalDate.parse(calendarDay.getDateString(), DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                } catch (DateTimeParseException ignored) {}
            }

            if (calendarDay == null) {
                itemAppearanceConfig = fullConfig.getConfigurationSection("reward_item.unconfigured");
            } else if (claimed) {
                itemAppearanceConfig = fullConfig.getConfigurationSection("reward_item.claimed");
            } else if (targetDate != null && (today.isEqual(targetDate) || (today.isAfter(targetDate) && calendar.isAllowPastClaims()))) {
                itemAppearanceConfig = fullConfig.getConfigurationSection("reward_item.claimable");
            } else {
                itemAppearanceConfig = fullConfig.getConfigurationSection("reward_item.locked");
            }

            if (itemAppearanceConfig == null) continue;

            ItemStack item = new ItemBuilder(itemAppearanceConfig).build();
            ItemMeta meta = item.getItemMeta();

            String dateStr = calendarDay != null ? calendarDay.getDateString() : "";

            if (meta.hasDisplayName()) {
                meta.setDisplayName(meta.getDisplayName()
                        .replace("{day}", String.valueOf(dayNum))
                        .replace("{date}", dateStr));
            }

            if (meta.hasLore()) {
                List<String> finalLore = new ArrayList<>();
                for (String line : meta.getLore()) {
                    if (line.contains("{reward_lore}") && calendarDay != null) {
                        List<String> rewardLore = calendarDay.getDisplayConfig().getStringList("lore");
                        for (String rewardLine : rewardLore) {
                            finalLore.add(ChatUtils.colorize(rewardLine));
                        }
                    } else {
                        finalLore.add(line
                                .replace("{day}", String.valueOf(dayNum))
                                .replace("{date}", dateStr));
                    }
                }
                meta.setLore(finalLore);
            }

            item.setItemMeta(meta);
            inv.setItem(slot, item);
        }

        // 3. Place other items
        ConfigurationSection otherItemsSection = fullConfig.getConfigurationSection("other_items");
        if (otherItemsSection != null) {
            for (String key : otherItemsSection.getKeys(false)) {
                ConfigurationSection itemConfig = otherItemsSection.getConfigurationSection(key);
                int slot = itemConfig.getInt("slot");
                ItemStack item = new ItemBuilder(itemConfig).build();
                inv.setItem(slot, item);
            }
        }
    }
}
