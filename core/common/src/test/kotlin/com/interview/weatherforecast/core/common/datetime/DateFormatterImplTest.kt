package com.interview.weatherforecast.core.common.datetime

import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class DateFormatterImplTest {

    private val defaultLocale = Locale.getDefault()
    private val formatter = DateFormatterImpl()

    @Before
    fun fixLocale() = Locale.setDefault(Locale.ENGLISH)

    @After
    fun restoreLocale() = Locale.setDefault(defaultLocale)

    @Test
    fun `weekdayShort names the day of the week`() {
        assertEquals("Mon", formatter.weekdayShort(LocalDate.of(2026, 8, 10)))
        assertEquals("Sun", formatter.weekdayShort(LocalDate.of(2026, 8, 9)))
    }

    @Test
    fun `hourLabel pads the hour to two digits`() {
        assertEquals("09:00", formatter.hourLabel(LocalDateTime.of(2026, 8, 10, 9, 0)))
        assertEquals("15:00", formatter.hourLabel(LocalDateTime.of(2026, 8, 10, 15, 0)))
        assertEquals("00:00", formatter.hourLabel(LocalDateTime.of(2026, 8, 10, 0, 0)))
    }
}
