package com.alvarez.overhead.data.mapper

import com.alvarez.overhead.data.Fixtures
import com.alvarez.overhead.data.remote.dto.AircraftDto
import com.alvarez.overhead.data.remote.dto.AircraftResponseDto
import com.alvarez.overhead.domain.model.Altitude
import com.alvarez.overhead.domain.model.GeoPoint
import com.alvarez.overhead.domain.model.Telemetry
import com.alvarez.overhead.domain.model.Wind
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AircraftMapperTest {
    private val point = Fixtures.decode<AircraftResponseDto>("adsblol/point_madrid.json").ac

    @Test
    fun `given the point fixture when mapping to nearby then every aircraft with distance and bearing is kept`() {
        // When
        val nearby = point.mapNotNull { it.toNearbyAircraft() }

        // Then
        assertEquals(13, nearby.size)
    }

    @Test
    fun `given an airborne aircraft from the point fixture when mapping then every field is converted`() {
        // When
        val flight = point.mapNotNull { it.toNearbyAircraft() }.single { it.aircraft.hex == "348383" }

        // Then
        with(flight.aircraft) {
            assertEquals("IBB8AQ", callsign)
            assertEquals("EC-ONG", registration)
            assertEquals("E295", typeCode)
            assertEquals(Altitude.Barometric(1600), altitude)
            assertEquals(768, verticalRateFpm)
            assertEquals(166.0, groundSpeedKt)
            assertEquals(359.31, trackDeg)
            assertEquals("2651", squawk)
        }
        assertEquals(4.643, flight.distanceKm, absoluteTolerance = 0.001)
        assertEquals(347.3, flight.bearingDeg)
    }

    @Test
    fun `given ground as altitude when mapping then the aircraft is on ground`() {
        val aircraft = point.single { it.hex == "345691" }.toAircraft()

        assertEquals(Altitude.OnGround, aircraft?.altitude)
        assertEquals("IBE0621", aircraft?.callsign)
    }

    @Test
    fun `given an empty ads-b callsign filled with at signs when mapping then there is no callsign`() {
        assertNull(point.single { it.hex == "345306" }.toAircraft()?.callsign)
    }

    @Test
    fun `given an aircraft without registration or type when mapping then both are null`() {
        val aircraft = point.single { it.hex == "3490c5" }.toAircraft()

        assertNull(aircraft?.registration)
        assertNull(aircraft?.typeCode)
    }

    @Test
    fun `given the hex fixture when mapping then the extra telemetry and position are converted`() {
        // Given
        val dto = Fixtures.decode<AircraftResponseDto>("adsblol/hex_348383.json").ac.single()

        // When
        val aircraft = dto.toAircraft()

        // Then
        assertEquals(
            Telemetry(trueAirspeedKt = 244, mach = 0.376, wind = Wind(355, 12), magneticHeadingDeg = 274.57),
            aircraft?.telemetry,
        )
        assertEquals(GeoPoint(40.640616, -3.699147), aircraft?.position)
        assertEquals(2560, aircraft?.verticalRateFpm)
    }

    @Test
    fun `given a callsign search response without distance when mapping then it is an aircraft but not nearby`() {
        // Given
        val dto = Fixtures.decode<AircraftResponseDto>("adsblol/callsign_ibe0654.json").ac.single()

        // Then
        assertEquals("IBE0654", dto.toAircraft()?.callsign)
        assertNull(dto.toNearbyAircraft())
    }

    @Test
    fun `given the edge cases fixture when mapping then missing flight and ground are handled`() {
        // Given
        val aircraft = Fixtures.decode<AircraftResponseDto>("adsblol/aircraft_edge_cases.json").ac
            .mapNotNull { it.toAircraft() }

        // Then
        assertNull(aircraft.single { it.hex == "0aca8e" }.callsign)
        assertEquals(Altitude.OnGround, aircraft.single { it.hex == "a54c60" }.altitude)
    }

    @Test
    fun `given the empty fixture when decoding then there are no aircraft`() {
        assertTrue(Fixtures.decode<AircraftResponseDto>("adsblol/empty.json").ac.isEmpty())
    }

    @Test
    fun `given an unknown altitude text when mapping then the altitude is unknown`() {
        val dto = AircraftDto(hex = "abc123", altBaro = JsonPrimitive("unknown"))

        assertNull(dto.toAircraft()?.altitude)
    }

    @Test
    fun `given a dto without hex when mapping then it is discarded`() {
        assertNull(AircraftDto(hex = "  ", flight = "IBE0654").toAircraft())
    }

    @Test
    fun `given only the wind direction when mapping then there is no wind`() {
        assertNull(AircraftDto(hex = "abc123", windDirection = 260.0).toAircraft()?.telemetry?.wind)
    }
}
