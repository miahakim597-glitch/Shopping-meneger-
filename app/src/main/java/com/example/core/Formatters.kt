package com.example.core

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Formatters {
    private val moneyFormat = DecimalFormat("#,##0.##")
    private val fullMoneyFormat = DecimalFormat("#,##0.00")

    fun currency(amount: Double, showDecimals: Boolean = false): String {
        val formatted = if (showDecimals) fullMoneyFormat.format(amount) else moneyFormat.format(amount)
        return "${Constants.CURRENCY_SYMBOL} $formatted"
    }

    fun number(value: Double): String = moneyFormat.format(value)

    fun dateShort(millis: Long, lang: String = "bn"): String {
        val locale = if (lang == "bn") Locale.forLanguageTag("bn-BD") else Locale.ENGLISH
        return SimpleDateFormat("dd MMM yyyy", locale).format(Date(millis))
    }

    fun dateTime(millis: Long, lang: String = "bn"): String {
        val locale = if (lang == "bn") Locale.forLanguageTag("bn-BD") else Locale.ENGLISH
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", locale).format(Date(millis))
    }

    fun timeOnly(millis: Long, lang: String = "bn"): String {
        val locale = if (lang == "bn") Locale.forLanguageTag("bn-BD") else Locale.ENGLISH
        return SimpleDateFormat("hh:mm a", locale).format(Date(millis))
    }

    fun dayKey(millis: Long): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
    }

    fun monthKey(millis: Long): String {
        return SimpleDateFormat("yyyy-MM", Locale.US).format(Date(millis))
    }

    fun startOfTodayMillis(now: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun startOfWeekMillis(now: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun startOfMonthMillis(now: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun startOfYearMillis(now: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun addMonthsMillis(from: Long, months: Int): Long {
        return Calendar.getInstance().apply {
            timeInMillis = from
            add(Calendar.MONTH, months)
        }.timeInMillis
    }
}
