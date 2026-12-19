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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.reti.app.chess.AscentEngine
import com.reti.app.chess.AscentGameResult
import com.reti.app.chess.AscentRank
import com.reti.app.chess.AscentRecord
import com.reti.app.chess.AscentRunState
import com.reti.app.chess.AscentRungEntry
import com.reti.app.chess.ClockPreset
import com.reti.app.chess.EngineKind
import com.reti.app.chess.Piece
import com.reti.app.chess.Side
import com.reti.app.theme.PieceRenderer.drawPiece
import com.reti.app.theme.RetiSet
import com.reti.app.theme.RetiType

/**
 * Refined chessman medal badge displaying a player's earned [AscentRank] rendered in the active table's style.
 */
@Composable
fun AscentRankBadge(
    rank: AscentRank,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val set = RetiSet.current
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(set.accentWash)
            .border(1.25.dp, set.accent.copy(alpha = 0.72f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.14f)) {
            val s = this.size.minDimension
            val center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
            drawCircle(
                color = set.accent.copy(alpha = 0.22f),
                radius = s * 0.52f,
                center = center,
                style = Stroke(width = 1.2f),
            )
            drawPiece(
                piece = Piece(Side.WHITE, rank.emblemPiece),
                set = set,
                topLeft = Offset((this.size.width - s) * 0.5f, (this.size.height - s) * 0.5f),
                squareSize = s,
            )
        }
    }
}

/**
 * Unified **Ascent** Elo-ladder sheet:
 * - Always showcases your persistent Personal Best Record & earned chess Rank Badge.
 * - Idle: pick starting floor (`600` or warm-start below your record) & clock, then climb.
 * - Live run: shows current rung, streak, live play-quality accuracy, and climb log.
 * - Finished run: reveals both **Run Elo** (results) and **Play Quality Elo** (move accuracy) + replay finale.
 */
@Composable
fun AscentSheet(
    run: AscentRunState?,
    record: AscentRecord,
    isActiveBoardAscent: Boolean,
    isBoardGameOver: Boolean,
    activeEngine: EngineKind,
    canWatchFinale: Boolean,
    onStartAscent: (startElo: Int, clock: ClockPreset) -> Unit,
    onPlayNextRung: () -> Unit,
    onReplaySameSetup: () -> Unit,
    onEndRun: () -> Unit,
    onWatchFinale: () -> Unit,
    onDismiss: () -> Unit,
) {
    val title = when {
        run == null -> "Ascent"
        run.isFinished -> "Ascent complete"
        else -> "Ascent · ${run.currentRungElo}"
    }
    val subtitle = when {
        run == null -> "Climb against stronger bots until one loss ends the run."
        run.isFinished -> "Final ladder rating & offline move-quality estimate."
        else -> "${run.wins}W · ${run.draws}D · ${run.clockPreset.label} · ${activeEngine.label}"
    }

    RetiBottomSheet(
        title = title,
        subtitle = subtitle,
        onDismiss = onDismiss,
    ) {
        if (record.hasRecord) {
            PersonalBestCard(record = record)
            Spacer(Modifier.height(16.dp))
        }

        when {
            run == null -> AscentSetupBody(
                record = record,
                activeEngine = activeEngine,
                onStartAscent = onStartAscent,
            )
            run.isFinished -> AscentFinishedBody(
                run = run,
                canWatchFinale = canWatchFinale,
                onReplaySameSetup = onReplaySameSetup,
                onStartFresh = { onEndRun() },
                onWatchFinale = onWatchFinale,
            )
            else -> AscentActiveBody(
                run = run,
                isActiveBoardAscent = isActiveBoardAscent,
                isBoardGameOver = isBoardGameOver,
                onPlayNextRung = onPlayNextRung,
                onDismiss = onDismiss,
                onEndRun = onEndRun,
            )
        }
    }
}

@Composable
private fun PersonalBestCard(record: AscentRecord) {
    val set = RetiSet.current
    val type = RetiType.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(set.surfaceElev)
            .border(1.dp, set.accentHairline, RoundedCornerShape(14.dp))
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AscentRankBadge(rank = record.rank, size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(text = "PERSONAL BEST", style = type.monoAccent)
                    Spacer(Modifier.height(2.dp))
                    Text(text = record.rank.label, style = type.rowTitle)
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(set.accentWash)
                    .border(1.dp, set.accentHairline, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "${record.bestRunElo}",
                    style = type.sheetTitle.copy(color = set.accent),
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(thickness = 1.dp, color = set.hairline)
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            StatCell(label = "PLAY QUALITY", value = "~${record.bestPlayElo}", modifier = Modifier.weight(1f))
            StatCell(label = "BEST STREAK", value = "${record.bestStreak}", modifier = Modifier.weight(1f))
            StatCell(label = "BEST ACC.", value = "${record.bestAccuracy}%", modifier = Modifier.weight(1f))
            StatCell(label = "RUNS", value = "${record.totalRuns}", modifier = Modifier.weight(0.8f))
        }
    }
}

@Composable
private fun StatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val type = RetiType.current
    Column(modifier = modifier) {
        Text(text = label, style = type.mono)
        Spacer(Modifier.height(2.dp))
        Text(text = value, style = type.rowTitle)
    }
}

@Composable
private fun AscentSetupBody(
    record: AscentRecord,
    activeEngine: EngineKind,
    onStartAscent: (startElo: Int, clock: ClockPreset) -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current

    val warmFloor = remember(record) { AscentEngine.resumeFloorFor(record) }
    var startElo by remember(warmFloor) { mutableIntStateOf(warmFloor ?: AscentEngine.BASE_START_ELO) }
    var clock by remember { mutableStateOf(ClockPreset.UNTIMED) }

    Text(
        text = "Wins climb +100 Elo (+200 for dominant wins), draws survive +50 Elo, and one loss ends your run — no undo or coaching hints.",
        style = type.body,
    )

    Spacer(Modifier.height(16.dp))
    Text(text = "STARTING RUNG", style = type.sectionLabel)
    Spacer(Modifier.height(9.dp))

    if (warmFloor != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RetiPillChip(
                label = "600 · Full climb",
                selected = startElo == AscentEngine.BASE_START_ELO,
                onClick = { startElo = AscentEngine.BASE_START_ELO },
                modifier = Modifier.weight(1f),
            )
            RetiPillChip(
                label = "$warmFloor · Warm start",
                selected = startElo == warmFloor,
                onClick = { startElo = warmFloor },
                modifier = Modifier.weight(1f),
            )
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(set.surfaceElev)
                .border(1.dp, set.hairline, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                text = "Starts at 600 Elo · alternating White & Black (reach 1100 to unlock warm starts)",
                style = type.rowSub,
            )
        }
    }

    Spacer(Modifier.height(16.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "CLOCK", style = type.sectionLabel)
        Text(text = activeEngine.label, style = type.mono)
    }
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
            .clickable { onStartAscent(startElo, clock) }
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Begin Ascent · $startElo",
            style = type.rowTitle.copy(color = set.onAccent),
        )
    }
}

@Composable
private fun AscentActiveBody(
    run: AscentRunState,
    isActiveBoardAscent: Boolean,
    isBoardGameOver: Boolean,
    onPlayNextRung: () -> Unit,
    onDismiss: () -> Unit,
    onEndRun: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(set.accentWash)
            .border(1.dp, set.accentHairline, RoundedCornerShape(14.dp))
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(text = "CURRENT RUNG", style = type.monoAccent)
                Spacer(Modifier.height(2.dp))
                Text(text = "${run.currentRungElo} Elo", style = type.sheetTitle)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "PLAYING ${if (run.nextHumanSide == Side.WHITE) "WHITE" else "BLACK"}",
                    style = type.mono,
                )
                if (run.totalMeasuredMoves > 0) {
                    Spacer(Modifier.height(2.dp))
                    Text(text = "${run.aggregateAccuracyPercent}% avg accuracy", style = type.monoAccent)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        val inLiveGameOnBoard = isActiveBoardAscent && !isBoardGameOver
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(set.accent)
                .clickable { if (inLiveGameOnBoard) onDismiss() else onPlayNextRung() }
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (inLiveGameOnBoard) "Return to board" else "Play ${run.currentRungElo} Elo",
                style = type.rowTitle.copy(color = set.onAccent),
            )
        }
    }

    if (run.entries.isNotEmpty()) {
        Spacer(Modifier.height(18.dp))
        Text(text = "CLIMB LOG", style = type.sectionLabel)
        Spacer(Modifier.height(8.dp))
        ClimbLogList(entries = run.entries)
    }

    Spacer(Modifier.height(18.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, set.hairline, RoundedCornerShape(10.dp))
            .clickable(onClick = onEndRun)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = "End current run", style = type.pill.copy(color = set.muted))
    }
}

@Composable
private fun AscentFinishedBody(
    run: AscentRunState,
    canWatchFinale: Boolean,
    onReplaySameSetup: () -> Unit,
    onStartFresh: () -> Unit,
    onWatchFinale: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current
    val runElo = run.finalRunElo ?: run.startElo
    val playElo = run.finalPlayQualityElo ?: runElo
    val accuracy = run.finalAccuracyPercent ?: run.aggregateAccuracyPercent
    val achievedRank = AscentRank.forElo(runElo)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(set.surfaceElev)
            .border(
                width = if (run.isNewRecord) 1.5.dp else 1.dp,
                color = if (run.isNewRecord) set.accent else set.hairline,
                shape = RoundedCornerShape(14.dp),
            )
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (run.isNewRecord) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(set.accentWash)
                    .border(1.dp, set.accentHairline, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(text = "NEW PERSONAL BEST", style = type.monoAccent)
            }
            Spacer(Modifier.height(12.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(set.surface)
                    .border(1.dp, set.hairline, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(text = "RUN ELO", style = type.mono)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$runElo",
                    style = type.sheetTitle.copy(color = set.accent),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = achievedRank.label,
                    style = type.monoAccent,
                    textAlign = TextAlign.Center,
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(set.surface)
                    .border(1.dp, set.hairline, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(text = "PLAY QUALITY", style = type.mono)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "~$playElo",
                    style = type.sheetTitle,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (run.totalMeasuredMoves > 0) "$accuracy% accuracy" else "No moves rated",
                    style = type.mono,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(set.accent)
                    .clickable(onClick = onReplaySameSetup)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "Climb again", style = type.rowTitle.copy(color = set.onAccent))
            }
            if (canWatchFinale) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(set.surface)
                        .border(1.dp, set.accentHairline, RoundedCornerShape(10.dp))
                        .clickable(onClick = onWatchFinale)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "Finale", style = type.pill.copy(color = set.accent))
                }
            }
        }
    }

    if (run.entries.isNotEmpty()) {
        Spacer(Modifier.height(18.dp))
        Text(text = "CLIMB LOG", style = type.sectionLabel)
        Spacer(Modifier.height(8.dp))
        ClimbLogList(entries = run.entries)
    }

    Spacer(Modifier.height(14.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, set.hairline, RoundedCornerShape(10.dp))
            .clickable(onClick = onStartFresh)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = "Change start floor or clock", style = type.pill.copy(color = set.muted))
    }
}

@Composable
private fun ClimbLogList(entries: List<AscentRungEntry>) {
    val set = RetiSet.current
    val type = RetiType.current

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (entry in entries.asReversed()) {
            val badgeText = when (entry.result) {
                AscentGameResult.WIN -> "WIN"
                AscentGameResult.DRAW -> "DRAW"
                AscentGameResult.LOSS -> "LOSS"
            }
            val badgeColor = when (entry.result) {
                AscentGameResult.WIN -> set.accent
                AscentGameResult.DRAW -> set.inkSoft
                AscentGameResult.LOSS -> set.danger
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(set.surfaceElev)
                    .border(1.dp, set.hairline, RoundedCornerShape(10.dp))
                    .padding(horizontal = 13.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (entry.humanSide == Side.WHITE) set.whiteFill else set.blackFill)
                            .border(1.dp, set.hairline, CircleShape),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Rung ${entry.rungNumber} · ${entry.opponentElo} Elo",
                            style = type.rowTitle,
                        )
                        val detail = buildString {
                            append(entry.summary)
                            if (entry.moveCount > 0) append(" · ${entry.moveCount}m")
                            if (entry.measuredMoves > 0) append(" · ${entry.accuracyPercent}%")
                        }
                        Text(text = detail, style = type.mono)
                    }
                }
                Text(text = badgeText, style = type.monoAccent.copy(color = badgeColor))
            }
        }
    }
}
