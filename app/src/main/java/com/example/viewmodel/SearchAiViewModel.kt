package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.YouTubeRepository
import com.example.data.YouTubeSearchResult
import com.example.model.CuratedTurkishRapCatalog
import com.example.model.Track
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "SearchAiViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

sealed interface AiDiscoveryState {
    data object Idle : AiDiscoveryState
    data object Loading : AiDiscoveryState
    data class Streaming(val text: String) : AiDiscoveryState
    data class Success(
        val text: String,
        val suggestedQueries: List<String>,
        val sources: List<String>
    ) : AiDiscoveryState
    data class Error(val message: String) : AiDiscoveryState
}

data class SearchUiState(
    val query: String = "",
    val isSearchingYouTube: Boolean = false,
    val tracks: List<Track> = CuratedTurkishRapCatalog.featuredTracks,
    val youtubeKeyConfigured: Boolean = false,
    val missingKeyNotice: Boolean = false,
    val youtubeError: String? = null,
    val aiQuery: String = "",
    val aiState: AiDiscoveryState = AiDiscoveryState.Idle
)

class SearchAiViewModel(
    private val youTubeRepository: YouTubeRepository = YouTubeRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SearchUiState(youtubeKeyConfigured = youTubeRepository.isApiKeyConfigured())
    )
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private fun createDiscoveryModel(modelName: String, level: ThinkingLevel): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            tools = listOf(Tool.googleSearch()),
            systemInstruction = content {
                text(
                    "Sen Yılmazın Müzik Uygulaması içindeki uzman Türkçe Rap ve global müzik küratörüsün. " +
                        "Kullanıcı sanatçı (özellikle No.1, Motive, Şam ve tüm YouTube sanatçıları), albüm, " +
                        "diskografi veya ruh haline göre parça önerisi sorduğunda Google Arama verileriyle " +
                        "güncel, net ve Türkçe yanıt ver. Yanıtın en sonuna mutlaka ayrı bir satırda " +
                        "'ONERILEN_ARAMALAR:' başlığıyla virgülle ayrılmış 4 kısa 'Sanatçı - Parça Adı' " +
                        "YouTube arama önerisi ekle."
                )
            }
        )
    }

    private val primaryModel: GenerativeModel by lazy {
        createDiscoveryModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createDiscoveryModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    fun updateQuery(newQuery: String) {
        _uiState.update { it.copy(query = newQuery) }
    }

    fun searchYouTube(customQuery: String? = null) {
        val q = (customQuery ?: _uiState.value.query).trim()
        _uiState.update {
            it.copy(
                query = q,
                isSearchingYouTube = true,
                youtubeError = null,
                missingKeyNotice = false
            )
        }
        viewModelScope.launch {
            when (val result = youTubeRepository.searchMusic(q)) {
                is YouTubeSearchResult.LiveApiTracks -> {
                    _uiState.update {
                        it.copy(
                            isSearchingYouTube = false,
                            tracks = result.tracks,
                            missingKeyNotice = false,
                            youtubeError = null
                        )
                    }
                }
                is YouTubeSearchResult.MissingApiKey -> {
                    _uiState.update {
                        it.copy(
                            isSearchingYouTube = false,
                            tracks = result.fallbackTracks,
                            missingKeyNotice = true,
                            youtubeError = null
                        )
                    }
                }
                is YouTubeSearchResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSearchingYouTube = false,
                            tracks = result.fallbackTracks.ifEmpty { CuratedTurkishRapCatalog.featuredTracks },
                            youtubeError = result.message
                        )
                    }
                }
            }
        }
    }

    fun updateAiQuery(text: String) {
        _uiState.update { it.copy(aiQuery = text) }
    }

    fun discoverWithGoogleSearch(customPrompt: String? = null) {
        val prompt = (customPrompt ?: _uiState.value.aiQuery).trim()
        if (prompt.isBlank()) return
        _uiState.update { it.copy(aiQuery = prompt, aiState = AiDiscoveryState.Loading) }

        viewModelScope.launch {
            try {
                val (fullText, sources) = runWithFallback { model ->
                    _uiState.update { it.copy(aiState = AiDiscoveryState.Loading) }
                    val buffer = StringBuilder()
                    val foundSources = LinkedHashSet<String>()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _uiState.update { it.copy(aiState = AiDiscoveryState.Streaming(buffer.toString())) }
                        }
                        chunk.candidates.firstOrNull()?.groundingMetadata?.groundingChunks
                            ?.forEach { gChunk ->
                                val title = gChunk.web?.title
                                val uri = gChunk.web?.uri
                                if (!title.isNullOrBlank()) {
                                    foundSources.add(title)
                                } else if (!uri.isNullOrBlank()) {
                                    foundSources.add(uri)
                                }
                            }
                    }
                    buffer.toString() to foundSources.toList().take(5)
                }

                if (fullText.isBlank()) {
                    _uiState.update { it.copy(aiState = AiDiscoveryState.Error("Yapay zeka boş yanıt döndürdü.")) }
                    return@launch
                }

                val parsed = parseDiscoveryResponse(fullText)
                _uiState.update {
                    it.copy(
                        aiState = AiDiscoveryState.Success(
                            text = parsed.first,
                            suggestedQueries = parsed.second,
                            sources = sources
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Discovery timed out after fallback", e)
                _uiState.update {
                    it.copy(aiState = AiDiscoveryState.Error("Canlı keşif zaman aşımına uğradı. Tekrar deneyin."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Discovery failed", e)
                _uiState.update {
                    it.copy(aiState = AiDiscoveryState.Error(e.localizedMessage ?: "Canlı arama keşfi başarısız oldu."))
                }
            }
        }
    }

    private fun parseDiscoveryResponse(raw: String): Pair<String, List<String>> {
        val marker = "ONERILEN_ARAMALAR:"
        val idx = raw.indexOf(marker, ignoreCase = true)
        if (idx < 0) {
            return raw.trim() to listOf("No.1 Dünya Gül Bana", "Motive 10 MG", "Şam İris")
        }
        val mainBody = raw.substring(0, idx).trim()
        val tail = raw.substring(idx + marker.length).trim()
        val suggestions = tail.split(",", "\n")
            .map { it.trim().trimStart('-', '*', '•').trim() }
            .filter { it.length in 3..60 }
            .take(5)
        return mainBody to suggestions
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary discovery model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary discovery model hit transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }
}
