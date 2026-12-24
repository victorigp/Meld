/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.meld.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.api.lyrics.LyricsUtils
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.playback.PlaybackSeekSource
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.lyrics.InlineLyricsLine
import com.metrolist.shared.ui.components.lyrics.LYRICS_LINE_HORIZONTAL_PADDING
import com.metrolist.shared.ui.components.lyrics.rememberCaptionLyricsPositionState
import com.metrolist.shared.ui.components.lyrics.words.LocalLyricsAnimationVisible
import com.metrolist.shared.ui.player.LocalPlayerPositionActive
import com.metrolist.shared.viewmodels.PlayerViewModel
import kotlin.math.roundToInt

/**
 * Displays the current synced lyric line in the top 75% band sized as large as fits
 * without clipping or ellipsis, and the upcoming line in the bottom 25% band at the
 * normal lyrics size. Reuses [InlineLyricsLine] so font, theme/neutral colors, karaoke
 * word-by-word animation, romanization, translations, and tap-to-seek match [LyricsView].
 */
@Composable
fun OverlayLyricsView(
    viewModel: PlayerViewModel,
    lyrics: List<LyricsEntry>,
    timingOffsetMs: Int,
    onSeek: (Long, PlaybackSeekSource) -> Unit,
    isLoading: Boolean,
    textColor: Color,
    isCasting: Boolean,
    isBuffering: Boolean = false,
    modifier: Modifier = Modifier,
    fallback: @Composable () -> Unit,
) {
    if (isLoading || lyrics.isEmpty() || !LyricsUtils.hasPlaybackTiming(lyrics)) {
        fallback()
        return
    }

    val uiState by viewModel.uiState.collectAsState()
    val playbackSpeed by viewModel.playbackSpeed.collectAsState()
    val isVisible = LocalPlayerPositionActive.current
    val positionState =
        rememberCaptionLyricsPositionState(
            lyrics = lyrics,
            currentPositionFlow = viewModel.currentPosition,
            positionReader = viewModel::currentPositionMs,
            playbackSpeed = playbackSpeed,
            isPlaying = uiState.isPlaying,
            enabled = isVisible,
            songId = uiState.currentSong?.id,
            timingOffsetMs = timingOffsetMs,
            isCasting = isCasting,
            isBuffering = isBuffering,
            finalLineDurationMs = LyricsUtils.FINAL_DYNAMIC_LINE_DURATION_MS,
        )

    val currentLineIndex by remember(lyrics, positionState) {
        derivedStateOf(structuralEqualityPolicy()) {
            LyricsUtils.findCurrentLineIndex(lyrics, positionState.value)
        }
    }

    val currentLine = lyrics.getOrNull(currentLineIndex)?.takeIf { it.text.isNotBlank() }
    val nextRawLine = lyrics.getOrNull(currentLineIndex + 1)
    val nextLine =
        remember(lyrics, currentLineIndex) {
            lyrics
                .asSequence()
                .drop((currentLineIndex + 1).coerceAtLeast(0))
                .firstOrNull { !it.isBackground && it.text.isNotBlank() }
        }
    val nextLineAfterUpcoming =
        remember(lyrics, nextLine) {
            nextLine?.let { upcoming ->
                val idx = lyrics.indexOf(upcoming)
                if (idx >= 0) lyrics.getOrNull(idx + 1) else null
            }
        }

    val resolvedTextColor = Color.White
    val isPlusLighter = false
    val bodyStyle = MaterialTheme.typography.bodyLarge
    val baseLyricsTextSize = Settings.shared.lyricsTextSize.coerceAtLeast(1f)
    val lyricsLineSpacing = Settings.shared.lyricsLineSpacing
    val textMeasurer = rememberTextMeasurer()
    val positionProvider = remember(positionState) { { positionState.value } }

    CompositionLocalProvider(LocalLyricsAnimationVisible provides isVisible) {
        Column(modifier = modifier.fillMaxSize()) {
            // Top 75%: active lyric line rendered with InlineLyricsLine at max fitting size.
            Box(
                modifier = Modifier.weight(0.75f).fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = currentLineIndex to currentLine,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "overlayCurrentLyric",
                    modifier = Modifier.fillMaxSize(),
                ) { (_, activeEntry) ->
                    val text = activeEntry?.text?.trim().orEmpty()
                    if (activeEntry != null && text.isNotEmpty()) {
                        val adjustedEndTimeMs =
                            LyricsUtils.getLineEndTime(activeEntry, nextRawLine, LyricsUtils.FINAL_DYNAMIC_LINE_DURATION_MS)
                        OverlayScaledLyricsLine(
                            entry = activeEntry,
                            isActive = true,
                            distance = 0,
                            currentPosition = positionProvider,
                            adjustedEndTimeMs = adjustedEndTimeMs,
                            minFontSizeSp = MIN_CURRENT_FONT_SIZE_SP,
                            maxFontSizeSp = MAX_CURRENT_FONT_SIZE_SP,
                            baseLyricsTextSize = baseLyricsTextSize,
                            lyricsLineSpacing = lyricsLineSpacing,
                            fontFamily = bodyStyle.fontFamily,
                            textColor = resolvedTextColor,
                            isPlusLighter = isPlusLighter,
                            isPlaying = uiState.isPlaying && isVisible,
                            textMeasurer = textMeasurer,
                            onSeek = {
                                onSeek(
                                    LyricsUtils.lyricsSeekPositionForOffset(activeEntry.time, timingOffsetMs),
                                    PlaybackSeekSource("lyrics"),
                                )
                            },
                        )
                    } else {
                        Box(Modifier.fillMaxSize())
                    }
                }
            }

            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(resolvedTextColor.copy(alpha = 0.12f)),
            )

            // Bottom 25%: upcoming lyric line rendered with InlineLyricsLine at normal size (shrinking only if needed).
            Box(
                modifier = Modifier.weight(0.25f).fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = nextLine,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "overlayNextLyric",
                    modifier = Modifier.fillMaxSize(),
                ) { upcomingEntry ->
                    val text = upcomingEntry?.text?.trim().orEmpty()
                    if (upcomingEntry != null && text.isNotEmpty()) {
                        val upcomingEndTimeMs =
                            LyricsUtils.getLineEndTime(
                                upcomingEntry,
                                nextLineAfterUpcoming,
                                LyricsUtils.FINAL_DYNAMIC_LINE_DURATION_MS,
                            )
                        OverlayScaledLyricsLine(
                            entry = upcomingEntry,
                            isActive = false,
                            distance = 1,
                            currentPosition = positionProvider,
                            adjustedEndTimeMs = upcomingEndTimeMs,
                            minFontSizeSp = MIN_NEXT_FONT_SIZE_SP,
                            maxFontSizeSp = baseLyricsTextSize.coerceIn(14f, 48f),
                            baseLyricsTextSize = baseLyricsTextSize,
                            lyricsLineSpacing = lyricsLineSpacing,
                            fontFamily = bodyStyle.fontFamily,
                            textColor = resolvedTextColor,
                            isPlusLighter = isPlusLighter,
                            isPlaying = uiState.isPlaying && isVisible,
                            textMeasurer = textMeasurer,
                            onSeek = {
                                onSeek(
                                    LyricsUtils.lyricsSeekPositionForOffset(upcomingEntry.time, timingOffsetMs),
                                    PlaybackSeekSource("lyrics"),
                                )
                            },
                        )
                    } else {
                        Box(Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlayScaledLyricsLine(
    entry: LyricsEntry,
    isActive: Boolean,
    distance: Int,
    currentPosition: () -> Long,
    adjustedEndTimeMs: Long?,
    minFontSizeSp: Float,
    maxFontSizeSp: Float,
    baseLyricsTextSize: Float,
    lyricsLineSpacing: Float,
    fontFamily: FontFamily?,
    textColor: Color,
    isPlusLighter: Boolean,
    isPlaying: Boolean,
    textMeasurer: TextMeasurer,
    onSeek: () -> Unit,
) {
    val density = LocalDensity.current
    val horizontalInsetPx = with(density) { (LYRICS_LINE_HORIZONTAL_PADDING * 2).toPx() }.roundToInt()
    val verticalInsetPx = with(density) { 24.dp.toPx() }.roundToInt()
    val measuredText = entry.text.trim()

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val availableWidthPx = (with(density) { maxWidth.toPx() }.roundToInt() - horizontalInsetPx).coerceAtLeast(1)
        val availableHeightPx = (with(density) { maxHeight.toPx() }.roundToInt() - verticalInsetPx).coerceAtLeast(1)

        val fittedSizeSp: Float =
            remember(
                measuredText,
                availableWidthPx,
                availableHeightPx,
                minFontSizeSp,
                maxFontSizeSp,
                lyricsLineSpacing,
                fontFamily,
            ) {
                val baseStyle =
                    TextStyle(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                        textAlign = TextAlign.Center,
                        fontFamily = fontFamily,
                        fontFeatureSettings = "liga 0",
                        textMotion = TextMotion.Animated,
                        lineHeightStyle =
                            LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim = LineHeightStyle.Trim.Both,
                            ),
                    )
                val constraints = Constraints(maxWidth = availableWidthPx, maxHeight = availableHeightPx)
                val effectiveMin = minFontSizeSp.coerceAtMost(maxFontSizeSp)
                var low = effectiveMin
                var high = maxFontSizeSp
                var best = effectiveMin
                repeat(16) {
                    val mid = (low + high) / 2f
                    val result =
                        textMeasurer.measure(
                            text = measuredText,
                            style = baseStyle.copy(fontSize = mid.sp, lineHeight = (mid * lyricsLineSpacing).sp),
                            constraints = constraints,
                            softWrap = true,
                            overflow = TextOverflow.Clip,
                        )
                    val fits =
                        !result.didOverflowHeight &&
                            !result.didOverflowWidth &&
                            result.size.width <= availableWidthPx &&
                            result.size.height <= availableHeightPx
                    if (fits) {
                        best = mid
                        low = mid
                    } else {
                        high = mid
                    }
                }
                // Small safety margin for karaoke word glow/scale expansion.
                (best * 0.94f).coerceAtLeast(effectiveMin)
            }

        val multiplier = (fittedSizeSp / baseLyricsTextSize).coerceAtLeast(0.1f)
        val overlayShadow =
            remember(density, isActive) {
                val offsetPx = with(density) { (if (isActive) 2.dp else 1.5.dp).toPx() }
                val blurPx = with(density) { (if (isActive) 6.dp else 4.dp).toPx() }
                Shadow(color = Color.Black, offset = Offset(offsetPx, offsetPx), blurRadius = blurPx)
            }
        InlineLyricsLine(
            entry = entry,
            isActive = isActive,
            distance = distance,
            currentPosition = currentPosition,
            adjustedEndTimeMs = adjustedEndTimeMs,
            isAutoScrollEnabled = true,
            isLrcSynced = true,
            onSeek = onSeek,
            alignment = TextAlign.Center,
            textSizeMultiplier = multiplier,
            textColor = textColor,
            textMeasurer = textMeasurer,
            isPlaying = isPlaying,
            isPlusLighter = isPlusLighter,
            forceOpaque = true,
            karaokeLitColor = OVERLAY_KARAOKE_LIT_COLOR,
            textShadow = overlayShadow,
        )
    }
}

private val OVERLAY_KARAOKE_LIT_COLOR = Color(0xFF1ED760)
private const val MAX_CURRENT_FONT_SIZE_SP = 240f
private const val MIN_CURRENT_FONT_SIZE_SP = 12f
private const val MIN_NEXT_FONT_SIZE_SP = 10f
