package com.alvarez.overhead.data.mapper

import com.alvarez.overhead.data.Fixtures
import com.alvarez.overhead.data.remote.dto.AirportDto
import com.alvarez.overhead.data.remote.dto.RouteDto
import com.alvarez.overhead.domain.model.Airport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RouteMapperTest {
    @Test
    fun `given the real route fixture when mapping then origin and destination are converted`() {
        // When
        val route = Fixtures.decode<RouteDto>("routes/azu8755.json").toRoute()

        // Then
        assertEquals(
            Airport(icao = "LEMD", iata = "MAD", name = "Madrid Barajas International Airport", city = "Madrid"),
            route?.origin,
        )
        assertEquals(
            Airport(icao = "SBKP", iata = "VCP", name = "Viracopos International Airport", city = "Campinas"),
            route?.destination,
        )
    }

    @Test
    fun `given a route with stopovers when mapping then only the first and last airports are used`() {
        // Given
        val dto = RouteDto(
            airports = listOf(AirportDto(icao = "LEMD"), AirportDto(icao = "LEBL"), AirportDto(icao = "EGLL")),
        )

        // When
        val route = dto.toRoute()

        // Then
        assertEquals("LEMD", route?.origin?.icao)
        assertEquals("EGLL", route?.destination?.icao)
    }

    @Test
    fun `given fewer than two airports when mapping then there is no route`() {
        assertNull(RouteDto(airports = listOf(AirportDto(icao = "LEMD"))).toRoute())
    }

    @Test
    fun `given a blank iata code when mapping then it is null`() {
        val route = RouteDto(airports = listOf(AirportDto(icao = "LEMD", iata = " "), AirportDto(icao = "LEBB")))

        assertNull(route.toRoute()?.origin?.iata)
    }
}
