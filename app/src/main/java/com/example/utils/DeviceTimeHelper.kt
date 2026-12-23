package com.example.utils

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class DeviceClockSnapshot(
    val millis: Long,
    val formattedDate: String,
    val formattedDay: String,
    val formattedTime: String,
    val timeZoneId: String,
    val is24HourFormat: Boolean,
)

object DeviceTimeHelper {
    fun currentSnapshot(context: Context, langCode: String, nowMillis: Long = System.currentTimeMillis()): DeviceClockSnapshot {
        val locale = if (langCode == "bn") Locale.forLanguageTag("bn-BD") else Locale.ENGLISH
        val is24h = try {
            DateFormat.is24HourFormat(context)
        } catch (_: Exception) {
            false
        }
        val tz = TimeZone.getDefault()
        val timePattern = if (is24h) "HH:mm:ss" else "hh:mm:ss a"
        val datePattern = "dd MMM yyyy"
        val dayPattern = "EEEE"

        val dateFmt = SimpleDateFormat(datePattern, locale).apply { timeZone = tz }
        val dayFmt = SimpleDateFormat(dayPattern, locale).apply { timeZone = tz }
        val timeFmt = SimpleDateFormat(timePattern, locale).apply { timeZone = tz }
        val now = Date(nowMillis)

        return DeviceClockSnapshot(
            millis = nowMillis,
            formattedDate = dateFmt.format(now),
            formattedDay = dayFmt.format(now),
            formattedTime = timeFmt.format(now),
            timeZoneId = tz.id,
            is24HourFormat = is24h,
        )
    }

    fun compactDateTime(context: Context, langCode: String, millis: Long = System.currentTimeMillis()): String {
        val locale = if (langCode == "bn") Locale.forLanguageTag("bn-BD") else Locale.ENGLISH
        val is24h = try {
            DateFormat.is24HourFormat(context)
        } catch (_: Exception) {
            false
        }
        val pattern = if (is24h) "dd MMM, HH:mm" else "dd MMM, hh:mm a"
        return SimpleDateFormat(pattern, locale).apply {
            timeZone = TimeZone.getDefault()
        }.format(Date(millis))
    }
}

@Composable
fun rememberLiveDeviceClock(langCode: String): DeviceClockSnapshot {
    val context = LocalContext.current
    var tickMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            tickMillis = System.currentTimeMillis()
        }
    }
    return remember(tickMillis, langCode) {
        DeviceTimeHelper.currentSnapshot(context, langCode, tickMillis)
    }
}
