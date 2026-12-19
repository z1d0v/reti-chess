package com.reti.app.chess

/** Selectable computer engine backend (Settings -> Engine). */
enum class EngineKind(
    val id: String,
    val label: String,
    val subtitle: String,
) {
    KOTLIN(
        id = "kotlin",
        label = "Built-in Kotlin",
        subtitle = "Default · fast tactical search & sharp endgames",
    ),
    MAIA3(
        id = "maia3",
        label = "Maia-3 (5M Neural)",
        subtitle = "Human-like moves trained on real games (600–2600)",
    );

    companion object {
        fun fromId(id: String?): EngineKind = entries.firstOrNull { it.id == id } ?: KOTLIN
    }
}

/** Five calm, progressive opponent tiers shared by both Built-in Kotlin and Maia-3. */
enum class Difficulty(
    val id: String,
    val label: String,
    val subtitle: String,
    val targetElo: Int,
) {
    SPROUT("sprout", "Sprout", "Kid-friendly · ~600", 600),
    CASUAL("casual", "Casual", "Relaxed · ~1000", 1000),
    CLUB("club", "Club", "Solid tactics · ~1400", 1400),
    STRONG("strong", "Strong", "Sharp play · ~1800", 1800),
    MASTER("master", "Master", "Deepest · ~2200", 2200);

    companion object {
        fun fromId(id: String?): Difficulty = entries.firstOrNull { it.id == id } ?: CASUAL
    }
}

/** Pluggable engine contract shared by KotlinChessEngine and Maia3Engine. */
interface ChessEngine {
    suspend fun chooseMove(
        state: BoardState,
        playedUciMoves: List<String>,
        initialFen: String,
        difficulty: Difficulty,
        positionHistoryHashes: Set<Long> = emptySet(),
        targetEloOverride: Int? = null,
    ): ChessMove?
}
