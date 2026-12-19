package com.reti.app.ui.sheets

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reti.app.chess.AscentRecord
import com.reti.app.chess.EngineKind
import com.reti.app.data.RetiSettings
import com.reti.app.theme.ChessSetId
import com.reti.app.theme.ChessSets
import com.reti.app.theme.RetiSet
import com.reti.app.theme.RetiType
import com.reti.app.ui.board.MiniBoardPreview
import kotlinx.coroutines.launch

@Composable
fun SettingsSheet(
    settings: RetiSettings,
    appVersion: String,
    ascentRecord: AscentRecord,
    onSelectSet: (ChessSetId) -> Unit,
    onSelectEngine: (EngineKind) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onTableAnimationsChange: (Boolean) -> Unit,
    onCoordsChange: (Boolean) -> Unit,
    onHintsChange: (Boolean) -> Unit,
    onCommentaryChange: (Boolean) -> Unit,
    onCoachingHintsChange: (Boolean) -> Unit,
    onToggleZen: () -> Unit,
    onMatchIconChange: (Boolean) -> Unit,
    onPlayRetiStudy: () -> Unit,
    onDismiss: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val activeSetIndex = remember(settings.activeSet) {
        ChessSets.ALL.indexOfFirst { it.id == settings.activeSet }.coerceAtLeast(0)
    }
    val tableListState = rememberLazyListState(
        initialFirstVisibleItemIndex = (activeSetIndex - 1).coerceAtLeast(0),
    )
    val canScrollForward by remember { derivedStateOf { tableListState.canScrollForward } }
    val canScrollBackward by remember { derivedStateOf { tableListState.canScrollBackward } }
    val visibleIndices by remember {
        derivedStateOf { tableListState.layoutInfo.visibleItemsInfo.mapTo(HashSet()) { it.index } }
    }

    RetiBottomSheet(
        title = "Settings",
        onDismiss = onDismiss,
    ) {
        // 1. TABLES & SETS (live horizontal carousel with edge fade, peek cue, chevron, and dot track)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "TABLES & SETS", style = type.sectionLabel)
            Text(
                text = "${settings.activeSet.displayName} · ${activeSetIndex + 1} / ${ChessSets.ALL.size}",
                style = type.monoAccent,
            )
        }
        Spacer(Modifier.height(10.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
            LazyRow(
                state = tableListState,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 26.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(ChessSets.ALL, key = { it.id.id }) { spec ->
                    val selected = spec.id == settings.activeSet
                    Column(
                        modifier = Modifier
                            .width(112.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) set.accentWash else set.surfaceElev)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) set.accent else set.hairline,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable {
                                onSelectSet(spec.id)
                                onDismiss()
                            }
                            .padding(9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MiniBoardPreview(
                            chessSet = spec,
                            modifier = Modifier.size(72.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = spec.id.displayName,
                            style = type.pill.copy(color = if (selected) set.accent else set.ink),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (spec.id.hasFightAnimation) {
                                if (spec.id == ChessSetId.FABLE) "Kids · Fight" else "Teens · Duel"
                            } else {
                                spec.id.pieceStyleName
                            },
                            style = type.mono.copy(
                                color = if (spec.id.hasFightAnimation) spec.accent else set.muted,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Soft left-edge fade once user scrolls into the rail
            androidx.compose.animation.AnimatedVisibility(
                visible = canScrollBackward,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.CenterStart),
            ) {
                Box(
                    modifier = Modifier
                        .width(20.dp)
                        .height(132.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(set.surface.copy(alpha = 0.88f), Color.Transparent),
                            ),
                        ),
                )
            }

            // Right-edge fade + tappable chevron badge signaling more tables off-screen
            androidx.compose.animation.AnimatedVisibility(
                visible = canScrollForward,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.CenterEnd),
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(132.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, set.surface.copy(alpha = 0.94f)),
                            ),
                        ),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(set.surfaceElev)
                            .border(1.dp, set.accentHairline, CircleShape)
                            .clickable {
                                scope.launch {
                                    val next = (tableListState.firstVisibleItemIndex + 2)
                                        .coerceAtMost(ChessSets.ALL.lastIndex)
                                    tableListState.animateScrollToItem(next)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = RetiIcons.ChevronRight,
                            contentDescription = "More tables",
                            tint = set.accent,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }

        // Carousel progress dots showing active & visible tables at a glance
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChessSets.ALL.forEachIndexed { idx, spec ->
                val isSelected = spec.id == settings.activeSet
                val isVisible = idx in visibleIndices
                val dotW by animateDpAsState(
                    targetValue = if (isSelected) 16.dp else 5.dp,
                    animationSpec = tween(220),
                    label = "TableDotWidth",
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .height(4.dp)
                        .width(dotW)
                        .clip(CircleShape)
                        .background(
                            when {
                                isSelected -> set.accent
                                isVisible -> set.inkSoft.copy(alpha = 0.42f)
                                else -> set.mutedDim.copy(alpha = 0.30f)
                            },
                        ),
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "${settings.activeSet.tagline}${settings.activeSet.badgeText?.let { " · $it" } ?: ""}",
            style = type.rowSub,
        )

        Spacer(Modifier.height(20.dp))
        HorizontalDivider(thickness = 1.dp, color = set.hairline)
        Spacer(Modifier.height(16.dp))

        // 2. COMPUTER ENGINE
        Text(text = "COMPUTER ENGINE", style = type.sectionLabel)
        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (kind in EngineKind.entries) {
                val selected = settings.engineKind == kind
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
                        .clickable { onSelectEngine(kind) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = kind.label,
                            style = type.rowTitle.copy(color = if (selected) set.accent else set.ink),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(text = kind.subtitle, style = type.rowSub)
                    }
                    if (selected) {
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = RetiIcons.Check,
                            contentDescription = "Selected",
                            tint = set.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        HorizontalDivider(thickness = 1.dp, color = set.hairline)
        Spacer(Modifier.height(16.dp))

        // 3. BOARD & FEEL
        Text(text = "BOARD & FEEL", style = type.sectionLabel)
        Spacer(Modifier.height(6.dp))

        RetiToggleRow(
            title = "Sound effects",
            subtitle = "Per-table synthesized acoustics & duel sounds",
            checked = settings.soundEnabled,
            onCheckedChange = onSoundChange,
        )
        RetiToggleRow(
            title = "Tactile haptics",
            subtitle = "Subtle vibrations on piece pickup, drop, capture, and check",
            checked = settings.hapticsEnabled,
            onCheckedChange = onHapticsChange,
        )
        RetiToggleRow(
            title = "Table animations",
            subtitle = "Signature glides, Zen ink, and capture duels (off for simple mode)",
            checked = settings.tableAnimations,
            onCheckedChange = onTableAnimationsChange,
        )
        RetiToggleRow(
            title = "Board coordinates",
            subtitle = "Files a–h and ranks 1–8 tucked inside edge squares",
            checked = settings.showCoordinates,
            onCheckedChange = onCoordsChange,
        )
        RetiToggleRow(
            title = "Legal move hints",
            subtitle = "Subtle dots on empty legal destination squares when a piece is selected",
            checked = settings.showLegalHints,
            onCheckedChange = onHintsChange,
        )
        RetiToggleRow(
            title = "Move commentary",
            subtitle = "Balanced chess insights — swipe left to peek at the previous move",
            checked = settings.moveCommentary,
            onCheckedChange = onCommentaryChange,
        )
        RetiToggleRow(
            title = "Coaching hints",
            subtitle = "Suggests a move with a strategic & tactical explanation (casual AI only)",
            checked = settings.coachingHints,
            onCheckedChange = onCoachingHintsChange,
        )
        RetiToggleRow(
            title = "Zen mode",
            subtitle = "Hide header, material balance, and footer for pure focus",
            checked = settings.zenMode,
            onCheckedChange = { onToggleZen() },
        )
        RetiToggleRow(
            title = "Match app icon to table",
            subtitle = "Updates your home-screen Knight icon when you leave the app",
            checked = settings.matchAppIcon,
            onCheckedChange = onMatchIconChange,
        )

        Spacer(Modifier.height(18.dp))
        HorizontalDivider(thickness = 1.dp, color = set.hairline)
        Spacer(Modifier.height(18.dp))

        // 4. ABOUT — Refined Studio Card & Interactive 1921 Réti Study
        Text(text = "ABOUT", style = type.sectionLabel)
        Spacer(Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(set.surfaceElev)
                .border(1.dp, set.hairline, RoundedCornerShape(14.dp)),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(set.surface)
                            .border(1.dp, set.accentHairline, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        RetiMarkIcon(size = 40.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "Reti", style = type.sheetTitle)
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(set.accentWash)
                                    .border(1.dp, set.accentHairline, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(text = "v$appVersion", style = type.monoAccent)
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(text = "Chess, distilled", style = type.rowSub)
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Named for Richard Réti's 1921 four-piece endgame study — one quiet diagonal king walk solving two impossible goals at once.",
                    style = type.body,
                )
            }

            HorizontalDivider(thickness = 1.dp, color = set.hairline)
            if (ascentRecord.hasRecord) {
                AboutMetaRow(
                    label = "Ascent record",
                    value = "${ascentRecord.bestRunElo} · ${ascentRecord.rank.label}",
                    accentValue = true,
                )
                HorizontalDivider(thickness = 1.dp, color = set.hairline)
            }
            AboutMetaRow(
                label = "Developed by",
                value = "z1d0v",
                accentValue = true,
                onClick = { runCatching { uriHandler.openUri("https://github.com/z1d0v") } },
            )
            HorizontalDivider(thickness = 1.dp, color = set.hairline)
            AboutMetaRow(label = "Privacy", value = "100% offline · Zero ads or tracking")
            HorizontalDivider(thickness = 1.dp, color = set.hairline)
            AboutMetaRow(label = "AI engines", value = "Native Kotlin · Maia-3 5M (CSSLab)")
            HorizontalDivider(thickness = 1.dp, color = set.hairline)
            AboutMetaRow(label = "License", value = "GNU AGPL-3.0")
            HorizontalDivider(thickness = 1.dp, color = set.hairline)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(set.accentWash.copy(alpha = 0.55f))
                    .clickable {
                        onPlayRetiStudy()
                        onDismiss()
                    }
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Play the 1921 Réti Study",
                        style = type.pill.copy(color = set.accent),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "White to move and draw · Classic 4-piece composition",
                        style = type.rowSub,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = RetiIcons.ChevronRight,
                    contentDescription = "Play 1921 Réti Study",
                    tint = set.accent,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun AboutMetaRow(
    label: String,
    value: String,
    accentValue: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val set = RetiSet.current
    val type = RetiType.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = type.rowSub)
        Spacer(Modifier.width(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                style = if (accentValue) {
                    type.pill.copy(color = set.accent)
                } else {
                    type.mono.copy(color = set.inkSoft)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (onClick != null) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = RetiIcons.ChevronRight,
                    contentDescription = null,
                    tint = if (accentValue) set.accent else set.muted,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
