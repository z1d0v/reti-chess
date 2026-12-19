package com.reti.app.ui.sheets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reti.app.chess.AscentRecord
import com.reti.app.chess.ClockPreset
import com.reti.app.chess.Difficulty
import com.reti.app.chess.EngineKind
import com.reti.app.chess.GameMode
import com.reti.app.chess.Piece
import com.reti.app.chess.PieceType
import com.reti.app.chess.PuzzleCatalog
import com.reti.app.chess.PuzzleTier
import com.reti.app.chess.Side
import com.reti.app.data.SidePreference
import com.reti.app.theme.PieceRenderer.drawPiece
import com.reti.app.theme.RetiSet
import com.reti.app.theme.RetiType

private enum class HubSection {
    COMPUTER,
    TWO_PLAYER,
    PUZZLES,
}

/**
 * Visual `+` Play Hub opened from the bottom navbar.
 *
 * Highlights Reti's three primary ways to play with live theme-rendered piece vignettes:
 * 1. **Ascent** — full-width Elo-ladder hero banner showcasing your rank badge & climb progress.
 * 2. **vs Computer** — single match with visual piece-side chips and rising Elo strength bars.
 * 3. **2 Players** — Human vs Human with side-by-side visual **Pass & play** vs **Tabletop** mini-boards.
 * Plus a quiet collapsible **Puzzles & Studies** strip directly underneath.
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
                currentMode == GameMode.PASS_AND_PLAY || currentMode == GameMode.TABLETOP -> HubSection.TWO_PLAYER
                else -> HubSection.COMPUTER
            },
        )
    }
    var twoPlayerMode by remember {
        mutableStateOf(if (currentMode == GameMode.TABLETOP) GameMode.TABLETOP else GameMode.PASS_AND_PLAY)
    }
    var sidePref by remember { mutableStateOf(SidePreference.WHITE) }
    var difficulty by remember { mutableStateOf(currentDifficulty) }
    var clock by remember { mutableStateOf(currentClock) }
    var puzzleTier by remember { mutableStateOf<PuzzleTier?>(null) }

    val totalSolved = remember(solvedPuzzleIds) {
        PuzzleCatalog.ALL.count { it.id in solvedPuzzleIds }
    }

    RetiBottomSheet(
        title = "Play",
        subtitle = "Choose a mode and set the table.",
        onDismiss = onDismiss,
    ) {
        // 1. HERO BANNER — Ascent (Climb to Elo Fame)
        AscentHeroBanner(
            hasActiveAscent = hasActiveAscent,
            activeRungElo = activeAscentRungElo,
            record = ascentRecord,
            onClick = onOpenAscent,
        )

        Spacer(Modifier.height(10.dp))

        // 2. VISUAL MATCH CARDS — 1 Game vs Computer · Human vs Human (2 Players)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VisualModeCard(
                title = "vs Computer",
                subtitle = "Single match",
                selected = section == HubSection.COMPUTER,
                onClick = { section = HubSection.COMPUTER },
                modifier = Modifier.weight(1f),
                vignette = { ComputerVignette() },
            )
            VisualModeCard(
                title = "2 Players",
                subtitle = "Human vs Human",
                selected = section == HubSection.TWO_PLAYER,
                onClick = { section = HubSection.TWO_PLAYER },
                modifier = Modifier.weight(1f),
                vignette = { HumanVsHumanVignette() },
            )
        }

        Spacer(Modifier.height(10.dp))

        // 3. QUIET COLLAPSIBLE STRIP — 20 Offline Puzzles & Studies
        val puzzlesSelected = section == HubSection.PUZZLES
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (puzzlesSelected) set.accentWash else set.surfaceElev)
                .border(
                    width = if (puzzlesSelected) 1.25.dp else 1.dp,
                    color = if (puzzlesSelected) set.accent else set.hairline,
                    shape = RoundedCornerShape(12.dp),
                )
                .clickable {
                    section = if (puzzlesSelected) HubSection.COMPUTER else HubSection.PUZZLES
                }
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (puzzlesSelected) set.accent else set.surface)
                        .border(1.dp, if (puzzlesSelected) set.accent else set.hairline, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = RetiIcons.Puzzle,
                        contentDescription = null,
                        tint = if (puzzlesSelected) set.onAccent else set.accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Puzzles & Studies",
                        style = type.rowTitle.copy(color = if (puzzlesSelected) set.accent else set.ink),
                    )
                    Text(
                        text = "$totalSolved / ${PuzzleCatalog.ALL.size} classic tactics & endgames",
                        style = type.mono,
                    )
                }
            }
            Icon(
                imageVector = RetiIcons.ChevronRight,
                contentDescription = null,
                tint = if (puzzlesSelected) set.accent else set.muted,
                modifier = Modifier.size(16.dp),
            )
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(thickness = 1.dp, color = set.hairline)
        Spacer(Modifier.height(16.dp))

        // 4. CONTEXTUAL CONFIGURATOR
        when (section) {
            HubSection.COMPUTER -> {
                Text(text = "PLAY AS", style = type.sectionLabel)
                Spacer(Modifier.height(9.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (pref in SidePreference.entries) {
                        VisualSideChip(
                            pref = pref,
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
                    for ((idx, tier) in Difficulty.entries.withIndex()) {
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
                                .padding(horizontal = 13.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StrengthBars(level = idx + 1, active = selected)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = tier.label,
                                    style = type.rowTitle.copy(color = if (selected) set.accent else set.ink),
                                )
                            }
                            Text(
                                text = tier.subtitle,
                                style = type.mono.copy(color = if (selected) set.ink else set.muted),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                ClockRow(selected = clock, onSelect = { clock = it })

                Spacer(Modifier.height(20.dp))
                PrimaryStartButton(
                    label = "Start match",
                    onClick = { onStartGame(GameMode.VS_COMPUTER, sidePref, difficulty, clock) },
                )

                if (canResignCurrentGame) {
                    Spacer(Modifier.height(10.dp))
                    ResignBackupButton(onClick = onRequestResign)
                }
            }

            HubSection.TWO_PLAYER -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = "TABLE LAYOUT", style = type.sectionLabel)
                    Text(text = "No undo · OTB rules", style = type.mono)
                }
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TwoPlayerLayoutCard(
                        title = "Pass & play",
                        subtitle = "Board flips each turn",
                        tabletop = false,
                        selected = twoPlayerMode == GameMode.PASS_AND_PLAY,
                        onClick = { twoPlayerMode = GameMode.PASS_AND_PLAY },
                        modifier = Modifier.weight(1f),
                    )
                    TwoPlayerLayoutCard(
                        title = "Tabletop",
                        subtitle = "Flat · face-to-face",
                        tabletop = true,
                        selected = twoPlayerMode == GameMode.TABLETOP,
                        onClick = { twoPlayerMode = GameMode.TABLETOP },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(16.dp))
                ClockRow(selected = clock, onSelect = { clock = it })

                Spacer(Modifier.height(20.dp))
                PrimaryStartButton(
                    label = if (twoPlayerMode == GameMode.TABLETOP) "Start tabletop game" else "Start 2-player game",
                    onClick = { onStartGame(twoPlayerMode, SidePreference.WHITE, difficulty, clock) },
                )

                if (canResignCurrentGame) {
                    Spacer(Modifier.height(10.dp))
                    ResignBackupButton(onClick = onRequestResign)
                }
            }

            HubSection.PUZZLES -> {
                val filtered = remember(puzzleTier) {
                    if (puzzleTier == null) PuzzleCatalog.ALL
                    else PuzzleCatalog.ALL.filter { it.tier == puzzleTier }
                }

                // Primary quick-start CTA for the next unsolved puzzle
                PrimaryStartButton(
                    label = if (totalSolved == 0) "Start first puzzle" else "Play next puzzle",
                    onClick = { onStartNextPuzzle(puzzleTier) },
                )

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

// =============================================================================
// 1. FULL-WIDTH ASCENT HERO BANNER
// =============================================================================

@Composable
private fun AscentHeroBanner(
    hasActiveAscent: Boolean,
    activeRungElo: Int?,
    record: AscentRecord,
    onClick: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current

    val kicker = when {
        hasActiveAscent && activeRungElo != null -> "LIVE CLIMB · $activeRungElo ELO"
        record.hasRecord -> "BEST ${record.bestRunElo} · ${record.rank.label.uppercase()}"
        else -> "ELO LADDER · 600–2400"
    }
    val description = when {
        hasActiveAscent -> "Continue your sudden-death climb"
        record.hasRecord -> "Chase a new personal best & rank badge"
        else -> "Climb stronger bots until one loss"
    }
    val ctaLabel = if (hasActiveAscent) "Continue" else "Climb"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        set.accentWash.copy(alpha = if (set.isDark) 0.95f else 0.85f),
                        set.surfaceElev,
                    ),
                ),
            )
            .border(
                width = if (hasActiveAscent) 1.5.dp else 1.dp,
                color = if (hasActiveAscent) set.accent else set.accentHairline,
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick),
    ) {
        // Subtle architectural Elo-staircase silhouette rising across the background
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val steps = 5
            val startX = w * 0.42f
            val stepW = (w - startX - 18f) / steps
            val baseY = h * 0.92f
            val peakY = h * 0.22f
            val stepH = (baseY - peakY) / steps

            val stairPath = Path().apply {
                moveTo(startX, h)
                lineTo(startX, baseY)
                for (i in 0 until steps) {
                    val x0 = startX + i * stepW
                    val yTop = baseY - (i + 1) * stepH
                    lineTo(x0, yTop)
                    lineTo(x0 + stepW, yTop)
                }
                lineTo(w, peakY)
                lineTo(w, h)
                close()
            }
            drawPath(
                path = stairPath,
                color = set.accent.copy(alpha = if (set.isDark) 0.11f else 0.09f),
            )

            // Crisp hairline ascending ridge along the steps
            for (i in 0 until steps) {
                val x0 = startX + i * stepW
                val y0 = baseY - i * stepH
                val y1 = baseY - (i + 1) * stepH
                drawLine(
                    color = set.accent.copy(alpha = 0.24f),
                    start = Offset(x0, y0),
                    end = Offset(x0, y1),
                    strokeWidth = 1.4f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = set.accent.copy(alpha = 0.24f),
                    start = Offset(x0, y1),
                    end = Offset(x0 + stepW, y1),
                    strokeWidth = 1.4f,
                    cap = StrokeCap.Round,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                if (record.hasRecord) {
                    AscentRankBadge(rank = record.rank, size = 48.dp)
                } else {
                    AscentFreshBadge(size = 48.dp)
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (hasActiveAscent) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(set.accent),
                            )
                            Spacer(Modifier.width(5.dp))
                        }
                        Text(
                            text = kicker,
                            style = type.monoAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Ascent",
                        style = type.sheetTitle,
                        maxLines = 1,
                    )
                    Text(
                        text = description,
                        style = type.rowSub,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(set.accent)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = ctaLabel,
                    style = type.pill.copy(color = set.onAccent),
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = RetiIcons.ChevronRight,
                    contentDescription = null,
                    tint = set.onAccent,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun AscentFreshBadge(size: androidx.compose.ui.unit.Dp) {
    val set = RetiSet.current
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(set.surface)
            .border(1.25.dp, set.accent.copy(alpha = 0.72f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.14f)) {
            val s = this.size.minDimension
            val center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
            drawCircle(
                color = set.accent.copy(alpha = 0.22f),
                radius = s * 0.50f,
                center = center,
                style = Stroke(width = 1.2f),
            )
            drawPiece(
                piece = Piece(Side.WHITE, PieceType.KING),
                set = set,
                topLeft = Offset((this.size.width - s) * 0.5f, (this.size.height - s) * 0.5f),
                squareSize = s,
            )
        }
    }
}

// =============================================================================
// 2. VISUAL MATCH MODE CARDS (vs Computer · 2 Players)
// =============================================================================

@Composable
private fun VisualModeCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    vignette: @Composable () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) set.accentWash else set.surfaceElev)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) set.accent else set.hairline,
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        vignette()
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = type.rowTitle.copy(color = if (selected) set.accent else set.ink),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = subtitle,
            style = type.mono,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Live-rendered vignette: your White Knight facing an AI-ringed Black Knight on a mini board tile. */
@Composable
private fun ComputerVignette() {
    val set = RetiSet.current
    Canvas(
        modifier = Modifier
            .width(84.dp)
            .height(42.dp)
            .clip(RoundedCornerShape(9.dp))
            .border(1.dp, set.boardBorder.copy(alpha = 0.75f), RoundedCornerShape(9.dp)),
    ) {
        val sq = size.height
        drawRect(color = set.lightSquare, topLeft = Offset.Zero, size = Size(sq, sq))
        drawRect(color = set.darkSquare, topLeft = Offset(sq, 0f), size = Size(sq, sq))

        // Subtle AI precision halo behind right-hand Black Knight
        drawCircle(
            color = set.accent.copy(alpha = 0.30f),
            radius = sq * 0.39f,
            center = Offset(sq * 1.5f, sq * 0.5f),
            style = Stroke(width = 1.4.dp.toPx()),
        )

        val piecePad = sq * 0.08f
        val pieceSz = sq - piecePad * 2f
        drawPiece(
            piece = Piece(Side.WHITE, PieceType.KNIGHT),
            set = set,
            topLeft = Offset(piecePad, piecePad),
            squareSize = pieceSz,
        )
        drawPiece(
            piece = Piece(Side.BLACK, PieceType.KNIGHT),
            set = set,
            topLeft = Offset(sq + piecePad, piecePad),
            squareSize = pieceSz,
        )
    }
}

/** Live-rendered vignette: White King & Black King standing face-to-face across two board squares. */
@Composable
private fun HumanVsHumanVignette() {
    val set = RetiSet.current
    Canvas(
        modifier = Modifier
            .width(84.dp)
            .height(42.dp)
            .clip(RoundedCornerShape(9.dp))
            .border(1.dp, set.boardBorder.copy(alpha = 0.75f), RoundedCornerShape(9.dp)),
    ) {
        val sq = size.height
        drawRect(color = set.lightSquare, topLeft = Offset.Zero, size = Size(sq, sq))
        drawRect(color = set.darkSquare, topLeft = Offset(sq, 0f), size = Size(sq, sq))

        val piecePad = sq * 0.07f
        val pieceSz = sq - piecePad * 2f
        drawPiece(
            piece = Piece(Side.WHITE, PieceType.KING),
            set = set,
            topLeft = Offset(piecePad, piecePad),
            squareSize = pieceSz,
        )
        drawPiece(
            piece = Piece(Side.BLACK, PieceType.KING),
            set = set,
            topLeft = Offset(sq + piecePad, piecePad),
            squareSize = pieceSz,
        )
    }
}

// =============================================================================
// 3. VISUAL CONFIGURATOR CONTROLS (Side Chips · Elo Bars · Layout Mini-Boards)
// =============================================================================

@Composable
private fun VisualSideChip(
    pref: SidePreference,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val set = RetiSet.current
    val type = RetiType.current

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) set.accentWash else set.surfaceElev)
            .border(
                width = if (selected) 1.25.dp else 1.dp,
                color = if (selected) set.accent else set.hairline,
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val s = size.minDimension
            when (pref) {
                SidePreference.WHITE -> drawPiece(
                    piece = Piece(Side.WHITE, PieceType.KING),
                    set = set,
                    topLeft = Offset.Zero,
                    squareSize = s,
                )
                SidePreference.BLACK -> drawPiece(
                    piece = Piece(Side.BLACK, PieceType.KING),
                    set = set,
                    topLeft = Offset.Zero,
                    squareSize = s,
                )
                SidePreference.RANDOM -> {
                    // Split yin-yang White/Black circle emblem for random color draw
                    val r = s * 0.40f
                    val tl = Offset(s * 0.10f, s * 0.10f)
                    val sz = Size(r * 2f, r * 2f)
                    drawArc(set.whiteFill, startAngle = 90f, sweepAngle = 180f, useCenter = true, topLeft = tl, size = sz)
                    drawArc(set.blackFill, startAngle = -90f, sweepAngle = 180f, useCenter = true, topLeft = tl, size = sz)
                    drawCircle(
                        color = if (selected) set.accent else set.muted,
                        radius = r,
                        center = Offset(s * 0.5f, s * 0.5f),
                        style = Stroke(width = 1.3.dp.toPx()),
                    )
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = pref.label,
            style = type.pill.copy(color = if (selected) set.accent else set.inkSoft),
            maxLines = 1,
        )
    }
}

/** 5 rising miniature bars giving an instant visual sense of AI strength (Sprout 1 → Master 5). */
@Composable
private fun StrengthBars(
    level: Int,
    active: Boolean,
) {
    val set = RetiSet.current
    Canvas(modifier = Modifier.width(22.dp).height(14.dp)) {
        val count = 5
        val gap = 2.dp.toPx()
        val barW = (size.width - gap * (count - 1)) / count
        for (i in 0 until count) {
            val frac = 0.28f + 0.18f * i
            val h = size.height * frac
            val lit = i < level
            val color = when {
                lit && active -> set.accent
                lit -> set.inkSoft.copy(alpha = 0.65f)
                else -> set.hairline
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (barW + gap), size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f),
            )
        }
    }
}

/** Side-by-side mini-board cards making Pass & play (upright flip) vs Tabletop (180° face-to-face) instantly obvious. */
@Composable
private fun TwoPlayerLayoutCard(
    title: String,
    subtitle: String,
    tabletop: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val set = RetiSet.current
    val type = RetiType.current

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) set.accentWash else set.surfaceElev)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) set.accent else set.hairline,
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Mini 4x4 visual board showing piece orientation directly
        Canvas(
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, if (selected) set.accent else set.boardBorder, RoundedCornerShape(8.dp)),
        ) {
            val sq = size.width / 4f
            for (r in 0..3) {
                for (c in 0..3) {
                    val isLight = ((r + c) and 1) == 0
                    drawRect(
                        color = if (isLight) set.lightSquare else set.darkSquare,
                        topLeft = Offset(c * sq, r * sq),
                        size = Size(sq, sq),
                    )
                }
            }
            // Top row: Black pieces (rotated 180° in Tabletop!)
            val topRot = if (tabletop) 180f else 0f
            drawPiece(Piece(Side.BLACK, PieceType.KING), set, Offset(sq * 1f, 0f), sq, rotationDeg = topRot)
            drawPiece(Piece(Side.BLACK, PieceType.KNIGHT), set, Offset(sq * 2f, 0f), sq, rotationDeg = topRot)
            // Bottom row: White pieces upright
            drawPiece(Piece(Side.WHITE, PieceType.KNIGHT), set, Offset(sq * 1f, sq * 3f), sq)
            drawPiece(Piece(Side.WHITE, PieceType.KING), set, Offset(sq * 2f, sq * 3f), sq)

            // Center visual cue: dual opposing arrows for Tabletop vs curved turn-flip arrow for Pass & play
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val cueColor = if (selected) set.accent else set.ink.copy(alpha = 0.55f)
            if (tabletop) {
                // Up & down facing chevrons (face-to-face across the table)
                drawLine(cueColor, Offset(cx - 5f, cy - 3f), Offset(cx, cy - 8f), 1.8f, StrokeCap.Round)
                drawLine(cueColor, Offset(cx + 5f, cy - 3f), Offset(cx, cy - 8f), 1.8f, StrokeCap.Round)
                drawLine(cueColor, Offset(cx - 5f, cy + 3f), Offset(cx, cy + 8f), 1.8f, StrokeCap.Round)
                drawLine(cueColor, Offset(cx + 5f, cy + 3f), Offset(cx, cy + 8f), 1.8f, StrokeCap.Round)
            } else {
                // Smooth circular turn-flip arc
                val rad = 7.5f
                drawArc(
                    color = cueColor,
                    startAngle = -55f,
                    sweepAngle = 250f,
                    useCenter = false,
                    topLeft = Offset(cx - rad, cy - rad),
                    size = Size(rad * 2f, rad * 2f),
                    style = Stroke(width = 1.8f, cap = StrokeCap.Round),
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = type.rowTitle.copy(color = if (selected) set.accent else set.ink),
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = type.mono,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ClockRow(
    selected: ClockPreset,
    onSelect: (ClockPreset) -> Unit,
) {
    val type = RetiType.current
    Text(text = "CLOCK", style = type.sectionLabel)
    Spacer(Modifier.height(9.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (preset in ClockPreset.entries) {
            RetiPillChip(
                label = preset.label,
                selected = selected == preset,
                onClick = { onSelect(preset) },
                modifier = Modifier.weight(if (preset == ClockPreset.UNTIMED) 1.35f else 1f),
            )
        }
    }
}

@Composable
private fun PrimaryStartButton(
    label: String,
    onClick: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(set.accent)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = type.rowTitle.copy(color = set.onAccent),
        )
    }
}

@Composable
private fun ResignBackupButton(onClick: () -> Unit) {
    val set = RetiSet.current
    val type = RetiType.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, set.hairline, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Resign current game",
            style = type.pill.copy(color = set.muted),
        )
    }
}
