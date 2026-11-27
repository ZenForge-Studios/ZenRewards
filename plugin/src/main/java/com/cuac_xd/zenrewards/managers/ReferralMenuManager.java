package com.cuac_xd.zenrewards.managers;

import com.cuac_xd.zenrewards.ZenRewards;
import com.cuac_xd.zenrewards.models.PlayerData;
import com.cuac_xd.zenrewards.utils.ChatUtils;
import com.cuac_xd.zenrewards.utils.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ReferralMenuManager {

    private final ZenRewards plugin;
    private FileConfiguration referralsMenuConfig;

    public ReferralMenuManager(ZenRewards plugin) {
        this.plugin = plugin;
        loadMenuConfig();
    }

    public void loadMenuConfig() {
        File file = new File(plugin.getDataFolder(), "menus/referrals-menu.yml");
        if (!file.exists()) {
            plugin.saveResource("menus/referrals-menu.yml", false);
        }
        this.referralsMenuConfig = plugin.getConfigManager().loadYamlWithUTF8(file);
    }

    public void openReferralsMenu(Player player) {
        // Safe check module
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.referrals", true)) {
            plugin.getConfigManager().sendMessage(player, "feature-disabled");
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        String title = ChatUtils.colorize(referralsMenuConfig.getString("title"));
        int rows = referralsMenuConfig.getInt("rows", 4);
        com.cuac_xd.zenrewards.inventories.MenuHolders.ReferralMenuHolder holder = new com.cuac_xd.zenrewards.inventories.MenuHolders.ReferralMenuHolder();
        Inventory inv = Bukkit.createInventory(holder, rows * 9, title);
        holder.setInventory(inv);

        populateInventory(player, inv);

        player.openInventory(inv);
        plugin.getConfigManager().playSound(player, "open");
        plugin.getMenuManager().startUpdateTask(player);
    }

    public void populateInventory(Player player, Inventory inv) {
        int totalInvites = plugin.getDatabaseManager().getReferralCount(player.getUniqueId());
        UUID referrerUuid = plugin.getDatabaseManager().getReferrer(player.getUniqueId());
        String referrerName = "None";
        if (referrerUuid != null) {
            OfflinePlayer referrer = Bukkit.getOfflinePlayer(referrerUuid);
            if (referrer != null && referrer.getName() != null) {
                referrerName = referrer.getName();
            }
        }

        String referralCode = plugin.getDatabaseManager().getReferralCode(player.getUniqueId());
        if (referralCode == null) referralCode = "None";

        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());

        // 1. Fill background
        if (referralsMenuConfig.isConfigurationSection("filler_item")) {
            ItemStack filler = new ItemBuilder(referralsMenuConfig.getConfigurationSection("filler_item")).build();
            for (int i = 0; i < inv.getSize(); i++) {
                inv.setItem(i, filler);
            }
        }

        // 2. Place milestone reward items
        List<Integer> rewardSlots = referralsMenuConfig.getIntegerList("reward_slots");
        List<String> milestoneKeys = new ArrayList<>(plugin.getReferralManager().getReferralsConfig().getConfigurationSection("milestones").getKeys(false));

        for (int i = 0; i < rewardSlots.size() && i < milestoneKeys.size(); i++) {
            String countKey = milestoneKeys.get(i);
            int slot = rewardSlots.get(i);
            int requiredInvites = Integer.parseInt(countKey);

            ConfigurationSection itemAppearanceConfig;
            String cooldownKey = "referral_milestone_" + countKey;
            long cooldownVal = data.getCooldown(cooldownKey);

            ConfigurationSection milestoneRewardsSection = plugin.getReferralManager().getReferralsConfig().getConfigurationSection("milestones." + countKey);

            if (milestoneRewardsSection == null) {
                itemAppearanceConfig = referralsMenuConfig.getConfigurationSection("reward_item.unconfigured");
            } else if (cooldownVal == -1L) {
                itemAppearanceConfig = referralsMenuConfig.getConfigurationSection("reward_item.claimed");
            } else if (totalInvites >= requiredInvites) {
                itemAppearanceConfig = referralsMenuConfig.getConfigurationSection("reward_item.claimable");
            } else {
                itemAppearanceConfig = referralsMenuConfig.getConfigurationSection("reward_item.locked");
            }

            if (itemAppearanceConfig == null) continue;

            ItemStack item = new ItemBuilder(itemAppearanceConfig).build();
            ItemMeta meta = item.getItemMeta();

            if (meta.hasDisplayName()) {
                meta.setDisplayName(meta.getDisplayName().replace("{count}", countKey));
            }

            if (meta.hasLore()) {
                List<String> finalLore = new ArrayList<>();
                for (String line : meta.getLore()) {
                    if (line.contains("{reward_lore}") && milestoneRewardsSection != null) {
                        List<String> rewardLore = milestoneRewardsSection.getConfigurationSection("display").getStringList("lore");
                        for (String rewardLine : rewardLore) {
                            finalLore.add(ChatUtils.colorize(rewardLine));
                        }
                    } else {
                        finalLore.add(line.replace("{count}", countKey).replace("{player_invites}", String.valueOf(totalInvites)));
                    }
                }
                meta.setLore(finalLore);
            }

            item.setItemMeta(meta);
            inv.setItem(slot, item);
        }

        // 3. Place stats and other items
        ConfigurationSection otherItemsSection = referralsMenuConfig.getConfigurationSection("other_items");
        if (otherItemsSection != null) {
            for (String key : otherItemsSection.getKeys(false)) {
                ConfigurationSection itemConfig = otherItemsSection.getConfigurationSection(key);
                int slot = itemConfig.getInt("slot");

                ItemStack item = new ItemBuilder(itemConfig).build();
                ItemMeta meta = item.getItemMeta();

                if (meta.hasDisplayName()) {
                    meta.setDisplayName(meta.getDisplayName()
                            .replace("%player%", player.getName())
                            .replace("{referral_code}", referralCode));
                }

                if (meta.hasLore()) {
                    List<String> finalLore = new ArrayList<>();
                    for (String line : meta.getLore()) {
                        finalLore.add(line
                                .replace("{player_invites}", String.valueOf(totalInvites))
                                .replace("{referrer_name}", referrerName)
                                .replace("{referral_code}", referralCode)
                                .replace("%player%", player.getName()));
                    }
                    meta.setLore(finalLore);
                }

                item.setItemMeta(meta);
                inv.setItem(slot, item);
            }
        }
    }

    public FileConfiguration getReferralsMenuConfig() {
        return referralsMenuConfig;
    }
}
