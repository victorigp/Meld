package com.meld.player

import com.metrolist.shared.model.SongItem
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Persists user-selected YouTube video overrides keyed by original song ID,
 * and keeps the current session's video search candidates so cycling is instant.
 */
object MusicVideoOverrides {
    private const val MAX_OVERRIDES = 500
    private const val MAX_SESSION_CANDIDATES = 30
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val mutex = Mutex()
    private val overrides = LinkedHashMap<String, String>()
    private val videoModeOverrides = LinkedHashMap<String, Boolean>()
    private var videoModeLoaded = false
    private var videoModeSnapshot: Map<String, Boolean> = emptyMap()
    private val officialAudioOverrides = LinkedHashMap<String, Boolean>()
    private var officialAudioLoaded = false
    private var officialAudioSnapshot: Map<String, Boolean> = emptyMap()
    private val sessionCandidates = LinkedHashMap<String, List<SongItem>>()
    private val initialVideos = LinkedHashMap<String, SongItem>()
    private var loaded = false

    fun getPreferredVideoMode(songId: String): Boolean? {
        if (!videoModeLoaded) {
            val raw = Settings.shared.meldSongVideoModeOverridesJson
            if (raw.isNotBlank() && raw != "{}") {
                runCatching {
                    val obj = json.parseToJsonElement(raw).jsonObject
                    val parsed = LinkedHashMap<String, Boolean>()
                    for ((key, value) in obj) {
                        val mode = value.jsonPrimitive.booleanOrNull ?: continue
                        parsed[key] = mode
                    }
                    videoModeSnapshot = parsed
                }
            }
            videoModeLoaded = true
        }
        return videoModeSnapshot[songId]
    }

    suspend fun setPreferredVideoMode(
        songId: String,
        wantVideo: Boolean,
    ) {
        if (songId.isBlank()) return
        mutex.withLock {
            if (videoModeOverrides.isEmpty()) {
                val raw = Settings.shared.meldSongVideoModeOverridesJson
                if (raw.isNotBlank() && raw != "{}") {
                    runCatching {
                        val obj = json.parseToJsonElement(raw).jsonObject
                        for ((key, value) in obj) {
                            val mode = value.jsonPrimitive.booleanOrNull ?: continue
                            videoModeOverrides[key] = mode
                        }
                    }
                }
            }
            videoModeLoaded = true
            videoModeOverrides.remove(songId)
            videoModeOverrides[songId] = wantVideo
            while (videoModeOverrides.size > MAX_OVERRIDES) {
                videoModeOverrides.remove(videoModeOverrides.keys.first())
            }
            videoModeSnapshot = LinkedHashMap(videoModeOverrides)
            val obj =
                buildJsonObject {
                    for ((key, mode) in videoModeOverrides) {
                        put(key, JsonPrimitive(mode))
                    }
                }
            Settings.shared.meldSongVideoModeOverridesJson = json.encodeToString(JsonObject(obj))
        }
    }

    fun getPreferredOfficialAudioWithVideo(songId: String): Boolean? {
        if (!officialAudioLoaded) {
            val raw = Settings.shared.meldOfficialAudioWithVideoOverridesJson
            if (raw.isNotBlank() && raw != "{}") {
                runCatching {
                    val obj = json.parseToJsonElement(raw).jsonObject
                    val parsed = LinkedHashMap<String, Boolean>()
                    for ((key, value) in obj) {
                        val enabled = value.jsonPrimitive.booleanOrNull ?: continue
                        parsed[key] = enabled
                    }
                    officialAudioSnapshot = parsed
                }
            }
            officialAudioLoaded = true
        }
        return officialAudioSnapshot[songId]
    }

    suspend fun setPreferredOfficialAudioWithVideo(
        songId: String,
        enabled: Boolean,
    ) {
        if (songId.isBlank()) return
        mutex.withLock {
            if (officialAudioOverrides.isEmpty()) {
                val raw = Settings.shared.meldOfficialAudioWithVideoOverridesJson
                if (raw.isNotBlank() && raw != "{}") {
                    runCatching {
                        val obj = json.parseToJsonElement(raw).jsonObject
                        for ((key, value) in obj) {
                            val saved = value.jsonPrimitive.booleanOrNull ?: continue
                            officialAudioOverrides[key] = saved
                        }
                    }
                }
            }
            officialAudioLoaded = true
            officialAudioOverrides.remove(songId)
            officialAudioOverrides[songId] = enabled
            while (officialAudioOverrides.size > MAX_OVERRIDES) {
                officialAudioOverrides.remove(officialAudioOverrides.keys.first())
            }
            officialAudioSnapshot = LinkedHashMap(officialAudioOverrides)
            val obj =
                buildJsonObject {
                    for ((key, saved) in officialAudioOverrides) {
                        put(key, JsonPrimitive(saved))
                    }
                }
            Settings.shared.meldOfficialAudioWithVideoOverridesJson = json.encodeToString(JsonObject(obj))
        }
    }

    suspend fun get(songId: String): String? =
        mutex.withLock {
            ensureLoadedLocked()
            overrides[songId]
        }

    suspend fun set(
        songId: String,
        videoId: String,
    ) {
        if (songId.isBlank() || videoId.isBlank()) return
        mutex.withLock {
            ensureLoadedLocked()
            overrides.remove(songId)
            overrides[songId] = videoId
            while (overrides.size > MAX_OVERRIDES) {
                overrides.remove(overrides.keys.first())
            }
            Settings.shared.meldMusicVideoOverridesJson = encodeLocked()
        }
    }

    suspend fun remove(songId: String) {
        if (songId.isBlank()) return
        mutex.withLock {
            ensureLoadedLocked()
            if (overrides.remove(songId) != null) {
                Settings.shared.meldMusicVideoOverridesJson = encodeLocked()
            }
        }
    }

    suspend fun getInitialVideo(songId: String): SongItem? =
        mutex.withLock { initialVideos[songId] }

    suspend fun setInitialVideo(
        songId: String,
        video: SongItem,
    ) {
        mutex.withLock {
            initialVideos.remove(songId)
            initialVideos[songId] = video
            while (initialVideos.size > MAX_SESSION_CANDIDATES) {
                initialVideos.remove(initialVideos.keys.first())
            }
        }
    }

    suspend fun getCachedCandidates(songId: String): List<SongItem>? =
        mutex.withLock { sessionCandidates[songId] }

    suspend fun setCachedCandidates(
        songId: String,
        candidates: List<SongItem>,
    ) {
        mutex.withLock {
            sessionCandidates.remove(songId)
            sessionCandidates[songId] = candidates
            while (sessionCandidates.size > MAX_SESSION_CANDIDATES) {
                sessionCandidates.remove(sessionCandidates.keys.first())
            }
        }
    }

    fun pickNextCandidate(
        candidates: List<SongItem>,
        currentVideoId: String,
    ): SongItem? {
        if (candidates.isEmpty()) return null
        val currentIndex = candidates.indexOfFirst { it.id == currentVideoId }
        val nextIndex = if (currentIndex >= 0) (currentIndex + 1) % candidates.size else 0
        return candidates[nextIndex].takeIf { it.id != currentVideoId }
    }

    private fun ensureLoadedLocked() {
        if (loaded) return
        loaded = true
        val raw = Settings.shared.meldMusicVideoOverridesJson
        if (raw.isBlank() || raw == "{}") return
        runCatching {
            val obj = json.parseToJsonElement(raw).jsonObject
            for ((key, value) in obj) {
                val videoId = value.jsonPrimitive.contentOrNull?.takeIf { it.isNotBlank() } ?: continue
                overrides[key] = videoId
            }
        }
    }

    private fun encodeLocked(): String {
        val obj =
            buildJsonObject {
                for ((key, videoId) in overrides) {
                    put(key, JsonPrimitive(videoId))
                }
            }
        return json.encodeToString(JsonObject(obj))
    }
}
