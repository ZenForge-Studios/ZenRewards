package com.cuac_xd.zenrewards.listeners;

import com.cuac_xd.zenrewards.ZenRewards;
import com.cuac_xd.zenrewards.models.PlayerData;
import com.cuac_xd.zenrewards.models.StreakReward;
import com.cuac_xd.zenrewards.models.DailyGiftsState;
import com.cuac_xd.zenrewards.inventories.MenuHolders;
import com.cuac_xd.zenrewards.utils.ChatUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.ArrayList;
import java.util.List;

public class InventoryClickListener implements Listener {

    private final ZenRewards plugin;

    public InventoryClickListener(ZenRewards plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;

        Player player = (Player) event.getWhoClicked();
        Inventory clickedInventory = event.getClickedInventory();
        if (clickedInventory == null) return;
        
        Inventory topInventory = player.getOpenInventory().getTopInventory();
        InventoryHolder holder = topInventory != null ? topInventory.getHolder() : null;

        if (holder instanceof MenuHolders.RewardsMenuHolder
                || holder instanceof MenuHolders.StreakMenuHolder
                || holder instanceof MenuHolders.PlaytimeMenuHolder
                || holder instanceof MenuHolders.ReferralMenuHolder
                || holder instanceof MenuHolders.CalendarMenuHolder
                || holder instanceof MenuHolders.DailyGiftsMenuHolder
                || holder instanceof MenuHolders.PendingRewardsMenuHolder) {
            
            if (clickedInventory == topInventory) {
                event.setCancelled(true);
                if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) {
                    return;
                }
                
                if (holder instanceof MenuHolders.RewardsMenuHolder) {
                    handleRewardsMenuClick(player, event.getSlot());
                } else if (holder instanceof MenuHolders.StreakMenuHolder) {
                    handleStreakMenuClick(player, event.getSlot());
                } else if (holder instanceof MenuHolders.PlaytimeMenuHolder) {
                    handlePlaytimeMenuClick(player, event.getSlot());
                } else if (holder instanceof MenuHolders.ReferralMenuHolder) {
                    handleReferralsMenuClick(player, event.getSlot());
                } else if (holder instanceof MenuHolders.DailyGiftsMenuHolder) {
                    handleDailyGiftsMenuClick(player, event.getSlot());
                } else if (holder instanceof MenuHolders.PendingRewardsMenuHolder) {
                    plugin.getPendingMenuManager().handleMenuClick(player, event.getSlot());
                } else if (holder instanceof MenuHolders.CalendarMenuHolder) {
                    String calendarId = ((MenuHolders.CalendarMenuHolder) holder).getCalendarId();
                    handleCalendarMenuClick(player, calendarId, event.getSlot());
                }
            } else {
                if (event.isShiftClick()) {
                    event.setCancelled(true);
                }
            }
        }
    }

    private void handleRewardsMenuClick(Player player, int clickedSlot) {
        ConfigurationSection itemsSection = plugin.getConfigManager().getMenuConfig().getConfigurationSection("items");
        if (itemsSection == null) return;

        ConfigurationSection clickedItemSection = itemsSection.getKeys(false).stream()
                .map(itemsSection::getConfigurationSection)
                .filter(section -> section != null && section.getInt("slot") == clickedSlot)
                .findFirst().orElse(null);

        if (clickedItemSection == null) return;

        String rewardId = clickedItemSection.getString("reward_id");
        if (rewardId != null) {
            plugin.getRewardManager().claimReward(player, rewardId);
            refreshMenu(player, "rewards");
            return;
        }

        String permission = clickedItemSection.getString("permission");
        if (permission != null && !permission.isEmpty() && !player.hasPermission(permission)) {
            plugin.getConfigManager().sendMessage(player, "no-permission");
            plugin.getConfigManager().playSound(player, "fail");
            return; // ¡Acción detenida!
        }

        String type = clickedItemSection.getString("type");
        if (type != null && !type.isEmpty()) {
            PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
            if (type.equalsIgnoreCase("OPTION_TOGGLE_NOTIFICATIONS")) {
                data.setNotificationsEnabled(!data.hasNotificationsEnabled());
                plugin.getConfigManager().sendMessage(player, data.hasNotificationsEnabled() ? "notifications-on" : "notifications-off");
            } else if (type.equalsIgnoreCase("OPTION_TOGGLE_AUTOCLAIM")) {
                data.setAutoClaimEnabled(!data.hasAutoClaimEnabled());
                plugin.getConfigManager().sendMessage(player, data.hasAutoClaimEnabled() ? "autoclaim-on" : "autoclaim-off");
            }
            plugin.getConfigManager().playSound(player, "success");
            refreshMenu(player, "rewards");
            return;
        }

        List<String> commands = clickedItemSection.getStringList("commands");
        if (!commands.isEmpty()) {
            commands.forEach(command -> executeCommand(player, command));
        }
    }

    private void handleStreakMenuClick(Player player, int clickedSlot) {
        List<Integer> rewardSlots = plugin.getStreakMenuManager().getStreakMenuConfig().getIntegerList("reward_slots");
        if (rewardSlots.contains(clickedSlot)) {
            int day = rewardSlots.indexOf(clickedSlot) + 1;
            PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());

            if (day > data.getLastStreakClaimedDay() && day <= data.getConnectionStreak()) {
                StreakReward reward = plugin.getStreakManager().getRewardForDay(day);
                if (reward != null) {
                    reward.getCommands().forEach(cmd -> {
                        String processedCmd = cmd.replace("%player%", player.getName());
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), processedCmd);
                    });

                    data.setLastStreakClaimedDay(day);

                    String claimMessage = plugin.getStreakManager().getStreaksConfig().getString("claim-message", "%prefix%&aRecompensa de racha reclamada!");
                    claimMessage = claimMessage.replace("{day}", String.valueOf(day));
                    plugin.getConfigManager().sendMessage(player, "custom", "{message}", claimMessage); // Enviamos como mensaje custom

                    plugin.getEffectsManager().playClaimEffects(player, "Day " + day + " Streak");
                    java.util.Map<String, String> placeholders = new java.util.HashMap<>();
                    placeholders.put("%player%", player.getName());
                    placeholders.put("%streak%", String.valueOf(day));
                    plugin.getDiscordWebhookManager().sendEventWebhook("streak-milestone", placeholders);

                    refreshMenu(player, "streak");
                }
            } else {
                plugin.getConfigManager().playSound(player, "fail");
            }
            return;
        }

        ConfigurationSection otherItemsSection = plugin.getStreakMenuManager().getStreakMenuConfig().getConfigurationSection("other_items");
        if (otherItemsSection != null) {
            for (String key : otherItemsSection.getKeys(false)) {
                if (otherItemsSection.getInt(key + ".slot") == clickedSlot) {
                    List<String> commands = otherItemsSection.getStringList(key + ".commands");
                    if (!commands.isEmpty()) {
                        commands.forEach(command -> executeCommand(player, command));
                    }
                    return;
                }
            }
        }
    }

    private void handlePlaytimeMenuClick(Player player, int clickedSlot) {
        List<Integer> rewardSlots = plugin.getPlaytimeMenuManager().getPlaytimeMenuConfig().getIntegerList("reward_slots");
        List<String> rewardKeys = new ArrayList<>(plugin.getPlaytimeManager().getPlaytimeRewards().keySet());

        if (rewardSlots.contains(clickedSlot)) {
            int index = rewardSlots.indexOf(clickedSlot);
            if (index < rewardKeys.size()) {
                String rewardId = rewardKeys.get(index);
                plugin.getPlaytimeManager().claimPlaytimeReward(player, rewardId);
            }
            return;
        }

        ConfigurationSection otherItemsSection = plugin.getPlaytimeMenuManager().getPlaytimeMenuConfig().getConfigurationSection("other_items");
        if (otherItemsSection != null) {
            for (String key : otherItemsSection.getKeys(false)) {
                if (otherItemsSection.getInt(key + ".slot") == clickedSlot) {
                    List<String> commands = otherItemsSection.getStringList(key + ".commands");
                    if (!commands.isEmpty()) {
                        commands.forEach(command -> executeCommand(player, command));
                    }
                    return;
                }
            }
        }
    }

    private void handleCalendarMenuClick(Player player, String calendarId, int clickedSlot) {
        com.cuac_xd.zenrewards.models.Calendar calendar = plugin.getCalendarManager().getCalendar(calendarId);
        if (calendar == null) return;

        List<Integer> rewardSlots = calendar.getRewardSlots();
        List<Integer> dayKeys = new ArrayList<>(calendar.getDays().keySet());

        if (rewardSlots.contains(clickedSlot)) {
            int index = rewardSlots.indexOf(clickedSlot);
            if (index < dayKeys.size()) {
                int day = dayKeys.get(index);
                plugin.getCalendarManager().claimCalendarDay(player, calendarId, day);
            }
            return;
        }

        ConfigurationSection otherItemsSection = calendar.getFullConfig().getConfigurationSection("other_items");
        if (otherItemsSection != null) {
            for (String key : otherItemsSection.getKeys(false)) {
                if (otherItemsSection.getInt(key + ".slot") == clickedSlot) {
                    List<String> commands = otherItemsSection.getStringList(key + ".commands");
                    if (!commands.isEmpty()) {
                        commands.forEach(command -> executeCommand(player, command));
                    }
                    return;
                }
            }
        }
    }

    private void handleReferralsMenuClick(Player player, int clickedSlot) {
        List<Integer> rewardSlots = plugin.getReferralMenuManager().getReferralsMenuConfig().getIntegerList("reward_slots");
        List<String> milestoneKeys = new ArrayList<>(plugin.getReferralManager().getReferralsConfig().getConfigurationSection("milestones").getKeys(false));

        if (rewardSlots.contains(clickedSlot)) {
            int index = rewardSlots.indexOf(clickedSlot);
            if (index < milestoneKeys.size()) {
                int milestoneCount = Integer.parseInt(milestoneKeys.get(index));
                plugin.getReferralManager().claimMilestone(player, milestoneCount);
            }
            return;
        }

        ConfigurationSection otherItemsSection = plugin.getReferralMenuManager().getReferralsMenuConfig().getConfigurationSection("other_items");
        if (otherItemsSection != null) {
            for (String key : otherItemsSection.getKeys(false)) {
                if (otherItemsSection.getInt(key + ".slot") == clickedSlot) {
                    List<String> commands = otherItemsSection.getStringList(key + ".commands");
                    if (!commands.isEmpty()) {
                        commands.forEach(command -> executeCommand(player, command));
                    }
                    return;
                }
            }
        }
    }

    private void handleDailyGiftsMenuClick(Player player, int clickedSlot) {
        List<Integer> rewardSlots = plugin.getDailyGiftsManager().getDailyGiftsMenuConfig().getIntegerList("reward_slots");
        
        if (rewardSlots.contains(clickedSlot)) {
            int giftNum = rewardSlots.indexOf(clickedSlot) + 1;
            DailyGiftsState state = plugin.getDailyGiftsManager().getPlayerState(player.getUniqueId());
            int giftsClaimed = state.getGiftsClaimed();
            
            if (giftNum == giftsClaimed + 1) {
                plugin.getDailyGiftsManager().claimNextGift(player);
            } else {
                plugin.getConfigManager().playSound(player, "fail");
            }
            return;
        }

        ConfigurationSection otherItemsSection = plugin.getDailyGiftsManager().getDailyGiftsMenuConfig().getConfigurationSection("other_items");
        if (otherItemsSection != null) {
            for (String key : otherItemsSection.getKeys(false)) {
                if (otherItemsSection.getInt(key + ".slot") == clickedSlot) {
                    List<String> commands = otherItemsSection.getStringList(key + ".commands");
                    if (!commands.isEmpty()) {
                        commands.forEach(command -> executeCommand(player, command));
                    }
                    return;
                }
            }
        }
    }

    // Métodos de ayuda
    private void refreshMenu(Player player, String menuType) {
        Inventory topInv = player.getOpenInventory().getTopInventory();
        if (topInv == null) return;
        
        if (menuType.equals("rewards") && topInv.getHolder() instanceof MenuHolders.RewardsMenuHolder) {
            plugin.getMenuManager().populateInventory(player, topInv);
        } else if (menuType.equals("streak") && topInv.getHolder() instanceof MenuHolders.StreakMenuHolder) {
            plugin.getStreakMenuManager().populateInventory(player, topInv);
        } else if (menuType.equals("playtime") && topInv.getHolder() instanceof MenuHolders.PlaytimeMenuHolder) {
            plugin.getPlaytimeMenuManager().populateInventory(player, topInv);
        } else if (menuType.equals("referrals") && topInv.getHolder() instanceof MenuHolders.ReferralMenuHolder) {
            plugin.getReferralMenuManager().populateInventory(player, topInv);
        } else if (menuType.equals("dailygifts") && topInv.getHolder() instanceof MenuHolders.DailyGiftsMenuHolder) {
            plugin.getDailyGiftsManager().populateInventory(player, topInv);
        } else if (menuType.startsWith("calendar:") && topInv.getHolder() instanceof MenuHolders.CalendarMenuHolder) {
            String calendarId = ((MenuHolders.CalendarMenuHolder) topInv.getHolder()).getCalendarId();
            plugin.getCalendarMenuManager().populateInventory(player, topInv, calendarId);
        }
    }

    private void executeCommand(Player player, String command) {
        if (command.equalsIgnoreCase("[close]")) {
            player.closeInventory();
        } else if (command.toLowerCase().startsWith("[player]")) {
            player.performCommand(command.substring(8).trim());
        } else if (command.toLowerCase().startsWith("[console]")) {
            String consoleCmd = command.substring(9).trim().replace("%player%", player.getName());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), consoleCmd);
        }
    }
}