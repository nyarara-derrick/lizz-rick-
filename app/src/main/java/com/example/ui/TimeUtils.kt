package com.example.ui

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max

data class CountdownParts(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
    val isReached: Boolean
)

object TimeUtils {
    fun calculateCountdown(targetMillis: Long, nowMillis: Long): CountdownParts {
        val diff = targetMillis - nowMillis
        if (diff <= 0L) {
            return CountdownParts(0, 0, 0, 0, isReached = true)
        }
        val totalSeconds = diff / 1000L
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return CountdownParts(days, hours, minutes, seconds, isReached = false)
    }

    fun calculateDaysTogether(startMillis: Long, nowMillis: Long): Long {
        val startCal = Calendar.getInstance().apply {
            timeInMillis = startMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nowCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMillis = nowCal.timeInMillis - startCal.timeInMillis
        return max(0L, diffMillis / 86_400_000L)
    }

    fun formatDateTime(millis: Long): String {
        val formatter = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
        return formatter.format(Date(millis))
    }

    fun formatDateOnly(millis: Long): String {
        val formatter = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault())
        return formatter.format(Date(millis))
    }

    fun formatCompactCountdown(parts: CountdownParts): String {
        if (parts.isReached) return "Ready to open"
        return buildString {
            if (parts.days > 0) append("${parts.days}d ")
            append(String.format(Locale.US, "%02dh %02dm %02ds", parts.hours, parts.minutes, parts.seconds))
        }
    }

    fun formatMessageTime(millis: Long): String {
        val formatter = SimpleDateFormat("MMM d • h:mm a", Locale.getDefault())
        return formatter.format(Date(millis))
    }

    fun startOfDayMillis(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun parseDateMillis(dateLabel: String): Long? {
        val clean = dateLabel.trim()
        if (clean.isEmpty()) return null
        val patterns = listOf(
            "MMMM d, yyyy",
            "MMM d, yyyy",
            "yyyy-MM-dd",
            "M/d/yyyy",
            "MM/dd/yyyy",
            "d MMMM yyyy",
            "d MMM yyyy"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = false
                }.parse(clean)
            }.getOrNull()
            if (parsed != null) {
                return startOfDayMillis(parsed.time)
            }
        }
        return null
    }
}
