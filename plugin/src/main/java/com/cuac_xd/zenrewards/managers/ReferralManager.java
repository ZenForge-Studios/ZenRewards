package com.cuac_xd.zenrewards.managers;

import com.cuac_xd.zenrewards.ZenRewards;
import com.cuac_xd.zenrewards.models.PlayerData;
import com.cuac_xd.zenrewards.utils.ChatUtils;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.List;
import java.util.Random;
import java.util.UUID;

public class ReferralManager {

    private final ZenRewards plugin;
    private FileConfiguration referralsConfig;
    private static final Random RANDOM = new Random();

    public ReferralManager(ZenRewards plugin) {
        this.plugin = plugin;
        loadReferralsConfig();
    }

    public void loadReferralsConfig() {
        File file = new File(plugin.getDataFolder(), "referrals.yml");
        if (!file.exists()) {
            plugin.saveResource("referrals.yml", false);
        }
        this.referralsConfig = plugin.getConfigManager().loadYamlWithUTF8(file);
    }

    // --- Code Management ---

    public String generateCode() {
        String characters = referralsConfig.getString("code.characters", "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789");
        int length = referralsConfig.getInt("code.length", 8);
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < length; i++) {
            code.append(characters.charAt(RANDOM.nextInt(characters.length())));
        }
        return code.toString();
    }

    public void createCode(Player player) {
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.referrals", true)) {
            plugin.getConfigManager().sendMessage(player, "feature-disabled");
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        if (!player.hasPermission("zenrewards.referral.create")) {
            plugin.getConfigManager().sendMessage(player, "referral-no-permission-create");
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        String existingCode = plugin.getDatabaseManager().getReferralCode(player.getUniqueId());
        if (existingCode != null) {
            plugin.getConfigManager().sendMessage(player, "referral-code-already-exists", "{code}", existingCode);
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        // Generate a unique code
        String code;
        int attempts = 0;
        do {
            code = generateCode();
            attempts++;
        } while (plugin.getDatabaseManager().getUUIDByReferralCode(code) != null && attempts < 100);

        if (attempts >= 100) {
            plugin.getConfigManager().sendMessage(player, "referral-code-generate-error");
            return;
        }

        plugin.getDatabaseManager().createReferralCode(player.getUniqueId(), code);
        plugin.getConfigManager().sendMessage(player, "referral-code-created", "{code}", code);
        plugin.getConfigManager().playSound(player, "success");
    }

    public void deleteCode(Player player) {
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.referrals", true)) {
            plugin.getConfigManager().sendMessage(player, "feature-disabled");
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        String existingCode = plugin.getDatabaseManager().getReferralCode(player.getUniqueId());
        if (existingCode == null) {
            plugin.getConfigManager().sendMessage(player, "referral-code-no-code");
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        plugin.getDatabaseManager().deleteReferralCode(player.getUniqueId());
        plugin.getConfigManager().sendMessage(player, "referral-code-deleted");
        plugin.getConfigManager().playSound(player, "success");
    }

    public void deleteCodeByUUID(UUID uuid) {
        plugin.getDatabaseManager().deleteReferralCode(uuid);
    }

    public void showInfo(Player player) {
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.referrals", true)) {
            plugin.getConfigManager().sendMessage(player, "feature-disabled");
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        String code = plugin.getDatabaseManager().getReferralCode(player.getUniqueId());
        int totalInvites = plugin.getDatabaseManager().getReferralCount(player.getUniqueId());

        if (code == null) {
            plugin.getConfigManager().sendMessage(player, "referral-code-no-code");
        } else {
            plugin.getConfigManager().sendMessage(player, "referral-code-info",
                    "{code}", code, "{count}", String.valueOf(totalInvites));
        }
    }

    // --- Claim by Code ---

    public void claimReferrerByCode(Player referredPlayer, String code) {
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.referrals", true)) {
            plugin.getConfigManager().sendMessage(referredPlayer, "feature-disabled");
            plugin.getConfigManager().playSound(referredPlayer, "fail");
            return;
        }

        // Check if already claimed referrer
        if (plugin.getDatabaseManager().hasBeenReferred(referredPlayer.getUniqueId())) {
            plugin.getConfigManager().sendMessage(referredPlayer, "referral-already-claimed");
            plugin.getConfigManager().playSound(referredPlayer, "fail");
            return;
        }

        // Find who owns this code
        UUID referrerUUID = plugin.getDatabaseManager().getUUIDByReferralCode(code.toUpperCase());
        if (referrerUUID == null) {
            plugin.getConfigManager().sendMessage(referredPlayer, "referral-code-not-found", "{code}", code);
            plugin.getConfigManager().playSound(referredPlayer, "fail");
            return;
        }

        // Verify not self-referral
        if (referredPlayer.getUniqueId().equals(referrerUUID)) {
            plugin.getConfigManager().sendMessage(referredPlayer, "referral-invalid-self");
            plugin.getConfigManager().playSound(referredPlayer, "fail");
            return;
        }

        OfflinePlayer referrer = Bukkit.getOfflinePlayer(referrerUUID);

        // Save referrer in database
        plugin.getDatabaseManager().setReferrer(referredPlayer.getUniqueId(), referrerUUID);

        // Dispatch Referred Rewards
        List<String> referredCmds = referralsConfig.getStringList("referred-rewards.commands");
        referredCmds.forEach(cmd -> {
            String processed = cmd.replace("%player%", referredPlayer.getName());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), processed);
        });

        List<String> referredMsgs = referralsConfig.getStringList("referred-rewards.messages");
        referredMsgs.forEach(msg -> {
            referredPlayer.sendMessage(ChatUtils.colorize(msg.replace("%prefix%", plugin.getConfigManager().getPrefix())));
        });

        // Dispatch Referrer Rewards
        String referrerName = referrer.getName() != null ? referrer.getName() : "Unknown";
        if (referrer.isOnline() && referrer.getPlayer() != null) {
            List<String> referrerCmds = referralsConfig.getStringList("referrer-rewards.commands");
            referrerCmds.forEach(cmd -> {
                String processed = cmd.replace("%player%", referrerName).replace("%referred%", referredPlayer.getName());
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), processed);
            });
            List<String> referrerMsgs = referralsConfig.getStringList("referrer-rewards.messages");
            referrerMsgs.forEach(msg -> {
                referrer.getPlayer().sendMessage(ChatUtils.colorize(msg.replace("%prefix%", plugin.getConfigManager().getPrefix()).replace("%referred%", referredPlayer.getName())));
            });
            plugin.getConfigManager().playSound(referrer.getPlayer(), "success");
        } else {
            List<String> referrerCmds = referralsConfig.getStringList("referrer-rewards.commands");
            referrerCmds.forEach(cmd -> {
                String processed = cmd.replace("%player%", referrerName).replace("%referred%", referredPlayer.getName());
                plugin.getDatabaseManager().addPendingReward(referrerUUID, "Referral Reward from " + referredPlayer.getName(), processed);
            });
        }

        plugin.getConfigManager().sendMessage(referredPlayer, "referral-claimed", "{player}", referrerName);
        plugin.getEffectsManager().playClaimEffects(referredPlayer, "Referral claim");

        java.util.Map<String, String> placeholders = new java.util.HashMap<>();
        placeholders.put("%player%", referredPlayer.getName());
        placeholders.put("%referrer%", referrerName);
        plugin.getDiscordWebhookManager().sendEventWebhook("referral-claim", placeholders);
    }

    public void claimMilestone(Player player, int milestoneCount) {
        if (!plugin.getConfigManager().getMainConfig().getBoolean("modules.referrals", true)) {
            plugin.getConfigManager().sendMessage(player, "feature-disabled");
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
        String cooldownKey = "referral_milestone_" + milestoneCount;

        if (data.getCooldown(cooldownKey) == -1L) {
            plugin.getConfigManager().sendMessage(player, "referral-milestone-already");
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        int totalInvites = plugin.getDatabaseManager().getReferralCount(player.getUniqueId());
        if (totalInvites < milestoneCount) {
            plugin.getConfigManager().sendMessage(player, "referral-milestone-not-enough",
                    "{needed}", String.valueOf(milestoneCount), "{current}", String.valueOf(totalInvites));
            plugin.getConfigManager().playSound(player, "fail");
            return;
        }

        ConfigurationSection milestoneSection = referralsConfig.getConfigurationSection("milestones." + milestoneCount);
        if (milestoneSection == null) return;

        List<String> commands = milestoneSection.getStringList("commands");
        commands.forEach(cmd -> {
            String processed = cmd.replace("%player%", player.getName());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), processed);
        });

        data.setCooldown(cooldownKey, -1L);

        plugin.getConfigManager().sendMessage(player, "referral-milestone-claimed", "{count}", String.valueOf(milestoneCount));
        plugin.getEffectsManager().playClaimEffects(player, milestoneCount + " Invites Milestone");

        player.closeInventory();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            plugin.getReferralMenuManager().openReferralsMenu(player);
        }, 1L);
    }

    public FileConfiguration getReferralsConfig() {
        return referralsConfig;
    }
}
