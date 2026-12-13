package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.CuratedTurkishRapCatalog
import com.example.model.Track
import org.json.JSONObject

private class YouTubeBridge(
    private val onReady: () -> Unit,
    private val onStateChanged: (Int) -> Unit,
    private val onProgress: (Int, Int) -> Unit
) {
    @JavascriptInterface
    fun onPlayerReady() = onReady()

    @JavascriptInterface
    fun onPlayerStateChange(state: Int) = onStateChanged(state)

    @JavascriptInterface
    fun onTimeUpdate(currentSec: Double, durationSec: Double) {
        onProgress(currentSec.toInt(), durationSec.toInt())
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeEmbeddedPlayer(
    track: Track,
    isPlaying: Boolean,
    reloadNonce: Int,
    modifier: Modifier = Modifier,
    onPlaybackStateChanged: (Boolean) -> Unit,
    onProgressUpdated: (Int, Int) -> Unit,
    onTrackEnded: () -> Unit
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isPlayerReady by remember { mutableStateOf(false) }

    val htmlContent = remember {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
            <style>
                html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #0B0D0F; overflow: hidden; }
                #player { width: 100%; height: 100%; }
            </style>
        </head>
        <body>
            <div id="player"></div>
            <script>
                var tag = document.createElement('script');
                tag.src = "https://www.youtube.com/iframe_api";
                var firstScriptTag = document.getElementsByTagName('script')[0];
                firstScriptTag.parentNode.insertBefore(tag, firstScriptTag);

                var player;
                var timerId;

                function onYouTubeIframeAPIReady() {
                    player = new YT.Player('player', {
                        width: '100%',
                        height: '100%',
                        playerVars: {
                            playsinline: 1,
                            autoplay: 0,
                            controls: 1,
                            rel: 0,
                            modestbranding: 1,
                            fs: 1
                        },
                        events: {
                            'onReady': function() {
                                if (window.AndroidBridge) { window.AndroidBridge.onPlayerReady(); }
                                startProgressLoop();
                            },
                            'onStateChange': function(event) {
                                if (window.AndroidBridge) { window.AndroidBridge.onPlayerStateChange(event.data); }
                            }
                        }
                    });
                }

                function startProgressLoop() {
                    if (timerId) clearInterval(timerId);
                    timerId = setInterval(function() {
                        if (player && typeof player.getCurrentTime === 'function') {
                            try {
                                var cur = player.getCurrentTime() || 0;
                                var dur = player.getDuration() || 0;
                                if (window.AndroidBridge) { window.AndroidBridge.onTimeUpdate(cur, dur); }
                            } catch (e) {}
                        }
                    }, 1000);
                }

                function loadDirectVideo(videoId, autoplay) {
                    if (!player) return;
                    if (autoplay) {
                        player.loadVideoById(videoId);
                    } else {
                        player.cueVideoById(videoId);
                    }
                }

                function loadSearchQuery(query, autoplay) {
                    if (!player) return;
                    if (autoplay) {
                        player.loadPlaylist({ listType: 'search', list: query, index: 0 });
                    } else {
                        player.cuePlaylist({ listType: 'search', list: query, index: 0 });
                    }
                }

                function setPlayback(play) {
                    if (!player) return;
                    if (play) { player.playVideo(); } else { player.pauseVideo(); }
                }
            </script>
        </body>
        </html>
        """.trimIndent()
    }

    LaunchedEffect(track.videoId, track.searchQuery, reloadNonce, isPlayerReady) {
        val webView = webViewRef ?: return@LaunchedEffect
        if (!isPlayerReady) return@LaunchedEffect
        val useDirectId = track.videoId.isNotBlank() &&
            (track.genre == "YouTube Müzik" || track.videoId in CuratedTurkishRapCatalog.verifiedDirectIds)
        val autoplay = if (isPlaying) "true" else "false"
        if (useDirectId) {
            val safeId = JSONObject.quote(track.videoId)
            webView.evaluateJavascript("loadDirectVideo($safeId, $autoplay);", null)
        } else {
            val q = track.searchQuery.ifBlank { "${track.artist} ${track.title}" }
            val safeQ = JSONObject.quote(q)
            webView.evaluateJavascript("loadSearchQuery($safeQ, $autoplay);", null)
        }
    }

    LaunchedEffect(isPlaying, isPlayerReady) {
        val webView = webViewRef ?: return@LaunchedEffect
        if (!isPlayerReady) return@LaunchedEffect
        webView.evaluateJavascript("setPlayback(${if (isPlaying) "true" else "false"});", null)
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(Color.parseColor("#0B0D0F"))
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                webChromeClient = WebChromeClient()
                webViewClient = WebViewClient()
                addJavascriptInterface(
                    YouTubeBridge(
                        onReady = { post { isPlayerReady = true } },
                        onStateChanged = { state ->
                            post {
                                when (state) {
                                    1 -> onPlaybackStateChanged(true)
                                    2 -> onPlaybackStateChanged(false)
                                    0 -> onTrackEnded()
                                }
                            }
                        },
                        onProgress = { cur, dur ->
                            post { onProgressUpdated(cur, dur) }
                        }
                    ),
                    "AndroidBridge"
                )
                loadDataWithBaseURL(
                    "https://www.youtube.com",
                    htmlContent,
                    "text/html",
                    "UTF-8",
                    null
                )
                webViewRef = this
            }
        }
    )
}
