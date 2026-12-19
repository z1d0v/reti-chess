package com.reti.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.unit.Dp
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

private val TAG_SLOT_HEIGHT = 18.dp
private val TAG_BODY_GAP = 4.dp
private val BODY_NAV_GAP = 4.dp
private val NAV_SLOT_HEIGHT = 26.dp
private val FIXED_CHROME_HEIGHT = TAG_SLOT_HEIGHT + TAG_BODY_GAP + BODY_NAV_GAP + NAV_SLOT_HEIGHT

/**
 * Centered, balanced single-comment readout with Western left-to-right chronological recall
 * (Past ← → Present) and strictly locked 3-band vertical geometry:
 * - Tag line (`Your move · Nf3`), body line 1, and the bottom timeline row (`‹ Previous  ● ○  Latest ›`)
 *   all stay pinned to the exact same vertical coordinates on every move (1–4 lines, Previous/Latest,
 *   first move, or Coaching Hint) so nothing shifts as comments change length.
 * - **Swipe right** (or tap `‹ Previous`) pulls the previous move's comment in from the left.
 * - **Swipe left** (or tap `Latest ›`) returns forward to the latest move's comment from the right.
 * - Passive move metadata (`Your move · Nf3`) stays in calm neutral [set.muted] ink; accent color
 *   is reserved strictly for interactive controls and the active timeline dot.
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

    val idealBodyHeight = with(density) { (type.body.lineHeight * 4).toDp() } + 2.dp

    BoxWithConstraints(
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
                        // Western chronology (Past on Left, Latest on Right):
                        // drag right (+) pulls Previous in from the left; drag left (-) advances to Latest.
                        if (totalDrag >= swipeThresholdPx && !latestViewingPrev) {
                            triggered = true
                            latestOnPrev()
                        } else if (totalDrag <= -swipeThresholdPx && latestViewingPrev) {
                            triggered = true
                            latestOnCurr()
                        }
                    },
                )
            }
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Invariant per-device body height: holds up to 4 full lines without ever resizing between moves.
        val bodyHeight: Dp = if (maxHeight != Dp.Infinity) {
            minOf(idealBodyHeight, (maxHeight - FIXED_CHROME_HEIGHT).coerceAtLeast(44.dp))
        } else {
            idealBodyHeight
        }
        val state = CommentSlideState(comment, tag, viewingPrevious, showAccentHeader)

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedContent(
                targetState = state,
                transitionSpec = {
                    val sameContent = initialState.text == targetState.text && initialState.tag == targetState.tag
                    val switchingPages = !sameContent && initialState.viewingPrevious != targetState.viewingPrevious
                    val transition = when {
                        sameContent -> EnterTransition.None togetherWith ExitTransition.None
                        switchingPages -> {
                            val toPrevious = targetState.viewingPrevious
                            // Previous enters from the left (-1); Latest enters from the right (+1).
                            val enterDir = if (toPrevious) -1 else 1
                            (slideInHorizontally(tween(220)) { (it * 0.16f * enterDir).toInt() } + fadeIn(tween(220))) togetherWith
                                (slideOutHorizontally(tween(170)) { (-it * 0.16f * enterDir).toInt() } + fadeOut(tween(150)))
                        }
                        else -> fadeIn(animationSpec = tween(240)) togetherWith fadeOut(animationSpec = tween(140))
                    }
                    transition using null
                },
                contentAlignment = Alignment.TopCenter,
                label = "MoveCommentaryZone",
                modifier = Modifier.fillMaxWidth(),
            ) { target ->
                CommentarySlotContent(
                    text = target.text,
                    tag = target.tag,
                    accentHeader = target.accentHeader,
                    bodyHeight = bodyHeight,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(BODY_NAV_GAP))

            // Permanently reserved timeline row so `‹ Previous  ● ○  Latest ›` never shifts vertically
            // from move 1 to move 100 or when toggling between Previous, Latest, and Coaching Hints.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(NAV_SLOT_HEIGHT),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = canSwipeToPrevious && !showAccentHeader,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(120)),
                ) {
                    // Balanced 3-zone timeline control: dots remain optically dead-center (`● ○` Past | `○ ●` Latest)
                    // while clickable navigation sits cleanly on the side you move toward.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            if (!viewingPrevious) {
                                Text(
                                    text = "‹ Previous",
                                    style = type.monoAccent,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = onShowPrevious,
                                        )
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onToggleView,
                                )
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            // Fixed 5.dp wrappers keep dot centers rock-steady when active size toggles 4.dp <-> 5.dp
                            Box(modifier = Modifier.size(5.dp), contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(if (viewingPrevious) 5.dp else 4.dp)
                                        .clip(CircleShape)
                                        .background(if (viewingPrevious) set.accent else set.mutedDim.copy(alpha = 0.45f)),
                                )
                            }
                            Box(modifier = Modifier.size(5.dp), contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(if (!viewingPrevious) 5.dp else 4.dp)
                                        .clip(CircleShape)
                                        .background(if (!viewingPrevious) set.accent else set.mutedDim.copy(alpha = 0.45f)),
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (viewingPrevious) {
                                Text(
                                    text = "Latest ›",
                                    style = type.monoAccent,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = onShowCurrent,
                                        )
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentarySlotContent(
    text: String,
    tag: String?,
    accentHeader: Boolean,
    bodyHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val set = RetiSet.current
    val type = RetiType.current

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(TAG_SLOT_HEIGHT),
            contentAlignment = Alignment.Center,
        ) {
            if (!tag.isNullOrBlank()) {
                Text(
                    text = tag,
                    style = if (accentHeader) type.monoAccent else type.mono.copy(color = set.muted),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(TAG_BODY_GAP))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(bodyHeight),
            contentAlignment = Alignment.TopCenter,
        ) {
            Text(
                text = text,
                style = type.body,
                textAlign = TextAlign.Center,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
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
                        imageVector = if (primaryLabel == "Rematch") RetiIcons.Rematch else RetiIcons.Ascent,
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
