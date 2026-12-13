package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.CoverAspectRatioOption
import com.example.model.CoverResolutionOption
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "CoverStudioViewModel"
private const val IMAGE_GEN_TIMEOUT_MS = 60_000L

sealed interface CoverGenState {
    data object Idle : CoverGenState
    data object Loading : CoverGenState
    data class Success(
        val bitmap: Bitmap,
        val usedPrompt: String,
        val aspectRatio: CoverAspectRatioOption,
        val resolution: CoverResolutionOption
    ) : CoverGenState
    data class Error(val message: String) : CoverGenState
}

data class CoverStudioUiState(
    val prompt: String = "İstanbul gece yağmuru altında neon yeşil ve mor ışık yansımalı Türkçe Rap albüm kapağı, sinematik karanlık estetik, yazısız",
    val selectedResolution: CoverResolutionOption = CoverResolutionOption.RES_1K,
    val selectedAspectRatio: CoverAspectRatioOption = CoverAspectRatioOption.RATIO_1_1,
    val generationState: CoverGenState = CoverGenState.Idle
)

class CoverStudioViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CoverStudioUiState())
    val uiState: StateFlow<CoverStudioUiState> = _uiState.asStateFlow()

    fun updatePrompt(prompt: String) {
        _uiState.update { it.copy(prompt = prompt) }
    }

    fun selectResolution(option: CoverResolutionOption) {
        _uiState.update { it.copy(selectedResolution = option) }
    }

    fun selectAspectRatio(option: CoverAspectRatioOption) {
        _uiState.update { it.copy(selectedAspectRatio = option) }
    }

    fun generateCover() {
        val current = _uiState.value
        val prompt = current.prompt.trim()
        if (prompt.isBlank()) {
            _uiState.update {
                it.copy(generationState = CoverGenState.Error("Lütfen kapak tasarımı için bir tarif girin."))
            }
            return
        }

        _uiState.update { it.copy(generationState = CoverGenState.Loading) }

        viewModelScope.launch {
            try {
                val imageConfigBuilder = ImageConfig.builder()
                    .setImageSize(mapImageSize(current.selectedResolution))
                mapAspectRatio(current.selectedAspectRatio)?.let { ratio ->
                    imageConfigBuilder.setAspectRatio(ratio)
                }

                val config = generationConfig {
                    responseModalities = listOf(ResponseModality.IMAGE)
                    imageConfig = imageConfigBuilder.build()
                }

                val model = Firebase.ai.generativeModel(
                    modelName = "gemini-nano-banana-2.1",
                    generationConfig = config
                )

                val enhancedPrompt = buildString {
                    append(prompt)
                    append(". Aspect ratio framing: ")
                    append(current.selectedAspectRatio.label)
                    append(". High-craft music album cover art, rich lighting, no watermark.")
                }

                val bitmap = withTimeout(IMAGE_GEN_TIMEOUT_MS) {
                    val response = model.generateContent(enhancedPrompt)
                    response.candidates.firstOrNull()
                        ?.content?.parts?.filterIsInstance<ImagePart>()
                        ?.firstOrNull()
                        ?.image
                }

                if (bitmap != null) {
                    _uiState.update {
                        it.copy(
                            generationState = CoverGenState.Success(
                                bitmap = bitmap,
                                usedPrompt = prompt,
                                aspectRatio = current.selectedAspectRatio,
                                resolution = current.selectedResolution
                            )
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            generationState = CoverGenState.Error(
                                "Model görsel üretemedi. Farklı bir açıklamayla tekrar deneyin."
                            )
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                _uiState.update {
                    it.copy(
                        generationState = CoverGenState.Error(
                            "Görsel üretimi 60 saniye içinde tamamlanamadı. Lütfen tekrar deneyin."
                        )
                    )
                }
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Quota exceeded during image generation", e)
                _uiState.update {
                    it.copy(
                        generationState = CoverGenState.Error(
                            "Görsel üretim kotası aşıldı veya Firebase Blaze planı gerekiyor."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Cover generation failed", e)
                _uiState.update {
                    it.copy(
                        generationState = CoverGenState.Error(
                            e.localizedMessage ?: "AI kapak oluşturma başarısız oldu."
                        )
                    )
                }
            }
        }
    }

    private fun mapImageSize(option: CoverResolutionOption): ImageSize = when (option) {
        CoverResolutionOption.RES_1K -> ImageSize.SIZE_1K
        CoverResolutionOption.RES_2K -> ImageSize.SIZE_2K
        CoverResolutionOption.RES_4K -> ImageSize.SIZE_4K
    }

    private fun mapAspectRatio(option: CoverAspectRatioOption): AspectRatio? = when (option) {
        CoverAspectRatioOption.RATIO_1_1 -> AspectRatio.SQUARE_1x1
        CoverAspectRatioOption.RATIO_2_3 -> AspectRatio.PORTRAIT_2x3
        CoverAspectRatioOption.RATIO_3_2 -> AspectRatio.LANDSCAPE_3x2
        CoverAspectRatioOption.RATIO_3_4 -> AspectRatio.PORTRAIT_3x4
        CoverAspectRatioOption.RATIO_4_3 -> AspectRatio.LANDSCAPE_4x3
        CoverAspectRatioOption.RATIO_9_16 -> AspectRatio.PORTRAIT_9x16
        CoverAspectRatioOption.RATIO_16_9 -> AspectRatio.LANDSCAPE_16x9
        CoverAspectRatioOption.RATIO_21_9 -> AspectRatio.LANDSCAPE_21x9
    }
}
