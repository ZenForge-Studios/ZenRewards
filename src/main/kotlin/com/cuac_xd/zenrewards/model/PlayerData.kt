package com.cuac_xd.zenrewards.model

import java.util.concurrent.ConcurrentHashMap

data class PlayerData(
    val uuid: java.util.UUID,
    var connectionStreak: Int = 1,
    var lastStreakClaimedDay: Int = 0,
    var lastLogin: Long = 0L,
    var accumulatedPlaytime: Long = 0L,
    var sessionJoinTime: Long = 0L,
    var isNotificationsEnabled: Boolean = true,
    var isAutoClaimEnabled: Boolean = false,
    val rewardCooldowns: MutableMap<String, Long> = ConcurrentHashMap()
) {
    fun getTotalPlaytime(): Long {
        if (sessionJoinTime > 0L) {
            val session = System.currentTimeMillis() - sessionJoinTime
            if (session > 0) {
                return accumulatedPlaytime + session
            }
        }
        return accumulatedPlaytime
    }

    fun getCooldown(rewardId: String): Long {
        return rewardCooldowns[rewardId.lowercase()] ?: 0L
    }

    fun setCooldown(rewardId: String, expireAt: Long) {
        rewardCooldowns[rewardId.lowercase()] = expireAt
    }

    fun clearCooldown(rewardId: String) {
        rewardCooldowns.remove(rewardId.lowercase())
    }

    fun hasClaimedUnique(rewardId: String): Boolean {
        return getCooldown(rewardId.lowercase()) == -1L
    }
}
