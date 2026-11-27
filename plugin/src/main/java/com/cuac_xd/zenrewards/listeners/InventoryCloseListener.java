package com.cuac_xd.zenrewards.listeners;

import com.cuac_xd.zenrewards.ZenRewards;
import com.cuac_xd.zenrewards.utils.ChatUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;

public class InventoryCloseListener implements Listener {

    private final ZenRewards plugin;

    public InventoryCloseListener(ZenRewards plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player) {
            Player player = (Player) event.getPlayer();
            org.bukkit.inventory.InventoryHolder holder = event.getInventory().getHolder();
            if (holder instanceof com.cuac_xd.zenrewards.inventories.MenuHolders.RewardsMenuHolder
                    || holder instanceof com.cuac_xd.zenrewards.inventories.MenuHolders.StreakMenuHolder
                    || holder instanceof com.cuac_xd.zenrewards.inventories.MenuHolders.PlaytimeMenuHolder
                    || holder instanceof com.cuac_xd.zenrewards.inventories.MenuHolders.ReferralMenuHolder
                    || holder instanceof com.cuac_xd.zenrewards.inventories.MenuHolders.CalendarMenuHolder
                    || holder instanceof com.cuac_xd.zenrewards.inventories.MenuHolders.DailyGiftsMenuHolder) {
                plugin.getMenuManager().cancelUpdateTask(player);
            }
        }
    }
}