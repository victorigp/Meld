/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.meld.android.spotifylyrics

import com.metrolist.shared.model.SongItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import timber.log.Timber
import java.util.concurrent.TimeUnit

/**
 * Manages push-based synchronization of the current playback state to the
 * SpotifyLyrics web app backend. Sends HTTP POST payloads containing track info,
 * progress, and play state whenever significant player events occur.
 *
 * Implements a 300ms debounce on manual events (seek, rapid play/pause) to
 * prevent flooding the server. A periodic heartbeat sends progress updates
 * every [HEARTBEAT_INTERVAL_MS] while music is playing.
 */
class SpotifyLyricsSyncManager(
    private val scope: CoroutineScope,
    @Volatile var syncId: String,
    @Volatile var endpointUrl: String = DEFAULT_ENDPOINT_URL,
) {
    private val client: OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()

    private var debounceJob: Job? = null
    private var heartbeatJob: Job? = null

    private var lastSong: SongItem? = null
    private var lastIsPlaying: Boolean = false

    var positionSupplier: (() -> Long)? = null
    var durationSupplier: (() -> Long)? = null

    /**
     * Called when the track changes. Sends an immediate update (debounced).
     */
    fun onTrackChanged(song: SongItem?, isPlaying: Boolean) {
        lastSong = song
        lastIsPlaying = isPlaying
        sendDebounced()
        manageHeartbeat(isPlaying)
    }

    /**
     * Called when play/pause state changes.
     */
    fun onPlayStateChanged(isPlaying: Boolean, song: SongItem?) {
        lastSong = song ?: lastSong
        lastIsPlaying = isPlaying
        sendDebounced()
        manageHeartbeat(isPlaying)
    }

    /**
     * Called on seek / position discontinuity.
     */
    fun onSeek(song: SongItem?) {
        lastSong = song ?: lastSong
        sendDebounced()
    }

    /**
     * Stops the manager and cancels all pending work, sending a final
     * "not playing" payload on a standalone IO scope so teardown cancellation
     * does not abort it.
     */
    fun destroy() {
        debounceJob?.cancel()
        heartbeatJob?.cancel()
        val song = lastSong ?: return
        val progressMs = positionSupplier?.invoke() ?: 0L
        val durationMs = durationSupplier?.invoke()
        val finalSyncId = syncId
        val finalUrl = endpointUrl
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            sendPayload(song, false, progressMs, durationMs, finalSyncId, finalUrl)
        }
    }

    private fun sendDebounced() {
        debounceJob?.cancel()
        debounceJob =
            scope.launch {
                delay(DEBOUNCE_MS)
                val song = lastSong ?: return@launch
                val progressMs = positionSupplier?.invoke() ?: 0L
                val durationMs = durationSupplier?.invoke()
                withContext(Dispatchers.IO) {
                    sendPayload(song, lastIsPlaying, progressMs, durationMs, syncId, endpointUrl)
                }
            }
    }

    private fun manageHeartbeat(isPlaying: Boolean) {
        if (isPlaying) {
            if (heartbeatJob?.isActive != true) {
                heartbeatJob =
                    scope.launch {
                        while (isActive) {
                            delay(HEARTBEAT_INTERVAL_MS)
                            val song = lastSong ?: continue
                            if (!lastIsPlaying) break
                            val progressMs = positionSupplier?.invoke() ?: 0L
                            val durationMs = durationSupplier?.invoke()
                            withContext(Dispatchers.IO) {
                                sendPayload(song, true, progressMs, durationMs, syncId, endpointUrl)
                            }
                        }
                    }
            }
        } else {
            heartbeatJob?.cancel()
            heartbeatJob = null
        }
    }

    private fun sendPayload(
        song: SongItem,
        isPlaying: Boolean,
        progressMs: Long,
        durationMs: Long?,
        currentSyncId: String,
        currentEndpointUrl: String,
    ) {
        if (currentSyncId.isBlank() || currentEndpointUrl.isBlank()) return

        try {
            val finalDurationMs =
                durationMs
                    ?.takeIf { it > 0 }
                    ?: ((song.duration ?: 0L) * 1000L)

            val trackJson =
                JSONObject().apply {
                    put("name", song.title)
                    put("artist", song.artists.joinToString(", ") { it.name })
                    put("album", song.album?.name ?: "")
                    put("duration_ms", finalDurationMs)
                }

            val payload =
                JSONObject().apply {
                    put("syncId", currentSyncId)
                    put("isPlaying", isPlaying)
                    put("progress_ms", progressMs)
                    put("track", trackJson)
                    put("timestamp", System.currentTimeMillis())
                }

            val body =
                payload
                    .toString()
                    .toRequestBody("application/json; charset=utf-8".toMediaType())

            val request =
                Request.Builder()
                    .url(currentEndpointUrl)
                    .post(body)
                    .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Timber.tag(TAG).w("SpotifyLyrics sync POST failed: HTTP ${response.code}")
                } else {
                    Timber.tag(TAG).d(
                        "SpotifyLyrics sync: sent progress=${progressMs}ms isPlaying=$isPlaying track=\"${song.title}\"",
                    )
                }
            }
        } catch (e: Exception) {
            Timber.tag(TAG).w(e, "SpotifyLyrics sync: network error (non-fatal)")
        }
    }

    companion object {
        private const val TAG = "SpotifyLyricsSync"
        private const val DEBOUNCE_MS = 300L
        private const val HEARTBEAT_INTERVAL_MS = 5_000L
        const val DEFAULT_ENDPOINT_URL =
            "https://spotify-lyrics-three.vercel.app/api/meld-sync"
    }
}
