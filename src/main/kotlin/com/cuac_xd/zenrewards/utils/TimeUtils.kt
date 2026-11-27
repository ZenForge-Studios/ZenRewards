package com.cuac_xd.zenrewards.utils

import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

object TimeUtils {

    private val TIME_PATTERN = Pattern.compile("(?i)(\\d+)\\s*([smhdw])")

    @JvmStatic
    fun parseTime(input: String?): Long {
        if (input.isNullOrBlank()) return 0L
        val matcher = TIME_PATTERN.matcher(input.trim())
        var totalMillis = 0L

        while (matcher.find()) {
            val amount = matcher.group(1).toLongOrNull() ?: continue
            val unit = matcher.group(2).lowercase()

            val millis = when (unit) {
                "s" -> TimeUnit.SECONDS.toMillis(amount)
                "m" -> TimeUnit.MINUTES.toMillis(amount)
                "h" -> TimeUnit.HOURS.toMillis(amount)
                "d" -> TimeUnit.DAYS.toMillis(amount)
                "w" -> TimeUnit.DAYS.toMillis(amount * 7)
                else -> 0L
            }
            totalMillis += millis
        }

        return totalMillis
    }

    @JvmStatic
    fun formatDuration(durationMillis: Long): String {
        if (durationMillis <= 0L) return "0s"

        val seconds = (durationMillis / 1000) % 60
        val minutes = (durationMillis / (1000 * 60)) % 60
        val hours = (durationMillis / (1000 * 60 * 60)) % 24
        val days = durationMillis / (1000 * 60 * 60 * 24)

        val parts = mutableListOf<String>()
        if (days > 0) parts.add("${days}d")
        if (hours > 0) parts.add("${hours}h")
        if (minutes > 0) parts.add("${minutes}m")
        if (seconds > 0 || parts.isEmpty()) parts.add("${seconds}s")

        return parts.joinToString(" ")
    }
}
