package com.alvarez.overhead.data.mapper

import com.alvarez.overhead.data.remote.dto.PhotosResponseDto
import com.alvarez.overhead.domain.model.AircraftPhoto
import java.net.URI

private const val FALLBACK_PHOTOGRAPHER = "planespotters.net"
private const val FALLBACK_PAGE = "https://www.planespotters.net"
private const val SAFE_HOST = "planespotters.net"
private const val HTTPS = "https"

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
        pageUrl = photo.link?.takeIf { it.isSafePlanespottersLink() } ?: FALLBACK_PAGE,
    )
}

/**
 * El enlace se abre en el navegador, así que solo se acepta `https` en `planespotters.net` o un subdominio
 * (SPEC-0002 RN-6, SECURITY_MOBILE.md). Cualquier otro se sustituye por la portada.
 */
private fun String.isSafePlanespottersLink(): Boolean {
    val uri = runCatching { URI(this) }.getOrNull() ?: return false
    val host = uri.host?.lowercase() ?: return false
    return uri.scheme == HTTPS && (host == SAFE_HOST || host.endsWith(".$SAFE_HOST"))
}
