package com.example.data

import android.text.Html
import com.example.BuildConfig
import com.example.model.CuratedTurkishRapCatalog
import com.example.model.Track
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class YouTubeSearchResponse(
    @Json(name = "items") val items: List<YouTubeSearchItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class YouTubeSearchItem(
    @Json(name = "id") val id: YouTubeVideoId? = null,
    @Json(name = "snippet") val snippet: YouTubeSnippet? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeVideoId(
    @Json(name = "videoId") val videoId: String? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeSnippet(
    @Json(name = "title") val title: String? = null,
    @Json(name = "channelTitle") val channelTitle: String? = null,
    @Json(name = "thumbnails") val thumbnails: YouTubeThumbnails? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeThumbnails(
    @Json(name = "high") val high: YouTubeThumbnail? = null,
    @Json(name = "medium") val medium: YouTubeThumbnail? = null,
    @Json(name = "default") val defaultThumb: YouTubeThumbnail? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeThumbnail(
    @Json(name = "url") val url: String? = null
)

interface YouTubeDataApi {
    @GET("youtube/v3/search")
    suspend fun searchVideos(
        @Query("part") part: String = "snippet",
        @Query("type") type: String = "video",
        @Query("videoCategoryId") videoCategoryId: String? = "10",
        @Query("maxResults") maxResults: Int = 20,
        @Query("q") query: String,
        @Query("key") apiKey: String
    ): YouTubeSearchResponse
}

sealed interface YouTubeSearchResult {
    data class LiveApiTracks(val tracks: List<Track>) : YouTubeSearchResult
    data class MissingApiKey(val fallbackTracks: List<Track>, val query: String) : YouTubeSearchResult
    data class Error(val message: String, val fallbackTracks: List<Track>) : YouTubeSearchResult
}

class YouTubeRepository {
    private val apiKey: String = BuildConfig.YOUTUBE_API_KEY

    private val api: YouTubeDataApi by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
            else HttpLoggingInterceptor.Level.NONE
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(YouTubeDataApi::class.java)
    }

    fun isApiKeyConfigured(): Boolean {
        return apiKey.isNotBlank() &&
            !apiKey.equals("YOUR_YOUTUBE_DATA_API_V3_KEY", ignoreCase = true) &&
            !apiKey.equals("null", ignoreCase = true)
    }

    suspend fun searchMusic(rawQuery: String): YouTubeSearchResult {
        val query = rawQuery.trim()
        if (query.isBlank()) {
            return YouTubeSearchResult.LiveApiTracks(CuratedTurkishRapCatalog.featuredTracks)
        }

        val curatedMatches = CuratedTurkishRapCatalog.featuredTracks.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.searchQuery.contains(query, ignoreCase = true)
        }

        if (!isApiKeyConfigured()) {
            val directPlayable = curatedMatches.ifEmpty {
                listOf(
                    Track(
                        videoId = "",
                        title = "$query — YouTube Oynatma",
                        artist = "YouTube Müzik & Klip",
                        thumbnailUrl = "",
                        durationLabel = "YouTube",
                        genre = "Arama",
                        searchQuery = query
                    )
                )
            }
            return YouTubeSearchResult.MissingApiKey(
                fallbackTracks = directPlayable,
                query = query
            )
        }

        return try {
            val response = api.searchVideos(
                query = "$query official audio OR official video",
                apiKey = apiKey
            )
            val tracks = response.items.mapNotNull { item ->
                val vid = item.id?.videoId ?: return@mapNotNull null
                val snippet = item.snippet ?: return@mapNotNull null
                val rawTitle = snippet.title.orEmpty()
                val decodedTitle = Html.fromHtml(rawTitle, Html.FROM_HTML_MODE_LEGACY).toString()
                val thumb = snippet.thumbnails?.high?.url
                    ?: snippet.thumbnails?.medium?.url
                    ?: snippet.thumbnails?.defaultThumb?.url
                    ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
                Track(
                    videoId = vid,
                    title = decodedTitle.ifBlank { "YouTube Parçası" },
                    artist = snippet.channelTitle.orEmpty().ifBlank { "YouTube" },
                    thumbnailUrl = thumb,
                    durationLabel = "YouTube",
                    genre = "YouTube Müzik",
                    searchQuery = query
                )
            }
            YouTubeSearchResult.LiveApiTracks(tracks)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            YouTubeSearchResult.Error(
                message = e.localizedMessage ?: "YouTube API araması sırasında hata oluştu.",
                fallbackTracks = curatedMatches
            )
        }
    }
}
