#include "ronin_fight.h"
#include "piece_painter.h"

#include <QFont>
#include <QFontMetricsF>
#include <QLinearGradient>
#include <QPainterPath>
#include <QRadialGradient>

#include <algorithm>
#include <cmath>
#include <cstdint>

namespace reti {
namespace {

constexpr qreal kPi = 3.14159265358979323846;

inline QColor withAlpha(QColor c, qreal a) {
    c.setAlphaF(std::clamp(a, 0.0, 1.0));
    return c;
}

inline qreal clamp01(qreal v) { return std::clamp(v, 0.0, 1.0); }

// Palette constants matching RoninFighterRenderer.kt verbatim.
const QColor INK_SUMI(0x10, 0x13, 0x16);
const QColor INK_WASH(0x23, 0x2B, 0x2E);
const QColor PAPER_WARM(0xF7, 0xF1, 0xE2);
const QColor PAPER_MIST(0xE3, 0xE9, 0xDF);
const QColor STEEL_BRIGHT(0xFF, 0xFF, 0xFF);
const QColor STEEL_EDGE(0xD6, 0xE5, 0xF7);
const QColor STEEL_SHADE(0x7A, 0x8F, 0xA6);
const QColor SPARK_HOT(0xFF, 0xF7, 0xCF);
const QColor SPARK_AMBER(0xF4, 0x9A, 0x2E);
const QColor AIKIDO_CYAN(0x39, 0xB7, 0xD6);
const QColor CRIMSON_SILK(0xC4, 0x32, 0x2B);
const QColor JADE_SILK(0x23, 0x66, 0x47);
const QColor JADE_CHI(0x3F, 0xD4, 0x8E);
const QColor GOLD_IMPERIAL(0xD9, 0xA6, 0x43);
const QColor GOLD_LIGHT(0xFF, 0xE5, 0x9E);
const QColor PETAL_CREAM(0xFF, 0xF5, 0xE4);
const QColor PETAL_BLUSH(0xF0, 0x9B, 0x93);
const QColor IRON_DARK(0x25, 0x2B, 0x35);
const QColor SKIN_WARM(0xEC, 0xD5, 0xBC);
const QColor SKIN_SHADOW(0xC4, 0xA3, 0x83);

void strokeLine(QPainter &p, QColor col, QPointF a, QPointF b, qreal w, Qt::PenCapStyle cap = Qt::RoundCap) {
    p.setPen(QPen(col, w, Qt::SolidLine, cap, Qt::RoundJoin));
    p.drawLine(a, b);
}

void drawPieCompose(QPainter &p, const QRectF &r, qreal startDeg, qreal sweepDeg) {
    p.drawPie(r, static_cast<int>(std::lround(-startDeg * 16.0)), static_cast<int>(std::lround(-sweepDeg * 16.0)));
}

void drawSteelGlint(QPainter &p, QPointF c, qreal radius, qreal alpha, QColor tint = STEEL_BRIGHT) {
    if (alpha <= 0.03 || radius <= 1.0) return;
    const qreal inner = radius * 0.14;
    QPainterPath star;
    star.moveTo(c.x(), c.y() - radius);
    star.lineTo(c.x() + inner, c.y() - inner);
    star.lineTo(c.x() + radius, c.y());
    star.lineTo(c.x() + inner, c.y() + inner);
    star.lineTo(c.x(), c.y() + radius);
    star.lineTo(c.x() - inner, c.y() + inner);
    star.lineTo(c.x() - radius, c.y());
    star.lineTo(c.x() - inner, c.y() - inner);
    star.closeSubpath();
    p.fillPath(star, withAlpha(tint, 0.96 * alpha));
}

void drawSculptedLimb(QPainter &p, QPointF a, QPointF b, qreal rA, qreal rB, QColor fill, QColor ink, qreal sw) {
    const qreal dx = b.x() - a.x();
    const qreal dy = b.y() - a.y();
    const qreal len = std::max(1.0, std::hypot(dx, dy));
    const qreal nx = -dy / len;
    const qreal ny = dx / len;
    QPainterPath path;
    path.moveTo(a.x() + nx * rA, a.y() + ny * rA);
    path.lineTo(b.x() + nx * rB, b.y() + ny * rB);
    path.lineTo(b.x() - nx * rB, b.y() - ny * rB);
    path.lineTo(a.x() - nx * rA, a.y() - ny * rA);
    path.closeSubpath();
    p.fillPath(path, fill);
    p.strokePath(path, QPen(ink, sw, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
}

void drawMangaFace(QPainter &p, QPointF headC, qreal f, qreal r, QColor irisColor, qreal intensity, QColor ink, qreal alpha, bool sil, qreal sf) {
    QPainterPath face;
    face.moveTo(headC.x() - f * r * 0.85, headC.y() - r * 0.85);
    face.quadTo(headC.x() + f * r * 0.45, headC.y() - r * 1.05, headC.x() + f * r * 0.92, headC.y() - r * 0.25);
    face.lineTo(headC.x() + f * r * 0.88, headC.y() + r * 0.48);
    face.lineTo(headC.x() + f * r * 0.42, headC.y() + r * 1.05);
    face.lineTo(headC.x() - f * r * 0.58, headC.y() + r * 0.72);
    face.closeSubpath();
    p.fillPath(face, sil ? INK_SUMI : withAlpha(SKIN_WARM, alpha));
    if (!sil) {
        const qreal eyeX = headC.x() + f * r * 0.44;
        const qreal eyeY = headC.y() - r * 0.04;
        QPainterPath eye;
        eye.moveTo(eyeX - f * r * 0.24, eyeY - r * 0.08);
        eye.lineTo(eyeX + f * r * 0.28, eyeY - r * 0.02);
        eye.lineTo(eyeX + f * r * 0.18, eyeY + r * 0.12);
        eye.lineTo(eyeX - f * r * 0.20, eyeY + r * 0.08);
        eye.closeSubpath();
        p.fillPath(eye, withAlpha(Qt::white, alpha));
        p.setPen(Qt::NoPen);
        p.setBrush(withAlpha(irisColor, alpha));
        p.drawEllipse(QPointF(eyeX + f * r * 0.08, eyeY + r * 0.03), r * 0.085, r * 0.085);
        strokeLine(p, ink, QPointF(eyeX - f * r * 0.30, eyeY - r * 0.22), QPointF(eyeX + f * r * 0.32, eyeY - r * 0.10), sf * 1.45);
        if (intensity > 0.6) {
            drawSteelGlint(p, QPointF(eyeX + f * r * 0.12, eyeY), r * 0.46 * intensity, alpha * intensity, irisColor);
        }
    }
    p.strokePath(face, QPen(ink, sf * 1.3, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
}

void drawForgedKatana(QPainter &p, QPointF hand, qreal facing, qreal angle, qreal length, QColor trim, QColor ink, qreal alpha, qreal h, bool isOdachi = false, bool silhouette = false) {
    const qreal dx = facing * std::cos(angle);
    const qreal dy = std::sin(angle);
    const qreal nx = -dy;
    const qreal ny = dx;
    const QPointF hiltBack(hand.x() - dx * h * (isOdachi ? 0.24 : 0.14), hand.y() - dy * h * (isOdachi ? 0.24 : 0.14));
    const QPointF tip(hand.x() + dx * length, hand.y() + dy * length);
    const QPointF mid((hand.x() + tip.x()) * 0.5 + nx * length * 0.095, (hand.y() + tip.y()) * 0.5 + ny * length * 0.095);
    const qreal hw = h * (isOdachi ? 0.028 : 0.018);
    const qreal sf = std::max(1.3, h * 0.008);

    drawSculptedLimb(p, hiltBack, hand, h * 0.015, h * 0.017, silhouette ? INK_SUMI : withAlpha(IRON_DARK, alpha), ink, sf);
    QPainterPath blade;
    blade.moveTo(hand.x() + nx * hw, hand.y() + ny * hw);
    blade.quadTo(mid.x() + nx * hw * 1.1, mid.y() + ny * hw * 1.1, tip.x(), tip.y());
    blade.quadTo(mid.x() - nx * hw * 0.85, mid.y() - ny * hw * 0.85, hand.x() - nx * hw * 0.9, hand.y() - ny * hw * 0.9);
    blade.closeSubpath();
    p.fillPath(blade, silhouette ? INK_SUMI : withAlpha(STEEL_BRIGHT, alpha));
    if (!silhouette) {
        QPainterPath ridge;
        ridge.moveTo(hand);
        ridge.quadTo(mid, tip);
        p.strokePath(ridge, QPen(withAlpha(isOdachi ? trim : STEEL_SHADE, 0.62 * alpha), sf * 0.9));
    }
    p.strokePath(blade, QPen(ink, sf * 1.15, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
    const qreal gw = h * (isOdachi ? 0.048 : 0.032);
    strokeLine(p, ink, QPointF(hand.x() - nx * gw, hand.y() - ny * gw), QPointF(hand.x() + nx * gw, hand.y() + ny * gw), h * 0.024);
    strokeLine(p, trim, QPointF(hand.x() - nx * gw * 0.85, hand.y() - ny * gw * 0.85), QPointF(hand.x() + nx * gw * 0.85, hand.y() + ny * gw * 0.85), h * 0.014);
}

void drawOpenMartialPalm(QPainter &p, QPointF pos, qreal f, qreal ang, qreal sz, QColor fill, QColor ink, qreal sw) {
    const qreal dx = f * std::cos(ang);
    const qreal dy = std::sin(ang);
    const qreal nx = -dy;
    const qreal ny = dx;
    QPainterPath palm;
    palm.moveTo(pos.x() - nx * sz * 0.35, pos.y() - ny * sz * 0.35);
    palm.lineTo(pos.x() + dx * sz + nx * sz * 0.42, pos.y() + dy * sz + ny * sz * 0.42);
    palm.lineTo(pos.x() + dx * sz * 1.15 - nx * sz * 0.25, pos.y() + dy * sz * 1.15 - ny * sz * 0.25);
    palm.lineTo(pos.x() - nx * sz * 0.45, pos.y() - ny * sz * 0.45);
    palm.closeSubpath();
    p.fillPath(palm, fill);
    p.strokePath(palm, QPen(ink, sw, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
}

void drawOfudaTalisman(QPainter &p, QPointF center, qreal length, qreal rotDeg, qreal alpha) {
    const qreal w = length * 0.42;
    p.save();
    p.translate(center);
    p.rotate(rotDeg);
    p.setPen(Qt::NoPen);
    p.fillRect(QRectF(-w * 0.72, -length * 0.60, w * 1.44, length * 1.20), withAlpha(JADE_CHI, 0.28 * alpha));
    p.fillRect(QRectF(-w * 0.5, -length * 0.5, w, length), withAlpha(PAPER_WARM, 0.96 * alpha));
    p.setPen(QPen(withAlpha(INK_SUMI, 0.85 * alpha), 1.6));
    p.setBrush(Qt::NoBrush);
    p.drawRect(QRectF(-w * 0.5, -length * 0.5, w, length));
    strokeLine(p, withAlpha(CRIMSON_SILK, 0.92 * alpha), QPointF(0, -length * 0.34), QPointF(0, length * 0.34), w * 0.24);
    strokeLine(p, withAlpha(CRIMSON_SILK, 0.92 * alpha), QPointF(-w * 0.26, -length * 0.12), QPointF(w * 0.26, -length * 0.12), w * 0.18);
    p.restore();
}

// =============================================================================
// ARCHETYPE 1: PAWN — Bare-Handed Aikido Budoka
// =============================================================================

void drawAikidoBudoka(QPainter &p, const RoninFighterPose &pose, QColor cloth, QColor shade, QColor /*trim*/, QColor sash, qreal h, qreal alpha) {
    const qreal f = pose.facing;
    const QColor ink = withAlpha(INK_SUMI, alpha);
    const qreal sw = std::max(2.2, h * 0.014);
    const qreal sf = std::max(1.3, h * 0.0085);
    const bool sil = pose.silhouetteOnly;
    const QColor giFill = sil ? INK_SUMI : withAlpha(cloth, alpha);
    const QColor giShade = sil ? INK_SUMI : withAlpha(shade, alpha);
    const QColor hakamaFill = sil ? INK_SUMI : withAlpha(QColor(0x1A, 0x22, 0x30), alpha);
    const QColor hakamaShade = sil ? INK_SUMI : withAlpha(QColor(0x0E, 0x14, 0x1D), alpha);
    const QColor wrapCol = sil ? INK_SUMI : withAlpha(PAPER_WARM, alpha);
    const QColor sashA = sil ? INK_SUMI : withAlpha(sash, alpha);

    const qreal scale = 0.88;
    const QPointF hip(pose.root.x(), pose.root.y() - h * (0.40 - 0.12 * pose.crouch) * scale);
    const QPointF shoulder(hip.x() + f * std::sin(pose.torsoLean) * h * 0.27 * scale,
                           hip.y() - std::cos(pose.torsoLean) * h * 0.27 * scale);
    const QPointF headC(shoulder.x() + f * std::sin(pose.torsoLean * 0.5) * h * 0.05,
                        shoulder.y() - h * 0.115 * scale);

    // Fluttering martial hachimaki headband tails behind head
    const qreal wave = std::sin(pose.sashPhase * 1.6) * h * 0.045;
    for (int k = 0; k <= 1; ++k) {
        QPainterPath tail;
        tail.moveTo(headC.x() - f * h * 0.05, headC.y() - h * 0.02);
        tail.quadTo(headC.x() - f * h * (0.20 + k * 0.05),
                    headC.y() - h * 0.05 + wave * (k == 0 ? 1.0 : -0.8),
                    headC.x() - f * h * (0.34 + k * 0.07),
                    headC.y() + h * (0.04 + k * 0.06) - wave * 0.6);
        p.strokePath(tail, QPen(sashA, h * (0.024 - k * 0.005), Qt::SolidLine, Qt::RoundCap));
    }

    // Back bare martial arm
    const QPointF bElbow(shoulder.x() + f * std::cos(pose.backArmAngle + 0.25) * h * 0.12,
                         shoulder.y() + std::sin(pose.backArmAngle + 0.25) * h * 0.12);
    const QPointF bHand(bElbow.x() + f * std::cos(pose.backArmAngle - 0.2) * h * 0.11,
                        bElbow.y() + std::sin(pose.backArmAngle - 0.2) * h * 0.11);
    drawSculptedLimb(p, shoulder, bElbow, h * 0.038, h * 0.030, sil ? INK_SUMI : withAlpha(SKIN_SHADOW, alpha), ink, sw);
    drawSculptedLimb(p, bElbow, bHand, h * 0.030, h * 0.023, wrapCol, ink, sf);
    drawOpenMartialPalm(p, bHand, f, pose.backArmAngle, h * 0.052, sil ? INK_SUMI : withAlpha(SKIN_WARM, alpha), ink, sf);

    // Wide dark martial Hakama + bare feet
    const QPointF bFoot(pose.root.x() - f * h * (0.22 + 0.08 * pose.crouch), pose.root.y());
    const QPointF fFoot(pose.root.x() + f * h * (0.21 + 0.09 * pose.crouch), pose.root.y());
    QPainterPath hakama;
    hakama.moveTo(hip.x() - h * 0.08, hip.y() - h * 0.02);
    hakama.lineTo(hip.x() + h * 0.08, hip.y() - h * 0.02);
    hakama.lineTo(fFoot.x() + f * h * 0.06, pose.root.y() - h * 0.04);
    hakama.lineTo(pose.root.x() + f * h * 0.02, pose.root.y() - h * 0.12);
    hakama.lineTo(bFoot.x() - f * h * 0.07, pose.root.y() - h * 0.04);
    hakama.closeSubpath();
    p.fillPath(hakama, hakamaFill);
    if (!sil) {
        strokeLine(p, hakamaShade, hip, QPointF(pose.root.x(), pose.root.y() - h * 0.10), sw);
        strokeLine(p, withAlpha(STEEL_EDGE, 0.22 * alpha), QPointF(hip.x() + f * h * 0.04, hip.y()), QPointF(fFoot.x(), pose.root.y() - h * 0.05), sf);
    }
    p.strokePath(hakama, QPen(ink, sw, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
    p.setPen(Qt::NoPen);
    p.setBrush(sil ? INK_SUMI : withAlpha(SKIN_WARM, alpha));
    p.drawEllipse(QPointF(fFoot.x() + f * h * 0.02, pose.root.y() - h * 0.015), h * 0.026, h * 0.026);
    p.setBrush(sil ? INK_SUMI : withAlpha(SKIN_SHADOW, alpha));
    p.drawEllipse(QPointF(bFoot.x(), pose.root.y() - h * 0.015), h * 0.024, h * 0.024);

    // Sleeveless Keikogi + obi belt
    const qreal swW = h * 0.092 * scale;
    const qreal hwW = h * 0.075 * scale;
    QPainterPath torso;
    torso.moveTo(shoulder.x() - swW, shoulder.y());
    torso.lineTo(shoulder.x() + swW, shoulder.y());
    torso.lineTo(hip.x() + hwW, hip.y() + h * 0.02);
    torso.lineTo(hip.x() - hwW, hip.y() + h * 0.02);
    torso.closeSubpath();
    p.fillPath(torso, giFill);
    if (!sil) {
        strokeLine(p, ink, QPointF(shoulder.x() - f * h * 0.04, shoulder.y()), QPointF(hip.x() + f * h * 0.045, hip.y() - h * 0.03), sw);
        strokeLine(p, giShade, QPointF(shoulder.x() + f * h * 0.04, shoulder.y()), QPointF(hip.x() - f * h * 0.03, hip.y() - h * 0.04), sf * 1.4);
        strokeLine(p, sashA, QPointF(hip.x() - h * 0.085, hip.y() - h * 0.015), QPointF(hip.x() + h * 0.085, hip.y() - h * 0.015), h * 0.042);
    }
    p.strokePath(torso, QPen(ink, sw, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));

    // Fierce bare-headed martial face + spiky hair + hachimaki
    const qreal r = h * 0.082;
    drawMangaFace(p, headC, f, r, AIKIDO_CYAN, pose.expressionIntensity, ink, alpha, sil, sf);
    QPainterPath hair;
    hair.moveTo(headC.x() + f * r * 0.85, headC.y() - r * 0.45);
    hair.lineTo(headC.x() + f * r * 0.55, headC.y() - r * 1.25);
    hair.lineTo(headC.x() + f * r * 0.08, headC.y() - r * 0.95);
    hair.lineTo(headC.x() - f * r * 0.55, headC.y() - r * 1.42);
    hair.lineTo(headC.x() - f * r * 0.72, headC.y() - r * 0.82);
    hair.lineTo(headC.x() - f * r * 1.38, headC.y() - r * 0.92);
    hair.lineTo(headC.x() - f * r * 1.05, headC.y() - r * 0.15);
    hair.lineTo(headC.x() - f * r * 0.72, headC.y() + r * 0.35);
    hair.closeSubpath();
    p.fillPath(hair, sil ? INK_SUMI : withAlpha(QColor(0x19, 0x1D, 0x24), alpha));
    p.strokePath(hair, QPen(ink, sf, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
    strokeLine(p, sashA, QPointF(headC.x() - f * r * 0.95, headC.y() - r * 0.36), QPointF(headC.x() + f * r * 0.92, headC.y() - r * 0.28), h * 0.028);

    // Front martial arm channeling Ki
    const QPointF fElbow(shoulder.x() + f * std::cos(pose.frontArmAngle - 0.18) * h * 0.135,
                         shoulder.y() + std::sin(pose.frontArmAngle - 0.18) * h * 0.135);
    const QPointF fHand(fElbow.x() + f * std::cos(pose.frontArmAngle + 0.14) * h * 0.13,
                        fElbow.y() + std::sin(pose.frontArmAngle + 0.14) * h * 0.13);
    drawSculptedLimb(p, shoulder, fElbow, h * 0.044, h * 0.035, sil ? INK_SUMI : withAlpha(SKIN_WARM, alpha), ink, sw);
    drawSculptedLimb(p, fElbow, fHand, h * 0.036, h * 0.026, wrapCol, ink, sw);
    drawOpenMartialPalm(p, fHand, f, pose.weaponAngle, h * 0.062, sil ? INK_SUMI : withAlpha(SKIN_WARM, alpha), ink, sf);
    if (!sil && pose.expressionIntensity > 0.65) {
        p.setPen(Qt::NoPen);
        p.setBrush(withAlpha(AIKIDO_CYAN, 0.36 * alpha));
        p.drawEllipse(fHand, h * 0.075, h * 0.075);
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlpha(STEEL_BRIGHT, 0.75 * alpha), sf * 1.4));
        p.drawEllipse(fHand, h * 0.042, h * 0.042);
    }
}

// =============================================================================
// ARCHETYPE 2: KNIGHT — Full Mounted Armored Samurai Warhorse + Yari Spear!
// =============================================================================

void drawHorseLeg(QPainter &p, QPointF hip, qreal f, qreal h, qreal swingRad, QColor fill, QColor ink, qreal sw) {
    const QPointF knee(hip.x() + f * std::sin(swingRad) * h * 0.18, hip.y() + std::cos(swingRad) * h * 0.18);
    const QPointF hoof(knee.x() + f * std::sin(swingRad - 0.45) * h * 0.18, knee.y() + std::cos(swingRad - 0.45) * h * 0.18);
    drawSculptedLimb(p, hip, knee, h * 0.040, h * 0.024, fill, ink, sw * 0.9);
    drawSculptedLimb(p, knee, hoof, h * 0.024, h * 0.018, fill, ink, sw * 0.85);
    p.setPen(Qt::NoPen);
    p.setBrush(ink);
    p.drawEllipse(hoof, h * 0.022, h * 0.022);
}

void drawCavalryYariSpear(QPainter &p, QPointF hand, qreal f, qreal ang, qreal h, QColor trim, QColor sash, QColor ink, qreal alpha, bool sil) {
    const qreal dx = f * std::cos(ang);
    const qreal dy = std::sin(ang);
    const qreal nx = -dy;
    const qreal ny = dx;
    const QPointF butt(hand.x() - dx * h * 0.48, hand.y() - dy * h * 0.48);
    const QPointF collar(hand.x() + dx * h * 0.82, hand.y() + dy * h * 0.82);
    const QPointF tip(collar.x() + dx * h * 0.42, collar.y() + dy * h * 0.42);
    const qreal sf = std::max(1.3, h * 0.008);

    drawSculptedLimb(p, butt, collar, h * 0.015, h * 0.018, sil ? INK_SUMI : withAlpha(IRON_DARK, alpha), ink, sf);
    QPainterPath spear;
    spear.moveTo(collar.x() - nx * h * 0.016, collar.y() - ny * h * 0.016);
    spear.lineTo(collar.x() + dx * h * 0.08 - nx * h * 0.095, collar.y() + dy * h * 0.08 - ny * h * 0.095);
    spear.lineTo(collar.x() + dx * h * 0.12 - nx * h * 0.028, collar.y() + dy * h * 0.12 - ny * h * 0.028);
    spear.lineTo(tip);
    spear.lineTo(collar.x() + dx * h * 0.12 + nx * h * 0.028, collar.y() + dy * h * 0.12 + ny * h * 0.028);
    spear.lineTo(collar.x() + dx * h * 0.08 + nx * h * 0.095, collar.y() + dy * h * 0.08 + ny * h * 0.095);
    spear.lineTo(collar.x() + nx * h * 0.016, collar.y() + ny * h * 0.016);
    spear.closeSubpath();
    p.fillPath(spear, sil ? INK_SUMI : withAlpha(STEEL_BRIGHT, alpha));
    p.strokePath(spear, QPen(ink, sf * 1.15, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
    if (!sil) {
        p.setPen(Qt::NoPen);
        p.setBrush(trim);
        p.drawEllipse(collar, h * 0.026, h * 0.026);
        QPainterPath tassel;
        tassel.moveTo(collar);
        tassel.quadTo(collar.x() - dx * h * 0.14, collar.y() + h * 0.10, collar.x() - dx * h * 0.26, collar.y() + h * 0.18);
        p.strokePath(tassel, QPen(sash, h * 0.036, Qt::SolidLine, Qt::RoundCap));
    }
}

void drawMountedSamuraiCavalry(QPainter &p, const RoninFighterPose &pose, QColor cloth, QColor /*shade*/, QColor trim, QColor sash, qreal h, qreal alpha) {
    const qreal f = pose.facing;
    const QColor ink = withAlpha(INK_SUMI, alpha);
    const qreal sw = std::max(2.3, h * 0.015);
    const qreal sf = std::max(1.3, h * 0.0085);
    const bool sil = pose.silhouetteOnly;

    const QColor horseBodyCol = sil ? INK_SUMI : withAlpha(cloth.redF() > 0.5 ? QColor(0xEC, 0xE6, 0xD8) : QColor(0x1F, 0x23, 0x2A), alpha);
    const QColor horseShadeCol = sil ? INK_SUMI : withAlpha(cloth.redF() > 0.5 ? QColor(0xC9, 0xC0, 0xAE) : QColor(0x11, 0x14, 0x19), alpha);
    const QColor armorCol = sil ? INK_SUMI : withAlpha(cloth, alpha);
    const QColor trimA = sil ? QColor(Qt::white) : withAlpha(trim, alpha);
    const QColor sashA = sil ? INK_SUMI : withAlpha(sash, alpha);

    const qreal rearLift = clamp01(pose.horseRear);
    const QPointF horsePivot(pose.root.x() - f * h * 0.16, pose.root.y() - h * 0.34);

    p.save();
    p.translate(horsePivot);
    p.rotate(-f * 32.0 * rearLift);
    p.translate(-horsePivot);

    const qreal bounceY = -std::abs(std::sin(pose.gallopPhase)) * h * 0.06 * (1.0 - rearLift);
    const qreal bodyY = pose.root.y() - h * 0.40 + bounceY;
    const QPointF rump(pose.root.x() - f * h * 0.30, bodyY + h * 0.02);
    const QPointF chest(pose.root.x() + f * h * 0.26, bodyY - h * 0.02);
    const QPointF neckTop(chest.x() + f * h * 0.18, chest.y() - h * 0.28);
    const QPointF muzzle(neckTop.x() + f * h * 0.19, neckTop.y() + h * 0.14);

    // Streaming horse tail
    const qreal tailWave = std::sin(pose.gallopPhase * 1.4 + pose.sashPhase) * h * 0.06;
    QPainterPath tail;
    tail.moveTo(rump.x() - f * h * 0.08, rump.y() - h * 0.04);
    tail.cubicTo(rump.x() - f * h * 0.30, rump.y() - h * 0.12 + tailWave,
                 rump.x() - f * h * 0.44, rump.y() + h * 0.06 - tailWave,
                 rump.x() - f * h * 0.50, rump.y() + h * 0.22);
    tail.quadTo(rump.x() - f * h * 0.34, rump.y() + h * 0.12, rump.x() - f * h * 0.10, rump.y() + h * 0.04);
    tail.closeSubpath();
    p.fillPath(tail, sil ? INK_SUMI : withAlpha(QColor(0x16, 0x19, 0x1F), alpha));
    p.strokePath(tail, QPen(ink, sf, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));

    // Back legs
    const qreal g1 = std::sin(pose.gallopPhase);
    const qreal g2 = std::cos(pose.gallopPhase);
    drawHorseLeg(p, QPointF(rump.x() + f * h * 0.02, rump.y() + h * 0.06), f, h, g1 * 0.55 - 0.35, horseShadeCol, ink, sw);
    drawHorseLeg(p, QPointF(chest.x() - f * h * 0.04, chest.y() + h * 0.08), f, h, g2 * 0.65 + 0.30 + rearLift * 0.55, horseShadeCol, ink, sw);

    // Muscular armored Warhorse torso + arched neck + Bamen head
    QPainterPath horseBody;
    horseBody.moveTo(rump.x() - f * h * 0.12, rump.y());
    horseBody.quadTo(rump.x() - f * h * 0.08, rump.y() - h * 0.14, pose.root.x(), bodyY - h * 0.11);
    horseBody.quadTo(chest.x() - f * h * 0.04, chest.y() - h * 0.12, neckTop.x() - f * h * 0.06, neckTop.y());
    horseBody.lineTo(neckTop.x() + f * h * 0.06, neckTop.y() - h * 0.07);
    horseBody.lineTo(neckTop.x() + f * h * 0.09, neckTop.y() + h * 0.01);
    horseBody.lineTo(muzzle);
    horseBody.lineTo(muzzle.x() - f * h * 0.07, muzzle.y() + h * 0.05);
    horseBody.lineTo(chest.x() + f * h * 0.12, chest.y() + h * 0.02);
    horseBody.quadTo(chest.x() + f * h * 0.04, chest.y() + h * 0.17, pose.root.x(), bodyY + h * 0.14);
    horseBody.quadTo(rump.x() + f * h * 0.06, rump.y() + h * 0.16, rump.x() - f * h * 0.12, rump.y());
    horseBody.closeSubpath();
    p.fillPath(horseBody, horseBodyCol);
    if (!sil) {
        QPainterPath barding;
        barding.moveTo(rump.x() - f * h * 0.06, rump.y() - h * 0.07);
        barding.lineTo(chest.x() + f * h * 0.04, chest.y() - h * 0.08);
        barding.lineTo(chest.x() + f * h * 0.08, chest.y() + h * 0.14);
        barding.lineTo(rump.x() - f * h * 0.10, rump.y() + h * 0.14);
        barding.closeSubpath();
        p.fillPath(barding, sashA);
        p.strokePath(barding, QPen(trimA, sf * 1.6, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));

        QPainterPath bamen;
        bamen.moveTo(neckTop.x() + f * h * 0.04, neckTop.y() + h * 0.01);
        bamen.lineTo(muzzle);
        bamen.lineTo(muzzle.x() - f * h * 0.06, muzzle.y() + h * 0.03);
        bamen.lineTo(neckTop.x() - f * h * 0.02, neckTop.y() + h * 0.07);
        bamen.closeSubpath();
        p.fillPath(bamen, trimA);
        p.strokePath(bamen, QPen(ink, sf));
        p.setPen(Qt::NoPen);
        p.setBrush(withAlpha(CRIMSON_SILK, alpha));
        p.drawEllipse(QPointF(neckTop.x() + f * h * 0.06, neckTop.y() + h * 0.045), h * 0.018, h * 0.018);
    }
    p.strokePath(horseBody, QPen(ink, sw, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));

    // Foreground legs
    drawHorseLeg(p, QPointF(rump.x() - f * h * 0.04, rump.y() + h * 0.06), f, h, -g1 * 0.55 - 0.25, horseBodyCol, ink, sw);
    drawHorseLeg(p, QPointF(chest.x() + f * h * 0.05, chest.y() + h * 0.06), f, h, -g2 * 0.65 + 0.42 + rearLift * 0.65, horseBodyCol, ink, sw);

    // Horned Samurai Rider
    const QPointF rHip(pose.root.x() - f * h * 0.02, bodyY - h * 0.10);
    const QPointF rShoulder(rHip.x() + f * std::sin(pose.torsoLean + 0.22) * h * 0.24,
                            rHip.y() - std::cos(pose.torsoLean + 0.22) * h * 0.24);
    const QPointF rHead(rShoulder.x() + f * h * 0.04, rShoulder.y() - h * 0.095);

    const qreal capeWave = std::sin(pose.sashPhase * 1.4) * h * 0.06;
    QPainterPath cape;
    cape.moveTo(rShoulder.x() - f * h * 0.03, rShoulder.y());
    cape.quadTo(rHip.x() - f * h * 0.34, rShoulder.y() - h * 0.06 + capeWave, rump.x() - f * h * 0.32, rump.y() - h * 0.02 - capeWave);
    cape.lineTo(rHip.x() - f * h * 0.06, rHip.y());
    cape.closeSubpath();
    p.fillPath(cape, sashA);
    p.strokePath(cape, QPen(ink, sw * 0.85, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));

    drawSculptedLimb(p, rHip, rShoulder, h * 0.062, h * 0.074, armorCol, ink, sw);
    drawSculptedLimb(p, rHip, QPointF(rHip.x() + f * h * 0.08, bodyY + h * 0.14), h * 0.042, h * 0.028, armorCol, ink, sf);
    const qreal kr = h * 0.068;
    drawMangaFace(p, rHead, f, kr, CRIMSON_SILK, pose.expressionIntensity, ink, alpha, sil, sf);

    QPainterPath helm;
    helm.moveTo(rHead.x() - f * kr * 1.25, rHead.y() + kr * 0.15);
    helm.quadTo(rHead.x() - f * kr * 1.15, rHead.y() - kr * 1.25, rHead.x() + f * kr * 1.15, rHead.y() - kr * 0.25);
    helm.lineTo(rHead.x() - f * kr * 1.35, rHead.y() + kr * 0.55);
    helm.closeSubpath();
    p.fillPath(helm, armorCol);
    p.strokePath(helm, QPen(ink, sw, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));

    QPainterPath horns;
    horns.moveTo(rHead.x() + f * kr * 0.45, rHead.y() - kr * 0.78);
    horns.quadTo(rHead.x() + f * kr * 1.75, rHead.y() - kr * 2.15, rHead.x() + f * kr * 0.65, rHead.y() - kr * 2.85);
    horns.quadTo(rHead.x() + f * kr * 1.05, rHead.y() - kr * 1.85, rHead.x() + f * kr * 0.20, rHead.y() - kr * 0.85);
    horns.closeSubpath();
    p.fillPath(horns, trimA);
    p.strokePath(horns, QPen(ink, sf, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));

    const QPointF hand(rShoulder.x() + f * std::cos(pose.frontArmAngle) * h * 0.19,
                       rShoulder.y() + std::sin(pose.frontArmAngle) * h * 0.19);
    drawSculptedLimb(p, rShoulder, hand, h * 0.042, h * 0.028, armorCol, ink, sw);
    drawCavalryYariSpear(p, hand, f, pose.weaponAngle, h, trimA, sashA, ink, alpha, sil);

    p.restore();
}

// =============================================================================
// ARCHETYPE 3: BISHOP — Levitating Onmyoji Shrine Sorcerer
// =============================================================================

void drawLevitatingOnmyoji(QPainter &p, const RoninFighterPose &pose, QColor cloth, QColor shade, QColor trim, QColor /*sash*/, qreal h, qreal alpha) {
    const qreal f = pose.facing;
    const QColor ink = withAlpha(INK_SUMI, alpha);
    const qreal sw = std::max(2.2, h * 0.014);
    const qreal sf = std::max(1.3, h * 0.0085);
    const bool sil = pose.silhouetteOnly;

    const QColor robeFill = sil ? INK_SUMI : withAlpha(cloth, alpha);
    const QColor robeShade = sil ? INK_SUMI : withAlpha(shade, alpha);
    const QColor trimA = sil ? QColor(Qt::white) : withAlpha(trim, alpha);
    const QColor sashA = sil ? INK_SUMI : withAlpha(JADE_SILK, alpha);

    const qreal floatY = pose.root.y() - h * (0.14 + pose.hoverHeight * 0.22) + std::sin(pose.sashPhase * 1.2) * h * 0.03;
    const QPointF hip(pose.root.x(), floatY - h * 0.34);
    const QPointF shoulder(hip.x() + f * std::sin(pose.torsoLean) * h * 0.26, hip.y() - std::cos(pose.torsoLean) * h * 0.26);
    const QPointF headC(shoulder.x() + f * h * 0.02, shoulder.y() - h * 0.105);

    if (!sil) {
        QRadialGradient halo(shoulder, h * 0.44);
        halo.setColorAt(0.0, withAlpha(JADE_CHI, 0.26 * alpha));
        halo.setColorAt(1.0, Qt::transparent);
        p.setPen(Qt::NoPen);
        p.setBrush(halo);
        p.drawEllipse(shoulder, h * 0.44, h * 0.44);
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlpha(JADE_CHI, 0.60 * alpha), sf * 1.4));
        p.drawEllipse(shoulder, h * 0.26, h * 0.26);
    }

    const qreal wave = std::sin(pose.sashPhase * 1.3) * h * 0.055;
    QPainterPath robe;
    robe.moveTo(shoulder.x() - h * 0.11, shoulder.y());
    robe.lineTo(shoulder.x() + h * 0.11, shoulder.y());
    robe.cubicTo(hip.x() + h * 0.22, hip.y() + h * 0.14, pose.root.x() + h * 0.26 + wave, floatY - h * 0.06, pose.root.x() + h * 0.16 + wave, floatY);
    robe.quadTo(pose.root.x(), floatY - h * 0.05, pose.root.x() - h * 0.20 - wave, floatY + h * 0.02);
    robe.cubicTo(pose.root.x() - h * 0.28 - wave, floatY - h * 0.08, hip.x() - h * 0.20, hip.y() + h * 0.12, shoulder.x() - h * 0.11, shoulder.y());
    robe.closeSubpath();
    p.fillPath(robe, robeFill);
    if (!sil) {
        QPainterPath stole;
        stole.moveTo(shoulder.x() - f * h * 0.08, shoulder.y());
        stole.lineTo(shoulder.x() + f * h * 0.04, shoulder.y());
        stole.lineTo(hip.x() + f * h * 0.16, floatY - h * 0.06);
        stole.lineTo(hip.x() - f * h * 0.02, floatY - h * 0.04);
        stole.closeSubpath();
        p.fillPath(stole, sashA);
        p.strokePath(stole, QPen(trimA, sf * 1.3));
        strokeLine(p, robeShade, hip, QPointF(pose.root.x() - h * 0.08, floatY - h * 0.02), sf * 1.4);
    }
    p.strokePath(robe, QPen(ink, sw, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));

    for (int side : {-1, 1}) {
        const qreal ang = (side == 1) ? pose.frontArmAngle : pose.backArmAngle;
        const QPointF hand(shoulder.x() + f * std::cos(ang) * h * 0.26, shoulder.y() + std::sin(ang) * h * 0.26);
        QPainterPath sleeve;
        sleeve.moveTo(shoulder);
        sleeve.lineTo(hand);
        sleeve.quadTo((shoulder.x() + hand.x()) * 0.5, std::max(shoulder.y(), hand.y()) + h * 0.22, shoulder.x(), shoulder.y() + h * 0.16);
        sleeve.closeSubpath();
        p.fillPath(sleeve, side == 1 ? robeFill : robeShade);
        p.strokePath(sleeve, QPen(ink, sw * 0.9, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
        if (side == 1 && !sil) {
            const qreal fanR = h * 0.14;
            const QRectF fr(hand.x() - fanR, hand.y() - fanR, fanR * 2.0, fanR * 2.0);
            p.setPen(QPen(ink, sf));
            p.setBrush(withAlpha(GOLD_IMPERIAL, alpha));
            drawPieCompose(p, fr, -65.0, 110.0);
        }
    }

    const qreal r = h * 0.078;
    drawMangaFace(p, headC, f, r, JADE_CHI, pose.expressionIntensity, ink, alpha, sil, sf);
    QPainterPath eboshi;
    eboshi.moveTo(headC.x() - f * r * 1.05, headC.y() - r * 0.35);
    eboshi.lineTo(headC.x() - f * r * 0.85, headC.y() - r * 2.85);
    eboshi.quadTo(headC.x() + f * r * 0.15, headC.y() - r * 3.15, headC.x() + f * r * 0.65, headC.y() - r * 2.10);
    eboshi.lineTo(headC.x() + f * r * 1.02, headC.y() - r * 0.35);
    eboshi.closeSubpath();
    p.fillPath(eboshi, sil ? INK_SUMI : withAlpha(QColor(0x15, 0x19, 0x20), alpha));
    if (!sil) {
        strokeLine(p, trimA, QPointF(headC.x() - f * r * 0.96, headC.y() - r * 0.55), QPointF(headC.x() + f * r * 0.96, headC.y() - r * 0.55), h * 0.022);
    }
    p.strokePath(eboshi, QPen(ink, sw, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));

    if (!sil) {
        for (int k = 0; k < 6; ++k) {
            const qreal a = pose.sashPhase * 0.85 + k * (2.0 * kPi / 6.0);
            const QPointF tc(shoulder.x() + std::cos(a) * h * 0.34, shoulder.y() + std::sin(a) * h * 0.22);
            drawOfudaTalisman(p, tc, h * 0.088, a * 180.0 / kPi + 90.0, alpha);
        }
    }
}

// =============================================================================
// ARCHETYPE 4: ROOK — Colossal 1.45x Heavy O-Yoroi Fortress Titan + Kanabo!
// =============================================================================

void drawColossalKanabo(QPainter &p, QPointF hand, qreal f, qreal ang, qreal h, QColor trim, QColor ink, qreal alpha, bool sil) {
    const qreal dx = f * std::cos(ang);
    const qreal dy = std::sin(ang);
    const qreal nx = -dy;
    const qreal ny = dx;
    const QPointF gripEnd(hand.x() + dx * h * 0.24, hand.y() + dy * h * 0.24);
    const QPointF clubEnd(hand.x() + dx * h * 0.92, hand.y() + dy * h * 0.92);
    const qreal sf = std::max(1.4, h * 0.009);
    drawSculptedLimb(p, hand, gripEnd, h * 0.022, h * 0.026, trim, ink, sf);
    drawSculptedLimb(p, gripEnd, clubEnd, h * 0.042, h * 0.088, sil ? INK_SUMI : withAlpha(IRON_DARK, alpha), ink, sf * 1.4);
    if (!sil) {
        p.setPen(Qt::NoPen);
        p.setBrush(trim);
        for (int i = 1; i <= 5; ++i) {
            const qreal frac = i / 5.5;
            const qreal cx = gripEnd.x() + (clubEnd.x() - gripEnd.x()) * frac;
            const qreal cy = gripEnd.y() + (clubEnd.y() - gripEnd.y()) * frac;
            const qreal w = h * (0.042 + 0.046 * frac);
            p.drawEllipse(QPointF(cx + nx * w, cy + ny * w), h * 0.024, h * 0.024);
            p.drawEllipse(QPointF(cx - nx * w, cy - ny * w), h * 0.024, h * 0.024);
        }
    }
}

void drawFortressSiegeTitan(QPainter &p, const RoninFighterPose &pose, QColor cloth, QColor shade, QColor trim, QColor sash, qreal h, qreal alpha) {
    const qreal f = pose.facing;
    const QColor ink = withAlpha(INK_SUMI, alpha);
    const qreal sw = std::max(2.6, h * 0.017);
    const qreal sf = std::max(1.5, h * 0.010);
    const bool sil = pose.silhouetteOnly;
    const QColor armorFill = sil ? INK_SUMI : withAlpha(cloth, alpha);
    const QColor armorShade = sil ? INK_SUMI : withAlpha(shade, alpha);
    const QColor trimA = sil ? QColor(Qt::white) : withAlpha(trim, alpha);
    const QColor sashA = sil ? INK_SUMI : withAlpha(sash, alpha);

    const QPointF hip(pose.root.x(), pose.root.y() - h * (0.42 - 0.10 * pose.crouch));
    const QPointF shoulder(hip.x() + f * std::sin(pose.torsoLean) * h * 0.36, hip.y() - std::cos(pose.torsoLean) * h * 0.36);
    const QPointF headC(shoulder.x() + f * h * 0.04, shoulder.y() - h * 0.088);

    const QPointF bFoot(pose.root.x() - f * h * 0.26, pose.root.y());
    const QPointF fFoot(pose.root.x() + f * h * 0.25, pose.root.y());
    const QPointF bKnee((hip.x() + bFoot.x()) * 0.5, (hip.y() + bFoot.y()) * 0.5);
    const QPointF fKnee((hip.x() + fFoot.x()) * 0.5 + f * h * 0.05, (hip.y() + fFoot.y()) * 0.5);
    drawSculptedLimb(p, hip, bKnee, h * 0.095, h * 0.088, armorShade, ink, sw);
    drawSculptedLimb(p, bKnee, bFoot, h * 0.080, h * 0.060, sil ? INK_SUMI : withAlpha(IRON_DARK, alpha), ink, sw);
    drawSculptedLimb(p, hip, fKnee, h * 0.102, h * 0.092, armorFill, ink, sw);
    drawSculptedLimb(p, fKnee, fFoot, h * 0.084, h * 0.062, sil ? INK_SUMI : withAlpha(IRON_DARK, alpha), ink, sw);

    const qreal bw = h * 0.20;
    QPainterPath torso;
    torso.moveTo(shoulder.x() - bw, shoulder.y() - h * 0.02);
    torso.lineTo(shoulder.x() + bw, shoulder.y() - h * 0.02);
    torso.lineTo(hip.x() + bw * 0.88, hip.y() + h * 0.12);
    torso.lineTo(hip.x() - bw * 0.88, hip.y() + h * 0.12);
    torso.closeSubpath();
    p.fillPath(torso, armorFill);
    if (!sil) {
        for (int row = 1; row <= 4; ++row) {
            const qreal ry = shoulder.y() + (hip.y() - shoulder.y()) * (row / 4.5);
            strokeLine(p, trimA, QPointF(shoulder.x() - bw * 0.88, ry), QPointF(shoulder.x() + bw * 0.88, ry), sf * 1.8);
        }
        strokeLine(p, sashA, QPointF(hip.x() - bw * 0.92, hip.y() - h * 0.01), QPointF(hip.x() + bw * 0.92, hip.y() - h * 0.01), h * 0.052);
    }
    p.strokePath(torso, QPen(ink, sw, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));

    for (int side : {-1, 1}) {
        const qreal sx = shoulder.x() + side * bw * 0.92;
        QPainterPath sode;
        sode.moveTo(sx - h * 0.075, shoulder.y() - h * 0.07);
        sode.lineTo(sx + h * 0.075, shoulder.y() - h * 0.07);
        sode.lineTo(sx + h * 0.095, shoulder.y() + h * 0.14);
        sode.lineTo(sx - h * 0.095, shoulder.y() + h * 0.14);
        sode.closeSubpath();
        p.fillPath(sode, (side * f < 0) ? armorShade : armorFill);
        if (!sil) strokeLine(p, trimA, QPointF(sx - h * 0.08, shoulder.y() + h * 0.09), QPointF(sx + h * 0.08, shoulder.y() + h * 0.09), sf * 1.8);
        p.strokePath(sode, QPen(ink, sw * 0.9, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
    }

    const qreal r = h * 0.088;
    drawMangaFace(p, headC, f, r, SPARK_AMBER, pose.expressionIntensity, ink, alpha, sil, sf);
    if (!sil) {
        QPainterPath mask;
        mask.moveTo(headC.x() - f * r * 0.5, headC.y() + r * 0.08);
        mask.lineTo(headC.x() + f * r * 1.0, headC.y() + r * 0.12);
        mask.lineTo(headC.x() + f * r * 0.45, headC.y() + r * 1.05);
        mask.lineTo(headC.x() - f * r * 0.65, headC.y() + r * 0.72);
        mask.closeSubpath();
        p.fillPath(mask, withAlpha(IRON_DARK, alpha));
        p.strokePath(mask, QPen(trimA, sf));
    }

    const qreal yB = headC.y() - r * 0.35;
    const qreal yT = headC.y() - r * 2.25;
    const qreal yM = headC.y() - r * 1.55;
    QPainterPath towerHelm;
    towerHelm.moveTo(headC.x() - r * 1.35, yB);
    towerHelm.lineTo(headC.x() - r * 1.25, yT);
    towerHelm.lineTo(headC.x() - r * 0.48, yT);
    towerHelm.lineTo(headC.x() - r * 0.48, yM);
    towerHelm.lineTo(headC.x() + r * 0.48, yM);
    towerHelm.lineTo(headC.x() + r * 0.48, yT);
    towerHelm.lineTo(headC.x() + r * 1.25, yT);
    towerHelm.lineTo(headC.x() + r * 1.35, yB);
    towerHelm.closeSubpath();
    p.fillPath(towerHelm, trimA);
    p.strokePath(towerHelm, QPen(ink, sw, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));

    const QPointF hand(shoulder.x() + f * std::cos(pose.frontArmAngle) * h * 0.28,
                       shoulder.y() + std::sin(pose.frontArmAngle) * h * 0.28);
    drawSculptedLimb(p, shoulder, hand, h * 0.068, h * 0.052, armorFill, ink, sw);
    drawColossalKanabo(p, hand, f, pose.weaponAngle, h, trimA, ink, alpha, sil);
}

// =============================================================================
// ARCHETYPE 5: QUEEN — Onna-Bugeisha Blossom Empress (Twin Katanas & Silk Ribbons!)
// =============================================================================

void drawOnnaBugeishaEmpress(QPainter &p, const RoninFighterPose &pose, QColor cloth, QColor shade, QColor /*trim*/, QColor /*sash*/, qreal h, qreal alpha) {
    const qreal f = pose.facing;
    const QColor ink = withAlpha(INK_SUMI, alpha);
    const qreal sw = std::max(2.0, h * 0.013);
    const qreal sf = std::max(1.2, h * 0.008);
    const bool sil = pose.silhouetteOnly;
    const QColor fill = sil ? INK_SUMI : withAlpha(cloth, alpha);
    const QColor shadeCol = sil ? INK_SUMI : withAlpha(shade, alpha);
    const QColor trimA = sil ? QColor(Qt::white) : withAlpha(GOLD_IMPERIAL, alpha);
    const QColor sashA = sil ? INK_SUMI : withAlpha(CRIMSON_SILK, alpha);

    const QPointF hip(pose.root.x(), pose.root.y() - h * (0.45 - 0.09 * pose.crouch));
    const QPointF shoulder(hip.x() + f * std::sin(pose.torsoLean) * h * 0.28, hip.y() - std::cos(pose.torsoLean) * h * 0.28);
    const QPointF headC(shoulder.x() + f * h * 0.03, shoulder.y() - h * 0.105);
    const qreal wave = std::sin(pose.sashPhase * 1.6) * h * 0.085 * pose.cloakBillow;
    const qreal wave2 = std::cos(pose.sashPhase * 1.2) * h * 0.065 * pose.cloakBillow;

    for (int rIdx = 0; rIdx <= 1; ++rIdx) {
        const qreal w1 = (rIdx == 0) ? wave : -wave2;
        const qreal w2 = (rIdx == 0) ? -wave2 : wave;
        QPainterPath ribbon;
        ribbon.moveTo(hip.x() - f * h * 0.03, hip.y());
        ribbon.cubicTo(hip.x() - f * h * 0.30, hip.y() - h * (0.20 - rIdx * 0.10) + w1,
                       hip.x() - f * h * 0.58, hip.y() + h * (0.14 - rIdx * 0.26) + w2,
                       hip.x() - f * h * 0.80, hip.y() - h * (0.04 - rIdx * 0.20) + w1 * 0.7);
        p.strokePath(ribbon, QPen(sil ? INK_SUMI : (rIdx == 0 ? sashA : trimA), h * (0.046 - rIdx * 0.016), Qt::SolidLine, Qt::RoundCap));
    }

    const QPointF bElbow(shoulder.x() + f * std::cos(pose.backArmAngle + 0.24) * h * 0.13,
                         shoulder.y() + std::sin(pose.backArmAngle + 0.24) * h * 0.13);
    const QPointF bHand(bElbow.x() + f * std::cos(pose.backArmAngle - 0.18) * h * 0.125,
                        bElbow.y() + std::sin(pose.backArmAngle - 0.18) * h * 0.125);
    QPainterPath bSleeve;
    bSleeve.moveTo(shoulder);
    bSleeve.lineTo(bHand);
    bSleeve.quadTo((shoulder.x() + bHand.x()) * 0.5 - f * h * 0.05, std::max(shoulder.y(), bHand.y()) + h * 0.20, shoulder.x(), shoulder.y() + h * 0.13);
    bSleeve.closeSubpath();
    p.fillPath(bSleeve, shadeCol);
    p.strokePath(bSleeve, QPen(ink, sw * 0.82, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
    drawForgedKatana(p, bHand, f, pose.offhandWeaponAngle, h * 0.70, trimA, ink, alpha, h, false, sil);

    const QPointF bFoot(pose.root.x() - f * h * 0.20, pose.root.y());
    const QPointF bKnee((hip.x() + bFoot.x()) * 0.5 + f * h * 0.055, (hip.y() + bFoot.y()) * 0.5 - h * 0.04);
    const QPointF fFoot(pose.root.x() + f * h * 0.21, pose.root.y());
    const QPointF fKnee((hip.x() + fFoot.x()) * 0.5 + f * h * 0.075, (hip.y() + fFoot.y()) * 0.5 - h * 0.045);
    drawSculptedLimb(p, hip, bKnee, h * 0.044, h * 0.032, shadeCol, ink, sw);
    drawSculptedLimb(p, bKnee, bFoot, h * 0.030, h * 0.020, sil ? INK_SUMI : withAlpha(IRON_DARK, alpha), ink, sw);
    drawSculptedLimb(p, hip, fKnee, h * 0.046, h * 0.033, fill, ink, sw);
    drawSculptedLimb(p, fKnee, fFoot, h * 0.031, h * 0.020, sil ? INK_SUMI : withAlpha(IRON_DARK, alpha), ink, sw);

    QPainterPath skirt;
    skirt.moveTo(hip.x() - h * 0.068, hip.y() - h * 0.01);
    skirt.lineTo(hip.x() + h * 0.068, hip.y() - h * 0.01);
    skirt.quadTo(fKnee.x() + f * h * 0.08, fKnee.y() + h * 0.06, fFoot.x() + f * h * 0.04, pose.root.y() - h * 0.14);
    skirt.quadTo(pose.root.x() - f * h * 0.12, pose.root.y() - h * 0.06 + wave * 0.25, hip.x() - f * h * 0.42, pose.root.y() - h * 0.10 + wave * 0.45);
    skirt.closeSubpath();
    p.fillPath(skirt, sashA);
    if (!sil) p.strokePath(skirt, QPen(trimA, sf * 1.7, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
    p.strokePath(skirt, QPen(ink, sw, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));

    QPainterPath torso;
    torso.moveTo(shoulder.x() - h * 0.072, shoulder.y());
    torso.lineTo(shoulder.x() + h * 0.072, shoulder.y());
    torso.lineTo(hip.x() + h * 0.056, hip.y() + h * 0.02);
    torso.lineTo(hip.x() - h * 0.056, hip.y() + h * 0.02);
    torso.closeSubpath();
    p.fillPath(torso, fill);
    if (!sil) {
        strokeLine(p, sashA, QPointF(shoulder.x() - f * h * 0.035, shoulder.y() + h * 0.01), QPointF(hip.x() + f * h * 0.035, hip.y() - h * 0.03), h * 0.024);
        strokeLine(p, trimA, QPointF(hip.x() - h * 0.068, hip.y() - h * 0.015), QPointF(hip.x() + h * 0.068, hip.y() - h * 0.015), h * 0.046);
    }
    p.strokePath(torso, QPen(ink, sw, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));

    const qreal r = h * 0.076;
    QPainterPath hair;
    hair.moveTo(headC.x() + f * r * 0.65, headC.y() - r * 0.72);
    hair.quadTo(headC.x() - f * r * 0.65, headC.y() - r * 1.48, headC.x() - f * r * 1.65, headC.y() - r * 0.45);
    hair.cubicTo(headC.x() - f * r * 3.2, headC.y() + r * 0.35 + wave,
                 headC.x() - f * r * 4.2, headC.y() + r * 1.75 - wave,
                 headC.x() - f * r * 3.0, headC.y() + r * 2.95);
    hair.quadTo(headC.x() - f * r * 1.5, headC.y() + r * 1.30, headC.x() - f * r * 0.55, headC.y() + r * 0.40);
    hair.closeSubpath();
    p.fillPath(hair, sil ? INK_SUMI : withAlpha(QColor(0x13, 0x16, 0x1D), alpha));
    p.strokePath(hair, QPen(ink, sf, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
    drawMangaFace(p, headC, f, r, GOLD_LIGHT, pose.expressionIntensity, ink, alpha, sil, sf);

    QPainterPath diadem;
    diadem.moveTo(headC.x() - r * 0.98, headC.y() - r * 0.65);
    diadem.lineTo(headC.x() - r * 1.25, headC.y() - r * 2.05);
    diadem.lineTo(headC.x() - r * 0.30, headC.y() - r * 1.18);
    diadem.lineTo(headC.x(), headC.y() - r * 2.55);
    diadem.lineTo(headC.x() + r * 0.30, headC.y() - r * 1.18);
    diadem.lineTo(headC.x() + r * 1.25, headC.y() - r * 2.05);
    diadem.lineTo(headC.x() + r * 0.98, headC.y() - r * 0.65);
    diadem.closeSubpath();
    p.fillPath(diadem, trimA);
    p.strokePath(diadem, QPen(ink, sf, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
    if (!sil) {
        p.setPen(Qt::NoPen);
        p.setBrush(withAlpha(CRIMSON_SILK, alpha));
        p.drawEllipse(QPointF(headC.x(), headC.y() - r * 1.12), r * 0.24, r * 0.24);
    }

    const QPointF fElbow(shoulder.x() + f * std::cos(pose.frontArmAngle - 0.16) * h * 0.135,
                         shoulder.y() + std::sin(pose.frontArmAngle - 0.16) * h * 0.135);
    const QPointF fHand(fElbow.x() + f * std::cos(pose.frontArmAngle + 0.14) * h * 0.135,
                        fElbow.y() + std::sin(pose.frontArmAngle + 0.14) * h * 0.135);
    QPainterPath sleeve;
    sleeve.moveTo(shoulder);
    sleeve.lineTo(fHand);
    sleeve.quadTo((shoulder.x() + fHand.x()) * 0.5, std::max(shoulder.y(), fHand.y()) + h * 0.22, shoulder.x(), shoulder.y() + h * 0.15);
    sleeve.closeSubpath();
    p.fillPath(sleeve, fill);
    if (!sil) {
        strokeLine(p, sashA, QPointF(shoulder.x(), shoulder.y() + h * 0.13), QPointF((shoulder.x() + fHand.x()) * 0.5, std::max(shoulder.y(), fHand.y()) + h * 0.16), sf * 1.8);
    }
    p.strokePath(sleeve, QPen(ink, sw * 0.85, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
    drawForgedKatana(p, fHand, f, pose.weaponAngle, h * 0.74, trimA, ink, alpha, h, false, sil);
}

// =============================================================================
// ARCHETYPE 6: KING — Supreme Shogun (Imperial Cape, Solar Crown & Odachi!)
// =============================================================================

void drawSupremeShogun(QPainter &p, const RoninFighterPose &pose, QColor cloth, QColor shade, QColor /*trim*/, QColor sash, qreal h, qreal alpha) {
    const qreal f = pose.facing;
    const QColor ink = withAlpha(INK_SUMI, alpha);
    const qreal sw = std::max(2.3, h * 0.015);
    const qreal sf = std::max(1.4, h * 0.009);
    const bool sil = pose.silhouetteOnly;
    const QColor fill = sil ? INK_SUMI : withAlpha(cloth, alpha);
    const QColor shadeCol = sil ? INK_SUMI : withAlpha(shade, alpha);
    const QColor trimA = sil ? QColor(Qt::white) : withAlpha(GOLD_IMPERIAL, alpha);
    const QColor capeCol = sil ? INK_SUMI : withAlpha(sash, alpha);

    const QPointF hip(pose.root.x(), pose.root.y() - h * (0.46 - 0.10 * pose.crouch));
    const QPointF shoulder(hip.x() + f * std::sin(pose.torsoLean) * h * 0.34, hip.y() - std::cos(pose.torsoLean) * h * 0.34);
    const QPointF headC(shoulder.x() + f * h * 0.03, shoulder.y() - h * 0.105);
    const qreal wave = std::sin(pose.sashPhase * 1.1) * h * 0.08 * pose.cloakBillow;

    QPainterPath grandCape;
    grandCape.moveTo(shoulder.x() - f * h * 0.05, shoulder.y() - h * 0.02);
    grandCape.cubicTo(shoulder.x() - f * h * 0.42, shoulder.y() - h * 0.10 + wave,
                      hip.x() - f * h * 0.68, hip.y() + h * 0.04 - wave,
                      pose.root.x() - f * h * 0.72, pose.root.y() - h * 0.04 + wave * 0.5);
    grandCape.quadTo(pose.root.x() - f * h * 0.34, pose.root.y() + h * 0.02 - wave * 0.4, hip.x() - f * h * 0.04, pose.root.y() - h * 0.08);
    grandCape.closeSubpath();
    p.fillPath(grandCape, capeCol);
    if (!sil) p.strokePath(grandCape, QPen(trimA, sf * 2.2, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
    p.strokePath(grandCape, QPen(ink, sw, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));

    if (!sil) {
        p.setPen(Qt::NoPen);
        p.setBrush(withAlpha(GOLD_IMPERIAL, 0.24 * alpha));
        p.drawEllipse(QPointF(shoulder.x(), headC.y()), h * 0.32, h * 0.32);
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlpha(GOLD_LIGHT, 0.55 * alpha), sf * 1.4));
        p.drawEllipse(QPointF(shoulder.x(), headC.y()), h * 0.25, h * 0.25);
    }

    drawSculptedLimb(p, hip, QPointF(pose.root.x() - f * h * 0.22, pose.root.y()), h * 0.072, h * 0.045, shadeCol, ink, sw);
    drawSculptedLimb(p, hip, QPointF(pose.root.x() + f * h * 0.22, pose.root.y()), h * 0.076, h * 0.045, fill, ink, sw);
    drawSculptedLimb(p, shoulder, hip, h * 0.125, h * 0.095, fill, ink, sw);
    if (!sil) {
        strokeLine(p, trimA, QPointF(shoulder.x() - f * h * 0.05, shoulder.y()), QPointF(hip.x() + f * h * 0.05, hip.y()), h * 0.026);
        strokeLine(p, capeCol, QPointF(hip.x() - h * 0.10, hip.y() - h * 0.02), QPointF(hip.x() + h * 0.10, hip.y() - h * 0.02), h * 0.048);
    }

    const qreal r = h * 0.088;
    drawMangaFace(p, headC, f, r, GOLD_LIGHT, pose.expressionIntensity, ink, alpha, sil, sf);
    QPainterPath helm;
    helm.moveTo(headC.x() - f * r * 1.35, headC.y() + r * 0.12);
    helm.quadTo(headC.x() - f * r * 1.25, headC.y() - r * 1.35, headC.x() + f * r * 1.25, headC.y() - r * 0.25);
    helm.lineTo(headC.x() - f * r * 1.50, headC.y() + r * 0.72);
    helm.closeSubpath();
    p.fillPath(helm, fill);
    p.strokePath(helm, QPen(ink, sw, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));

    QPainterPath antlers;
    antlers.moveTo(headC.x() - r * 0.95, headC.y() - r * 0.90);
    antlers.lineTo(headC.x() - r * 2.15, headC.y() - r * 2.85);
    antlers.lineTo(headC.x() - r * 0.45, headC.y() - r * 1.65);
    antlers.lineTo(headC.x(), headC.y() - r * 3.15);
    antlers.lineTo(headC.x() + r * 0.45, headC.y() - r * 1.65);
    antlers.lineTo(headC.x() + r * 2.15, headC.y() - r * 2.85);
    antlers.lineTo(headC.x() + r * 0.95, headC.y() - r * 0.90);
    antlers.closeSubpath();
    p.fillPath(antlers, trimA);
    p.strokePath(antlers, QPen(ink, sf, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
    if (!sil) {
        p.setPen(QPen(trimA, sf));
        p.setBrush(withAlpha(CRIMSON_SILK, alpha));
        p.drawEllipse(QPointF(headC.x(), headC.y() - r * 1.48), r * 0.42, r * 0.42);
    }

    const QPointF fHand(shoulder.x() + f * std::cos(pose.frontArmAngle) * h * 0.26,
                        shoulder.y() + std::sin(pose.frontArmAngle) * h * 0.26);
    drawSculptedLimb(p, shoulder, fHand, h * 0.052, h * 0.036, fill, ink, sw);
    drawForgedKatana(p, fHand, f, pose.weaponAngle, h * 1.08, trimA, ink, alpha, h, true, sil);
}

void drawMangaArchetype(QPainter &p, const RoninFighterPose &pose, PieceType pt, QColor cloth, QColor shade, QColor trim, QColor sash, qreal unitH, qreal alpha) {
    if (alpha <= 0.02) return;
    const QPointF pivot(pose.root.x(), pose.root.y() - unitH * 0.45);
    const bool doRoll = std::abs(pose.bodyRollDeg) > 0.5;
    if (doRoll) {
        p.save();
        p.translate(pivot);
        p.rotate(pose.bodyRollDeg);
        p.translate(-pivot);
    }
    switch (pt) {
    case PieceType::Pawn:   drawAikidoBudoka(p, pose, cloth, shade, trim, sash, unitH, alpha); break;
    case PieceType::Knight: drawMountedSamuraiCavalry(p, pose, cloth, shade, trim, sash, unitH, alpha); break;
    case PieceType::Bishop: drawLevitatingOnmyoji(p, pose, cloth, shade, trim, sash, unitH, alpha); break;
    case PieceType::Rook:   drawFortressSiegeTitan(p, pose, cloth, shade, trim, sash, unitH, alpha); break;
    case PieceType::Queen:  drawOnnaBugeishaEmpress(p, pose, cloth, shade, trim, sash, unitH, alpha); break;
    case PieceType::King:   drawSupremeShogun(p, pose, cloth, shade, trim, sash, unitH, alpha); break;
    default: break;
    }
    if (doRoll) p.restore();
}

// =============================================================================
// ANIME / MANGA ELEMENTAL VFX PRIMITIVES
// =============================================================================

void drawAikidoKiSpiral(QPainter &p, QPointF center, qreal radius, qreal phase, qreal alpha) {
    if (alpha <= 0.03) return;
    for (int arm = 0; arm <= 2; ++arm) {
        const qreal baseA = phase * 5.2 + arm * (2.0 * kPi / 3.0);
        QPainterPath spiral;
        for (int s = 0; s <= 16; ++s) {
            const qreal u = s / 16.0;
            const qreal a = baseA + u * 2.5;
            const qreal r = radius * (0.20 + 0.80 * u);
            const QPointF pt(center.x() + std::cos(a) * r, center.y() + std::sin(a) * r);
            if (s == 0) spiral.moveTo(pt); else spiral.lineTo(pt);
        }
        p.strokePath(spiral, QPen(withAlpha(AIKIDO_CYAN, 0.72 * alpha), radius * 0.11, Qt::SolidLine, Qt::RoundCap));
        p.strokePath(spiral, QPen(withAlpha(STEEL_BRIGHT, 0.92 * alpha), radius * 0.042, Qt::SolidLine, Qt::RoundCap));
    }
}

void drawSpearVortexCone(QPainter &p, QPointF tip, qreal facing, qreal length, qreal radius, qreal phase, QColor accent, qreal alpha) {
    if (alpha <= 0.03) return;
    QPainterPath cone;
    cone.moveTo(tip);
    cone.lineTo(tip.x() - facing * length, tip.y() - radius);
    cone.lineTo(tip.x() - facing * length * 0.82, tip.y());
    cone.lineTo(tip.x() - facing * length, tip.y() + radius);
    cone.closeSubpath();
    p.fillPath(cone, withAlpha(accent, 0.24 * alpha));
    p.strokePath(cone, QPen(withAlpha(STEEL_BRIGHT, 0.80 * alpha), radius * 0.08, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
    p.setBrush(Qt::NoBrush);
    for (int i = 1; i <= 4; ++i) {
        const qreal frac = i / 4.5;
        const qreal rx = tip.x() - facing * length * frac;
        const qreal rr = radius * frac * 0.85;
        const qreal w = rr * 0.32;
        p.setPen(QPen(withAlpha((i % 2 == 0) ? accent : STEEL_BRIGHT, (0.90 - frac * 0.35) * alpha), radius * 0.075));
        p.drawEllipse(QRectF(rx - w, tip.y() - rr + std::sin(phase * 10.0 + i) * 3.0, w * 2.0, rr * 2.0));
    }
}

void drawOnmyojiSpiritPillar(QPainter &p, qreal centerX, qreal panelTop, qreal groundY, qreal beamWidth, qreal u, qreal alpha) {
    if (alpha <= 0.02) return;
    const qreal half = beamWidth * 0.5;
    p.setPen(Qt::NoPen);
    p.setBrush(withAlpha(JADE_CHI, 0.45 * alpha));
    p.drawEllipse(QRectF(centerX - beamWidth * 0.92, groundY - beamWidth * 0.16, beamWidth * 1.84, beamWidth * 0.32));
    p.setBrush(Qt::NoBrush);
    p.setPen(QPen(withAlpha(GOLD_LIGHT, 0.90 * alpha), 3.2));
    p.drawEllipse(QRectF(centerX - beamWidth * 0.78, groundY - beamWidth * 0.12, beamWidth * 1.56, beamWidth * 0.24));

    QLinearGradient grad(centerX - half * 1.45, 0, centerX + half * 1.45, 0);
    grad.setColorAt(0.0, Qt::transparent);
    grad.setColorAt(0.25, withAlpha(JADE_CHI, 0.72 * alpha));
    grad.setColorAt(0.50, withAlpha(STEEL_BRIGHT, 0.96 * alpha));
    grad.setColorAt(0.75, withAlpha(JADE_CHI, 0.72 * alpha));
    grad.setColorAt(1.0, Qt::transparent);
    p.fillRect(QRectF(centerX - half * 1.45, panelTop - 16.0, beamWidth * 2.90, groundY - panelTop + 20.0), grad);

    for (int helix : {-1, 1}) {
        QPainterPath path;
        for (int k = 0; k <= 18; ++k) {
            const qreal frac = k / 18.0;
            const qreal y = groundY - (groundY - panelTop) * frac;
            const qreal x = centerX + std::sin(frac * kPi * 4.0 + u * 14.0) * half * 0.85 * helix;
            if (k == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        p.strokePath(path, QPen(withAlpha(GOLD_LIGHT, 0.92 * alpha), beamWidth * 0.06, Qt::SolidLine, Qt::RoundCap));
    }
}

void drawChiMandalaShield(QPainter &p, QPointF center, qreal radius, qreal phase, qreal crackProgress, qreal alpha) {
    if (alpha <= 0.02 || radius <= 2.0) return;
    QRadialGradient g(center, radius * 1.15);
    g.setColorAt(0.0, withAlpha(JADE_CHI, 0.28 * alpha));
    g.setColorAt(1.0, Qt::transparent);
    p.setPen(Qt::NoPen);
    p.setBrush(g);
    p.drawEllipse(center, radius * 1.15, radius * 1.15);
    p.setBrush(Qt::NoBrush);
    p.setPen(QPen(withAlpha(JADE_CHI, 0.90 * alpha), radius * 0.07));
    p.drawEllipse(center, radius, radius);
    p.setPen(QPen(withAlpha(GOLD_IMPERIAL, 0.80 * alpha), radius * 0.036));
    p.drawEllipse(center, radius * 0.78, radius * 0.78);

    QPainterPath star;
    for (int i = 0; i <= 5; ++i) {
        const int idx = (i * 2) % 5;
        const qreal a = phase * 0.7 + idx * (2.0 * kPi / 5.0) - kPi * 0.5;
        const QPointF pt(center.x() + std::cos(a) * radius * 0.76, center.y() + std::sin(a) * radius * 0.76);
        if (i == 0) star.moveTo(pt); else star.lineTo(pt);
    }
    p.strokePath(star, QPen(withAlpha(GOLD_LIGHT, 0.86 * alpha), radius * 0.042, Qt::SolidLine, Qt::RoundCap, Qt::MiterJoin));

    if (crackProgress > 0.02) {
        const qreal c = clamp01(crackProgress);
        for (int k = 0; k < 6; ++k) {
            const qreal a = k * 60.0 * kPi / 180.0 + 0.3;
            QPainterPath crack;
            crack.moveTo(center);
            crack.lineTo(center.x() + std::cos(a + 0.16) * radius * 0.5 * c, center.y() + std::sin(a + 0.16) * radius * 0.5 * c);
            crack.lineTo(center.x() + std::cos(a - 0.10) * radius * c, center.y() + std::sin(a - 0.10) * radius * c);
            p.strokePath(crack, QPen(withAlpha(STEEL_BRIGHT, 0.95 * alpha), radius * 0.045, Qt::SolidLine, Qt::RoundCap));
        }
    }
}

void drawCrimsonLotusSupernova(QPainter &p, QPointF center, qreal radius, qreal u, qreal alpha) {
    if (alpha <= 0.02 || radius <= 2.0) return;
    const qreal fade = clamp01(1.0 - u);
    const qreal bloom = clamp01(std::sin(std::min(1.0, u * 1.15) * kPi));

    const qreal haloR = radius * (0.95 + 0.55 * u);
    QRadialGradient g(center, haloR);
    g.setColorAt(0.0, withAlpha(GOLD_LIGHT, 0.65 * fade));
    g.setColorAt(0.55, withAlpha(CRIMSON_SILK, 0.42 * fade));
    g.setColorAt(1.0, Qt::transparent);
    p.setPen(Qt::NoPen);
    p.setBrush(g);
    p.drawEllipse(center, haloR, haloR);

    for (int i = 0; i < 8; ++i) {
        const qreal deg = i * 45.0 + u * 52.0;
        const qreal petalLen = radius * (0.58 + 0.52 * u);
        const qreal petalW = radius * (0.24 * (0.65 + 0.35 * bloom));
        p.save();
        p.translate(center);
        p.rotate(deg);
        QPainterPath pet;
        pet.moveTo(0, -radius * 0.10);
        pet.cubicTo(-petalW, -petalLen * 0.45, -petalW * 0.72, -petalLen * 0.88, 0, -petalLen);
        pet.cubicTo(petalW * 0.72, -petalLen * 0.88, petalW, -petalLen * 0.45, 0, -radius * 0.10);
        pet.closeSubpath();
        p.fillPath(pet, withAlpha((i % 2 == 0) ? CRIMSON_SILK : PETAL_BLUSH, 0.68 * fade));
        p.strokePath(pet, QPen(withAlpha(GOLD_LIGHT, 0.88 * fade), std::max(1.4, radius * 0.024 * fade), Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
        p.strokePath(pet, QPen(withAlpha(INK_SUMI, 0.55 * fade), 1.2, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
        p.restore();
    }
    p.setBrush(Qt::NoBrush);
    p.setPen(QPen(withAlpha(GOLD_IMPERIAL, 0.86 * fade), radius * 0.036 * fade));
    p.drawEllipse(center, radius * (0.34 + 0.82 * u), radius * (0.34 + 0.82 * u));
}

void drawSumiGoldenDragon(QPainter &p, QPointF start, QPointF end, qreal amplitude, QColor accent, qreal alpha, qreal phase) {
    if (alpha <= 0.03) return;
    const qreal dx = end.x() - start.x();
    const qreal dy = end.y() - start.y();
    const qreal len = std::max(1.0, std::hypot(dx, dy));
    const qreal nx = -dy / len;
    const qreal ny = dx / len;
    QPainterPath body;
    for (int i = 0; i <= 18; ++i) {
        const qreal u = i / 18.0;
        const qreal env = std::sin(u * kPi);
        const qreal wave = std::sin(u * kPi * 2.5 - phase * 6.0) * amplitude * (0.35 + 0.65 * env);
        const QPointF pt(start.x() + dx * u + nx * wave, start.y() + dy * u + ny * wave);
        if (i == 0) body.moveTo(pt); else body.lineTo(pt);
    }
    p.strokePath(body, QPen(withAlpha(INK_SUMI, 0.78 * alpha), amplitude * 0.64, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
    p.strokePath(body, QPen(withAlpha(accent, 0.92 * alpha), amplitude * 0.36, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
    p.strokePath(body, QPen(withAlpha(GOLD_LIGHT, 0.94 * alpha), amplitude * 0.13, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));

    const qreal s = amplitude * 0.65;
    const qreal ux = dx / len;
    const qreal uy = dy / len;
    QPainterPath head;
    head.moveTo(end.x() + ux * s, end.y() + uy * s);
    head.lineTo(end.x() - ux * s * 0.35 + nx * s * 0.68, end.y() - uy * s * 0.35 + ny * s * 0.68);
    head.lineTo(end.x() - ux * s * 0.75, end.y() - uy * s * 0.75);
    head.lineTo(end.x() - ux * s * 0.25 - nx * s * 0.62, end.y() - uy * s * 0.25 - ny * s * 0.62);
    head.closeSubpath();
    p.fillPath(head, withAlpha(accent, 0.96 * alpha));
    p.strokePath(head, QPen(withAlpha(INK_SUMI, 0.90 * alpha), amplitude * 0.08, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
    p.setPen(Qt::NoPen);
    p.setBrush(withAlpha(STEEL_BRIGHT, alpha));
    p.drawEllipse(QPointF(end.x() + nx * amplitude * 0.15, end.y() + ny * amplitude * 0.15), amplitude * 0.11, amplitude * 0.11);
}

void drawMangaSpeedLines(QPainter &p, QPointF focalPoint, qreal panelLeft, qreal panelTop, qreal panelW, qreal panelH, int lineCount, qreal innerClearR, QColor color, qreal alpha, int seed = 73, bool horizontalOnly = false) {
    if (alpha <= 0.02) return;
    if (horizontalOnly) {
        for (int i = 0; i < lineCount; ++i) {
            const uint32_t h = static_cast<uint32_t>((static_cast<uint64_t>(i) * 2654435761ULL + static_cast<uint64_t>(seed) * 131ULL) >> 16) & 0xFFFFu;
            const qreal y = panelTop + ((i + 0.5) / lineCount) * panelH;
            const qreal w = std::max(1.3, panelH * (0.005 + ((h >> 6) % 10) * 0.0012));
            const qreal xStart = panelLeft + ((h % 35) / 100.0) * panelW;
            strokeLine(p, withAlpha(color, alpha * (0.45 + ((h >> 3) % 55) / 100.0)), QPointF(xStart, y), QPointF(panelLeft + panelW, y), w);
        }
        return;
    }
    const qreal maxDist = std::hypot(panelW, panelH);
    for (int i = 0; i < lineCount; ++i) {
        const uint32_t h = static_cast<uint32_t>((static_cast<uint64_t>(i) * 2654435761ULL + static_cast<uint64_t>(seed) * 131ULL) >> 16) & 0xFFFFu;
        const qreal angle = (static_cast<qreal>(i) / lineCount) * 2.0 * kPi + ((h % 100) / 100.0 - 0.5) * 0.06;
        const qreal innerR = innerClearR * (0.78 + ((h >> 4) % 45) / 100.0);
        const QPointF s(focalPoint.x() + std::cos(angle) * innerR, focalPoint.y() + std::sin(angle) * innerR);
        const QPointF e(focalPoint.x() + std::cos(angle) * maxDist, focalPoint.y() + std::sin(angle) * maxDist);
        const qreal sw = std::max(1.2, panelH * (0.0045 + ((h >> 8) % 10) * 0.0011));
        strokeLine(p, withAlpha(color, alpha * (0.45 + ((h >> 2) % 55) / 100.0)), s, e, sw);
    }
}

void drawMangaScreentoneEdge(QPainter &p, qreal left, qreal top, qreal width, qreal bandHeight, bool fromTop, QColor color, qreal alpha) {
    if (alpha <= 0.02) return;
    const qreal step = std::max(9.0, bandHeight * 0.25);
    p.setPen(Qt::NoPen);
    for (int r = 0; r < 4; ++r) {
        const qreal frac = r / 4.0;
        const qreal y = fromTop ? (top + (r + 0.6) * step) : (top + bandHeight - (r + 0.6) * step);
        const qreal dotR = step * (0.24 * (1.0 - frac * 0.72));
        p.setBrush(withAlpha(color, alpha * (1.0 - frac * 0.65)));
        qreal x = left + ((r % 2 == 1) ? step * 0.5 : 0.0) + step * 0.5;
        while (x < left + width) {
            p.drawEllipse(QPointF(x, y), dotR, dotR);
            x += step;
        }
    }
}

void drawCurvedBladeRibbon(QPainter &p, QPointF pivot, qreal radius, qreal startAngle, qreal sweepAngle, QColor color, QColor coreColor, qreal alpha, qreal maxWidth, bool addInkSplatters = true) {
    if (alpha <= 0.03 || std::abs(sweepAngle) < 0.05) return;
    constexpr int steps = 20;
    for (int i = 0; i < steps; ++i) {
        const qreal a0 = startAngle + sweepAngle * (i / static_cast<qreal>(steps));
        const qreal a1 = startAngle + sweepAngle * ((i + 1) / static_cast<qreal>(steps));
        const QPointF p0(pivot.x() + std::cos(a0) * radius, pivot.y() + std::sin(a0) * radius);
        const QPointF p1(pivot.x() + std::cos(a1) * radius, pivot.y() + std::sin(a1) * radius);
        const qreal u = (i + 1) / static_cast<qreal>(steps);
        const qreal taper = u * u;
        strokeLine(p, withAlpha(INK_SUMI, alpha * 0.62 * taper), p0, p1, maxWidth * 1.18 * taper);
        strokeLine(p, withAlpha(color, alpha * 0.84 * taper), p0, p1, maxWidth * 0.90 * taper);
        strokeLine(p, withAlpha(coreColor, alpha * 0.98 * taper), p0, p1, maxWidth * 0.36 * taper);
    }
    if (addInkSplatters) {
        p.setPen(Qt::NoPen);
        p.setBrush(withAlpha(INK_SUMI, alpha * 0.72));
        for (int k = 0; k < 7; ++k) {
            const qreal a = startAngle + sweepAngle * (0.45 + k * 0.08);
            const qreal sp = radius * (1.06 + (k % 3) * 0.09);
            const qreal r = maxWidth * (0.14 + (k % 2) * 0.08);
            p.drawEllipse(QPointF(pivot.x() + std::cos(a) * sp, pivot.y() + std::sin(a) * sp), r, r);
        }
    }
}

void drawBallisticSparks(QPainter &p, QPointF origin, qreal t, int count, qreal scale, int seed, QColor accentTint = SPARK_AMBER) {
    const qreal fade = clamp01(1.0 - t);
    if (fade <= 0.03) return;
    const qreal g = scale * 1.8;
    for (int i = 0; i < count; ++i) {
        const uint32_t h = static_cast<uint32_t>((static_cast<uint64_t>(i) * 2654435761ULL + static_cast<uint64_t>(seed) * 97ULL) >> 16) & 0xFFFFu;
        const qreal angle = (h % 360) * kPi / 180.0;
        const qreal speed = scale * (0.55 + ((h >> 4) % 100) / 100.0 * 1.25);
        const qreal vx = std::cos(angle) * speed;
        const qreal vy = std::sin(angle) * speed - scale * 0.35;
        const qreal x = origin.x() + vx * t;
        const qreal y = origin.y() + vy * t + 0.5 * g * t * t;
        const qreal pt = std::max(0.0, t - 0.07);
        const qreal tx = origin.x() + vx * pt;
        const qreal ty = origin.y() + vy * pt + 0.5 * g * pt * pt;
        strokeLine(p, withAlpha(t < 0.36 ? SPARK_HOT : accentTint, fade * 0.96), QPointF(tx, ty), QPointF(x, y), std::max(1.8, scale * (0.024 * fade + 0.008)));
    }
}

void drawGroundFractureAndDebris(QPainter &p, QPointF origin, qreal t, qreal scale) {
    const qreal fade = clamp01(1.0 - t);
    if (fade <= 0.03) return;
    for (int i = 0; i < 9; ++i) {
        const qreal a = (i * 40.0 + 10.0) * kPi / 180.0;
        const qreal r1 = scale * (0.38 + 0.22 * t);
        const qreal r2 = scale * (0.72 + 0.48 * t);
        QPainterPath crack;
        crack.moveTo(origin);
        crack.lineTo(origin.x() + std::cos(a + 0.14) * r1, origin.y() + std::sin(a + 0.14) * r1 * 0.26);
        crack.lineTo(origin.x() + std::cos(a - 0.08) * r2, origin.y() + std::sin(a - 0.08) * r2 * 0.26);
        p.strokePath(crack, QPen(withAlpha(INK_SUMI, 0.88 * fade), scale * 0.028, Qt::SolidLine, Qt::RoundCap));
    }
    const qreal g = scale * 2.6;
    for (int i = 0; i < 18; ++i) {
        const qreal a = (i * 20.0 + 12.0) * kPi / 180.0;
        const qreal vx = std::cos(a) * scale * (0.38 + (i % 4) * 0.22);
        const qreal vy = -scale * (1.05 + (i % 3) * 0.34);
        const qreal x = origin.x() + vx * t;
        const qreal y = origin.y() + vy * t + 0.5 * g * t * t;
        const qreal r = scale * (0.032 + (i % 3) * 0.016);
        p.save();
        p.translate(x, y);
        p.rotate(t * 290.0 + i * 40.0);
        p.fillRect(QRectF(-r, -r * 0.75, r * 2.0, r * 1.5), withAlpha((i % 2 == 0) ? QColor(0xDA, 0xD2, 0xC1) : IRON_DARK, fade));
        p.setPen(QPen(withAlpha(INK_SUMI, fade), 1.9));
        p.setBrush(Qt::NoBrush);
        p.drawRect(QRectF(-r, -r * 0.75, r * 2.0, r * 1.5));
        p.restore();
    }
}

void drawDriftingPetals(QPainter &p, QPointF origin, qreal t, qreal facing, int count, qreal scale) {
    const qreal fade = clamp01(1.0 - std::max(0.0, t - 0.55) * 2.2);
    if (fade <= 0.02) return;
    for (int i = 0; i < count; ++i) {
        const qreal phase = i * 1.43;
        const qreal px = origin.x() + facing * scale * (0.12 + 1.05 * t) + std::cos(t * 6.5 + phase) * scale * 0.34;
        const qreal py = origin.y() - scale * 0.32 * std::sin(t * kPi) + std::sin(t * 5.0 + phase) * scale * 0.22 + (i % 5 - 2) * scale * 0.14;
        const qreal r = scale * (0.036 + (i % 3) * 0.010);
        p.save();
        p.translate(px, py);
        p.rotate(t * 240.0 + i * 52.0);
        QPainterPath petal;
        petal.moveTo(-r, 0);
        petal.quadTo(0, -r * 0.75, r, 0);
        petal.quadTo(0, r * 0.75, -r, 0);
        petal.closeSubpath();
        p.fillPath(petal, withAlpha((i % 2 == 0) ? PETAL_CREAM : PETAL_BLUSH, 0.90 * fade));
        p.strokePath(petal, QPen(withAlpha(INK_SUMI, 0.35 * fade), 1.1));
        p.restore();
    }
}

void drawImpactBurst(QPainter &p, QPointF center, qreal t, QColor accent, qreal scale, qreal ringScale = 0.75) {
    const qreal fade = clamp01(1.0 - t);
    if (fade <= 0.02) return;
    const qreal rad = scale * (0.42 + 0.62 * t);
    QRadialGradient g(center, rad);
    g.setColorAt(0.0, withAlpha(STEEL_BRIGHT, 0.88 * fade));
    g.setColorAt(0.5, withAlpha(accent, 0.46 * fade));
    g.setColorAt(1.0, Qt::transparent);
    p.setPen(Qt::NoPen);
    p.setBrush(g);
    p.drawEllipse(center, rad, rad);
    p.setBrush(Qt::NoBrush);
    p.setPen(QPen(withAlpha(accent, 0.84 * fade), scale * 0.044 * fade));
    const qreal rr = scale * (0.24 + ringScale * t);
    p.drawEllipse(center, rr, rr);
}

// =============================================================================
// MANGA CONTEXT, BACKDROP, STAMPS & 6 PIECE-SPECIFIC CHOREOGRAPHIES
// =============================================================================

struct MangaCtx {
    qreal p = 0.0;
    qreal panelTop = 0.0;
    qreal panelW = 0.0;
    qreal panelH = 0.0;
    qreal centerX = 0.0;
    qreal groundY = 0.0;
    qreal unitH = 0.0;
    qreal facing = 1.0;
    Piece attacker;
    Piece defender;
    QColor atkCloth, atkShadow, atkTrim, atkSash;
    QColor defCloth, defShadow, defTrim, defSash;
};

QString pieceKanji(PieceType pt) {
    switch (pt) {
    case PieceType::Pawn:   return QStringLiteral("合気");
    case PieceType::Knight: return QStringLiteral("騎馬");
    case PieceType::Bishop: return QStringLiteral("陰陽");
    case PieceType::Rook:   return QStringLiteral("城塞");
    case PieceType::Queen:  return QStringLiteral("桜妃");
    case PieceType::King:   return QStringLiteral("将軍");
    default:                return {};
    }
}

QString pieceStyleLabel(PieceType pt) {
    switch (pt) {
    case PieceType::Pawn:   return QStringLiteral("AIKIDO");
    case PieceType::Knight: return QStringLiteral("YARI CAVALRY");
    case PieceType::Bishop: return QStringLiteral("ONMYOJI");
    case PieceType::Rook:   return QStringLiteral("KANABO TITAN");
    case PieceType::Queen:  return QStringLiteral("GUREN OBU");
    case PieceType::King:   return QStringLiteral("SHOGUN");
    default:                return {};
    }
}

void drawGroundShadow(QPainter &p, qreal x, qreal groundY, qreal rx) {
    p.setPen(Qt::NoPen);
    p.setBrush(withAlpha(INK_SUMI, 0.22));
    p.drawEllipse(QRectF(x - rx, groundY - rx * 0.14, rx * 2.0, rx * 0.28));
}

void drawMatchupStamps(QPainter &p, const MangaCtx &c, bool lightOnDark = false) {
    const qreal top = c.panelTop + c.panelH * 0.088;
    const qreal margin = c.panelW * 0.042;
    const Piece leftPiece = (c.facing > 0) ? c.attacker : c.defender;
    const Piece rightPiece = (c.facing > 0) ? c.defender : c.attacker;

    QFont kanjiFont(QStringLiteral("Noto Sans CJK JP"));
    kanjiFont.setPixelSize(static_cast<int>(std::clamp(c.panelH * 0.072, 14.0, 26.0)));
    kanjiFont.setWeight(QFont::Black);

    QFont labelFont(QStringLiteral("Inter"));
    labelFont.setPixelSize(static_cast<int>(std::clamp(c.panelH * 0.032, 9.0, 13.0)));
    labelFont.setWeight(QFont::Bold);
    labelFont.setLetterSpacing(QFont::AbsoluteSpacing, 1.4);

    const QColor kanjiInk = lightOnDark ? withAlpha(QColor(0xFF, 0xF4, 0xE2), 0.94) : withAlpha(INK_SUMI, 0.88);
    const QColor rightBarInk = lightOnDark ? withAlpha(GOLD_IMPERIAL, 0.86) : withAlpha(INK_SUMI, 0.82);
    const QColor leftSubCol = lightOnDark ? withAlpha(GOLD_LIGHT, 0.92) : withAlpha((c.facing > 0) ? c.atkSash : c.defSash, 0.90);
    const QColor rightSubCol = lightOnDark ? withAlpha(GOLD_LIGHT, 0.86) : withAlpha((c.facing > 0) ? c.defSash : c.atkSash, 0.90);

    const QFontMetricsF km(kanjiFont);
    const QFontMetricsF lm(labelFont);
    const qreal kh = km.height();
    const qreal barH = kh * 0.92;

    const QString lk = pieceKanji(leftPiece.type);
    const QString ls = pieceStyleLabel(leftPiece.type);
    const qreal lkw = km.horizontalAdvance(lk);
    p.fillRect(QRectF(margin, top + 2.0, barH * 0.14, barH), withAlpha(CRIMSON_SILK, 0.92));
    p.setFont(kanjiFont);
    p.setPen(kanjiInk);
    p.drawText(QPointF(margin + barH * 0.28, top + km.ascent()), lk);
    p.setFont(labelFont);
    p.setPen(leftSubCol);
    p.drawText(QPointF(margin + barH * 0.28 + lkw + 10.0, top + kh * 0.56 + lm.ascent() * 0.35), ls);

    const QString rk = pieceKanji(rightPiece.type);
    const QString rs = pieceStyleLabel(rightPiece.type);
    const qreal rkw = km.horizontalAdvance(rk);
    const qreal rsw = lm.horizontalAdvance(rs);
    const qreal rx = c.panelW - margin - rkw - barH * 0.28;
    p.fillRect(QRectF(c.panelW - margin - barH * 0.14, top + 2.0, barH * 0.14, barH), rightBarInk);
    p.setFont(kanjiFont);
    p.setPen(kanjiInk);
    p.drawText(QPointF(rx, top + km.ascent()), rk);
    p.setFont(labelFont);
    p.setPen(rightSubCol);
    p.drawText(QPointF(rx - rsw - 10.0, top + kh * 0.56 + lm.ascent() * 0.35), rs);
}

void drawCourtyardBackdrop(QPainter &p, const MangaCtx &c, QColor skyTop, QColor skyBot, qreal speedAlpha, QColor moonTint = CRIMSON_SILK, bool horizontalSpeed = false) {
    const qreal w = c.panelW;
    const qreal h = c.panelH;
    const qreal top = c.panelTop;
    QLinearGradient sky(0, top, 0, top + h);
    sky.setColorAt(0.0, skyTop);
    sky.setColorAt(0.5, PAPER_MIST);
    sky.setColorAt(1.0, skyBot);
    p.fillRect(QRectF(0, top - 24.0, w, h + 48.0), sky);

    const QPointF moonC(c.centerX - c.facing * w * 0.04, top + h * 0.42);
    p.setPen(Qt::NoPen);
    p.setBrush(withAlpha(moonTint, 0.16));
    p.drawEllipse(moonC, h * 0.33, h * 0.33);
    p.setBrush(withAlpha(PAPER_WARM, 0.34));
    p.drawEllipse(QPointF(moonC.x() - 10.0, moonC.y() - 8.0), h * 0.28, h * 0.28);

    QPainterPath ridge;
    ridge.moveTo(0, c.groundY);
    ridge.lineTo(0, top + h * 0.56);
    ridge.quadTo(w * 0.24, top + h * 0.32, w * 0.48, top + h * 0.52);
    ridge.quadTo(w * 0.74, top + h * 0.26, w, top + h * 0.50);
    ridge.lineTo(w, c.groundY);
    ridge.closeSubpath();
    p.fillPath(ridge, withAlpha(INK_WASH, 0.10));

    drawMangaScreentoneEdge(p, 0, top + h * 0.03, w, h * 0.13, true, INK_SUMI, 0.10);
    drawMangaScreentoneEdge(p, 0, top + h * 0.84, w, h * 0.13, false, INK_SUMI, 0.12);
    drawMangaSpeedLines(p, QPointF(c.centerX, c.groundY - c.unitH * 0.45), 0, top, w, h, 36, c.unitH * 0.54,
                        INK_SUMI, speedAlpha, static_cast<int>(c.attacker.type) * 31 + static_cast<int>(c.defender.type) * 7, horizontalSpeed);

    QLinearGradient floorG(0, c.groundY, 0, top + h + 24.0);
    floorG.setColorAt(0.0, withAlpha(QColor(0x28, 0x34, 0x2C), 0.15));
    floorG.setColorAt(1.0, withAlpha(QColor(0x1A, 0x22, 0x1D), 0.32));
    p.fillRect(QRectF(0, c.groundY, w, top + h - c.groundY + 24.0), floorG);
    strokeLine(p, withAlpha(INK_SUMI, 0.72), QPointF(0, c.groundY), QPointF(w, c.groundY), std::max(2.4, h * 0.009));

    drawMatchupStamps(p, c, false);
}

void drawDefenderSimpleBrace(QPainter &p, const MangaCtx &c, QPointF root, qreal phase, qreal threat) {
    const qreal h = c.unitH;
    const qreal df = -c.facing;
    RoninFighterPose pose;
    pose.root = root;
    pose.facing = df;
    pose.sashPhase = phase;
    switch (c.defender.type) {
    case PieceType::Pawn:
        pose.torsoLean = 0.22; pose.crouch = 0.48; pose.frontArmAngle = -0.35; pose.backArmAngle = 0.65; pose.weaponAngle = -0.2; pose.expressionIntensity = 0.85;
        break;
    case PieceType::Knight:
        pose.torsoLean = 0.14; pose.frontArmAngle = -0.25; pose.weaponAngle = -0.35; pose.horseRear = 0.28 * threat; pose.gallopPhase = phase * 0.6; pose.expressionIntensity = 0.85;
        break;
    case PieceType::Bishop:
        pose.torsoLean = 0.04; pose.frontArmAngle = -0.55; pose.backArmAngle = 2.4; pose.hoverHeight = 0.55 + 0.25 * threat; pose.expressionIntensity = 0.90;
        break;
    case PieceType::Rook:
        pose.torsoLean = 0.24; pose.crouch = 0.56; pose.frontArmAngle = -1.15; pose.weaponAngle = -1.55; pose.sashPhase = phase * 0.6; pose.expressionIntensity = 0.85;
        break;
    case PieceType::Queen:
        pose.torsoLean = 0.16; pose.crouch = 0.28; pose.frontArmAngle = -1.15; pose.backArmAngle = 1.35; pose.weaponAngle = -1.45; pose.offhandWeaponAngle = 1.95; pose.cloakBillow = 1.35; pose.expressionIntensity = 0.90;
        break;
    case PieceType::King:
        pose.torsoLean = 0.06; pose.crouch = 0.22; pose.frontArmAngle = -1.30; pose.weaponAngle = -1.62; pose.cloakBillow = 1.50; pose.sashPhase = phase * 0.8; pose.expressionIntensity = 0.95;
        break;
    default: break;
    }
    drawMangaArchetype(p, pose, c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h, 1.0);
    if (c.defender.type == PieceType::Bishop) {
        drawChiMandalaShield(p, QPointF(root.x() + df * h * 0.26, root.y() - h * 0.54), h * 0.36, phase, threat * 0.78, 0.90);
    }
}

// 1. PAWN — Authentic Aikido Tenkan Pivot, Ki Redirection & Ukemi Roll
void drawPawnAikidoThrow(QPainter &p, const MangaCtx &c) {
    const qreal f = c.facing, w = c.panelW, h = c.unitH, t = c.p;
    drawCourtyardBackdrop(p, c, QColor(0xF7, 0xF2, 0xE6), QColor(0xE3, 0xDA, 0xC6),
                          (t >= 0.36 && t <= 0.70) ? 0.16 : 0.06, AIKIDO_CYAN);

    if (t < 0.32) {
        const qreal u = clamp01((t - 0.08) / 0.24);
        const qreal atkX = c.centerX - f * w * 0.16;
        const qreal defX = c.centerX + f * w * (0.34 - 0.32 * u * u);
        drawGroundShadow(p, atkX, c.groundY, h * 0.26);
        drawGroundShadow(p, defX, c.groundY, h * 0.34);

        RoninFighterPose dp;
        dp.root = QPointF(defX, c.groundY); dp.facing = -f; dp.torsoLean = 0.40 * u; dp.crouch = 0.32;
        dp.frontArmAngle = -0.25; dp.backArmAngle = 1.25; dp.weaponAngle = -0.18; dp.gallopPhase = u * 12.0; dp.hoverHeight = 0.55; dp.sashPhase = u * 9.0; dp.expressionIntensity = 0.90;
        drawMangaArchetype(p, dp, c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h, 1.0);

        RoninFighterPose ap;
        ap.root = QPointF(atkX, c.groundY); ap.facing = f; ap.torsoLean = 0.06; ap.crouch = 0.18;
        ap.frontArmAngle = -0.18; ap.backArmAngle = 0.75; ap.weaponAngle = -0.12; ap.sashPhase = u * 5.0; ap.expressionIntensity = 0.85;
        drawMangaArchetype(p, ap, PieceType::Pawn, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1.0);
    } else if (t < 0.64) {
        const qreal u = clamp01((t - 0.32) / 0.32);
        const qreal flow = u * u * (3.0 - 2.0 * u);
        const qreal atkX = c.centerX - f * w * (0.16 - 0.22 * flow);
        const qreal atkFacing = (flow < 0.45) ? f : -f;
        const qreal defX = c.centerX + f * w * (0.02 - 0.34 * flow);
        const qreal defArcY = -std::sin(flow * kPi) * h * 0.16;
        const qreal defTilt = -f * (52.0 * flow + 38.0 * flow * flow);

        drawGroundShadow(p, atkX, c.groundY, h * 0.26);
        drawGroundShadow(p, defX, c.groundY, h * 0.30);

        const QPointF pivotC(c.centerX - f * w * 0.04, c.groundY - h * 0.44);
        drawAikidoKiSpiral(p, pivotC, h * (0.44 + 0.16 * std::sin(u * kPi)), u * 4.5, 0.90);
        QPainterPath stream;
        stream.moveTo(c.centerX + f * w * 0.28, c.groundY - h * 0.46);
        stream.cubicTo(c.centerX + f * w * 0.04, c.groundY - h * 0.70,
                       c.centerX - f * w * 0.14, c.groundY - h * 0.62,
                       defX - f * h * 0.18, c.groundY - h * 0.24);
        const qreal sEnv = std::sin(u * kPi);
        p.strokePath(stream, QPen(withAlpha(AIKIDO_CYAN, 0.62 * sEnv), h * 0.068, Qt::SolidLine, Qt::RoundCap));
        p.strokePath(stream, QPen(withAlpha(STEEL_BRIGHT, 0.90 * sEnv), h * 0.024, Qt::SolidLine, Qt::RoundCap));

        RoninFighterPose dp;
        dp.root = QPointF(defX, c.groundY + defArcY); dp.facing = -f; dp.torsoLean = 0.55; dp.crouch = 0.32;
        dp.bodyRollDeg = defTilt; dp.sashPhase = 8.0 + u * 14.0; dp.expressionIntensity = 0.25;
        drawMangaArchetype(p, dp, c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h, 1.0);

        RoninFighterPose ap;
        ap.root = QPointF(atkX, c.groundY); ap.facing = atkFacing; ap.torsoLean = 0.10; ap.crouch = 0.22;
        ap.frontArmAngle = -0.35 + 0.95 * flow; ap.backArmAngle = 1.15; ap.weaponAngle = -0.20 + 0.85 * flow;
        ap.sashPhase = 6.0 + u * 9.0; ap.expressionIntensity = 0.95;
        drawMangaArchetype(p, ap, PieceType::Pawn, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1.0);
    } else {
        const qreal u = clamp01((t - 0.64) / 0.29);
        const qreal fade = clamp01(1.0 - u);
        const qreal atkX = c.centerX + f * w * 0.08;
        const qreal rollX = c.centerX - f * w * (0.32 + 0.24 * u);
        const qreal ukemiHop = -std::abs(std::sin(u * kPi)) * h * 0.14 * fade;
        drawGroundShadow(p, atkX, c.groundY, h * 0.26);

        const QPointF matContact(c.centerX - f * w * 0.28, c.groundY);
        p.setBrush(Qt::NoBrush);
        for (int ring = 0; ring <= 2; ++ring) {
            const qreal rr = h * (0.20 + (0.85 - ring * 0.20) * u);
            p.setPen(QPen(withAlpha((ring == 1) ? STEEL_BRIGHT : AIKIDO_CYAN, (0.78 - ring * 0.14) * fade), h * (0.032 - ring * 0.006) * fade));
            p.drawEllipse(QRectF(matContact.x() - rr, matContact.y() - rr * 0.20, rr * 2.0, rr * 0.40));
        }

        RoninFighterPose dp;
        dp.root = QPointF(rollX, c.groundY + ukemiHop - h * 0.04); dp.facing = -f; dp.crouch = 0.65;
        dp.bodyRollDeg = -f * (90.0 + 270.0 * u); dp.sashPhase = 16.0 + u * 10.0; dp.expressionIntensity = 0.10;
        drawMangaArchetype(p, dp, c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h,
                           std::clamp(1.0 - std::max(0.0, u - 0.35) * 1.45, 0.12, 1.0));

        RoninFighterPose ap;
        ap.root = QPointF(atkX, c.groundY); ap.facing = -f; ap.torsoLean = 0.04; ap.crouch = 0.16;
        ap.frontArmAngle = 0.42; ap.backArmAngle = 1.45; ap.weaponAngle = 0.48; ap.sashPhase = 14.0 + u * 4.0; ap.expressionIntensity = 0.85;
        drawMangaArchetype(p, ap, PieceType::Pawn, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1.0);
        drawDriftingPetals(p, QPointF(c.centerX, c.groundY - h * 0.42), u, -f, 14, h * 1.15);
    }
}

// 2. KNIGHT — Full Mounted Armored Cavalry Spear Charge & Heroic Rear-Up!
void drawKnightCavalrySpearCharge(QPainter &p, const MangaCtx &c) {
    const qreal f = c.facing, w = c.panelW, h = c.unitH, t = c.p;
    if (t >= 0.54 && t <= 0.60) {
        p.fillRect(QRectF(0, c.panelTop - 24.0, w, c.panelH + 48.0), QColor(0xFF, 0xFD, 0xF7));
        drawMangaSpeedLines(p, QPointF(c.centerX, c.groundY - h * 0.5), 0, c.panelTop, w, c.panelH, 52, 0, INK_SUMI, 0.92, 211, true);
        const qreal atkX = c.centerX - f * w * 0.04;
        const qreal defX = c.centerX + f * w * 0.24;
        RoninFighterPose dp; dp.root = QPointF(defX, c.groundY); dp.facing = -f; dp.torsoLean = -0.55; dp.crouch = 0.45; dp.silhouetteOnly = true;
        drawMangaArchetype(p, dp, c.defender.type, INK_SUMI, INK_SUMI, Qt::white, INK_SUMI, h, 1.0);
        RoninFighterPose ap; ap.root = QPointF(atkX, c.groundY); ap.facing = f; ap.torsoLean = 0.32; ap.frontArmAngle = 0.0; ap.weaponAngle = 0.0; ap.gallopPhase = 18.0; ap.silhouetteOnly = true;
        drawMangaArchetype(p, ap, PieceType::Knight, INK_SUMI, INK_SUMI, Qt::white, INK_SUMI, h, 1.0);
        const qreal sy = c.groundY - h * 0.56;
        strokeLine(p, CRIMSON_SILK, QPointF(atkX, sy), QPointF(f > 0 ? w : 0.0, sy), h * 0.16);
        strokeLine(p, Qt::white, QPointF(atkX, sy), QPointF(f > 0 ? w : 0.0, sy), h * 0.06);
        return;
    }

    drawCourtyardBackdrop(p, c, PAPER_WARM, QColor(0xD5, 0xDA, 0xCC), 0.34, CRIMSON_SILK, true);

    if (t < 0.54) {
        const qreal u = clamp01((t - 0.08) / 0.46);
        const qreal charge = std::clamp(u * u * (2.4 - 1.4 * u), 0.0, 1.05);
        const qreal atkX = c.centerX - f * w * (0.68 - 0.64 * charge);
        const qreal defX = c.centerX + f * w * 0.25;
        drawGroundShadow(p, atkX, c.groundY, h * 0.46);
        drawGroundShadow(p, defX, c.groundY, h * 0.30);
        drawDefenderSimpleBrace(p, c, QPointF(defX, c.groundY), u * 8.0, u);

        RoninFighterPose ap;
        ap.root = QPointF(atkX, c.groundY); ap.facing = f; ap.torsoLean = 0.32; ap.frontArmAngle = 0.02; ap.weaponAngle = 0.02;
        ap.gallopPhase = u * 22.0; ap.sashPhase = u * 16.0; ap.expressionIntensity = 1.0;
        drawMangaArchetype(p, ap, PieceType::Knight, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1.0);

        const QPointF spearTip(atkX + f * h * 1.18, c.groundY - h * 0.58);
        drawSpearVortexCone(p, spearTip, f, h * 0.72, h * 0.24, u * 10.0, c.atkSash, std::clamp(u * 1.4, 0.0, 0.95));

        p.setPen(Qt::NoPen);
        p.setBrush(withAlpha(QColor(0xD5, 0xCC, 0xB8), 0.58 * u));
        for (int k = 0; k < 5; ++k) {
            const qreal dx = atkX - f * h * (0.34 + k * 0.14);
            const qreal dy = c.groundY - h * (0.04 + (k % 3) * 0.05);
            const qreal r = h * (0.045 + k * 0.015);
            p.drawEllipse(QPointF(dx, dy), r, r);
        }
    } else {
        const qreal u = clamp01((t - 0.60) / 0.33);
        const qreal fade = clamp01(1.0 - u);
        const qreal rear = std::sin(std::min(1.0, u * 1.35) * kPi * 0.65);
        const qreal atkX = c.centerX - f * w * 0.06;
        const qreal defX = c.centerX + f * w * (0.28 + 0.24 * u);
        drawGroundShadow(p, atkX, c.groundY, h * 0.42);

        RoninFighterPose dp;
        dp.root = QPointF(defX, c.groundY - std::sin(u * kPi) * h * 0.18); dp.facing = -f;
        dp.torsoLean = -0.68; dp.crouch = 0.55; dp.bodyRollDeg = f * 22.0 * u; dp.sashPhase = 14.0 + u * 8.0; dp.expressionIntensity = 0.15;
        drawMangaArchetype(p, dp, c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h, std::clamp(fade, 0.15, 1.0));

        RoninFighterPose ap;
        ap.root = QPointF(atkX, c.groundY); ap.facing = f; ap.torsoLean = -0.10;
        ap.frontArmAngle = -0.75 * rear; ap.weaponAngle = -0.95 * rear; ap.horseRear = rear; ap.sashPhase = 16.0 + u * 10.0; ap.expressionIntensity = 1.0;
        drawMangaArchetype(p, ap, PieceType::Knight, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1.0);

        const QPointF pierceC(c.centerX + f * w * 0.20, c.groundY - h * 0.56);
        p.setBrush(Qt::NoBrush);
        for (int ring = 0; ring <= 2; ++ring) {
            const qreal rx = pierceC.x() + f * h * (0.12 + ring * 0.20) * u;
            const qreal rr = h * (0.18 + (0.52 - ring * 0.10) * u);
            p.setPen(QPen(withAlpha((ring == 0) ? c.atkSash : GOLD_LIGHT, 0.85 * fade), h * 0.042 * fade));
            p.drawEllipse(QRectF(rx - rr * 0.28, pierceC.y() - rr, rr * 0.56, rr * 2.0));
        }
        drawBallisticSparks(p, pierceC, u, 44, h * 1.1, 239, c.atkSash);
    }
}

// 3. BISHOP — Levitating Onmyoji Talisman Seal & Heavenly Spirit Pillar!
void drawBishopOnmyojiSpellcraft(QPainter &p, const MangaCtx &c) {
    const qreal f = c.facing, w = c.panelW, h = c.unitH, t = c.p;
    drawCourtyardBackdrop(p, c, QColor(0xE5, 0xEF, 0xE8), QColor(0xBB, 0xD3, 0xC4),
                          (t >= 0.54 && t <= 0.82) ? 0.28 : 0.08, JADE_CHI);
    const qreal atkX = c.centerX - f * w * 0.27;
    const qreal defX = c.centerX + f * w * 0.24;
    const QPointF sealCenter(defX, c.groundY - h * 0.44);

    if (t < 0.50) {
        const qreal u = clamp01((t - 0.08) / 0.42);
        const qreal flight = clamp01((u - 0.22) / 0.78);
        drawGroundShadow(p, defX, c.groundY, h * 0.32);
        drawDefenderSimpleBrace(p, c, QPointF(defX, c.groundY), u * 9.0, u);

        RoninFighterPose ap;
        ap.root = QPointF(atkX, c.groundY); ap.facing = f; ap.torsoLean = -0.05;
        ap.frontArmAngle = -0.55 - 0.45 * u; ap.backArmAngle = 2.6; ap.hoverHeight = 0.35 + 0.65 * u; ap.sashPhase = u * 9.0; ap.expressionIntensity = 0.95;
        drawMangaArchetype(p, ap, PieceType::Bishop, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1.0);

        if (flight > 0.0) {
            const qreal ease = 1.0 - (1.0 - flight) * (1.0 - flight);
            for (int k = 0; k < 6; ++k) {
                const qreal a = k * (2.0 * kPi / 6.0) + flight * 2.2;
                const qreal destX = sealCenter.x() + std::cos(a) * h * 0.44;
                const qreal destY = sealCenter.y() + std::sin(a) * h * 0.36;
                const qreal startX = atkX + f * h * 0.24;
                const qreal startY = c.groundY - h * 0.72;
                const qreal tx = startX + (destX - startX) * ease;
                const qreal ty = startY + (destY - startY) * ease - std::sin(ease * kPi) * h * 0.18;
                strokeLine(p, withAlpha(JADE_CHI, 0.45 * (1.0 - ease * 0.4)), QPointF(startX, startY), QPointF(tx, ty), h * 0.016);
                drawOfudaTalisman(p, QPointF(tx, ty), h * 0.11, a * 180.0 / kPi + 90.0, 1.0);
            }
            if (flight > 0.45) {
                const qreal sa = clamp01((flight - 0.45) / 0.55);
                drawChiMandalaShield(p, sealCenter, h * 0.48 * sa, flight * 6.0, 0.0, sa);
            }
        }
    } else {
        const qreal u = clamp01((t - 0.50) / 0.43);
        const qreal beamEnv = clamp01(std::sin(std::min(1.0, u * 1.15) * kPi));
        const qreal fade = clamp01(1.0 - u);

        if (fade > 0.05) {
            RoninFighterPose dp;
            dp.root = QPointF(defX, c.groundY - h * 0.28 * u); dp.facing = -f; dp.torsoLean = -0.35; dp.crouch = 0.2;
            dp.sashPhase = 12.0 + u * 16.0; dp.silhouetteOnly = (u < 0.18);
            drawMangaArchetype(p, dp, c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h, fade);
        }

        drawOnmyojiSpiritPillar(p, defX, c.panelTop, c.groundY, h * (0.46 + 0.28 * beamEnv), u, clamp01(beamEnv * 1.15));

        RoninFighterPose ap;
        ap.root = QPointF(atkX, c.groundY); ap.facing = f; ap.torsoLean = 0.04;
        ap.frontArmAngle = -0.25; ap.backArmAngle = 2.2; ap.hoverHeight = 0.95 - 0.25 * u; ap.sashPhase = 9.0 + u * 8.0; ap.expressionIntensity = 1.0;
        drawMangaArchetype(p, ap, PieceType::Bishop, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1.0);

        p.setPen(Qt::NoPen);
        for (int k = 0; k < 8; ++k) {
            const qreal mx = defX + std::cos(k * 1.9 + u * 5.0) * h * (0.28 + 0.35 * u);
            const qreal my = c.groundY - h * (0.12 + std::fmod(u * 1.3 + k * 0.11, 1.0) * 1.05);
            p.setBrush(withAlpha((k % 2 == 0) ? JADE_CHI : GOLD_LIGHT, fade));
            p.drawEllipse(QPointF(mx, my), h * 0.032, h * 0.032);
        }
        drawBallisticSparks(p, sealCenter, u, 36, h * 1.05, 337, JADE_CHI);
    }
}

// 4. ROOK — Unstoppable Heavy Siege March & Vertical Meteor Kanabo Crush!
void drawRookFortressMeteorCrush(QPainter &p, const MangaCtx &c) {
    const qreal f = c.facing, w = c.panelW, h = c.unitH, t = c.p;
    if (t >= 0.56 && t <= 0.62) {
        p.fillRect(QRectF(0, c.panelTop - 24.0, w, c.panelH + 48.0), QColor(0xFF, 0xFD, 0xF7));
        drawMangaSpeedLines(p, QPointF(c.centerX + f * w * 0.14, c.groundY - h * 0.15), 0, c.panelTop, w, c.panelH, 58, h * 0.28, INK_SUMI, 0.94, 401);
        const qreal atkX = c.centerX - f * w * 0.04;
        const qreal defX = c.centerX + f * w * 0.24;
        RoninFighterPose dp; dp.root = QPointF(defX, c.groundY); dp.facing = -f; dp.crouch = 0.72; dp.silhouetteOnly = true;
        drawMangaArchetype(p, dp, c.defender.type, INK_SUMI, INK_SUMI, Qt::white, INK_SUMI, h, 1.0);
        RoninFighterPose ap; ap.root = QPointF(atkX, c.groundY); ap.facing = f; ap.torsoLean = 0.44; ap.crouch = 0.58; ap.frontArmAngle = 0.75; ap.weaponAngle = 0.92; ap.silhouetteOnly = true;
        drawMangaArchetype(p, ap, PieceType::Rook, INK_SUMI, INK_SUMI, Qt::white, INK_SUMI, h, 1.0);
        const qreal cx = c.centerX + f * w * 0.15;
        strokeLine(p, SPARK_AMBER, QPointF(cx, c.panelTop), QPointF(cx, c.groundY), h * 0.24);
        strokeLine(p, Qt::white, QPointF(cx, c.panelTop), QPointF(cx, c.groundY), h * 0.08);
        return;
    }

    drawCourtyardBackdrop(p, c, QColor(0xF2, 0xEC, 0xE0), QColor(0xCB, 0xC9, 0xC0), (t > 0.42) ? 0.30 : 0.10, SPARK_AMBER);

    if (t < 0.42) {
        const qreal u = clamp01((t - 0.08) / 0.34);
        const qreal stomp = std::abs(std::sin(u * kPi * 2.0));
        const qreal atkX = c.centerX - f * w * (0.34 - 0.22 * u);
        const qreal defX = c.centerX + f * w * 0.24;
        drawGroundShadow(p, atkX, c.groundY, h * 0.44);
        drawGroundShadow(p, defX, c.groundY, h * 0.30);
        drawDefenderSimpleBrace(p, c, QPointF(defX, c.groundY), u * 10.0, u);
        RoninFighterPose ap;
        ap.root = QPointF(atkX, c.groundY - stomp * h * 0.07); ap.facing = f; ap.torsoLean = 0.16;
        ap.crouch = 0.32 + 0.18 * (1.0 - stomp); ap.frontArmAngle = -1.65; ap.weaponAngle = -2.35; ap.sashPhase = u * 5.0; ap.expressionIntensity = 0.9;
        drawMangaArchetype(p, ap, PieceType::Rook, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1.0);
        if (u > 0.42) drawBallisticSparks(p, QPointF(atkX + f * h * 0.22, c.groundY - h * 0.56), (u - 0.42) / 0.58, 18, h * 0.65, 433, SPARK_AMBER);
    } else if (t < 0.56) {
        const qreal u = clamp01((t - 0.42) / 0.14);
        const qreal rise = std::sin(u * kPi * 0.85);
        const qreal atkX = c.centerX - f * w * (0.12 - 0.08 * u);
        const qreal defX = c.centerX + f * w * 0.24;
        drawGroundShadow(p, atkX, c.groundY, h * (0.44 - 0.14 * rise));
        drawGroundShadow(p, defX, c.groundY, h * 0.30);
        drawDefenderSimpleBrace(p, c, QPointF(defX, c.groundY), 10.0 + u * 6.0, 1.0);
        RoninFighterPose ap;
        ap.root = QPointF(atkX, c.groundY - rise * h * 0.44); ap.facing = f; ap.torsoLean = -0.18 + 0.58 * u;
        ap.crouch = 0.25; ap.frontArmAngle = -2.25 + 2.85 * u; ap.weaponAngle = -2.65 + 3.45 * u; ap.sashPhase = 8.0 + u * 6.0; ap.expressionIntensity = 1.0;
        drawMangaArchetype(p, ap, PieceType::Rook, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1.0);
    } else {
        const qreal u = clamp01((t - 0.62) / 0.31);
        const qreal fade = clamp01(1.0 - u);
        const qreal atkX = c.centerX - f * w * 0.04;
        const qreal craterX = c.centerX + f * w * 0.15;
        const qreal defX = c.centerX + f * w * (0.26 + 0.18 * u);
        drawGroundFractureAndDebris(p, QPointF(craterX, c.groundY), u, h * 1.32);
        drawImpactBurst(p, QPointF(craterX, c.groundY - h * 0.14), u, SPARK_AMBER, h * 1.15, 0.95);
        RoninFighterPose dp;
        dp.root = QPointF(defX, c.groundY - std::sin(u * kPi) * h * 0.42); dp.facing = -f; dp.torsoLean = -0.65; dp.bodyRollDeg = f * 75.0 * u; dp.sashPhase = 14.0; dp.expressionIntensity = 0.15;
        drawMangaArchetype(p, dp, c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h, std::clamp(fade, 0.16, 1.0));
        RoninFighterPose ap;
        ap.root = QPointF(atkX, c.groundY); ap.facing = f; ap.torsoLean = 0.42; ap.crouch = 0.56; ap.frontArmAngle = 0.72; ap.weaponAngle = 0.92; ap.sashPhase = 14.0 + u * 4.0; ap.expressionIntensity = 0.95;
        drawMangaArchetype(p, ap, PieceType::Rook, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1.0);
        drawBallisticSparks(p, QPointF(craterX, c.groundY - h * 0.18), u, 48, h * 1.2, 491, SPARK_AMBER);
    }
}

// 5. QUEEN — Moonlit Crimson Lotus Ribbon-Dance (Guren Obu!)
void drawQueenBlossomTeleportBlitz(QPainter &p, const MangaCtx &c) {
    const qreal f = c.facing, w = c.panelW, h = c.unitH, t = c.p, top = c.panelTop;
    const qreal defX = c.centerX + f * w * 0.06;
    const QPointF defC(defX, c.groundY - h * 0.48);
    const QPointF moonC(c.centerX, top + c.panelH * 0.44);
    const qreal moonR = c.panelH * 0.40;

    if (t >= 0.56 && t <= 0.63) {
        const qreal u = (t - 0.56) / 0.07;
        p.fillRect(QRectF(0, top - 24.0, w, c.panelH + 48.0), QColor(0x0E, 0x0B, 0x12));
        p.setPen(Qt::NoPen);
        p.setBrush(QColor(0xFF, 0xF8, 0xEA));
        p.drawEllipse(moonC, moonR * 1.12, moonR * 1.12);
        drawMangaSpeedLines(p, defC, 0, top, w, c.panelH, 54, h * 0.32, QColor(0xFF, 0xF4, 0xE0), 0.38, 599);
        RoninFighterPose dp; dp.root = QPointF(defX, c.groundY); dp.facing = -f; dp.torsoLean = -0.35; dp.crouch = 0.46; dp.silhouetteOnly = true;
        drawMangaArchetype(p, dp, c.defender.type, INK_SUMI, INK_SUMI, Qt::white, INK_SUMI, h, 1.0);
        RoninFighterPose ap;
        ap.root = QPointF(c.centerX + f * w * 0.30, c.groundY - h * 0.14); ap.facing = -f; ap.torsoLean = 0.28;
        ap.frontArmAngle = -0.35; ap.backArmAngle = 2.65; ap.weaponAngle = -0.55; ap.offhandWeaponAngle = 2.95; ap.cloakBillow = 1.9; ap.silhouetteOnly = true;
        drawMangaArchetype(p, ap, PieceType::Queen, INK_SUMI, INK_SUMI, Qt::white, INK_SUMI, h, 1.0);
        drawCurvedBladeRibbon(p, defC, h * 0.88, -2.55, 2.45 * (0.6 + 0.4 * u), CRIMSON_SILK, Qt::white, 0.98, h * 0.145);
        drawCurvedBladeRibbon(p, defC, h * 0.78, 0.55, -2.35 * (0.6 + 0.4 * u), GOLD_IMPERIAL, Qt::white, 0.95, h * 0.125);
        return;
    }

    QLinearGradient sky(0, top, 0, top + c.panelH);
    sky.setColorAt(0.0, QColor(0x1F, 0x16, 0x24));
    sky.setColorAt(0.55, QColor(0x47, 0x21, 0x33));
    sky.setColorAt(1.0, QColor(0xD6, 0x9B, 0xA4));
    p.fillRect(QRectF(0, top - 24.0, w, c.panelH + 48.0), sky);

    QRadialGradient mg(moonC, moonR * 1.85);
    mg.setColorAt(0.0, withAlpha(QColor(0xFF, 0xF5, 0xDC), 0.45));
    mg.setColorAt(0.55, withAlpha(CRIMSON_SILK, 0.18));
    mg.setColorAt(1.0, Qt::transparent);
    p.setPen(Qt::NoPen);
    p.setBrush(mg);
    p.drawEllipse(moonC, moonR * 1.85, moonR * 1.85);
    p.setBrush(withAlpha(QColor(0xFF, 0xF4, 0xDA), 0.88));
    p.drawEllipse(moonC, moonR, moonR);
    p.setBrush(Qt::NoBrush);
    p.setPen(QPen(withAlpha(GOLD_IMPERIAL, 0.55), 2.4));
    p.drawEllipse(moonC, moonR * 1.05, moonR * 1.05);

    p.fillRect(QRectF(0, c.groundY, w, top + c.panelH - c.groundY + 24.0), withAlpha(QColor(0x14, 0x0F, 0x17), 0.62));
    strokeLine(p, withAlpha(GOLD_IMPERIAL, 0.65), QPointF(0, c.groundY), QPointF(w, c.groundY), 2.6);
    drawMangaScreentoneEdge(p, 0, top + c.panelH * 0.03, w, c.panelH * 0.12, true, QColor(0x0A, 0x07, 0x0D), 0.24);
    drawMatchupStamps(p, c, true);

    if (t < 0.28) {
        const qreal u = clamp01((t - 0.08) / 0.20);
        const qreal atkX = c.centerX - f * w * 0.29;
        drawGroundShadow(p, atkX, c.groundY, h * 0.30);
        drawGroundShadow(p, defX, c.groundY, h * 0.32);
        drawDefenderSimpleBrace(p, c, QPointF(defX, c.groundY), u * 7.0, u * 0.4);
        const QPointF flC(atkX, c.groundY - h * 0.50);
        drawCurvedBladeRibbon(p, flC, h * 0.48, -1.8 + u * 4.5, 2.2, CRIMSON_SILK, GOLD_LIGHT, 0.82 * std::sin(u * kPi), h * 0.075, false);
        drawCurvedBladeRibbon(p, flC, h * 0.38, 1.4 - u * 4.2, -2.0, GOLD_IMPERIAL, STEEL_BRIGHT, 0.78 * std::sin(u * kPi), h * 0.058, false);
        RoninFighterPose ap;
        ap.root = QPointF(atkX, c.groundY - std::sin(u * kPi) * h * 0.08); ap.facing = f; ap.torsoLean = 0.22; ap.crouch = 0.24;
        ap.frontArmAngle = -1.6 + u * 1.4; ap.backArmAngle = 1.9 - u * 1.2; ap.weaponAngle = -2.1 + u * 2.2; ap.offhandWeaponAngle = 2.5 - u * 1.8;
        ap.cloakBillow = 1.6; ap.sashPhase = u * 10.0; ap.expressionIntensity = 1.0;
        drawMangaArchetype(p, ap, PieceType::Queen, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1.0);
        drawDriftingPetals(p, flC, u * 0.6, f, 18, h * 0.95);
    } else if (t < 0.56) {
        const qreal u = clamp01((t - 0.28) / 0.28);
        const qreal arc = u * u * (3.0 - 2.0 * u);
        const qreal startX = c.centerX - f * w * 0.29;
        const qreal endX = c.centerX + f * w * 0.32;
        const qreal queenX = startX + (endX - startX) * arc;
        const qreal queenY = c.groundY - std::sin(arc * kPi) * h * 0.62 - std::sin(arc * kPi * 2.0) * h * 0.12;
        drawGroundShadow(p, defX, c.groundY, h * 0.32);
        drawDefenderSimpleBrace(p, c, QPointF(defX, c.groundY), 8.0 + u * 14.0, 0.5 + 0.5 * u);

        constexpr int segs = 26;
        const int maxSeg = std::max(2, static_cast<int>(segs * arc));
        for (int strand = 0; strand <= 1; ++strand) {
            QPainterPath rp;
            for (int k = 0; k <= maxSeg; ++k) {
                const qreal tt = static_cast<qreal>(k) / segs;
                const qreal rx = startX + (endX - startX) * tt;
                const qreal ry = c.groundY - h * 0.42 - std::sin(tt * kPi) * h * 0.44 + std::sin(tt * kPi * 3.0 + strand * kPi) * h * 0.26;
                if (k == 0) rp.moveTo(rx, ry); else rp.lineTo(rx, ry);
            }
            const QColor col = (strand == 0) ? CRIMSON_SILK : GOLD_IMPERIAL;
            p.strokePath(rp, QPen(withAlpha(INK_SUMI, 0.72), h * 0.115, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
            p.strokePath(rp, QPen(withAlpha(col, 0.92), h * 0.072, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
            p.strokePath(rp, QPen(withAlpha(STEEL_BRIGHT, 0.96), h * 0.024, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
        }

        if (arc > 0.15) {
            const qreal gT = std::max(0.0, arc - 0.14);
            const qreal gx = startX + (endX - startX) * gT;
            const qreal gy = c.groundY - std::sin(gT * kPi) * h * 0.62;
            RoninFighterPose gp;
            gp.root = QPointF(gx, gy); gp.facing = f; gp.torsoLean = 0.42; gp.bodyRollDeg = f * 360.0 * gT;
            gp.frontArmAngle = -0.8 + gT * 3.5; gp.backArmAngle = 1.6 - gT * 3.2; gp.weaponAngle = -1.2 + gT * 4.2; gp.offhandWeaponAngle = 2.0 - gT * 4.0;
            gp.cloakBillow = 1.9; gp.sashPhase = 10.0 + u * 18.0;
            drawMangaArchetype(p, gp, PieceType::Queen, CRIMSON_SILK, INK_WASH, GOLD_LIGHT, CRIMSON_SILK, h * 0.96, 0.36);
        }
        RoninFighterPose ap;
        ap.root = QPointF(queenX, queenY); ap.facing = f; ap.torsoLean = 0.40; ap.bodyRollDeg = f * 360.0 * arc;
        ap.frontArmAngle = -0.8 + arc * 3.8; ap.backArmAngle = 1.6 - arc * 3.5; ap.weaponAngle = -1.2 + arc * 4.6; ap.offhandWeaponAngle = 2.0 - arc * 4.2;
        ap.cloakBillow = 2.0; ap.sashPhase = 12.0 + u * 20.0; ap.expressionIntensity = 1.0;
        drawMangaArchetype(p, ap, PieceType::Queen, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1.0);

        if (arc > 0.32) drawBallisticSparks(p, defC, (arc - 0.32) / 0.68, 24, h * 0.85, 541, GOLD_LIGHT);
        drawDriftingPetals(p, QPointF(queenX, queenY - h * 0.45), u * 0.7, f, 22, h * 1.05);
    } else {
        const qreal u = clamp01((t - 0.63) / 0.30);
        const qreal bloomU = clamp01((u - 0.14) / 0.86);
        const qreal fade = clamp01(1.0 - bloomU);
        const qreal atkX = c.centerX + f * w * 0.32;
        drawGroundShadow(p, atkX, c.groundY, h * 0.30);

        if (bloomU > 0.0) {
            drawCrimsonLotusSupernova(p, defC, h * 0.88, bloomU, 0.96);
            drawCurvedBladeRibbon(p, defC, h * (0.76 + 0.24 * bloomU), -2.4 + bloomU * 0.6, 2.6, CRIMSON_SILK, STEEL_BRIGHT, fade * 0.92, h * 0.115);
            drawCurvedBladeRibbon(p, defC, h * (0.66 + 0.22 * bloomU), 0.6 - bloomU * 0.6, -2.5, GOLD_IMPERIAL, STEEL_BRIGHT, fade * 0.88, h * 0.095);
        }

        RoninFighterPose dp;
        dp.root = QPointF(defX - f * w * 0.06 * bloomU, c.groundY); dp.facing = -f;
        dp.torsoLean = -0.58 * bloomU; dp.crouch = 0.42 + 0.46 * bloomU; dp.sashPhase = 18.0; dp.expressionIntensity = 0.15;
        drawMangaArchetype(p, dp, c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h,
                           std::clamp(1.0 - std::max(0.0, bloomU - 0.35) * 1.45, 0.14, 1.0));

        RoninFighterPose ap;
        ap.root = QPointF(atkX, c.groundY); ap.facing = -f; ap.torsoLean = 0.06; ap.crouch = 0.16;
        ap.frontArmAngle = 1.38; ap.backArmAngle = 1.85; ap.weaponAngle = 2.42; ap.offhandWeaponAngle = -2.45;
        ap.cloakBillow = 1.55; ap.sashPhase = 18.0 + u * 6.0; ap.expressionIntensity = 0.95;
        drawMangaArchetype(p, ap, PieceType::Queen, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1.0);

        if (u < 0.34) {
            const qreal g = std::sin((u / 0.34) * kPi);
            drawSteelGlint(p, QPointF(atkX - f * h * 0.10, c.groundY - h * 0.48), h * 0.36 * g, g, GOLD_LIGHT);
            drawSteelGlint(p, QPointF(atkX + f * h * 0.06, c.groundY - h * 0.56), h * 0.28 * g, g, STEEL_BRIGHT);
        }
        drawDriftingPetals(p, defC, u, -f, 24, h * 1.45);
        drawDriftingPetals(p, moonC, std::min(1.0, u * 0.85 + 0.12), f, 18, h * 1.30);
        if (bloomU > 0.0) drawBallisticSparks(p, defC, bloomU, 46, h * 1.15, 577, GOLD_LIGHT);
    }
}

// 6. KING — Supreme Shogun Sky-Dragon & Single Horizon Panel-Split!
void drawKingAftermathScene(QPainter &p, const MangaCtx &c, qreal u, qreal fade) {
    const qreal f = c.facing, w = c.panelW, h = c.unitH;
    drawCourtyardBackdrop(p, c, QColor(0xEC, 0xE2, 0xD0), QColor(0xBD, 0xB6, 0xA8), 0.24 * fade, GOLD_IMPERIAL);
    const qreal atkX = c.centerX - f * w * 0.16;
    const qreal defX = c.centerX + f * w * (0.24 + 0.08 * u);
    drawGroundShadow(p, atkX, c.groundY, h * 0.42);
    drawGroundShadow(p, defX, c.groundY, h * 0.30);

    drawSumiGoldenDragon(p, QPointF(atkX - f * h * 0.28, c.groundY - h * 0.48),
                         QPointF(c.centerX + f * w * 0.48, c.groundY - h * 0.52),
                         h * 0.28, GOLD_IMPERIAL, fade * 0.96, 8.0 + u * 6.0);

    RoninFighterPose dp;
    dp.root = QPointF(defX, c.groundY); dp.facing = -f; dp.torsoLean = 0.22 * u; dp.crouch = 0.45 + 0.45 * u;
    dp.frontArmAngle = 0.75; dp.weaponAngle = 1.5; dp.sashPhase = 14.0; dp.expressionIntensity = 0.15;
    drawMangaArchetype(p, dp, c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h,
                       std::clamp(1.0 - std::max(0.0, u - 0.45) * 1.5, 0.18, 1.0));

    RoninFighterPose ap;
    ap.root = QPointF(atkX, c.groundY); ap.facing = f; ap.torsoLean = 0.24; ap.crouch = 0.28;
    ap.frontArmAngle = 0.52; ap.weaponAngle = 0.65; ap.cloakBillow = 1.85; ap.sashPhase = 12.0 + u * 7.0; ap.expressionIntensity = 1.0;
    drawMangaArchetype(p, ap, PieceType::King, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1.0);
    drawDriftingPetals(p, QPointF(c.centerX, c.groundY - h * 0.50), u, f, 20, h * 1.25);
}

void drawKingShogunHorizonSplit(QPainter &p, const MangaCtx &c) {
    const qreal f = c.facing, w = c.panelW, h = c.unitH, t = c.p;
    const qreal splitY = c.groundY - h * 0.50;

    if (t >= 0.54 && t <= 0.60) {
        p.fillRect(QRectF(0, c.panelTop - 24.0, w, c.panelH + 48.0), QColor(0xFF, 0xFD, 0xF7));
        drawMangaSpeedLines(p, QPointF(c.centerX, splitY), 0, c.panelTop, w, c.panelH, 60, h * 0.30, INK_SUMI, 0.95, 661);
        const qreal atkX = c.centerX - f * w * 0.16;
        const qreal defX = c.centerX + f * w * 0.24;
        RoninFighterPose dp; dp.root = QPointF(defX, c.groundY); dp.facing = -f; dp.torsoLean = -0.4; dp.crouch = 0.45; dp.silhouetteOnly = true;
        drawMangaArchetype(p, dp, c.defender.type, INK_SUMI, INK_SUMI, Qt::white, INK_SUMI, h, 1.0);
        RoninFighterPose ap; ap.root = QPointF(atkX, c.groundY); ap.facing = f; ap.torsoLean = 0.36; ap.frontArmAngle = 0.15; ap.weaponAngle = 0.05; ap.cloakBillow = 1.8; ap.silhouetteOnly = true;
        drawMangaArchetype(p, ap, PieceType::King, INK_SUMI, INK_SUMI, Qt::white, INK_SUMI, h, 1.0);
        strokeLine(p, INK_SUMI, QPointF(0, splitY), QPointF(w, splitY), h * 0.24);
        strokeLine(p, GOLD_IMPERIAL, QPointF(0, splitY), QPointF(w, splitY), h * 0.14);
        strokeLine(p, Qt::white, QPointF(0, splitY), QPointF(w, splitY), h * 0.06);
        return;
    }

    if (t < 0.54) {
        const qreal u = clamp01((t - 0.08) / 0.46);
        drawCourtyardBackdrop(p, c, QColor(0xEC, 0xE2, 0xD0), QColor(0xBD, 0xB6, 0xA8), 0.12 + 0.24 * u, GOLD_IMPERIAL);
        const qreal atkX = c.centerX - f * w * 0.24;
        const qreal defX = c.centerX + f * w * 0.24;
        drawGroundShadow(p, atkX, c.groundY, h * 0.42);
        drawGroundShadow(p, defX, c.groundY, h * 0.32);

        drawSumiGoldenDragon(p, QPointF(atkX - f * w * 0.16, c.groundY - h * 0.24),
                             QPointF(atkX + f * w * (0.18 + 0.30 * u), c.groundY - h * (0.58 + 0.24 * u)),
                             h * 0.26, GOLD_IMPERIAL, std::clamp(u * 1.25, 0.0, 0.94), u * 7.0);
        drawDefenderSimpleBrace(p, c, QPointF(defX, c.groundY), u * 8.0, u);

        RoninFighterPose ap;
        ap.root = QPointF(atkX, c.groundY); ap.facing = f; ap.torsoLean = 0.08 + 0.18 * u; ap.crouch = 0.20 + 0.16 * u;
        ap.frontArmAngle = -2.0 + 1.8 * u * u; ap.weaponAngle = -2.4 + 2.2 * u * u; ap.cloakBillow = 1.6; ap.sashPhase = u * 8.0; ap.expressionIntensity = 1.0;
        drawMangaArchetype(p, ap, PieceType::King, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1.0);
        if (u > 0.55) {
            const qreal g = std::sin(((u - 0.55) / 0.45) * kPi);
            drawSteelGlint(p, QPointF(atkX + f * h * 0.25, c.groundY - h * 0.72), h * 0.50 * g, g, GOLD_LIGHT);
        }
    } else {
        const qreal u = clamp01((t - 0.60) / 0.33);
        const qreal fade = clamp01(1.0 - u);
        const qreal shiftPx = f * w * 0.032 * std::sin(std::min(1.0, u * 1.25) * kPi * 0.7);

        p.save();
        p.setClipRect(QRectF(0, splitY, w, c.panelTop + c.panelH + 40.0 - splitY), Qt::IntersectClip);
        drawKingAftermathScene(p, c, u, fade);
        p.restore();

        p.save();
        p.setClipRect(QRectF(0, c.panelTop - 40.0, w, splitY - (c.panelTop - 40.0)), Qt::IntersectClip);
        p.translate(shiftPx, -3.0 * fade);
        drawKingAftermathScene(p, c, u, fade);
        p.restore();

        strokeLine(p, withAlpha(INK_SUMI, 0.85 * fade), QPointF(0, splitY), QPointF(w, splitY), h * 0.14 * fade);
        strokeLine(p, withAlpha(GOLD_IMPERIAL, 0.96 * fade), QPointF(0, splitY), QPointF(w, splitY), h * 0.075 * fade);
        strokeLine(p, withAlpha(STEEL_BRIGHT, fade), QPointF(0, splitY), QPointF(w, splitY), h * 0.028 * fade);
        drawBallisticSparks(p, QPointF(c.centerX + f * w * 0.22, splitY), u, 50, h * 1.15, 691, GOLD_IMPERIAL);
    }
}

QPointF computeArchetypeShake(PieceType pt, qreal t, qreal boardW) {
    qreal mag = 0.0;
    switch (pt) {
    case PieceType::Pawn:
        if (t >= 0.64 && t <= 0.72) mag = boardW * 0.005 * (1.0 - (t - 0.64) / 0.08);
        break;
    case PieceType::Knight:
        if (t >= 0.54 && t <= 0.72) mag = boardW * 0.017 * (1.0 - (t - 0.54) / 0.18);
        break;
    case PieceType::Bishop:
        if (t >= 0.50 && t <= 0.78) mag = boardW * 0.010 * std::sin(((t - 0.50) / 0.28) * kPi);
        break;
    case PieceType::Rook:
        if (t >= 0.56 && t <= 0.78) mag = boardW * 0.026 * (1.0 - (t - 0.56) / 0.22);
        else if (t >= 0.16 && t <= 0.40) mag = boardW * 0.007 * std::abs(std::sin(t * 26.0));
        break;
    case PieceType::Queen:
        if (t >= 0.64 && t <= 0.78) mag = boardW * 0.015 * (1.0 - (t - 0.64) / 0.14);
        break;
    case PieceType::King:
        if (t >= 0.54 && t <= 0.74) mag = boardW * 0.020 * (1.0 - (t - 0.54) / 0.20);
        break;
    default: break;
    }
    return (mag > 0.0) ? QPointF(std::sin(t * 340.0) * mag, std::cos(t * 290.0) * mag * 0.75) : QPointF();
}

} // namespace

void drawRoninDuelFull(QPainter &p,
                       QSizeF boardSize,
                       qreal progress,
                       QPointF fromTopLeft,
                       QPointF toTopLeft,
                       Piece attacker,
                       Piece defender,
                       const TablePalette &pal,
                       qreal squareSize,
                       qreal attackerRotationBase,
                       qreal defenderRotationBase) {
    const qreal t = clamp01(progress);
    const qreal boardW = boardSize.width();
    const qreal boardH = boardSize.height();
    const QPointF targetC(toTopLeft.x() + squareSize * 0.5, toTopLeft.y() + squareSize * 0.5);
    const QPointF fromC(fromTopLeft.x() + squareSize * 0.5, fromTopLeft.y() + squareSize * 0.5);
    const qreal facing = (toTopLeft.x() >= fromTopLeft.x()) ? 1.0 : -1.0;

    // Board layer: pre-panel lock-on dash & post-panel victorious settle
    if (t < 0.18) {
        const qreal u = clamp01(t / 0.18);
        const qreal ease = 1.0 - (1.0 - u) * (1.0 - u);
        const qreal pieceFade = clamp01(1.0 - std::max(0.0, u - 0.52) / 0.48);
        const QPointF cur(fromTopLeft.x() + (toTopLeft.x() - fromTopLeft.x()) * (ease * 0.65),
                          fromTopLeft.y() + (toTopLeft.y() - fromTopLeft.y()) * (ease * 0.65));
        const QPointF curC(cur.x() + squareSize * 0.5, cur.y() + squareSize * 0.5);
        strokeLine(p, withAlpha(INK_SUMI, 0.72 * (1.0 - u * 0.4)), fromC, curC, squareSize * 0.14);
        strokeLine(p, withAlpha(GOLD_IMPERIAL, 0.85 * (1.0 - u * 0.3)), fromC, curC, squareSize * 0.045);
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlpha(CRIMSON_SILK, 0.85 * pieceFade), squareSize * 0.055));
        const qreal rr = squareSize * (0.52 + 0.32 * (1.0 - ease));
        p.drawEllipse(targetC, rr, rr);
        drawChessPiece(p, defender, pal, toTopLeft, squareSize, pieceFade, defenderRotationBase);
        drawChessPiece(p, attacker, pal, cur, squareSize, pieceFade, attackerRotationBase, 1.0 + 0.12 * ease);
    } else if (t > 0.85) {
        const qreal u = clamp01((t - 0.85) / 0.15);
        const qreal settle = 1.0 - (1.0 - u) * (1.0 - u);
        drawChessPiece(p, attacker, pal, QPointF(toTopLeft.x(), toTopLeft.y() - (1.0 - settle) * squareSize * 0.16),
                       squareSize, settle, attackerRotationBase, 1.0 + 0.14 * (1.0 - settle));
        drawDriftingPetals(p, targetC, u, facing, 12, squareSize * 1.3);
    }

    if (t < 0.08 || t > 0.93) return;

    const qreal openT = clamp01((t - 0.08) / 0.09);
    const qreal closeT = clamp01((0.93 - t) / 0.09);
    const qreal panelEnv = clamp01(std::min(1.0 - (1.0 - openT) * (1.0 - openT) * (1.0 - openT),
                                            closeT * closeT * (3.0 - 2.0 * closeT)));

    p.fillRect(QRectF(0, 0, boardW, boardH), withAlpha(QColor(0x0C, 0x10, 0x0E), 0.54 * panelEnv));

    const qreal fullPanelH = boardH * 0.57;
    const qreal curH = fullPanelH * panelEnv;
    const qreal centerY = boardH * 0.50;
    const qreal topY = centerY - curH * 0.5;
    const qreal botY = centerY + curH * 0.5;
    const qreal slant = boardH * 0.022 * panelEnv;

    QPainterPath panelClip;
    panelClip.moveTo(-4.0, topY + slant);
    panelClip.lineTo(boardW + 4.0, topY - slant);
    panelClip.lineTo(boardW + 4.0, botY - slant);
    panelClip.lineTo(-4.0, botY + slant);
    panelClip.closeSubpath();

    const QPointF shake = computeArchetypeShake(attacker.type, t, boardW);

    MangaCtx ctx;
    ctx.p = t;
    ctx.panelTop = centerY - fullPanelH * 0.5;
    ctx.panelW = boardW;
    ctx.panelH = fullPanelH;
    ctx.centerX = boardW * 0.5 + shake.x();
    ctx.groundY = centerY + fullPanelH * 0.35 + shake.y();
    ctx.unitH = fullPanelH * 0.66;
    ctx.facing = facing;
    ctx.attacker = attacker;
    ctx.defender = defender;
    ctx.atkCloth = (attacker.side == Side::White) ? QColor(0xF7, 0xF1, 0xE2) : QColor(0x1F, 0x26, 0x31);
    ctx.atkShadow = (attacker.side == Side::White) ? QColor(0xD9, 0xCD, 0xBA) : QColor(0x12, 0x17, 0x1E);
    ctx.atkTrim = (attacker.side == Side::White) ? QColor(0xC9, 0x95, 0x36) : QColor(0xE0, 0xAF, 0x4F);
    ctx.atkSash = (attacker.side == Side::White) ? CRIMSON_SILK : JADE_SILK;
    ctx.defCloth = (defender.side == Side::White) ? QColor(0xF7, 0xF1, 0xE2) : QColor(0x1F, 0x26, 0x31);
    ctx.defShadow = (defender.side == Side::White) ? QColor(0xD9, 0xCD, 0xBA) : QColor(0x12, 0x17, 0x1E);
    ctx.defTrim = (defender.side == Side::White) ? QColor(0xC9, 0x95, 0x36) : QColor(0xE0, 0xAF, 0x4F);
    ctx.defSash = (defender.side == Side::White) ? CRIMSON_SILK : JADE_SILK;

    p.save();
    p.setClipPath(panelClip);
    switch (attacker.type) {
    case PieceType::Pawn:   drawPawnAikidoThrow(p, ctx); break;
    case PieceType::Knight: drawKnightCavalrySpearCharge(p, ctx); break;
    case PieceType::Bishop: drawBishopOnmyojiSpellcraft(p, ctx); break;
    case PieceType::Rook:   drawRookFortressMeteorCrush(p, ctx); break;
    case PieceType::Queen:  drawQueenBlossomTeleportBlitz(p, ctx); break;
    case PieceType::King:   drawKingShogunHorizonSplit(p, ctx); break;
    default: break;
    }
    p.restore();

    const qreal borderOuter = std::max(5.0, boardW * 0.011);
    const qreal borderInner = std::max(1.8, boardW * 0.003);
    strokeLine(p, INK_SUMI, QPointF(-4.0, topY + slant), QPointF(boardW + 4.0, topY - slant), borderOuter, Qt::FlatCap);
    strokeLine(p, INK_SUMI, QPointF(-4.0, botY + slant), QPointF(boardW + 4.0, botY - slant), borderOuter, Qt::FlatCap);
    QColor accentEdge = GOLD_IMPERIAL;
    if (attacker.type == PieceType::Pawn) accentEdge = AIKIDO_CYAN;
    else if (attacker.type == PieceType::Bishop) accentEdge = JADE_CHI;
    else if (attacker.type == PieceType::Rook) accentEdge = SPARK_AMBER;
    accentEdge = withAlpha(accentEdge, 0.85 * panelEnv);
    strokeLine(p, accentEdge, QPointF(0.0, topY + slant + borderOuter * 0.72), QPointF(boardW, topY - slant + borderOuter * 0.72), borderInner, Qt::FlatCap);
    strokeLine(p, accentEdge, QPointF(0.0, botY + slant - borderOuter * 0.72), QPointF(boardW, botY - slant - borderOuter * 0.72), borderInner, Qt::FlatCap);
}

void drawRoninCheckmateClimax(QPainter &p,
                              QSizeF canvasSize,
                              qreal progress,
                              bool isVictory,
                              Side winnerSide) {
    const qreal t = clamp01(progress);
    const qreal w = canvasSize.width();
    const qreal h = canvasSize.height();
    const qreal cx = w * 0.5;
    const qreal groundY = h * 0.58;
    const qreal fighterH = std::min(w, h) * 0.44;

    const QColor winCloth = (winnerSide == Side::White) ? QColor(0xF7, 0xF1, 0xE2) : QColor(0x1F, 0x26, 0x31);
    const QColor winShade = (winnerSide == Side::White) ? QColor(0xD9, 0xCD, 0xBA) : QColor(0x12, 0x17, 0x1E);
    const QColor winSash = (winnerSide == Side::White) ? CRIMSON_SILK : JADE_SILK;
    const QColor loseCloth = (winnerSide == Side::White) ? QColor(0x1F, 0x26, 0x31) : QColor(0xF7, 0xF1, 0xE2);
    const QColor loseShade = (winnerSide == Side::White) ? QColor(0x12, 0x17, 0x1E) : QColor(0xD9, 0xCD, 0xBA);
    const QColor loseSash = (winnerSide == Side::White) ? JADE_SILK : CRIMSON_SILK;

    if (t >= 0.34 && t <= 0.41) {
        const qreal u = (t - 0.34) / 0.07;
        p.fillRect(QRectF(0, 0, w, h), QColor(0xFF, 0xFD, 0xF7));
        drawMangaSpeedLines(p, QPointF(cx, groundY - fighterH * 0.48), 0, 0, w, h, 64, fighterH * 0.32, INK_SUMI, 0.95, 1921);
        RoninFighterPose dp; dp.root = QPointF(cx + w * 0.16, groundY); dp.facing = -1.0; dp.torsoLean = -0.42; dp.crouch = 0.54; dp.frontArmAngle = -1.6; dp.backArmAngle = 1.2; dp.weaponAngle = -2.0; dp.cloakBillow = 1.6; dp.silhouetteOnly = true;
        drawMangaArchetype(p, dp, PieceType::King, INK_SUMI, INK_SUMI, Qt::white, INK_SUMI, fighterH, 1.0);
        RoninFighterPose ap; ap.root = QPointF(cx - w * 0.08, groundY); ap.facing = 1.0; ap.torsoLean = 0.46; ap.crouch = 0.44; ap.frontArmAngle = 0.72; ap.backArmAngle = 1.3; ap.weaponAngle = 0.55; ap.cloakBillow = 1.8; ap.silhouetteOnly = true;
        drawMangaArchetype(p, ap, PieceType::King, INK_SUMI, INK_SUMI, Qt::white, INK_SUMI, fighterH, 1.0);
        const qreal sy = groundY - fighterH * 0.50;
        strokeLine(p, INK_SUMI, QPointF(0, sy + fighterH * 0.46), QPointF(w, sy - fighterH * 0.46), fighterH * (0.28 - 0.06 * u));
        strokeLine(p, CRIMSON_SILK, QPointF(0, sy + fighterH * 0.46), QPointF(w, sy - fighterH * 0.46), fighterH * 0.16);
        strokeLine(p, Qt::white, QPointF(0, sy + fighterH * 0.46), QPointF(w, sy - fighterH * 0.46), fighterH * 0.065);
        return;
    }

    QPointF shake(0, 0);
    if (t >= 0.41 && t <= 0.56) {
        const qreal su = (t - 0.41) / 0.15;
        const qreal mag = w * 0.020 * (1.0 - su);
        shake = QPointF(std::sin(t * 320.0) * mag, std::cos(t * 270.0) * mag * 0.7);
    }

    const qreal moonGrowth = clamp01(t / 0.34);
    const qreal moonR = std::min(w, h) * (0.26 + 0.08 * moonGrowth);
    const QPointF moonC(cx + shake.x(), groundY - fighterH * 0.58 + shake.y());
    QRadialGradient mg(moonC, moonR * 1.95);
    mg.setColorAt(0.0, withAlpha(isVictory ? CRIMSON_SILK : QColor(0x42, 0x4B, 0x54), 0.42 * moonGrowth));
    mg.setColorAt(0.55, withAlpha(isVictory ? GOLD_IMPERIAL : QColor(0x1F, 0x27, 0x2E), 0.16 * moonGrowth));
    mg.setColorAt(1.0, Qt::transparent);
    p.setPen(Qt::NoPen);
    p.setBrush(mg);
    p.drawEllipse(moonC, moonR * 1.95, moonR * 1.95);
    p.setBrush(withAlpha(isVictory ? CRIMSON_SILK : QColor(0x56, 0x4B, 0x48), 0.28 * moonGrowth));
    p.drawEllipse(moonC, moonR, moonR);
    p.setBrush(Qt::NoBrush);
    p.setPen(QPen(withAlpha(GOLD_IMPERIAL, 0.52 * moonGrowth), 3.2));
    p.drawEllipse(moonC, moonR * 1.06, moonR * 1.06);

    strokeLine(p, withAlpha(INK_SUMI, 0.75), QPointF(0, groundY + shake.y()), QPointF(w, groundY + shake.y()), 3.6);

    if (t < 0.34) {
        const qreal u = clamp01(t / 0.34);
        const qreal ease = 1.0 - (1.0 - u) * (1.0 - u);
        drawMangaSpeedLines(p, moonC, 0, 0, w, h, 44, fighterH * 0.48, INK_SUMI, 0.28 * u, 404);
        const qreal atkX = cx - w * (0.34 - 0.24 * ease);
        const qreal defX = cx + w * (0.28 - 0.06 * ease);
        drawGroundShadow(p, atkX, groundY, fighterH * 0.30);
        drawGroundShadow(p, defX, groundY, fighterH * 0.30);
        if (u > 0.25) {
            const qreal du = (u - 0.25) / 0.75;
            drawSumiGoldenDragon(p, QPointF(atkX - fighterH * 0.42, groundY - fighterH * 0.48),
                                 QPointF(atkX + fighterH * (0.20 + 0.85 * du), groundY - fighterH * 0.56),
                                 fighterH * 0.22, GOLD_IMPERIAL, du * 0.90, u * 6.0);
        }
        RoninFighterPose dp; dp.root = QPointF(defX, groundY); dp.facing = -1.0; dp.torsoLean = 0.08; dp.crouch = 0.28; dp.frontArmAngle = -1.25; dp.backArmAngle = 0.65; dp.weaponAngle = -1.58; dp.cloakBillow = 1.3; dp.sashPhase = u * 8.0; dp.expressionIntensity = 0.85;
        drawMangaArchetype(p, dp, PieceType::King, loseCloth, loseShade, GOLD_IMPERIAL, loseSash, fighterH, 1.0);
        RoninFighterPose ap; ap.root = QPointF(atkX, groundY); ap.facing = 1.0; ap.torsoLean = 0.36 * ease; ap.crouch = 0.36; ap.frontArmAngle = -2.1 + 2.4 * ease; ap.backArmAngle = 1.15; ap.weaponAngle = -2.65 + 2.75 * ease; ap.cloakBillow = 1.6; ap.sashPhase = u * 10.0; ap.expressionIntensity = 1.0;
        drawMangaArchetype(p, ap, PieceType::King, winCloth, winShade, GOLD_IMPERIAL, winSash, fighterH, 1.0);
        if (u > 0.55) {
            const qreal g = std::sin(((u - 0.55) / 0.45) * kPi);
            drawSteelGlint(p, QPointF(cx, groundY - fighterH * 0.54), fighterH * 0.48 * g, g, GOLD_LIGHT);
        }
    } else {
        const qreal u = clamp01((t - 0.41) / 0.59);
        const qreal postBlast = clamp01(u / 0.35);
        const qreal fadeBlast = clamp01(1.0 - postBlast);
        const qreal kneel = clamp01(u / 0.30);

        const qreal atkX = cx - w * 0.16 + shake.x();
        const qreal defX = cx + w * (0.20 + 0.04 * kneel) + shake.x();
        drawGroundShadow(p, atkX, groundY + shake.y(), fighterH * 0.30);
        drawGroundShadow(p, defX, groundY + shake.y(), fighterH * 0.30);

        if (fadeBlast > 0.02) {
            drawSumiGoldenDragon(p, QPointF(atkX - fighterH * 0.30, groundY - fighterH * 0.46),
                                 QPointF(w * 0.92, groundY - fighterH * 0.58),
                                 fighterH * 0.26, GOLD_IMPERIAL, fadeBlast * 0.92, 6.0 + u * 8.0);
            drawCurvedBladeRibbon(p, moonC, fighterH * 0.95, -2.55, 3.85, CRIMSON_SILK, STEEL_BRIGHT, fadeBlast * 0.90, fighterH * 0.14);
            drawImpactBurst(p, QPointF(defX, groundY - fighterH * 0.50), postBlast, GOLD_IMPERIAL, fighterH * 1.15);
            drawBallisticSparks(p, QPointF(defX, groundY - fighterH * 0.50), postBlast, 56, fighterH * 1.20, 2026, GOLD_IMPERIAL);
        }

        RoninFighterPose dp; dp.root = QPointF(defX, groundY + shake.y()); dp.facing = -1.0; dp.torsoLean = 0.22 * kneel; dp.crouch = 0.42 + 0.46 * kneel; dp.frontArmAngle = 0.72; dp.backArmAngle = 1.0; dp.weaponAngle = 1.55; dp.cloakBillow = 1.35; dp.sashPhase = 10.0 + u * 6.0; dp.expressionIntensity = 0.2;
        drawMangaArchetype(p, dp, PieceType::King, loseCloth, loseShade, GOLD_IMPERIAL, loseSash, fighterH, 0.92);

        RoninFighterPose ap; ap.root = QPointF(atkX, groundY + shake.y()); ap.facing = 1.0; ap.torsoLean = 0.08; ap.crouch = 0.18; ap.frontArmAngle = 0.48; ap.backArmAngle = 1.1; ap.weaponAngle = 0.78; ap.cloakBillow = 1.55; ap.sashPhase = 10.0 + u * 8.0; ap.expressionIntensity = 0.90;
        drawMangaArchetype(p, ap, PieceType::King, winCloth, winShade, GOLD_IMPERIAL, winSash, fighterH, 1.0);

        drawDriftingPetals(p, QPointF(cx - w * 0.25, groundY - fighterH * 0.55), u * 0.9, 1.0, 30, fighterH * 1.65);
        drawDriftingPetals(p, QPointF(cx + w * 0.10, groundY - fighterH * 0.25), std::min(1.0, u * 0.85 + 0.15), 1.0, 24, fighterH * 1.45);

        const qreal sealT = clamp01((t - 0.48) / 0.12);
        if (sealT > 0.0) {
            const qreal sc = 1.65 - 0.65 * sealT;
            const qreal sz = fighterH * 0.34 * sc;
            const qreal sx = cx + fighterH * 0.64 - sz * 0.5;
            const qreal sy = moonC.y() - fighterH * 0.52 - sz * 0.5;
            p.setPen(Qt::NoPen);
            p.setBrush(withAlpha(CRIMSON_SILK, 0.95 * sealT));
            p.drawRoundedRect(QRectF(sx, sy, sz, sz), 8.0, 8.0);
            p.setBrush(Qt::NoBrush);
            p.setPen(QPen(withAlpha(QColor(0xFF, 0xF7, 0xE8), 0.90 * sealT), 2.4));
            p.drawRoundedRect(QRectF(sx + 5.0, sy + 5.0, sz - 10.0, sz - 10.0), 5.0, 5.0);
            QFont sf(QStringLiteral("Noto Sans CJK JP"));
            sf.setPixelSize(static_cast<int>(std::clamp(sz * 0.36, 12.0, 28.0)));
            sf.setWeight(QFont::Black);
            p.setFont(sf);
            p.setPen(withAlpha(QColor(0xFF, 0xF7, 0xE8), 0.96 * sealT));
            p.drawText(QRectF(sx, sy, sz, sz), Qt::AlignCenter, QStringLiteral("勝負"));
        }
    }
}

} // namespace reti
