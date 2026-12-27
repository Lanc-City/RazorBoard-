package com.razor.keyboard.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class KlipyResponse(
    @Json(name = "data") val data: List<KlipyMediaItem>? = null,
    @Json(name = "results") val results: List<KlipyMediaItem>? = null
)

@JsonClass(generateAdapter = true)
data class KlipyMediaItem(
    @Json(name = "id") val id: String = java.util.UUID.randomUUID().toString(),
    @Json(name = "title") val title: String? = null,
    @Json(name = "preview_url") val previewUrl: String? = null,
    @Json(name = "url") val url: String? = null,
    @Json(name = "gif_url") val gifUrl: String? = null
) {
    fun getResolvedUrl(): String {
        return gifUrl ?: url ?: previewUrl ?: ""
    }

    fun getResolvedPreviewUrl(): String {
        return previewUrl ?: gifUrl ?: url ?: ""
    }
}
