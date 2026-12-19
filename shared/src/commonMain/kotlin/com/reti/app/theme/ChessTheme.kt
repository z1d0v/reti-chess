package com.reti.app.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.sp
import com.reti.app.resources.Res
import com.reti.app.resources.inter_light
import com.reti.app.resources.inter_medium
import com.reti.app.resources.inter_regular
import com.reti.app.resources.inter_semibold
import com.reti.app.resources.jetbrains_mono_medium
import com.reti.app.resources.jetbrains_mono_regular
import org.jetbrains.compose.resources.Font

@Immutable
data class RetiFontFamilies(
    val sans: FontFamily,
    val mono: FontFamily,
)

/** Loads Reti's bundled Inter & JetBrains Mono typefaces via Compose Multiplatform Resources. */
@Composable
fun rememberRetiFontFamilies(): RetiFontFamilies {
    val sans = FontFamily(
        Font(Res.font.inter_light, FontWeight.Light),
        Font(Res.font.inter_regular, FontWeight.Normal),
        Font(Res.font.inter_medium, FontWeight.Medium),
        Font(Res.font.inter_semibold, FontWeight.SemiBold),
    )
    val mono = FontFamily(
        Font(Res.font.jetbrains_mono_regular, FontWeight.Normal),
        Font(Res.font.jetbrains_mono_medium, FontWeight.Medium),
        Font(Res.font.jetbrains_mono_medium, FontWeight.SemiBold),
    )
    return remember(sans, mono) { RetiFontFamilies(sans = sans, mono = mono) }
}

@Immutable
data class RetiTypography(
    val brandTitle: TextStyle,
    val sheetTitle: TextStyle,
    val sectionLabel: TextStyle,
    val rowTitle: TextStyle,
    val rowSub: TextStyle,
    val body: TextStyle,
    val clock: TextStyle,
    val mono: TextStyle,
    val monoAccent: TextStyle,
    val pill: TextStyle,
)

private fun buildTypography(
    set: ChessSetSpec,
    fonts: RetiFontFamilies = RetiFontFamilies(FontFamily.SansSerif, FontFamily.Monospace),
): RetiTypography {
    val monoBase = TextStyle(
        fontFamily = fonts.mono,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum",
        color = set.muted,
    )
    return RetiTypography(
        brandTitle = TextStyle(
            fontFamily = fonts.sans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            letterSpacing = 2.6.sp,
            color = set.ink,
        ),
        sheetTitle = TextStyle(
            fontFamily = fonts.sans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = (-0.4).sp,
            color = set.ink,
        ),
        sectionLabel = TextStyle(
            fontFamily = fonts.sans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            letterSpacing = 0.6.sp,
            color = set.accent,
        ),
        rowTitle = TextStyle(
            fontFamily = fonts.sans,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            color = set.ink,
        ),
        rowSub = TextStyle(
            fontFamily = fonts.sans,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = set.muted,
        ),
        body = TextStyle(
            fontFamily = fonts.sans,
            fontWeight = FontWeight.Light,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            lineBreak = LineBreak.Heading,
            color = set.inkSoft,
        ),
        clock = TextStyle(
            fontFamily = fonts.mono,
            fontWeight = FontWeight.Medium,
            fontSize = 20.sp,
            lineHeight = 24.sp,
            fontFeatureSettings = "tnum",
            color = set.ink,
        ),
        mono = monoBase,
        monoAccent = monoBase.copy(color = set.accent, fontWeight = FontWeight.Medium),
        pill = TextStyle(
            fontFamily = fonts.sans,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            color = set.ink,
        ),
    )
}

val LocalChessSet = staticCompositionLocalOf { ChessSets.MODERN }
val LocalRetiType = staticCompositionLocalOf { buildTypography(ChessSets.MODERN) }

object RetiSet {
    val current: ChessSetSpec @Composable @ReadOnlyComposable get() = LocalChessSet.current
}

object RetiType {
    val current: RetiTypography @Composable @ReadOnlyComposable get() = LocalRetiType.current
}

@Composable
fun RetiTheme(
    chessSet: ChessSetSpec,
    content: @Composable () -> Unit,
) {
    val fonts = rememberRetiFontFamilies()
    val typography = remember(chessSet, fonts) { buildTypography(chessSet, fonts) }
    val colorScheme = if (chessSet.isDark) {
        darkColorScheme(
            primary = chessSet.accent,
            onPrimary = chessSet.onAccent,
            background = chessSet.bg,
            onBackground = chessSet.ink,
            surface = chessSet.surface,
            onSurface = chessSet.ink,
            surfaceVariant = chessSet.surfaceElev,
            onSurfaceVariant = chessSet.muted,
            error = chessSet.danger,
        )
    } else {
        lightColorScheme(
            primary = chessSet.accent,
            onPrimary = chessSet.onAccent,
            background = chessSet.bg,
            onBackground = chessSet.ink,
            surface = chessSet.surface,
            onSurface = chessSet.ink,
            surfaceVariant = chessSet.surfaceElev,
            onSurfaceVariant = chessSet.muted,
            error = chessSet.danger,
        )
    }

    CompositionLocalProvider(
        LocalChessSet provides chessSet,
        LocalRetiType provides typography,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
