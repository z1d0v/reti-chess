package com.reti.app.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reti.app.chess.AscentRecord
import com.reti.app.chess.ClockPreset
import com.reti.app.chess.Difficulty
import com.reti.app.chess.EngineKind
import com.reti.app.chess.GameMode
import com.reti.app.chess.PuzzleCatalog
import com.reti.app.chess.PuzzleTier
import com.reti.app.data.SidePreference
import com.reti.app.theme.RetiSet
import com.reti.app.theme.RetiType

private enum class HubSection {
    COMPUTER,
    PASS_AND_PLAY,
    TABLETOP,
    PUZZLES,
}

/**
 * Unified `+` Play Hub opened from the bottom navbar.
 * Organizes all 5 play styles — Computer, Pass & play, Tabletop, Ascent, and Puzzles —
 * in an uncluttered, thumb-friendly 2-row Zen selector.
 */
@Composable
fun PlayHubSheet(
    currentMode: GameMode,
    isPuzzleMode: Boolean,
    currentDifficulty: Difficulty,
    currentClock: ClockPreset,
    activeEngine: EngineKind,
    hasActiveAscent: Boolean,
    activeAscentRungElo: Int?,
    ascentRecord: AscentRecord,
    canResignCurrentGame: Boolean,
    solvedPuzzleIds: Set<String>,
    activePuzzleId: String?,
    onStartGame: (GameMode, SidePreference, Difficulty, ClockPreset) -> Unit,
    onRequestResign: () -> Unit,
    onOpenAscent: () -> Unit,
    onStartPuzzle: (String) -> Unit,
    onStartNextPuzzle: (PuzzleTier?) -> Unit,
    onDismiss: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current

    var section by remember {
        mutableStateOf(
            when {
                isPuzzleMode -> HubSection.PUZZLES
                currentMode == GameMode.PASS_AND_PLAY -> HubSection.PASS_AND_PLAY
                currentMode == GameMode.TABLETOP -> HubSection.TABLETOP
                else -> HubSection.COMPUTER
            },
        )
    }
    var sidePref by remember { mutableStateOf(SidePreference.WHITE) }
    var difficulty by remember { mutableStateOf(currentDifficulty) }
    var clock by remember { mutableStateOf(currentClock) }
    var puzzleTier by remember { mutableStateOf<PuzzleTier?>(null) }

    RetiBottomSheet(
        title = "Play",
        subtitle = "Choose a mode and set the table.",
        onDismiss = onDismiss,
    ) {
        // Row 1: Direct play modes (Computer · Pass & play · Tabletop)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HubModeTile(
                label = "Computer",
                icon = RetiIcons.Computer,
                selected = section == HubSection.COMPUTER,
                onClick = { section = HubSection.COMPUTER },
                modifier = Modifier.weight(1f),
            )
            HubModeTile(
                label = "Pass & play",
                icon = RetiIcons.PassPlay,
                selected = section == HubSection.PASS_AND_PLAY,
                onClick = { section = HubSection.PASS_AND_PLAY },
                modifier = Modifier.weight(1f),
            )
            HubModeTile(
                label = "Tabletop",
                icon = RetiIcons.Tabletop,
                selected = section == HubSection.TABLETOP,
                onClick = { section = HubSection.TABLETOP },
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(8.dp))

        // Row 2: Structured modes (Ascent · Puzzles)
        val ascentTileLabel = when {
            hasActiveAscent && activeAscentRungElo != null -> "Ascent · $activeAscentRungElo"
            ascentRecord.hasRecord -> "Ascent · ${ascentRecord.bestRunElo}"
            else -> "Ascent"
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HubModeTile(
                label = ascentTileLabel,
                icon = RetiIcons.Ascent,
                selected = false,
                showAccentDot = hasActiveAscent,
                onClick = onOpenAscent,
                modifier = Modifier.weight(1f),
            )
            HubModeTile(
                label = "Puzzles",
                icon = RetiIcons.Puzzle,
                selected = section == HubSection.PUZZLES,
                onClick = { section = HubSection.PUZZLES },
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(18.dp))

        when (section) {
            HubSection.COMPUTER, HubSection.PASS_AND_PLAY, HubSection.TABLETOP -> {
                val selectedMode = when (section) {
                    HubSection.COMPUTER -> GameMode.VS_COMPUTER
                    HubSection.PASS_AND_PLAY -> GameMode.PASS_AND_PLAY
                    else -> GameMode.TABLETOP
                }

                Text(text = selectedMode.subtitle, style = type.rowSub)

                if (selectedMode == GameMode.VS_COMPUTER) {
                    Spacer(Modifier.height(16.dp))
                    Text(text = "PLAY AS", style = type.sectionLabel)
                    Spacer(Modifier.height(9.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (pref in SidePreference.entries) {
                            RetiPillChip(
                                label = pref.label,
                                selected = sidePref == pref,
                                onClick = { sidePref = pref },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = "STRENGTH", style = type.sectionLabel)
                        Text(text = activeEngine.label, style = type.mono)
                    }
                    Spacer(Modifier.height(9.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (tier in Difficulty.entries) {
                            val selected = difficulty == tier
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) set.accentWash else set.surfaceElev)
                                    .border(
                                        1.dp,
                                        if (selected) set.accent else set.hairline,
                                        RoundedCornerShape(10.dp),
                                    )
                                    .clickable { difficulty = tier }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = tier.label,
                                    style = type.rowTitle.copy(color = if (selected) set.accent else set.ink),
                                )
                                Text(
                                    text = tier.subtitle,
                                    style = type.mono.copy(color = if (selected) set.ink else set.muted),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(text = "CLOCK", style = type.sectionLabel)
                Spacer(Modifier.height(9.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (preset in ClockPreset.entries) {
                        RetiPillChip(
                            label = preset.label,
                            selected = clock == preset,
                            onClick = { clock = preset },
                            modifier = Modifier.weight(if (preset == ClockPreset.UNTIMED) 1.35f else 1f),
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(set.accent)
                        .clickable { onStartGame(selectedMode, sidePref, difficulty, clock) }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Start game",
                        style = type.rowTitle.copy(color = set.onAccent),
                    )
                }

                if (canResignCurrentGame) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, set.hairline, RoundedCornerShape(10.dp))
                            .clickable(onClick = onRequestResign)
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Resign current game",
                            style = type.pill.copy(color = set.muted),
                        )
                    }
                }
            }

            HubSection.PUZZLES -> {
                val filtered = remember(puzzleTier) {
                    if (puzzleTier == null) PuzzleCatalog.ALL
                    else PuzzleCatalog.ALL.filter { it.tier == puzzleTier }
                }
                val totalSolved = PuzzleCatalog.ALL.count { it.id in solvedPuzzleIds }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = "TACTICS & STUDIES", style = type.sectionLabel)
                    Text(
                        text = "$totalSolved / ${PuzzleCatalog.ALL.size} solved",
                        style = type.monoAccent,
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Primary quick-start CTA for the next unsolved puzzle
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(set.accent)
                        .clickable { onStartNextPuzzle(puzzleTier) }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (totalSolved == 0) "Start first puzzle" else "Play next puzzle",
                        style = type.rowTitle.copy(color = set.onAccent),
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Tier filters (2 clean rows so pills never crowd or clip)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    RetiPillChip(
                        label = "All",
                        selected = puzzleTier == null,
                        onClick = { puzzleTier = null },
                        modifier = Modifier.weight(0.85f),
                    )
                    RetiPillChip(
                        label = PuzzleTier.BEGINNER.label,
                        selected = puzzleTier == PuzzleTier.BEGINNER,
                        onClick = { puzzleTier = PuzzleTier.BEGINNER },
                        modifier = Modifier.weight(1.1f),
                    )
                    RetiPillChip(
                        label = PuzzleTier.INTERMEDIATE.label,
                        selected = puzzleTier == PuzzleTier.INTERMEDIATE,
                        onClick = { puzzleTier = PuzzleTier.INTERMEDIATE },
                        modifier = Modifier.weight(1.3f),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    RetiPillChip(
                        label = PuzzleTier.ADVANCED.label,
                        selected = puzzleTier == PuzzleTier.ADVANCED,
                        onClick = { puzzleTier = PuzzleTier.ADVANCED },
                        modifier = Modifier.weight(1f),
                    )
                    RetiPillChip(
                        label = PuzzleTier.STUDY.label,
                        selected = puzzleTier == PuzzleTier.STUDY,
                        onClick = { puzzleTier = PuzzleTier.STUDY },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (puzzle in filtered) {
                        val isSolved = puzzle.id in solvedPuzzleIds
                        val isCurrent = puzzle.id == activePuzzleId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isCurrent) set.accentWash else set.surfaceElev)
                                .border(
                                    1.dp,
                                    if (isCurrent) set.accent else set.hairline,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { onStartPuzzle(puzzle.id) }
                                .padding(horizontal = 13.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(if (isSolved) set.accent else set.surface)
                                        .border(
                                            1.dp,
                                            if (isSolved) set.accent else set.hairline,
                                            CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSolved) {
                                        Icon(
                                            imageVector = RetiIcons.Check,
                                            contentDescription = "Solved",
                                            tint = set.onAccent,
                                            modifier = Modifier.size(12.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = puzzle.title,
                                        style = type.rowTitle.copy(
                                            color = if (isCurrent) set.accent else set.ink,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${puzzle.tier.label} · ${puzzle.theme}",
                                        style = type.mono,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Icon(
                                imageVector = RetiIcons.Next,
                                contentDescription = null,
                                tint = if (isCurrent) set.accent else set.mutedDim,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubModeTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    showAccentDot: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val set = RetiSet.current
    val type = RetiType.current
    val bg = if (selected) set.accentWash else set.surfaceElev
    val border = if (selected) set.accent else set.hairline
    val fg = if (selected) set.accent else set.inkSoft

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (showAccentDot) set.accent else fg,
                modifier = Modifier.size(20.dp),
            )
            if (showAccentDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(set.accent),
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            style = type.mono.copy(color = if (showAccentDot) set.accent else fg),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
