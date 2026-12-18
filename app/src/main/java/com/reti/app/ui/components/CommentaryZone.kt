package com.reti.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reti.app.theme.RetiSet
import com.reti.app.theme.RetiType
import com.reti.app.ui.sheets.RetiIcons

private data class CommentSlideState(
    val text: String,
    val tag: String?,
    val viewingPrevious: Boolean,
    val accentHeader: Boolean,
)

/**
 * Centered, balanced single-comment readout with horizontal swipe-left recall
 * to read the previous move's comment (and swipe right to return to the latest),
 * plus seamless display for strategic Coaching Hints and Puzzle prompts.
 */
@Composable
fun MoveCommentaryZone(
    comment: String,
    tag: String?,
    viewingPrevious: Boolean,
    canSwipeToPrevious: Boolean,
    showAccentHeader: Boolean,
    onShowPrevious: () -> Unit,
    onShowCurrent: () -> Unit,
    onToggleView: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 28.dp.toPx() }

    val latestCanSwipe by rememberUpdatedState(canSwipeToPrevious)
    val latestViewingPrev by rememberUpdatedState(viewingPrevious)
    val latestOnPrev by rememberUpdatedState(onShowPrevious)
    val latestOnCurr by rememberUpdatedState(onShowCurrent)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                var totalDrag = 0f
                var triggered = false
                detectHorizontalDragGestures(
                    onDragStart = {
                        totalDrag = 0f
                        triggered = false
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        if (!latestCanSwipe || triggered) return@detectHorizontalDragGestures
                        totalDrag += dragAmount
                        if (totalDrag <= -swipeThresholdPx && !latestViewingPrev) {
                            triggered = true
                            latestOnPrev()
                        } else if (totalDrag >= swipeThresholdPx && latestViewingPrev) {
                            triggered = true
                            latestOnCurr()
                        }
                    },
                )
            }
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val state = CommentSlideState(comment, tag, viewingPrevious, showAccentHeader)
        AnimatedContent(
            targetState = state,
            transitionSpec = {
                val switchingPages = initialState.viewingPrevious != targetState.viewingPrevious
                if (switchingPages) {
                    val toPrevious = targetState.viewingPrevious
                    val enterDir = if (toPrevious) 1 else -1
                    (slideInHorizontally(tween(220)) { (it * 0.16f * enterDir).toInt() } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(170)) { (-it * 0.16f * enterDir).toInt() } + fadeOut(tween(150)))
                } else {
                    fadeIn(animationSpec = tween(240)) togetherWith fadeOut(animationSpec = tween(140))
                }
            },
            label = "MoveCommentaryZone",
            modifier = Modifier.fillMaxWidth(),
        ) { target ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (target.accentHeader && !target.tag.isNullOrBlank()) {
                    Text(
                        text = target.tag,
                        style = type.monoAccent,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                }

                Text(
                    text = target.text,
                    style = type.body,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (canSwipeToPrevious && !showAccentHeader) {
            Spacer(Modifier.height(7.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onToggleView,
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (viewingPrevious) {
                    val label = if (!tag.isNullOrBlank()) "Previous · $tag" else "Previous move"
                    Text(text = label, style = type.monoAccent, maxLines = 1)
                }
                Box(
                    modifier = Modifier
                        .size(if (!viewingPrevious) 5.dp else 4.dp)
                        .clip(CircleShape)
                        .background(if (!viewingPrevious) set.accent else set.mutedDim.copy(alpha = 0.45f)),
                )
                Box(
                    modifier = Modifier
                        .size(if (viewingPrevious) 5.dp else 4.dp)
                        .clip(CircleShape)
                        .background(if (viewingPrevious) set.accent else set.mutedDim.copy(alpha = 0.45f)),
                )
            }
        }
    }
}

@Composable
fun PuzzleSolvedBanner(
    title: String,
    note: String,
    onNextPuzzle: () -> Unit,
    onRetry: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(set.surfaceElev)
            .border(1.dp, set.accentHairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(text = "Solved · $title", style = type.rowTitle.copy(color = set.accent))
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(set.accent)
                    .clickable(onClick = onNextPuzzle)
                    .padding(horizontal = 13.dp, vertical = 7.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "Next puzzle", style = type.pill.copy(color = set.onAccent))
                    Spacer(Modifier.width(5.dp))
                    Icon(
                        imageVector = RetiIcons.Next,
                        contentDescription = null,
                        tint = set.onAccent,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = note,
            style = type.body,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(8.dp))
        QuietActionChip(label = "Replay puzzle", icon = RetiIcons.Rematch, onClick = onRetry)
    }
}

@Composable
fun GameOverBanner(
    title: String,
    subtitle: String,
    finalNote: String?,
    primaryLabel: String,
    onPrimaryAction: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(set.surfaceElev)
            .border(1.dp, set.accentHairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = type.rowTitle.copy(color = set.accent))
                Text(text = subtitle, style = type.rowSub)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(set.accent)
                    .clickable(onClick = onPrimaryAction)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (primaryLabel == "Rematch") RetiIcons.Rematch else RetiIcons.Trophy,
                        contentDescription = null,
                        tint = set.onAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(text = primaryLabel, style = type.pill.copy(color = set.onAccent))
                }
            }
        }
        if (!finalNote.isNullOrBlank()) {
            Spacer(Modifier.height(7.dp))
            Text(
                text = finalNote,
                style = type.body,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun QuietActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(set.surface)
            .border(1.dp, set.hairline, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = set.muted, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(5.dp))
        Text(text = label, style = type.mono.copy(color = set.inkSoft))
    }
}
