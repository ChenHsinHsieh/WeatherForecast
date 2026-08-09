package com.interview.weatherforecast.core.common.datetime

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Formatting only — every result is a date or a time rendered in the user's locale, so nothing here
 * needs translating. Words such as "Today" come from a feature's `TextProvider`.
 *
 * Neither method takes a zone: with `timezone=auto` the provider already answers in the city's own
 * local time, so these values arrive converted.
 */
interface DateFormatter {

    /** "Mon". */
    fun weekdayShort(date: LocalDate): String

    /** "15:00". */
    fun hourLabel(time: LocalDateTime): String
}
