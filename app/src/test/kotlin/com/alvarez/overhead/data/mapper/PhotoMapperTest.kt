package com.alvarez.overhead.data.mapper

import com.alvarez.overhead.data.Fixtures
import com.alvarez.overhead.data.remote.dto.PhotoDto
import com.alvarez.overhead.data.remote.dto.PhotosResponseDto
import com.alvarez.overhead.data.remote.dto.ThumbnailDto
import com.alvarez.overhead.domain.model.AircraftPhoto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PhotoMapperTest {
    @Test
    fun `given the real photo fixture when mapping then the large thumbnail and attribution are used`() {
        // When
        val photo = Fixtures.decode<PhotosResponseDto>("planespotters/hex_3450d8.json").toAircraftPhoto()

        // Then
        assertEquals(
            AircraftPhoto(
                imageUrl = "https://t.plnspttrs.net/19694/1974717_508d997f38_280.jpg",
                photographer = "Lukas Schmid",
                pageUrl = "https://www.planespotters.net/photo/1974717/ec-mig-air-europa-boeing-787-8-dreamliner" +
                    "?utm_source=api",
            ),
            photo,
        )
    }

    @Test
    fun `given the empty photo fixture when mapping then there is no photo`() {
        assertNull(Fixtures.decode<PhotosResponseDto>("planespotters/empty.json").toAircraftPhoto())
    }

    @Test
    fun `given no large thumbnail when mapping then the small one is used`() {
        // Given
        val small = ThumbnailDto("https://t.plnspttrs.net/x_t.jpg")
        val dto = PhotosResponseDto(photos = listOf(PhotoDto(thumbnail = small, photographer = "Ana")))

        // Then
        assertEquals("https://t.plnspttrs.net/x_t.jpg", dto.toAircraftPhoto()?.imageUrl)
    }

    @Test
    fun `given no image at all when mapping then there is no photo`() {
        assertNull(PhotosResponseDto(photos = listOf(PhotoDto(photographer = "Ana"))).toAircraftPhoto())
    }

    @Test
    fun `given a blank photographer when mapping then the attribution falls back to planespotters`() {
        // Given
        val dto = PhotosResponseDto(
            photos = listOf(PhotoDto(thumbnail = ThumbnailDto("https://t.plnspttrs.net/x_t.jpg"), photographer = " ")),
        )

        // Then
        assertEquals("planespotters.net", dto.toAircraftPhoto()?.photographer)
    }

    @Test
    fun `given a link outside planespotters or without https when mapping then the home page is used instead`() {
        listOf(
            "http://www.planespotters.net/photo/1",
            "https://planespotters.net.evil.example/photo/1",
            "javascript:alert(1)",
            "no es una url",
        ).forEach { link ->
            val dto = PhotosResponseDto(
                photos = listOf(PhotoDto(thumbnail = ThumbnailDto("https://t.plnspttrs.net/x_t.jpg"), link = link)),
            )

            assertEquals("https://www.planespotters.net", dto.toAircraftPhoto()?.pageUrl, link)
        }
    }
}
