package com.reti.app.chess

import kotlin.math.abs

/**
 * Offline chess commentary engine producing natural 1–2 sentence human-like insights
 * for every played move — with zero concern for spoilers.
 *
 * Combines:
 * 1. Curated opening theory stories (exact ply matches in [OpeningBook]).
 * 2. Fast 2-ply tactical engine probes (identifying true sacrifices vs. hanging-piece slips,
 *    plus concrete SAN refutations like "...inviting Black to strike with Nxe5").
 * 3. 18 concrete geometric & positional detectors (back-rank/smothered mate, forks, pins,
 *    skewers, discovered & double checks, defensive saves, queen trades, exchange wins,
 *    passed pawns, knight outposts, open files, 7th-rank rooks, fianchettos, opposite-side
 *    castling, and endgame king activation).
 * 4. Varied phrasing selected deterministically by position hash so prose never feels robotic.
 */
object MoveCommentator {

    private val evaluator = KotlinChessEngine(fastBackgroundMode = true)

    private val BISHOP_DIRS = arrayOf(
        intArrayOf(-1, -1), intArrayOf(1, -1),
        intArrayOf(-1, 1), intArrayOf(1, 1),
    )
    private val ROOK_DIRS = arrayOf(
        intArrayOf(-1, 0), intArrayOf(1, 0),
        intArrayOf(0, -1), intArrayOf(0, 1),
    )
    private val QUEEN_DIRS = BISHOP_DIRS + ROOK_DIRS
    private val KNIGHT_OFFSETS = arrayOf(
        intArrayOf(-2, -1), intArrayOf(-2, 1),
        intArrayOf(-1, -2), intArrayOf(-1, 2),
        intArrayOf(1, -2), intArrayOf(1, 2),
        intArrayOf(2, -1), intArrayOf(2, 1),
    )
    private val KING_OFFSETS = arrayOf(
        intArrayOf(-1, -1), intArrayOf(0, -1), intArrayOf(1, -1),
        intArrayOf(-1, 0), intArrayOf(1, 0),
        intArrayOf(-1, 1), intArrayOf(0, 1), intArrayOf(1, 1),
    )

    /** Opening whisper when a fresh position (standard or 1921 Réti Study) is loaded before move 1. */
    fun initialComment(initialFen: String, studyLabel: String?): String? = when {
        initialFen == BoardState.RETI_1921_STUDY_FEN || studyLabel != null ->
            "Réti's 1921 study: White's king looks hopelessly behind both pawns, yet a single diagonal walk threatens to chase h5 and support c6 at once."
        else -> null
    }

    /** Generates a concise 1–2 sentence commentary for [move] played from [before] leading to [after]. */
    fun commentOnMove(
        before: BoardState,
        move: ChessMove,
        after: BoardState,
        san: String,
        playedUciMoves: List<String>,
        initialFen: String,
        outcome: GameOutcome,
        studyLabel: String? = null,
    ): String {
        val mover = before.turn
        val opp = mover.opposite()
        val movedPiece = before.pieceAt(move.from) ?: return "$san played."
        val pieceName = pieceWord(movedPiece.type)
        val capPieceName = move.captured?.let { pieceWord(it) }
        val toSqName = Squares.name(move.to)
        val moverName = sideWord(mover)
        val oppName = sideWord(opp)
        val seed = ((after.zobristHash ushr 16) xor playedUciMoves.size.toLong()).toInt()

        // 1. Terminal outcomes first (always highest priority)
        if (outcome.isOver) {
            return terminalCommentary(before, move, after, movedPiece, outcome, san, seed)
        }

        // 2. Special coaching for Richard Réti's 1921 Study!
        if (initialFen == BoardState.RETI_1921_STUDY_FEN || studyLabel != null) {
            retiStudyCommentary(move, movedPiece, playedUciMoves.size)?.let { return it }
        }

        // 3. Exact curated opening match (fires whenever the move enters a new recognized book line!)
        val openingMatch = OpeningBook.identify(playedUciMoves, initialFen)
        if (openingMatch != null && openingMatch.matchedDepth == playedUciMoves.size) {
            return openingMatch.commentary
        }

        // 4. Tactical engine probe (shallow 2-ply + quiescence from mover's perspective)
        val evalBefore = quickTacticalEval(before, depth = 2) // mover's perspective
        val oppEvalAfter = quickTacticalEval(after, depth = 2) // opponent's perspective
        val evalAfter = -oppEvalAfter // mover's perspective
        val evalDrop = evalBefore - evalAfter
        val bestReply = if (evalDrop >= 190) findBestReplySan(after) else null

        val inCheckAfter = MoveGen.isInCheck(after, opp)
        val inCheckBefore = MoveGen.isInCheck(before, mover)
        val gamePhase = computeGamePhase(after)
        val isEndgame = gamePhase <= 8
        val isOpeningPhase = playedUciMoves.size <= 14

        // Compute concrete motifs on the resulting board
        val checkAttackers = if (inCheckAfter) attackersOfSquare(after, after.findKing(opp), mover) else emptyList()
        val isDoubleCheck = checkAttackers.size >= 2
        val isDiscoveredCheck = inCheckAfter && checkAttackers.isNotEmpty() && (move.to !in checkAttackers)
        val forkTargets = findForkTargets(after, move.to, mover, move.promotion ?: movedPiece.type)
        val pinInfo = findPinOrSkewer(after, move.to, mover, move.promotion ?: movedPiece.type)

        // Check if moved piece landed on a square attacked by enemy and if that's a sacrifice vs blunder
        val landedPieceType = move.promotion ?: movedPiece.type
        val attackedAfter = MoveGen.isSquareAttacked(after.squares, move.to, opp)
        val defendedAfter = isDefendedBy(after, move.to, mover)
        val cheapestEnemyAttacker = cheapestAttackerValue(after, move.to, opp)
        val isMaterialOffer = attackedAfter && (
            !defendedAfter || (cheapestEnemyAttacker in 1 until landedPieceType.value)
        )
        val isBoldSacrifice = isMaterialOffer &&
            landedPieceType != PieceType.PAWN &&
            (move.captured == null || move.captured.value < landedPieceType.value) &&
            evalDrop < 95 &&
            evalAfter >= -120

        // 5. Promotion
        if (move.promotion != null) {
            val promoWord = pieceWord(move.promotion)
            return if (move.promotion == PieceType.KNIGHT) {
                "A rare underpromotion to a knight on $toSqName! $moverName chooses the knight's unique jump over a queen for immediate tactical precision."
            } else {
                pick(
                    seed,
                    "Coronation on $toSqName — the pawn completes its march and returns as a $promoWord. $oppName now faces overwhelming pressure.",
                    "$moverName promotes on $toSqName into a new $promoWord, transforming the balance of the board in a single stroke.",
                )
            }
        }

        // 6. Double check & Discovered check
        if (isDoubleCheck) {
            return "Double check on $toSqName! Two pieces strike the $oppName king at once, so no block or capture can help — the king is forced to flee."
        }
        if (isDiscoveredCheck) {
            val revealedSq = checkAttackers.first()
            val revealedType = after.pieceAt(revealedSq)?.type?.let { pieceWord(it) } ?: "piece"
            return "Discovered check! Stepping the $pieceName to $toSqName unmasks the $revealedType on ${Squares.name(revealedSq)}, letting $moverName attack two places at once."
        }

        // 7. Big tactical blunder / hanging piece (only when genuinely losing ≥210 cp and not already lost!)
        if (evalDrop >= 210 && evalBefore > -500) {
            val replyHint = bestReply?.let { " — $oppName can punish it right away with $it." } ?: "."
            if (attackedAfter && !defendedAfter && landedPieceType != PieceType.PAWN) {
                return "A costly slip on $toSqName that leaves the $pieceName undefended$replyHint Even a moment's distraction gives away real material here."
            }
            if (bestReply != null) {
                return "Risky choice with $san — it drops crucial control and hands $oppName a sharp tactical shot in $bestReply. Watch how quickly the evaluation swings."
            }
            return "A loose move with $san that gives $oppName a real opening. Keeping pieces coordinated matters more than rushing forward here."
        }

        // 8. Bold genuine sacrifice (engine confirmed compensation!)
        if (isBoldSacrifice) {
            return pick(
                seed,
                "Bold sacrifice on $toSqName! $moverName puts the $pieceName straight into fire to rip open lines and grab a dangerous initiative.",
                "An ambitious offer with $san — $moverName invites the capture to deflect $oppName's defenders and unlock a sharp tactical sequence.",
            )
        }

        // 9. Fork!
        if (forkTargets.size >= 2) {
            val t1 = forkTargets[0]
            val t2 = forkTargets[1]
            val royal = t1.second == PieceType.KING && t2.second == PieceType.QUEEN
            return if (royal) {
                "Royal fork on $toSqName! The ${pieceWord(landedPieceType)} attacks the king and queen simultaneously, guaranteeing a crushing win of material."
            } else {
                "Sharp fork from $toSqName — the ${pieceWord(landedPieceType)} strikes both the ${pieceWord(t1.second)} on ${Squares.name(t1.first)} and the ${pieceWord(t2.second)} on ${Squares.name(t2.first)} at once. $oppName can't save both."
            }
        }

        // 10. Pin or Skewer!
        if (pinInfo != null) {
            val lineWord = pinInfo.lineLabel
            return if (pinInfo.isSkewer) {
                "A piercing skewer along the $lineWord! Once the ${pieceWord(pinInfo.frontType)} steps away from ${Squares.name(pinInfo.frontSq)}, the ${pieceWord(pinInfo.backType)} behind it on ${Squares.name(pinInfo.backSq)} is exposed."
            } else if (pinInfo.backType == PieceType.KING) {
                "The $pieceName lands on $toSqName, pinning the ${pieceWord(pinInfo.frontType)} on ${Squares.name(pinInfo.frontSq)} directly against the king. That piece is legally frozen along the $lineWord."
            } else {
                "Tactical pin along the $lineWord — the $pieceName ties down the ${pieceWord(pinInfo.frontType)} on ${Squares.name(pinInfo.frontSq)}, since moving it would uncover the ${pieceWord(pinInfo.backType)} behind it."
            }
        }

        // 11. Castling (including opposite-side castling detection!)
        if (move.isCastle) {
            val oppKingFile = Squares.fileOf(after.findKing(opp))
            val oppositeWings = (move.isCastleKingSide && oppKingFile <= 3) || (move.isCastleQueenSide && oppKingFile >= 5)
            return when {
                oppositeWings ->
                    "$moverName castles on the opposite wing from $oppName's king. Expect an aggressive pawn-storm race where every single tempo counts."
                move.isCastleQueenSide ->
                    "$moverName castles queenside — tucking the king away while swinging the rook straight onto the central d-file. A bold, fighting posture."
                else -> pick(
                    seed,
                    "$moverName castles kingside, sheltering the king behind its pawn wall and bringing the rook toward the heart of the board.",
                    "A calm, timely castle — $moverName secures the king and connects the rooks for the upcoming middlegame fight.",
                )
            }
        }

        // 12. En passant
        if (move.isEnPassant) {
            return "En passant on $toSqName — $moverName snatches the pawn in mid-stride as it tried to bypass the fifth rank, cracking open the file."
        }

        // 13. Check (non-discovered, non-fork)
        if (inCheckAfter) {
            return pick(
                seed,
                "$moverName throws in a check with $san, forcing $oppName to react immediately before carrying out any counter-plan.",
                "Check from $toSqName! The $pieceName disrupts $oppName's rhythm and forces the defense onto the back foot.",
            )
        }

        // 14. Parrying a check
        if (inCheckBefore) {
            return if (move.isCapture && capPieceName != null) {
                "$moverName resolves the check decisively by capturing the attacking $capPieceName on $toSqName."
            } else if (movedPiece.type == PieceType.KING) {
                "The king steps cleanly out of check to $toSqName, keeping the position intact under pressure."
            } else {
                "$moverName interposes the $pieceName on $toSqName to shield the king and blunt the attack."
            }
        }

        // 15. Rich capture nuance
        if (move.isCapture && capPieceName != null) {
            val capType = move.captured!!
            val wasUndefended = !MoveGen.isSquareAttacked(before.squares, move.to, opp)
            return when {
                capType == PieceType.QUEEN && movedPiece.type == PieceType.QUEEN ->
                    "Queens come off the board on $toSqName. Removing the heaviest pieces dampens wild tactics and steers the struggle toward an endgame."
                capType == PieceType.ROOK && (movedPiece.type == PieceType.BISHOP || movedPiece.type == PieceType.KNIGHT) && attackedAfter ->
                    "$moverName wins the exchange on $toSqName, trading a minor piece for a rook that will carry real weight once files open."
                wasUndefended && capType != PieceType.PAWN ->
                    "Clean pickup on $toSqName — the $pieceName scoops up $oppName's undefended $capPieceName, swinging the material balance sharply."
                wasUndefended && capType == PieceType.PAWN ->
                    "$moverName picks off a loose pawn on $toSqName. Small material edges like this quietly decide long endgames."
                capType.value > movedPiece.type.value ->
                    "Strong capture on $toSqName — the $pieceName takes down a heavier $capPieceName, leaving $moverName clearly ahead in material."
                else -> pick(
                    seed,
                    "$moverName recaptures on $toSqName with the $pieceName, keeping material level while claiming fresh lines for the pieces.",
                    "Trading pieces on $toSqName clarifies the central tension and opens avenues for the remaining forces.",
                )
            }
        }

        // 16. Positional classics: Knight Outpost, 7th-rank Rook, Open File, Fianchetto, Passed Pawn, Defensive Save
        if (movedPiece.type == PieceType.KNIGHT && isKnightOutpost(after, move.to, mover)) {
            return "Plants a commanding knight outpost on $toSqName — anchored by a friendly pawn and safe from enemy pawn pushes, it radiates pressure deep into $oppName's camp."
        }

        if (movedPiece.type == PieceType.ROOK) {
            val toRank = Squares.rankOf(move.to)
            val seventh = (mover == Side.WHITE && toRank == 6) || (mover == Side.BLACK && toRank == 1)
            if (seventh) {
                return "The rook invades the seventh rank on $toSqName — a classic strategic stronghold that targets pawns from behind and pins the opposing king down."
            }
            val fileChar = ('a'.code + Squares.fileOf(move.to)).toChar()
            if (isOpenFile(after, Squares.fileOf(move.to))) {
                return "Swings the rook onto the open $fileChar-file — claiming an unobstructed highway straight into $oppName's territory."
            }
            if (isSemiOpenFile(after, Squares.fileOf(move.to), mover)) {
                return "Aligns the rook on the half-open $fileChar-file, building steady pressure against $oppName's pawns along the column."
            }
        }

        if (movedPiece.type == PieceType.BISHOP && isFianchettoSquare(move.to, mover) && isOpeningPhase) {
            return "Completes the fianchetto on $toSqName — sheltering the bishop behind the pawns while aiming down the entire long diagonal."
        }

        if (movedPiece.type == PieceType.PAWN) {
            if (isPassedPawn(after, move.to, mover) && ((mover == Side.WHITE && Squares.rankOf(move.to) >= 4) || (mover == Side.BLACK && Squares.rankOf(move.to) <= 3))) {
                return "Pushes a passed pawn forward to $toSqName with no enemy pawns left to stop it. Every step forward ties down $oppName's pieces."
            }
            if (isCentralPawnBreak(before, move, mover)) {
                return "Strikes at the center with $san — a purposeful pawn break to challenge $oppName's structure and open diagonals for the pieces behind it."
            }
        }

        // Defensive retreat: moved piece was under threat by enemy before moving and stepped to a safe square!
        val wasThreatenedBefore = MoveGen.isSquareAttacked(before.squares, move.from, opp) &&
            (!isDefendedBy(before, move.from, mover) || cheapestAttackerValue(before, move.from, opp) in 1 until movedPiece.type.value)
        if (wasThreatenedBefore && !attackedAfter && movedPiece.type != PieceType.PAWN) {
            return "Calmly sidesteps the threat — the $pieceName retreats to safety on $toSqName while staying active in the fight."
        }

        // Endgame King activation!
        if (movedPiece.type == PieceType.KING && isEndgame) {
            val beforeDist = centerDistance(move.from)
            val afterDist = centerDistance(move.to)
            if (afterDist < beforeDist) {
                return "Brings the king toward the center on $toSqName — in the endgame, the king sheds its shelter and becomes an active fighting piece."
            }
        }

        // Opening development (minor piece leaving its home rank)
        val homeRank = if (mover == Side.WHITE) 0 else 7
        if (isOpeningPhase && (movedPiece.type == PieceType.KNIGHT || movedPiece.type == PieceType.BISHOP) &&
            Squares.rankOf(move.from) == homeRank
        ) {
            return pick(
                seed,
                "Active development — the $pieceName enters the game on $toSqName, fighting for central squares and bringing $moverName closer to castling.",
                "$moverName brings the $pieceName out to $toSqName to strengthen central control and coordinate the army.",
            )
        }

        // Connected rooks check
        if (movedPiece.type == PieceType.QUEEN && Squares.rankOf(move.from) == homeRank && areRooksConnected(after, mover)) {
            return "Lifts the queen to $toSqName, clearing the back rank so $moverName's rooks are now connected and ready to swing into the center."
        }

        // Quiet strategic / maneuvering fallback (still grounded in real piece, square & balance!)
        val advantageTail = when {
            evalAfter >= 240 -> "$moverName keeps a firm grip on the initiative."
            evalAfter <= -240 -> "$moverName looks to tighten up the defense and stay resourceful."
            else -> "The balance remains razor-thin with plenty of play ahead."
        }
        return pick(
            seed,
            "A quiet regrouping move — the $pieceName shifts to $toSqName to cover fresh squares before committing. $advantageTail",
            "Patient maneuvering with $san, improving the $pieceName's coordination on $toSqName. $advantageTail",
            "Prophylactic touch on $toSqName — $moverName shores up key squares and keeps the position flexible. $advantageTail",
        )
    }

    /**
     * Generates an instructive 1–2 sentence strategic & tactical explanation for a suggested
     * Coaching Hint move [move] from position [before] — teaching *why* the move works rather than
     * merely pointing at a square.
     */
    fun explainHint(
        before: BoardState,
        move: ChessMove,
        san: String,
        playedUciMoves: List<String>,
        initialFen: String,
    ): String {
        val mover = before.turn
        val opp = mover.opposite()
        val movedPiece = before.pieceAt(move.from) ?: return "Consider $san to improve your position."
        val after = MoveGen.applyMove(before, move)
        val outcome = GameRules.evaluateOutcome(after)
        val pieceName = pieceWord(movedPiece.type)
        val landedType = move.promotion ?: movedPiece.type
        val toSqName = Squares.name(move.to)
        val oppName = sideWord(opp)

        // 1. Immediate checkmate
        if (outcome == GameOutcome.WHITE_WINS_CHECKMATE || outcome == GameOutcome.BLACK_WINS_CHECKMATE) {
            return "Play $san for checkmate — it seals off every escape square and finishes the attack on the spot."
        }

        // 2. Curated opening theory line
        val nextUcis = playedUciMoves + move.uci()
        val bookMatch = OpeningBook.identify(nextUcis, initialFen)
        if (bookMatch != null && bookMatch.matchedDepth == nextUcis.size) {
            return "Consider $san (${bookMatch.name}). ${bookMatch.commentary}"
        }

        // 3. Promotion
        if (move.promotion != null) {
            val promoWord = pieceWord(move.promotion)
            return "Push $san to promote into a $promoWord on $toSqName, seizing a decisive material advantage."
        }

        val inCheckBefore = MoveGen.isInCheck(before, mover)
        val inCheckAfter = MoveGen.isInCheck(after, opp)
        val checkAttackers = if (inCheckAfter) attackersOfSquare(after, after.findKing(opp), mover) else emptyList()

        // 4. Double check & discovered check
        if (checkAttackers.size >= 2) {
            return "Look at $san — a double check that forces $oppName's king to move immediately without any chance to block."
        }
        if (inCheckAfter && checkAttackers.isNotEmpty() && move.to !in checkAttackers) {
            val revealedSq = checkAttackers.first()
            val revealedName = after.pieceAt(revealedSq)?.type?.let { pieceWord(it) } ?: "piece"
            return "Look at $san — stepping the $pieceName aside uncovers a discovered check from your $revealedName on ${Squares.name(revealedSq)}."
        }

        // 5. Fork
        val forks = findForkTargets(after, move.to, mover, landedType)
        if (forks.size >= 2) {
            val t1 = forks[0]
            val t2 = forks[1]
            return if (t1.second == PieceType.KING && t2.second == PieceType.QUEEN) {
                "Consider $san — a royal fork hitting $oppName's king and queen at the same time to win the queen cleanly."
            } else {
                "Consider $san — it forks the ${pieceWord(t1.second)} on ${Squares.name(t1.first)} and the ${pieceWord(t2.second)} on ${Squares.name(t2.first)}, so $oppName cannot save both."
            }
        }

        // 6. Pin or skewer
        val pin = findPinOrSkewer(after, move.to, mover, landedType)
        if (pin != null) {
            return if (pin.isSkewer) {
                "Look at $san — it skewers the ${pieceWord(pin.frontType)} on ${Squares.name(pin.frontSq)} along the ${pin.lineLabel}, winning the ${pieceWord(pin.backType)} behind it."
            } else {
                "Consider $san — it pins the ${pieceWord(pin.frontType)} on ${Squares.name(pin.frontSq)} against the ${pieceWord(pin.backType)} along the ${pin.lineLabel}, restricting $oppName's defense."
            }
        }

        // 7. Castling
        if (move.isCastle) {
            return if (move.isCastleQueenSide) {
                "Consider O-O-O — it tucks your king away while immediately bringing a rook onto the central d-file."
            } else {
                "Consider O-O — castling shelters your king behind its pawn wall and connects your rooks for the middlegame."
            }
        }

        // 8. Resolving check
        if (inCheckBefore) {
            return if (move.isCapture && move.captured != null) {
                "Play $san to eliminate the checking ${pieceWord(move.captured)} and restore calm around your king."
            } else if (movedPiece.type == PieceType.KING) {
                "Step to $toSqName ($san) to clear the check while keeping your king on the safest available square."
            } else {
                "Interpose with $san to block the check and keep your pieces coordinated."
            }
        }

        // 9. Tactical captures (undefended target, winning exchange, favorable trade)
        if (move.isCapture && move.captured != null) {
            val capType = move.captured
            val capName = pieceWord(capType)
            val wasUndefended = !MoveGen.isSquareAttacked(before.squares, move.to, opp)
            return when {
                wasUndefended && capType != PieceType.PAWN ->
                    "Consider $san — $oppName's $capName on $toSqName is undefended, giving you free material right away."
                wasUndefended ->
                    "Consider $san — it picks up an unguarded pawn on $toSqName and weakens $oppName's structure."
                capType.value > movedPiece.type.value ->
                    "Look at $san — trading your $pieceName for a heavier $capName puts you cleanly ahead in material."
                capType == PieceType.QUEEN && movedPiece.type == PieceType.QUEEN ->
                    "Consider $san — trading queens simplifies the board and locks in your positional edge."
                else ->
                    "Consider $san — capturing on $toSqName resolves central tension and opens active lines for your pieces."
            }
        }

        // 10. Rescuing a threatened friendly piece
        val attackedBefore = MoveGen.isSquareAttacked(before.squares, move.from, opp) &&
            (!isDefendedBy(before, move.from, mover) || cheapestAttackerValue(before, move.from, opp) in 1 until movedPiece.type.value)
        val attackedAfter = MoveGen.isSquareAttacked(after.squares, move.to, opp)
        if (attackedBefore && !attackedAfter && movedPiece.type != PieceType.PAWN) {
            return "Consider $san — your $pieceName is under fire on ${Squares.name(move.from)}, and $toSqName keeps it safe while staying active."
        }

        // 11. Positional strategy motifs (Outpost, 7th rank, Open file, Fianchetto, Passed pawn, Central break)
        if (movedPiece.type == PieceType.KNIGHT && isKnightOutpost(after, move.to, mover)) {
            return "Consider $san — it anchors a powerful knight outpost on $toSqName where enemy pawns can't chase it away."
        }
        if (movedPiece.type == PieceType.ROOK) {
            val toRank = Squares.rankOf(move.to)
            val seventh = (mover == Side.WHITE && toRank == 6) || (mover == Side.BLACK && toRank == 1)
            if (seventh) {
                return "Consider $san — invading the seventh rank targets $oppName's pawns from behind and cramps the enemy king."
            }
            val fileChar = ('a'.code + Squares.fileOf(move.to)).toChar()
            if (isOpenFile(after, Squares.fileOf(move.to))) {
                return "Consider $san — seizing the open $fileChar-file gives your rook an unobstructed highway into $oppName's camp."
            }
            if (isSemiOpenFile(after, Squares.fileOf(move.to), mover)) {
                return "Consider $san — lining up on the half-open $fileChar-file builds steady pressure against $oppName's pawns."
            }
        }
        if (movedPiece.type == PieceType.BISHOP && isFianchettoSquare(move.to, mover) && playedUciMoves.size <= 16) {
            return "Consider $san — fianchettoing the bishop shelters it while aiming across the entire long diagonal."
        }
        if (movedPiece.type == PieceType.PAWN) {
            if (isPassedPawn(after, move.to, mover) && ((mover == Side.WHITE && Squares.rankOf(move.to) >= 4) || (mover == Side.BLACK && Squares.rankOf(move.to) <= 3))) {
                return "Consider $san — advancing your passed pawn forces $oppName's pieces onto passive defense."
            }
            if (isCentralPawnBreak(before, move, mover)) {
                return "Consider $san — this central pawn break challenges $oppName's structure and opens lines for your pieces."
            }
        }

        // 12. Check or new direct threat on an undefended enemy piece
        if (inCheckAfter) {
            return "Consider $san — throwing in a check seizes the initiative and forces $oppName onto the defensive."
        }
        val newThreat = squaresAttackedByPiece(after, move.to, mover, landedType)
            .mapNotNull { sq -> after.pieceAt(sq)?.takeIf { it.side == opp && it.type != PieceType.PAWN }?.let { sq to it.type } }
            .firstOrNull { (sq, t) -> t.value > landedType.value || !isDefendedBy(after, sq, opp) }
        if (newThreat != null) {
            return "Consider $san — moving the $pieceName to $toSqName creates an immediate threat against $oppName's ${pieceWord(newThreat.second)} on ${Squares.name(newThreat.first)}."
        }

        // 13. Endgame king activity, opening development, or connected rooks
        if (movedPiece.type == PieceType.KING && computeGamePhase(after) <= 8 && centerDistance(move.to) < centerDistance(move.from)) {
            return "Consider $san — in the endgame, marching your king toward the center turns it into a decisive fighting piece."
        }
        val homeRank = if (mover == Side.WHITE) 0 else 7
        if (playedUciMoves.size <= 16 && (movedPiece.type == PieceType.KNIGHT || movedPiece.type == PieceType.BISHOP) &&
            Squares.rankOf(move.from) == homeRank
        ) {
            return "Consider $san — developing your $pieceName to $toSqName claims central squares and prepares castling."
        }
        if (movedPiece.type == PieceType.QUEEN && Squares.rankOf(move.from) == homeRank && areRooksConnected(after, mover)) {
            return "Consider $san — lifting the queen clears your back rank and connects both rooks for central play."
        }

        return "Consider $san — shifting your $pieceName to $toSqName improves piece harmony and tightens your grip on key squares."
    }

    // -------------------------------------------------------------------------
    // Terminal & Study Commentary
    // -------------------------------------------------------------------------

    private fun terminalCommentary(
        before: BoardState,
        move: ChessMove,
        after: BoardState,
        movedPiece: Piece,
        outcome: GameOutcome,
        san: String,
        seed: Int,
    ): String {
        val winner = if (outcome == GameOutcome.WHITE_WINS_CHECKMATE) "White" else "Black"
        val loserSide = before.turn.opposite()
        val loserKingSq = after.findKing(loserSide)
        val pieceName = pieceWord(move.promotion ?: movedPiece.type)
        val toSqName = Squares.name(move.to)

        return when (outcome) {
            GameOutcome.WHITE_WINS_CHECKMATE, GameOutcome.BLACK_WINS_CHECKMATE -> {
                val isBackRank = (movedPiece.type == PieceType.ROOK || movedPiece.type == PieceType.QUEEN) &&
                    (Squares.rankOf(loserKingSq) == 0 || Squares.rankOf(loserKingSq) == 7) &&
                    Squares.rankOf(move.to) == Squares.rankOf(loserKingSq)
                val isSmothered = (move.promotion ?: movedPiece.type) == PieceType.KNIGHT &&
                    isKingBoxedInByOwnPieces(after, loserKingSq, loserSide)
                when {
                    isSmothered ->
                        "Smothered checkmate with $san! The knight delivers the final blow while the king is completely boxed in by its own army."
                    isBackRank ->
                        "Back-rank checkmate! $winner's $pieceName sweeps into $toSqName while the opposing king has no breathing room along the edge."
                    else -> pick(
                        seed,
                        "Checkmate on $toSqName! $winner's $pieceName seals every escape square to finish the game cleanly.",
                        "That's checkmate ($san) — $winner's attack reaches the king with no defenders left to intervene.",
                    )
                }
            }
            GameOutcome.DRAW_STALEMATE ->
                "Stalemate! Although the king isn't in check, there isn't a single legal move left — a dramatic escape to a draw."
            GameOutcome.DRAW_REPETITION ->
                "Draw by threefold repetition — the exact same position has appeared three times, closing out a hard-fought balance."
            GameOutcome.DRAW_FIFTY_MOVE ->
                "Draw by the fifty-move rule — fifty full moves without a capture or pawn push leave neither side able to break through."
            GameOutcome.DRAW_INSUFFICIENT_MATERIAL ->
                "Draw by insufficient material — neither army has enough force left on the board to construct a checkmate."
            else -> outcome.subtitle()
        }
    }

    private fun retiStudyCommentary(move: ChessMove, movedPiece: Piece, ply: Int): String? {
        if (ply == 1 && movedPiece.type == PieceType.KING) {
            return if (move.to == Squares.parse("g7")) {
                "1. Kg7! The iconic Réti diagonal — stepping diagonally moves White closer to Black's h-pawn and closer to supporting the c6 pawn at the exact same time."
            } else {
                "Watch the geometry in Réti's 1921 study: only a diagonal king walk (1. Kg7!) can chase Black's h-pawn while threatening to escort c6."
            }
        }
        if (ply in 2..8 && movedPiece.type == PieceType.KING) {
            val fileDiff = abs(Squares.fileOf(move.to) - Squares.fileOf(move.from))
            val rankDiff = abs(Squares.rankOf(move.to) - Squares.rankOf(move.from))
            if (fileDiff == 1 && rankDiff == 1 && movedPiece.side == Side.WHITE) {
                return "Another diagonal step on ${Squares.name(move.to)} — keeping both threats alive at once: catch the h-pawn or promote on c8."
            }
        }
        return null
    }

    // -------------------------------------------------------------------------
    // Shallow Tactical Probe (2-ply + Quiescence, <15 ms)
    // -------------------------------------------------------------------------

    private fun quickTacticalEval(state: BoardState, depth: Int): Int =
        quickNegamax(state, depth, -90_000, 90_000, 0)

    private fun quickNegamax(state: BoardState, depth: Int, alphaInit: Int, beta: Int, ply: Int): Int {
        if (depth <= 0) return quickQuiescence(state, alphaInit, beta, ply)
        val legal = MoveGen.legalMoves(state)
        if (legal.isEmpty()) {
            return if (MoveGen.isInCheck(state, state.turn)) -80_000 + ply else 0
        }
        var alpha = alphaInit
        var best = -90_000
        // Prioritize captures/promotions so alpha-beta prunes aggressively
        val ordered = legal.sortedByDescending { m ->
            when {
                m.promotion == PieceType.QUEEN -> 900
                m.isCapture -> (m.captured?.value ?: 1) * 100
                else -> 0
            }
        }
        for (m in ordered) {
            val score = -quickNegamax(MoveGen.applyMove(state, m), depth - 1, -beta, -alpha, ply + 1)
            if (score > best) best = score
            if (score > alpha) alpha = score
            if (alpha >= beta) break
        }
        return best
    }

    private fun quickQuiescence(state: BoardState, alphaInit: Int, beta: Int, ply: Int): Int {
        val standPat = evaluator.evaluate(state)
        if (ply >= 6) return standPat
        var alpha = alphaInit
        if (standPat >= beta) return beta
        if (standPat > alpha) alpha = standPat
        val captures = MoveGen.legalMoves(state, capturesOnly = true)
        for (m in captures) {
            val score = -quickQuiescence(MoveGen.applyMove(state, m), -beta, -alpha, ply + 1)
            if (score >= beta) return beta
            if (score > alpha) alpha = score
        }
        return alpha
    }

    private fun findBestReplySan(state: BoardState): String? {
        val legal = MoveGen.legalMoves(state)
        if (legal.isEmpty()) return null
        var bestMove = legal[0]
        var bestScore = -95_000
        for (m in legal) {
            val s = -quickQuiescence(MoveGen.applyMove(state, m), -90_000, 90_000, 0)
            if (s > bestScore) {
                bestScore = s
                bestMove = m
            }
        }
        return MoveGen.toSan(state, bestMove, legal)
    }

    // -------------------------------------------------------------------------
    // Geometric & Positional Motif Detectors
    // -------------------------------------------------------------------------

    private data class PinOrSkewer(
        val isSkewer: Boolean,
        val frontSq: Int,
        val frontType: PieceType,
        val backSq: Int,
        val backType: PieceType,
        val lineLabel: String,
    )

    private fun findForkTargets(
        state: BoardState,
        sq: Int,
        mover: Side,
        pieceType: PieceType,
    ): List<Pair<Int, PieceType>> {
        val opp = mover.opposite()
        val attacked = squaresAttackedByPiece(state, sq, mover, pieceType)
        val targets = ArrayList<Pair<Int, PieceType>>()
        for (tSq in attacked) {
            val p = state.pieceAt(tSq) ?: continue
            if (p.side != opp || p.type == PieceType.PAWN) continue
            val valuable = p.type == PieceType.KING ||
                p.type.value > pieceType.value ||
                !isDefendedBy(state, tSq, opp)
            if (valuable) targets.add(tSq to p.type)
        }
        return targets.sortedByDescending { if (it.second == PieceType.KING) 100 else it.second.value }
    }

    private fun findPinOrSkewer(
        state: BoardState,
        sq: Int,
        mover: Side,
        pieceType: PieceType,
    ): PinOrSkewer? {
        val dirs = when (pieceType) {
            PieceType.BISHOP -> BISHOP_DIRS
            PieceType.ROOK -> ROOK_DIRS
            PieceType.QUEEN -> QUEEN_DIRS
            else -> return null
        }
        val opp = mover.opposite()
        val f = Squares.fileOf(sq)
        val r = Squares.rankOf(sq)

        for (d in dirs) {
            var cf = f + d[0]
            var cr = r + d[1]
            var firstSq = Squares.NONE
            var firstType: PieceType? = null

            while (Squares.isValid(cf, cr)) {
                val curSq = Squares.of(cf, cr)
                val p = state.pieceAt(curSq)
                if (p != null) {
                    if (firstSq == Squares.NONE) {
                        if (p.side != opp) break
                        firstSq = curSq
                        firstType = p.type
                    } else {
                        if (p.side != opp) break
                        val fType = firstType!!
                        val bType = p.type
                        val lineLabel = when {
                            d[0] == 0 -> "${('a'.code + f).toChar()}-file"
                            d[1] == 0 -> "rank ${r + 1}"
                            else -> "diagonal"
                        }
                        val frontWeight = if (fType == PieceType.KING) 100 else fType.value
                        val backWeight = if (bType == PieceType.KING) 100 else bType.value

                        // Absolute or valuable relative pin
                        if (backWeight > frontWeight && (bType == PieceType.KING || bType == PieceType.QUEEN) && fType != PieceType.PAWN) {
                            return PinOrSkewer(false, firstSq, fType, curSq, bType, lineLabel)
                        }
                        // Skewer: high-value front (King/Queen) shielding valuable Rook/Queen/minor behind
                        if (frontWeight > backWeight && (fType == PieceType.KING || fType == PieceType.QUEEN) && bType.value >= 3) {
                            return PinOrSkewer(true, firstSq, fType, curSq, bType, lineLabel)
                        }
                        break
                    }
                }
                cf += d[0]
                cr += d[1]
            }
        }
        return null
    }

    private fun attackersOfSquare(state: BoardState, targetSq: Int, bySide: Side): List<Int> {
        val out = ArrayList<Int>()
        for (sq in 0..63) {
            val p = state.pieceAt(sq) ?: continue
            if (p.side != bySide) continue
            if (targetSq in squaresAttackedByPiece(state, sq, bySide, p.type)) {
                out.add(sq)
            }
        }
        return out
    }

    private fun squaresAttackedByPiece(state: BoardState, sq: Int, side: Side, type: PieceType): List<Int> {
        val out = ArrayList<Int>(16)
        val f = Squares.fileOf(sq)
        val r = Squares.rankOf(sq)
        when (type) {
            PieceType.PAWN -> {
                val nr = r + if (side == Side.WHITE) 1 else -1
                if (nr in 0..7) {
                    if (f > 0) out.add(Squares.of(f - 1, nr))
                    if (f < 7) out.add(Squares.of(f + 1, nr))
                }
            }
            PieceType.KNIGHT -> {
                for (o in KNIGHT_OFFSETS) {
                    val nf = f + o[0]; val nr = r + o[1]
                    if (Squares.isValid(nf, nr)) out.add(Squares.of(nf, nr))
                }
            }
            PieceType.KING -> {
                for (o in KING_OFFSETS) {
                    val nf = f + o[0]; val nr = r + o[1]
                    if (Squares.isValid(nf, nr)) out.add(Squares.of(nf, nr))
                }
            }
            PieceType.BISHOP, PieceType.ROOK, PieceType.QUEEN -> {
                val dirs = when (type) {
                    PieceType.BISHOP -> BISHOP_DIRS
                    PieceType.ROOK -> ROOK_DIRS
                    else -> QUEEN_DIRS
                }
                for (d in dirs) {
                    var cf = f + d[0]; var cr = r + d[1]
                    while (Squares.isValid(cf, cr)) {
                        val t = Squares.of(cf, cr)
                        out.add(t)
                        if (state.rawAt(t) != PIECE_EMPTY) break
                        cf += d[0]; cr += d[1]
                    }
                }
            }
        }
        return out
    }

    private fun isDefendedBy(state: BoardState, sq: Int, side: Side): Boolean {
        // Temporarily clear sq isn't needed because isSquareAttacked checks rays stopping ON sq
        val orig = state.rawAt(sq)
        if (orig == PIECE_EMPTY) return MoveGen.isSquareAttacked(state.squares, sq, side)
        val copy = state.copySquares()
        copy[sq] = PIECE_EMPTY
        return MoveGen.isSquareAttacked(copy, sq, side)
    }

    private fun cheapestAttackerValue(state: BoardState, sq: Int, bySide: Side): Int {
        var best = 99
        for (aSq in attackersOfSquare(state, sq, bySide)) {
            val v = state.pieceAt(aSq)?.type?.value ?: continue
            val eff = if (v == 0) 10 else v
            if (eff < best) best = eff
        }
        return if (best == 99) 0 else best
    }

    private fun isKnightOutpost(state: BoardState, sq: Int, side: Side): Boolean {
        val rank = Squares.rankOf(sq)
        val file = Squares.fileOf(sq)
        val inEnemyHalf = if (side == Side.WHITE) rank in 3..5 else rank in 2..4
        if (!inEnemyHalf) return false

        // Supported by a friendly pawn
        val pawnRank = if (side == Side.WHITE) rank - 1 else rank + 1
        val ownPawn = if (side == Side.WHITE) PIECE_WP else PIECE_BP
        val supported = pawnRank in 0..7 && (
            (file > 0 && state.rawAt(Squares.of(file - 1, pawnRank)) == ownPawn) ||
                (file < 7 && state.rawAt(Squares.of(file + 1, pawnRank)) == ownPawn)
            )
        if (!supported) return false

        // Cannot be chased away by any enemy pawn on adjacent files ahead
        val oppPawn = if (side == Side.WHITE) PIECE_BP else PIECE_WP
        val aheadRange = if (side == Side.WHITE) (rank + 1)..6 else 1..(rank - 1)
        for (df in intArrayOf(-1, 1)) {
            val nf = file + df
            if (nf !in 0..7) continue
            for (r in aheadRange) {
                if (state.rawAt(Squares.of(nf, r)) == oppPawn) return false
            }
        }
        return true
    }

    private fun isOpenFile(state: BoardState, file: Int): Boolean {
        for (r in 1..6) {
            val code = state.rawAt(Squares.of(file, r))
            if (code == PIECE_WP || code == PIECE_BP) return false
        }
        return true
    }

    private fun isSemiOpenFile(state: BoardState, file: Int, side: Side): Boolean {
        val ownPawn = if (side == Side.WHITE) PIECE_WP else PIECE_BP
        val oppPawn = if (side == Side.WHITE) PIECE_BP else PIECE_WP
        var hasEnemy = false
        for (r in 1..6) {
            val code = state.rawAt(Squares.of(file, r))
            if (code == ownPawn) return false
            if (code == oppPawn) hasEnemy = true
        }
        return hasEnemy
    }

    private fun isFianchettoSquare(sq: Int, side: Side): Boolean = if (side == Side.WHITE) {
        sq == Squares.parse("b2") || sq == Squares.parse("g2")
    } else {
        sq == Squares.parse("b7") || sq == Squares.parse("g7")
    }

    private fun isPassedPawn(state: BoardState, sq: Int, side: Side): Boolean {
        val file = Squares.fileOf(sq)
        val rank = Squares.rankOf(sq)
        val oppPawn = if (side == Side.WHITE) PIECE_BP else PIECE_WP
        val ahead = if (side == Side.WHITE) (rank + 1)..6 else 1..(rank - 1)
        for (df in -1..1) {
            val nf = file + df
            if (nf !in 0..7) continue
            for (r in ahead) {
                if (state.rawAt(Squares.of(nf, r)) == oppPawn) return false
            }
        }
        return true
    }

    private fun isCentralPawnBreak(before: BoardState, move: ChessMove, side: Side): Boolean {
        val toFile = Squares.fileOf(move.to)
        val toRank = Squares.rankOf(move.to)
        if (toFile !in 2..5) return false
        val oppPawn = if (side == Side.WHITE) PIECE_BP else PIECE_WP
        val targetRank = toRank + if (side == Side.WHITE) 1 else -1
        if (targetRank !in 0..7) return false
        return (toFile > 0 && before.rawAt(Squares.of(toFile - 1, targetRank)) == oppPawn) ||
            (toFile < 7 && before.rawAt(Squares.of(toFile + 1, targetRank)) == oppPawn)
    }

    private fun areRooksConnected(state: BoardState, side: Side): Boolean {
        val rank = if (side == Side.WHITE) 0 else 7
        val ownRook = if (side == Side.WHITE) PIECE_WR else PIECE_BR
        val rookFiles = (0..7).filter { f -> state.rawAt(Squares.of(f, rank)) == ownRook }
        if (rookFiles.size < 2) return false
        for (f in (rookFiles.first() + 1) until rookFiles.last()) {
            if (state.rawAt(Squares.of(f, rank)) != PIECE_EMPTY) return false
        }
        return true
    }

    private fun isKingBoxedInByOwnPieces(state: BoardState, kingSq: Int, side: Side): Boolean {
        val f = Squares.fileOf(kingSq)
        val r = Squares.rankOf(kingSq)
        var neighbors = 0
        var ownBlockers = 0
        for (o in KING_OFFSETS) {
            val nf = f + o[0]; val nr = r + o[1]
            if (!Squares.isValid(nf, nr)) continue
            neighbors++
            if (state.pieceAt(Squares.of(nf, nr))?.side == side) ownBlockers++
        }
        return neighbors > 0 && ownBlockers == neighbors
    }

    private fun computeGamePhase(state: BoardState): Int {
        var phase = 0
        for (sq in 0..63) {
            val type = state.pieceAt(sq)?.type ?: continue
            phase += when (type) {
                PieceType.KNIGHT, PieceType.BISHOP -> 1
                PieceType.ROOK -> 2
                PieceType.QUEEN -> 4
                else -> 0
            }
        }
        return phase
    }

    private fun centerDistance(sq: Int): Int {
        val f = Squares.fileOf(sq)
        val r = Squares.rankOf(sq)
        val df = minOf(abs(f - 3), abs(f - 4))
        val dr = minOf(abs(r - 3), abs(r - 4))
        return df + dr
    }

    private fun pieceWord(type: PieceType): String = when (type) {
        PieceType.PAWN -> "pawn"
        PieceType.KNIGHT -> "knight"
        PieceType.BISHOP -> "bishop"
        PieceType.ROOK -> "rook"
        PieceType.QUEEN -> "queen"
        PieceType.KING -> "king"
    }

    private fun sideWord(side: Side): String = if (side == Side.WHITE) "White" else "Black"

    private fun pick(seed: Int, vararg options: String): String {
        val idx = (seed and Int.MAX_VALUE) % options.size
        return options[idx]
    }
}
