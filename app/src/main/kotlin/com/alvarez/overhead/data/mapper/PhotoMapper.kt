package com.alvarez.overhead.data.mapper

import com.alvarez.overhead.data.remote.dto.PhotosResponseDto
import com.alvarez.overhead.domain.model.AircraftPhoto

private const val FALLBACK_PHOTOGRAPHER = "planespotters.net"
private const val FALLBACK_PAGE = "https://www.planespotters.net"

/**
 * Primera foto de la respuesta (SPEC-0002 RN-5). Se prefiere `thumbnail_large` (498 × 280) y, si falta,
 * `thumbnail`. Sin imagen no hay foto. La atribución nunca queda vacía (SPEC-0002 §Casos borde).
 */
fun PhotosResponseDto.toAircraftPhoto(): AircraftPhoto? {
    val photo = photos.firstOrNull() ?: return null
    val imageUrl = (photo.thumbnailLarge?.src ?: photo.thumbnail?.src)?.takeIf { it.isNotBlank() } ?: return null
    return AircraftPhoto(
        imageUrl = imageUrl,
        photographer = photo.photographer?.trim()?.takeIf { it.isNotEmpty() } ?: FALLBACK_PHOTOGRAPHER,
        pageUrl = photo.link?.takeIf { it.isNotBlank() } ?: FALLBACK_PAGE,
    )
}
