package com.cuac_xd.zenrewards.managers;

import com.cuac_xd.zenrewards.ZenRewards;
import com.cuac_xd.zenrewards.models.DailyGiftsState;
import com.cuac_xd.zenrewards.inventories.MenuHolders;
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
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class DailyGiftsManager {

    private final ZenRewards plugin;
    private FileConfiguration dailyGiftsConfig;
    private FileConfiguration dailyGiftsMenuConfig;

    private final Map<UUID, DailyGiftsState> playerStates = new ConcurrentHashMap<>();

    public DailyGiftsManager(ZenRewards plugin) {
        this.plugin = plugin;
        loadConfigs();
    }

    public void loadConfigs() {
        File giftsFile = new File(plugin.getDataFolder(), "daily-gifts.yml");
        if (!giftsFile.exists()) {
            plugin.saveResource("daily-gifts.yml", false);
        }
        this.dailyGiftsConfig = plugin.getConfigManager().loadYamlWithUTF8(giftsFile);

        File menuFile = new File(plugin.getDataFolder(), "menus/daily-gifts-menu.yml");
        if (!menuFile.exists()) {
            plugin.saveResource("menus/daily-gifts-menu.yml", false);
        }
        this.dailyGiftsMenuConfig = plugin.getConfigManager().loadYamlWithUTF8(menuFile);
    }

    public DailyGiftsState getPlayerState(UUID uuid) {
        return playerStates.computeIfAbsent(uuid, k -> plugin.getDatabaseManager().loadDailyGiftsState(k));
    }

    public void savePlayerState(UUID uuid) {
        DailyGiftsState state = playerStates.get(uuid);
        if (state != null) {
            plugin.getDatabaseManager().saveDailyGiftsState(state);
        }
    }

    public void unloadPlayer(UUID uuid) {
        savePlayerState(uuid);
        playerStates.remove(uuid);
    }

    public void saveAll() {
        playerStates.keySet().forEach(this::savePlayerState);
    }

    public FileConfiguration getDailyGiftsConfig() {
        return dailyGiftsConfig;
    }

    public FileConfiguration getDailyGiftsMenuConfig() {
        return dailyGiftsMenuConfig;
    }

    public int getTotalGifts() {
        ConfigurationSection section = dailyGiftsConfig.getConfigurationSection("gifts");
        return section != null ? section.getKeys(false).size() : 0;
    }

    public void checkAndResetCycle(UUID uuid) {
        DailyGiftsState state = getPlayerState(uuid);
        int totalGifts = getTotalGifts();

        if (state.getGiftsClaimed() >= totalGifts) {
            long cycleCooldown = TimeUtils.parseTime(dailyGiftsConfig.getString("cycle_cooldown", "24h"));
            long nextCycleTime = state.getLastClaimTime() + cycleCooldown;

            if (System.currentTimeMillis() >= nextCycleTime) {
                DailyGiftsState newState = new DailyGiftsState(uuid, 0, 0L, 0L);
                playerStates.put(uuid, newState);
                plugin.getDatabaseManager().saveDailyGiftsState(newState);
            }
        }
    }

    public void openDailyGiftsMenu(Player player) {
        // Safe check module
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.daily_gifts", true)) {
            plugin.getConfigManager().sendMessage(player, "feature-disabled");
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        checkAndResetCycle(player.getUniqueId());

        String title = ChatUtils.colorize(dailyGiftsMenuConfig.getString("title", "&8Daily Gifts"));
        int rows = dailyGiftsMenuConfig.getInt("rows", 6);

        MenuHolders.DailyGiftsMenuHolder holder = new MenuHolders.DailyGiftsMenuHolder();
        Inventory inv = Bukkit.createInventory(holder, rows * 9, title);
        holder.setInventory(inv);

        populateInventory(player, inv);

        player.openInventory(inv);
        plugin.getConfigManager().playSound(player, "open");
        plugin.getMenuManager().startUpdateTask(player);
    }

    public void populateInventory(Player player, Inventory inv) {
        checkAndResetCycle(player.getUniqueId());

        // 1. Background filler
        if (dailyGiftsMenuConfig.isConfigurationSection("filler_item")) {
            ItemStack filler = new ItemBuilder(dailyGiftsMenuConfig.getConfigurationSection("filler_item")).build();
            for (int i = 0; i < inv.getSize(); i++) {
                inv.setItem(i, filler);
            }
        }

        DailyGiftsState state = getPlayerState(player.getUniqueId());
        int totalGifts = getTotalGifts();
        int giftsClaimed = state.getGiftsClaimed();

        long cooldownBetween = TimeUtils.parseTime(dailyGiftsConfig.getString("cooldown_between_gifts", "24h"));
        long nextClaimTime = state.getLastClaimTime() + cooldownBetween;
        boolean onCooldown = System.currentTimeMillis() < nextClaimTime;

        // 2. Render gifts dynamically
        ConfigurationSection giftsSec = dailyGiftsConfig.getConfigurationSection("gifts");
        List<Integer> giftSlots = dailyGiftsMenuConfig.getIntegerList("reward_slots");

        if (giftsSec != null && giftSlots != null) {
            List<String> giftKeys = new ArrayList<>(giftsSec.getKeys(false));
            // Sort keys numerically
            giftKeys.sort(Comparator.comparingInt(Integer::parseInt));

            for (int i = 0; i < giftSlots.size() && i < giftKeys.size(); i++) {
                int giftNum = i + 1;
                int slot = giftSlots.get(i);
                ConfigurationSection giftData = giftsSec.getConfigurationSection(giftKeys.get(i));

                if (giftData == null) continue;

                ConfigurationSection itemAppearance;
                if (giftNum <= giftsClaimed) {
                    itemAppearance = dailyGiftsMenuConfig.getConfigurationSection("gift_item.claimed");
                } else if (giftNum == giftsClaimed + 1) {
                    if (onCooldown) {
                        itemAppearance = dailyGiftsMenuConfig.getConfigurationSection("gift_item.cooldown");
                    } else {
                        itemAppearance = dailyGiftsMenuConfig.getConfigurationSection("gift_item.claimable");
                    }
                } else {
                    itemAppearance = dailyGiftsMenuConfig.getConfigurationSection("gift_item.locked");
                }

                if (itemAppearance == null) continue;

                // Replace custom texture / name / lore
                String texture = giftData.getString("texture");
                String displayName = giftData.getString("display_name", "&eDaily Gift #" + giftNum);

                ItemBuilder builder = new ItemBuilder(itemAppearance);
                ItemStack item = builder.build();

                // Apply custom skull texture if defined in gift data
                if (texture != null && !texture.isEmpty()) {
                    ItemMeta meta = item.getItemMeta();
                    plugin.getVersionAdapter().applyTexture(meta, texture);
                    item.setItemMeta(meta);
                }

                // Placeholders replace
                ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    if (meta.hasDisplayName()) {
                        meta.setDisplayName(ChatUtils.colorize(meta.getDisplayName()
                                .replace("{gift_num}", String.valueOf(giftNum))
                                .replace("{display_name}", displayName)));
                    }
                    if (meta.hasLore()) {
                        List<String> lore = new ArrayList<>();
                        long currentCooldown = nextClaimTime - System.currentTimeMillis();
                        String timeFormatted = TimeUtils.formatDuration(currentCooldown);

                        for (String line : meta.getLore()) {
                            lore.add(ChatUtils.colorize(line
                                    .replace("{gift_num}", String.valueOf(giftNum))
                                    .replace("{display_name}", displayName)
                                    .replace("%cooldown%", timeFormatted)));
                        }
                        meta.setLore(lore);
                    }
                    item.setItemMeta(meta);
                }

                inv.setItem(slot, item);
            }
        }

        // 3. Render Clock/Progress item and other items
        ConfigurationSection otherItems = dailyGiftsMenuConfig.getConfigurationSection("other_items");
        if (otherItems != null) {
            for (String key : otherItems.getKeys(false)) {
                ConfigurationSection sec = otherItems.getConfigurationSection(key);
                if (sec == null) continue;

                int slot = sec.getInt("slot");
                ItemBuilder builder = new ItemBuilder(sec);
                ItemStack item = builder.build();

                ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    // Replace progress placeholders
                    String progressStr = giftsClaimed + "/" + totalGifts;
                    long cycleCooldown = TimeUtils.parseTime(dailyGiftsConfig.getString("cycle_cooldown", "24h"));
                    long nextCycleReset = state.getLastClaimTime() + cycleCooldown;
                    String timeFormatted = TimeUtils.formatDuration(nextCycleReset - System.currentTimeMillis());
                    if (giftsClaimed < totalGifts) {
                        long currentCooldown = nextClaimTime - System.currentTimeMillis();
                        timeFormatted = TimeUtils.formatDuration(currentCooldown);
                    }

                    if (meta.hasDisplayName()) {
                        meta.setDisplayName(ChatUtils.colorize(meta.getDisplayName()
                                .replace("%progress%", progressStr)
                                .replace("%gifts_claimed%", String.valueOf(giftsClaimed))
                                .replace("%total_gifts%", String.valueOf(totalGifts))
                                .replace("%cooldown%", timeFormatted)));
                    }
                    if (meta.hasLore()) {
                        List<String> lore = new ArrayList<>();
                        for (String line : meta.getLore()) {
                            lore.add(ChatUtils.colorize(line
                                    .replace("%progress%", progressStr)
                                    .replace("%gifts_claimed%", String.valueOf(giftsClaimed))
                                    .replace("%total_gifts%", String.valueOf(totalGifts))
                                    .replace("%cooldown%", timeFormatted)));
                        }
                        meta.setLore(lore);
                    }
                    item.setItemMeta(meta);
                }

                inv.setItem(slot, item);
            }
        }
    }

    public void claimNextGift(Player player) {
        checkAndResetCycle(player.getUniqueId());

        DailyGiftsState state = getPlayerState(player.getUniqueId());
        int totalGifts = getTotalGifts();
        int giftsClaimed = state.getGiftsClaimed();

        if (giftsClaimed >= totalGifts) {
            long cycleCooldown = TimeUtils.parseTime(dailyGiftsConfig.getString("cycle_cooldown", "24h"));
            long nextCycleTime = state.getLastClaimTime() + cycleCooldown;
            String timeFormatted = TimeUtils.formatDuration(nextCycleTime - System.currentTimeMillis());

            plugin.getConfigManager().sendMessage(player, "dailygifts-all-claimed", "{time}", timeFormatted);
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        long cooldownBetween = TimeUtils.parseTime(dailyGiftsConfig.getString("cooldown_between_gifts", "24h"));
        long nextClaimTime = state.getLastClaimTime() + cooldownBetween;

        if (System.currentTimeMillis() < nextClaimTime) {
            String timeFormatted = TimeUtils.formatDuration(nextClaimTime - System.currentTimeMillis());
            plugin.getConfigManager().sendMessage(player, "dailygifts-cooldown", "{time}", timeFormatted);
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        int nextGiftNum = giftsClaimed + 1;
        ConfigurationSection giftsSec = dailyGiftsConfig.getConfigurationSection("gifts");
        if (giftsSec == null) return;

        ConfigurationSection giftData = giftsSec.getConfigurationSection(String.valueOf(nextGiftNum));
        if (giftData == null) {
            plugin.getConfigManager().sendMessage(player, "dailygifts-error");
            return;
        }

        // Apply state updates
        long now = System.currentTimeMillis();
        long cycleStart = state.getCycleStartTime();
        if (giftsClaimed == 0) {
            cycleStart = now;
        }

        DailyGiftsState newState = new DailyGiftsState(player.getUniqueId(), nextGiftNum, now, cycleStart);
        playerStates.put(player.getUniqueId(), newState);

        // Run database save asynchronously
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            plugin.getDatabaseManager().saveDailyGiftsState(newState);
        });

        // Claim Rewards!
        List<String> commands = giftData.getStringList("commands");
        if (commands != null) {
            commands.forEach(cmd -> {
                String processedCmd = cmd.replace("%player%", player.getName());
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), processedCmd);
            });
        }

        List<String> messages = giftData.getStringList("messages");
        if (messages != null) {
            messages.forEach(msg -> {
                player.sendMessage(ChatUtils.colorize(msg.replace("%prefix%", plugin.getConfigManager().getPrefix())));
            });
        }

        plugin.getEffectsManager().playClaimEffects(player, "Daily Gift #" + nextGiftNum);
        plugin.getConfigManager().playSound(player, "success");

        // Send Discord Webhook
        java.util.Map<String, String> placeholders = new java.util.HashMap<>();
        placeholders.put("%player%", player.getName());
        placeholders.put("%gift_num%", String.valueOf(nextGiftNum));
        plugin.getDiscordWebhookManager().sendEventWebhook("daily-gift", placeholders);

        // Refresh dynamic inventory in-place!
        Inventory topInv = player.getOpenInventory().getTopInventory();
        if (topInv != null && topInv.getHolder() instanceof MenuHolders.DailyGiftsMenuHolder) {
            populateInventory(player, topInv);
        }
    }
}
