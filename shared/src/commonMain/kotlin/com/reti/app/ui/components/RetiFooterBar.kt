package com.reti.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.reti.app.theme.RetiSet
import com.reti.app.theme.RetiType
import com.reti.app.ui.sheets.RetiIcons

/**
 * Ergonomic, context-aware Zen bottom bar:
 * - Focal `+ Play` pill opens the unified 5-mode Play Hub; long-press instantly restarts the current mode/game.
 * - `Ascent` (showing your live Elo rung) appears ONLY while an Ascent run exists (long-press ends the run).
 * - `Hint` & `Next` appear in Puzzle mode; opt-in `Hint` also appears in casual vs-Computer play when enabled in Settings.
 * - `Undo` appears ONLY in casual vs-Computer play.
 * - `Settings` stays calmly anchored on the right.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RetiFooterBar(
    showAscentTab: Boolean,
    ascentTabLabel: String,
    hasLiveAscent: Boolean,
    isPuzzleMode: Boolean,
    canPuzzleHint: Boolean,
    showCoachingHint: Boolean,
    canCoachingHint: Boolean,
    coachingHintActive: Boolean,
    showUndo: Boolean,
    canUndo: Boolean,
    onOpenPlayHub: () -> Unit,
    onQuickPlay: () -> Unit,
    onAscent: () -> Unit,
    onAscentLongPress: () -> Unit,
    onPuzzleHint: () -> Unit,
    onNextPuzzle: () -> Unit,
    onCoachingHint: () -> Unit,
    onUndo: () -> Unit,
    onSettings: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = set.hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(set.accentWash)
                    .border(1.dp, set.accentHairline, RoundedCornerShape(12.dp))
                    .combinedClickable(
                        onClick = onOpenPlayHub,
                        onLongClick = onQuickPlay,
                    )
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = RetiIcons.Add,
                    contentDescription = "Play",
                    tint = set.accent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(text = "Play", style = type.pill.copy(color = set.accent))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showAscentTab) {
                    FooterButton(
                        label = ascentTabLabel,
                        icon = RetiIcons.Ascent,
                        highlighted = hasLiveAscent,
                        showBadgeDot = hasLiveAscent,
                        onClick = onAscent,
                        onLongClick = onAscentLongPress,
                    )
                }
                if (isPuzzleMode) {
                    FooterButton(
                        label = "Hint",
                        icon = RetiIcons.Hint,
                        enabled = canPuzzleHint,
                        onClick = onPuzzleHint,
                    )
                    FooterButton(
                        label = "Next",
                        icon = RetiIcons.Next,
                        onClick = onNextPuzzle,
                    )
                } else {
                    if (showCoachingHint) {
                        FooterButton(
                            label = "Hint",
                            icon = RetiIcons.Hint,
                            enabled = canCoachingHint,
                            highlighted = coachingHintActive,
                            onClick = onCoachingHint,
                        )
                    }
                    if (showUndo) {
                        FooterButton(
                            label = "Undo",
                            icon = RetiIcons.Undo,
                            enabled = canUndo,
                            onClick = onUndo,
                        )
                    }
                }
            }

            FooterButton(label = "Settings", icon = RetiIcons.Settings, onClick = onSettings)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FooterButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean = true,
    highlighted: Boolean = false,
    showBadgeDot: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val set = RetiSet.current
    val type = RetiType.current
    val tint = when {
        highlighted -> set.accent
        enabled -> set.inkSoft
        else -> set.mutedDim.copy(alpha = 0.45f)
    }

    val clickMod = if (onLongClick != null) {
        Modifier.combinedClickable(
            enabled = enabled,
            onClick = onClick,
            onLongClick = onLongClick,
        )
    } else {
        Modifier.clickable(enabled = enabled, onClick = onClick)
    }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .then(clickMod)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
            if (showBadgeDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(set.accent),
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(text = label, style = type.mono.copy(color = tint))
    }
}
