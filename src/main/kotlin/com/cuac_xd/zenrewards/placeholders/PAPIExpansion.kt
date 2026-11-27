package com.cuac_xd.zenrewards.placeholders

import com.cuac_xd.zenrewards.database.ZenRewardsDatabase
import com.cuac_xd.zenrewards.service.*
import com.cuac_xd.zenrewards.utils.TimeUtils
import me.clip.placeholderapi.expansion.PlaceholderExpansion
import org.bukkit.OfflinePlayer
import org.bukkit.plugin.Plugin

class PAPIExpansion(
    private val plugin: Plugin,
    private val playerDataManager: PlayerDataManager,
    private val rewardManager: RewardManager,
    private val streakManager: StreakManager,
    private val playtimeManager: PlaytimeManager,
    private val dailyGiftsManager: DailyGiftsManager,
    private val referralManager: ReferralManager,
    private val database: ZenRewardsDatabase,
    private val configService: ConfigurationService
) : PlaceholderExpansion() {

    override fun getIdentifier(): String = "zenrewards"
    override fun getAuthor(): String = "cuac_xd"
    override fun getVersion(): String = "2.1.0"
    override fun persist(): Boolean = true

    override fun onRequest(player: OfflinePlayer?, params: String): String? {
        if (player == null) return ""
        val uuid = player.uniqueId
        val data = playerDataManager.getPlayerDataIfPresent(uuid)
        val p = params.lowercase()

        // 1. Recompensas reclamables disponibles: %zenrewards_claimable_count%
        if (p == "claimable_count" || p == "claimable" || p == "rewards_claimable") {
            val online = player.player ?: return "0"
            var count = 0
            for ((rewardId, reward) in rewardManager.getRewards()) {
                val hasPerm = reward.permission.isNullOrBlank() || online.hasPermission(reward.permission)
                val canClaim = hasPerm && !rewardManager.isOnCooldown(online, reward) &&
                    !(reward.type == "UNIQUE" && rewardManager.hasClaimedUnique(online, rewardId))
                if (canClaim) count++
            }
            return count.toString()
        }

        // 2. Estado de racha: %zenrewards_streak% / %zenrewards_streak_current%
        if (p == "streak" || p == "connection_streak" || p == "streak_current") {
            return (data?.connectionStreak ?: 1).toString()
        }
        if (p == "streak_claimed_day") {
            return (data?.lastStreakClaimedDay ?: 0).toString()
        }
        if (p == "is_streak_paused") {
            return streakManager.isStreakPaused().toString()
        }

        // 3. Playtime: %zenrewards_playtime% / %zenrewards_playtime_current%
        if (p == "playtime" || p == "total_playtime" || p == "playtime_current") {
            val total = data?.getTotalPlaytime() ?: 0L
            return TimeUtils.formatDuration(total)
        }
        if (p == "playtime_raw") {
            return (data?.getTotalPlaytime() ?: 0L).toString()
        }

        // 4. Estado de Playtime Reward: %zenrewards_playtime_status_<id>%
        if (p.startsWith("playtime_status_")) {
            val milestoneKey = params.substring(16)
            val milestone = playtimeManager.getPlaytimeRewards()[milestoneKey]
                ?: return configService.getMessage("placeholder-outputs.invalid_reward", "&cInvalid Reward")
            val cooldownKey = "playtime_$milestoneKey"
            val isClaimed = data?.getCooldown(cooldownKey) == -1L
            val isEligible = (data?.getTotalPlaytime() ?: 0L) >= milestone.milestoneMillis

            return when {
                isClaimed -> configService.messagesConfig.getString("reward-status.claimed", "&aClaimed") ?: "&aClaimed"
                isEligible -> configService.messagesConfig.getString("reward-status.available", "&aAvailable") ?: "&aAvailable"
                else -> configService.messagesConfig.getString("reward-status.no_permission", "&cLocked") ?: "&cLocked"
            }
        }

        // 5. Daily Gifts: %zenrewards_dailygifts_claimed%
        if (p == "dailygifts_claimed") {
            return dailyGiftsManager.getPlayerState(uuid).giftsClaimed.toString()
        }
        if (p == "dailygifts_total") {
            return dailyGiftsManager.getTotalGifts().toString()
        }

        // 6. Referrals: %zenrewards_referral_code%
        if (p == "referral_code") {
            return referralManager.getReferralCode(uuid) ?: "None"
        }

        // 7. Cooldown de Recompensa: %zenrewards_cooldown_<id>%
        if (p.startsWith("cooldown_")) {
            val rewardId = params.substring(9)
            val reward = rewardManager.getReward(rewardId)
                ?: return configService.getMessage("placeholder-outputs.invalid_reward", "&cInvalid Reward")
            val expireAt = data?.getCooldown(reward.id) ?: 0L
            if (expireAt == -1L) {
                return configService.messagesConfig.getString("placeholder-outputs.claimed", "&cClaimed") ?: "&cClaimed"
            }
            val remaining = expireAt - System.currentTimeMillis()
            return if (remaining > 0) {
                TimeUtils.formatDuration(remaining)
            } else {
                configService.messagesConfig.getString("placeholder-outputs.ready", "&aReady") ?: "&aReady"
            }
        }

        // 8. Estado legible de Recompensa: %zenrewards_status_<id>%
        if (p.startsWith("status_")) {
            val rewardId = params.substring(7)
            val online = player.player ?: return ""
            val reward = rewardManager.getReward(rewardId)
                ?: return configService.getMessage("placeholder-outputs.invalid_reward", "&cInvalid Reward")
            val msgConf = configService.messagesConfig

            return when {
                !reward.permission.isNullOrBlank() && !online.hasPermission(reward.permission) -> {
                    msgConf.getString("reward-status.no_permission", "&cLocked") ?: "&cLocked"
                }
                reward.type == "UNIQUE" && rewardManager.hasClaimedUnique(online, reward.id) -> {
                    msgConf.getString("reward-status.claimed", "&aClaimed") ?: "&aClaimed"
                }
                rewardManager.isOnCooldown(online, reward) -> {
                    msgConf.getString("reward-status.cooldown", "&eCooldown") ?: "&eCooldown"
                }
                else -> {
                    msgConf.getString("reward-status.available", "&aAvailable") ?: "&aAvailable"
                }
            }
        }

        // 9. Claimable check booleano: %zenrewards_is_claimable_<id>%
        if (p.startsWith("is_claimable_")) {
            val rewardId = params.substring(13)
            val online = player.player ?: return "false"
            val reward = rewardManager.getReward(rewardId) ?: return "false"
            val canClaim = !rewardManager.isOnCooldown(online, reward) &&
                (reward.permission.isNullOrBlank() || online.hasPermission(reward.permission)) &&
                !(reward.type == "UNIQUE" && rewardManager.hasClaimedUnique(online, reward.id))
            return canClaim.toString()
        }

        return null
    }
}
