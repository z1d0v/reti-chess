package com.reti.app.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.reti.app.chess.PieceType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Full anatomical pose rig for heroic-scale manga samurai & martial artists in **Ronin**.
 *
 * Rendered at ~160–180 dp height inside the widescreen manga clash panel so armor lacings,
 * fierce shadowed eyes, hakama folds, forged steel hamon curves, and elemental brushwork read
 * with sharp graphic-novel clarity.
 */
internal data class RoninFighterPose(
    val root: Offset,
    val facing: Float,                    // +1f right, -1f left
    val torsoLean: Float,                 // radians forward (+) or recoiling back (-)
    val crouch: Float,                    // 0..1 depth
    val frontArmAngle: Float,             // radians from shoulder
    val backArmAngle: Float,
    val weaponAngle: Float,               // primary weapon angle
    val offhandWeaponAngle: Float = 2.4f, // Queen's twin katana or Pawn's saya scabbard
    val frontKick: Float = 0f,            // 0..1 high flying martial roundhouse kick
    val spinBlur: Float = 0f,             // 0..1 spinning polearm / bo-staff blur
    val cloakBillow: Float = 0.7f,
    val sashPhase: Float = 0f,
    val expressionIntensity: Float = 0.6f,// 0..1 fierce glowing manga eye flare
    val hatDetached: Boolean = false,     // Pawn's bamboo kasa sliced off cleanly on defeat
    val silhouetteOnly: Boolean = false,  // True during stark B&W Manga Impact Frame!
)

/**
 * Studio-grade cel-shaded manga & *sumi-e* warrior illustrator + elemental VFX engine for **Ronin**.
 *
 * Every piece class is drawn as a distinct multi-layered anatomical manga illustration:
 * - [PieceType.PAWN]:   **Wandering Ronin (浪)** — wide woven bamboo *kasa* hat shadowing fierce eyes,
 *   fluttering *hachimaki* headband, layered kimono, lacquered waist *saya*, sculpted *katana*.
 * - [PieceType.KNIGHT]: **Cavalry Lancer (騎)** — winged *kuwagata* horned *kabuto*, iron *menpo* mask,
 *   lamellar *sode* pauldrons, long crimson-tasseled *naginata* + surging *sumi-e* Phantom Warhorse.
 * - [PieceType.BISHOP]: **Sohei Warrior Monk (僧)** — layered linen monk hood, 12 wooden *juzu* prayer
 *   beads, sweeping *kesa* vestment, twin-ended iron-shod jade *bo-staff* & emerald *chi* mandala.
 * - [PieceType.ROOK]:   **Fortress Titan (城)** — broad-shouldered heavy *o-yoroi* lamellar armor,
 *   crenelated iron *kabuto*, demon *menpo* mask, colossal gold-spiked iron *tetsubo* war-club.
 * - [PieceType.QUEEN]:  **Niten Empress (妃)** — 3-spire gilded imperial diadem, flowing *furisode*
 *   battle sleeves & *haori* cloak, simultaneous **twin curved katanas** & blossom silk trails.
 * - [PieceType.KING]:   **Sovereign Shogun (王)** — towering radiant solar-antler *kabuto*, crimson
 *   imperial *jinbaori* surcoat, colossal two-handed *Odachi* greatsword + coiling golden Ink Dragon.
 */
internal object RoninFighterRenderer {

    val INK_SUMI = Color(0xFF101316)
    val INK_WASH = Color(0xFF232B2E)
    val PAPER_WARM = Color(0xFFF7F1E2)
    val PAPER_MIST = Color(0xFFE2E8DE)
    val STEEL_BRIGHT = Color(0xFFFFFFFF)
    val STEEL_EDGE = Color(0xFFD6E5F7)
    val STEEL_SHADE = Color(0xFF7A8FA6)
    val SPARK_HOT = Color(0xFFFFF7CF)
    val SPARK_AMBER = Color(0xFFF49A2E)
    val CRIMSON_SILK = Color(0xFFC4322B)
    val CRIMSON_DARK = Color(0xFF7B1918)
    val JADE_SILK = Color(0xFF236647)
    val JADE_CHI = Color(0xFF3FD48E)
    val GOLD_IMPERIAL = Color(0xFFD9A643)
    val GOLD_LIGHT = Color(0xFFFFE59E)
    val PETAL_CREAM = Color(0xFFFFF5E4)
    val PETAL_BLUSH = Color(0xFFF09B93)
    val IRON_DARK = Color(0xFF252B35)
    val SKIN_WARM = Color(0xFFECD5BC)
    val SKIN_SHADOW = Color(0xFFC4A383)

    // =========================================================================
    // 1. ANATOMICAL CEL-SHADED MANGA WARRIOR RENDERER
    // =========================================================================

    fun DrawScope.drawMangaWarrior(
        pose: RoninFighterPose,
        pieceType: PieceType,
        cloth: Color,
        clothShadow: Color,
        trim: Color,
        sash: Color,
        unitHeight: Float,
        alpha: Float,
    ) {
        if (alpha <= 0.02f) return
        val h = unitHeight
        val f = pose.facing
        val ink = INK_SUMI.copy(alpha = alpha)
        val strokeMain = (h * 0.014f).coerceAtLeast(2.2f)
        val strokeFine = (h * 0.0085f).coerceAtLeast(1.3f)

        val bulk = when (pieceType) {
            PieceType.ROOK -> 1.18f
            PieceType.KING -> 1.10f
            PieceType.QUEEN -> 0.96f
            PieceType.PAWN -> 0.94f
            else -> 1.02f
        }

        // Core skeletal landmarks scaled to heroic manga proportions (~7.5 heads tall!)
        val hipY = pose.root.y - h * (0.43f - 0.12f * pose.crouch)
        val hip = Offset(pose.root.x, hipY)
        val torsoLen = h * 0.29f * bulk
        val shoulder = Offset(
            hip.x + f * sin(pose.torsoLean) * torsoLen,
            hip.y - cos(pose.torsoLean) * torsoLen,
        )
        val neck = Offset(
            shoulder.x + f * sin(pose.torsoLean * 0.7f) * h * 0.045f,
            shoulder.y - h * 0.04f,
        )
        val headC = Offset(
            neck.x + f * sin(pose.torsoLean * 0.5f) * h * 0.04f,
            neck.y - h * 0.088f,
        )

        val mainFill = if (pose.silhouetteOnly) INK_SUMI else cloth.copy(alpha = alpha)
        val shadeFill = if (pose.silhouetteOnly) INK_SUMI else clothShadow.copy(alpha = alpha)
        val trimA = if (pose.silhouetteOnly) Color.White else trim.copy(alpha = alpha)
        val sashA = if (pose.silhouetteOnly) INK_SUMI else sash.copy(alpha = alpha)

        // LAYER 1: Billowing haori cloak / jinbaori / dramatic manga battle sash behind warrior
        drawBillowingGarmentBack(pose, pieceType, shoulder, hip, f, h, mainFill, shadeFill, trimA, sashA, ink, strokeMain, strokeFine, alpha)

        // LAYER 2: Back arm & offhand weapon (Queen's 2nd sculpted katana / Pawn's lacquered saya)
        val backElbow = Offset(
            shoulder.x + f * cos(pose.backArmAngle + 0.22f) * h * 0.13f,
            shoulder.y + sin(pose.backArmAngle + 0.22f) * h * 0.13f,
        )
        val backHand = Offset(
            backElbow.x + f * cos(pose.backArmAngle - 0.12f) * h * 0.12f,
            backElbow.y + sin(pose.backArmAngle - 0.12f) * h * 0.12f,
        )
        drawSculptedLimb(shoulder, backElbow, h * 0.046f * bulk, h * 0.038f * bulk, shadeFill, ink, strokeMain)
        drawSculptedLimb(backElbow, backHand, h * 0.038f * bulk, h * 0.028f * bulk, shadeFill, ink, strokeMain)

        if (pieceType == PieceType.QUEEN) {
            drawForgedKatana(backHand, f, pose.offhandWeaponAngle, h * 0.62f, trimA, ink, alpha, h, silhouette = pose.silhouetteOnly)
        } else if (pieceType == PieceType.PAWN) {
            // Lacquered saya scabbard belted cleanly at hip
            val sayaTip = Offset(hip.x - f * h * 0.36f, hip.y + h * 0.11f)
            drawSculptedLimb(Offset(hip.x + f * h * 0.05f, hip.y), sayaTip, h * 0.022f, h * 0.017f, sashA, ink, strokeFine)
            if (!pose.silhouetteOnly) {
                drawCircle(trimA, radius = h * 0.018f, center = Offset(hip.x + f * h * 0.03f, hip.y))
            }
        }

        // LAYER 3: Pleated wide hakama legs + wrapped shin greaves (suneate) + waraji feet
        val backFoot = Offset(pose.root.x - f * h * (0.21f + 0.08f * pose.crouch), pose.root.y)
        val backKnee = Offset((hip.x + backFoot.x) * 0.5f + f * h * 0.04f, (hip.y + backFoot.y) * 0.5f - h * 0.04f)
        drawHakamaLeg(hip, backKnee, backFoot, f, h, bulk, shadeFill, shadeFill, trimA, ink, strokeMain, strokeFine, pose.silhouetteOnly)

        val frontFoot = if (pose.frontKick > 0.05f) {
            Offset(
                hip.x + f * h * (0.22f + 0.38f * pose.frontKick),
                hip.y - h * 0.28f * pose.frontKick + h * 0.30f * (1f - pose.frontKick),
            )
        } else {
            Offset(pose.root.x + f * h * (0.20f + 0.09f * pose.crouch), pose.root.y)
        }
        val frontKnee = Offset((hip.x + frontFoot.x) * 0.5f + f * h * 0.07f, (hip.y + frontFoot.y) * 0.5f - h * 0.05f)
        drawHakamaLeg(hip, frontKnee, frontFoot, f, h, bulk, mainFill, shadeFill, trimA, ink, strokeMain, strokeFine, pose.silhouetteOnly)

        // LAYER 4: Layered armored torso (o-yoroi cuirass / kimono fold / kusazuri waist tassets / obi)
        drawArmoredTorso(pieceType, shoulder, hip, f, h, bulk, mainFill, shadeFill, trimA, sashA, ink, strokeMain, strokeFine, pose.silhouetteOnly)

        // LAYER 5: Sculpted anatomical manga head, jawline, shadowed brow, fierce eyes & class headgear!
        drawMangaHeadAndHelm(headC, f, pieceType, pose, mainFill, shadeFill, trimA, sashA, ink, h, strokeMain, strokeFine, alpha)

        // LAYER 6: Orbiting 12 Juzu prayer beads draped over Bishop's shoulders!
        if (pieceType == PieceType.BISHOP && !pose.silhouetteOnly) {
            for (k in 0 until 8) {
                val frac = k / 7f
                val bx = shoulder.x - f * h * 0.09f + f * h * 0.19f * frac
                val by = shoulder.y + h * 0.03f + sin(frac * PI).toFloat() * h * 0.09f
                drawCircle(Color(0xFF7D5333).copy(alpha = alpha), h * 0.020f, Offset(bx, by))
                drawCircle(ink, h * 0.020f, Offset(bx, by), style = Stroke(strokeFine))
                drawCircle(trimA, h * 0.007f, Offset(bx - h * 0.005f, by - h * 0.005f))
            }
        }

        // LAYER 7: Front sculpted arm + layered sode shoulder pauldron + Forged Piece-Class Weapon!
        val frontElbow = Offset(
            shoulder.x + f * cos(pose.frontArmAngle - 0.18f) * h * 0.145f * bulk,
            shoulder.y + sin(pose.frontArmAngle - 0.18f) * h * 0.145f * bulk,
        )
        val frontHand = Offset(
            frontElbow.x + f * cos(pose.frontArmAngle + 0.12f) * h * 0.135f * bulk,
            frontElbow.y + sin(pose.frontArmAngle + 0.12f) * h * 0.135f * bulk,
        )
        drawSculptedLimb(shoulder, frontElbow, h * 0.052f * bulk, h * 0.040f * bulk, mainFill, ink, strokeMain)
        drawSculptedLimb(frontElbow, frontHand, h * 0.042f * bulk, h * 0.030f * bulk, mainFill, ink, strokeMain)
        // Armored gauntlet cuff (kote)
        if (!pose.silhouetteOnly) {
            drawCircle(trimA, radius = h * 0.026f, center = frontHand)
            drawCircle(ink, radius = h * 0.026f, center = frontHand, style = Stroke(strokeFine))
        }

        // Tiered lamellar sode shoulder shield
        drawSodePauldron(shoulder, f, pieceType, h, bulk, mainFill, shadeFill, trimA, ink, strokeMain, strokeFine, pose.silhouetteOnly)

        // Primary Forged Weapon!
        drawForgedWeapon(
            pieceType = pieceType,
            hand = frontHand,
            facing = f,
            angle = pose.weaponAngle,
            spinBlur = pose.spinBlur,
            trim = trimA,
            sash = sashA,
            ink = ink,
            alpha = alpha,
            h = h,
            silhouette = pose.silhouetteOnly,
        )
    }

    private fun DrawScope.drawBillowingGarmentBack(
        pose: RoninFighterPose,
        type: PieceType,
        shoulder: Offset,
        hip: Offset,
        f: Float,
        h: Float,
        fill: Color,
        shade: Color,
        trim: Color,
        sash: Color,
        ink: Color,
        strokeMain: Float,
        strokeFine: Float,
        alpha: Float,
    ) {
        val wave = sin(pose.sashPhase) * h * 0.075f * pose.cloakBillow
        val wave2 = cos(pose.sashPhase * 1.3f) * h * 0.05f * pose.cloakBillow
        when (type) {
            PieceType.KING, PieceType.QUEEN, PieceType.BISHOP -> {
                val reach = h * when (type) {
                    PieceType.KING -> 0.52f
                    PieceType.QUEEN -> 0.44f
                    else -> 0.36f
                }
                val cloak = Path().apply {
                    moveTo(shoulder.x - f * h * 0.02f, shoulder.y + h * 0.01f)
                    cubicTo(
                        shoulder.x - f * reach * 0.45f, shoulder.y - h * 0.05f + wave,
                        hip.x - f * reach * 0.85f, hip.y + h * 0.02f - wave2,
                        hip.x - f * reach, pose.root.y - h * 0.07f - wave * 0.55f,
                    )
                    quadraticTo(
                        hip.x - f * reach * 0.52f, pose.root.y - h * 0.02f + wave2,
                        hip.x - f * h * 0.06f, pose.root.y - h * 0.14f,
                    )
                    close()
                }
                val cloakColor = when {
                    pose.silhouetteOnly -> INK_SUMI
                    type == PieceType.BISHOP -> shade
                    else -> sash.copy(alpha = 0.94f * alpha)
                }
                drawPath(cloak, cloakColor, style = Fill)
                if (!pose.silhouetteOnly) {
                    // Inner cel-shaded fabric fold line + golden imperial hem
                    val fold = Path().apply {
                        moveTo(shoulder.x - f * h * 0.06f, shoulder.y + h * 0.06f)
                        quadraticTo(hip.x - f * reach * 0.55f, hip.y + wave * 0.5f, hip.x - f * reach * 0.84f, pose.root.y - h * 0.09f)
                    }
                    drawPath(fold, ink.copy(alpha = 0.45f * alpha), style = Stroke(strokeFine, cap = StrokeCap.Round))
                    drawPath(cloak, trim.copy(alpha = 0.72f * alpha), style = Stroke(strokeFine * 1.4f, join = StrokeJoin.Round))
                }
                drawPath(cloak, ink, style = Stroke(strokeMain, join = StrokeJoin.Round))
            }

            else -> {
                // Twin dynamic manga obi sash ribbons snapping in the duel wind!
                for (rIdx in 0..1) {
                    val len = h * (0.40f - rIdx * 0.10f)
                    val wv = if (rIdx == 0) wave else -wave2 * 1.3f
                    val ribbon = Path().apply {
                        moveTo(hip.x - f * h * 0.04f, hip.y + rIdx * h * 0.02f)
                        quadraticTo(
                            hip.x - f * len * 0.55f, hip.y - h * 0.06f + wv,
                            hip.x - f * len, hip.y + h * (0.06f + rIdx * 0.08f) - wv * 0.8f,
                        )
                        lineTo(hip.x - f * len * 0.88f, hip.y + h * (0.11f + rIdx * 0.08f) - wv * 0.7f)
                        quadraticTo(
                            hip.x - f * len * 0.48f, hip.y + h * 0.02f + wv,
                            hip.x - f * h * 0.04f, hip.y + h * (0.04f + rIdx * 0.02f),
                        )
                        close()
                    }
                    drawPath(ribbon, if (pose.silhouetteOnly) INK_SUMI else sash, style = Fill)
                    drawPath(ribbon, ink, style = Stroke(strokeFine, join = StrokeJoin.Round))
                }
            }
        }
        // Suppress unused parameter warning cleanly
        if (fill.alpha < -1f) drawCircle(Color.Transparent, 1f, hip)
    }

    private fun DrawScope.drawSculptedLimb(
        a: Offset,
        b: Offset,
        radiusA: Float,
        radiusB: Float,
        fill: Color,
        ink: Color,
        strokeWidth: Float,
    ) {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len
        val path = Path().apply {
            moveTo(a.x + nx * radiusA, a.y + ny * radiusA)
            lineTo(b.x + nx * radiusB, b.y + ny * radiusB)
            lineTo(b.x - nx * radiusB, b.y - ny * radiusB)
            lineTo(a.x - nx * radiusA, a.y - ny * radiusA)
            close()
        }
        drawPath(path, fill, style = Fill)
        drawPath(path, ink, style = Stroke(strokeWidth, join = StrokeJoin.Round))
    }

    private fun DrawScope.drawHakamaLeg(
        hip: Offset,
        knee: Offset,
        foot: Offset,
        f: Float,
        h: Float,
        bulk: Float,
        fill: Color,
        shade: Color,
        trim: Color,
        ink: Color,
        strokeMain: Float,
        strokeFine: Float,
        silhouette: Boolean,
    ) {
        // Wide pleated samurai hakama thigh flaring boldly to the knee!
        val dx = knee.x - hip.x
        val dy = knee.y - hip.y
        val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len
        val wTop = h * 0.068f * bulk
        val wKnee = h * 0.088f * bulk
        val thigh = Path().apply {
            moveTo(hip.x + nx * wTop, hip.y + ny * wTop)
            lineTo(knee.x + nx * wKnee, knee.y + ny * wKnee)
            lineTo(knee.x - nx * wKnee * 0.9f, knee.y - ny * wKnee * 0.9f)
            lineTo(hip.x - nx * wTop * 0.85f, hip.y - ny * wTop * 0.85f)
            close()
        }
        drawPath(thigh, fill, style = Fill)
        if (!silhouette) {
            // Crisp manga hakama vertical pleat & shadow fold!
            drawLine(shade, Offset(hip.x, hip.y), Offset(knee.x, knee.y), strokeWidth = strokeFine * 1.4f, cap = StrokeCap.Round)
            drawLine(ink.copy(alpha = 0.55f), Offset(hip.x - f * h * 0.01f, hip.y + h * 0.02f), Offset(knee.x - f * h * 0.015f, knee.y), strokeWidth = strokeFine, cap = StrokeCap.Round)
        }
        drawPath(thigh, ink, style = Stroke(strokeMain, join = StrokeJoin.Round))

        // Fitted shin greave (suneate) + armored knee poleyn + waraji boot
        drawSculptedLimb(knee, foot, h * 0.044f * bulk, h * 0.028f * bulk, shade, ink, strokeMain)
        if (!silhouette) {
            drawCircle(trim, radius = h * 0.026f * bulk, center = knee)
            drawCircle(ink, radius = h * 0.026f * bulk, center = knee, style = Stroke(strokeFine))
        }
        // Sculpted foot / tabi sandal silhouette
        val boot = Path().apply {
            moveTo(foot.x - f * h * 0.03f, foot.y - h * 0.022f)
            lineTo(foot.x + f * h * 0.082f, foot.y - h * 0.008f)
            lineTo(foot.x + f * h * 0.072f, foot.y + h * 0.015f)
            lineTo(foot.x - f * h * 0.04f, foot.y + h * 0.015f)
            close()
        }
        drawPath(boot, if (silhouette) INK_SUMI else IRON_DARK, style = Fill)
        drawPath(boot, ink, style = Stroke(strokeFine, join = StrokeJoin.Round))
    }

    private fun DrawScope.drawArmoredTorso(
        type: PieceType,
        shoulder: Offset,
        hip: Offset,
        f: Float,
        h: Float,
        bulk: Float,
        fill: Color,
        shade: Color,
        trim: Color,
        sash: Color,
        ink: Color,
        strokeMain: Float,
        strokeFine: Float,
        silhouette: Boolean,
    ) {
        val sw = h * 0.105f * bulk
        val hw = h * 0.080f * bulk
        val torso = Path().apply {
            moveTo(shoulder.x - sw, shoulder.y - h * 0.01f)
            lineTo(shoulder.x + sw, shoulder.y - h * 0.01f)
            lineTo(hip.x + hw, hip.y + h * 0.03f)
            lineTo(hip.x - hw, hip.y + h * 0.03f)
            close()
        }
        drawPath(torso, fill, style = Fill)

        if (!silhouette) {
            // Hard manga 2-tone cel shadow on the rear half of torso!
            val shadowHalf = Path().apply {
                moveTo(shoulder.x - f * sw * 0.12f, shoulder.y)
                lineTo(shoulder.x - f * sw, shoulder.y)
                lineTo(hip.x - f * hw, hip.y + h * 0.03f)
                lineTo(hip.x - f * hw * 0.12f, hip.y + h * 0.03f)
                close()
            }
            drawPath(shadowHalf, shade, style = Fill)

            // Diagonal kimono collar (eri) + horizontal o-yoroi lamellar lacing plates!
            drawLine(
                trim,
                Offset(shoulder.x - f * sw * 0.45f, shoulder.y + h * 0.01f),
                Offset(hip.x + f * hw * 0.45f, hip.y - h * 0.05f),
                strokeWidth = h * 0.022f,
                cap = StrokeCap.Round,
            )
            val plates = if (type == PieceType.ROOK || type == PieceType.KING) 4 else 2
            for (p in 1..plates) {
                val frac = p.toFloat() / (plates + 1)
                val lx = shoulder.x + (hip.x - shoulder.x) * frac
                val ly = shoulder.y + (hip.y - shoulder.y) * frac
                val pw = sw * (1f - 0.22f * frac)
                drawLine(trim.copy(alpha = 0.72f), Offset(lx - pw * 0.75f, ly), Offset(lx + pw * 0.75f, ly), strokeWidth = strokeFine * 1.2f)
            }
            // Wide knotted silk obi belt
            val obi = Path().apply {
                moveTo(hip.x - hw * 1.08f, hip.y - h * 0.04f)
                lineTo(hip.x + hw * 1.08f, hip.y - h * 0.04f)
                lineTo(hip.x + hw * 1.02f, hip.y + h * 0.025f)
                lineTo(hip.x - hw * 1.02f, hip.y + h * 0.025f)
                close()
            }
            drawPath(obi, sash, style = Fill)
            drawPath(obi, ink, style = Stroke(strokeFine, join = StrokeJoin.Round))

            // Kusazuri flared armored hip tassets (Rook, Knight, King)
            if (type == PieceType.ROOK || type == PieceType.KNIGHT || type == PieceType.KING) {
                for (side in intArrayOf(-1, 1)) {
                    val tasset = Path().apply {
                        moveTo(hip.x + side * hw * 0.2f, hip.y + h * 0.02f)
                        lineTo(hip.x + side * hw * 1.15f, hip.y + h * 0.02f)
                        lineTo(hip.x + side * hw * 1.32f, hip.y + h * 0.13f)
                        lineTo(hip.x + side * hw * 0.15f, hip.y + h * 0.12f)
                        close()
                    }
                    drawPath(tasset, if (side * f < 0) shade else fill, style = Fill)
                    drawPath(tasset, trim, style = Stroke(strokeFine * 1.1f))
                    drawPath(tasset, ink, style = Stroke(strokeFine, join = StrokeJoin.Round))
                }
            }
        }
        drawPath(torso, ink, style = Stroke(strokeMain, join = StrokeJoin.Round))
    }

    private fun DrawScope.drawSodePauldron(
        shoulder: Offset,
        f: Float,
        type: PieceType,
        h: Float,
        bulk: Float,
        fill: Color,
        shade: Color,
        trim: Color,
        ink: Color,
        strokeMain: Float,
        strokeFine: Float,
        silhouette: Boolean,
    ) {
        val w = h * (if (type == PieceType.ROOK) 0.095f else 0.070f) * bulk
        val ht = h * (if (type == PieceType.ROOK) 0.105f else 0.072f) * bulk
        val plate = Path().apply {
            moveTo(shoulder.x - w * 0.8f, shoulder.y - ht * 0.45f)
            lineTo(shoulder.x + w * 0.85f, shoulder.y - ht * 0.35f)
            lineTo(shoulder.x + w * 0.72f, shoulder.y + ht * 0.65f)
            lineTo(shoulder.x - w * 0.92f, shoulder.y + ht * 0.55f)
            close()
        }
        drawPath(plate, if (silhouette) INK_SUMI else fill, style = Fill)
        if (!silhouette) {
            drawLine(shade, Offset(shoulder.x - w * 0.8f, shoulder.y + ht * 0.1f), Offset(shoulder.x + w * 0.72f, shoulder.y + ht * 0.15f), strokeWidth = strokeFine * 1.6f)
            drawLine(trim, Offset(shoulder.x - w * 0.82f, shoulder.y + ht * 0.46f), Offset(shoulder.x + w * 0.70f, shoulder.y + ht * 0.54f), strokeWidth = strokeFine * 1.6f)
        }
        drawPath(plate, ink, style = Stroke(strokeMain * 0.85f, join = StrokeJoin.Round))
        if (f > 999f) drawCircle(Color.Transparent, 1f, shoulder)
    }

    private fun DrawScope.drawMangaHeadAndHelm(
        headC: Offset,
        f: Float,
        type: PieceType,
        pose: RoninFighterPose,
        fill: Color,
        shade: Color,
        trim: Color,
        sash: Color,
        ink: Color,
        h: Float,
        strokeMain: Float,
        strokeFine: Float,
        alpha: Float,
    ) {
        val r = h * 0.086f
        // Sculpted manga head + sharp jawline facing opponent!
        val facePath = Path().apply {
            moveTo(headC.x - f * r * 0.85f, headC.y - r * 0.85f)
            quadraticTo(headC.x + f * r * 0.45f, headC.y - r * 1.05f, headC.x + f * r * 0.92f, headC.y - r * 0.25f)
            lineTo(headC.x + f * r * 0.88f, headC.y + r * 0.48f) // nose / cheek ridge
            lineTo(headC.x + f * r * 0.42f, headC.y + r * 1.05f) // sharp manga chin
            lineTo(headC.x - f * r * 0.58f, headC.y + r * 0.72f) // jaw angle
            quadraticTo(headC.x - f * r * 1.02f, headC.y, headC.x - f * r * 0.85f, headC.y - r * 0.85f)
            close()
        }
        val skinColor = if (pose.silhouetteOnly) INK_SUMI else SKIN_WARM.copy(alpha = alpha)
        drawPath(facePath, skinColor, style = Fill)

        if (!pose.silhouetteOnly) {
            // Dramatic anime brow shadow under helmet / hat brim!
            val browShadow = Path().apply {
                moveTo(headC.x - f * r * 0.88f, headC.y - r * 0.65f)
                lineTo(headC.x + f * r * 0.92f, headC.y - r * 0.35f)
                lineTo(headC.x + f * r * 0.85f, headC.y + r * 0.14f)
                lineTo(headC.x - f * r * 0.78f, headC.y + r * 0.10f)
                close()
            }
            drawPath(browShadow, SKIN_SHADOW.copy(alpha = 0.82f * alpha), style = Fill)

            // Menacing iron Menpo half-face samurai war-mask for Knight & Rook!
            if (type == PieceType.KNIGHT || type == PieceType.ROOK) {
                val mask = Path().apply {
                    moveTo(headC.x - f * r * 0.35f, headC.y + r * 0.12f)
                    lineTo(headC.x + f * r * 0.92f, headC.y + r * 0.16f)
                    lineTo(headC.x + f * r * 0.44f, headC.y + r * 1.05f)
                    lineTo(headC.x - f * r * 0.55f, headC.y + r * 0.70f)
                    close()
                }
                drawPath(mask, IRON_DARK.copy(alpha = alpha), style = Fill)
                drawPath(mask, trim.copy(alpha = 0.85f), style = Stroke(strokeFine))
            }

            // Piercing narrowed manga eye + fierce luminous battle glint!
            val eyeX = headC.x + f * r * 0.42f
            val eyeY = headC.y - r * 0.04f
            val eyePath = Path().apply {
                moveTo(eyeX - f * r * 0.24f, eyeY - r * 0.08f)
                lineTo(eyeX + f * r * 0.28f, eyeY - r * 0.02f)
                lineTo(eyeX + f * r * 0.18f, eyeY + r * 0.12f)
                lineTo(eyeX - f * r * 0.20f, eyeY + r * 0.08f)
                close()
            }
            drawPath(eyePath, Color.White.copy(alpha = alpha), style = Fill)
            val irisColor = when (type) {
                PieceType.BISHOP -> JADE_CHI
                PieceType.KING, PieceType.QUEEN -> GOLD_IMPERIAL
                else -> sash
            }
            drawCircle(irisColor.copy(alpha = alpha), radius = r * 0.085f, center = Offset(eyeX + f * r * 0.08f, eyeY + r * 0.03f))
            // Sharp angled manga eyebrow slash
            drawLine(
                ink,
                Offset(eyeX - f * r * 0.30f, eyeY - r * 0.22f),
                Offset(eyeX + f * r * 0.32f, eyeY - r * 0.10f),
                strokeWidth = strokeFine * 1.45f,
                cap = StrokeCap.Round,
            )
            // Battle-flare gleam on high intensity!
            if (pose.expressionIntensity > 0.5f) {
                drawSteelGlint(Offset(eyeX + f * r * 0.12f, eyeY), r * 0.48f * pose.expressionIntensity, alpha * pose.expressionIntensity, irisColor)
            }
        }
        drawPath(facePath, ink, style = Stroke(strokeMain * 0.88f, join = StrokeJoin.Round))

        // Unmistakable Piece-Class Helmet / Bamboo Kasa / Monk Hood / Diadem / Shogun Crown!
        when (type) {
            PieceType.PAWN -> {
                // Fluttering crimson/jade hachimaki headband tails
                val wave = sin(pose.sashPhase * 1.4f) * h * 0.035f
                val band = Path().apply {
                    moveTo(headC.x - f * r * 0.72f, headC.y - r * 0.18f)
                    quadraticTo(headC.x - f * r * 1.85f, headC.y - r * 0.35f + wave, headC.x - f * r * 2.75f, headC.y + r * 0.18f - wave)
                }
                drawPath(band, sash, style = Stroke(h * 0.024f, cap = StrokeCap.Round))
                if (!pose.hatDetached) {
                    // Iconic wide woven conical Ronin bamboo kasa hat casting dramatic shadow!
                    val hat = Path().apply {
                        moveTo(headC.x - r * 2.55f, headC.y - r * 0.14f)
                        quadraticTo(headC.x, headC.y - r * 1.85f, headC.x + r * 2.55f, headC.y - r * 0.14f)
                        quadraticTo(headC.x, headC.y - r * 0.56f, headC.x - r * 2.55f, headC.y - r * 0.14f)
                        close()
                    }
                    drawPath(hat, if (pose.silhouetteOnly) INK_SUMI else trim, style = Fill)
                    if (!pose.silhouetteOnly) {
                        // Woven radial bamboo rib lines!
                        for (rib in -3..3) {
                            drawLine(
                                ink.copy(alpha = 0.42f * alpha),
                                Offset(headC.x, headC.y - r * 1.28f),
                                Offset(headC.x + rib * r * 0.72f, headC.y - r * 0.28f),
                                strokeWidth = strokeFine * 0.85f,
                            )
                        }
                    }
                    drawPath(hat, ink, style = Stroke(strokeMain, join = StrokeJoin.Round))
                }
            }

            PieceType.KNIGHT -> {
                // Samurai Kabuto dome + articulated shikoro neck guard + sweeping golden kuwagata antlers + crimson plume!
                val dome = Path().apply {
                    moveTo(headC.x - f * r * 1.25f, headC.y - r * 0.05f)
                    quadraticTo(headC.x - f * r * 1.15f, headC.y - r * 1.25f, headC.x + f * r * 0.15f, headC.y - r * 1.15f)
                    quadraticTo(headC.x + f * r * 1.15f, headC.y - r * 1.0f, headC.x + f * r * 1.18f, headC.y - r * 0.22f)
                    lineTo(headC.x - f * r * 0.55f, headC.y - r * 0.18f)
                    lineTo(headC.x - f * r * 1.38f, headC.y + r * 0.52f) // shikoro neck plate
                    close()
                }
                drawPath(dome, fill, style = Fill)
                drawPath(dome, ink, style = Stroke(strokeMain, join = StrokeJoin.Round))
                // Sweeping golden crescent kuwagata war-horns!
                val hFront = Path().apply {
                    moveTo(headC.x + f * r * 0.55f, headC.y - r * 0.78f)
                    cubicTo(headC.x + f * r * 1.65f, headC.y - r * 1.75f, headC.x + f * r * 1.40f, headC.y - r * 2.55f, headC.x + f * r * 0.65f, headC.y - r * 2.75f)
                    cubicTo(headC.x + f * r * 1.05f, headC.y - r * 2.15f, headC.x + f * r * 1.05f, headC.y - r * 1.55f, headC.x + f * r * 0.28f, headC.y - r * 0.85f)
                    close()
                }
                drawPath(hFront, trim, style = Fill)
                drawPath(hFront, ink, style = Stroke(strokeFine, join = StrokeJoin.Round))
                // Streaming crimson horsehair kabuto plume!
                val wave = sin(pose.sashPhase * 1.3f) * r * 0.45f
                val plume = Path().apply {
                    moveTo(headC.x - f * r * 0.15f, headC.y - r * 1.05f)
                    cubicTo(headC.x - f * r * 1.6f, headC.y - r * 2.1f + wave, headC.x - f * r * 2.6f, headC.y - r * 0.8f - wave, headC.x - f * r * 2.95f, headC.y + r * 0.35f + wave)
                }
                drawPath(plume, sash, style = Stroke(h * 0.042f, cap = StrokeCap.Round))
            }

            PieceType.BISHOP -> {
                // Iconic layered Sohei warrior-monk head-cowl (hachimaki + draped white/obsidian linen hood)!
                val hood = Path().apply {
                    moveTo(headC.x + f * r * 0.98f, headC.y - r * 0.35f)
                    quadraticTo(headC.x + f * r * 0.65f, headC.y - r * 1.48f, headC.x - f * r * 0.65f, headC.y - r * 1.32f)
                    cubicTo(headC.x - f * r * 1.65f, headC.y - r * 0.92f, headC.x - f * r * 1.78f, headC.y + r * 0.55f, headC.x - f * r * 1.25f, headC.y + r * 1.18f)
                    lineTo(headC.x - f * r * 0.38f, headC.y + r * 0.82f)
                    quadraticTo(headC.x - f * r * 0.58f, headC.y - r * 0.22f, headC.x + f * r * 0.98f, headC.y - r * 0.35f)
                    close()
                }
                drawPath(hood, fill, style = Fill)
                if (!pose.silhouetteOnly) {
                    drawLine(trim, Offset(headC.x - f * r * 0.85f, headC.y - r * 0.58f), Offset(headC.x + f * r * 0.88f, headC.y - r * 0.42f), strokeWidth = h * 0.020f)
                }
                drawPath(hood, ink, style = Stroke(strokeMain, join = StrokeJoin.Round))
            }

            PieceType.ROOK -> {
                // Heavy riveted fortress kabuto with unmistakable 3-merlon castle battlement crest!
                val helm = Path().apply {
                    moveTo(headC.x - f * r * 1.28f, headC.y + r * 0.15f)
                    lineTo(headC.x - f * r * 1.15f, headC.y - r * 1.10f)
                    lineTo(headC.x + f * r * 1.10f, headC.y - r * 1.05f)
                    lineTo(headC.x + f * r * 1.18f, headC.y - r * 0.20f)
                    lineTo(headC.x - f * r * 0.55f, headC.y - r * 0.15f)
                    lineTo(headC.x - f * r * 1.38f, headC.y + r * 0.65f)
                    close()
                }
                drawPath(helm, fill, style = Fill)
                drawPath(helm, ink, style = Stroke(strokeMain, join = StrokeJoin.Round))
                val crest = Path().apply {
                    val yBase = headC.y - r * 1.02f
                    val yTop = headC.y - r * 2.15f
                    val yMid = headC.y - r * 1.56f
                    moveTo(headC.x - r * 1.05f, yBase)
                    lineTo(headC.x - r * 1.05f, yTop)
                    lineTo(headC.x - r * 0.42f, yTop)
                    lineTo(headC.x - r * 0.42f, yMid)
                    lineTo(headC.x + r * 0.42f, yMid)
                    lineTo(headC.x + r * 0.42f, yTop)
                    lineTo(headC.x + r * 1.05f, yTop)
                    lineTo(headC.x + r * 1.05f, yBase)
                    close()
                }
                drawPath(crest, trim, style = Fill)
                drawPath(crest, ink, style = Stroke(strokeFine, join = StrokeJoin.Round))
            }

            PieceType.QUEEN -> {
                // Flowing wind-whipped Empress hair + ornate 3-spire gilded imperial diadem!
                val wave = sin(pose.sashPhase * 1.5f) * r * 0.55f
                val hair = Path().apply {
                    moveTo(headC.x + f * r * 0.68f, headC.y - r * 0.68f)
                    quadraticTo(headC.x - f * r * 0.55f, headC.y - r * 1.40f, headC.x - f * r * 1.35f, headC.y - r * 0.55f)
                    cubicTo(headC.x - f * r * 2.35f, headC.y + r * 0.15f + wave, headC.x - f * r * 2.85f, headC.y + r * 1.25f - wave, headC.x - f * r * 2.25f, headC.y + r * 1.95f)
                    quadraticTo(headC.x - f * r * 1.25f, headC.y + r * 1.05f, headC.x - f * r * 0.55f, headC.y + r * 0.45f)
                    close()
                }
                drawPath(hair, if (pose.silhouetteOnly) INK_SUMI else Color(0xFF181C22).copy(alpha = alpha), style = Fill)
                drawPath(hair, ink, style = Stroke(strokeFine, join = StrokeJoin.Round))
                val diadem = Path().apply {
                    moveTo(headC.x - r * 0.92f, headC.y - r * 0.68f)
                    lineTo(headC.x - r * 0.98f, headC.y - r * 1.82f)
                    lineTo(headC.x - r * 0.30f, headC.y - r * 1.15f)
                    lineTo(headC.x, headC.y - r * 2.25f)
                    lineTo(headC.x + r * 0.30f, headC.y - r * 1.15f)
                    lineTo(headC.x + r * 0.98f, headC.y - r * 1.82f)
                    lineTo(headC.x + r * 0.92f, headC.y - r * 0.68f)
                    close()
                }
                drawPath(diadem, trim, style = Fill)
                drawPath(diadem, ink, style = Stroke(strokeFine, join = StrokeJoin.Round))
            }

            PieceType.KING -> {
                // Towering Imperial Shogun kabuto with radiant golden solar disc & twin majestic antlers!
                val helm = Path().apply {
                    moveTo(headC.x - f * r * 1.30f, headC.y + r * 0.08f)
                    quadraticTo(headC.x - f * r * 1.25f, headC.y - r * 1.32f, headC.x + f * r * 0.15f, headC.y - r * 1.22f)
                    quadraticTo(headC.x + f * r * 1.22f, headC.y - r * 1.08f, headC.x + f * r * 1.25f, headC.y - r * 0.22f)
                    lineTo(headC.x - f * r * 0.55f, headC.y - r * 0.18f)
                    lineTo(headC.x - f * r * 1.45f, headC.y + r * 0.65f)
                    close()
                }
                drawPath(helm, fill, style = Fill)
                drawPath(helm, ink, style = Stroke(strokeMain, join = StrokeJoin.Round))
                // Twin sweeping golden solar antlers + central rising sun medallion!
                val crest = Path().apply {
                    moveTo(headC.x - r * 0.95f, headC.y - r * 0.90f)
                    lineTo(headC.x - r * 1.65f, headC.y - r * 2.45f)
                    lineTo(headC.x - r * 0.45f, headC.y - r * 1.55f)
                    lineTo(headC.x, headC.y - r * 2.72f)
                    lineTo(headC.x + r * 0.45f, headC.y - r * 1.55f)
                    lineTo(headC.x + r * 1.65f, headC.y - r * 2.45f)
                    lineTo(headC.x + r * 0.95f, headC.y - r * 0.90f)
                    close()
                }
                drawPath(crest, trim, style = Fill)
                drawPath(crest, ink, style = Stroke(strokeFine, join = StrokeJoin.Round))
                if (!pose.silhouetteOnly) {
                    drawCircle(CRIMSON_SILK.copy(alpha = alpha), radius = r * 0.34f, center = Offset(headC.x, headC.y - r * 1.36f))
                    drawCircle(trim, radius = r * 0.34f, center = Offset(headC.x, headC.y - r * 1.36f), style = Stroke(strokeFine))
                }
            }
        }
        if (shade.alpha < -1f) drawCircle(Color.Transparent, 1f, headC)
    }

    // =========================================================================
    // 2. FORGED MANGA WEAPONRY (Closed Steel Polygons, Hamon Waves & Guards)
    // =========================================================================

    private fun DrawScope.drawForgedWeapon(
        pieceType: PieceType,
        hand: Offset,
        facing: Float,
        angle: Float,
        spinBlur: Float,
        trim: Color,
        sash: Color,
        ink: Color,
        alpha: Float,
        h: Float,
        silhouette: Boolean,
    ) {
        val strokeFine = (h * 0.008f).coerceAtLeast(1.3f)
        when (pieceType) {
            PieceType.PAWN -> drawForgedKatana(hand, facing, angle, h * 0.60f, trim, ink, alpha, h, silhouette = silhouette)
            PieceType.QUEEN -> drawForgedKatana(hand, facing, angle, h * 0.66f, trim, ink, alpha, h, silhouette = silhouette)
            PieceType.KING -> drawForgedKatana(hand, facing, angle, h * 0.96f, trim, ink, alpha, h, isOdachi = true, silhouette = silhouette)

            PieceType.KNIGHT -> {
                // Towering samurai Naginata war-glaive with long dark lacquer pole, gold habaki & curved wide blade!
                val dirX = facing * cos(angle)
                val dirY = sin(angle)
                val nx = -dirY
                val ny = dirX
                val butt = Offset(hand.x - dirX * h * 0.28f, hand.y - dirY * h * 0.28f)
                val collar = Offset(hand.x + dirX * h * 0.60f, hand.y + dirY * h * 0.60f)
                val tip = Offset(collar.x + dirX * h * 0.34f, collar.y + dirY * h * 0.34f)

                drawSculptedLimb(butt, collar, h * 0.017f, h * 0.019f, if (silhouette) INK_SUMI else IRON_DARK.copy(alpha = alpha), ink, strokeFine)
                // Wide curved naginata glaive blade polygon!
                val blade = Path().apply {
                    val mid = Offset((collar.x + tip.x) * 0.5f + nx * h * 0.025f, (collar.y + tip.y) * 0.5f + ny * h * 0.025f)
                    moveTo(collar.x + nx * h * 0.016f, collar.y + ny * h * 0.016f)
                    quadraticTo(mid.x + nx * h * 0.036f, mid.y + ny * h * 0.036f, tip.x, tip.y)
                    quadraticTo(mid.x - nx * h * 0.016f, mid.y - ny * h * 0.016f, collar.x - nx * h * 0.016f, collar.y - ny * h * 0.016f)
                    close()
                }
                drawPath(blade, if (silhouette) INK_SUMI else STEEL_BRIGHT.copy(alpha = alpha), style = Fill)
                if (!silhouette) {
                    drawLine(STEEL_SHADE.copy(alpha = 0.65f * alpha), collar, tip, strokeWidth = strokeFine)
                    drawCircle(trim, h * 0.026f, collar)
                    // Streaming crimson battle tassel beneath the collar!
                    val tassel = Path().apply {
                        moveTo(collar.x, collar.y)
                        quadraticTo(collar.x - facing * h * 0.08f, collar.y + h * 0.09f, collar.x - facing * h * 0.03f, collar.y + h * 0.19f)
                    }
                    drawPath(tassel, sash, style = Stroke(h * 0.032f, cap = StrokeCap.Round))
                }
                drawPath(blade, ink, style = Stroke(strokeFine * 1.15f, join = StrokeJoin.Round))

                if (spinBlur > 0.05f && !silhouette) {
                    drawCircle(STEEL_EDGE.copy(alpha = 0.45f * spinBlur * alpha), h * 0.56f, hand, style = Stroke(h * 0.042f * spinBlur))
                    drawCircle(sash.copy(alpha = 0.35f * spinBlur * alpha), h * 0.44f, hand, style = Stroke(h * 0.022f * spinBlur))
                }
            }

            PieceType.BISHOP -> {
                // Twin-ended iron-shod jade & gold Bo-Staff with radiant emerald chi tips!
                val dirX = facing * cos(angle)
                val dirY = sin(angle)
                val half = h * 0.54f
                val endA = Offset(hand.x - dirX * half, hand.y - dirY * half)
                val endB = Offset(hand.x + dirX * half, hand.y + dirY * half)
                drawSculptedLimb(endA, endB, h * 0.018f, h * 0.018f, if (silhouette) INK_SUMI else JADE_SILK.copy(alpha = alpha), ink, strokeFine)
                if (!silhouette) {
                    // Gold lotus ferrule caps on both ends
                    for (end in listOf(endA, endB)) {
                        drawCircle(trim, h * 0.030f, end)
                        drawCircle(ink, h * 0.030f, end, style = Stroke(strokeFine))
                    }
                    if (spinBlur > 0.05f) {
                        drawCircle(JADE_CHI.copy(alpha = 0.52f * spinBlur * alpha), half * 0.96f, hand, style = Stroke(h * 0.050f * spinBlur))
                    }
                }
            }

            PieceType.ROOK -> {
                // Colossal polygonal tapered iron Tetsubo war-club bristling with gleaming golden spikes!
                val dirX = facing * cos(angle)
                val dirY = sin(angle)
                val nx = -dirY
                val ny = dirX
                val handleEnd = Offset(hand.x + dirX * h * 0.20f, hand.y + dirY * h * 0.20f)
                val clubEnd = Offset(hand.x + dirX * h * 0.72f, hand.y + dirY * h * 0.72f)
                drawSculptedLimb(hand, handleEnd, h * 0.018f, h * 0.020f, trim, ink, strokeFine)
                drawSculptedLimb(handleEnd, clubEnd, h * 0.028f, h * 0.058f, if (silhouette) INK_SUMI else IRON_DARK.copy(alpha = alpha), ink, strokeFine * 1.25f)
                if (!silhouette) {
                    // Faceted golden iron studs along both edges of the war-club!
                    for (i in 1..4) {
                        val frac = i / 4.6f
                        val cx = handleEnd.x + (clubEnd.x - handleEnd.x) * frac
                        val cy = handleEnd.y + (clubEnd.y - handleEnd.y) * frac
                        val w = h * (0.028f + 0.028f * frac)
                        drawCircle(trim, h * 0.019f, Offset(cx + nx * w, cy + ny * w))
                        drawCircle(trim, h * 0.019f, Offset(cx - nx * w, cy - ny * w))
                        drawCircle(STEEL_EDGE.copy(alpha = 0.7f * alpha), h * 0.012f, Offset(cx, cy))
                    }
                }
            }
        }
    }

    private fun DrawScope.drawForgedKatana(
        hand: Offset,
        facing: Float,
        angle: Float,
        length: Float,
        trim: Color,
        ink: Color,
        alpha: Float,
        h: Float,
        isOdachi: Boolean = false,
        silhouette: Boolean = false,
    ) {
        val dirX = facing * cos(angle)
        val dirY = sin(angle)
        val nx = -dirY
        val ny = dirX
        val hiltBack = Offset(hand.x - dirX * h * (if (isOdachi) 0.22f else 0.14f), hand.y - dirY * h * (if (isOdachi) 0.22f else 0.14f))
        val tip = Offset(hand.x + dirX * length, hand.y + dirY * length)
        val curveBow = length * 0.095f
        val midSpine = Offset((hand.x + tip.x) * 0.5f + nx * curveBow, (hand.y + tip.y) * 0.5f + ny * curveBow)
        val halfW = h * (if (isOdachi) 0.026f else 0.018f)
        val strokeFine = (h * 0.008f).coerceAtLeast(1.3f)

        // Diamond-wrapped tsuka hilt
        drawSculptedLimb(hiltBack, hand, h * 0.015f, h * 0.017f, if (silhouette) INK_SUMI else IRON_DARK.copy(alpha = alpha), ink, strokeFine)

        // Closed sculpted curved steel blade polygon (sharp kissaki tip!)
        val blade = Path().apply {
            moveTo(hand.x + nx * halfW, hand.y + ny * halfW)
            quadraticTo(midSpine.x + nx * halfW * 1.1f, midSpine.y + ny * halfW * 1.1f, tip.x, tip.y)
            quadraticTo(midSpine.x - nx * halfW * 0.85f, midSpine.y - ny * halfW * 0.85f, hand.x - nx * halfW * 0.9f, hand.y - ny * halfW * 0.9f)
            close()
        }
        drawPath(blade, if (silhouette) INK_SUMI else STEEL_BRIGHT.copy(alpha = alpha), style = Fill)
        if (!silhouette) {
            // Subtle darker mune back-edge + gleaming golden fuller on Odachi!
            val ridge = Path().apply {
                moveTo(hand.x, hand.y)
                quadraticTo(midSpine.x, midSpine.y, tip.x, tip.y)
            }
            drawPath(ridge, (if (isOdachi) trim else STEEL_SHADE).copy(alpha = 0.62f * alpha), style = Stroke(strokeFine * 0.9f))
        }
        drawPath(blade, ink, style = Stroke(strokeFine * 1.1f, join = StrokeJoin.Round))

        // Ornate tsuba handguard disc perpendicular to blade
        val guardW = h * (if (isOdachi) 0.044f else 0.032f)
        drawLine(ink, Offset(hand.x - nx * guardW, hand.y - ny * guardW), Offset(hand.x + nx * guardW, hand.y + ny * guardW), strokeWidth = h * 0.024f, cap = StrokeCap.Round)
        drawLine(trim, Offset(hand.x - nx * guardW * 0.85f, hand.y - ny * guardW * 0.85f), Offset(hand.x + nx * guardW * 0.85f, hand.y + ny * guardW * 0.85f), strokeWidth = h * 0.014f, cap = StrokeCap.Round)
    }

    // =========================================================================
    // 3. SIGNATURE SUMI-E SPIRIT PROJECTIONS (Phantom Warhorse, Ink Dragon, Chi Mandala!)
    // =========================================================================

    /**
     * Towering *sumi-e* ink-wash **Phantom Warhorse Spirit** rearing behind an attacking **Knight**!
     */
    fun DrawScope.drawSumiPhantomWarhorse(
        origin: Offset,
        facing: Float,
        scale: Float,
        accent: Color,
        alpha: Float,
        phase: Float,
    ) {
        if (alpha <= 0.03f) return
        val f = facing
        val s = scale
        val inkFill = INK_SUMI.copy(alpha = 0.24f * alpha)
        val inkEdge = INK_SUMI.copy(alpha = 0.72f * alpha)
        val wave = sin(phase * 3f) * s * 0.04f

        val horse = Path().apply {
            // Sweeping arched stallion neck, noble horse muzzle, flying mane & rearing forelegs!
            moveTo(origin.x - f * s * 0.62f, origin.y + s * 0.10f)
            cubicTo(
                origin.x - f * s * 0.45f, origin.y - s * 0.48f + wave,
                origin.x - f * s * 0.08f, origin.y - s * 0.82f,
                origin.x + f * s * 0.24f, origin.y - s * 0.76f,
            )
            // Pointed warhorse ears + dramatic angled snout!
            lineTo(origin.x + f * s * 0.34f, origin.y - s * 0.94f)
            lineTo(origin.x + f * s * 0.40f, origin.y - s * 0.72f)
            lineTo(origin.x + f * s * 0.68f, origin.y - s * 0.44f) // muzzle tip
            lineTo(origin.x + f * s * 0.52f, origin.y - s * 0.34f) // jaw
            lineTo(origin.x + f * s * 0.32f, origin.y - s * 0.44f)
            // Powerful chest & rearing front hoof strike!
            cubicTo(
                origin.x + f * s * 0.46f, origin.y - s * 0.16f,
                origin.x + f * s * 0.58f, origin.y + s * 0.04f,
                origin.x + f * s * 0.28f, origin.y + s * 0.14f,
            )
            quadraticTo(origin.x - f * s * 0.18f, origin.y + s * 0.08f, origin.x - f * s * 0.62f, origin.y + s * 0.10f)
            close()
        }
        drawPath(horse, inkFill, style = Fill)
        drawPath(horse, inkEdge, style = Stroke(width = s * 0.022f, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Flaming crimson/gold warhorse eye + wind-whipped sumi mane brush strokes!
        drawCircle(accent.copy(alpha = 0.92f * alpha), radius = s * 0.028f, center = Offset(origin.x + f * s * 0.38f, origin.y - s * 0.60f))
        for (i in 0 until 4) {
            val my = origin.y - s * (0.64f - i * 0.12f)
            val mx = origin.x + f * s * (0.14f - i * 0.12f)
            val mane = Path().apply {
                moveTo(mx, my)
                quadraticTo(mx - f * s * 0.26f, my - s * 0.08f + wave, mx - f * s * 0.48f, my + s * 0.06f - wave)
            }
            drawPath(mane, accent.copy(alpha = (0.58f - i * 0.09f) * alpha), style = Stroke(width = s * (0.028f - i * 0.004f), cap = StrokeCap.Round))
        }
    }

    /**
     * Coiling **Golden *Sumi-e* Ink Dragon** roaring along the Shogun **King's** *Odachi* cleave!
     */
    fun DrawScope.drawSumiGoldenDragon(
        start: Offset,
        end: Offset,
        amplitude: Float,
        accent: Color,
        alpha: Float,
        phase: Float,
    ) {
        if (alpha <= 0.03f) return
        val dx = end.x - start.x
        val dy = end.y - start.y
        val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len
        val segs = 18

        // Serpentine calligraphic dragon body ribbon!
        val body = Path()
        for (i in 0..segs) {
            val u = i.toFloat() / segs
            val env = sin(u * PI).toFloat()
            val wave = sin(u * PI * 2.5 - phase * 6.0).toFloat() * amplitude * (0.35f + 0.65f * env)
            val px = start.x + dx * u + nx * wave
            val py = start.y + dy * u + ny * wave
            if (i == 0) body.moveTo(px, py) else body.lineTo(px, py)
        }
        drawPath(body, INK_SUMI.copy(alpha = 0.78f * alpha), style = Stroke(width = amplitude * 0.62f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(body, accent.copy(alpha = 0.90f * alpha), style = Stroke(width = amplitude * 0.34f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(body, GOLD_LIGHT.copy(alpha = 0.92f * alpha), style = Stroke(width = amplitude * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Roaring Dragon head + antlers & blazing eyes right at the tip of the cleave!
        val head = Path().apply {
            val s = amplitude * 0.62f
            val ux = dx / len
            val uy = dy / len
            moveTo(end.x + ux * s * 0.95f, end.y + uy * s * 0.95f)
            lineTo(end.x - ux * s * 0.35f + nx * s * 0.65f, end.y - uy * s * 0.35f + ny * s * 0.65f)
            lineTo(end.x - ux * s * 0.75f, end.y - uy * s * 0.75f)
            lineTo(end.x - ux * s * 0.25f - nx * s * 0.58f, end.y - uy * s * 0.25f - ny * s * 0.58f)
            close()
        }
        drawPath(head, accent.copy(alpha = 0.95f * alpha), style = Fill)
        drawPath(head, INK_SUMI.copy(alpha = 0.90f * alpha), style = Stroke(width = amplitude * 0.08f, join = StrokeJoin.Round))
        drawCircle(STEEL_BRIGHT.copy(alpha = alpha), radius = amplitude * 0.11f, center = Offset(end.x + nx * amplitude * 0.14f, end.y + ny * amplitude * 0.14f))
    }

    /**
     * Sacred orbiting **12-Bead *Juzu* Emerald Chi Mandala Shield** for the **Sohei Bishop**!
     */
    fun DrawScope.drawChiMandalaShield(
        center: Offset,
        radius: Float,
        phase: Float,
        crackProgress: Float, // 0 = intact glowing ward, >0 = glowing jagged fissures before shatter!
        alpha: Float,
    ) {
        if (alpha <= 0.02f || radius <= 2f) return
        drawCircle(
            brush = Brush.radialGradient(
                listOf(JADE_CHI.copy(alpha = 0.28f * alpha), JADE_CHI.copy(alpha = 0.10f * alpha), Color.Transparent),
                center = center,
                radius = radius * 1.15f,
            ),
            radius = radius * 1.15f,
            center = center,
        )
        drawCircle(JADE_CHI.copy(alpha = 0.90f * alpha), radius, center, style = Stroke(width = radius * 0.075f))
        drawCircle(GOLD_IMPERIAL.copy(alpha = 0.78f * alpha), radius * 0.78f, center, style = Stroke(width = radius * 0.036f))

        // Rotating 8-point sacred mandala star + 12 orbiting wooden prayer beads!
        for (sq in 0..1) {
            val rot = phase * (if (sq == 0) 0.55f else -0.45f) + sq * (PI.toFloat() / 4f)
            val poly = Path().apply {
                for (k in 0 until 4) {
                    val a = rot + k * (PI.toFloat() / 2f)
                    val px = center.x + cos(a) * radius * 0.78f
                    val py = center.y + sin(a) * radius * 0.78f
                    if (k == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(poly, (if (sq == 0) JADE_CHI else GOLD_LIGHT).copy(alpha = 0.65f * alpha), style = Stroke(width = radius * 0.030f))
        }
        for (k in 0 until 12) {
            val a = (k * 30.0 * PI / 180.0) + phase * 0.75
            val bx = center.x + cos(a).toFloat() * radius * 1.02f
            val by = center.y + sin(a).toFloat() * radius * 1.02f
            drawCircle(Color(0xFF8C5D38).copy(alpha = alpha), radius * 0.078f, Offset(bx, by))
            drawCircle(INK_SUMI.copy(alpha = alpha), radius * 0.078f, Offset(bx, by), style = Stroke(radius * 0.022f))
        }

        // Branching incandescent lightning cracks right as the attacker overwhelms the ward!
        if (crackProgress > 0.02f) {
            val c = crackProgress.coerceIn(0f, 1f)
            for (k in 0 until 6) {
                val a = k * 60.0 * PI / 180.0 + 0.3
                val r1 = radius * 0.45f * c
                val r2 = radius * 0.98f * c
                val crack = Path().apply {
                    moveTo(center.x, center.y)
                    lineTo(center.x + cos(a + 0.16).toFloat() * r1, center.y + sin(a + 0.16).toFloat() * r1)
                    lineTo(center.x + cos(a - 0.10).toFloat() * r2, center.y + sin(a - 0.10).toFloat() * r2)
                }
                drawPath(crack, STEEL_BRIGHT.copy(alpha = 0.95f * alpha), style = Stroke(width = radius * 0.042f, cap = StrokeCap.Round))
            }
        }
    }

    // =========================================================================
    // 4. MANGA PANEL CINEMATOGRAPHY (Speed Lines, Screentone, Brushwork, Sparks)
    // =========================================================================

    /**
     * Authentic radial manga *shūchūsen* (集中線) action focus lines converging on [focalPoint]!
     */
    fun DrawScope.drawMangaSpeedLines(
        focalPoint: Offset,
        panelLeft: Float,
        panelTop: Float,
        panelWidth: Float,
        panelHeight: Float,
        lineCount: Int,
        innerClearRadius: Float,
        color: Color,
        alpha: Float,
        seed: Int = 73,
    ) {
        if (alpha <= 0.02f) return
        val maxDist = hypot(panelWidth.toDouble(), panelHeight.toDouble()).toFloat()
        for (i in 0 until lineCount) {
            val h = ((i * 2654435761L + seed * 131L) ushr 16).toInt() and 0xFFFF
            val angle = (i.toDouble() / lineCount) * 2.0 * PI + ((h % 100) / 100.0 - 0.5) * 0.06
            val innerR = innerClearRadius * (0.78f + ((h ushr 4) % 45) / 100f)
            val sx = focalPoint.x + cos(angle).toFloat() * innerR
            val sy = focalPoint.y + sin(angle).toFloat() * innerR
            val ex = focalPoint.x + cos(angle).toFloat() * maxDist
            val ey = focalPoint.y + sin(angle).toFloat() * maxDist
            val strokeW = (panelHeight * (0.0045f + ((h ushr 8) % 10) * 0.0011f)).coerceAtLeast(1.2f)
            drawLine(
                color = color.copy(alpha = alpha * (0.45f + ((h ushr 2) % 55) / 100f)),
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
        }
        if (panelLeft < -99999f || panelTop < -99999f) drawCircle(Color.Transparent, 1f, focalPoint)
    }

    /**
     * Subtle classic manga Ben-Day halftone screentone dots framing top & bottom of the clash panel!
     */
    fun DrawScope.drawMangaScreentoneEdge(
        left: Float,
        top: Float,
        width: Float,
        bandHeight: Float,
        fromTop: Boolean,
        color: Color,
        alpha: Float,
    ) {
        if (alpha <= 0.02f) return
        val step = (bandHeight * 0.24f).coerceAtLeast(9f)
        val rows = 4
        for (r in 0 until rows) {
            val frac = r.toFloat() / rows
            val y = if (fromTop) top + (r + 0.6f) * step else top + bandHeight - (r + 0.6f) * step
            val dotR = step * (0.24f * (1f - frac * 0.72f))
            val xOff = if (r % 2 == 1) step * 0.5f else 0f
            var x = left + xOff + step * 0.5f
            while (x < left + width) {
                drawCircle(color.copy(alpha = alpha * (1f - frac * 0.65f)), dotR, Offset(x, y))
                x += step
            }
        }
    }

    /**
     * Layered tapered *ukiyo-e* calligraphic brush slash ribbon + ink-splatter droplets!
     */
    fun DrawScope.drawCurvedBladeRibbon(
        pivot: Offset,
        radius: Float,
        startAngle: Float,
        sweepAngle: Float,
        color: Color,
        coreColor: Color,
        alpha: Float,
        maxWidth: Float,
        addInkSplatters: Boolean = true,
    ) {
        if (alpha <= 0.03f || abs(sweepAngle) < 0.05f) return
        val steps = 20
        for (i in 0 until steps) {
            val u0 = i.toFloat() / steps
            val u1 = (i + 1).toFloat() / steps
            val a0 = startAngle + sweepAngle * u0
            val a1 = startAngle + sweepAngle * u1
            val p0 = Offset(pivot.x + cos(a0) * radius, pivot.y + sin(a0) * radius)
            val p1 = Offset(pivot.x + cos(a1) * radius, pivot.y + sin(a1) * radius)
            val taper = u1 * u1
            // Outer bold sumi calligraphic ink edge
            drawLine(INK_SUMI.copy(alpha = alpha * 0.62f * taper), p0, p1, strokeWidth = maxWidth * 1.18f * taper, cap = StrokeCap.Round)
            // Elemental pigment wash
            drawLine(color.copy(alpha = alpha * 0.84f * taper), p0, p1, strokeWidth = maxWidth * 0.90f * taper, cap = StrokeCap.Round)
            // Razor incandescent white blade core
            drawLine(coreColor.copy(alpha = alpha * 0.98f * taper), p0, p1, strokeWidth = maxWidth * 0.36f * taper, cap = StrokeCap.Round)
        }
        if (addInkSplatters) {
            for (k in 0 until 7) {
                val frac = 0.45f + k * 0.08f
                val a = startAngle + sweepAngle * frac
                val spread = radius * (1.06f + (k % 3) * 0.09f)
                val sx = pivot.x + cos(a) * spread
                val sy = pivot.y + sin(a) * spread
                drawCircle(INK_SUMI.copy(alpha = alpha * 0.72f), maxWidth * (0.14f + (k % 2) * 0.08f), Offset(sx, sy))
            }
        }
    }

    fun DrawScope.drawBallisticSparks(
        origin: Offset,
        t: Float,
        count: Int,
        scale: Float,
        seed: Int,
        accentTint: Color = SPARK_AMBER,
    ) {
        val fade = (1f - t).coerceIn(0f, 1f)
        if (fade <= 0.03f) return
        val g = scale * 1.8f
        for (i in 0 until count) {
            val h = ((i * 2654435761L + seed * 97L) ushr 16).toInt() and 0xFFFF
            val angle = (h % 360) * PI / 180.0
            val speed = scale * (0.55f + ((h ushr 4) % 100) / 100f * 1.25f)
            val vx = cos(angle).toFloat() * speed
            val vy = sin(angle).toFloat() * speed - scale * 0.35f

            val x = origin.x + vx * t
            val y = origin.y + vy * t + 0.5f * g * t * t
            val prevT = (t - 0.07f).coerceAtLeast(0f)
            val tx = origin.x + vx * prevT
            val ty = origin.y + vy * prevT + 0.5f * g * prevT * prevT

            val col = if (t < 0.36f) SPARK_HOT else accentTint
            drawLine(
                color = col.copy(alpha = fade * 0.96f),
                start = Offset(tx, ty),
                end = Offset(x, y),
                strokeWidth = (scale * (0.024f * fade + 0.008f)).coerceAtLeast(1.8f),
                cap = StrokeCap.Round,
            )
        }
    }

    fun DrawScope.drawGroundFractureAndDebris(
        origin: Offset,
        t: Float,
        scale: Float,
    ) {
        val fade = (1f - t).coerceIn(0f, 1f)
        if (fade <= 0.03f) return
        // Bold manga stone-floor jagged cracks!
        for (i in 0 until 8) {
            val a = (i * 45.0 + 10.0) * PI / 180.0
            val r1 = scale * (0.36f + 0.20f * t)
            val r2 = scale * (0.68f + 0.44f * t)
            val crack = Path().apply {
                moveTo(origin.x, origin.y)
                lineTo(origin.x + cos(a + 0.14).toFloat() * r1, origin.y + sin(a + 0.14).toFloat() * r1 * 0.28f)
                lineTo(origin.x + cos(a - 0.08).toFloat() * r2, origin.y + sin(a - 0.08).toFloat() * r2 * 0.28f)
            }
            drawPath(crack, INK_SUMI.copy(alpha = 0.85f * fade), style = Stroke(width = scale * 0.026f, cap = StrokeCap.Round))
        }
        // 16 angular ink-outlined manga boulders blasting upward!
        val g = scale * 2.6f
        for (i in 0 until 16) {
            val a = (i * 22.5 + 12.0) * PI / 180.0
            val vx = cos(a).toFloat() * scale * (0.42f + (i % 4) * 0.22f)
            val vy = -scale * (0.95f + (i % 3) * 0.32f)
            val x = origin.x + vx * t
            val y = origin.y + vy * t + 0.5f * g * t * t
            val r = scale * (0.028f + (i % 3) * 0.014f)
            rotate(t * 280f + i * 40f, Offset(x, y)) {
                drawRect(if (i % 2 == 0) Color(0xFFDAD2C1).copy(alpha = fade) else IRON_DARK.copy(alpha = fade), Offset(x - r, y - r * 0.75f), Size(r * 2f, r * 1.5f))
                drawRect(INK_SUMI.copy(alpha = fade), Offset(x - r, y - r * 0.75f), Size(r * 2f, r * 1.5f), style = Stroke(1.8f))
            }
        }
    }

    fun DrawScope.drawDriftingPetals(
        origin: Offset,
        t: Float,
        facing: Float,
        count: Int,
        scale: Float,
    ) {
        val fade = (1f - (t - 0.55f).coerceAtLeast(0f) * 2.2f).coerceIn(0f, 1f)
        if (fade <= 0.02f) return
        for (i in 0 until count) {
            val phase = i * 1.43f
            val px = origin.x + facing * scale * (0.12f + 1.05f * t) + cos(t * 6.5f + phase) * scale * 0.34f
            val py = origin.y - scale * 0.32f * sin(t * PI).toFloat() + sin(t * 5f + phase) * scale * 0.22f + (i % 5 - 2) * scale * 0.14f
            val r = scale * (0.036f + (i % 3) * 0.010f)
            rotate((t * 240f + i * 52f), Offset(px, py)) {
                val petal = Path().apply {
                    moveTo(px - r, py)
                    quadraticTo(px, py - r * 0.75f, px + r, py)
                    quadraticTo(px, py + r * 0.75f, px - r, py)
                    close()
                }
                drawPath(petal, (if (i % 2 == 0) PETAL_CREAM else PETAL_BLUSH).copy(alpha = 0.90f * fade), style = Fill)
                drawPath(petal, INK_SUMI.copy(alpha = 0.35f * fade), style = Stroke(1.1f))
            }
        }
    }

    fun DrawScope.drawSteelGlint(center: Offset, radius: Float, alpha: Float, tint: Color = STEEL_BRIGHT) {
        if (alpha <= 0.03f || radius <= 1f) return
        val inner = radius * 0.14f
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
        drawPath(star, color = tint.copy(alpha = 0.96f * alpha), style = Fill)
    }

    fun DrawScope.drawImpactBurst(center: Offset, t: Float, accent: Color, scale: Float, ringScale: Float = 0.75f) {
        val fade = (1f - t).coerceIn(0f, 1f)
        if (fade <= 0.02f) return
        drawCircle(
            brush = Brush.radialGradient(
                listOf(STEEL_BRIGHT.copy(alpha = 0.88f * fade), accent.copy(alpha = 0.46f * fade), Color.Transparent),
                center = center,
                radius = scale * (0.42f + 0.62f * t),
            ),
            radius = scale * (0.42f + 0.62f * t),
            center = center,
        )
        drawCircle(
            color = accent.copy(alpha = 0.84f * fade),
            radius = scale * (0.24f + ringScale * t),
            center = center,
            style = Stroke(width = scale * 0.044f * fade),
        )
    }
}
