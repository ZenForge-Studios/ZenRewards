package com.cuac_xd.zenrewards.placeholders;

import com.cuac_xd.zenrewards.ZenRewards;
import com.cuac_xd.zenrewards.models.Reward;
import com.cuac_xd.zenrewards.models.PlayerData;
import com.cuac_xd.zenrewards.models.PendingReward;
import com.cuac_xd.zenrewards.utils.ChatUtils;
import com.cuac_xd.zenrewards.utils.TimeUtils;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.FileConfiguration;
import org.jetbrains.annotations.NotNull;
import java.util.List;

public class PAPIExpansion extends PlaceholderExpansion {

    private final ZenRewards plugin;

    public PAPIExpansion(ZenRewards plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() { return "zenrewards"; }

    @Override
    public @NotNull String getAuthor() { return "cuac_xd"; }

    @Override
    public @NotNull String getVersion() { return "1.0"; }

    @Override
    public boolean persist() { return true; }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "";

        // Obtenemos la configuración de mensajes para acceder a los textos traducibles
        FileConfiguration config = plugin.getConfigManager().getMessagesConfig();

        // Placeholder: %zenrewards_streak_current%
        if (params.equalsIgnoreCase("streak_current")) {
            return String.valueOf(plugin.getPlayerDataManager().getPlayerData(player.getUniqueId()).getConnectionStreak());
        }

        // Placeholder: %zenrewards_claimable_count%
        if (params.equalsIgnoreCase("claimable_count")) {
            if (!player.isOnline()) return "0";
            long count = plugin.getRewardManager().getRewards().values().stream()
                    .filter(reward -> plugin.getRewardManager().isClaimable(player.getPlayer(), reward))
                    .count();
            return String.valueOf(count);
        }

        // Placeholder: %zenrewards_playtime_current%
        if (params.equalsIgnoreCase("playtime_current")) {
            long total = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId()).getTotalPlaytime();
            return TimeUtils.formatDuration(total);
        }

        // Placeholder: %zenrewards_playtime_status_<id>%
        if (params.startsWith("playtime_status_")) {
            String milestoneId = params.substring(16);
            com.cuac_xd.zenrewards.models.PlaytimeReward reward = plugin.getPlaytimeManager().getPlaytimeRewards().get(milestoneId);
            if (reward == null) {
                return ChatUtils.colorize(config.getString("placeholder-outputs.invalid_reward", "&cInvalid Reward"));
            }
            PlayerData data = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
            String cooldownKey = "playtime_" + milestoneId;
            if (data.getCooldown(cooldownKey) == -1L) {
                return ChatUtils.colorize(config.getString("reward-status.claimed", "&aClaimed"));
            }
            if (data.getTotalPlaytime() >= reward.getMilestoneMillis()) {
                return ChatUtils.colorize(config.getString("reward-status.available", "&aClaimable"));
            }
            return ChatUtils.colorize(config.getString("reward-status.no_permission", "&cLocked"));
        }

        // Placeholder: %zenrewards_referrals_count%
        if (params.equalsIgnoreCase("referrals_count")) {
            return String.valueOf(plugin.getDatabaseManager().getReferralCount(player.getUniqueId()));
        }

        // Placeholder: %zenrewards_referrer%
        if (params.equalsIgnoreCase("referrer")) {
            java.util.UUID refUuid = plugin.getDatabaseManager().getReferrer(player.getUniqueId());
            if (refUuid == null) {
                return "None";
            }
            org.bukkit.OfflinePlayer referrer = org.bukkit.Bukkit.getOfflinePlayer(refUuid);
            return referrer.getName() != null ? referrer.getName() : "None";
        }

        // Placeholder: %zenrewards_referral_code%
        if (params.equalsIgnoreCase("referral_code")) {
            String code = plugin.getDatabaseManager().getReferralCode(player.getUniqueId());
            return code != null ? code : "None";
        }

        // Placeholders dinámicos
        if (params.startsWith("cooldown_")) {
            String rewardId = params.substring(9);
            Reward reward = plugin.getRewardManager().getReward(rewardId);
            if (reward == null) {
                // ANTES: "Invalid Reward" -> AHORA: Lee de la config
                return ChatUtils.colorize(config.getString("placeholder-outputs.invalid_reward", "&cInvalid Reward"));
            }

            long cooldownEnd = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId()).getCooldown(rewardId);
            if (plugin.getRewardManager().hasClaimedUnique(player.getPlayer(), rewardId)) {
                // ANTES: "Claimed" -> AHORA: Lee de la config
                return ChatUtils.colorize(config.getString("placeholder-outputs.claimed", "&cClaimed"));
            }
            if (cooldownEnd < System.currentTimeMillis()) {
                // ANTES: "Ready" -> AHORA: Lee de la config
                return ChatUtils.colorize(config.getString("placeholder-outputs.ready", "&aReady"));
            }

            return TimeUtils.formatDuration(cooldownEnd - System.currentTimeMillis());
        }

        if (params.startsWith("status_")) {
            if (!player.isOnline()) return "";
            String rewardId = params.substring(7);
            Reward reward = plugin.getRewardManager().getReward(rewardId);
            if (reward == null) {
                // ANTES: "Invalid Reward" -> AHORA: Lee de la config
                return ChatUtils.colorize(config.getString("placeholder-outputs.invalid_reward", "&cInvalid Reward"));
            }

            if (reward.getPermission() != null && !reward.getPermission().isEmpty() && !player.getPlayer().hasPermission(reward.getPermission())) {
                return ChatUtils.colorize(config.getString("reward-status.no_permission", "&cLocked"));
            }
            if (plugin.getRewardManager().hasClaimedUnique(player.getPlayer(), rewardId)) {
                return ChatUtils.colorize(config.getString("reward-status.claimed", "&aClaimed"));
            }
            if (plugin.getRewardManager().isOnCooldown(player.getPlayer(), reward)) {
                return ChatUtils.colorize(config.getString("reward-status.cooldown", "&eCooldown"));
            }

            return ChatUtils.colorize(config.getString("reward-status.available", "&aAvailable"));
        }

        // New premium placeholders
        // Placeholder: %zenrewards_pending_count%
        if (params.equalsIgnoreCase("pending_count")) {
            List<PendingReward> pending = plugin.getDatabaseManager().getPendingRewards(player.getUniqueId());
            return String.valueOf(pending.size());
        }

        // Placeholder: %zenrewards_has_pending%
        if (params.equalsIgnoreCase("has_pending")) {
            List<PendingReward> pending = plugin.getDatabaseManager().getPendingRewards(player.getUniqueId());
            String yesText = config.getString("menu-variables.status-enabled", "&aActivated");
            String noText = config.getString("menu-variables.status-disabled", "&cDisabled");
            return ChatUtils.colorize(pending.size() > 0 ? yesText : noText);
        }

        // Placeholder: %zenrewards_referrer_name%
        if (params.equalsIgnoreCase("referrer_name")) {
            java.util.UUID refUuid = plugin.getDatabaseManager().getReferrer(player.getUniqueId());
            if (refUuid == null) {
                return "None";
            }
            org.bukkit.OfflinePlayer referrer = org.bukkit.Bukkit.getOfflinePlayer(refUuid);
            return referrer.getName() != null ? referrer.getName() : "None";
        }

        // Placeholder: %zenrewards_calendar_claimed_<calendar>_<day>%
        if (params.startsWith("calendar_claimed_")) {
            String[] parts = params.substring(17).split("_");
            if (parts.length < 2) return "false";
            String calendarId = parts[0];
            try {
                int day = Integer.parseInt(parts[1]);
                boolean claimed = plugin.getDatabaseManager().hasClaimedCalendarDay(player.getUniqueId(), calendarId, day);
                return claimed ? "true" : "false";
            } catch (NumberFormatException e) {
                return "false";
            }
        }

        return null;
    }
}