package com.meld.player

import com.metrolist.shared.api.musicvideo.CounterpartPositionMap
import com.metrolist.shared.youtube.playback.PlaybackResource

private const val MIN_REMAINING_VIDEO_MS = 5_000L

/**
 * Combines the official audio stream from this [PlaybackResource] with the video stream from [video].
 * When [positionMap] indicates the video has an intro before the audio starts (source 0 -> target > 0),
 * records [PlaybackResource.videoStartOffsetMs] so ExoPlayer clips the video intro to stay in sync.
 */
fun PlaybackResource.withMergedVideo(
    video: PlaybackResource,
    positionMap: CounterpartPositionMap?,
): PlaybackResource {
    val firstSegment = positionMap?.segments?.firstOrNull()
    val videoDurationMs = video.durationSeconds?.times(1_000L)
    val startOffsetMs =
        firstSegment
            ?.takeIf {
                it.sourceStartMs == 0L &&
                    it.targetStartMs > 0L &&
                    (videoDurationMs == null || it.targetStartMs + MIN_REMAINING_VIDEO_MS < videoDurationMs)
            }?.targetStartMs
    return copy(
        videoUrl = video.videoUrl,
        videoHeaders = video.videoHeaders ?: video.headers,
        videoClientName = video.videoClientName ?: video.clientName,
        videoProfileId = video.videoProfileId ?: video.profileId,
        videoWidth = video.videoWidth,
        videoHeight = video.videoHeight,
        videoMimeType = video.videoMimeType,
        videoCodecs = video.videoCodecs,
        videoBitrate = video.videoBitrate,
        videoItag = video.videoItag,
        videoContentLengthBytes = video.videoContentLengthBytes,
        sabrVideoBootstrap = video.sabrVideoBootstrap,
        sabrVideoTokenSupplier = video.sabrVideoTokenSupplier ?: video.sabrTokenSupplier,
        onSabrVideoAttestationPending = video.onSabrVideoAttestationPending ?: video.onSabrAttestationPending,
        availableVideoHeights = video.availableVideoHeights,
        counterpartSource = video.counterpartSource,
        musicVideoId = video.musicVideoId ?: video.videoId,
        videoStartOffsetMs = startOffsetMs,
    )
}
