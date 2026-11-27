package com.cuac_xd.zenrewards.managers;

import com.cuac_xd.zenrewards.ZenRewards;
import com.cuac_xd.zenrewards.models.PendingReward;
import com.cuac_xd.zenrewards.utils.ChatUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class PendingMenuManager {

    private final ZenRewards plugin;

    public PendingMenuManager(ZenRewards plugin) {
        this.plugin = plugin;
    }

    public void openPendingMenu(Player player) {
        // Load pending rewards asynchronously from DB
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            List<PendingReward> rewards = plugin.getDatabaseManager().getPendingRewards(player.getUniqueId());

            // Open inventory synchronously
            Bukkit.getScheduler().runTask(plugin, () -> {
                FileConfiguration msgConfig = plugin.getConfigManager().getMessagesConfig();
                String title = ChatUtils.colorize(msgConfig.getString("pending-gui-title", "&8Pending Rewards"));
                com.cuac_xd.zenrewards.inventories.MenuHolders.PendingRewardsMenuHolder holder = new com.cuac_xd.zenrewards.inventories.MenuHolders.PendingRewardsMenuHolder();
                Inventory inv = Bukkit.createInventory(holder, 36, title);
                holder.setInventory(inv);

                // Fill inventory with standard filler items
                ItemStack filler = plugin.getVersionAdapter().createItemStack("STAINED_GLASS_PANE", (byte) 15);
                ItemMeta fMeta = filler.getItemMeta();
                if (fMeta != null) {
                    fMeta.setDisplayName(" ");
                    filler.setItemMeta(fMeta);
                }
                for (int i = 0; i < inv.getSize(); i++) {
                    inv.setItem(i, filler);
                }

                // Render pending rewards inside slots 10 to 16, 19 to 25
                int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
                int idx = 0;

                String nameFormat = msgConfig.getString("pending-item-name", "&a&l{title}");
                List<String> rawLore = msgConfig.getStringList("pending-item-lore");
                if (rawLore == null || rawLore.isEmpty()) {
                    rawLore = new ArrayList<>();
                    rawLore.add("&7Claim your pending offline reward.");
                    rawLore.add("");
                    rawLore.add("&e▶ Click to claim!");
                }

                for (PendingReward reward : rewards) {
                    if (idx >= slots.length) break;

                    ItemStack item = new ItemStack(Material.CHEST);
                    ItemMeta meta = item.getItemMeta();
                    if (meta != null) {
                        meta.setDisplayName(ChatUtils.colorize(nameFormat.replace("{title}", reward.getTitle())));
                        List<String> lore = new ArrayList<>();
                        for (String l : rawLore) {
                            lore.add(ChatUtils.colorize(l.replace("{title}", reward.getTitle())));
                        }
                        meta.setLore(lore);
                        item.setItemMeta(meta);
                    }

                    inv.setItem(slots[idx], item);
                    idx++;
                }

                // Add Return to Main Menu item at slot 31
                ItemStack backItem = new ItemStack(Material.BARRIER);
                ItemMeta bMeta = backItem.getItemMeta();
                if (bMeta != null) {
                    String backName = msgConfig.getString("pending-back-name", "&c&lGo Back");
                    bMeta.setDisplayName(ChatUtils.colorize(backName));
                    List<String> bLore = msgConfig.getStringList("pending-back-lore");
                    if (bLore == null || bLore.isEmpty()) {
                        bLore = new ArrayList<>();
                        bLore.add("&7Return to main menu.");
                    }
                    List<String> colorLore = new ArrayList<>();
                    for (String bl : bLore) {
                        colorLore.add(ChatUtils.colorize(bl));
                    }
                    bMeta.setLore(colorLore);
                    backItem.setItemMeta(bMeta);
                }
                inv.setItem(31, backItem);

                player.openInventory(inv);
                plugin.getConfigManager().playSound(player, "open");
            });
        });
    }

    public void handleMenuClick(Player player, int slot) {
        // Run database queries asynchronously
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            List<PendingReward> rewards = plugin.getDatabaseManager().getPendingRewards(player.getUniqueId());

            Bukkit.getScheduler().runTask(plugin, () -> {
                if (slot == 31) {
                    plugin.getMenuManager().openRewardsMenu(player);
                    return;
                }

                int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
                int matchIdx = -1;
                for (int i = 0; i < slots.length; i++) {
                    if (slots[i] == slot) {
                        matchIdx = i;
                        break;
                    }
                }

                if (matchIdx >= 0 && matchIdx < rewards.size()) {
                    PendingReward r = rewards.get(matchIdx);

                    // Execute command safely on main thread
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), r.getCommand().replace("%player%", player.getName()));

                    // Delete asynchronously
                    Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                        plugin.getDatabaseManager().removePendingReward(r.getId());

                        // Re-open/refresh menu
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            plugin.getConfigManager().sendMessage(player, "pending-claimed", "{reward}", r.getTitle());
                            plugin.getConfigManager().playSound(player, "success");
                            openPendingMenu(player);
                        });
                    });
                }
            });
        });
    }
}
