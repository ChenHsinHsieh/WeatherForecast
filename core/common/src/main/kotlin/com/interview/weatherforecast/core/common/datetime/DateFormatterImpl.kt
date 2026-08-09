package com.interview.weatherforecast.core.common.datetime

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class DateFormatterImpl : DateFormatter {

    private val weekdayPattern = DateTimeFormatter.ofPattern("EEE")
    private val hourPattern = DateTimeFormatter.ofPattern("HH:mm")

    override fun weekdayShort(date: LocalDate): String =
        weekdayPattern.withLocale(Locale.getDefault()).format(date)

    override fun hourLabel(time: LocalDateTime): String = hourPattern.format(time)
}
