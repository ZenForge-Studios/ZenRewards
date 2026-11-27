package com.cuac_xd.zenrewards.model

import org.bukkit.configuration.ConfigurationSection

data class Reward(
    val id: String,
    val name: String,
    val type: String,
    val cooldownMillis: Long,
    val permission: String?,
    val commands: List<String>,
    val displaySection: ConfigurationSection?
)

data class StreakReward(
    val day: Int,
    val commands: List<String>,
    val displaySection: ConfigurationSection?
)

data class PlaytimeReward(
    val milestoneKey: String,
    val milestoneMillis: Long,
    val commands: List<String>,
    val displaySection: ConfigurationSection?
)

data class CalendarDay(
    val day: Int,
    val dateString: String,
    val commands: List<String>,
    val displayConfig: ConfigurationSection?
)

data class Calendar(
    val id: String,
    val title: String,
    val isAllowPastClaims: Boolean,
    val rewardSlots: List<Int>,
    val days: java.util.SortedMap<Int, CalendarDay>,
    val fullConfig: org.bukkit.configuration.file.FileConfiguration
)

data class DailyGiftsState(
    val uuid: java.util.UUID,
    var giftsClaimed: Int = 0,
    var lastClaimTime: Long = 0L,
    var cycleStartTime: Long = 0L
)

data class PendingReward(
    val id: String,
    val uuid: java.util.UUID,
    val title: String,
    val command: String,
    val createdAt: Long
)
