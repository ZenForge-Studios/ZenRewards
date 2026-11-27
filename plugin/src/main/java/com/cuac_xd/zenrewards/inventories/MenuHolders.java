package com.cuac_xd.zenrewards.inventories;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class MenuHolders {
    
    public static class RewardsMenuHolder implements InventoryHolder {
        private Inventory inventory;
        
        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }
        
        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
    
    public static class StreakMenuHolder implements InventoryHolder {
        private Inventory inventory;
        
        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }
        
        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
    
    public static class PlaytimeMenuHolder implements InventoryHolder {
        private Inventory inventory;
        
        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }
        
        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
    
    public static class ReferralMenuHolder implements InventoryHolder {
        private Inventory inventory;
        
        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }
        
        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
    
    public static class CalendarMenuHolder implements InventoryHolder {
        private final String calendarId;
        private Inventory inventory;
        
        public CalendarMenuHolder(String calendarId) {
            this.calendarId = calendarId;
        }
        
        public String getCalendarId() {
            return calendarId;
        }
        
        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }
        
        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
    
    public static class DailyGiftsMenuHolder implements InventoryHolder {
        private Inventory inventory;
        
        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }
        
        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
    
    public static class PendingRewardsMenuHolder implements InventoryHolder {
        private Inventory inventory;
        
        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }
        
        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
