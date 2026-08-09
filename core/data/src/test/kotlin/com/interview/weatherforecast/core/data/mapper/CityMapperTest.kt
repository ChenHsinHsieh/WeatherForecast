package com.interview.weatherforecast.core.data.mapper

import com.interview.weatherforecast.core.data.network.dto.CitySearchResponse
import com.interview.weatherforecast.core.data.network.networkJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CityMapperTest {

    private val mapper: CityMapper = CityMapperImpl()
    private val json = networkJson()

    @Test
    fun `a response with no results key becomes an empty list`() {
        val response = json.decodeFromString<CitySearchResponse>("""{"generationtime_ms": 0.4}""")

        assertNull(response.results)
        assertTrue(mapper.map(response).isEmpty())
    }

    @Test
    fun `a full result maps every field`() {
        val response = json.decodeFromString<CitySearchResponse>(
            """
            {
              "results": [
                {
                  "id": 1850147,
                  "name": "Tokyo",
                  "latitude": 35.6895,
                  "longitude": 139.69171,
                  "elevation": 44.0,
                  "admin1": "Tokyo",
                  "country": "Japan",
                  "country_code": "JP"
                }
              ]
            }
            """.trimIndent(),
        )

        val city = mapper.map(response).single()

        assertEquals(1850147L, city.id)
        assertEquals("Tokyo", city.name)
        assertEquals("Tokyo", city.admin1)
        assertEquals("Japan", city.country)
        assertEquals("JP", city.countryCode)
        assertEquals(35.6895, city.latitude, 0.0)
        assertEquals(139.69171, city.longitude, 0.0)
    }

    @Test
    fun `admin1, country and country_code are optional`() {
        val response = json.decodeFromString<CitySearchResponse>(
            """
            {
              "results": [
                {"id": 1, "name": "Nowhere", "latitude": 0.0, "longitude": 0.0}
              ]
            }
            """.trimIndent(),
        )

        val city = mapper.map(response).single()

        assertEquals(1L, city.id)
        assertNull(city.admin1)
        assertNull(city.country)
        assertNull(city.countryCode)
    }

    @Test
    fun `an empty results array becomes an empty list`() {
        val response = json.decodeFromString<CitySearchResponse>("""{"results": []}""")

        assertTrue(mapper.map(response).isEmpty())
    }
}
