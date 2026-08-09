package com.interview.weatherforecast.core.data.mapper

import com.interview.weatherforecast.core.domain.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherCodeMapperTest {

    private val mapper: WeatherCodeMapper = WeatherCodeMapperImpl()

    @Test
    fun `each condition has its codes`() {
        val expected = mapOf(
            WeatherCondition.CLEAR to listOf(0, 1),
            WeatherCondition.PARTLY_CLOUDY to listOf(2),
            WeatherCondition.CLOUDY to listOf(3),
            WeatherCondition.FOG to listOf(45, 48),
            WeatherCondition.DRIZZLE to listOf(51, 53, 55, 56, 57),
            WeatherCondition.RAIN to listOf(61, 63, 65, 66, 67, 80, 81, 82),
            WeatherCondition.SNOW to listOf(71, 73, 75, 77, 85, 86),
            WeatherCondition.THUNDERSTORM to listOf(95, 96, 99),
        )

        expected.forEach { (condition, codes) ->
            codes.forEach { code -> assertEquals(condition, mapper.map(code)) }
        }
    }

    @Test
    fun `all nine conditions are reachable from the documented code range`() {
        val reached = (0..99).map(mapper::map).toSet()

        assertEquals(WeatherCondition.entries.toSet(), reached)
    }

    @Test
    fun `an unrecognised code falls through to UNKNOWN`() {
        assertEquals(WeatherCondition.UNKNOWN, mapper.map(4))
        assertEquals(WeatherCondition.UNKNOWN, mapper.map(123))
        assertEquals(WeatherCondition.UNKNOWN, mapper.map(-1))
    }
}
