package com.reti.app.ui.sheets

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reti.app.chess.Difficulty
import com.reti.app.chess.EngineKind
import com.reti.app.chess.MatchStatus
import com.reti.app.chess.StandingRow
import com.reti.app.chess.TournamentEngine
import com.reti.app.chess.TournamentFormat
import com.reti.app.chess.TournamentMatch
import com.reti.app.chess.TournamentState
import com.reti.app.chess.ClockPreset
import com.reti.app.chess.GameMode
import com.reti.app.theme.RetiSet
import com.reti.app.theme.RetiType

@Composable
fun TournamentSheet(
    tournament: TournamentState?,
    activeBoardMatchId: String?,
    isBoardGameOver: Boolean,
    activeEngine: EngineKind,
    canWatchFinale: Boolean = false,
    onStartTournament: (TournamentFormat, ClockPreset, GameMode, List<String>, Map<Difficulty, Int>) -> Unit,
    onLaunchMatch: (String) -> Unit,
    onReplaySameRoster: () -> Unit,
    onEndTournament: () -> Unit,
    onWatchFinale: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    if (tournament == null) {
        TournamentSetupView(
            activeEngine = activeEngine,
            onStartTournament = onStartTournament,
            onDismiss = onDismiss,
        )
    } else {
        TournamentActiveView(
            tournament = tournament,
            activeBoardMatchId = activeBoardMatchId,
            isBoardGameOver = isBoardGameOver,
            canWatchFinale = canWatchFinale,
            onLaunchMatch = onLaunchMatch,
            onReplaySameRoster = onReplaySameRoster,
            onEndTournament = onEndTournament,
            onWatchFinale = onWatchFinale,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun TournamentSetupView(
    activeEngine: EngineKind,
    onStartTournament: (TournamentFormat, ClockPreset, GameMode, List<String>, Map<Difficulty, Int>) -> Unit,
    onDismiss: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current

    var humanCount by remember { mutableIntStateOf(1) }
    val humanNames = remember { mutableStateListOf("You", "Player 2", "Player 3", "Player 4", "Player 5", "Player 6") }
    var twoPlayerMode by remember { mutableStateOf(GameMode.PASS_AND_PLAY) }

    // Sensible 4-player default: You + Sprout + Casual + Club (valid for all 3 formats right away!)
    val botCounts = remember {
        mutableStateMapOf(
            Difficulty.SPROUT to 1,
            Difficulty.CASUAL to 1,
            Difficulty.CLUB to 1,
            Difficulty.STRONG to 0,
            Difficulty.MASTER to 0,
        )
    }
    var format by remember { mutableStateOf(TournamentFormat.ROUND_ROBIN) }
    var clock by remember { mutableStateOf(ClockPreset.UNTIMED) }

    val activeHumanNames = (0 until humanCount).map { idx ->
        val raw = humanNames[idx]
        if (humanCount == 1 && raw == "Player 1") "You"
        else if (humanCount > 1 && idx == 0 && raw == "You") "Player 1"
        else raw
    }
    val totalBots = botCounts.values.sum()
    val totalPlayers = humanCount + totalBots
    val previewRoster = TournamentEngine.buildRoster(activeHumanNames, botCounts)
    val validationError = TournamentEngine.validateSetup(previewRoster, format)
    val matchCount = TournamentEngine.scheduledGameCount(totalPlayers, format)

    RetiBottomSheet(
        title = "Tournament",
        subtitle = "Mix local friends and computer tiers · real bot games · no undo.",
        onDismiss = onDismiss,
    ) {
        // 1. HUMANS
        Text(text = "HUMANS", style = type.sectionLabel)
        Spacer(Modifier.height(10.dp))

        StepperRow(
            title = "Local players",
            subtitle = if (humanCount == 1) "Solo vs computer field" else "Play friends & bots in the same table",
            count = humanCount,
            canDecrease = humanCount > 1,
            canIncrease = humanCount < 6 && totalPlayers < TournamentEngine.MAX_PLAYERS,
            onDecrease = { humanCount-- },
            onIncrease = { humanCount++ },
        )

        // Compact editable name chips when 2+ humans (or optional name customization)
        if (humanCount >= 2) {
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0 until humanCount) {
                    val value = activeHumanNames[i]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(set.surfaceElev)
                            .border(1.dp, set.hairline, RoundedCornerShape(9.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = "H${i + 1}", style = type.monoAccent)
                        Spacer(Modifier.width(10.dp))
                        BasicTextField(
                            value = value,
                            onValueChange = { next ->
                                if (next.length <= 18) humanNames[i] = next
                            },
                            singleLine = true,
                            textStyle = type.rowTitle,
                            cursorBrush = SolidColor(set.accent),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RetiPillChip(
                    label = "Pass & play",
                    selected = twoPlayerMode == GameMode.PASS_AND_PLAY,
                    onClick = { twoPlayerMode = GameMode.PASS_AND_PLAY },
                    modifier = Modifier.weight(1f),
                )
                RetiPillChip(
                    label = "Tabletop",
                    selected = twoPlayerMode == GameMode.TABLETOP,
                    onClick = { twoPlayerMode = GameMode.TABLETOP },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 2. COMPUTER OPPONENTS (one row per difficulty with count stepper!)
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "COMPUTER OPPONENTS", style = type.sectionLabel)
            Text(text = activeEngine.label, style = type.mono)
        }
        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (diff in Difficulty.entries) {
                val c = botCounts[diff] ?: 0
                StepperRow(
                    title = diff.label,
                    subtitle = diff.subtitle,
                    count = c,
                    canDecrease = c > 0,
                    canIncrease = totalPlayers < TournamentEngine.MAX_PLAYERS,
                    onDecrease = { botCounts[diff] = (c - 1).coerceAtLeast(0) },
                    onIncrease = { botCounts[diff] = c + 1 },
                )
            }
        }

        // 3. FORMAT
        Spacer(Modifier.height(18.dp))
        Text(text = "FORMAT", style = type.sectionLabel)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (f in TournamentFormat.entries) {
                RetiPillChip(
                    label = f.label,
                    selected = format == f,
                    onClick = { format = f },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(text = format.subtitle, style = type.rowSub)

        // 4. CLOCK
        Spacer(Modifier.height(18.dp))
        Text(text = "CLOCK", style = type.sectionLabel)
        Spacer(Modifier.height(10.dp))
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

        // Summary + Launch CTA
        Spacer(Modifier.height(20.dp))
        val summaryText = validationError ?: "$totalPlayers players · $matchCount matches · ${clock.label}"
        Text(
            text = summaryText,
            style = if (validationError != null) type.mono.copy(color = set.danger) else type.monoAccent,
        )
        Spacer(Modifier.height(10.dp))

        val canStart = validationError == null
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (canStart) set.accent else set.surfaceElev)
                .border(1.dp, if (canStart) set.accent else set.hairline, RoundedCornerShape(12.dp))
                .clickable(enabled = canStart) {
                    onStartTournament(format, clock, twoPlayerMode, activeHumanNames, botCounts.toMap())
                }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Start tournament",
                style = type.rowTitle.copy(color = if (canStart) set.onAccent else set.muted),
            )
        }
    }
}

@Composable
private fun TournamentActiveView(
    tournament: TournamentState,
    activeBoardMatchId: String?,
    isBoardGameOver: Boolean,
    canWatchFinale: Boolean,
    onLaunchMatch: (String) -> Unit,
    onReplaySameRoster: () -> Unit,
    onEndTournament: () -> Unit,
    onWatchFinale: () -> Unit,
    onDismiss: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current

    val standings = remember(tournament) { TournamentEngine.computeStandings(tournament) }
    val nextHuman = remember(tournament) { TournamentEngine.nextHumanMatch(tournament) }
    val activeInProgress = activeBoardMatchId?.let { id ->
        tournament.matches.firstOrNull { it.id == id && it.status == MatchStatus.PLAYING && !isBoardGameOver }
    }
    val completedCount = tournament.matches.count { it.status == MatchStatus.COMPLETED }
    val runningBotCount = tournament.matches.count { it.status == MatchStatus.PLAYING && tournament.isBotVsBot(it) }
    var showEndConfirm by remember { mutableStateOf(false) }

    RetiBottomSheet(
        title = "Tournament",
        subtitle = "${tournament.format.label} · ${tournament.players.size} players · ${tournament.clockPreset.label} · $completedCount/${tournament.matches.size} done",
        onDismiss = onDismiss,
    ) {
        // 1. CHAMPION PODIUM OR NEXT MATCH HERO CARD
        if (tournament.isFinished) {
            val champion = tournament.championId?.let { tournament.playerById(it) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(set.accentWash)
                    .border(1.5.dp, set.accent, RoundedCornerShape(12.dp))
                    .padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = RetiIcons.Trophy,
                        contentDescription = null,
                        tint = set.accent,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(text = "CHAMPION", style = type.sectionLabel)
                        Text(
                            text = champion?.name ?: "Complete",
                            style = type.sheetTitle.copy(color = set.accent),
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
                            .clickable(onClick = onReplaySameRoster)
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = "Play again", style = type.pill.copy(color = set.onAccent))
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(set.surfaceElev)
                            .border(1.dp, set.hairline, RoundedCornerShape(10.dp))
                            .clickable(onClick = onEndTournament)
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = "New setup", style = type.pill.copy(color = set.ink))
                    }
                }
                if (canWatchFinale) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(set.surface)
                            .border(1.dp, set.accentHairline, RoundedCornerShape(10.dp))
                            .clickable(onClick = onWatchFinale)
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = "Replay finale animation", style = type.monoAccent)
                    }
                }
            }
        } else {
            val heroMatch = activeInProgress ?: nextHuman
            if (heroMatch != null) {
                val wName = tournament.playerById(heroMatch.whiteId)?.name ?: "White"
                val bName = tournament.playerById(heroMatch.blackId)?.name ?: "Black"
                val isResume = activeInProgress != null
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(set.surfaceElev)
                        .border(1.dp, set.accentHairline, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                ) {
                    val roundText = tournament.roundLabel(heroMatch.round) +
                        if (heroMatch.isTiebreak) " · Tiebreak" else ""
                    Text(text = roundText.uppercase(), style = type.sectionLabel)
                    Spacer(Modifier.height(6.dp))
                    Text(text = "$wName (White)  vs  $bName (Black)", style = type.rowTitle)
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(set.accent)
                            .clickable { onLaunchMatch(heroMatch.id) }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (isResume) "Resume match" else "Play match",
                            style = type.pill.copy(color = set.onAccent),
                        )
                    }
                }
            } else {
                // Waiting on background bot-vs-bot game(s) to finish unlocking the next Knockout round
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(set.surfaceElev)
                        .border(1.dp, set.hairline, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (runningBotCount > 0) "Computers playing round match…" else "Advancing bracket…",
                        style = type.rowTitle,
                    )
                    Text(text = "Live", style = type.monoAccent)
                }
            }
        }

        // 2. STANDINGS TABLE (Round Robin & Double RR, or summary table for Knockout)
        Spacer(Modifier.height(20.dp))
        Text(
            text = if (tournament.format == TournamentFormat.KNOCKOUT) "SCOREBOARD" else "STANDINGS",
            style = type.sectionLabel,
        )
        Spacer(Modifier.height(8.dp))

        StandingsTable(
            standings = standings,
            championId = tournament.championId,
            onLongPressEnd = { showEndConfirm = true },
        )

        // 3. MATCHES BY ROUND (including Knockout bracket rounds & live bot matches!)
        Spacer(Modifier.height(20.dp))
        Text(
            text = if (tournament.format == TournamentFormat.KNOCKOUT) "BRACKET" else "MATCHES",
            style = type.sectionLabel,
        )
        Spacer(Modifier.height(8.dp))

        val byRound = tournament.matches.groupBy { it.round }.entries.sortedBy { it.key }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for ((round, roundMatches) in byRound) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = tournament.roundLabel(round), style = type.monoAccent)
                    for (m in roundMatches) {
                        MatchRow(
                            tournament = tournament,
                            match = m,
                            isActiveOnBoard = m.id == activeBoardMatchId && !isBoardGameOver,
                            onClick = {
                                if (!tournament.isBotVsBot(m) && m.status != MatchStatus.COMPLETED) {
                                    onLaunchMatch(m.id)
                                }
                            },
                        )
                    }
                }
            }
        }

        // 4. END / RESET TOURNAMENT
        if (!tournament.isFinished) {
            Spacer(Modifier.height(20.dp))
            HorizontalDivider(thickness = 1.dp, color = set.hairline)
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(set.surfaceElev)
                    .border(1.dp, set.hairline, RoundedCornerShape(10.dp))
                    .clickable { showEndConfirm = true }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "End tournament", style = type.pill.copy(color = set.danger))
            }
        }
    }

    if (showEndConfirm) {
        AlertDialog(
            onDismissRequest = { showEndConfirm = false },
            containerColor = set.surface,
            titleContentColor = set.ink,
            textContentColor = set.muted,
            title = { Text(text = "End tournament?", style = type.rowTitle) },
            text = {
                Text(
                    text = "This clears the current standings and bracket.",
                    style = type.rowSub,
                )
            },
            dismissButton = {
                TextButton(onClick = { showEndConfirm = false }) {
                    Text(text = "Keep playing", style = type.pill.copy(color = set.muted))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEndConfirm = false
                        onEndTournament()
                    },
                ) {
                    Text(text = "End tournament", style = type.pill.copy(color = set.danger))
                }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StandingsTable(
    standings: List<StandingRow>,
    championId: String?,
    onLongPressEnd: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(set.surfaceElev)
            .border(1.dp, set.hairline, RoundedCornerShape(10.dp))
            .combinedClickable(
                onClick = {},
                onLongClick = onLongPressEnd,
            ),
    ) {
        // Table header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "#", style = type.mono, modifier = Modifier.width(24.dp))
            Text(text = "Player", style = type.mono, modifier = Modifier.weight(1f))
            Text(text = "W-D-L", style = type.mono, modifier = Modifier.width(56.dp))
            Text(text = "Pts", style = type.mono, modifier = Modifier.width(34.dp))
        }
        HorizontalDivider(thickness = 1.dp, color = set.hairline)

        standings.forEachIndexed { index, row ->
            val isLeader = row.rank == 1 && (row.halfPoints > 0 || row.player.id == championId)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isLeader) set.accentWash.copy(alpha = 0.55f) else set.surfaceElev)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${row.rank}",
                    style = if (isLeader) type.monoAccent else type.mono,
                    modifier = Modifier.width(24.dp),
                )
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (row.player.isHuman) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(set.accent),
                        )
                        Spacer(Modifier.width(7.dp))
                    }
                    Text(
                        text = row.player.name,
                        style = type.rowTitle.copy(color = if (isLeader) set.accent else set.ink),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${row.wins}-${row.draws}-${row.losses}",
                    style = type.mono,
                    modifier = Modifier.width(56.dp),
                )
                Text(
                    text = row.formattedPoints(),
                    style = if (isLeader) type.monoAccent else type.mono.copy(color = set.ink),
                    modifier = Modifier.width(34.dp),
                )
            }
            if (index < standings.lastIndex) {
                HorizontalDivider(thickness = 1.dp, color = set.hairline)
            }
        }
    }
}

@Composable
private fun MatchRow(
    tournament: TournamentState,
    match: TournamentMatch,
    isActiveOnBoard: Boolean,
    onClick: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current

    val whiteName = tournament.playerById(match.whiteId)?.name ?: "White"
    val blackName = tournament.playerById(match.blackId)?.name ?: "Black"
    val isBotMatch = tournament.isBotVsBot(match)
    val clickable = !isBotMatch && match.status != MatchStatus.COMPLETED

    val rightLabel = when (match.status) {
        MatchStatus.COMPLETED -> {
            val score = match.result?.scoreLabel ?: ""
            val moves = if (match.moveCount > 0) " · ${match.moveCount}m" else ""
            "$score$moves"
        }
        MatchStatus.PLAYING -> if (isActiveOnBoard) "On board" else "Playing…"
        MatchStatus.PENDING -> if (isBotMatch) "Queued" else "Play"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(if (isActiveOnBoard) set.accentWash else set.surfaceElev)
            .border(
                1.dp,
                if (isActiveOnBoard) set.accent else set.hairline,
                RoundedCornerShape(9.dp),
            )
            .clickable(enabled = clickable, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = "$whiteName  vs  $blackName",
                style = type.rowTitle.copy(
                    color = if (match.status == MatchStatus.COMPLETED) set.inkSoft else set.ink,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val detail = when {
                match.status == MatchStatus.COMPLETED && !match.summary.isNullOrBlank() -> match.summary
                match.isTiebreak -> "Tiebreak rematch"
                isBotMatch -> "Computer match"
                else -> "White: $whiteName"
            }
            Text(text = detail, style = type.rowSub)
        }
        Text(
            text = rightLabel,
            style = when {
                isActiveOnBoard || (clickable && match.status == MatchStatus.PENDING) -> type.monoAccent
                match.status == MatchStatus.PLAYING -> type.monoAccent
                else -> type.mono
            },
        )
    }
}

@Composable
private fun StepperRow(
    title: String,
    subtitle: String,
    count: Int,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (count > 0) set.accentWash.copy(alpha = 0.55f) else set.surfaceElev)
            .border(
                1.dp,
                if (count > 0) set.accentHairline else set.hairline,
                RoundedCornerShape(10.dp),
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = title, style = type.rowTitle)
            Text(text = subtitle, style = type.rowSub)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StepperButton(symbol = "−", enabled = canDecrease, onClick = onDecrease)
            Text(
                text = "$count",
                style = if (count > 0) type.monoAccent else type.mono,
                modifier = Modifier.width(20.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            StepperButton(symbol = "+", enabled = canIncrease, onClick = onIncrease)
        }
    }
}

@Composable
private fun StepperButton(
    symbol: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(set.surface)
            .border(1.dp, if (enabled) set.hairline else set.hairline.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = type.rowTitle.copy(color = if (enabled) set.ink else set.mutedDim),
        )
    }
}
