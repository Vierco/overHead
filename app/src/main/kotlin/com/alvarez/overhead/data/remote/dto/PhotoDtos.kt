package com.alvarez.overhead.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PhotosResponseDto(val photos: List<PhotoDto> = emptyList())

@Serializable
data class PhotoDto(
    val thumbnail: ThumbnailDto? = null,
    @SerialName("thumbnail_large") val thumbnailLarge: ThumbnailDto? = null,
    val link: String? = null,
    val photographer: String? = null,
)

@Serializable
data class ThumbnailDto(val src: String? = null)
