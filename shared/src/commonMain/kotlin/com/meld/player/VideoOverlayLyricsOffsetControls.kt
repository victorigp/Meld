@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.meld.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.meld_lyrics_offset_decrease
import com.metrolist.shared.generated.resources.meld_lyrics_offset_increase
import com.metrolist.shared.ui.player.VideoOverlayFullscreenButton
import com.metrolist.shared.ui.tv.tvFocusHighlight
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private const val OFFSET_STEP_MS = 250
private const val FEEDBACK_DURATION_MS = 1000
private val PositiveFeedbackColor = Color(0xFF86EFAC)
private val NegativeFeedbackColor = Color(0xFFEF4444)

private data class OffsetFeedbackEvent(
    val id: Long,
    val deltaMs: Int,
)

/**
 * Compact overlay row placed on the video or cover art.
 * Shows -250 / +250 lyrics offset buttons (with floating feedback matching SpotifyLyrics)
 * immediately to the left of the fullscreen button whenever lyrics are active.
 */
@Composable
internal fun VideoOverlayActionBar(
    showLyricsOffsetControls: Boolean,
    offsetMs: Int,
    onOffsetChange: (Int) -> Unit,
    onFullscreenClick: (() -> Unit)?,
    showFullscreenButton: Boolean,
    modifier: Modifier = Modifier,
) {
    val feedbacks = remember { mutableStateListOf<OffsetFeedbackEvent>() }
    var nextId by remember { mutableLongStateOf(0L) }

    fun adjustOffset(delta: Int) {
        val updated = (offsetMs.toLong() + delta).coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
        onOffsetChange(updated)
        feedbacks.add(OffsetFeedbackEvent(id = nextId++, deltaMs = delta))
    }

    Box(modifier = modifier, contentAlignment = Alignment.BottomEnd) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                if (!showFullscreenButton && onFullscreenClick != null) {
                    Modifier.padding(end = 48.dp)
                } else {
                    Modifier
                },
        ) {
            if (showLyricsOffsetControls) {
                val decreaseLabel = stringResource(Res.string.meld_lyrics_offset_decrease)
                val increaseLabel = stringResource(Res.string.meld_lyrics_offset_increase)
                val shape = RoundedCornerShape(16.dp)
                val colors =
                    IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.2f),
                        contentColor = Color.White,
                    )
                FilledTonalIconButton(
                    onClick = { adjustOffset(-OFFSET_STEP_MS) },
                    colors = colors,
                    modifier =
                        Modifier
                            .size(36.dp, 32.dp)
                            .tvFocusHighlight(shape)
                            .semantics { contentDescription = decreaseLabel },
                    shapes = IconButtonDefaults.shapes(shape = shape),
                ) {
                    Text(
                        text = "-",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                FilledTonalIconButton(
                    onClick = { adjustOffset(OFFSET_STEP_MS) },
                    colors = colors,
                    modifier =
                        Modifier
                            .size(36.dp, 32.dp)
                            .tvFocusHighlight(shape)
                            .semantics { contentDescription = increaseLabel },
                    shapes = IconButtonDefaults.shapes(shape = shape),
                ) {
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (showFullscreenButton) {
                VideoOverlayFullscreenButton(onClick = onFullscreenClick)
            }
        }

        feedbacks.forEach { event ->
            FloatingOffsetBadge(
                event = event,
                onFinished = { feedbacks.removeAll { it.id == event.id } },
                modifier = Modifier.align(Alignment.TopCenter).padding(bottom = 36.dp),
            )
        }
    }
}

@Composable
private fun FloatingOffsetBadge(
    event: OffsetFeedbackEvent,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = remember(event.id) { Animatable(0f) }
    LaunchedEffect(event.id) {
        launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = FEEDBACK_DURATION_MS, easing = FastOutSlowInEasing),
            )
            onFinished()
        }
    }
    val isPositive = event.deltaMs > 0
    val label = if (isPositive) "+${event.deltaMs}" else "${event.deltaMs}"
    val color = if (isPositive) PositiveFeedbackColor else NegativeFeedbackColor
    val t = progress.value
    val alpha =
        if (t < 0.2f) {
            t / 0.2f
        } else {
            1f - ((t - 0.2f) / 0.8f)
        }.coerceIn(0f, 1f)
    val scale =
        if (t < 0.2f) {
            0.8f + (t / 0.2f) * 0.3f
        } else {
            1.1f - ((t - 0.2f) / 0.8f) * 0.1f
        }
    val translationY = -12f - (t * 48f)

    Text(
        text = label,
        color = color,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        modifier =
            modifier.graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
                this.translationY = translationY
            },
    )
}
