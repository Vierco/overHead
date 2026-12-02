package com.alvarez.overhead.data.mapper

import com.alvarez.overhead.data.remote.dto.PhotosResponseDto
import com.alvarez.overhead.domain.model.AircraftPhoto
import java.net.URI

private const val FALLBACK_PHOTOGRAPHER = "planespotters.net"
private const val FALLBACK_PAGE = "https://www.planespotters.net"
private const val SAFE_HOST = "planespotters.net"
private const val HTTPS = "https"

fun PhotosResponseDto.toAircraftPhoto(): AircraftPhoto? {
    val photo = photos.firstOrNull() ?: return null
    val imageUrl = (photo.thumbnailLarge?.src ?: photo.thumbnail?.src)?.takeIf { it.isNotBlank() } ?: return null
    return AircraftPhoto(
        imageUrl = imageUrl,
        photographer = photo.photographer?.trim()?.takeIf { it.isNotEmpty() } ?: FALLBACK_PHOTOGRAPHER,
        pageUrl = photo.link?.takeIf { it.isSafePlanespottersLink() } ?: FALLBACK_PAGE,
    )
}

private fun String.isSafePlanespottersLink(): Boolean {
    val uri = runCatching { URI(this) }.getOrNull() ?: return false
    val host = uri.host?.lowercase() ?: return false
    return uri.scheme == HTTPS && (host == SAFE_HOST || host.endsWith(".$SAFE_HOST"))
}
