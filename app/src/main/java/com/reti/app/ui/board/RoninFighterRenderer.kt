package com.reti.app.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import com.reti.app.chess.PieceType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Pose parameters driving layered anatomical martial-arts & samurai warriors in **Ronin**. */
internal data class RoninFighterPose(
    val root: Offset,
    val facing: Float,              // +1f right, -1f left
    val torsoLean: Float,           // radians forward
    val crouch: Float,              // 0..1 depth
    val frontArmAngle: Float,       // radians from shoulder
    val backArmAngle: Float,
    val weaponAngle: Float,         // primary weapon angle
    val offhandWeaponAngle: Float = 2.4f, // dual-katana back blade (Queen) or saya scabbard (Pawn)
    val frontKick: Float = 0f,      // 0..1 high martial roundhouse kick extension
    val spinBlur: Float = 0f,       // 0..1 spinning polearm / staff blur ring
    val cloakBillow: Float = 0.5f,
    val sashPhase: Float = 0f,
)

/**
 * High-craft layered samurai & martial-artist figure renderer + cinematic combat VFX for **Ronin**.
 *
 * Each chess piece class receives distinct armor, headgear, and visibly distinct weapon craft:
 * - [PieceType.PAWN]:   Conical *jingasa* hat + curved **katana** & lacquered off-hand *saya* scabbard.
 * - [PieceType.KNIGHT]: Horned crescent *kabuto* + long crimson-tasseled **naginata war-glaive**.
 * - [PieceType.BISHOP]: Hooded *sohei* martial monk + twin-ended iron-shod **jade-and-gold bo staff**.
 * - [PieceType.ROOK]:   Heavy fortress *o-yoroi* plates + massive studded **obsidian-and-gold tetsubo war-club**.
 * - [PieceType.QUEEN]:  Imperial gilded diadem + **dual twin katanas** (front & back hands simultaneously!).
 * - [PieceType.KING]:   Sovereign royal *kabuto* & sweeping crimson/gold *haori* cloak + towering **Odachi greatsword**.
 */
internal object RoninFighterRenderer {

    val STEEL_BRIGHT = Color(0xFFFFFFFF)
    val STEEL_EDGE = Color(0xFFD5E4F5)
    val SPARK_HOT = Color(0xFFFFF4C2)
    val SPARK_AMBER = Color(0xFFF5A338)
    val CRIMSON_SILK = Color(0xFFB9382C)
    val JADE_SILK = Color(0xFF2D6A4E)
    val JADE_CHI = Color(0xFF4FB380)
    val PETAL_CREAM = Color(0xFFFFF5E1)
    val PETAL_BLUSH = Color(0xFFE8A498)
    val IRON_DARK = Color(0xFF2B313C)

    fun DrawScope.drawRoninWarrior(
        pose: RoninFighterPose,
        pieceType: PieceType,
        cloth: Color,
        trim: Color,
        sash: Color,
        squareSize: Float,
        alpha: Float,
    ) {
        if (alpha <= 0.02f) return
        val s = squareSize
        val f = pose.facing
        val ink = Color(0xFF171D23).copy(alpha = alpha)

        val scaleBulk = if (pieceType == PieceType.ROOK) 1.16f else if (pieceType == PieceType.KING) 1.08f else 1.0f
        val hipHeight = s * (0.34f - 0.11f * pose.crouch)
        val hip = Offset(pose.root.x, pose.root.y - hipHeight)
        val torsoLen = s * 0.27f * scaleBulk
        val shoulder = Offset(
            hip.x + f * sin(pose.torsoLean) * torsoLen,
            hip.y - cos(pose.torsoLean) * torsoLen,
        )
        val headCenter = Offset(
            shoulder.x + f * sin(pose.torsoLean * 0.65f) * s * 0.11f,
            shoulder.y - s * 0.115f,
        )

        val limbW = s * 0.066f * scaleBulk
        val clothA = cloth.copy(alpha = alpha)
        val trimA = trim.copy(alpha = alpha)
        val sashA = sash.copy(alpha = alpha)

        // 1. Sweeping billowing cloak / haori (King, Queen, Bishop) OR flowing silk obi sash
        if (pieceType == PieceType.KING || pieceType == PieceType.QUEEN || pieceType == PieceType.BISHOP) {
            val wave = sin(pose.sashPhase) * s * 0.07f * pose.cloakBillow
            val cloakReach = s * (if (pieceType == PieceType.KING) 0.44f else 0.34f)
            val cloak = Path().apply {
                moveTo(shoulder.x - f * s * 0.03f, shoulder.y + s * 0.02f)
                quadraticTo(
                    shoulder.x - f * cloakReach * 0.65f,
                    hip.y - s * 0.06f + wave,
                    hip.x - f * cloakReach,
                    pose.root.y - s * 0.04f - wave * 0.6f,
                )
                lineTo(hip.x - f * s * 0.08f, pose.root.y - s * 0.09f)
                close()
            }
            val cloakFill = if (pieceType == PieceType.BISHOP) cloth.copy(alpha = 0.85f * alpha) else sash.copy(alpha = 0.86f * alpha)
            drawPath(cloak, color = cloakFill, style = Fill)
            drawPath(cloak, color = trimA.copy(alpha = 0.78f * alpha), style = Stroke(width = s * 0.018f, join = StrokeJoin.Round))
        } else {
            val sashWave = sin(pose.sashPhase) * s * 0.06f
            val sashPath = Path().apply {
                moveTo(hip.x, hip.y)
                quadraticTo(
                    hip.x - f * s * 0.19f,
                    hip.y - s * 0.04f + sashWave,
                    hip.x - f * s * 0.36f,
                    hip.y + s * 0.09f - sashWave,
                )
            }
            drawPath(sashPath, color = sashA, style = Stroke(width = s * 0.052f, cap = StrokeCap.Round))
        }

        // 2. Back arm + off-hand gear (Queen's SECOND katana! Pawn's lacquered saya scabbard!)
        val backArmLen = s * 0.19f
        val backHand = Offset(
            shoulder.x + f * cos(pose.backArmAngle) * backArmLen,
            shoulder.y + sin(pose.backArmAngle) * backArmLen,
        )
        drawLine(ink, shoulder, backHand, strokeWidth = limbW * 0.82f + 2f, cap = StrokeCap.Round)
        drawLine(clothA, shoulder, backHand, strokeWidth = limbW * 0.82f, cap = StrokeCap.Round)
        if (pieceType == PieceType.QUEEN) {
            drawCurvedKatana(backHand, f, pose.offhandWeaponAngle, s * 0.56f, trimA, ink, alpha, s)
        } else if (pieceType == PieceType.PAWN) {
            // Lacquered scabbard (saya) held cleanly at the waist!
            val scabbardEnd = Offset(
                backHand.x - f * cos(0.32f) * s * 0.34f,
                backHand.y + sin(0.32f) * s * 0.34f,
            )
            drawLine(ink, backHand, scabbardEnd, strokeWidth = s * 0.044f, cap = StrokeCap.Round)
            drawLine(sashA, backHand, scabbardEnd, strokeWidth = s * 0.024f, cap = StrokeCap.Round)
            drawCircle(trimA, radius = s * 0.022f, center = backHand)
        }

        // 3. Pleated hakama warrior legs (back leg + front leg or high roundhouse kick!)
        val backFoot = Offset(pose.root.x - f * s * (0.17f + 0.05f * pose.crouch), pose.root.y)
        val backKnee = Offset((hip.x + backFoot.x) * 0.5f + f * s * 0.03f, (hip.y + backFoot.y) * 0.5f - s * 0.03f)
        drawArmoredLeg(hip, backKnee, backFoot, clothA, trimA, ink, limbW)

        val frontFoot = if (pose.frontKick > 0.05f) {
            Offset(
                hip.x + f * s * (0.20f + 0.30f * pose.frontKick),
                hip.y - s * 0.22f * pose.frontKick + s * 0.24f * (1f - pose.frontKick),
            )
        } else {
            Offset(pose.root.x + f * s * (0.17f + 0.06f * pose.crouch), pose.root.y)
        }
        val frontKnee = Offset((hip.x + frontFoot.x) * 0.5f + f * s * 0.06f, (hip.y + frontFoot.y) * 0.5f - s * 0.04f)
        drawArmoredLeg(hip, frontKnee, frontFoot, clothA, trimA, ink, limbW)

        // 4. Tapered armored cuirass torso + shoulder pauldron (sode) + gilded obi belt
        val torso = Path().apply {
            val sw = s * 0.088f * scaleBulk
            val hw = s * 0.066f * scaleBulk
            moveTo(shoulder.x - sw, shoulder.y)
            lineTo(shoulder.x + sw, shoulder.y)
            lineTo(hip.x + hw, hip.y + s * 0.02f)
            lineTo(hip.x - hw, hip.y + s * 0.02f)
            close()
        }
        drawPath(torso, clothA, style = Fill)
        drawPath(torso, ink, style = Stroke(width = 2.2f, join = StrokeJoin.Round))
        // Diagonal samurai kimono / armor chest plate trim
        drawLine(trimA, Offset(shoulder.x - f * s * 0.04f, shoulder.y + s * 0.02f), Offset(hip.x + f * s * 0.04f, hip.y - s * 0.04f), strokeWidth = s * 0.028f, cap = StrokeCap.Round)
        drawLine(sashA, Offset(hip.x - s * 0.075f * scaleBulk, hip.y - s * 0.02f), Offset(hip.x + s * 0.075f * scaleBulk, hip.y - s * 0.02f), strokeWidth = s * 0.044f, cap = StrokeCap.Round)
        // Layered shoulder pauldron (extra heavy for Rook & Knight)
        val pauldronR = s * (if (pieceType == PieceType.ROOK) 0.078f else 0.056f)
        drawCircle(clothA, radius = pauldronR, center = shoulder)
        drawCircle(trimA, radius = pauldronR, center = shoulder, style = Stroke(width = 2.0f))

        // 5. Head + unmistakable Piece-Class Helmet / Hood / Crown!
        drawCircle(clothA, radius = s * 0.085f, center = headCenter)
        drawCircle(ink, radius = s * 0.085f, center = headCenter, style = Stroke(2.2f))
        drawPieceHeadgear(headCenter, f, pieceType, clothA, trimA, sashA, ink, s)

        // 6. Front weapon arm + Piece-Specific Signature Weapon!
        val armLen = s * 0.21f * scaleBulk
        val hand = Offset(
            shoulder.x + f * cos(pose.frontArmAngle) * armLen,
            shoulder.y + sin(pose.frontArmAngle) * armLen,
        )
        drawLine(ink, shoulder, hand, strokeWidth = limbW * 0.85f + 2f, cap = StrokeCap.Round)
        drawLine(clothA, shoulder, hand, strokeWidth = limbW * 0.85f, cap = StrokeCap.Round)

        drawPieceWeapon(
            pieceType = pieceType,
            hand = hand,
            facing = f,
            angle = pose.weaponAngle,
            spinBlur = pose.spinBlur,
            trim = trimA,
            sash = sashA,
            ink = ink,
            alpha = alpha,
            s = s,
        )
    }

    private fun DrawScope.drawArmoredLeg(
        hip: Offset,
        knee: Offset,
        foot: Offset,
        cloth: Color,
        trim: Color,
        ink: Color,
        limbW: Float,
    ) {
        // Wide hakama upper leg -> fitted shin greave
        drawLine(ink, hip, knee, strokeWidth = limbW * 1.32f + 2f, cap = StrokeCap.Round)
        drawLine(cloth, hip, knee, strokeWidth = limbW * 1.32f, cap = StrokeCap.Round)
        drawLine(ink, knee, foot, strokeWidth = limbW * 0.90f + 2f, cap = StrokeCap.Round)
        drawLine(cloth, knee, foot, strokeWidth = limbW * 0.90f, cap = StrokeCap.Round)
        drawCircle(trim, radius = limbW * 0.42f, center = knee)
    }

    private fun DrawScope.drawPieceHeadgear(
        head: Offset,
        f: Float,
        type: PieceType,
        cloth: Color,
        trim: Color,
        sash: Color,
        ink: Color,
        s: Float,
    ) {
        when (type) {
            PieceType.PAWN -> {
                // Conical bamboo Ronin jingasa war-hat + fluttering headband!
                val hat = Path().apply {
                    moveTo(head.x - s * 0.16f, head.y - s * 0.03f)
                    lineTo(head.x, head.y - s * 0.15f)
                    lineTo(head.x + s * 0.16f, head.y - s * 0.03f)
                    close()
                }
                drawPath(hat, trim, style = Fill)
                drawPath(hat, ink, style = Stroke(width = 2.0f, join = StrokeJoin.Round))
                drawLine(sash, Offset(head.x - f * s * 0.06f, head.y), Offset(head.x - f * s * 0.21f, head.y + s * 0.04f), strokeWidth = s * 0.030f, cap = StrokeCap.Round)
            }

            PieceType.KNIGHT -> {
                // Horned samurai kabuto with golden crescent kuwagata horns & sweeping plume!
                val horn1 = Path().apply {
                    moveTo(head.x + f * s * 0.02f, head.y - s * 0.07f)
                    quadraticTo(head.x + f * s * 0.14f, head.y - s * 0.18f, head.x + f * s * 0.08f, head.y - s * 0.23f)
                }
                val horn2 = Path().apply {
                    moveTo(head.x - f * s * 0.02f, head.y - s * 0.07f)
                    quadraticTo(head.x - f * s * 0.12f, head.y - s * 0.17f, head.x - f * s * 0.04f, head.y - s * 0.22f)
                }
                drawPath(horn1, trim, style = Stroke(width = s * 0.032f, cap = StrokeCap.Round))
                drawPath(horn2, trim, style = Stroke(width = s * 0.028f, cap = StrokeCap.Round))
                val plume = Path().apply {
                    moveTo(head.x, head.y - s * 0.08f)
                    quadraticTo(head.x - f * s * 0.18f, head.y - s * 0.18f, head.x - f * s * 0.26f, head.y - s * 0.02f)
                }
                drawPath(plume, sash, style = Stroke(width = s * 0.048f, cap = StrokeCap.Round))
            }

            PieceType.BISHOP -> {
                // Flowing Sohei martial-monk hood cowl + golden forehead band
                val hood = Path().apply {
                    moveTo(head.x + f * s * 0.07f, head.y - s * 0.07f)
                    quadraticTo(head.x - f * s * 0.05f, head.y - s * 0.15f, head.x - f * s * 0.14f, head.y + s * 0.02f)
                    lineTo(head.x - f * s * 0.06f, head.y + s * 0.07f)
                    close()
                }
                drawPath(hood, cloth, style = Fill)
                drawPath(hood, ink, style = Stroke(width = 1.9f, join = StrokeJoin.Round))
                drawLine(trim, Offset(head.x - s * 0.07f, head.y - s * 0.03f), Offset(head.x + s * 0.07f, head.y - s * 0.03f), strokeWidth = s * 0.024f)
            }

            PieceType.ROOK -> {
                // Tall squared iron fortress kabuto crest
                val crest = Path().apply {
                    moveTo(head.x - s * 0.09f, head.y - s * 0.06f)
                    lineTo(head.x - s * 0.09f, head.y - s * 0.16f)
                    lineTo(head.x - s * 0.03f, head.y - s * 0.16f)
                    lineTo(head.x - s * 0.03f, head.y - s * 0.11f)
                    lineTo(head.x + s * 0.03f, head.y - s * 0.11f)
                    lineTo(head.x + s * 0.03f, head.y - s * 0.16f)
                    lineTo(head.x + s * 0.09f, head.y - s * 0.16f)
                    lineTo(head.x + s * 0.09f, head.y - s * 0.06f)
                    close()
                }
                drawPath(crest, trim, style = Fill)
                drawPath(crest, ink, style = Stroke(width = 1.8f, join = StrokeJoin.Round))
            }

            PieceType.QUEEN -> {
                // Regal 3-spire imperial diadem + fluttering silk ribbon
                val crown = Path().apply {
                    moveTo(head.x - s * 0.08f, head.y - s * 0.06f)
                    lineTo(head.x - s * 0.07f, head.y - s * 0.15f)
                    lineTo(head.x - s * 0.02f, head.y - s * 0.09f)
                    lineTo(head.x, head.y - s * 0.17f)
                    lineTo(head.x + s * 0.02f, head.y - s * 0.09f)
                    lineTo(head.x + s * 0.07f, head.y - s * 0.15f)
                    lineTo(head.x + s * 0.08f, head.y - s * 0.06f)
                    close()
                }
                drawPath(crown, trim, style = Fill)
                drawPath(crown, ink, style = Stroke(width = 1.6f, join = StrokeJoin.Round))
            }

            PieceType.KING -> {
                // Towering imperial Shogun sunburst crown crest
                val crest = Path().apply {
                    moveTo(head.x - s * 0.09f, head.y - s * 0.06f)
                    lineTo(head.x - s * 0.12f, head.y - s * 0.18f)
                    lineTo(head.x, head.y - s * 0.12f)
                    lineTo(head.x, head.y - s * 0.21f)
                    lineTo(head.x + s * 0.03f, head.y - s * 0.12f)
                    lineTo(head.x + s * 0.12f, head.y - s * 0.18f)
                    lineTo(head.x + s * 0.09f, head.y - s * 0.06f)
                    close()
                }
                drawPath(crest, trim, style = Fill)
                drawPath(crest, ink, style = Stroke(width = 1.7f, join = StrokeJoin.Round))
            }
        }
    }

    private fun DrawScope.drawPieceWeapon(
        pieceType: PieceType,
        hand: Offset,
        facing: Float,
        angle: Float,
        spinBlur: Float,
        trim: Color,
        sash: Color,
        ink: Color,
        alpha: Float,
        s: Float,
    ) {
        when (pieceType) {
            PieceType.PAWN -> {
                drawCurvedKatana(hand, facing, angle, s * 0.50f, trim, ink, alpha, s)
            }

            PieceType.QUEEN -> {
                drawCurvedKatana(hand, facing, angle, s * 0.58f, trim, ink, alpha, s)
            }

            PieceType.KING -> {
                // Colossal two-handed Odachi greatsword with radiant golden fuller!
                drawCurvedKatana(hand, facing, angle, s * 0.84f, trim, ink, alpha, s, isOdachi = true)
            }

            PieceType.KNIGHT -> {
                // Long samurai Naginata war-glaive with crimson tassel below the curved steel blade!
                val shaftLen = s * 0.54f
                val bladeLen = s * 0.28f
                val backButt = Offset(hand.x - facing * cos(angle) * s * 0.20f, hand.y - sin(angle) * s * 0.20f)
                val collar = Offset(hand.x + facing * cos(angle) * shaftLen, hand.y + sin(angle) * shaftLen)
                val tip = Offset(collar.x + facing * cos(angle) * bladeLen, collar.y + sin(angle) * bladeLen)
                drawLine(ink, backButt, collar, strokeWidth = s * 0.044f, cap = StrokeCap.Round)
                drawLine(IRON_DARK.copy(alpha = alpha), backButt, collar, strokeWidth = s * 0.026f, cap = StrokeCap.Round)
                // Curved steel naginata glaive head
                val bladeMid = Offset((collar.x + tip.x) * 0.5f - facing * sin(angle) * s * 0.04f, (collar.y + tip.y) * 0.5f + cos(angle) * s * 0.04f)
                val blade = Path().apply { moveTo(collar.x, collar.y); quadraticTo(bladeMid.x, bladeMid.y, tip.x, tip.y) }
                drawPath(blade, ink, style = Stroke(width = s * 0.056f, cap = StrokeCap.Round))
                drawPath(blade, STEEL_BRIGHT.copy(alpha = alpha), style = Stroke(width = s * 0.032f, cap = StrokeCap.Round))
                // Crimson battle tassel fluttering right beneath collar!
                drawCircle(trim, radius = s * 0.032f, center = collar)
                drawLine(sash, collar, Offset(collar.x - facing * s * 0.08f, collar.y + s * 0.14f), strokeWidth = s * 0.038f, cap = StrokeCap.Round)
                if (spinBlur > 0.05f) {
                    drawCircle(STEEL_EDGE.copy(alpha = 0.42f * spinBlur * alpha), radius = s * 0.50f, center = hand, style = Stroke(width = s * 0.045f * spinBlur))
                }
            }

            PieceType.BISHOP -> {
                // Twin-ended iron-shod jade-and-gold Bo-Staff (extends symmetrically BOTH ways!)
                val halfLen = s * 0.46f
                val endA = Offset(hand.x - facing * cos(angle) * halfLen, hand.y - sin(angle) * halfLen)
                val endB = Offset(hand.x + facing * cos(angle) * halfLen, hand.y + sin(angle) * halfLen)
                drawLine(ink, endA, endB, strokeWidth = s * 0.050f, cap = StrokeCap.Round)
                drawLine(JADE_SILK.copy(alpha = alpha), endA, endB, strokeWidth = s * 0.030f, cap = StrokeCap.Round)
                drawCircle(trim, radius = s * 0.034f, center = endA)
                drawCircle(trim, radius = s * 0.034f, center = endB)
                if (spinBlur > 0.05f) {
                    drawCircle(JADE_CHI.copy(alpha = 0.48f * spinBlur * alpha), radius = halfLen * 0.96f, center = hand, style = Stroke(width = s * 0.055f * spinBlur))
                }
            }

            PieceType.ROOK -> {
                // Massive tapered iron Tetsubo war-club studded with golden spikes!
                val handleEnd = Offset(hand.x + facing * cos(angle) * s * 0.18f, hand.y + sin(angle) * s * 0.18f)
                val clubEnd = Offset(hand.x + facing * cos(angle) * s * 0.62f, hand.y + sin(angle) * s * 0.62f)
                drawLine(ink, hand, handleEnd, strokeWidth = s * 0.046f, cap = StrokeCap.Round)
                drawLine(trim, hand, handleEnd, strokeWidth = s * 0.024f, cap = StrokeCap.Round)
                drawLine(ink, handleEnd, clubEnd, strokeWidth = s * 0.105f, cap = StrokeCap.Round)
                drawLine(IRON_DARK.copy(alpha = alpha), handleEnd, clubEnd, strokeWidth = s * 0.074f, cap = StrokeCap.Round)
                // Gleaming iron/gold studs along the heavy war-club head
                for (i in 1..4) {
                    val frac = i / 4.5f
                    val studC = Offset(handleEnd.x + (clubEnd.x - handleEnd.x) * frac, handleEnd.y + (clubEnd.y - handleEnd.y) * frac)
                    drawCircle(trim, radius = s * 0.022f, center = studC)
                }
            }
        }
    }

    private fun DrawScope.drawCurvedKatana(
        hand: Offset,
        facing: Float,
        angle: Float,
        length: Float,
        trim: Color,
        ink: Color,
        alpha: Float,
        s: Float,
        isOdachi: Boolean = false,
    ) {
        val tip = Offset(hand.x + facing * cos(angle) * length, hand.y + sin(angle) * length)
        val mid = Offset(
            (hand.x + tip.x) * 0.5f - facing * sin(angle) * length * 0.09f,
            (hand.y + tip.y) * 0.5f + cos(angle) * length * 0.09f,
        )
        val path = Path().apply { moveTo(hand.x, hand.y); quadraticTo(mid.x, mid.y, tip.x, tip.y) }
        val outerW = s * if (isOdachi) 0.064f else 0.048f
        val innerW = s * if (isOdachi) 0.036f else 0.026f
        drawPath(path, color = ink, style = Stroke(width = outerW, cap = StrokeCap.Round))
        drawPath(path, color = STEEL_BRIGHT.copy(alpha = alpha), style = Stroke(width = innerW, cap = StrokeCap.Round))
        if (isOdachi) {
            drawPath(path, color = trim.copy(alpha = 0.55f * alpha), style = Stroke(width = s * 0.014f, cap = StrokeCap.Round))
        }
        drawCircle(trim, radius = s * if (isOdachi) 0.040f else 0.030f, center = hand)
    }

    // -------------------------------------------------------------------------
    // High-Craft Cinematic VFX (Blade Ribbons, Gravity Sparks, Debris, Petals)
    // -------------------------------------------------------------------------

    fun DrawScope.drawCurvedBladeRibbon(
        pivot: Offset,
        radius: Float,
        startAngle: Float,
        sweepAngle: Float,
        color: Color,
        coreColor: Color,
        alpha: Float,
        maxWidth: Float,
    ) {
        if (alpha <= 0.03f || abs(sweepAngle) < 0.05f) return
        val steps = 16
        for (i in 0 until steps) {
            val u0 = i.toFloat() / steps
            val u1 = (i + 1).toFloat() / steps
            val a0 = startAngle + sweepAngle * u0
            val a1 = startAngle + sweepAngle * u1
            val p0 = Offset(pivot.x + cos(a0) * radius, pivot.y + sin(a0) * radius)
            val p1 = Offset(pivot.x + cos(a1) * radius, pivot.y + sin(a1) * radius)
            val taper = u1 * u1
            drawLine(color.copy(alpha = alpha * 0.68f * taper), p0, p1, strokeWidth = maxWidth * taper, cap = StrokeCap.Round)
            drawLine(coreColor.copy(alpha = alpha * 0.96f * taper), p0, p1, strokeWidth = maxWidth * 0.40f * taper, cap = StrokeCap.Round)
        }
    }

    fun DrawScope.drawBallisticSparks(
        origin: Offset,
        t: Float,
        count: Int,
        squareSize: Float,
        seed: Int,
        accentTint: Color = SPARK_AMBER,
    ) {
        val fade = (1f - t).coerceIn(0f, 1f)
        if (fade <= 0.03f) return
        val g = squareSize * 1.55f
        for (i in 0 until count) {
            val h = ((i * 2654435761L + seed * 97L) ushr 16).toInt() and 0xFFFF
            val angle = (h % 360) * PI / 180.0
            val speed = squareSize * (0.48f + ((h ushr 4) % 100) / 100f * 0.92f)
            val vx = cos(angle).toFloat() * speed
            val vy = sin(angle).toFloat() * speed - squareSize * 0.28f

            val x = origin.x + vx * t
            val y = origin.y + vy * t + 0.5f * g * t * t
            val prevT = (t - 0.065f).coerceAtLeast(0f)
            val tx = origin.x + vx * prevT
            val ty = origin.y + vy * prevT + 0.5f * g * prevT * prevT

            val col = if (t < 0.35f) SPARK_HOT else accentTint
            drawLine(
                color = col.copy(alpha = fade * 0.96f),
                start = Offset(tx, ty),
                end = Offset(x, y),
                strokeWidth = squareSize * (0.030f * fade + 0.010f),
                cap = StrokeCap.Round,
            )
        }
    }

    fun DrawScope.drawGroundFractureAndDebris(
        origin: Offset,
        t: Float,
        squareSize: Float,
    ) {
        val fade = (1f - t).coerceIn(0f, 1f)
        if (fade <= 0.03f) return
        // 7 jagged stone-courtyard fracture cracks
        for (i in 0 until 7) {
            val a = (i * 51.4 + 12.0) * PI / 180.0
            val r1 = squareSize * (0.34f + 0.16f * t)
            val r2 = squareSize * (0.58f + 0.32f * t)
            val crack = Path().apply {
                moveTo(origin.x, origin.y)
                lineTo(origin.x + cos(a + 0.14).toFloat() * r1, origin.y + sin(a + 0.14).toFloat() * r1 * 0.36f)
                lineTo(origin.x + cos(a - 0.08).toFloat() * r2, origin.y + sin(a - 0.08).toFloat() * r2 * 0.36f)
            }
            drawPath(crack, Color(0xFF1F2621).copy(alpha = 0.72f * fade), style = Stroke(width = squareSize * 0.034f, cap = StrokeCap.Round))
        }
        // 14 gravity-simulated stone debris chunks blasting upward!
        val g = squareSize * 2.4f
        for (i in 0 until 14) {
            val a = (i * 25.7 + 15.0) * PI / 180.0
            val vx = cos(a).toFloat() * squareSize * (0.45f + (i % 4) * 0.18f)
            val vy = -squareSize * (0.85f + (i % 3) * 0.26f)
            val x = origin.x + vx * t
            val y = origin.y + vy * t + 0.5f * g * t * t
            val r = squareSize * (0.032f + (i % 3) * 0.014f)
            drawCircle(if (i % 2 == 0) Color(0xFFD8D1C2).copy(alpha = fade) else IRON_DARK.copy(alpha = fade), radius = r, center = Offset(x, y))
        }
    }

    fun DrawScope.drawDriftingPetals(
        origin: Offset,
        t: Float,
        facing: Float,
        count: Int,
        squareSize: Float,
    ) {
        val fade = (1f - (t - 0.5f).coerceAtLeast(0f) * 2f).coerceIn(0f, 1f)
        if (fade <= 0.02f) return
        for (i in 0 until count) {
            val phase = i * 1.37f
            val px = origin.x + facing * squareSize * (0.14f + 0.78f * t) + cos(t * 7f + phase) * squareSize * 0.24f
            val py = origin.y - squareSize * 0.26f * sin(t * PI).toFloat() + sin(t * 5f + phase) * squareSize * 0.18f + (i % 3 - 1) * squareSize * 0.15f
            val r = squareSize * 0.048f
            val petal = Path().apply {
                moveTo(px - r, py)
                quadraticTo(px, py - r * 0.75f, px + r, py)
                quadraticTo(px, py + r * 0.75f, px - r, py)
                close()
            }
            drawPath(
                petal,
                color = (if (i % 2 == 0) PETAL_CREAM else PETAL_BLUSH).copy(alpha = 0.88f * fade),
                style = Fill,
            )
        }
    }

    fun DrawScope.drawSteelGlint(center: Offset, radius: Float, alpha: Float, tint: Color = STEEL_BRIGHT) {
        if (alpha <= 0.03f || radius <= 1f) return
        val inner = radius * 0.16f
        val star = Path().apply {
            moveTo(center.x, center.y - radius)
            lineTo(center.x + inner, center.y - inner)
            lineTo(center.x + radius, center.y)
            lineTo(center.x + inner, center.y + inner)
            lineTo(center.x, center.y + radius)
            lineTo(center.x - inner, center.y + inner)
            lineTo(center.x - radius, center.y)
            lineTo(center.x - inner, center.y - inner)
            close()
        }
        drawPath(star, color = tint.copy(alpha = 0.95f * alpha), style = Fill)
    }

    fun DrawScope.drawImpactBurst(center: Offset, t: Float, accent: Color, squareSize: Float, ringScale: Float = 0.65f) {
        val fade = (1f - t).coerceIn(0f, 1f)
        if (fade <= 0.02f) return
        drawCircle(
            brush = Brush.radialGradient(
                listOf(STEEL_BRIGHT.copy(alpha = 0.84f * fade), accent.copy(alpha = 0.40f * fade), Color.Transparent),
                center = center,
                radius = squareSize * (0.36f + 0.52f * t),
            ),
            radius = squareSize * (0.36f + 0.52f * t),
            center = center,
        )
        drawCircle(
            color = accent.copy(alpha = 0.78f * fade),
            radius = squareSize * (0.20f + ringScale * t),
            center = center,
            style = Stroke(width = squareSize * 0.048f * fade),
        )
    }
}
