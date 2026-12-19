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
 * Pose rig for the six radically distinct Feudal Japanese Samurai & Martial archetypes in **Ronin**.
 *
 * Unlike a shared human template, each chess piece renders its own unmistakable silhouette:
 * - [PieceType.PAWN]:   **Aikidō Budōka** — lean barefoot unarmed martial artist in sleeveless *keikogi*,
 *   wide pleated *hakama*, fluttering *hachimaki* headband & wrapped open palms (zero weapons!).
 * - [PieceType.KNIGHT]: **Mounted Samurai Cavalry (*Kiba-musha*)** — FULL armored galloping warhorse
 *   (*uma-yoroi* barding, *bamen* horse face-mask, 4 animated hooves, flying mane & tail!) with a
 *   horned-*kabuto* rider couching a long crimson-tasseled *Jūmonji-yari* spear!
 * - [PieceType.BISHOP]: **Levitating *Onmyōji* Mystic** — hovering cleanly off the floor in a tall
 *   pointed *eboshi* cap, crane-wing wide ceremonial *kariginu* sleeves, holding a golden fan &
 *   orbited by glowing *ofuda* paper talismans!
 * - [PieceType.ROOK]:   **Fortress Siege Titan (*Ō-yoroi Benkei*)** — hulking 1.45× broad-shouldered
 *   juggernaut in boxy lacquered fortress plates, demon *menpō* mask, castle-merlon *kabuto*, wielding
 *   a tree-trunk spiked iron *kanabō* war-club!
 * - [PieceType.QUEEN]:  ***Onna-Bugeisha* Blossom Empress** — slender wind-swept hair, golden crescent
 *   *kanzashi* diadem, flowing twin *furisode* silk sleeves, wielding **two curved *katanas***!
 * - [PieceType.KING]:   **Supreme Shogun** — towering upright warlord wrapped in an enormous flared
 *   imperial *jinbaori* royal cape, giant solar-antler *kabuto*, wielding a colossal *Ōdachi* greatsword!
 */
internal data class RoninFighterPose(
    val root: Offset,
    val facing: Float,                     // +1f right, -1f left
    val torsoLean: Float = 0f,             // radians forward (+) or back (-)
    val crouch: Float = 0.2f,              // 0..1 depth
    val frontArmAngle: Float = -0.6f,      // radians from shoulder
    val backArmAngle: Float = 1.2f,
    val weaponAngle: Float = -0.8f,        // primary weapon / palm / spear / fan angle
    val offhandWeaponAngle: Float = 2.2f,  // Queen's second katana
    val gallopPhase: Float = 0f,           // Knight's animated 4-leg warhorse gallop cycle!
    val horseRear: Float = 0f,             // 0..1 warhorse rearing onto hind hooves!
    val hoverHeight: Float = 0f,           // Bishop's mystical levitation height above groundY!
    val bodyRollDeg: Float = 0f,           // Full-body rotation (e.g., thrown 270° by Aikido Pawn!)
    val cloakBillow: Float = 0.8f,
    val sashPhase: Float = 0f,
    val expressionIntensity: Float = 0.7f,
    val silhouetteOnly: Boolean = false,   // Stark B&W Manga Impact Frame mode
)

/**
 * High-craft cel-shaded Japanese Manga & *Sumi-e* renderer with **6 unmistakable archetypes**
 * and dedicated anime VFX (Aikidō Ki spirals, Mounted Cavalry wind cones, *Onmyōji* talisman seals
 * & heavenly spirit pillars, Seismic Kanabō craters, 5-point blossom teleports, and Sky Dragons).
 */
internal object RoninFighterRenderer {

    val INK_SUMI = Color(0xFF101316)
    val INK_WASH = Color(0xFF232B2E)
    val PAPER_WARM = Color(0xFFF7F1E2)
    val PAPER_MIST = Color(0xFFE3E9DF)
    val STEEL_BRIGHT = Color(0xFFFFFFFF)
    val STEEL_EDGE = Color(0xFFD6E5F7)
    val STEEL_SHADE = Color(0xFF7A8FA6)
    val SPARK_HOT = Color(0xFFFFF7CF)
    val SPARK_AMBER = Color(0xFFF49A2E)
    val AIKIDO_CYAN = Color(0xFF39B7D6)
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

    /** Top-level archetype dispatcher — every piece class renders a completely distinct figure! */
    fun DrawScope.drawMangaArchetype(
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
        val pivot = Offset(pose.root.x, pose.root.y - unitHeight * 0.45f)
        if (abs(pose.bodyRollDeg) > 0.5f) {
            rotate(pose.bodyRollDeg, pivot) {
                dispatchArchetype(pose, pieceType, cloth, clothShadow, trim, sash, unitHeight, alpha)
            }
        } else {
            dispatchArchetype(pose, pieceType, cloth, clothShadow, trim, sash, unitHeight, alpha)
        }
    }

    private fun DrawScope.dispatchArchetype(
        pose: RoninFighterPose,
        pieceType: PieceType,
        cloth: Color,
        clothShadow: Color,
        trim: Color,
        sash: Color,
        h: Float,
        alpha: Float,
    ) {
        when (pieceType) {
            PieceType.PAWN -> drawAikidoBudoka(pose, cloth, clothShadow, trim, sash, h, alpha)
            PieceType.KNIGHT -> drawMountedSamuraiCavalry(pose, cloth, clothShadow, trim, sash, h, alpha)
            PieceType.BISHOP -> drawLevitatingOnmyoji(pose, cloth, clothShadow, trim, sash, h, alpha)
            PieceType.ROOK -> drawFortressSiegeTitan(pose, cloth, clothShadow, trim, sash, h, alpha)
            PieceType.QUEEN -> drawOnnaBugeishaEmpress(pose, cloth, clothShadow, trim, sash, h, alpha)
            PieceType.KING -> drawSupremeShogun(pose, cloth, clothShadow, trim, sash, h, alpha)
        }
    }

    // =========================================================================
    // ARCHETYPE 1: PAWN — Bare-Handed Aikidō Budōka (ZERO weapons, agile gi & hakama!)
    // =========================================================================

    private fun DrawScope.drawAikidoBudoka(
        pose: RoninFighterPose,
        cloth: Color,
        shade: Color,
        trim: Color,
        sash: Color,
        h: Float,
        alpha: Float,
    ) {
        val f = pose.facing
        val ink = INK_SUMI.copy(alpha = alpha)
        val sw = (h * 0.014f).coerceAtLeast(2.2f)
        val sf = (h * 0.0085f).coerceAtLeast(1.3f)
        val sil = pose.silhouetteOnly
        val giFill = if (sil) INK_SUMI else cloth.copy(alpha = alpha)
        val giShade = if (sil) INK_SUMI else shade.copy(alpha = alpha)
        val hakamaFill = if (sil) INK_SUMI else Color(0xFF1A2230).copy(alpha = alpha)
        val hakamaShade = if (sil) INK_SUMI else Color(0xFF0E141D).copy(alpha = alpha)
        val wrapCol = if (sil) INK_SUMI else PAPER_WARM.copy(alpha = alpha)
        val sashA = if (sil) INK_SUMI else sash.copy(alpha = alpha)

        val scale = 0.88f // Lean, compact, explosive martial artist
        val hip = Offset(pose.root.x, pose.root.y - h * (0.40f - 0.12f * pose.crouch) * scale)
        val shoulder = Offset(hip.x + f * sin(pose.torsoLean) * h * 0.27f * scale, hip.y - cos(pose.torsoLean) * h * 0.27f * scale)
        val headC = Offset(shoulder.x + f * sin(pose.torsoLean * 0.5f) * h * 0.05f, shoulder.y - h * 0.115f * scale)

        // Fluttering martial hachimaki headband tails behind head!
        val wave = sin(pose.sashPhase * 1.6f) * h * 0.045f
        for (k in 0..1) {
            val tail = Path().apply {
                moveTo(headC.x - f * h * 0.05f, headC.y - h * 0.02f)
                quadraticTo(
                    headC.x - f * h * (0.20f + k * 0.05f), headC.y - h * 0.05f + wave * (if (k == 0) 1f else -0.8f),
                    headC.x - f * h * (0.34f + k * 0.07f), headC.y + h * (0.04f + k * 0.06f) - wave * 0.6f,
                )
            }
            drawPath(tail, sashA, style = Stroke(h * (0.024f - k * 0.005f), cap = StrokeCap.Round))
        }

        // Back bare martial arm (wrapped open hand in Aikidō guard!)
        val bElbow = Offset(shoulder.x + f * cos(pose.backArmAngle + 0.25f) * h * 0.12f, shoulder.y + sin(pose.backArmAngle + 0.25f) * h * 0.12f)
        val bHand = Offset(bElbow.x + f * cos(pose.backArmAngle - 0.2f) * h * 0.11f, bElbow.y + sin(pose.backArmAngle - 0.2f) * h * 0.11f)
        drawSculptedLimb(shoulder, bElbow, h * 0.038f, h * 0.030f, if (sil) INK_SUMI else SKIN_SHADOW.copy(alpha = alpha), ink, sw)
        drawSculptedLimb(bElbow, bHand, h * 0.030f, h * 0.023f, wrapCol, ink, sf)
        drawOpenMartialPalm(bHand, f, pose.backArmAngle, h * 0.052f, if (sil) INK_SUMI else SKIN_WARM.copy(alpha = alpha), ink, sf)

        // Sweeping traditional wide dark martial Hakama skirt-trousers + bare feet!
        val bFoot = Offset(pose.root.x - f * h * (0.22f + 0.08f * pose.crouch), pose.root.y)
        val fFoot = Offset(pose.root.x + f * h * (0.21f + 0.09f * pose.crouch), pose.root.y)
        val hakama = Path().apply {
            moveTo(hip.x - h * 0.08f, hip.y - h * 0.02f)
            lineTo(hip.x + h * 0.08f, hip.y - h * 0.02f)
            lineTo(fFoot.x + f * h * 0.06f, pose.root.y - h * 0.04f)
            lineTo(pose.root.x + f * h * 0.02f, pose.root.y - h * 0.12f)
            lineTo(bFoot.x - f * h * 0.07f, pose.root.y - h * 0.04f)
            close()
        }
        drawPath(hakama, hakamaFill, style = Fill)
        if (!sil) {
            drawLine(hakamaShade, Offset(hip.x, hip.y), Offset(pose.root.x, pose.root.y - h * 0.10f), strokeWidth = sw)
            drawLine(STEEL_EDGE.copy(alpha = 0.22f * alpha), Offset(hip.x + f * h * 0.04f, hip.y), Offset(fFoot.x, pose.root.y - h * 0.05f), strokeWidth = sf)
        }
        drawPath(hakama, ink, style = Stroke(sw, join = StrokeJoin.Round))
        // Bare dojo feet grounded firmly
        drawCircle(if (sil) INK_SUMI else SKIN_WARM.copy(alpha = alpha), h * 0.026f, Offset(fFoot.x + f * h * 0.02f, pose.root.y - h * 0.015f))
        drawCircle(if (sil) INK_SUMI else SKIN_SHADOW.copy(alpha = alpha), h * 0.024f, Offset(bFoot.x, pose.root.y - h * 0.015f))

        // Crisp V-neck sleeveless Keikogi martial jacket + black obi belt!
        val torso = Path().apply {
            val swW = h * 0.092f * scale
            val hwW = h * 0.075f * scale
            moveTo(shoulder.x - swW, shoulder.y)
            lineTo(shoulder.x + swW, shoulder.y)
            lineTo(hip.x + hwW, hip.y + h * 0.02f)
            lineTo(hip.x - hwW, hip.y + h * 0.02f)
            close()
        }
        drawPath(torso, giFill, style = Fill)
        if (!sil) {
            // Sharp diagonal overlapping keikogi lapel
            drawLine(ink, Offset(shoulder.x - f * h * 0.04f, shoulder.y), Offset(hip.x + f * h * 0.045f, hip.y - h * 0.03f), strokeWidth = sw)
            drawLine(giShade, Offset(shoulder.x + f * h * 0.04f, shoulder.y), Offset(hip.x - f * h * 0.03f, hip.y - h * 0.04f), strokeWidth = sf * 1.4f)
            // Tied dojo obi belt
            drawLine(sashA, Offset(hip.x - h * 0.085f, hip.y - h * 0.015f), Offset(hip.x + h * 0.085f, hip.y - h * 0.015f), strokeWidth = h * 0.042f, cap = StrokeCap.Round)
        }
        drawPath(torso, ink, style = Stroke(sw, join = StrokeJoin.Round))

        // Fierce bare-headed martial artist head with spiky anime hair & tied hachimaki headband!
        drawMangaFace(headC, f, h * 0.082f, AIKIDO_CYAN, pose.expressionIntensity, ink, alpha, sil, sf)
        // Dynamic windswept spiky manga hair!
        val r = h * 0.082f
        val hair = Path().apply {
            moveTo(headC.x + f * r * 0.85f, headC.y - r * 0.45f)
            lineTo(headC.x + f * r * 0.55f, headC.y - r * 1.25f)
            lineTo(headC.x + f * r * 0.08f, headC.y - r * 0.95f)
            lineTo(headC.x - f * r * 0.55f, headC.y - r * 1.42f)
            lineTo(headC.x - f * r * 0.72f, headC.y - r * 0.82f)
            lineTo(headC.x - f * r * 1.38f, headC.y - r * 0.92f)
            lineTo(headC.x - f * r * 1.05f, headC.y - r * 0.15f)
            lineTo(headC.x - f * r * 0.72f, headC.y + r * 0.35f)
            close()
        }
        drawPath(hair, if (sil) INK_SUMI else Color(0xFF191D24).copy(alpha = alpha), style = Fill)
        drawPath(hair, ink, style = Stroke(sf, join = StrokeJoin.Round))
        // Bold tied hachimaki headband across forehead!
        drawLine(sashA, Offset(headC.x - f * r * 0.95f, headC.y - r * 0.36f), Offset(headC.x + f * r * 0.92f, headC.y - r * 0.28f), strokeWidth = h * 0.028f, cap = StrokeCap.Round)

        // Front martial arm — bare bicep, cloth-wrapped forearm, open Aikidō palm channeling Ki!
        val fElbow = Offset(shoulder.x + f * cos(pose.frontArmAngle - 0.18f) * h * 0.135f, shoulder.y + sin(pose.frontArmAngle - 0.18f) * h * 0.135f)
        val fHand = Offset(fElbow.x + f * cos(pose.frontArmAngle + 0.14f) * h * 0.13f, fElbow.y + sin(pose.frontArmAngle + 0.14f) * h * 0.13f)
        drawSculptedLimb(shoulder, fElbow, h * 0.044f, h * 0.035f, if (sil) INK_SUMI else SKIN_WARM.copy(alpha = alpha), ink, sw)
        drawSculptedLimb(fElbow, fHand, h * 0.036f, h * 0.026f, wrapCol, ink, sw)
        drawOpenMartialPalm(fHand, f, pose.weaponAngle, h * 0.062f, if (sil) INK_SUMI else SKIN_WARM.copy(alpha = alpha), ink, sf)
        if (!sil && pose.expressionIntensity > 0.65f) {
            drawCircle(AIKIDO_CYAN.copy(alpha = 0.36f * alpha), h * 0.075f, fHand)
            drawCircle(STEEL_BRIGHT.copy(alpha = 0.75f * alpha), h * 0.042f, fHand, style = Stroke(sf * 1.4f))
        }
        if (trim.alpha < -1f) drawCircle(Color.Transparent, 1f, hip)
    }

    private fun DrawScope.drawOpenMartialPalm(pos: Offset, f: Float, ang: Float, sz: Float, fill: Color, ink: Color, sw: Float) {
        val dx = f * cos(ang)
        val dy = sin(ang)
        val nx = -dy
        val ny = dx
        val palm = Path().apply {
            moveTo(pos.x - nx * sz * 0.35f, pos.y - ny * sz * 0.35f)
            lineTo(pos.x + dx * sz + nx * sz * 0.42f, pos.y + dy * sz + ny * sz * 0.42f)
            lineTo(pos.x + dx * sz * 1.15f - nx * sz * 0.25f, pos.y + dy * sz * 1.15f - ny * sz * 0.25f)
            lineTo(pos.x - nx * sz * 0.45f, pos.y - ny * sz * 0.45f)
            close()
        }
        drawPath(palm, fill, style = Fill)
        drawPath(palm, ink, style = Stroke(sw, join = StrokeJoin.Round))
    }

    // =========================================================================
    // ARCHETYPE 2: KNIGHT — FULL MOUNTED ARMORED SAMURAI WARHORSE + LANCE/SPEAR!
    // =========================================================================

    private fun DrawScope.drawMountedSamuraiCavalry(
        pose: RoninFighterPose,
        cloth: Color,
        shade: Color,
        trim: Color,
        sash: Color,
        h: Float,
        alpha: Float,
    ) {
        val f = pose.facing
        val ink = INK_SUMI.copy(alpha = alpha)
        val sw = (h * 0.015f).coerceAtLeast(2.3f)
        val sf = (h * 0.0085f).coerceAtLeast(1.3f)
        val sil = pose.silhouetteOnly

        val horseBodyCol = if (sil) INK_SUMI else (if (cloth.red > 0.5f) Color(0xFFECE6D8) else Color(0xFF1F232A)).copy(alpha = alpha)
        val horseShadeCol = if (sil) INK_SUMI else (if (cloth.red > 0.5f) Color(0xFFC9C0AE) else Color(0xFF111419)).copy(alpha = alpha)
        val armorCol = if (sil) INK_SUMI else cloth.copy(alpha = alpha)
        val trimA = if (sil) Color.White else trim.copy(alpha = alpha)
        val sashA = if (sil) INK_SUMI else sash.copy(alpha = alpha)

        // Rearing angle lifts the warhorse's chest dramatically onto its hind hooves!
        val rearLift = pose.horseRear.coerceIn(0f, 1f)
        val horsePivot = Offset(pose.root.x - f * h * 0.16f, pose.root.y - h * 0.34f)

        rotate(-f * 32f * rearLift, horsePivot) {
            val bounceY = -abs(sin(pose.gallopPhase)) * h * 0.06f * (1f - rearLift)
            val bodyY = pose.root.y - h * 0.40f + bounceY
            val rump = Offset(pose.root.x - f * h * 0.30f, bodyY + h * 0.02f)
            val chest = Offset(pose.root.x + f * h * 0.26f, bodyY - h * 0.02f)
            val neckTop = Offset(chest.x + f * h * 0.18f, chest.y - h * 0.28f)
            val muzzle = Offset(neckTop.x + f * h * 0.19f, neckTop.y + h * 0.14f)

            // 1. Streaming wild horse tail whipping behind!
            val tailWave = sin(pose.gallopPhase * 1.4f + pose.sashPhase) * h * 0.06f
            val tail = Path().apply {
                moveTo(rump.x - f * h * 0.08f, rump.y - h * 0.04f)
                cubicTo(rump.x - f * h * 0.30f, rump.y - h * 0.12f + tailWave, rump.x - f * h * 0.44f, rump.y + h * 0.06f - tailWave, rump.x - f * h * 0.50f, rump.y + h * 0.22f)
                quadraticTo(rump.x - f * h * 0.34f, rump.y + h * 0.12f, rump.x - f * h * 0.10f, rump.y + h * 0.04f)
                close()
            }
            drawPath(tail, if (sil) INK_SUMI else Color(0xFF16191F).copy(alpha = alpha), style = Fill)
            drawPath(tail, ink, style = Stroke(sf, join = StrokeJoin.Round))

            // 2. Back legs (hind & far front) animated in dynamic gallop stride!
            val g1 = sin(pose.gallopPhase)
            val g2 = cos(pose.gallopPhase)
            drawHorseLeg(Offset(rump.x + f * h * 0.02f, rump.y + h * 0.06f), f, h, g1 * 0.55f - 0.35f, horseShadeCol, ink, sw)
            drawHorseLeg(Offset(chest.x - f * h * 0.04f, chest.y + h * 0.08f), f, h, g2 * 0.65f + 0.30f + rearLift * 0.55f, horseShadeCol, ink, sw)

            // 3. Muscular armored Warhorse torso + arched stallion neck + samurai Bamen armored head!
            val horseBody = Path().apply {
                moveTo(rump.x - f * h * 0.12f, rump.y)
                quadraticTo(rump.x - f * h * 0.08f, rump.y - h * 0.14f, pose.root.x, bodyY - h * 0.11f)
                quadraticTo(chest.x - f * h * 0.04f, chest.y - h * 0.12f, neckTop.x - f * h * 0.06f, neckTop.y)
                lineTo(neckTop.x + f * h * 0.06f, neckTop.y - h * 0.07f) // pointed warhorse ear!
                lineTo(neckTop.x + f * h * 0.09f, neckTop.y + h * 0.01f)
                lineTo(muzzle.x, muzzle.y)
                lineTo(muzzle.x - f * h * 0.07f, muzzle.y + h * 0.05f)
                lineTo(chest.x + f * h * 0.12f, chest.y + h * 0.02f)
                quadraticTo(chest.x + f * h * 0.04f, chest.y + h * 0.17f, pose.root.x, bodyY + h * 0.14f)
                quadraticTo(rump.x + f * h * 0.06f, rump.y + h * 0.16f, rump.x - f * h * 0.12f, rump.y)
                close()
            }
            drawPath(horseBody, horseBodyCol, style = Fill)
            if (!sil) {
                // Samurai Uma-Yoroi armored caparison blanket draped boldly over horse's flank!
                val barding = Path().apply {
                    moveTo(rump.x - f * h * 0.06f, rump.y - h * 0.07f)
                    lineTo(chest.x + f * h * 0.04f, chest.y - h * 0.08f)
                    lineTo(chest.x + f * h * 0.08f, chest.y + h * 0.14f)
                    lineTo(rump.x - f * h * 0.10f, rump.y + h * 0.14f)
                    close()
                }
                drawPath(barding, sashA, style = Fill)
                drawPath(barding, trimA, style = Stroke(sf * 1.6f, join = StrokeJoin.Round))
                // Armored Bamen golden face-plate on horse's snout + glowing stallion eye!
                val bamen = Path().apply {
                    moveTo(neckTop.x + f * h * 0.04f, neckTop.y + h * 0.01f)
                    lineTo(muzzle.x, muzzle.y)
                    lineTo(muzzle.x - f * h * 0.06f, muzzle.y + h * 0.03f)
                    lineTo(neckTop.x - f * h * 0.02f, neckTop.y + h * 0.07f)
                    close()
                }
                drawPath(bamen, trimA, style = Fill)
                drawPath(bamen, ink, style = Stroke(sf))
                drawCircle(CRIMSON_SILK.copy(alpha = alpha), h * 0.018f, Offset(neckTop.x + f * h * 0.06f, neckTop.y + h * 0.045f))
            }
            drawPath(horseBody, ink, style = Stroke(sw, join = StrokeJoin.Round))

            // 4. Foreground dynamic galloping legs!
            drawHorseLeg(Offset(rump.x - f * h * 0.04f, rump.y + h * 0.06f), f, h, -g1 * 0.55f - 0.25f, horseBodyCol, ink, sw)
            drawHorseLeg(Offset(chest.x + f * h * 0.05f, chest.y + h * 0.06f), f, h, -g2 * 0.65f + 0.42f + rearLift * 0.65f, horseBodyCol, ink, sw)

            // 5. ARMORED HORNED SAMURAI RIDER IN SADDLE COUCHING COLOSSAL YARI SPEAR!!
            val rHip = Offset(pose.root.x - f * h * 0.02f, bodyY - h * 0.10f)
            val rShoulder = Offset(rHip.x + f * sin(pose.torsoLean + 0.22f) * h * 0.24f, rHip.y - cos(pose.torsoLean + 0.22f) * h * 0.24f)
            val rHead = Offset(rShoulder.x + f * h * 0.04f, rShoulder.y - h * 0.095f)

            // Rider's billowing crimson battle cloak behind saddle
            val capeWave = sin(pose.sashPhase * 1.4f) * h * 0.06f
            val cape = Path().apply {
                moveTo(rShoulder.x - f * h * 0.03f, rShoulder.y)
                quadraticTo(rHip.x - f * h * 0.34f, rShoulder.y - h * 0.06f + capeWave, rump.x - f * h * 0.32f, rump.y - h * 0.02f - capeWave)
                lineTo(rHip.x - f * h * 0.06f, rHip.y)
                close()
            }
            drawPath(cape, sashA, style = Fill)
            drawPath(cape, ink, style = Stroke(sw * 0.85f, join = StrokeJoin.Round))

            // Rider's armored torso + sode pauldron + stirrup leg
            drawSculptedLimb(rHip, rShoulder, h * 0.062f, h * 0.074f, armorCol, ink, sw)
            drawSculptedLimb(rHip, Offset(rHip.x + f * h * 0.08f, bodyY + h * 0.14f), h * 0.042f, h * 0.028f, armorCol, ink, sf)
            drawMangaFace(rHead, f, h * 0.068f, CRIMSON_SILK, pose.expressionIntensity, ink, alpha, sil, sf)
            // Iconic horned Kuwagata cavalry Kabuto + sweeping crimson horsehair crest!
            val kr = h * 0.068f
            val helm = Path().apply {
                moveTo(rHead.x - f * kr * 1.25f, rHead.y + kr * 0.15f)
                quadraticTo(rHead.x - f * kr * 1.15f, rHead.y - kr * 1.25f, rHead.x + f * kr * 1.15f, rHead.y - kr * 0.25f)
                lineTo(rHead.x - f * kr * 1.35f, rHead.y + kr * 0.55f)
                close()
            }
            drawPath(helm, armorCol, style = Fill)
            drawPath(helm, ink, style = Stroke(sw, join = StrokeJoin.Round))
            val horns = Path().apply {
                moveTo(rHead.x + f * kr * 0.45f, rHead.y - kr * 0.78f)
                quadraticTo(rHead.x + f * kr * 1.75f, rHead.y - kr * 2.15f, rHead.x + f * kr * 0.65f, rHead.y - kr * 2.85f)
                quadraticTo(rHead.x + f * kr * 1.05f, rHead.y - kr * 1.85f, rHead.x + f * kr * 0.20f, rHead.y - kr * 0.85f)
                close()
            }
            drawPath(horns, trimA, style = Fill)
            drawPath(horns, ink, style = Stroke(sf, join = StrokeJoin.Round))

            // Rider's lance arm couching the LONG JŪMONJI-YARI CAVALRY SPEAR!
            val hand = Offset(rShoulder.x + f * cos(pose.frontArmAngle) * h * 0.19f, rShoulder.y + sin(pose.frontArmAngle) * h * 0.19f)
            drawSculptedLimb(rShoulder, hand, h * 0.042f, h * 0.028f, armorCol, ink, sw)
            drawCavalryYariSpear(hand, f, pose.weaponAngle, h, trimA, sashA, ink, alpha, sil)
        }
        if (shade.alpha < -1f) drawCircle(Color.Transparent, 1f, pose.root)
    }

    private fun DrawScope.drawHorseLeg(hip: Offset, f: Float, h: Float, swingRad: Float, fill: Color, ink: Color, sw: Float) {
        val knee = Offset(hip.x + f * sin(swingRad) * h * 0.18f, hip.y + cos(swingRad) * h * 0.18f)
        val hoof = Offset(knee.x + f * sin(swingRad - 0.45f) * h * 0.18f, knee.y + cos(swingRad - 0.45f) * h * 0.18f)
        drawSculptedLimb(hip, knee, h * 0.040f, h * 0.024f, fill, ink, sw * 0.9f)
        drawSculptedLimb(knee, hoof, h * 0.024f, h * 0.018f, fill, ink, sw * 0.85f)
        drawCircle(ink, h * 0.022f, hoof)
    }

    private fun DrawScope.drawCavalryYariSpear(hand: Offset, f: Float, ang: Float, h: Float, trim: Color, sash: Color, ink: Color, alpha: Float, sil: Boolean) {
        val dx = f * cos(ang)
        val dy = sin(ang)
        val nx = -dy
        val ny = dx
        val butt = Offset(hand.x - dx * h * 0.48f, hand.y - dy * h * 0.48f)
        val collar = Offset(hand.x + dx * h * 0.82f, hand.y + dy * h * 0.82f)
        val tip = Offset(collar.x + dx * h * 0.42f, collar.y + dy * h * 0.42f)
        val sf = (h * 0.008f).coerceAtLeast(1.3f)

        drawSculptedLimb(butt, collar, h * 0.015f, h * 0.018f, if (sil) INK_SUMI else IRON_DARK.copy(alpha = alpha), ink, sf)
        // Cross-bladed Jūmonji-yari spearhead!
        val spear = Path().apply {
            moveTo(collar.x - nx * h * 0.016f, collar.y - ny * h * 0.016f)
            lineTo(collar.x + dx * h * 0.08f - nx * h * 0.095f, collar.y + dy * h * 0.08f - ny * h * 0.095f)
            lineTo(collar.x + dx * h * 0.12f - nx * h * 0.028f, collar.y + dy * h * 0.12f - ny * h * 0.028f)
            lineTo(tip.x, tip.y)
            lineTo(collar.x + dx * h * 0.12f + nx * h * 0.028f, collar.y + dy * h * 0.12f + ny * h * 0.028f)
            lineTo(collar.x + dx * h * 0.08f + nx * h * 0.095f, collar.y + dy * h * 0.08f + ny * h * 0.095f)
            lineTo(collar.x + nx * h * 0.016f, collar.y + ny * h * 0.016f)
            close()
        }
        drawPath(spear, if (sil) INK_SUMI else STEEL_BRIGHT.copy(alpha = alpha), style = Fill)
        drawPath(spear, ink, style = Stroke(sf * 1.15f, join = StrokeJoin.Round))
        if (!sil) {
            // Bold flowing crimson war-banner tassel right behind the cross-blade!
            drawCircle(trim, h * 0.026f, collar)
            val tassel = Path().apply {
                moveTo(collar.x, collar.y)
                quadraticTo(collar.x - dx * h * 0.14f, collar.y + h * 0.10f, collar.x - dx * h * 0.26f, collar.y + h * 0.18f)
            }
            drawPath(tassel, sash, style = Stroke(h * 0.036f, cap = StrokeCap.Round))
        }
    }

    // =========================================================================
    // ARCHETYPE 3: BISHOP — LEVITATING ONMYŌJI SHRINE SORCERER (Tall Eboshi, Wide Robes, Floating Talismans!)
    // =========================================================================

    private fun DrawScope.drawLevitatingOnmyoji(
        pose: RoninFighterPose,
        cloth: Color,
        shade: Color,
        trim: Color,
        sash: Color,
        h: Float,
        alpha: Float,
    ) {
        val f = pose.facing
        val ink = INK_SUMI.copy(alpha = alpha)
        val sw = (h * 0.014f).coerceAtLeast(2.2f)
        val sf = (h * 0.0085f).coerceAtLeast(1.3f)
        val sil = pose.silhouetteOnly

        val robeFill = if (sil) INK_SUMI else cloth.copy(alpha = alpha)
        val robeShade = if (sil) INK_SUMI else shade.copy(alpha = alpha)
        val trimA = if (sil) Color.White else trim.copy(alpha = alpha)
        val sashA = if (sil) INK_SUMI else JADE_SILK.copy(alpha = alpha)

        // Floats gracefully ABOVE the dojo floor (zero grounded boots!)
        val floatY = pose.root.y - h * (0.14f + pose.hoverHeight * 0.22f) + sin(pose.sashPhase * 1.2f) * h * 0.03f
        val hip = Offset(pose.root.x, floatY - h * 0.34f)
        val shoulder = Offset(hip.x + f * sin(pose.torsoLean) * h * 0.26f, hip.y - cos(pose.torsoLean) * h * 0.26f)
        val headC = Offset(shoulder.x + f * h * 0.02f, shoulder.y - h * 0.105f)

        // Mystical glowing jade spirit halo behind the hovering sorcerer!
        if (!sil) {
            drawCircle(
                Brush.radialGradient(listOf(JADE_CHI.copy(alpha = 0.26f * alpha), Color.Transparent), center = shoulder, radius = h * 0.44f),
                h * 0.44f, shoulder,
            )
            drawCircle(JADE_CHI.copy(alpha = 0.60f * alpha), h * 0.26f, shoulder, style = Stroke(sf * 1.4f))
        }

        // Wide billowing ceremonial Kariginu robes tapering smoothly downward in mid-air!
        val wave = sin(pose.sashPhase * 1.3f) * h * 0.055f
        val robe = Path().apply {
            moveTo(shoulder.x - h * 0.11f, shoulder.y)
            lineTo(shoulder.x + h * 0.11f, shoulder.y)
            cubicTo(hip.x + h * 0.22f, hip.y + h * 0.14f, pose.root.x + h * 0.26f + wave, floatY - h * 0.06f, pose.root.x + h * 0.16f + wave, floatY)
            quadraticTo(pose.root.x, floatY - h * 0.05f, pose.root.x - h * 0.20f - wave, floatY + h * 0.02f)
            cubicTo(pose.root.x - h * 0.28f - wave, floatY - h * 0.08f, hip.x - h * 0.20f, hip.y + h * 0.12f, shoulder.x - h * 0.11f, shoulder.y)
            close()
        }
        drawPath(robe, robeFill, style = Fill)
        if (!sil) {
            // Emerald ceremonial stole (Kesa) draped boldly across chest + gold sacred hem!
            val stole = Path().apply {
                moveTo(shoulder.x - f * h * 0.08f, shoulder.y)
                lineTo(shoulder.x + f * h * 0.04f, shoulder.y)
                lineTo(hip.x + f * h * 0.16f, floatY - h * 0.06f)
                lineTo(hip.x - f * h * 0.02f, floatY - h * 0.04f)
                close()
            }
            drawPath(stole, sashA, style = Fill)
            drawPath(stole, trimA, style = Stroke(sf * 1.3f))
            drawLine(robeShade, Offset(hip.x, hip.y), Offset(pose.root.x - h * 0.08f, floatY - h * 0.02f), strokeWidth = sf * 1.4f)
        }
        drawPath(robe, ink, style = Stroke(sw, join = StrokeJoin.Round))

        // Dramatic crane-wing wide drooping ceremonial sleeves (both arms raised in spellcasting!)
        for (side in intArrayOf(-1, 1)) {
            val ang = if (side == 1) pose.frontArmAngle else pose.backArmAngle
            val hand = Offset(shoulder.x + f * cos(ang) * h * 0.26f, shoulder.y + sin(ang) * h * 0.26f)
            val sleeve = Path().apply {
                moveTo(shoulder.x, shoulder.y)
                lineTo(hand.x, hand.y)
                quadraticTo((shoulder.x + hand.x) * 0.5f, maxOf(shoulder.y, hand.y) + h * 0.22f, shoulder.x, shoulder.y + h * 0.16f)
                close()
            }
            drawPath(sleeve, if (side == 1) robeFill else robeShade, style = Fill)
            drawPath(sleeve, ink, style = Stroke(sw * 0.9f, join = StrokeJoin.Round))
            // Front hand holds a gleaming gilded Japanese folding ritual war-fan (Sensu / Tessen)!
            if (side == 1 && !sil) {
                val fanR = h * 0.14f
                drawArc(GOLD_IMPERIAL.copy(alpha = alpha), -65f, 110f, useCenter = true, topLeft = Offset(hand.x - fanR, hand.y - fanR), size = Size(fanR * 2f, fanR * 2f))
                drawArc(ink, -65f, 110f, useCenter = true, topLeft = Offset(hand.x - fanR, hand.y - fanR), size = Size(fanR * 2f, fanR * 2f), style = Stroke(sf))
            }
        }

        // Serene mystic face + UNMISTAKABLE TALL POINTED BLACK-LACQUERED EBOSHI COURT HAT!
        drawMangaFace(headC, f, h * 0.078f, JADE_CHI, pose.expressionIntensity, ink, alpha, sil, sf)
        val r = h * 0.078f
        val eboshi = Path().apply {
            moveTo(headC.x - f * r * 1.05f, headC.y - r * 0.35f)
            lineTo(headC.x - f * r * 0.85f, headC.y - r * 2.85f) // tall unmistakable court cap spire!
            quadraticTo(headC.x + f * r * 0.15f, headC.y - r * 3.15f, headC.x + f * r * 0.65f, headC.y - r * 2.10f)
            lineTo(headC.x + f * r * 1.02f, headC.y - r * 0.35f)
            close()
        }
        drawPath(eboshi, if (sil) INK_SUMI else Color(0xFF151920).copy(alpha = alpha), style = Fill)
        if (!sil) {
            drawLine(trimA, Offset(headC.x - f * r * 0.96f, headC.y - r * 0.55f), Offset(headC.x + f * r * 0.96f, headC.y - r * 0.55f), strokeWidth = h * 0.022f)
        }
        drawPath(eboshi, ink, style = Stroke(sw, join = StrokeJoin.Round))

        // 6 Orbiting Glowing Ofuda Paper Talismans circling the levitating mage!
        if (!sil) {
            for (k in 0 until 6) {
                val a = pose.sashPhase * 0.85f + k * (2f * PI.toFloat() / 6f)
                val tx = shoulder.x + cos(a) * h * 0.34f
                val ty = shoulder.y + sin(a) * h * 0.22f
                drawOfudaTalisman(Offset(tx, ty), h * 0.088f, rotDeg = (a * 180f / PI.toFloat()) + 90f, alpha = alpha)
            }
        }
        if (sash.alpha < -1f) drawCircle(Color.Transparent, 1f, hip)
    }

    /** Crisp glowing Japanese *Ofuda* shrine talisman paper slip with vermilion calligraphy! */
    fun DrawScope.drawOfudaTalisman(center: Offset, length: Float, rotDeg: Float, alpha: Float) {
        val w = length * 0.42f
        rotate(rotDeg, center) {
            drawRect(JADE_CHI.copy(alpha = 0.28f * alpha), Offset(center.x - w * 0.72f, center.y - length * 0.60f), Size(w * 1.44f, length * 1.20f))
            drawRect(PAPER_WARM.copy(alpha = 0.96f * alpha), Offset(center.x - w * 0.5f, center.y - length * 0.5f), Size(w, length))
            drawRect(INK_SUMI.copy(alpha = 0.85f * alpha), Offset(center.x - w * 0.5f, center.y - length * 0.5f), Size(w, length), style = Stroke(1.6f))
            drawLine(CRIMSON_SILK.copy(alpha = 0.92f * alpha), Offset(center.x, center.y - length * 0.34f), Offset(center.x, center.y + length * 0.34f), strokeWidth = w * 0.24f, cap = StrokeCap.Round)
            drawLine(CRIMSON_SILK.copy(alpha = 0.92f * alpha), Offset(center.x - w * 0.26f, center.y - length * 0.12f), Offset(center.x + w * 0.26f, center.y - length * 0.12f), strokeWidth = w * 0.18f)
        }
    }

    // =========================================================================
    // ARCHETYPE 4: ROOK — COLOSSAL 1.45× HEAVY Ō-YOROI FORTRESS TITAN + KANABŌ!
    // =========================================================================

    private fun DrawScope.drawFortressSiegeTitan(
        pose: RoninFighterPose,
        cloth: Color,
        shade: Color,
        trim: Color,
        sash: Color,
        h: Float,
        alpha: Float,
    ) {
        val f = pose.facing
        val ink = INK_SUMI.copy(alpha = alpha)
        val sw = (h * 0.017f).coerceAtLeast(2.6f)
        val sf = (h * 0.010f).coerceAtLeast(1.5f)
        val sil = pose.silhouetteOnly
        val armorFill = if (sil) INK_SUMI else cloth.copy(alpha = alpha)
        val armorShade = if (sil) INK_SUMI else shade.copy(alpha = alpha)
        val trimA = if (sil) Color.White else trim.copy(alpha = alpha)
        val sashA = if (sil) INK_SUMI else sash.copy(alpha = alpha)

        // Towering, ultra-broad 1.42× juggernaut silhouette!
        val hip = Offset(pose.root.x, pose.root.y - h * (0.42f - 0.10f * pose.crouch))
        val shoulder = Offset(hip.x + f * sin(pose.torsoLean) * h * 0.36f, hip.y - cos(pose.torsoLean) * h * 0.36f)
        val headC = Offset(shoulder.x + f * h * 0.04f, shoulder.y - h * 0.088f)

        // Massive tree-trunk armored legs + flared iron greaves!
        val bFoot = Offset(pose.root.x - f * h * 0.26f, pose.root.y)
        val fFoot = Offset(pose.root.x + f * h * 0.25f, pose.root.y)
        val bKnee = Offset((hip.x + bFoot.x) * 0.5f, (hip.y + bFoot.y) * 0.5f)
        val fKnee = Offset((hip.x + fFoot.x) * 0.5f + f * h * 0.05f, (hip.y + fFoot.y) * 0.5f)
        drawSculptedLimb(hip, bKnee, h * 0.095f, h * 0.088f, armorShade, ink, sw)
        drawSculptedLimb(bKnee, bFoot, h * 0.080f, h * 0.060f, if (sil) INK_SUMI else IRON_DARK.copy(alpha = alpha), ink, sw)
        drawSculptedLimb(hip, fKnee, h * 0.102f, h * 0.092f, armorFill, ink, sw)
        drawSculptedLimb(fKnee, fFoot, h * 0.084f, h * 0.062f, if (sil) INK_SUMI else IRON_DARK.copy(alpha = alpha), ink, sw)

        // Colossal square fortress Ō-yoroi cuirass + heavy riveted iron plates + waist tassets!
        val bw = h * 0.20f
        val torso = Path().apply {
            moveTo(shoulder.x - bw, shoulder.y - h * 0.02f)
            lineTo(shoulder.x + bw, shoulder.y - h * 0.02f)
            lineTo(hip.x + bw * 0.88f, hip.y + h * 0.12f)
            lineTo(hip.x - bw * 0.88f, hip.y + h * 0.12f)
            close()
        }
        drawPath(torso, armorFill, style = Fill)
        if (!sil) {
            // Horizontal riveted samurai armor lacings (odoshi)
            for (row in 1..4) {
                val ry = shoulder.y + (hip.y - shoulder.y) * (row / 4.5f)
                drawLine(trimA, Offset(shoulder.x - bw * 0.88f, ry), Offset(shoulder.x + bw * 0.88f, ry), strokeWidth = sf * 1.8f)
            }
            drawLine(sashA, Offset(hip.x - bw * 0.92f, hip.y - h * 0.01f), Offset(hip.x + bw * 0.92f, hip.y - h * 0.01f), strokeWidth = h * 0.052f)
        }
        drawPath(torso, ink, style = Stroke(sw, join = StrokeJoin.Round))

        // Huge boxy Ō-Sode square fortress shoulder shields!
        for (side in intArrayOf(-1, 1)) {
            val sx = shoulder.x + side * bw * 0.92f
            val sode = Path().apply {
                moveTo(sx - h * 0.075f, shoulder.y - h * 0.07f)
                lineTo(sx + h * 0.075f, shoulder.y - h * 0.07f)
                lineTo(sx + h * 0.095f, shoulder.y + h * 0.14f)
                lineTo(sx - h * 0.095f, shoulder.y + h * 0.14f)
                close()
            }
            drawPath(sode, if (side * f < 0) armorShade else armorFill, style = Fill)
            if (!sil) drawLine(trimA, Offset(sx - h * 0.08f, shoulder.y + h * 0.09f), Offset(sx + h * 0.08f, shoulder.y + h * 0.09f), strokeWidth = sf * 1.8f)
            drawPath(sode, ink, style = Stroke(sw * 0.9f, join = StrokeJoin.Round))
        }

        // Menacing iron Oni demon Menpō mask + Castle-Battlement Fortress Kabuto!
        val r = h * 0.088f
        drawMangaFace(headC, f, r, SPARK_AMBER, pose.expressionIntensity, ink, alpha, sil, sf)
        if (!sil) {
            val mask = Path().apply {
                moveTo(headC.x - f * r * 0.5f, headC.y + r * 0.08f)
                lineTo(headC.x + f * r * 1.0f, headC.y + r * 0.12f)
                lineTo(headC.x + f * r * 0.45f, headC.y + r * 1.05f)
                lineTo(headC.x - f * r * 0.65f, headC.y + r * 0.72f)
                close()
            }
            drawPath(mask, IRON_DARK.copy(alpha = alpha), style = Fill)
            drawPath(mask, trimA, style = Stroke(sf))
        }
        // Towering 3-merlon castle tower Kabuto helmet!
        val towerHelm = Path().apply {
            val yB = headC.y - r * 0.35f
            val yT = headC.y - r * 2.25f
            val yM = headC.y - r * 1.55f
            moveTo(headC.x - r * 1.35f, yB)
            lineTo(headC.x - r * 1.25f, yT)
            lineTo(headC.x - r * 0.48f, yT)
            lineTo(headC.x - r * 0.48f, yM)
            lineTo(headC.x + r * 0.48f, yM)
            lineTo(headC.x + r * 0.48f, yT)
            lineTo(headC.x + r * 1.25f, yT)
            lineTo(headC.x + r * 1.35f, yB)
            close()
        }
        drawPath(towerHelm, trimA, style = Fill)
        drawPath(towerHelm, ink, style = Stroke(sw, join = StrokeJoin.Round))

        // Hulking armored gauntleted arm swinging the COLOSSAL SPIKED IRON KANABŌ WAR-CLUB!
        val hand = Offset(shoulder.x + f * cos(pose.frontArmAngle) * h * 0.28f, shoulder.y + sin(pose.frontArmAngle) * h * 0.28f)
        drawSculptedLimb(shoulder, hand, h * 0.068f, h * 0.052f, armorFill, ink, sw)
        drawColossalKanabo(hand, f, pose.weaponAngle, h, trimA, ink, alpha, sil)
    }

    private fun DrawScope.drawColossalKanabo(hand: Offset, f: Float, ang: Float, h: Float, trim: Color, ink: Color, alpha: Float, sil: Boolean) {
        val dx = f * cos(ang)
        val dy = sin(ang)
        val nx = -dy
        val ny = dx
        val gripEnd = Offset(hand.x + dx * h * 0.24f, hand.y + dy * h * 0.24f)
        val clubEnd = Offset(hand.x + dx * h * 0.92f, hand.y + dy * h * 0.92f)
        val sf = (h * 0.009f).coerceAtLeast(1.4f)
        drawSculptedLimb(hand, gripEnd, h * 0.022f, h * 0.026f, trim, ink, sf)
        drawSculptedLimb(gripEnd, clubEnd, h * 0.042f, h * 0.088f, if (sil) INK_SUMI else IRON_DARK.copy(alpha = alpha), ink, sf * 1.4f)
        if (!sil) {
            for (i in 1..5) {
                val frac = i / 5.5f
                val cx = gripEnd.x + (clubEnd.x - gripEnd.x) * frac
                val cy = gripEnd.y + (clubEnd.y - gripEnd.y) * frac
                val w = h * (0.042f + 0.046f * frac)
                drawCircle(trim, h * 0.024f, Offset(cx + nx * w, cy + ny * w))
                drawCircle(trim, h * 0.024f, Offset(cx - nx * w, cy - ny * w))
            }
        }
    }

    // =========================================================================
    // ARCHETYPE 5: QUEEN — ONNA-BUGEISHA BLOSSOM EMPRESS (Articulated Dancer, Twin Katanas & Silk Ribbons!)
    // =========================================================================

    private fun DrawScope.drawOnnaBugeishaEmpress(
        pose: RoninFighterPose,
        cloth: Color,
        shade: Color,
        trim: Color,
        sash: Color,
        h: Float,
        alpha: Float,
    ) {
        val f = pose.facing
        val ink = INK_SUMI.copy(alpha = alpha)
        val sw = (h * 0.013f).coerceAtLeast(2.0f)
        val sf = (h * 0.008f).coerceAtLeast(1.2f)
        val sil = pose.silhouetteOnly
        val fill = if (sil) INK_SUMI else cloth.copy(alpha = alpha)
        val shadeCol = if (sil) INK_SUMI else shade.copy(alpha = alpha)
        val trimA = if (sil) Color.White else GOLD_IMPERIAL.copy(alpha = alpha)
        val sashA = if (sil) INK_SUMI else CRIMSON_SILK.copy(alpha = alpha)

        val hip = Offset(pose.root.x, pose.root.y - h * (0.45f - 0.09f * pose.crouch))
        val shoulder = Offset(hip.x + f * sin(pose.torsoLean) * h * 0.28f, hip.y - cos(pose.torsoLean) * h * 0.28f)
        val headC = Offset(shoulder.x + f * h * 0.03f, shoulder.y - h * 0.105f)
        val wave = sin(pose.sashPhase * 1.6f) * h * 0.085f * pose.cloakBillow
        val wave2 = cos(pose.sashPhase * 1.2f) * h * 0.065f * pose.cloakBillow

        // Sweeping luminous twin phoenix silk obi ribbons dancing fluidly in the night wind!
        for (rIdx in 0..1) {
            val w1 = if (rIdx == 0) wave else -wave2
            val w2 = if (rIdx == 0) -wave2 else wave
            val ribbon = Path().apply {
                moveTo(hip.x - f * h * 0.03f, hip.y)
                cubicTo(
                    hip.x - f * h * 0.30f, hip.y - h * (0.20f - rIdx * 0.10f) + w1,
                    hip.x - f * h * 0.58f, hip.y + h * (0.14f - rIdx * 0.26f) + w2,
                    hip.x - f * h * 0.80f, hip.y - h * (0.04f - rIdx * 0.20f) + w1 * 0.7f,
                )
            }
            drawPath(ribbon, if (sil) INK_SUMI else (if (rIdx == 0) sashA else trimA), style = Stroke(h * (0.046f - rIdx * 0.016f), cap = StrokeCap.Round))
        }

        // Back articulated arm + billowing rear furisode sleeve + REVERSE-GRIP SECOND KATANA!
        val bElbow = Offset(shoulder.x + f * cos(pose.backArmAngle + 0.24f) * h * 0.13f, shoulder.y + sin(pose.backArmAngle + 0.24f) * h * 0.13f)
        val bHand = Offset(bElbow.x + f * cos(pose.backArmAngle - 0.18f) * h * 0.125f, bElbow.y + sin(pose.backArmAngle - 0.18f) * h * 0.125f)
        val bSleeve = Path().apply {
            moveTo(shoulder.x, shoulder.y)
            lineTo(bHand.x, bHand.y)
            quadraticTo((shoulder.x + bHand.x) * 0.5f - f * h * 0.05f, maxOf(shoulder.y, bHand.y) + h * 0.20f, shoulder.x, shoulder.y + h * 0.13f)
            close()
        }
        drawPath(bSleeve, shadeCol, style = Fill)
        drawPath(bSleeve, ink, style = Stroke(sw * 0.82f, join = StrokeJoin.Round))
        drawForgedKatana(bHand, f, pose.offhandWeaponAngle, h * 0.70f, trimA, ink, alpha, h, silhouette = sil)

        // Graceful articulated dancer legs (bent knees + fitted tabi boots!) + sweeping crimson-lined kimono battle skirt!
        val bFoot = Offset(pose.root.x - f * h * 0.20f, pose.root.y)
        val bKnee = Offset((hip.x + bFoot.x) * 0.5f + f * h * 0.055f, (hip.y + bFoot.y) * 0.5f - h * 0.04f)
        val fFoot = Offset(pose.root.x + f * h * 0.21f, pose.root.y)
        val fKnee = Offset((hip.x + fFoot.x) * 0.5f + f * h * 0.075f, (hip.y + fFoot.y) * 0.5f - h * 0.045f)
        drawSculptedLimb(hip, bKnee, h * 0.044f, h * 0.032f, shadeCol, ink, sw)
        drawSculptedLimb(bKnee, bFoot, h * 0.030f, h * 0.020f, if (sil) INK_SUMI else IRON_DARK.copy(alpha = alpha), ink, sw)
        drawSculptedLimb(hip, fKnee, h * 0.046f, h * 0.033f, fill, ink, sw)
        drawSculptedLimb(fKnee, fFoot, h * 0.031f, h * 0.020f, if (sil) INK_SUMI else IRON_DARK.copy(alpha = alpha), ink, sw)

        // Sweeping layered battle kimono hem with gold chrysanthemum trim!
        val skirt = Path().apply {
            moveTo(hip.x - h * 0.068f, hip.y - h * 0.01f)
            lineTo(hip.x + h * 0.068f, hip.y - h * 0.01f)
            quadraticTo(fKnee.x + f * h * 0.08f, fKnee.y + h * 0.06f, fFoot.x + f * h * 0.04f, pose.root.y - h * 0.14f)
            quadraticTo(pose.root.x - f * h * 0.12f, pose.root.y - h * 0.06f + wave * 0.25f, hip.x - f * h * 0.42f, pose.root.y - h * 0.10f + wave * 0.45f)
            close()
        }
        drawPath(skirt, sashA, style = Fill)
        if (!sil) {
            drawPath(skirt, trimA, style = Stroke(sf * 1.7f, join = StrokeJoin.Round))
        }
        drawPath(skirt, ink, style = Stroke(sw, join = StrokeJoin.Round))

        // Slender sculpted Empress battle kimono torso + wide brocade obi & crimson collar
        val torso = Path().apply {
            moveTo(shoulder.x - h * 0.072f, shoulder.y)
            lineTo(shoulder.x + h * 0.072f, shoulder.y)
            lineTo(hip.x + h * 0.056f, hip.y + h * 0.02f)
            lineTo(hip.x - h * 0.056f, hip.y + h * 0.02f)
            close()
        }
        drawPath(torso, fill, style = Fill)
        if (!sil) {
            drawLine(sashA, Offset(shoulder.x - f * h * 0.035f, shoulder.y + h * 0.01f), Offset(hip.x + f * h * 0.035f, hip.y - h * 0.03f), strokeWidth = h * 0.024f, cap = StrokeCap.Round)
            drawLine(trimA, Offset(hip.x - h * 0.068f, hip.y - h * 0.015f), Offset(hip.x + h * 0.068f, hip.y - h * 0.015f), strokeWidth = h * 0.046f)
        }
        drawPath(torso, ink, style = Stroke(sw, join = StrokeJoin.Round))

        // Long sweeping ink-black anime hair + gleaming golden crescent Mikazuki diadem & kanzashi tassels!
        val r = h * 0.076f
        val hair = Path().apply {
            moveTo(headC.x + f * r * 0.65f, headC.y - r * 0.72f)
            quadraticTo(headC.x - f * r * 0.65f, headC.y - r * 1.48f, headC.x - f * r * 1.65f, headC.y - r * 0.45f)
            cubicTo(headC.x - f * r * 3.2f, headC.y + r * 0.35f + wave, headC.x - f * r * 4.2f, headC.y + r * 1.75f - wave, headC.x - f * r * 3.0f, headC.y + r * 2.95f)
            quadraticTo(headC.x - f * r * 1.5f, headC.y + r * 1.30f, headC.x - f * r * 0.55f, headC.y + r * 0.40f)
            close()
        }
        drawPath(hair, if (sil) INK_SUMI else Color(0xFF13161D).copy(alpha = alpha), style = Fill)
        drawPath(hair, ink, style = Stroke(sf, join = StrokeJoin.Round))
        drawMangaFace(headC, f, r, GOLD_LIGHT, pose.expressionIntensity, ink, alpha, sil, sf)

        // Golden imperial crescent moon & 3-spire kanzashi crown!
        val diadem = Path().apply {
            moveTo(headC.x - r * 0.98f, headC.y - r * 0.65f)
            lineTo(headC.x - r * 1.25f, headC.y - r * 2.05f)
            lineTo(headC.x - r * 0.30f, headC.y - r * 1.18f)
            lineTo(headC.x, headC.y - r * 2.55f)
            lineTo(headC.x + r * 0.30f, headC.y - r * 1.18f)
            lineTo(headC.x + r * 1.25f, headC.y - r * 2.05f)
            lineTo(headC.x + r * 0.98f, headC.y - r * 0.65f)
            close()
        }
        drawPath(diadem, trimA, style = Fill)
        drawPath(diadem, ink, style = Stroke(sf, join = StrokeJoin.Round))
        if (!sil) {
            drawCircle(CRIMSON_SILK.copy(alpha = alpha), r * 0.24f, Offset(headC.x, headC.y - r * 1.12f))
        }

        // Front articulated arm + dramatic sweeping Furisode silk sleeve + PRIMARY curved Katana!
        val fElbow = Offset(shoulder.x + f * cos(pose.frontArmAngle - 0.16f) * h * 0.135f, shoulder.y + sin(pose.frontArmAngle - 0.16f) * h * 0.135f)
        val fHand = Offset(fElbow.x + f * cos(pose.frontArmAngle + 0.14f) * h * 0.135f, fElbow.y + sin(pose.frontArmAngle + 0.14f) * h * 0.135f)
        val sleeve = Path().apply {
            moveTo(shoulder.x, shoulder.y)
            lineTo(fHand.x, fHand.y)
            quadraticTo((shoulder.x + fHand.x) * 0.5f, maxOf(shoulder.y, fHand.y) + h * 0.22f, shoulder.x, shoulder.y + h * 0.15f)
            close()
        }
        drawPath(sleeve, fill, style = Fill)
        if (!sil) {
            drawLine(sashA, Offset(shoulder.x, shoulder.y + h * 0.13f), Offset((shoulder.x + fHand.x) * 0.5f, maxOf(shoulder.y, fHand.y) + h * 0.16f), strokeWidth = sf * 1.8f, cap = StrokeCap.Round)
        }
        drawPath(sleeve, ink, style = Stroke(sw * 0.85f, join = StrokeJoin.Round))
        drawForgedKatana(fHand, f, pose.weaponAngle, h * 0.74f, trimA, ink, alpha, h, silhouette = sil)
        if (sash.alpha < -1f) drawCircle(Color.Transparent, 1f, hip)
    }

    // =========================================================================
    // ARCHETYPE 6: KING — SUPREME SHOGUN (Enormous Imperial Cape, Solar Crown & Colossal Ōdachi!)
    // =========================================================================

    private fun DrawScope.drawSupremeShogun(
        pose: RoninFighterPose,
        cloth: Color,
        shade: Color,
        trim: Color,
        sash: Color,
        h: Float,
        alpha: Float,
    ) {
        val f = pose.facing
        val ink = INK_SUMI.copy(alpha = alpha)
        val sw = (h * 0.015f).coerceAtLeast(2.3f)
        val sf = (h * 0.009f).coerceAtLeast(1.4f)
        val sil = pose.silhouetteOnly
        val fill = if (sil) INK_SUMI else cloth.copy(alpha = alpha)
        val shadeCol = if (sil) INK_SUMI else shade.copy(alpha = alpha)
        val trimA = if (sil) Color.White else GOLD_IMPERIAL.copy(alpha = alpha)
        val capeCol = if (sil) INK_SUMI else sash.copy(alpha = alpha)

        // Tallest commanding silhouette (`1.12×`)!
        val hip = Offset(pose.root.x, pose.root.y - h * (0.46f - 0.10f * pose.crouch))
        val shoulder = Offset(hip.x + f * sin(pose.torsoLean) * h * 0.34f, hip.y - cos(pose.torsoLean) * h * 0.34f)
        val headC = Offset(shoulder.x + f * h * 0.03f, shoulder.y - h * 0.105f)
        val wave = sin(pose.sashPhase * 1.1f) * h * 0.08f * pose.cloakBillow

        // ENORMOUS SWEEPING IMPERIAL JINBAORI ROYAL CAPE filling the entire rear silhouette!
        val grandCape = Path().apply {
            moveTo(shoulder.x - f * h * 0.05f, shoulder.y - h * 0.02f)
            cubicTo(shoulder.x - f * h * 0.42f, shoulder.y - h * 0.10f + wave, hip.x - f * h * 0.68f, hip.y + h * 0.04f - wave, pose.root.x - f * h * 0.72f, pose.root.y - h * 0.04f + wave * 0.5f)
            quadraticTo(pose.root.x - f * h * 0.34f, pose.root.y + h * 0.02f - wave * 0.4f, hip.x - f * h * 0.04f, pose.root.y - h * 0.08f)
            close()
        }
        drawPath(grandCape, capeCol, style = Fill)
        if (!sil) {
            drawPath(grandCape, trimA, style = Stroke(sf * 2.2f, join = StrokeJoin.Round))
        }
        drawPath(grandCape, ink, style = Stroke(sw, join = StrokeJoin.Round))

        // Sovereign golden solar aura disc behind Shogun's shoulders!
        if (!sil) {
            drawCircle(GOLD_IMPERIAL.copy(alpha = 0.24f * alpha), h * 0.32f, Offset(shoulder.x, headC.y))
            drawCircle(GOLD_LIGHT.copy(alpha = 0.55f * alpha), h * 0.25f, Offset(shoulder.x, headC.y), style = Stroke(sf * 1.4f))
        }

        // Wide royal Hakama legs + gilded greaves
        val bFoot = Offset(pose.root.x - f * h * 0.22f, pose.root.y)
        val fFoot = Offset(pose.root.x + f * h * 0.22f, pose.root.y)
        drawSculptedLimb(hip, bFoot, h * 0.072f, h * 0.045f, shadeCol, ink, sw)
        drawSculptedLimb(hip, fFoot, h * 0.076f, h * 0.045f, fill, ink, sw)

        // Gold-laced imperial Shogun armor torso
        drawSculptedLimb(shoulder, hip, h * 0.125f, h * 0.095f, fill, ink, sw)
        if (!sil) {
            drawLine(trimA, Offset(shoulder.x - f * h * 0.05f, shoulder.y), Offset(hip.x + f * h * 0.05f, hip.y), strokeWidth = h * 0.026f)
            drawLine(capeCol, Offset(hip.x - h * 0.10f, hip.y - h * 0.02f), Offset(hip.x + h * 0.10f, hip.y - h * 0.02f), strokeWidth = h * 0.048f)
        }

        // Commanding Shogun visage + GIANT RADIANT SOLAR-ANTLER SHOGUN KABUTO!
        val r = h * 0.088f
        drawMangaFace(headC, f, r, GOLD_LIGHT, pose.expressionIntensity, ink, alpha, sil, sf)
        val helm = Path().apply {
            moveTo(headC.x - f * r * 1.35f, headC.y + r * 0.12f)
            quadraticTo(headC.x - f * r * 1.25f, headC.y - r * 1.35f, headC.x + f * r * 1.25f, headC.y - r * 0.25f)
            lineTo(headC.x - f * r * 1.50f, headC.y + r * 0.72f)
            close()
        }
        drawPath(helm, fill, style = Fill)
        drawPath(helm, ink, style = Stroke(sw, join = StrokeJoin.Round))
        // Giant radiant imperial golden sun-antler crest!
        val antlers = Path().apply {
            moveTo(headC.x - r * 0.95f, headC.y - r * 0.90f)
            lineTo(headC.x - r * 2.15f, headC.y - r * 2.85f)
            lineTo(headC.x - r * 0.45f, headC.y - r * 1.65f)
            lineTo(headC.x, headC.y - r * 3.15f)
            lineTo(headC.x + r * 0.45f, headC.y - r * 1.65f)
            lineTo(headC.x + r * 2.15f, headC.y - r * 2.85f)
            lineTo(headC.x + r * 0.95f, headC.y - r * 0.90f)
            close()
        }
        drawPath(antlers, trimA, style = Fill)
        drawPath(antlers, ink, style = Stroke(sf, join = StrokeJoin.Round))
        if (!sil) {
            drawCircle(CRIMSON_SILK.copy(alpha = alpha), r * 0.42f, Offset(headC.x, headC.y - r * 1.48f))
            drawCircle(trimA, r * 0.42f, Offset(headC.x, headC.y - r * 1.48f), style = Stroke(sf))
        }

        // Front armored arm gripping the COLOSSAL TWO-HANDED ŌDACHI GREATSWORD!
        val fHand = Offset(shoulder.x + f * cos(pose.frontArmAngle) * h * 0.26f, shoulder.y + sin(pose.frontArmAngle) * h * 0.26f)
        drawSculptedLimb(shoulder, fHand, h * 0.052f, h * 0.036f, fill, ink, sw)
        drawForgedKatana(fHand, f, pose.weaponAngle, h * 1.08f, trimA, ink, alpha, h, isOdachi = true, silhouette = sil)
        if (trim.alpha < -1f) drawCircle(Color.Transparent, 1f, hip)
    }

    // =========================================================================
    // SHARED ANATOMICAL FACE, LIMB & KATANA HELPERS
    // =========================================================================

    private fun DrawScope.drawMangaFace(
        headC: Offset,
        f: Float,
        r: Float,
        irisColor: Color,
        intensity: Float,
        ink: Color,
        alpha: Float,
        sil: Boolean,
        sf: Float,
    ) {
        val face = Path().apply {
            moveTo(headC.x - f * r * 0.85f, headC.y - r * 0.85f)
            quadraticTo(headC.x + f * r * 0.45f, headC.y - r * 1.05f, headC.x + f * r * 0.92f, headC.y - r * 0.25f)
            lineTo(headC.x + f * r * 0.88f, headC.y + r * 0.48f)
            lineTo(headC.x + f * r * 0.42f, headC.y + r * 1.05f)
            lineTo(headC.x - f * r * 0.58f, headC.y + r * 0.72f)
            close()
        }
        drawPath(face, if (sil) INK_SUMI else SKIN_WARM.copy(alpha = alpha), style = Fill)
        if (!sil) {
            val eyeX = headC.x + f * r * 0.44f
            val eyeY = headC.y - r * 0.04f
            val eye = Path().apply {
                moveTo(eyeX - f * r * 0.24f, eyeY - r * 0.08f)
                lineTo(eyeX + f * r * 0.28f, eyeY - r * 0.02f)
                lineTo(eyeX + f * r * 0.18f, eyeY + r * 0.12f)
                lineTo(eyeX - f * r * 0.20f, eyeY + r * 0.08f)
                close()
            }
            drawPath(eye, Color.White.copy(alpha = alpha), style = Fill)
            drawCircle(irisColor.copy(alpha = alpha), r * 0.085f, Offset(eyeX + f * r * 0.08f, eyeY + r * 0.03f))
            drawLine(ink, Offset(eyeX - f * r * 0.30f, eyeY - r * 0.22f), Offset(eyeX + f * r * 0.32f, eyeY - r * 0.10f), strokeWidth = sf * 1.45f, cap = StrokeCap.Round)
            if (intensity > 0.6f) {
                drawSteelGlint(Offset(eyeX + f * r * 0.12f, eyeY), r * 0.46f * intensity, alpha * intensity, irisColor)
            }
        }
        drawPath(face, ink, style = Stroke(sf * 1.3f, join = StrokeJoin.Round))
    }

    private fun DrawScope.drawSculptedLimb(a: Offset, b: Offset, rA: Float, rB: Float, fill: Color, ink: Color, sw: Float) {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len
        val p = Path().apply {
            moveTo(a.x + nx * rA, a.y + ny * rA)
            lineTo(b.x + nx * rB, b.y + ny * rB)
            lineTo(b.x - nx * rB, b.y - ny * rB)
            lineTo(a.x - nx * rA, a.y - ny * rA)
            close()
        }
        drawPath(p, fill, style = Fill)
        drawPath(p, ink, style = Stroke(sw, join = StrokeJoin.Round))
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
        val dx = facing * cos(angle)
        val dy = sin(angle)
        val nx = -dy
        val ny = dx
        val hiltBack = Offset(hand.x - dx * h * (if (isOdachi) 0.24f else 0.14f), hand.y - dy * h * (if (isOdachi) 0.24f else 0.14f))
        val tip = Offset(hand.x + dx * length, hand.y + dy * length)
        val mid = Offset((hand.x + tip.x) * 0.5f + nx * length * 0.095f, (hand.y + tip.y) * 0.5f + ny * length * 0.095f)
        val hw = h * (if (isOdachi) 0.028f else 0.018f)
        val sf = (h * 0.008f).coerceAtLeast(1.3f)

        drawSculptedLimb(hiltBack, hand, h * 0.015f, h * 0.017f, if (silhouette) INK_SUMI else IRON_DARK.copy(alpha = alpha), ink, sf)
        val blade = Path().apply {
            moveTo(hand.x + nx * hw, hand.y + ny * hw)
            quadraticTo(mid.x + nx * hw * 1.1f, mid.y + ny * hw * 1.1f, tip.x, tip.y)
            quadraticTo(mid.x - nx * hw * 0.85f, mid.y - ny * hw * 0.85f, hand.x - nx * hw * 0.9f, hand.y - ny * hw * 0.9f)
            close()
        }
        drawPath(blade, if (silhouette) INK_SUMI else STEEL_BRIGHT.copy(alpha = alpha), style = Fill)
        if (!silhouette) {
            val ridge = Path().apply { moveTo(hand.x, hand.y); quadraticTo(mid.x, mid.y, tip.x, tip.y) }
            drawPath(ridge, (if (isOdachi) trim else STEEL_SHADE).copy(alpha = 0.62f * alpha), style = Stroke(sf * 0.9f))
        }
        drawPath(blade, ink, style = Stroke(sf * 1.15f, join = StrokeJoin.Round))
        val gw = h * (if (isOdachi) 0.048f else 0.032f)
        drawLine(ink, Offset(hand.x - nx * gw, hand.y - ny * gw), Offset(hand.x + nx * gw, hand.y + ny * gw), strokeWidth = h * 0.024f, cap = StrokeCap.Round)
        drawLine(trim, Offset(hand.x - nx * gw * 0.85f, hand.y - ny * gw * 0.85f), Offset(hand.x + nx * gw * 0.85f, hand.y + ny * gw * 0.85f), strokeWidth = h * 0.014f, cap = StrokeCap.Round)
    }

    // =========================================================================
    // DEDICATED ANIME / MANGA ELEMENTAL VFX (Aikidō, Spear Cone, Onmyōji Beam, Dragon!)
    // =========================================================================

    /** Swirling circular Aikidō *Ki* redirection flow-spiral! */
    fun DrawScope.drawAikidoKiSpiral(center: Offset, radius: Float, phase: Float, alpha: Float) {
        if (alpha <= 0.03f) return
        for (arm in 0..2) {
            val baseA = phase * 5.2f + arm * (2f * PI.toFloat() / 3f)
            val spiral = Path()
            for (s in 0..16) {
                val u = s / 16f
                val a = baseA + u * 2.5f
                val r = radius * (0.20f + 0.80f * u)
                val x = center.x + cos(a) * r
                val y = center.y + sin(a) * r
                if (s == 0) spiral.moveTo(x, y) else spiral.lineTo(x, y)
            }
            drawPath(spiral, AIKIDO_CYAN.copy(alpha = 0.72f * alpha), style = Stroke(radius * 0.11f, cap = StrokeCap.Round))
            drawPath(spiral, STEEL_BRIGHT.copy(alpha = 0.92f * alpha), style = Stroke(radius * 0.042f, cap = StrokeCap.Round))
        }
    }

    /** Supersonic drilling spiral wind-cone wrapping the Knight's charging *Yari* spear! */
    fun DrawScope.drawSpearVortexCone(tip: Offset, facing: Float, length: Float, radius: Float, phase: Float, accent: Color, alpha: Float) {
        if (alpha <= 0.03f) return
        // Outer conical piercing shockwave shell!
        val cone = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(tip.x - facing * length, tip.y - radius)
            lineTo(tip.x - facing * length * 0.82f, tip.y)
            lineTo(tip.x - facing * length, tip.y + radius)
            close()
        }
        drawPath(cone, accent.copy(alpha = 0.24f * alpha), style = Fill)
        drawPath(cone, STEEL_BRIGHT.copy(alpha = 0.80f * alpha), style = Stroke(radius * 0.08f, join = StrokeJoin.Round))
        // Drilling helical wind rings!
        for (i in 1..4) {
            val frac = i / 4.5f
            val rx = tip.x - facing * length * frac
            val rr = radius * frac * 0.85f
            val w = rr * 0.32f
            drawOval(
                color = (if (i % 2 == 0) accent else STEEL_BRIGHT).copy(alpha = (0.90f - frac * 0.35f) * alpha),
                topLeft = Offset(rx - w, tip.y - rr + sin(phase * 10f + i) * 3f),
                size = Size(w * 2f, rr * 2f),
                style = Stroke(radius * 0.075f),
            )
        }
    }

    /** Spinning hexagonal *Seiman* magic circle + Towering Vertical Spirit-Lightning Pillar for **Bishop**! */
    fun DrawScope.drawOnmyojiSpiritPillar(
        centerX: Float,
        panelTop: Float,
        groundY: Float,
        beamWidth: Float,
        u: Float,
        alpha: Float,
    ) {
        if (alpha <= 0.02f) return
        val half = beamWidth * 0.5f
        // Ground glowing magic seal ellipse!
        drawOval(JADE_CHI.copy(alpha = 0.45f * alpha), Offset(centerX - beamWidth * 0.92f, groundY - beamWidth * 0.16f), Size(beamWidth * 1.84f, beamWidth * 0.32f))
        drawOval(GOLD_LIGHT.copy(alpha = 0.90f * alpha), Offset(centerX - beamWidth * 0.78f, groundY - beamWidth * 0.12f), Size(beamWidth * 1.56f, beamWidth * 0.24f), style = Stroke(3.2f))

        // Towering vertical sky-to-earth spirit beam column!
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, JADE_CHI.copy(alpha = 0.72f * alpha), STEEL_BRIGHT.copy(alpha = 0.96f * alpha), JADE_CHI.copy(alpha = 0.72f * alpha), Color.Transparent),
                startX = centerX - half * 1.45f,
                endX = centerX + half * 1.45f,
            ),
            topLeft = Offset(centerX - half * 1.45f, panelTop - 16f),
            size = Size(beamWidth * 2.90f, groundY - panelTop + 20f),
        )
        // Twin spiralling golden runes climbing up the spirit pillar!
        for (helix in intArrayOf(-1, 1)) {
            val path = Path()
            for (k in 0..18) {
                val frac = k / 18f
                val y = groundY - (groundY - panelTop) * frac
                val x = centerX + sin(frac * PI * 4.0 + u * 14.0).toFloat() * half * 0.85f * helix
                if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, GOLD_LIGHT.copy(alpha = 0.92f * alpha), style = Stroke(beamWidth * 0.06f, cap = StrokeCap.Round))
        }
    }

    /** Sacred spinning *Seiman* magic circle locking onto defender for **Bishop**! */
    fun DrawScope.drawChiMandalaShield(center: Offset, radius: Float, phase: Float, crackProgress: Float, alpha: Float) {
        if (alpha <= 0.02f || radius <= 2f) return
        drawCircle(
            Brush.radialGradient(listOf(JADE_CHI.copy(alpha = 0.28f * alpha), Color.Transparent), center = center, radius = radius * 1.15f),
            radius * 1.15f, center,
        )
        drawCircle(JADE_CHI.copy(alpha = 0.90f * alpha), radius, center, style = Stroke(radius * 0.07f))
        drawCircle(GOLD_IMPERIAL.copy(alpha = 0.80f * alpha), radius * 0.78f, center, style = Stroke(radius * 0.036f))
        // Classic 5-pointed Onmyōji Seiman star inside the circle!
        val star = Path()
        for (i in 0..5) {
            val idx = (i * 2) % 5
            val a = phase * 0.7f + idx * (2f * PI.toFloat() / 5f) - PI.toFloat() / 2f
            val px = center.x + cos(a) * radius * 0.76f
            val py = center.y + sin(a) * radius * 0.76f
            if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
        }
        drawPath(star, GOLD_LIGHT.copy(alpha = 0.86f * alpha), style = Stroke(radius * 0.042f, join = StrokeJoin.Miter))
        if (crackProgress > 0.02f) {
            val c = crackProgress.coerceIn(0f, 1f)
            for (k in 0 until 6) {
                val a = k * 60.0 * PI / 180.0 + 0.3
                val crack = Path().apply {
                    moveTo(center.x, center.y)
                    lineTo(center.x + cos(a + 0.16).toFloat() * radius * 0.5f * c, center.y + sin(a + 0.16).toFloat() * radius * 0.5f * c)
                    lineTo(center.x + cos(a - 0.10).toFloat() * radius * c, center.y + sin(a - 0.10).toFloat() * radius * c)
                }
                drawPath(crack, STEEL_BRIGHT.copy(alpha = 0.95f * alpha), style = Stroke(radius * 0.045f, cap = StrokeCap.Round))
            }
        }
    }

    /**
     * Blooming 8-petal *Ukiyo-e* **Crimson Lotus Supernova** unfurling at the climax of
     * the **Queen's** moonlit ribbon dance (*Guren Ōbu*)!
     */
    fun DrawScope.drawCrimsonLotusSupernova(center: Offset, radius: Float, u: Float, alpha: Float) {
        if (alpha <= 0.02f || radius <= 2f) return
        val fade = (1f - u).coerceIn(0f, 1f)
        val bloom = sin((u * 1.15f).coerceAtMost(1f) * PI).toFloat().coerceIn(0f, 1f)

        // Radiant crimson-gold lotus halo behind the unfurling petals!
        drawCircle(
            Brush.radialGradient(
                listOf(GOLD_LIGHT.copy(alpha = 0.65f * fade), CRIMSON_SILK.copy(alpha = 0.42f * fade), Color.Transparent),
                center = center,
                radius = radius * (0.95f + 0.55f * u),
            ),
            radius * (0.95f + 0.55f * u),
            center,
        )
        // 8 layered calligraphic lotus petals rotating & opening radially!
        for (i in 0 until 8) {
            val deg = i * 45f + u * 52f
            val petalLen = radius * (0.58f + 0.52f * u)
            val petalW = radius * (0.24f * (0.65f + 0.35f * bloom))
            rotate(deg, center) {
                val p = Path().apply {
                    moveTo(center.x, center.y - radius * 0.10f)
                    cubicTo(center.x - petalW, center.y - petalLen * 0.45f, center.x - petalW * 0.72f, center.y - petalLen * 0.88f, center.x, center.y - petalLen)
                    cubicTo(center.x + petalW * 0.72f, center.y - petalLen * 0.88f, center.x + petalW, center.y - petalLen * 0.45f, center.x, center.y - radius * 0.10f)
                    close()
                }
                val col = if (i % 2 == 0) CRIMSON_SILK else PETAL_BLUSH
                drawPath(p, col.copy(alpha = 0.68f * fade), style = Fill)
                drawPath(p, GOLD_LIGHT.copy(alpha = 0.88f * fade), style = Stroke(width = (radius * 0.024f * fade).coerceAtLeast(1.4f), join = StrokeJoin.Round))
                drawPath(p, INK_SUMI.copy(alpha = 0.55f * fade), style = Stroke(width = 1.2f, join = StrokeJoin.Round))
            }
        }
        drawCircle(GOLD_IMPERIAL.copy(alpha = 0.86f * fade), radius * (0.34f + 0.82f * u), center, style = Stroke(radius * 0.036f * fade))
    }

    /** Coiling **Golden *Sumi-e* Sky Dragon** roaring across the panel for **King**! */
    fun DrawScope.drawSumiGoldenDragon(start: Offset, end: Offset, amplitude: Float, accent: Color, alpha: Float, phase: Float) {
        if (alpha <= 0.03f) return
        val dx = end.x - start.x
        val dy = end.y - start.y
        val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len
        val body = Path()
        for (i in 0..18) {
            val u = i / 18f
            val env = sin(u * PI).toFloat()
            val wave = sin(u * PI * 2.5 - phase * 6.0).toFloat() * amplitude * (0.35f + 0.65f * env)
            val px = start.x + dx * u + nx * wave
            val py = start.y + dy * u + ny * wave
            if (i == 0) body.moveTo(px, py) else body.lineTo(px, py)
        }
        drawPath(body, INK_SUMI.copy(alpha = 0.78f * alpha), style = Stroke(amplitude * 0.64f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(body, accent.copy(alpha = 0.92f * alpha), style = Stroke(amplitude * 0.36f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(body, GOLD_LIGHT.copy(alpha = 0.94f * alpha), style = Stroke(amplitude * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val head = Path().apply {
            val s = amplitude * 0.65f
            val ux = dx / len
            val uy = dy / len
            moveTo(end.x + ux * s, end.y + uy * s)
            lineTo(end.x - ux * s * 0.35f + nx * s * 0.68f, end.y - uy * s * 0.35f + ny * s * 0.68f)
            lineTo(end.x - ux * s * 0.75f, end.y - uy * s * 0.75f)
            lineTo(end.x - ux * s * 0.25f - nx * s * 0.62f, end.y - uy * s * 0.25f - ny * s * 0.62f)
            close()
        }
        drawPath(head, accent.copy(alpha = 0.96f * alpha), style = Fill)
        drawPath(head, INK_SUMI.copy(alpha = 0.90f * alpha), style = Stroke(amplitude * 0.08f, join = StrokeJoin.Round))
        drawCircle(STEEL_BRIGHT.copy(alpha = alpha), amplitude * 0.11f, Offset(end.x + nx * amplitude * 0.15f, end.y + ny * amplitude * 0.15f))
    }

    // =========================================================================
    // MANGA CINEMATOGRAPHY PRIMITIVES (Speed Lines, Screentone, Sparks, Debris)
    // =========================================================================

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
        horizontalOnly: Boolean = false,
    ) {
        if (alpha <= 0.02f) return
        if (horizontalOnly) {
            for (i in 0 until lineCount) {
                val h = ((i * 2654435761L + seed * 131L) ushr 16).toInt() and 0xFFFF
                val y = panelTop + ((i + 0.5f) / lineCount) * panelHeight
                val w = (panelHeight * (0.005f + ((h ushr 6) % 10) * 0.0012f)).coerceAtLeast(1.3f)
                val xStart = panelLeft + ((h % 35) / 100f) * panelWidth
                drawLine(color.copy(alpha = alpha * (0.45f + ((h ushr 3) % 55) / 100f)), Offset(xStart, y), Offset(panelLeft + panelWidth, y), strokeWidth = w, cap = StrokeCap.Round)
            }
            return
        }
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
            drawLine(color.copy(alpha = alpha * (0.45f + ((h ushr 2) % 55) / 100f)), Offset(sx, sy), Offset(ex, ey), strokeWidth = strokeW, cap = StrokeCap.Round)
        }
    }

    fun DrawScope.drawMangaScreentoneEdge(left: Float, top: Float, width: Float, bandHeight: Float, fromTop: Boolean, color: Color, alpha: Float) {
        if (alpha <= 0.02f) return
        val step = (bandHeight * 0.25f).coerceAtLeast(9f)
        for (r in 0 until 4) {
            val frac = r / 4f
            val y = if (fromTop) top + (r + 0.6f) * step else top + bandHeight - (r + 0.6f) * step
            val dotR = step * (0.24f * (1f - frac * 0.72f))
            var x = left + (if (r % 2 == 1) step * 0.5f else 0f) + step * 0.5f
            while (x < left + width) {
                drawCircle(color.copy(alpha = alpha * (1f - frac * 0.65f)), dotR, Offset(x, y))
                x += step
            }
        }
    }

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
            val a0 = startAngle + sweepAngle * (i / steps.toFloat())
            val a1 = startAngle + sweepAngle * ((i + 1) / steps.toFloat())
            val p0 = Offset(pivot.x + cos(a0) * radius, pivot.y + sin(a0) * radius)
            val p1 = Offset(pivot.x + cos(a1) * radius, pivot.y + sin(a1) * radius)
            val taper = ((i + 1) / steps.toFloat()).let { it * it }
            drawLine(INK_SUMI.copy(alpha = alpha * 0.62f * taper), p0, p1, strokeWidth = maxWidth * 1.18f * taper, cap = StrokeCap.Round)
            drawLine(color.copy(alpha = alpha * 0.84f * taper), p0, p1, strokeWidth = maxWidth * 0.90f * taper, cap = StrokeCap.Round)
            drawLine(coreColor.copy(alpha = alpha * 0.98f * taper), p0, p1, strokeWidth = maxWidth * 0.36f * taper, cap = StrokeCap.Round)
        }
        if (addInkSplatters) {
            for (k in 0 until 7) {
                val a = startAngle + sweepAngle * (0.45f + k * 0.08f)
                val sp = radius * (1.06f + (k % 3) * 0.09f)
                drawCircle(INK_SUMI.copy(alpha = alpha * 0.72f), maxWidth * (0.14f + (k % 2) * 0.08f), Offset(pivot.x + cos(a) * sp, pivot.y + sin(a) * sp))
            }
        }
    }

    fun DrawScope.drawBallisticSparks(origin: Offset, t: Float, count: Int, scale: Float, seed: Int, accentTint: Color = SPARK_AMBER) {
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
            val pt = (t - 0.07f).coerceAtLeast(0f)
            val tx = origin.x + vx * pt
            val ty = origin.y + vy * pt + 0.5f * g * pt * pt
            drawLine((if (t < 0.36f) SPARK_HOT else accentTint).copy(alpha = fade * 0.96f), Offset(tx, ty), Offset(x, y), strokeWidth = (scale * (0.024f * fade + 0.008f)).coerceAtLeast(1.8f), cap = StrokeCap.Round)
        }
    }

    fun DrawScope.drawGroundFractureAndDebris(origin: Offset, t: Float, scale: Float) {
        val fade = (1f - t).coerceIn(0f, 1f)
        if (fade <= 0.03f) return
        for (i in 0 until 9) {
            val a = (i * 40.0 + 10.0) * PI / 180.0
            val r1 = scale * (0.38f + 0.22f * t)
            val r2 = scale * (0.72f + 0.48f * t)
            val crack = Path().apply {
                moveTo(origin.x, origin.y)
                lineTo(origin.x + cos(a + 0.14).toFloat() * r1, origin.y + sin(a + 0.14).toFloat() * r1 * 0.26f)
                lineTo(origin.x + cos(a - 0.08).toFloat() * r2, origin.y + sin(a - 0.08).toFloat() * r2 * 0.26f)
            }
            drawPath(crack, INK_SUMI.copy(alpha = 0.88f * fade), style = Stroke(scale * 0.028f, cap = StrokeCap.Round))
        }
        val g = scale * 2.6f
        for (i in 0 until 18) {
            val a = (i * 20.0 + 12.0) * PI / 180.0
            val vx = cos(a).toFloat() * scale * (0.38f + (i % 4) * 0.22f)
            val vy = -scale * (1.05f + (i % 3) * 0.34f)
            val x = origin.x + vx * t
            val y = origin.y + vy * t + 0.5f * g * t * t
            val r = scale * (0.032f + (i % 3) * 0.016f)
            rotate(t * 290f + i * 40f, Offset(x, y)) {
                drawRect(if (i % 2 == 0) Color(0xFFDAD2C1).copy(alpha = fade) else IRON_DARK.copy(alpha = fade), Offset(x - r, y - r * 0.75f), Size(r * 2f, r * 1.5f))
                drawRect(INK_SUMI.copy(alpha = fade), Offset(x - r, y - r * 0.75f), Size(r * 2f, r * 1.5f), style = Stroke(1.9f))
            }
        }
    }

    fun DrawScope.drawDriftingPetals(origin: Offset, t: Float, facing: Float, count: Int, scale: Float) {
        val fade = (1f - (t - 0.55f).coerceAtLeast(0f) * 2.2f).coerceIn(0f, 1f)
        if (fade <= 0.02f) return
        for (i in 0 until count) {
            val phase = i * 1.43f
            val px = origin.x + facing * scale * (0.12f + 1.05f * t) + cos(t * 6.5f + phase) * scale * 0.34f
            val py = origin.y - scale * 0.32f * sin(t * PI).toFloat() + sin(t * 5f + phase) * scale * 0.22f + (i % 5 - 2) * scale * 0.14f
            val r = scale * (0.036f + (i % 3) * 0.010f)
            rotate(t * 240f + i * 52f, Offset(px, py)) {
                val petal = Path().apply {
                    moveTo(px - r, py); quadraticTo(px, py - r * 0.75f, px + r, py); quadraticTo(px, py + r * 0.75f, px - r, py); close()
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
            moveTo(center.x, center.y - radius); lineTo(center.x + inner, center.y - inner)
            lineTo(center.x + radius, center.y); lineTo(center.x + inner, center.y + inner)
            lineTo(center.x, center.y + radius); lineTo(center.x - inner, center.y + inner)
            lineTo(center.x - radius, center.y); lineTo(center.x - inner, center.y - inner)
            close()
        }
        drawPath(star, tint.copy(alpha = 0.96f * alpha), style = Fill)
    }

    fun DrawScope.drawImpactBurst(center: Offset, t: Float, accent: Color, scale: Float, ringScale: Float = 0.75f) {
        val fade = (1f - t).coerceIn(0f, 1f)
        if (fade <= 0.02f) return
        drawCircle(
            Brush.radialGradient(listOf(STEEL_BRIGHT.copy(alpha = 0.88f * fade), accent.copy(alpha = 0.46f * fade), Color.Transparent), center = center, radius = scale * (0.42f + 0.62f * t)),
            scale * (0.42f + 0.62f * t), center,
        )
        drawCircle(accent.copy(alpha = 0.84f * fade), scale * (0.24f + ringScale * t), center, style = Stroke(scale * 0.044f * fade))
    }
}
