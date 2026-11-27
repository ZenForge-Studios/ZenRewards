package com.cuac_xd.zenrewards.tasks;

import com.cuac_xd.zenrewards.ZenRewards;
import com.cuac_xd.zenrewards.inventories.MenuHolders;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.scheduler.BukkitRunnable;

public class MenuUpdateTask extends BukkitRunnable {

    private final ZenRewards plugin;
    private final Player player;

    public MenuUpdateTask(ZenRewards plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    @Override
    public void run() {
        if (player == null || !player.isOnline() || player.getOpenInventory() == null) {
            this.cancel();
            return;
        }

        Inventory openInventory = player.getOpenInventory().getTopInventory();
        if (openInventory == null) {
            this.cancel();
            return;
        }

        InventoryHolder holder = openInventory.getHolder();
        if (holder == null) {
            this.cancel();
            plugin.getMenuManager().cancelUpdateTask(player);
            return;
        }

        if (holder instanceof MenuHolders.RewardsMenuHolder) {
            plugin.getMenuManager().populateInventory(player, openInventory);
        } else if (holder instanceof MenuHolders.StreakMenuHolder) {
            plugin.getStreakMenuManager().populateInventory(player, openInventory);
        } else if (holder instanceof MenuHolders.PlaytimeMenuHolder) {
            plugin.getPlaytimeMenuManager().populateInventory(player, openInventory);
        } else if (holder instanceof MenuHolders.ReferralMenuHolder) {
            plugin.getReferralMenuManager().populateInventory(player, openInventory);
        } else if (holder instanceof MenuHolders.DailyGiftsMenuHolder) {
            plugin.getDailyGiftsManager().populateInventory(player, openInventory);
        } else if (holder instanceof MenuHolders.CalendarMenuHolder) {
            String calendarId = ((MenuHolders.CalendarMenuHolder) holder).getCalendarId();
            plugin.getCalendarMenuManager().populateInventory(player, openInventory, calendarId);
        } else {
            // Not our inventory, cancel task
            this.cancel();
            plugin.getMenuManager().cancelUpdateTask(player);
        }
    }
}