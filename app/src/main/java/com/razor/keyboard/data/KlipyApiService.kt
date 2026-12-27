package com.razor.keyboard.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface KlipyApi {
    @GET("gifs/trending")
    suspend fun getTrendingGifs(
        @Query("limit") limit: Int = 20
    ): KlipyResponse

    @GET("gifs/search")
    suspend fun searchGifs(
        @Query("q") query: String,
        @Query("limit") limit: Int = 20
    ): KlipyResponse
}

class KlipyRepository {

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    private val api: KlipyApi = try {
        Retrofit.Builder()
            .baseUrl("https://api.klipy.co/v1/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(KlipyApi::class.java)
    } catch (_: Exception) {
        // Fallback placeholder
        object : KlipyApi {
            override suspend fun getTrendingGifs(limit: Int) = KlipyResponse()
            override suspend fun searchGifs(query: String, limit: Int) = KlipyResponse()
        }
    }

    // High quality curated backup trending GIFs for instant offline/error resilience
    private val curatedTrending = listOf(
        KlipyMediaItem(
            id = "curated_1",
            title = "Happy Celebration",
            previewUrl = "https://images.unsplash.com/photo-1513151233558-d860c5398176?w=300",
            gifUrl = "https://media.giphy.com/media/26u4cqiYI30juCOGY/giphy.gif"
        ),
        KlipyMediaItem(
            id = "curated_2",
            title = "Thumbs Up Cool",
            previewUrl = "https://images.unsplash.com/photo-1522075469751-3a6694fb2f61?w=300",
            gifUrl = "https://media.giphy.com/media/111ebonMs90YLu/giphy.gif"
        ),
        KlipyMediaItem(
            id = "curated_3",
            title = "Mind Blown",
            previewUrl = "https://images.unsplash.com/photo-1509198397868-475647b2a1e5?w=300",
            gifUrl = "https://media.giphy.com/media/xT0xeJpnrWC4XWblEk/giphy.gif"
        ),
        KlipyMediaItem(
            id = "curated_4",
            title = "Laughing Joy",
            previewUrl = "https://images.unsplash.com/photo-1492562080023-ab3db95bfbce?w=300",
            gifUrl = "https://media.giphy.com/media/l0HlvtIPzPdt2usKs/giphy.gif"
        ),
        KlipyMediaItem(
            id = "curated_5",
            title = "Party Dance",
            previewUrl = "https://images.unsplash.com/photo-1496337589254-7e19d01cec44?w=300",
            gifUrl = "https://media.giphy.com/media/blSTtZehjAZ8I/giphy.gif"
        ),
        KlipyMediaItem(
            id = "curated_6",
            title = "Clapping Hands",
            previewUrl = "https://images.unsplash.com/photo-1534447677768-be436bb09401?w=300",
            gifUrl = "https://media.giphy.com/media/7rj2ZgttvgomY/giphy.gif"
        )
    )

    suspend fun getTrending(): List<KlipyMediaItem> = withContext(Dispatchers.IO) {
        try {
            val response = api.getTrendingGifs(20)
            val list = response.data ?: response.results
            if (!list.isNullOrEmpty()) {
                list
            } else {
                curatedTrending
            }
        } catch (_: Exception) {
            curatedTrending
        }
    }

    suspend fun search(query: String): List<KlipyMediaItem> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext getTrending()
        try {
            val response = api.searchGifs(query.trim(), 20)
            val list = response.data ?: response.results
            if (!list.isNullOrEmpty()) {
                list
            } else {
                // Filter curated items by title keyword match
                val filtered = curatedTrending.filter {
                    it.title?.contains(query, ignoreCase = true) == true
                }
                if (filtered.isNotEmpty()) filtered else curatedTrending
            }
        } catch (_: Exception) {
            val filtered = curatedTrending.filter {
                it.title?.contains(query, ignoreCase = true) == true
            }
            if (filtered.isNotEmpty()) filtered else curatedTrending
        }
    }
}
