package com.reti.app.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Capture choreography tier for each table. */
enum class CaptureAnimationStyle {
    CALM_FADE,
    MODERN_ARCHITECTURAL,
    WASHI_ZEN,
    WALNUT_HEIRLOOM,
    FABLE_SCUFFLE,
    RONIN_DUEL,
}

/** Five cohesive tables — each styles app chrome, board, piece geometry, motion, sound, and launcher icon. */
enum class ChessSetId(
    val id: String,
    val displayName: String,
    val tagline: String,
    val pieceStyleName: String,
    val badgeText: String? = null,
    val captureStyle: CaptureAnimationStyle = CaptureAnimationStyle.CALM_FADE,
) {
    RONIN(
        id = "ronin",
        displayName = "Ronin",
        tagline = "Sunlit emerald courtyard & Imperial gilded chessmen",
        pieceStyleName = "Imperial Filigree",
        badgeText = "Teens · Martial arts & katana duel",
        captureStyle = CaptureAnimationStyle.RONIN_DUEL,
    ),
    MODERN(
        id = "modern",
        displayName = "Modern",
        tagline = "Obsidian, alabaster & champagne gold",
        pieceStyleName = "Architectural",
        captureStyle = CaptureAnimationStyle.MODERN_ARCHITECTURAL,
    ),
    WASHI(
        id = "washi",
        displayName = "Washi",
        tagline = "Warm paper, sumi ink & slow-motion Zen",
        pieceStyleName = "Zen · Slow-mo",
        captureStyle = CaptureAnimationStyle.WASHI_ZEN,
    ),
    WALNUT(
        id = "walnut",
        displayName = "Walnut",
        tagline = "Satin maple & roasted walnut · 1849 Collector Staunton",
        pieceStyleName = "Collector Staunton",
        captureStyle = CaptureAnimationStyle.WALNUT_HEIRLOOM,
    ),
    FABLE(
        id = "fable",
        displayName = "Fable",
        tagline = "Sunlit meadow & friendly wooden characters",
        pieceStyleName = "Storybook",
        badgeText = "Kids · Comic capture scuffle",
        captureStyle = CaptureAnimationStyle.FABLE_SCUFFLE,
    );

    val hasFightAnimation: Boolean
        get() = captureStyle == CaptureAnimationStyle.RONIN_DUEL || captureStyle == CaptureAnimationStyle.FABLE_SCUFFLE

    val hasCustomCaptureAnimation: Boolean
        get() = captureStyle != CaptureAnimationStyle.CALM_FADE

    companion object {
        fun fromId(id: String?): ChessSetId = when (id) {
            "citadel" -> RONIN
            else -> entries.firstOrNull { it.id == id } ?: MODERN
        }
    }
}

enum class SoundProfile {
    SLATE,
    WOODBLOCK,
    HARDWOOD,
    RONIN,
    STORYBOOK,
}

@Immutable
data class ChessSetSpec(
    val id: ChessSetId,
    val isDark: Boolean,
    // App chrome
    val bg: Color,
    val surface: Color,
    val surfaceElev: Color,
    val surfacePressed: Color,
    val hairline: Color,
    val accentHairline: Color,
    val ink: Color,
    val inkSoft: Color,
    val muted: Color,
    val mutedDim: Color,
    val accent: Color,
    val accentBright: Color,
    val accentWash: Color,
    val onAccent: Color,
    val danger: Color,
    val dangerWash: Color,
    val scrim: Color,
    // Board surfaces & highlights
    val lightSquare: Color,
    val darkSquare: Color,
    val boardBorder: Color,
    val lastMoveLight: Color,
    val lastMoveDark: Color,
    val selectedSquare: Color,
    val legalDot: Color,
    val captureRing: Color,
    val checkHalo: Color,
    val coordOnLight: Color,
    val coordOnDark: Color,
    // Piece materials
    val whiteFill: Color,
    val whiteShade: Color,
    val whiteStroke: Color,
    val whiteDetail: Color,
    val blackFill: Color,
    val blackShade: Color,
    val blackStroke: Color,
    val blackDetail: Color,
    // Motion & acoustics
    val slideDurationMs: Int,
    val soundProfile: SoundProfile,
)

object ChessSets {

    val MODERN = ChessSetSpec(
        id = ChessSetId.MODERN,
        isDark = true,
        bg = Color(0xFF000000),
        surface = Color(0xFF0C0C10),
        surfaceElev = Color(0xFF141419),
        surfacePressed = Color(0xFF1E1E25),
        hairline = Color(0x18FFFFFF),
        accentHairline = Color(0x55C5A164),
        ink = Color(0xFFF4F1EA),
        inkSoft = Color(0xCCFAF7F0),
        muted = Color(0xFF8C887F),
        mutedDim = Color(0x888C887F),
        accent = Color(0xFFC5A164),
        accentBright = Color(0xFFDFC28C),
        accentWash = Color(0x20C5A164),
        onAccent = Color(0xFF000000),
        danger = Color(0xFFD9534F),
        dangerWash = Color(0x26D9534F),
        scrim = Color(0xBB000000),
        lightSquare = Color(0xFF25252C),
        darkSquare = Color(0xFF121217),
        boardBorder = Color(0xFF2E2E36),
        lastMoveLight = Color(0x4AC5A164),
        lastMoveDark = Color(0x3DC5A164),
        selectedSquare = Color(0x5CC5A164),
        legalDot = Color(0x88DFC28C),
        captureRing = Color(0xBBC5A164),
        checkHalo = Color(0xCCD9534F),
        coordOnLight = Color(0x888C887F),
        coordOnDark = Color(0x88A09B90),
        whiteFill = Color(0xFFF4F1EA),
        whiteShade = Color(0xFFD6CEBE),
        whiteStroke = Color(0xFF24221E),
        whiteDetail = Color(0xFFB38F50),
        blackFill = Color(0xFF18181F),
        blackShade = Color(0xFF0B0B10),
        blackStroke = Color(0xFFC5A164),
        blackDetail = Color(0xFFDFC28C),
        slideDurationMs = 220,
        soundProfile = SoundProfile.SLATE,
    )

    val WASHI = ChessSetSpec(
        id = ChessSetId.WASHI,
        isDark = false,
        bg = Color(0xFFF4EFE6),
        surface = Color(0xFFEBE4D7),
        surfaceElev = Color(0xFFF9F6F0),
        surfacePressed = Color(0xFFE0D7C6),
        hairline = Color(0x1E24211E),
        accentHairline = Color(0x66B3302A),
        ink = Color(0xFF24211E),
        inkSoft = Color(0xD824211E),
        muted = Color(0xFF6E675E),
        mutedDim = Color(0x886E675E),
        accent = Color(0xFFB3302A),
        accentBright = Color(0xFF962520),
        accentWash = Color(0x1EB3302A),
        onAccent = Color(0xFFF9F6F0),
        danger = Color(0xFFB3302A),
        dangerWash = Color(0x22B3302A),
        scrim = Color(0x7A161310),
        lightSquare = Color(0xFFFAF6EE),
        darkSquare = Color(0xFFDDD4C3),
        boardBorder = Color(0xFFC5B9A3),
        lastMoveLight = Color(0x309C7638),
        lastMoveDark = Color(0x3C9C7638),
        selectedSquare = Color(0x42B3302A),
        legalDot = Color(0x6624211E),
        captureRing = Color(0xA6B3302A),
        checkHalo = Color(0xCCB3302A),
        coordOnLight = Color(0x996E675E),
        coordOnDark = Color(0xAA4A443C),
        whiteFill = Color(0xFFFFFDF8),
        whiteShade = Color(0xFFE7DDCA),
        whiteStroke = Color(0xFF2B2722),
        whiteDetail = Color(0xFF9C7638),
        blackFill = Color(0xFF221F1B),
        blackShade = Color(0xFF100E0C),
        blackStroke = Color(0xFF110F0D),
        blackDetail = Color(0xFFD8CBB6),
        slideDurationMs = 420,
        soundProfile = SoundProfile.WOODBLOCK,
    )

    /** Classic smooth heirloom walnut & satin maple table. */
    val WALNUT = ChessSetSpec(
        id = ChessSetId.WALNUT,
        isDark = true,
        bg = Color(0xFF1A1410),
        surface = Color(0xFF231B15),
        surfaceElev = Color(0xFF2C221B),
        surfacePressed = Color(0xFF382C23),
        hairline = Color(0x22F5E6D0),
        accentHairline = Color(0x66D6A467),
        ink = Color(0xFFF6ECDD),
        inkSoft = Color(0xD6EFE0CA),
        muted = Color(0xFFA99782),
        mutedDim = Color(0x88A99782),
        accent = Color(0xFFD6A467),
        accentBright = Color(0xFFE6BE8A),
        accentWash = Color(0x24D6A467),
        onAccent = Color(0xFF1A1410),
        danger = Color(0xFFD95A4E),
        dangerWash = Color(0x28D95A4E),
        scrim = Color(0xBB0D0907),
        lightSquare = Color(0xFFEBD8B9),
        darkSquare = Color(0xFF9D6D46),
        boardBorder = Color(0xFF6B472B),
        lastMoveLight = Color(0x52C99A4E),
        lastMoveDark = Color(0x5CD9AF62),
        selectedSquare = Color(0x62D6A467),
        legalDot = Color(0x6E3B2314),
        captureRing = Color(0xB83B2314),
        checkHalo = Color(0xD4D94C3F),
        coordOnLight = Color(0xAA7F5432),
        coordOnDark = Color(0xCCF5E6CE),
        whiteFill = Color(0xFFFFF8EC),
        whiteShade = Color(0xFFE5CFA9),
        whiteStroke = Color(0xFF422917),
        whiteDetail = Color(0xFFC29660),
        blackFill = Color(0xFF3B2214),
        blackShade = Color(0xFF24130A),
        blackStroke = Color(0xFF1A0D06),
        blackDetail = Color(0xFFD8B07F),
        slideDurationMs = 280,
        soundProfile = SoundProfile.HARDWOOD,
    )

    /** Young-teen table: sunlit ivory & emerald courtyard with Imperial Collector gilded pieces & katana duels. */
    val RONIN = ChessSetSpec(
        id = ChessSetId.RONIN,
        isDark = false,
        bg = Color(0xFFF6F2E8),
        surface = Color(0xFFECE5D6),
        surfaceElev = Color(0xFFFFFDF7),
        surfacePressed = Color(0xFFE0D7C5),
        hairline = Color(0x22232B24),
        accentHairline = Color(0x6E2E6B4E),
        ink = Color(0xFF1F2621),
        inkSoft = Color(0xD8242C26),
        muted = Color(0xFF626E64),
        mutedDim = Color(0x88626E64),
        accent = Color(0xFF2E6B4E),
        accentBright = Color(0xFF1F543B),
        accentWash = Color(0x202E6B4E),
        onAccent = Color(0xFFFFFDF7),
        danger = Color(0xFFB9382C),
        dangerWash = Color(0x24B9382C),
        scrim = Color(0x7A161D18),
        lightSquare = Color(0xFFFAF6EB),
        darkSquare = Color(0xFF6B9B71),
        boardBorder = Color(0xFF4D7853),
        lastMoveLight = Color(0x4AD4A548),
        lastMoveDark = Color(0x58DFB55B),
        selectedSquare = Color(0x5E2E6B4E),
        legalDot = Color(0x781D3A2A),
        captureRing = Color(0xCCB9382C),
        checkHalo = Color(0xDCB9382C),
        coordOnLight = Color(0xAA4D7553),
        coordOnDark = Color(0xCCFAF6EB),
        whiteFill = Color(0xFFFFFDF8),
        whiteShade = Color(0xFFDDE2E8),
        whiteStroke = Color(0xFF232B33),
        whiteDetail = Color(0xFFC59339),
        blackFill = Color(0xFF252B36),
        blackShade = Color(0xFF13171F),
        blackStroke = Color(0xFF141821),
        blackDetail = Color(0xFFDAA84B),
        slideDurationMs = 170,
        soundProfile = SoundProfile.RONIN,
    )

    val FABLE = ChessSetSpec(
        id = ChessSetId.FABLE,
        isDark = false,
        bg = Color(0xFFFBF6EA),
        surface = Color(0xFFF2E8D2),
        surfaceElev = Color(0xFFFFFDF7),
        surfacePressed = Color(0xFFE7DAC0),
        hairline = Color(0x223E3224),
        accentHairline = Color(0x70D97B38),
        ink = Color(0xFF2E2822),
        inkSoft = Color(0xD82E2822),
        muted = Color(0xFF766959),
        mutedDim = Color(0x88766959),
        accent = Color(0xFFD97B38),
        accentBright = Color(0xFFC26624),
        accentWash = Color(0x26D97B38),
        onAccent = Color(0xFFFFFDF7),
        danger = Color(0xFFD94E48),
        dangerWash = Color(0x26D94E48),
        scrim = Color(0x7A241C14),
        lightSquare = Color(0xFFFFFAEE),
        darkSquare = Color(0xFF83B27A),
        boardBorder = Color(0xFF66915E),
        lastMoveLight = Color(0x55F3C969),
        lastMoveDark = Color(0x60F3C969),
        selectedSquare = Color(0x66E89643),
        legalDot = Color(0x803C5936),
        captureRing = Color(0xCCD94E48),
        checkHalo = Color(0xDDD94E48),
        coordOnLight = Color(0xAA6A8F62),
        coordOnDark = Color(0xCCFFF9EC),
        whiteFill = Color(0xFFFFFDF5),
        whiteShade = Color(0xFFF4DEAE),
        whiteStroke = Color(0xFF4A3826),
        whiteDetail = Color(0xFFE59B38),
        blackFill = Color(0xFF3E4B68),
        blackShade = Color(0xFF273046),
        blackStroke = Color(0xFF1D2333),
        blackDetail = Color(0xFFF4CA69),
        slideDurationMs = 195,
        soundProfile = SoundProfile.STORYBOOK,
    )

    val ALL: List<ChessSetSpec> = listOf(RONIN, MODERN, WASHI, WALNUT, FABLE)

    fun of(id: ChessSetId): ChessSetSpec = when (id) {
        ChessSetId.MODERN -> MODERN
        ChessSetId.WASHI -> WASHI
        ChessSetId.WALNUT -> WALNUT
        ChessSetId.RONIN -> RONIN
        ChessSetId.FABLE -> FABLE
    }
}
