package com.reti.app.ui.sheets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.reti.app.chess.Piece
import com.reti.app.chess.PieceType
import com.reti.app.chess.Side
import com.reti.app.theme.ChessSetId
import com.reti.app.theme.PieceRenderer.drawPiece
import com.reti.app.theme.RetiSet
import com.reti.app.theme.RetiType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RetiBottomSheet(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier
            .statusBarsPadding()
            .padding(top = 24.dp),
        containerColor = set.surface,
        contentColor = set.ink,
        scrimColor = set.scrim,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 14.dp, bottom = 8.dp)
                    .width(36.dp)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(set.mutedDim),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Text(text = title, style = type.sheetTitle)
            if (subtitle != null) {
                Spacer(Modifier.height(3.dp))
                Text(text = subtitle, style = type.rowSub)
            }
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(thickness = 1.dp, color = set.hairline)
            Spacer(Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
fun RetiPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val set = RetiSet.current
    val type = RetiType.current
    val bg = if (selected) set.accent else set.surfaceElev
    val fg = if (selected) set.onAccent else set.inkSoft
    val border = if (selected) set.accent else set.hairline

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = type.pill.copy(color = fg),
            maxLines = 1,
        )
    }
}

@Composable
fun RetiToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = type.rowTitle)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(text = subtitle, style = type.rowSub)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = set.onAccent,
                checkedTrackColor = set.accent,
                uncheckedThumbColor = set.muted,
                uncheckedTrackColor = set.surfaceElev,
                uncheckedBorderColor = set.hairline,
            ),
        )
    }
}

/** Live in-app Knight emblem rendered in the active table's exact piece style & palette. */
@Composable
fun RetiMarkIcon(
    size: Dp = 24.dp,
    modifier: Modifier = Modifier,
) {
    val set = RetiSet.current
    val knightSide = when (set.id) {
        ChessSetId.MODERN, ChessSetId.WASHI -> Side.BLACK
        ChessSetId.WALNUT, ChessSetId.RONIN, ChessSetId.FABLE -> Side.WHITE
    }
    Canvas(modifier = modifier.size(size)) {
        drawPiece(
            piece = Piece(knightSide, PieceType.KNIGHT),
            set = set,
            topLeft = Offset.Zero,
            squareSize = this.size.width,
        )
    }
}
