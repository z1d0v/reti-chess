#include "table_animations.h"
#include "piece_painter.h"

#include <QPainterPath>
#include <QRadialGradient>

#include <algorithm>
#include <cmath>

namespace reti {
namespace {

constexpr qreal kPi = 3.14159265358979323846;

inline QColor withAlpha(QColor c, qreal a) {
    c.setAlphaF(std::clamp(a, 0.0, 1.0));
    return c;
}

inline qreal clamp01(qreal v) { return std::clamp(v, 0.0, 1.0); }

inline qreal easeOutQuint(qreal t) {
    const qreal u = 1.0 - clamp01(t);
    return 1.0 - u * u * u * u * u;
}

inline qreal smootherStep(qreal t) {
    const qreal x = clamp01(t);
    return x * x * x * (x * (x * 6.0 - 15.0) + 10.0);
}

inline qreal easeOutQuart(qreal t) {
    const qreal u = 1.0 - clamp01(t);
    return 1.0 - u * u * u * u;
}

inline qreal easeOutCubic(qreal t) {
    const qreal u = 1.0 - clamp01(t);
    return 1.0 - u * u * u;
}

inline qreal easeInOutCubic(qreal t) {
    const qreal x = clamp01(t);
    return (x < 0.5) ? (4.0 * x * x * x) : (1.0 - std::pow(-2.0 * x + 2.0, 3.0) / 2.0);
}

void strokeLine(QPainter &p, QColor col, QPointF a, QPointF b, qreal w, Qt::PenCapStyle cap = Qt::RoundCap) {
    p.setPen(QPen(col, w, Qt::SolidLine, cap, Qt::RoundJoin));
    p.drawLine(a, b);
}

// Compose drawArc uses clockwise degrees from 3 o'clock; Qt uses 1/16th deg counter-clockwise.
void drawArcCompose(QPainter &p, const QRectF &r, qreal startDeg, qreal sweepDeg, QColor col, qreal w, Qt::PenCapStyle cap = Qt::RoundCap) {
    p.setBrush(Qt::NoBrush);
    p.setPen(QPen(col, w, Qt::SolidLine, cap));
    p.drawArc(r, static_cast<int>(std::lround(-startDeg * 16.0)), static_cast<int>(std::lround(-sweepDeg * 16.0)));
}

// =============================================================================
// WASHI ZEN CONSTANTS
// =============================================================================

const QColor W_SUMI_INK(0x24, 0x21, 0x1E);
const QColor W_VERMILION(0xB3, 0x30, 0x2A);
const QColor W_ANTIQUE_GOLD(0x9C, 0x76, 0x38);
const QColor W_GOLD_LEAF(0xC8, 0xA0, 0x5C);
const QColor W_PAPER_LIGHT(0xF9, 0xF6, 0xF0);

// =============================================================================
// FABLE STORYBOOK CONSTANTS & HELPERS
// =============================================================================

const QColor F_DUST_WARM(0xFF, 0xF8, 0xE8);
const QColor F_DUST_CREAM(0xF3, 0xE2, 0xBE);
const QColor F_STAR_GOLD(0xF5, 0xC4, 0x43);
const QColor F_STAR_CORAL(0xEA, 0x6B, 0x5C);
const QColor F_SPARK_SKY(0x66, 0xBF, 0xE0);
const QColor F_MAGIC_VIOLET(0x9C, 0x7C, 0xE8);
const QColor F_LEAF_GREEN(0x67, 0xA8, 0x5E);
const QColor F_WOOD_SHIELD(0xC8, 0x87, 0x4B);
const QColor F_WOOD_RIM(0x5A, 0x3B, 0x22);
const QColor F_ROYAL_CRIMSON(0xD6, 0x4B, 0x45);

void drawFourPointStar(QPainter &p, QPointF c, qreal outerR, QColor color) {
    if (outerR <= 0.5) return;
    const qreal inner = outerR * 0.36;
    QPainterPath path;
    path.moveTo(c.x(), c.y() - outerR);
    path.lineTo(c.x() + inner, c.y() - inner);
    path.lineTo(c.x() + outerR, c.y());
    path.lineTo(c.x() + inner, c.y() + inner);
    path.lineTo(c.x(), c.y() + outerR);
    path.lineTo(c.x() - inner, c.y() + inner);
    path.lineTo(c.x() - outerR, c.y());
    path.lineTo(c.x() - inner, c.y() - inner);
    path.closeSubpath();
    p.fillPath(path, color);
}

void drawJaggedStarburst(QPainter &p, QPointF c, qreal outerR, qreal innerR, int points, QColor color) {
    QPainterPath path;
    const int total = points * 2;
    for (int i = 0; i < total; ++i) {
        const qreal r = (i % 2 == 0) ? outerR : innerR;
        const qreal a = i * (2.0 * kPi / total);
        const QPointF pt(c.x() + std::cos(a) * r, c.y() + std::sin(a) * r);
        if (i == 0) path.moveTo(pt); else path.lineTo(pt);
    }
    path.closeSubpath();
    p.fillPath(path, color);
}

void drawSquireShield(QPainter &p, QPointF c, qreal radius, qreal dir) {
    p.setPen(Qt::NoPen);
    p.setBrush(F_WOOD_SHIELD);
    p.drawEllipse(c, radius, radius);
    p.setBrush(Qt::NoBrush);
    p.setPen(QPen(F_STAR_GOLD, radius * 0.18));
    p.drawEllipse(c, radius * 0.82, radius * 0.82);
    p.setPen(QPen(F_WOOD_RIM, radius * 0.14));
    p.drawEllipse(c, radius, radius);
    drawFourPointStar(p, QPointF(c.x() + dir * radius * 0.06, c.y()), radius * 0.45, F_STAR_GOLD);
}

void drawRoyalScepter(QPainter &p, QPointF hand, qreal angleRad, qreal length) {
    const QPointF tip(hand.x() + std::cos(angleRad) * length, hand.y() + std::sin(angleRad) * length);
    strokeLine(p, F_WOOD_RIM, hand, tip, length * 0.15);
    strokeLine(p, F_STAR_GOLD, hand, tip, length * 0.09);
    p.setPen(QPen(F_STAR_GOLD, length * 0.06));
    p.setBrush(F_ROYAL_CRIMSON);
    p.drawEllipse(tip, length * 0.18, length * 0.18);
}

int fableRankValue(PieceType pt) {
    switch (pt) {
    case PieceType::Pawn:   return 1;
    case PieceType::Knight: return 3;
    case PieceType::Bishop: return 3;
    case PieceType::Rook:   return 5;
    case PieceType::Queen:  return 9;
    case PieceType::King:   return 10;
    default:                return 0;
    }
}

void drawFableDefenderBrace(QPainter &p, Piece defender, const TablePalette &pal, QPointF toTl, qreal s, qreal defRot, qreal dir, qreal threat) {
    const qreal t = clamp01(threat);
    const QPointF c(toTl.x() + s * 0.5, toTl.y() + s * 0.5);
    const qreal guardSide = -dir;

    switch (defender.type) {
    case PieceType::Pawn: {
        const qreal shiver = (t > 0.35) ? std::sin(t * 58.0) * s * 0.032 : 0.0;
        drawChessPiece(p, defender, pal, QPointF(toTl.x() + shiver, toTl.y()), s, 1.0, defRot + guardSide * 6.0 * t);
        if (t > 0.18) {
            const qreal sa = clamp01((t - 0.18) / 0.30);
            drawSquireShield(p, QPointF(c.x() + guardSide * s * 0.28 + shiver, c.y() + s * 0.06), s * 0.19 * sa, guardSide);
            p.setPen(Qt::NoPen);
            p.setBrush(withAlpha(F_SPARK_SKY, 0.85 * sa));
            p.drawEllipse(QPointF(c.x() - guardSide * s * 0.26, c.y() - s * (0.30 + 0.12 * t)), s * 0.042, s * 0.042);
        }
        break;
    }
    case PieceType::Rook: {
        const qreal brace = clamp01(std::sin(t * kPi * 0.65));
        drawChessPiece(p, defender, pal, QPointF(toTl.x(), toTl.y() + s * 0.04 * brace), s, 1.0, defRot, 1.0 + 0.05 * brace);
        if (t > 0.20) {
            const qreal a = clamp01((t - 0.20) / 0.35);
            for (int side : {-1, 1}) {
                const qreal bx = c.x() + side * s * 0.34;
                const qreal by = c.y() + s * 0.16;
                const QRectF r(bx - s * 0.09, by - s * 0.14, s * 0.18, s * 0.24);
                p.fillRect(r, withAlpha(F_DUST_CREAM, 0.90 * a));
                p.setPen(QPen(withAlpha(F_WOOD_RIM, 0.78 * a), 2.2));
                p.setBrush(Qt::NoBrush);
                p.drawRect(r);
            }
        }
        break;
    }
    case PieceType::Knight: {
        const qreal rear = std::sin(t * kPi);
        drawChessPiece(p, defender, pal, QPointF(toTl.x(), toTl.y() - s * 0.10 * rear), s, 1.0, defRot - guardSide * 18.0 * rear, 1.0 + 0.06 * rear);
        if (rear > 0.2) drawFourPointStar(p, QPointF(c.x() + guardSide * s * 0.28, c.y() - s * 0.28), s * 0.10 * rear, withAlpha(F_STAR_GOLD, 0.85 * rear));
        break;
    }
    case PieceType::Bishop: {
        drawChessPiece(p, defender, pal, QPointF(toTl.x(), toTl.y() - s * 0.04 * std::sin(t * kPi)), s, 1.0, defRot);
        const qreal bubbleA = clamp01(t * 1.4);
        const qreal r = s * (0.44 + 0.06 * std::sin(t * 14.0));
        QRadialGradient g(c, r);
        g.setColorAt(0.0, Qt::transparent);
        g.setColorAt(0.65, withAlpha(F_MAGIC_VIOLET, 0.24 * bubbleA));
        g.setColorAt(1.0, withAlpha(F_SPARK_SKY, 0.32 * bubbleA));
        p.setPen(Qt::NoPen);
        p.setBrush(g);
        p.drawEllipse(c, r, r);
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlpha(F_MAGIC_VIOLET, 0.78 * bubbleA), s * 0.036));
        p.drawEllipse(c, r, r);
        drawFourPointStar(p, QPointF(c.x() + guardSide * r * 0.75, c.y() - r * 0.45), s * 0.11 * bubbleA, withAlpha(F_STAR_GOLD, 0.92 * bubbleA));
        break;
    }
    case PieceType::Queen: {
        drawChessPiece(p, defender, pal, toTl, s, 1.0, defRot + std::sin(t * 10.0) * 6.0, 1.04);
        const qreal veilA = clamp01(t * 1.3);
        const qreal r = s * 0.46;
        drawArcCompose(p, QRectF(c.x() - r, c.y() - r, r * 2.0, r * 2.0), t * 180.0, 160.0, withAlpha(F_STAR_CORAL, 0.75 * veilA), s * 0.042);
        drawArcCompose(p, QRectF(c.x() - r * 0.86, c.y() - r * 0.86, r * 1.72, r * 1.72), t * 180.0 + 180.0, 140.0, withAlpha(F_STAR_GOLD, 0.80 * veilA), s * 0.034);
        break;
    }
    case PieceType::King: {
        const qreal a = clamp01(t * 1.3);
        p.setPen(Qt::NoPen);
        p.setBrush(withAlpha(F_STAR_GOLD, 0.24 * a));
        p.drawEllipse(c, s * 0.48 * a, s * 0.48 * a);
        drawChessPiece(p, defender, pal, toTl, s, 1.0, defRot, 1.03);
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlpha(F_STAR_GOLD, 0.72 * a), s * 0.036));
        p.drawEllipse(c, s * 0.44, s * 0.44);
        break;
    }
    default: break;
    }
}

void drawFableDefenderDefeat(QPainter &p, qreal u, QPointF toTl, Piece attacker, Piece defender, const TablePalette &pal, qreal s, qreal defRot, qreal dir, bool magicDissolve = false) {
    const qreal t = clamp01(u);
    const qreal fade = clamp01(1.0 - t);
    if (fade <= 0.03) return;
    const QPointF originC(toTl.x() + s * 0.5, toTl.y() + s * 0.5);

    qreal flyX = 0, flyY = 0, spinDeg = defRot, pieceScale = 1.0;
    switch (defender.type) {
    case PieceType::Pawn:
        flyX = dir * s * (0.20 + 0.72 * t);
        flyY = -std::sin(t * kPi) * s * 0.48 + s * 0.14 * t * t;
        spinDeg = defRot + dir * (35.0 + 210.0 * t);
        pieceScale = 0.90 - 0.28 * t;
        break;
    case PieceType::Rook:
        flyX = dir * s * (0.12 + 0.44 * t);
        flyY = -std::sin(t * kPi) * s * 0.24 + s * 0.18 * t * t;
        spinDeg = defRot + dir * (18.0 + 98.0 * t);
        pieceScale = 0.96 - 0.20 * t;
        break;
    case PieceType::Knight:
        flyX = dir * s * (0.22 + 0.82 * t);
        flyY = -std::sin(t * kPi) * s * 0.62 + s * 0.12 * t * t;
        spinDeg = defRot + dir * (45.0 + 495.0 * t);
        pieceScale = 0.92 - 0.28 * t;
        break;
    case PieceType::Bishop:
        flyX = dir * s * (magicDissolve ? 0.16 * t : 0.20 + 0.56 * t);
        flyY = -s * (0.20 + 0.42 * t);
        spinDeg = defRot + dir * (25.0 + 135.0 * t);
        pieceScale = 0.94 - 0.42 * t;
        break;
    case PieceType::Queen:
        flyX = dir * s * (0.22 + 0.68 * t);
        flyY = -std::sin(t * kPi * 0.85) * s * 0.50;
        spinDeg = defRot + dir * (30.0 + 320.0 * t);
        pieceScale = 0.92 - 0.30 * t;
        break;
    case PieceType::King:
        flyX = dir * s * (0.18 + 0.62 * t);
        flyY = -std::sin(t * kPi) * s * 0.36 + s * 0.14 * t * t;
        spinDeg = defRot + dir * (25.0 + 155.0 * t);
        pieceScale = 0.94 - 0.26 * t;
        break;
    default: break;
    }

    drawChessPiece(p, defender, pal, QPointF(toTl.x() + flyX, toTl.y() + flyY), s, fade * 0.94, spinDeg, std::max(0.35, pieceScale), FableExpression::Dazed);

    switch (defender.type) {
    case PieceType::Pawn: {
        const qreal sx = originC.x() - dir * s * (0.18 + 0.42 * t);
        const qreal sy = originC.y() - std::sin(t * kPi) * s * 0.44 + s * 0.22 * t;
        drawSquireShield(p, QPointF(sx, sy), s * 0.15 * std::max(0.35, fade), -dir);
        break;
    }
    case PieceType::Rook: {
        for (int i = 0; i < 3; ++i) {
            const qreal a = (-65.0 + i * 55.0) * kPi / 180.0;
            const qreal bx = originC.x() + dir * std::cos(a) * s * (0.20 + 0.45 * t);
            const qreal by = originC.y() + std::sin(a) * s * (0.24 + 0.38 * t) + s * 0.35 * t * t;
            const QRectF r(bx - s * 0.06, by - s * 0.045, s * 0.12, s * 0.09);
            p.fillRect(r, withAlpha(F_DUST_CREAM, fade));
            p.setPen(QPen(withAlpha(F_WOOD_RIM, 0.72 * fade), 1.6));
            p.setBrush(Qt::NoBrush);
            p.drawRect(r);
        }
        break;
    }
    case PieceType::Knight: {
        for (int i = 0; i < 2; ++i) {
            const qreal px = originC.x() + flyX * 0.55 - dir * s * (0.12 + i * 0.16);
            const qreal py = originC.y() + flyY * 0.65 + (i * 2 - 1) * s * 0.14;
            drawArcCompose(p, QRectF(px - s * 0.075, py - s * 0.075, s * 0.15, s * 0.15), 190.0 + t * 280.0 + i * 110.0, 210.0, withAlpha(F_STAR_GOLD, 0.90 * fade), s * 0.032);
        }
        break;
    }
    case PieceType::Bishop: {
        for (int i = 0; i < 8; ++i) {
            const qreal a = (i * 45.0 + t * 50.0) * kPi / 180.0;
            const qreal dist = s * (0.28 + 0.48 * t);
            const QPointF bp(originC.x() + std::cos(a) * dist, originC.y() + std::sin(a) * dist);
            if (i % 2 == 0) {
                p.setBrush(Qt::NoBrush);
                p.setPen(QPen(withAlpha(F_SPARK_SKY, 0.80 * fade), s * 0.022));
                const qreal br = s * (0.065 * fade + 0.015);
                p.drawEllipse(bp, br, br);
            } else {
                drawFourPointStar(p, bp, s * 0.11 * fade, withAlpha(F_MAGIC_VIOLET, 0.90 * fade));
            }
        }
        break;
    }
    case PieceType::Queen: {
        QPainterPath tail;
        tail.moveTo(originC.x() + flyX, originC.y() + flyY);
        tail.quadTo(originC.x() + flyX * 0.45, originC.y() + flyY * 0.45 + std::sin(t * 16.0) * s * 0.22,
                    originC.x() - dir * s * 0.12, originC.y());
        p.strokePath(tail, QPen(withAlpha(F_STAR_CORAL, 0.80 * fade), s * 0.055 * fade, Qt::SolidLine, Qt::RoundCap));
        p.strokePath(tail, QPen(withAlpha(F_STAR_GOLD, 0.88 * fade), s * 0.022 * fade, Qt::SolidLine, Qt::RoundCap));
        break;
    }
    case PieceType::King: {
        const qreal cx = originC.x() + flyX * 0.72;
        const qreal cy = originC.y() + flyY - s * (0.34 + std::sin(t * kPi) * 0.42);
        p.save();
        p.translate(cx, cy);
        p.rotate(dir * (20.0 + 140.0 * t));
        const qreal cw = s * 0.16, ch = s * 0.11;
        QPainterPath crown;
        crown.moveTo(-cw, ch * 0.5);
        crown.lineTo(-cw, -ch * 0.45);
        crown.lineTo(-cw * 0.4, 0);
        crown.lineTo(0, -ch * 0.85);
        crown.lineTo(cw * 0.4, 0);
        crown.lineTo(cw, -ch * 0.45);
        crown.lineTo(cw, ch * 0.5);
        crown.closeSubpath();
        p.fillPath(crown, withAlpha(F_STAR_GOLD, fade));
        p.strokePath(crown, QPen(withAlpha(F_WOOD_RIM, 0.78 * fade), 1.8, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
        p.restore();
        break;
    }
    default: break;
    }

    const int atkVal = fableRankValue(attacker.type);
    const int defVal = fableRankValue(defender.type);
    if (defVal - atkVal >= 2) {
        for (int i = 0; i < 6; ++i) {
            const qreal a = (i * 60.0 + t * 90.0) * kPi / 180.0;
            const qreal r = s * (0.22 + 0.58 * t);
            const QColor col = (i % 3 == 0) ? F_STAR_GOLD : ((i % 3 == 1) ? F_STAR_CORAL : F_SPARK_SKY);
            drawFourPointStar(p, QPointF(originC.x() + std::cos(a) * r, originC.y() + std::sin(a) * r), s * 0.12 * fade, withAlpha(col, fade));
        }
    } else if (attacker.type == defender.type) {
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlpha(F_STAR_GOLD, 0.72 * fade), s * 0.036 * fade));
        p.drawEllipse(originC, s * (0.22 + 0.46 * t), s * (0.22 + 0.46 * t));
        p.setPen(QPen(withAlpha(F_SPARK_SKY, 0.65 * fade), s * 0.026 * fade));
        p.drawEllipse(originC, s * (0.14 + 0.34 * t), s * (0.14 + 0.34 * t));
    }
}

// =============================================================================
// MODERN / OMARCHY HELPERS
// =============================================================================

QPointF modernPos(QPointF fromC, QPointF toC, qreal u, bool isKnight) {
    if (!isKnight) return QPointF(fromC.x() + (toC.x() - fromC.x()) * u, fromC.y() + (toC.y() - fromC.y()) * u);
    const qreal dx = toC.x() - fromC.x();
    const qreal dy = toC.y() - fromC.y();
    const QPointF corner = (std::abs(dx) > std::abs(dy)) ? QPointF(toC.x(), fromC.y()) : QPointF(fromC.x(), toC.y());
    const qreal inv = 1.0 - u;
    return QPointF(inv * inv * fromC.x() + 2.0 * inv * u * corner.x() + u * u * toC.x(),
                   inv * inv * fromC.y() + 2.0 * inv * u * corner.y() + u * u * toC.y());
}

void drawCornerBrackets(QPainter &p, QPointF c, qreal halfExt, qreal armLen, QColor color, qreal strokeW) {
    const qreal signs[4][2] = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
    p.setPen(QPen(color, strokeW, Qt::SolidLine, Qt::SquareCap));
    for (const auto &s : signs) {
        const qreal cx = c.x() + s[0] * halfExt;
        const qreal cy = c.y() + s[1] * halfExt;
        p.drawLine(QPointF(cx, cy), QPointF(cx - s[0] * armLen, cy));
        p.drawLine(QPointF(cx, cy), QPointF(cx, cy - s[1] * armLen));
    }
}

void drawDiamondFacet(QPainter &p, QPointF c, qreal radius, QColor color, qreal strokeW = 0.0) {
    QPainterPath path;
    path.moveTo(c.x(), c.y() - radius);
    path.lineTo(c.x() + radius * 0.72, c.y());
    path.lineTo(c.x(), c.y() + radius);
    path.lineTo(c.x() - radius * 0.72, c.y());
    path.closeSubpath();
    if (strokeW > 0.0) p.strokePath(path, QPen(color, strokeW));
    else p.fillPath(path, color);
}

// =============================================================================
// WALNUT CONSTANTS
// =============================================================================

const QColor WN_SHADOW(0x14, 0x0B, 0x06);
const QColor WN_BRASS(0xD6, 0xA4, 0x67);
const QColor WN_CANDLE(0xF3, 0xC6, 0x77);
const QColor WN_CREAM(0xFF, 0xF4, 0xDC);

} // namespace

// =============================================================================
// 1. WASHI — Slow-Motion Japanese Zen Glide & Sumi-e Capture
// =============================================================================

void drawWashiSlowGlide(QPainter &p, qreal progress, QPointF fromTopLeft, QPointF toTopLeft,
                        Piece piece, const TablePalette &pal, qreal s, qreal rotationDeg) {
    const qreal t = clamp01(progress);
    const qreal glide = easeOutQuint(t);
    const qreal breath = clamp01(std::sin(t * kPi));

    const QPointF fromC(fromTopLeft.x() + s * 0.5, fromTopLeft.y() + s * 0.5);
    const QPointF toC(toTopLeft.x() + s * 0.5, toTopLeft.y() + s * 0.5);
    const qreal dx = toC.x() - fromC.x();
    const qreal dy = toC.y() - fromC.y();
    const qreal dist = std::max(1.0, std::hypot(dx, dy));
    const qreal nx = -dy / dist, ny = dx / dist;
    const qreal arcSign = (dx >= 0.0) ? -1.0 : 1.0;
    const qreal arcAmp = (piece.type == PieceType::Knight) ? s * 0.24 : std::min(s * 0.12, dist * 0.045);
    const qreal liftY = -s * 0.085 * breath;

    auto posAt = [&](qreal u) {
        const qreal arc = std::sin(u * kPi) * arcAmp * arcSign;
        return QPointF(fromC.x() + dx * u + nx * arc, fromC.y() + dy * u + ny * arc);
    };

    const qreal trailEnv = (1.0 - smootherStep((t - 0.55) / 0.45)) * 0.85;
    if (trailEnv > 0.01 && glide > 0.03) {
        constexpr int steps = 8;
        const qreal tailStart = std::max(0.0, glide - 0.52);
        for (int i = 0; i < steps; ++i) {
            const qreal t0 = tailStart + (glide - tailStart) * (i / static_cast<qreal>(steps));
            const qreal t1 = tailStart + (glide - tailStart) * ((i + 1) / static_cast<qreal>(steps));
            const qreal segFrac = (i + 1) / static_cast<qreal>(steps);
            strokeLine(p, withAlpha(W_SUMI_INK, 0.095 * segFrac * trailEnv), posAt(t0), posAt(t1), s * (0.04 + 0.14 * segFrac));
            strokeLine(p, withAlpha(W_ANTIQUE_GOLD, 0.065 * segFrac * trailEnv), posAt(t0), posAt(t1), s * (0.018 + 0.055 * segFrac));
        }
    }

    if (t > 0.46) {
        const qreal rp = clamp01((t - 0.46) / 0.54);
        const qreal rEase = 1.0 - std::pow(1.0 - rp, 3.0);
        const qreal rAlpha = (1.0 - rp) * (1.0 - rp);
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlpha(W_ANTIQUE_GOLD, 0.26 * rAlpha), std::max(0.8, 2.1 * (1.0 - rp * 0.45))));
        p.drawEllipse(toC, s * (0.22 + 0.46 * rEase), s * (0.22 + 0.46 * rEase));
        if (rp > 0.16) {
            const qreal rp2 = clamp01((rp - 0.16) / 0.84);
            const qreal rEase2 = 1.0 - std::pow(1.0 - rp2, 2.0);
            p.setPen(QPen(withAlpha(W_SUMI_INK, 0.14 * (1.0 - rp2) * (1.0 - rp2)), 1.3));
            p.drawEllipse(toC, s * (0.14 + 0.34 * rEase2), s * (0.14 + 0.34 * rEase2));
        }
    }

    const QPointF curC = posAt(glide);
    if (breath > 0.02) {
        p.setPen(Qt::NoPen);
        p.setBrush(withAlpha(W_SUMI_INK, 0.13 * breath));
        p.drawEllipse(QRectF(curC.x() - s * 0.28, curC.y() + s * 0.24, s * 0.56, s * 0.16));
    }
    drawChessPiece(p, piece, pal, QPointF(curC.x() - s * 0.5, curC.y() - s * 0.5 + liftY), s, 1.0, rotationDeg, 1.0 + 0.055 * breath);
}

void drawWashiZenCaptureFull(QPainter &p, qreal progress, QPointF fromTopLeft, QPointF toTopLeft,
                             QPointF captureSquareTopLeft, Piece attacker, Piece defender,
                             const TablePalette &pal, qreal s,
                             qreal attackerRotationBase, qreal defenderRotationBase) {
    const qreal t = clamp01(progress);
    const QPointF fromC(fromTopLeft.x() + s * 0.5, fromTopLeft.y() + s * 0.5);
    const QPointF toC(toTopLeft.x() + s * 0.5, toTopLeft.y() + s * 0.5);
    const QPointF capC(captureSquareTopLeft.x() + s * 0.5, captureSquareTopLeft.y() + s * 0.5);

    const qreal dx = toC.x() - fromC.x();
    const qreal dy = toC.y() - fromC.y();
    const qreal dist = std::max(1.0, std::hypot(dx, dy));
    const qreal nx = -dy / dist, ny = dx / dist;
    const qreal arcSign = (dx >= 0.0) ? -1.0 : 1.0;
    const qreal moveAngle = std::atan2(dy, dx);

    qreal ensoRadiusMul = 0.84, ensoStrokeMul = 0.095, arcAmp = std::min(s * 0.16, dist * 0.055);
    switch (attacker.type) {
    case PieceType::Pawn:   ensoRadiusMul = 0.72; ensoStrokeMul = 0.075; break;
    case PieceType::Knight: ensoRadiusMul = 0.84; ensoStrokeMul = 0.095; arcAmp = s * 0.34; break;
    case PieceType::Bishop: ensoRadiusMul = 0.86; ensoStrokeMul = 0.095; arcAmp = std::min(s * 0.24, dist * 0.08); break;
    case PieceType::Rook:   ensoRadiusMul = 0.92; ensoStrokeMul = 0.115; break;
    case PieceType::Queen:  ensoRadiusMul = 1.04; ensoStrokeMul = 0.125; arcAmp = std::min(s * 0.24, dist * 0.08); break;
    case PieceType::King:   ensoRadiusMul = 0.98; ensoStrokeMul = 0.125; break;
    default: break;
    }

    const qreal approachRaw = clamp01(t / 0.44);
    const qreal approach = smootherStep(approachRaw);
    const qreal approachBreath = clamp01(std::sin(approachRaw * kPi));

    auto approachPos = [&](qreal u) {
        const qreal arc = std::sin(u * kPi) * arcAmp * arcSign;
        return QPointF(fromC.x() + dx * u + nx * arc, fromC.y() + dy * u + ny * arc);
    };

    // 1. Watercolor ink wash & concentric water-ring ripples
    if (t > 0.34) {
        const qreal washT = clamp01((t - 0.34) / 0.66);
        const qreal washExpand = easeOutQuint(washT);
        const qreal washFade = (washT < 0.18) ? (washT / 0.18) : (1.0 - smootherStep((washT - 0.18) / 0.82));
        const qreal washR = s * (0.45 + ensoRadiusMul * 0.92 * washExpand);
        QRadialGradient g(capC, washR);
        g.setColorAt(0.0, withAlpha(W_SUMI_INK, 0.14 * washFade));
        g.setColorAt(0.5, withAlpha(W_ANTIQUE_GOLD, 0.09 * washFade));
        g.setColorAt(1.0, Qt::transparent);
        p.setPen(Qt::NoPen);
        p.setBrush(g);
        p.drawEllipse(capC, washR, washR);

        p.setBrush(Qt::NoBrush);
        for (int ringIdx = 0; ringIdx <= 1; ++ringIdx) {
            const qreal delay = ringIdx * 0.14;
            if (washT > delay) {
                const qreal rt = clamp01((washT - delay) / (1.0 - delay));
                const qreal re = 1.0 - std::pow(1.0 - rt, 3.0);
                const qreal ra = (1.0 - rt) * (1.0 - rt);
                const qreal ringR = s * (0.28 + (ensoRadiusMul + 0.42 + ringIdx * 0.18) * re);
                p.setPen(QPen(withAlpha(ringIdx == 0 ? W_ANTIQUE_GOLD : W_SUMI_INK, (ringIdx == 0 ? 0.28 : 0.16) * ra),
                              (2.2 - ringIdx * 0.7) * (1.0 - rt * 0.4)));
                p.drawEllipse(capC, ringR, ringR);
            }
        }
    }

    // 2. Calligraphic sumi-e approach stroke
    const qreal trailFade = 1.0 - smootherStep((t - 0.36) / 0.42);
    if (trailFade > 0.01 && approach > 0.02) {
        constexpr int segs = 14;
        for (int i = 0; i < segs; ++i) {
            const qreal u0 = approach * (i / static_cast<qreal>(segs));
            const qreal u1 = approach * ((i + 1) / static_cast<qreal>(segs));
            const qreal taper = std::clamp(std::sin(((i + 0.5) / segs) * kPi), 0.15, 1.0);
            const qreal segAlpha = ((i + 1) / static_cast<qreal>(segs)) * trailFade;
            strokeLine(p, withAlpha(W_SUMI_INK, 0.22 * segAlpha), approachPos(u0), approachPos(u1), s * (0.045 + 0.16 * taper));
            strokeLine(p, withAlpha(W_GOLD_LEAF, 0.14 * segAlpha), approachPos(u0), approachPos(u1), s * (0.016 + 0.045 * taper));
        }
    }

    // 3. Slow-motion Sumi-e Enso brush circle
    if (t > 0.36) {
        const qreal ensoDraw = easeOutQuint(clamp01((t - 0.36) / 0.34));
        const qreal ensoFade = 1.0 - smootherStep(clamp01((t - 0.64) / 0.36));
        if (ensoFade > 0.01 && ensoDraw > 0.01) {
            const qreal r = s * ensoRadiusMul * (0.86 + 0.14 * ensoDraw);
            const qreal startDeg = (moveAngle * 180.0 / kPi) - 145.0;
            const qreal sweepDeg = 334.0 * ensoDraw;
            const qreal strokePx = s * ensoStrokeMul;
            drawArcCompose(p, QRectF(capC.x() - r, capC.y() - r, r * 2.0, r * 2.0), startDeg, sweepDeg, withAlpha(W_SUMI_INK, 0.62 * ensoFade), strokePx);
            const qreal innerR = r - strokePx * 0.55;
            drawArcCompose(p, QRectF(capC.x() - innerR, capC.y() - innerR, innerR * 2.0, innerR * 2.0), startDeg + 8.0, sweepDeg * 0.90, withAlpha(W_SUMI_INK, 0.20 * ensoFade), strokePx * 0.38);
            if (attacker.type == PieceType::Queen || attacker.type == PieceType::King) {
                const qreal goldR = r + strokePx * 0.55;
                drawArcCompose(p, QRectF(capC.x() - goldR, capC.y() - goldR, goldR * 2.0, goldR * 2.0), startDeg + 18.0, sweepDeg * 0.78, withAlpha(W_GOLD_LEAF, 0.42 * ensoFade), strokePx * 0.22);
            }
        }
    }

    // 4. Defender gracefully dissolving into washi paper
    const qreal dissolveT = clamp01((t - 0.38) / 0.48);
    const qreal defenderAlpha = 1.0 - smootherStep(dissolveT);
    if (defenderAlpha > 0.015) {
        const qreal driftUp = -s * 0.16 * easeOutQuint(dissolveT);
        const qreal driftSide = ((dx >= 0.0) ? 1.0 : -1.0) * s * 0.08 * easeOutQuint(dissolveT);
        drawChessPiece(p, defender, pal, QPointF(captureSquareTopLeft.x() + driftSide, captureSquareTopLeft.y() + driftUp),
                       s, defenderAlpha, defenderRotationBase + ((dx >= 0.0) ? 1.0 : -1.0) * 7.0 * dissolveT, 1.0 + 0.08 * dissolveT);
    }

    // 5. Capturing piece gliding & settling
    const QPointF curC = (t < 0.44) ? approachPos(approach) : toC;
    const qreal settleT = clamp01((t - 0.44) / 0.34);
    const qreal settleScale = (t < 0.44) ? (1.0 + 0.075 * approachBreath) : (1.0 + 0.032 * std::sin(settleT * kPi) * (1.0 - settleT * 0.5));
    const qreal liftY = (t < 0.44) ? (-s * 0.11 * approachBreath) : 0.0;
    if (approachBreath > 0.02 && t < 0.46) {
        p.setPen(Qt::NoPen);
        p.setBrush(withAlpha(W_SUMI_INK, 0.14 * approachBreath));
        p.drawEllipse(QRectF(curC.x() - s * 0.30, curC.y() + s * 0.24, s * 0.60, s * 0.17));
    }
    drawChessPiece(p, attacker, pal, QPointF(curC.x() - s * 0.5, curC.y() - s * 0.5 + liftY), s, 1.0, attackerRotationBase, settleScale);

    // 6. Vermilion Hanko seal impression
    if (t >= 0.43 && t <= 0.86) {
        const qreal sealIn = easeOutQuint(clamp01((t - 0.43) / 0.12));
        const qreal sealOut = 1.0 - smootherStep(clamp01((t - 0.64) / 0.22));
        const qreal sealAlpha = clamp01(sealIn * sealOut);
        if (sealAlpha > 0.02) {
            const qreal sealSz = s * 0.24 * (1.22 - 0.22 * sealIn);
            const QPointF sealCenter(capC.x() + s * 0.46, capC.y() - s * 0.44);
            const qreal sx = sealCenter.x() - sealSz * 0.5;
            const qreal sy = sealCenter.y() - sealSz * 0.5;
            const qreal haloT = clamp01((t - 0.46) / 0.24);
            if (haloT > 0.01 && haloT < 0.99) {
                p.setBrush(Qt::NoBrush);
                p.setPen(QPen(withAlpha(W_VERMILION, 0.32 * (1.0 - haloT) * sealOut), 1.6));
                const qreal hr = sealSz * (0.65 + 0.70 * haloT);
                p.drawEllipse(sealCenter, hr, hr);
            }
            p.setPen(Qt::NoPen);
            p.setBrush(withAlpha(W_VERMILION, 0.88 * sealAlpha));
            p.drawRoundedRect(QRectF(sx, sy, sealSz, sealSz), sealSz * 0.18, sealSz * 0.18);
            p.setBrush(Qt::NoBrush);
            p.setPen(QPen(withAlpha(W_PAPER_LIGHT, 0.82 * sealAlpha), 1.25));
            p.drawRoundedRect(QRectF(sx + sealSz * 0.14, sy + sealSz * 0.14, sealSz * 0.72, sealSz * 0.72), sealSz * 0.10, sealSz * 0.10);
            strokeLine(p, withAlpha(W_PAPER_LIGHT, 0.84 * sealAlpha), QPointF(sx + sealSz * 0.32, sy + sealSz * 0.38), QPointF(sx + sealSz * 0.68, sy + sealSz * 0.38), 1.3);
            strokeLine(p, withAlpha(W_PAPER_LIGHT, 0.84 * sealAlpha), QPointF(sx + sealSz * 0.50, sy + sealSz * 0.28), QPointF(sx + sealSz * 0.50, sy + sealSz * 0.72), 1.3);
        }
    }

    // 7. 14 slow-motion drifting momiji petals, gold-leaf flecks & sumi droplets
    if (t > 0.39) {
        const qreal mt = clamp01((t - 0.39) / 0.61);
        const qreal moteEase = easeOutQuint(mt);
        const qreal moteFade = clamp01(std::sin(std::min(0.99, mt) * kPi)) * (1.0 - mt * 0.35);
        if (moteFade > 0.01) {
            constexpr int count = 14;
            p.setPen(Qt::NoPen);
            for (int i = 0; i < count; ++i) {
                const qreal baseAngle = moveAngle + (i / static_cast<qreal>(count)) * 2.0 * kPi + std::sin(i * 1.7) * 0.18;
                const qreal spread = s * (0.28 + (0.68 + (i % 4) * 0.22) * moteEase);
                const qreal mx = capC.x() + std::cos(baseAngle) * spread + std::sin(mt * 3.1 + i * 0.9) * s * 0.12;
                const qreal my = capC.y() + std::sin(baseAngle) * spread - mt * s * 0.14 + std::cos(mt * 2.5 + i) * s * 0.07;
                if (i % 3 == 0) {
                    const qreal pw = s * (0.095 + (i % 2) * 0.025);
                    const qreal ph = pw * 0.52;
                    p.save();
                    p.translate(mx, my);
                    p.rotate(i * 37.0 + mt * 95.0);
                    p.setBrush(withAlpha(W_VERMILION, 0.72 * moteFade));
                    p.drawEllipse(QRectF(-pw * 0.5, -ph * 0.5, pw, ph));
                    p.restore();
                } else if (i % 3 == 1) {
                    const qreal gs = s * (0.055 + (i % 2) * 0.02);
                    p.save();
                    p.translate(mx, my);
                    p.rotate(i * 52.0 - mt * 78.0);
                    p.fillRect(QRectF(-gs * 0.5, -gs * 0.5, gs, gs), withAlpha(W_GOLD_LEAF, 0.76 * moteFade));
                    p.restore();
                } else {
                    const qreal r = s * (0.032 + (i % 3) * 0.012);
                    p.setBrush(withAlpha(W_SUMI_INK, 0.42 * moteFade));
                    p.drawEllipse(QPointF(mx, my), r, r);
                }
            }
        }
    }
}

// =============================================================================
// 2. FABLE — Full 6x6 Storybook Matchup Fight (36 Unique Feels!)
// =============================================================================

void drawFableFightFull(QPainter &p, qreal progress, QPointF fromTl, QPointF toTl,
                        Piece attacker, Piece defender, const TablePalette &pal, qreal s,
                        qreal atkRot, qreal defRot) {
    const qreal t = clamp01(progress);
    const qreal dir = (toTl.x() >= fromTl.x()) ? 1.0 : -1.0;
    const QPointF targetC(toTl.x() + s * 0.5, toTl.y() + s * 0.5);

    switch (attacker.type) {
    case PieceType::Pawn: {
        if (t < 0.34) {
            const qreal u = clamp01(t / 0.34);
            const qreal ease = u * u * (3.0 - 2.0 * u);
            const qreal hop = -std::abs(std::sin(u * kPi * 3.0)) * s * 0.22;
            const QPointF cur(fromTl.x() + (toTl.x() - dir * s * 0.16 - fromTl.x()) * ease,
                              fromTl.y() + (toTl.y() - fromTl.y()) * ease + hop);
            for (int i = 0; i < 3; ++i) {
                const qreal ly = cur.y() + s * (0.34 + i * 0.15);
                strokeLine(p, withAlpha(F_DUST_WARM, 0.78 * std::sin(u * kPi)),
                           QPointF(cur.x() + s * 0.5 - dir * s * 0.36, ly),
                           QPointF(cur.x() + s * 0.5 - dir * s * (0.62 + i * 0.08), ly), s * 0.036);
            }
            drawFableDefenderBrace(p, defender, pal, toTl, s, defRot, dir, u);
            drawChessPiece(p, attacker, pal, cur, s, 1.0, atkRot + dir * 14.0, 1.06, FableExpression::Charging);
            drawSquireShield(p, QPointF(cur.x() + s * 0.5 + dir * s * 0.34, cur.y() + s * 0.54), s * 0.24, dir);
        } else if (t < 0.70) {
            const qreal u = clamp01((t - 0.34) / 0.36);
            const qreal slam = std::sin(u * kPi);
            drawJaggedStarburst(p, QPointF(targetC.x() + dir * s * 0.06, targetC.y()), s * (0.34 + 0.34 * slam), s * (0.18 + 0.16 * slam), 10, withAlpha(F_STAR_GOLD, 0.90 * (1.0 - u * 0.65)));
            p.setBrush(Qt::NoBrush);
            p.setPen(QPen(withAlpha(F_STAR_CORAL, (1.0 - u) * 0.65), s * 0.055));
            p.drawEllipse(targetC, s * (0.24 + 0.48 * u), s * (0.24 + 0.48 * u));
            drawFableDefenderDefeat(p, u * 0.62, toTl, attacker, defender, pal, s, defRot, dir);
            const qreal lungeX = -dir * s * 0.10 * (1.0 - u);
            drawChessPiece(p, attacker, pal, QPointF(toTl.x() + lungeX, toTl.y()), s, 1.0, atkRot + dir * 10.0 * (1.0 - u), 1.0 + 0.12 * slam, FableExpression::Charging);
            drawSquireShield(p, QPointF(targetC.x() + dir * s * (0.28 - 0.06 * u), targetC.y() + s * 0.04), s * (0.26 + 0.05 * slam), dir);
            for (int i = 0; i < 6; ++i) {
                const qreal a = (i * 60.0 + u * 65.0) * kPi / 180.0;
                const qreal dist = s * (0.24 + 0.44 * u);
                const QPointF pos(targetC.x() + std::cos(a) * dist, targetC.y() + std::sin(a) * dist);
                if (i % 2 == 0) {
                    p.save();
                    p.translate(pos);
                    p.rotate(u * 220.0 + i * 50.0);
                    p.setPen(Qt::NoPen);
                    p.setBrush(withAlpha(F_LEAF_GREEN, 1.0 - u * 0.5));
                    p.drawEllipse(QRectF(-s * 0.09, -s * 0.045, s * 0.18, s * 0.09));
                    p.restore();
                } else {
                    drawFourPointStar(p, pos, s * 0.12 * slam, withAlpha(F_STAR_GOLD, 0.92 * slam));
                }
            }
        } else {
            const qreal u = clamp01((t - 0.70) / 0.30);
            drawFableDefenderDefeat(p, 0.62 + u * 0.38, toTl, attacker, defender, pal, s, defRot, dir);
            const qreal proudHop = std::sin(u * kPi);
            drawChessPiece(p, attacker, pal, QPointF(toTl.x(), toTl.y() - proudHop * s * 0.12), s, 1.0, atkRot, 1.0 + 0.09 * proudHop, FableExpression::Normal);
        }
        break;
    }

    case PieceType::Rook: {
        if (t < 0.38) {
            const qreal u = clamp01(t / 0.38);
            const qreal rise = std::sin(u * kPi * 0.85);
            const qreal curX = fromTl.x() + (toTl.x() - fromTl.x()) * (u * u * (3.0 - 2.0 * u));
            const qreal curY = fromTl.y() + (toTl.y() - fromTl.y()) * u - rise * s * 1.15;
            const qreal shScale = 0.25 + 0.85 * u;
            p.setPen(Qt::NoPen);
            p.setBrush(withAlpha(QColor(0x2B, 0x22, 0x19), 0.32 * u));
            p.drawEllipse(QRectF(targetC.x() - s * 0.45 * shScale, targetC.y() + s * 0.22, s * 0.90 * shScale, s * 0.26 * shScale));
            drawFableDefenderBrace(p, defender, pal, toTl, s, defRot, dir, u);
            drawChessPiece(p, attacker, pal, QPointF(curX, curY), s, 1.0, atkRot, 1.0 + 0.32 * rise, FableExpression::Charging);
        } else if (t < 0.74) {
            const qreal u = clamp01((t - 0.38) / 0.36);
            const qreal slamCurve = clamp01(u / 0.22);
            const qreal afterImpact = clamp01((u - 0.20) / 0.80);
            const qreal shakeX = (afterImpact > 0.01 && afterImpact < 0.55) ? std::sin(afterImpact * 95.0) * s * 0.08 * (1.0 - afterImpact) : 0.0;
            const qreal shakeY = (afterImpact > 0.01 && afterImpact < 0.55) ? std::cos(afterImpact * 82.0) * s * 0.06 * (1.0 - afterImpact) : 0.0;
            if (afterImpact > 0.0) {
                const qreal fade = clamp01(1.0 - afterImpact);
                for (int i = 0; i < 6; ++i) {
                    const qreal a = (i * 60.0 + 20.0) * kPi / 180.0;
                    const qreal r0 = s * 0.22, rMid = s * (0.42 + 0.16 * afterImpact), rEnd = s * (0.58 + 0.28 * afterImpact);
                    QPainterPath crack;
                    crack.moveTo(targetC.x() + std::cos(a) * r0, targetC.y() + s * 0.28 + std::sin(a) * r0 * 0.45);
                    crack.lineTo(targetC.x() + std::cos(a + 0.12) * rMid, targetC.y() + s * 0.28 + std::sin(a + 0.12) * rMid * 0.45);
                    crack.lineTo(targetC.x() + std::cos(a - 0.06) * rEnd, targetC.y() + s * 0.28 + std::sin(a - 0.06) * rEnd * 0.45);
                    p.strokePath(crack, QPen(withAlpha(F_WOOD_RIM, 0.65 * fade), s * 0.035, Qt::SolidLine, Qt::RoundCap));
                }
                p.setBrush(Qt::NoBrush);
                p.setPen(QPen(withAlpha(F_STAR_CORAL, 0.72 * fade), s * 0.075 * fade));
                p.drawEllipse(QRectF(targetC.x() - s * (0.35 + 0.65 * afterImpact), targetC.y() + s * 0.10 - s * 0.16 * afterImpact,
                                     s * (0.70 + 1.30 * afterImpact), s * (0.34 + 0.40 * afterImpact)));
                p.setPen(QPen(withAlpha(F_STAR_GOLD, 0.60 * fade), s * 0.05 * fade));
                p.drawEllipse(QRectF(targetC.x() - s * (0.22 + 0.48 * afterImpact), targetC.y() + s * 0.16 - s * 0.10 * afterImpact,
                                     s * (0.44 + 0.96 * afterImpact), s * (0.22 + 0.28 * afterImpact)));
                const qreal g = s * 2.2;
                for (int i = 0; i < 10; ++i) {
                    const qreal a = (i * 36.0 + 18.0) * kPi / 180.0;
                    const qreal vx = std::cos(a) * s * (0.55 + (i % 3) * 0.22);
                    const qreal vy = -s * (0.85 + (i % 4) * 0.20);
                    const qreal cx = targetC.x() + vx * afterImpact;
                    const qreal cy = targetC.y() + s * 0.22 + vy * afterImpact + 0.5 * g * afterImpact * afterImpact;
                    const qreal r = s * (0.055 + (i % 2) * 0.025);
                    p.setBrush(withAlpha((i % 2 == 0) ? F_DUST_CREAM : F_WOOD_SHIELD, fade));
                    p.setPen(QPen(withAlpha(F_WOOD_RIM, 0.7 * fade), 1.8));
                    p.drawEllipse(QPointF(cx, cy), r, r);
                }
            }
            if (afterImpact < 0.95) drawFableDefenderDefeat(p, afterImpact, toTl, attacker, defender, pal, s, defRot, dir);
            const qreal dropY = -(1.0 - slamCurve) * s * 0.85;
            const qreal squash = (afterImpact > 0.01 && afterImpact < 0.40) ? (1.0 + 0.16 * std::sin((afterImpact / 0.40) * kPi)) : 1.0;
            drawChessPiece(p, attacker, pal, QPointF(toTl.x() + shakeX, toTl.y() + dropY + shakeY), s, 1.0, atkRot, squash, FableExpression::Charging);
        } else {
            const qreal u = clamp01((t - 0.74) / 0.26);
            const qreal bounce = std::sin(u * kPi);
            drawChessPiece(p, attacker, pal, QPointF(toTl.x(), toTl.y() - bounce * s * 0.08), s, 1.0, atkRot, 1.0 + 0.05 * bounce, FableExpression::Normal);
        }
        break;
    }

    case PieceType::Knight: {
        if (t < 0.42) {
            const qreal u = clamp01(t / 0.42);
            const qreal arcY = -std::sin(u * kPi) * s * 1.05;
            const QPointF cur(fromTl.x() + (toTl.x() - fromTl.x()) * u, fromTl.y() + (toTl.y() - fromTl.y()) * u + arcY);
            for (int k = 1; k <= 6; ++k) {
                const qreal tk = std::max(0.0, u - k * 0.055);
                if (tk <= 0.0) continue;
                const qreal tx = fromTl.x() + (toTl.x() - fromTl.x()) * tk + s * 0.5;
                const qreal ty = fromTl.y() + (toTl.y() - fromTl.y()) * tk - std::sin(tk * kPi) * s * 1.05 + s * 0.5;
                drawFourPointStar(p, QPointF(tx, ty), s * 0.09 * (1.0 - k * 0.1), withAlpha(F_STAR_GOLD, (1.0 - k / 7.0) * 0.85));
            }
            drawFableDefenderBrace(p, defender, pal, toTl, s, defRot, dir, u);
            drawChessPiece(p, attacker, pal, cur, s, 1.0, atkRot + dir * 360.0 * u, 1.0 + 0.18 * std::sin(u * kPi), FableExpression::Charging);
        } else if (t < 0.74) {
            const qreal u = clamp01((t - 0.42) / 0.32);
            const qreal kickPeak = std::sin(u * kPi);
            for (int arcIdx = 0; arcIdx <= 1; ++arcIdx) {
                const qreal r = s * (0.36 + arcIdx * 0.14 + 0.18 * u);
                drawArcCompose(p, QRectF(targetC.x() - r, targetC.y() - r, r * 2.0, r * 2.0),
                               (dir > 0) ? -55.0 : 125.0, 110.0,
                               withAlpha((arcIdx == 0) ? F_SPARK_SKY : F_STAR_GOLD, (arcIdx == 0 ? 0.85 : 0.80) * (1.0 - u)),
                               s * 0.065 * (1.0 - u * 0.5));
            }
            drawFableDefenderDefeat(p, u, toTl, attacker, defender, pal, s, defRot, dir);
            drawChessPiece(p, attacker, pal, QPointF(toTl.x() - dir * s * 0.08 * kickPeak, toTl.y() - s * 0.12 * kickPeak),
                           s, 1.0, atkRot - dir * 24.0 * kickPeak, 1.0 + 0.12 * kickPeak, FableExpression::Charging);
            for (int i = 0; i < 4; ++i) {
                const qreal a = (i * 80.0 - 30.0) * kPi / 180.0;
                const qreal dist = s * (0.30 + 0.48 * u);
                const QPointF pos(targetC.x() + dir * std::abs(std::cos(a)) * dist, targetC.y() + std::sin(a) * dist);
                drawArcCompose(p, QRectF(pos.x() - s * 0.08, pos.y() - s * 0.08, s * 0.16, s * 0.16),
                               200.0 + u * 180.0 + i * 60.0, 220.0, withAlpha(F_STAR_GOLD, 0.92 * (1.0 - u * 0.6)), s * 0.036);
            }
        } else {
            const qreal u = clamp01((t - 0.74) / 0.26);
            const qreal rearUp = std::sin(u * kPi);
            drawChessPiece(p, attacker, pal, QPointF(toTl.x(), toTl.y() - rearUp * s * 0.14), s, 1.0, atkRot - dir * 12.0 * rearUp, 1.0 + 0.07 * rearUp, FableExpression::Normal);
        }
        break;
    }

    case PieceType::Bishop: {
        if (t < 0.56) {
            const qreal u = clamp01(t / 0.56);
            const qreal castT = clamp01((u - 0.22) / 0.78);
            const QPointF casterPos(fromTl.x() + (toTl.x() - fromTl.x()) * (u * 0.35),
                                    fromTl.y() + (toTl.y() - fromTl.y()) * (u * 0.35) - std::sin(u * kPi) * s * 0.14);
            const QPointF wandTip(casterPos.x() + s * 0.5 + dir * s * 0.34, casterPos.y() + s * 0.26);
            const qreal runeR = s * 0.44 * std::sin(u * kPi);
            p.setBrush(Qt::NoBrush);
            p.setPen(QPen(withAlpha(F_MAGIC_VIOLET, 0.55 * std::sin(u * kPi)), s * 0.03));
            p.drawEllipse(QPointF(casterPos.x() + s * 0.5, casterPos.y() + s * 0.72), runeR, runeR);

            const qreal dissolve = clamp01((castT - 0.25) / 0.75);
            if (dissolve <= 0.02) drawFableDefenderBrace(p, defender, pal, toTl, s, defRot, dir, std::min(1.0, u * 1.4));
            else if (dissolve < 0.96) drawFableDefenderDefeat(p, dissolve, toTl, attacker, defender, pal, s, defRot, dir, true);

            drawChessPiece(p, attacker, pal, casterPos, s, 1.0, atkRot + dir * 6.0, 1.05, FableExpression::Charging);
            strokeLine(p, F_WOOD_RIM, QPointF(casterPos.x() + s * 0.5 + dir * s * 0.12, casterPos.y() + s * 0.52), wandTip, s * 0.045);
            drawFourPointStar(p, wandTip, s * (0.14 + 0.05 * std::sin(u * 25.0)), F_STAR_GOLD);

            if (castT > 0.02) {
                const qreal beamFade = std::sin(castT * kPi);
                const qreal beamReach = std::min(1.0, castT * 2.2);
                const qreal endX = wandTip.x() + (targetC.x() - wandTip.x()) * beamReach;
                const qreal endY = wandTip.y() + (targetC.y() - wandTip.y()) * beamReach;
                const qreal dx = endX - wandTip.x(), dy = endY - wandTip.y();
                const qreal len = std::max(1.0, std::hypot(dx, dy));
                const qreal nx = -dy / len, ny = dx / len;
                QPainterPath zig;
                zig.moveTo(wandTip);
                for (int i = 1; i <= 6; ++i) {
                    const qreal frac = i / 6.0;
                    const qreal amp = (i == 6) ? 0.0 : ((i % 2 == 0) ? 1.0 : -1.0) * s * 0.09 * std::sin(castT * 24.0 + i);
                    zig.lineTo(wandTip.x() + dx * frac + nx * amp, wandTip.y() + dy * frac + ny * amp);
                }
                p.strokePath(zig, QPen(withAlpha(F_MAGIC_VIOLET, 0.55 * beamFade), s * 0.14, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
                p.strokePath(zig, QPen(withAlpha(F_STAR_GOLD, 0.92 * beamFade), s * 0.055, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));

                if (castT > 0.20) {
                    const qreal v = clamp01((castT - 0.20) / 0.80);
                    const qreal vr = s * (0.35 + 0.52 * v);
                    QRadialGradient g(targetC, vr);
                    g.setColorAt(0.0, withAlpha(F_STAR_GOLD, 0.55 * (1.0 - v)));
                    g.setColorAt(0.55, withAlpha(F_SPARK_SKY, 0.35 * (1.0 - v)));
                    g.setColorAt(1.0, Qt::transparent);
                    p.setPen(Qt::NoPen);
                    p.setBrush(g);
                    p.drawEllipse(targetC, vr, vr);
                    for (int i = 0; i < 12; ++i) {
                        const qreal a = (i * 30.0 + v * 140.0) * kPi / 180.0;
                        const qreal r = s * (0.18 + 0.50 * v);
                        const QPointF sp(targetC.x() + std::cos(a) * r, targetC.y() + std::sin(a) * r);
                        if (i % 3 == 0) {
                            p.setBrush(withAlpha(F_SPARK_SKY, 0.85 * (1.0 - v * 0.5)));
                            p.drawEllipse(sp, s * 0.055, s * 0.055);
                        } else {
                            drawFourPointStar(p, sp, s * 0.12 * (1.0 - v * 0.3), (i % 2 == 0) ? F_STAR_GOLD : F_MAGIC_VIOLET);
                        }
                    }
                }
            }
        } else {
            const qreal u = clamp01((t - 0.56) / 0.44);
            const qreal ease = 1.0 - (1.0 - u) * (1.0 - u);
            const QPointF startPos(fromTl.x() + (toTl.x() - fromTl.x()) * 0.35, fromTl.y() + (toTl.y() - fromTl.y()) * 0.35);
            const QPointF cur(startPos.x() + (toTl.x() - startPos.x()) * ease, startPos.y() + (toTl.y() - startPos.y()) * ease - std::sin(u * kPi) * s * 0.16);
            for (int i = 0; i < 8; ++i) {
                const qreal a = (i * 45.0 + u * 90.0) * kPi / 180.0;
                const qreal r = s * (0.48 * (1.0 - u) + 0.12);
                drawFourPointStar(p, QPointF(targetC.x() + std::cos(a) * r, targetC.y() + std::sin(a) * r), s * 0.09 * (1.0 - u), withAlpha(F_STAR_GOLD, (1.0 - u) * 0.85));
            }
            drawChessPiece(p, attacker, pal, cur, s, 1.0, atkRot, 1.0, FableExpression::Normal);
        }
        break;
    }

    case PieceType::Queen: {
        if (t < 0.34) {
            const qreal u = clamp01(t / 0.34);
            const qreal ease = 1.0 - (1.0 - u) * (1.0 - u);
            const QPointF cur(fromTl.x() + (toTl.x() - fromTl.x()) * ease, fromTl.y() + (toTl.y() - fromTl.y()) * ease - std::sin(u * kPi) * s * 0.24);
            const QPointF cPos(cur.x() + s * 0.5, cur.y() + s * 0.5);
            for (int rIdx = 0; rIdx <= 1; ++rIdx) {
                const QColor col = (rIdx == 0) ? F_STAR_GOLD : F_STAR_CORAL;
                const qreal wave = std::sin(u * 14.0 + rIdx * 2.5) * s * 0.16;
                QPainterPath ribbon;
                ribbon.moveTo(cPos);
                ribbon.quadTo((fromTl.x() + s * 0.5 + cPos.x()) * 0.5, (fromTl.y() + s * 0.5 + cPos.y()) * 0.5 + wave,
                              fromTl.x() + s * 0.5, fromTl.y() + s * 0.5 - wave * 0.5);
                p.strokePath(ribbon, QPen(withAlpha(col, 0.78 * std::sin(u * kPi)), s * 0.06, Qt::SolidLine, Qt::RoundCap));
            }
            drawFableDefenderBrace(p, defender, pal, toTl, s, defRot, dir, u);
            drawChessPiece(p, attacker, pal, cur, s, 1.0, atkRot + dir * 10.0 * std::sin(u * kPi), 1.08, FableExpression::Charging);
        } else if (t < 0.74) {
            const qreal u = clamp01((t - 0.34) / 0.40);
            const qreal bloom = std::sin(u * kPi);
            for (int i = 0; i < 8; ++i) {
                const qreal a = i * 45.0 + u * 90.0;
                const qreal rad = s * (0.28 + 0.44 * u);
                const QColor col = (i % 3 == 0) ? F_STAR_GOLD : ((i % 3 == 1) ? F_STAR_CORAL : F_SPARK_SKY);
                p.save();
                p.translate(targetC);
                p.rotate(a);
                p.setPen(Qt::NoPen);
                p.setBrush(withAlpha(col, 0.48 * bloom));
                p.drawEllipse(QRectF(-s * 0.09, -rad, s * 0.18, rad * 0.78));
                p.restore();
                const qreal spAngle = a * kPi / 180.0;
                drawFourPointStar(p, QPointF(targetC.x() + std::cos(spAngle) * rad, targetC.y() + std::sin(spAngle) * rad), s * 0.12 * bloom, withAlpha(col, 0.92 * bloom));
            }
            drawFableDefenderDefeat(p, u, toTl, attacker, defender, pal, s, defRot, dir);
            drawChessPiece(p, attacker, pal, QPointF(toTl.x(), toTl.y() - bloom * s * 0.14), s, 1.0, atkRot + dir * 360.0 * u, 1.0 + 0.14 * bloom, FableExpression::Charging);
        } else {
            const qreal u = clamp01((t - 0.74) / 0.26);
            const qreal settle = std::sin(u * kPi);
            drawChessPiece(p, attacker, pal, QPointF(toTl.x(), toTl.y() - settle * s * 0.08), s, 1.0, atkRot, 1.0 + 0.06 * settle, FableExpression::Normal);
        }
        break;
    }

    case PieceType::King: {
        if (t < 0.36) {
            const qreal u = clamp01(t / 0.36);
            const qreal strideHop = -std::abs(std::sin(u * kPi * 2.0)) * s * 0.16;
            const QPointF cur(fromTl.x() + (toTl.x() - dir * s * 0.14 - fromTl.x()) * u,
                              fromTl.y() + (toTl.y() - fromTl.y()) * u + strideHop);
            drawFableDefenderBrace(p, defender, pal, toTl, s, defRot, dir, u);
            p.setPen(Qt::NoPen);
            p.setBrush(withAlpha(F_STAR_GOLD, 0.26 * u));
            p.drawEllipse(QPointF(cur.x() + s * 0.5, cur.y() + s * 0.45), s * 0.55 * u, s * 0.55 * u);
            drawChessPiece(p, attacker, pal, cur, s, 1.0, atkRot, 1.0 + 0.10 * u, FableExpression::Charging);
            drawRoyalScepter(p, QPointF(cur.x() + s * 0.5 + dir * s * 0.24, cur.y() + s * 0.48), (dir > 0) ? -1.25 : (-kPi + 1.25), s * 0.52);
        } else if (t < 0.74) {
            const qreal u = clamp01((t - 0.36) / 0.38);
            const qreal slam = std::sin(u * kPi);
            p.setBrush(Qt::NoBrush);
            for (int ring = 0; ring <= 2; ++ring) {
                const qreal rr = s * (0.20 + (0.60 - ring * 0.12) * u);
                p.setPen(QPen(withAlpha((ring == 1) ? F_ROYAL_CRIMSON : F_STAR_GOLD, (1.0 - u) * 0.78), s * (0.065 - ring * 0.015) * (1.0 - u * 0.4)));
                p.drawEllipse(targetC, rr, rr);
            }
            drawFableDefenderDefeat(p, u, toTl, attacker, defender, pal, s, defRot, dir);
            drawChessPiece(p, attacker, pal, toTl, s, 1.0, atkRot + dir * 8.0 * slam, 1.0 + 0.13 * slam, FableExpression::Charging);
            const qreal sAng = (dir > 0) ? (-1.25 + 1.65 * std::min(1.0, u * 1.8)) : (-kPi + 1.25 - 1.65 * std::min(1.0, u * 1.8));
            drawRoyalScepter(p, QPointF(targetC.x() + dir * s * 0.20, targetC.y() + s * 0.04), sAng, s * 0.54);
            for (int i = 0; i < 4; ++i) {
                const qreal a = (i * 90.0 + 45.0) * kPi / 180.0;
                const QPointF pos(targetC.x() + std::cos(a) * s * (0.36 + 0.30 * u), targetC.y() + std::sin(a) * s * (0.36 + 0.30 * u));
                drawFourPointStar(p, pos, s * 0.13 * slam, withAlpha(F_STAR_GOLD, 0.95 * slam));
            }
        } else {
            const qreal u = clamp01((t - 0.74) / 0.26);
            const qreal bounce = std::sin(u * kPi);
            drawChessPiece(p, attacker, pal, QPointF(toTl.x(), toTl.y() - bounce * s * 0.08), s, 1.0, atkRot, 1.0 + 0.06 * bounce, FableExpression::Normal);
            drawFourPointStar(p, QPointF(targetC.x() + dir * s * 0.28, targetC.y() - s * 0.36), s * 0.11 * bounce, F_STAR_GOLD);
        }
        break;
    }

    default: break;
    }
}

// =============================================================================
// 3. MODERN & OMARCHY — Swiss-Horological Architectural Glide & Capture
// =============================================================================

void drawModernSignatureGlide(QPainter &p, qreal progress, QPointF fromTopLeft, QPointF toTopLeft,
                              Piece piece, const TablePalette &pal, qreal s, qreal rotationDeg) {
    const qreal t = clamp01(progress);
    const qreal glide = easeOutQuart(t);
    const bool isKnight = (piece.type == PieceType::Knight);

    const QColor gold = (pal.id == TableId::Omarchy) ? pal.accent : QColor(0xC5, 0xA1, 0x64);
    const QColor goldBright = (pal.id == TableId::Omarchy) ? pal.accentBright : QColor(0xE7, 0xCE, 0x9B);

    const QPointF fromC(fromTopLeft.x() + s * 0.5, fromTopLeft.y() + s * 0.5);
    const QPointF toC(toTopLeft.x() + s * 0.5, toTopLeft.y() + s * 0.5);
    const QPointF curC = modernPos(fromC, toC, glide, isKnight);

    const qreal threadAlpha = (1.0 - t * t) * 0.65;
    if (threadAlpha > 0.01) {
        const qreal tailU = std::max(0.0, glide - 0.58);
        const int segs = isKnight ? 8 : 1;
        for (int i = 0; i < segs; ++i) {
            const qreal u0 = tailU + (glide - tailU) * (i / static_cast<qreal>(segs));
            const qreal u1 = tailU + (glide - tailU) * ((i + 1) / static_cast<qreal>(segs));
            strokeLine(p, withAlpha(gold, threadAlpha * ((i + 1) / static_cast<qreal>(segs))), modernPos(fromC, toC, u0, isKnight), modernPos(fromC, toC, u1, isKnight), 1.6);
        }
        p.setPen(Qt::NoPen);
        p.setBrush(withAlpha(goldBright, threadAlpha * 0.55));
        p.drawEllipse(fromC, 2.4, 2.4);
    }

    if (t > 0.30) {
        const qreal lt = clamp01((t - 0.30) / 0.70);
        const qreal lockEase = easeOutQuart(lt);
        const qreal lockAlpha = clamp01(std::sin(lt * kPi)) * 0.75;
        drawCornerBrackets(p, toC, s * (0.49 - 0.06 * lockEase), s * 0.14, withAlpha(goldBright, lockAlpha), 1.55);
    }

    drawChessPiece(p, piece, pal, QPointF(curC.x() - s * 0.5, curC.y() - s * 0.5), s, 1.0, rotationDeg, 1.0 + 0.036 * std::sin(t * kPi));
}

void drawModernCaptureFull(QPainter &p, qreal progress, QPointF fromTopLeft, QPointF toTopLeft,
                           QPointF captureSquareTopLeft, Piece attacker, Piece defender,
                           const TablePalette &pal, qreal s,
                           qreal attackerRotationBase, qreal defenderRotationBase) {
    const qreal t = clamp01(progress);
    const bool isKnight = (attacker.type == PieceType::Knight);
    const QColor gold = (pal.id == TableId::Omarchy) ? pal.accent : QColor(0xC5, 0xA1, 0x64);
    const QColor goldBright = (pal.id == TableId::Omarchy) ? pal.accentBright : QColor(0xE7, 0xCE, 0x9B);
    const QColor alabaster = (pal.id == TableId::Omarchy && !pal.isDark) ? pal.ink : QColor(0xF4, 0xF1, 0xEA);

    const QPointF fromC(fromTopLeft.x() + s * 0.5, fromTopLeft.y() + s * 0.5);
    const QPointF toC(toTopLeft.x() + s * 0.5, toTopLeft.y() + s * 0.5);
    const QPointF capC(captureSquareTopLeft.x() + s * 0.5, captureSquareTopLeft.y() + s * 0.5);

    const qreal approachRaw = clamp01(t / 0.38);
    const qreal approach = easeInOutCubic(approachRaw);
    const QPointF curC = (t < 0.38) ? modernPos(fromC, toC, approach, isKnight) : toC;

    const qreal lineFade = 1.0 - clamp01((t - 0.28) / 0.30);
    if (lineFade > 0.01 && approach > 0.02) {
        const int segs = isKnight ? 12 : 6;
        for (int i = 0; i < segs; ++i) {
            const qreal u0 = approach * (i / static_cast<qreal>(segs));
            const qreal u1 = approach * ((i + 1) / static_cast<qreal>(segs));
            strokeLine(p, withAlpha(gold, 0.58 * lineFade * ((i + 1) / static_cast<qreal>(segs))),
                       modernPos(fromC, toC, u0, isKnight), modernPos(fromC, toC, u1, isKnight), 2.0);
        }
        const qreal dist = std::hypot(toC.x() - fromC.x(), toC.y() - fromC.y());
        if (!isKnight && dist > s * 1.1) {
            const qreal nx = -(toC.y() - fromC.y()) / dist;
            const qreal ny = (toC.x() - fromC.x()) / dist;
            for (int tick = 1; tick <= 3; ++tick) {
                const qreal tu = tick * 0.25;
                if (tu <= approach) {
                    const QPointF pt = modernPos(fromC, toC, tu, false);
                    strokeLine(p, withAlpha(goldBright, 0.42 * lineFade), QPointF(pt.x() - nx * 4.0, pt.y() - ny * 4.0), QPointF(pt.x() + nx * 4.0, pt.y() + ny * 4.0), 1.2);
                }
            }
        }
    }

    if (t > 0.34) {
        const qreal ct = clamp01((t - 0.34) / 0.66);
        const qreal cEase = easeOutQuart(ct);
        const qreal cFade = (1.0 - ct) * (1.0 - ct);

        const qreal flashAlpha = (1.0 - clamp01(ct / 0.40)) * 0.32;
        if (flashAlpha > 0.01) {
            const qreal flashR = s * (0.45 + 0.62 * cEase);
            QRadialGradient g(capC, flashR);
            g.setColorAt(0.0, withAlpha(goldBright, flashAlpha));
            g.setColorAt(0.5, withAlpha(gold, flashAlpha * 0.35));
            g.setColorAt(1.0, Qt::transparent);
            p.setPen(Qt::NoPen);
            p.setBrush(g);
            p.drawEllipse(capC, flashR, flashR);
        }

        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlpha(goldBright, 0.72 * cFade), std::max(0.8, 2.1 * (1.0 - ct * 0.55))));
        p.drawEllipse(capC, s * (0.30 + 0.68 * cEase), s * (0.30 + 0.68 * cEase));
        p.setPen(QPen(withAlpha(gold, 0.34 * cFade), 1.0));
        p.drawEllipse(capC, s * (0.42 + 0.88 * cEase), s * (0.42 + 0.88 * cEase));

        p.save();
        p.translate(capC);
        p.rotate(45.0 * cEase);
        drawDiamondFacet(p, QPointF(0, 0), s * (0.34 + 0.42 * cEase), withAlpha(gold, 0.54 * cFade), 1.4);
        p.restore();

        const qreal tickInner = s * (0.32 + 0.36 * cEase);
        const qreal tickLen = s * (0.20 * (1.0 - ct * 0.65));
        for (int k = 0; k < 4; ++k) {
            const qreal a = (k * 90.0 + 45.0) * kPi / 180.0;
            const qreal dx = std::cos(a), dy = std::sin(a);
            strokeLine(p, withAlpha(alabaster, 0.55 * cFade),
                       QPointF(capC.x() + dx * tickInner, capC.y() + dy * tickInner),
                       QPointF(capC.x() + dx * (tickInner + tickLen), capC.y() + dy * (tickInner + tickLen)), 1.4, Qt::SquareCap);
        }
    }

    const qreal defT = clamp01((t - 0.34) / 0.36);
    const qreal defAlpha = 1.0 - defT * defT;
    if (defAlpha > 0.015) {
        drawChessPiece(p, defender, pal, captureSquareTopLeft, s, defAlpha, defenderRotationBase, 1.0 - 0.16 * defT);
    }

    const qreal settleT = clamp01((t - 0.38) / 0.32);
    const qreal pieceScale = (t < 0.38) ? (1.0 + 0.055 * std::sin(approachRaw * kPi)) : (1.0 + 0.025 * std::sin(settleT * kPi) * (1.0 - settleT));
    drawChessPiece(p, attacker, pal, QPointF(curC.x() - s * 0.5, curC.y() - s * 0.5), s, 1.0, attackerRotationBase, pieceScale);

    if (t >= 0.38 && t <= 0.90) {
        const qreal bt = clamp01((t - 0.38) / 0.52);
        drawCornerBrackets(p, toC, s * (0.50 - 0.08 * easeOutQuart(bt)), s * 0.16, withAlpha(goldBright, clamp01(std::sin(bt * kPi)) * 0.85), 1.8);
    }

    if (t > 0.36) {
        const qreal ft = clamp01((t - 0.36) / 0.64);
        const qreal fEase = easeOutQuart(ft);
        const qreal fAlpha = (1.0 - ft) * (1.0 - ft * 0.4);
        if (fAlpha > 0.01) {
            for (int i = 0; i < 8; ++i) {
                const qreal a = i * (kPi / 4.0);
                const qreal radial = s * (0.28 + ((i % 2 == 0) ? 0.78 : 0.56) * fEase);
                const qreal r = s * ((i % 2 == 0) ? 0.052 : 0.036) * (1.0 - ft * 0.45);
                drawDiamondFacet(p, QPointF(capC.x() + std::cos(a) * radial, capC.y() + std::sin(a) * radial), r,
                                 withAlpha((i % 2 == 0) ? goldBright : alabaster, 0.88 * fAlpha));
            }
        }
    }
}

// =============================================================================
// 4. WALNUT — 1849 Collector Staunton Weighted Glide & OTB Parlor Sweep Capture
// =============================================================================

void drawWalnutSignatureGlide(QPainter &p, qreal progress, QPointF fromTopLeft, QPointF toTopLeft,
                              Piece piece, const TablePalette &pal, qreal s, qreal rotationDeg) {
    const qreal t = clamp01(progress);
    const qreal travel = easeInOutCubic(clamp01(t / 0.88));
    const qreal liftPhase = clamp01(std::sin(clamp01(t / 0.88) * kPi));

    const QPointF fromC(fromTopLeft.x() + s * 0.5, fromTopLeft.y() + s * 0.5);
    const QPointF toC(toTopLeft.x() + s * 0.5, toTopLeft.y() + s * 0.5);
    const qreal dx = toC.x() - fromC.x(), dy = toC.y() - fromC.y();
    const QPointF baseC(fromC.x() + dx * travel, fromC.y() + dy * travel);
    const qreal maxLift = (piece.type == PieceType::Knight) ? s * 0.28
        : ((piece.type == PieceType::Queen || piece.type == PieceType::King) ? s * 0.14 : s * 0.115);
    const qreal liftPx = maxLift * liftPhase;

    if (t > 0.64) {
        const qreal st = clamp01((t - 0.64) / 0.36);
        const qreal sEase = easeOutCubic(st);
        const qreal sFade = (1.0 - st) * (1.0 - st);
        const qreal r = s * (0.28 + 0.36 * sEase);
        QRadialGradient g(toC, r);
        g.setColorAt(0.0, withAlpha(WN_CANDLE, 0.20 * sFade));
        g.setColorAt(1.0, Qt::transparent);
        p.setPen(Qt::NoPen);
        p.setBrush(g);
        p.drawEllipse(toC, r, r);
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlpha(WN_BRASS, 0.28 * sFade), 1.6));
        p.drawEllipse(toC, s * (0.24 + 0.34 * sEase), s * (0.24 + 0.34 * sEase));
    }

    const qreal shadowAlpha = 0.28 * (0.45 + 0.55 * liftPhase);
    const qreal shW = s * (0.56 + 0.10 * liftPhase), shH = s * (0.18 + 0.05 * liftPhase);
    p.setPen(Qt::NoPen);
    p.setBrush(withAlpha(WN_SHADOW, shadowAlpha));
    p.drawEllipse(QRectF(baseC.x() - shW * 0.5 + liftPx * 0.36, baseC.y() + s * 0.28 + liftPx * 0.18 - shH * 0.5, shW, shH));

    const qreal leanDir = (dx > 2.0) ? 1.0 : ((dx < -2.0) ? -1.0 : 0.0);
    const qreal leanDeg = leanDir * 3.4 * liftPhase;
    const qreal settleScale = (t < 0.88)
        ? (1.0 + ((piece.type == PieceType::Knight) ? 0.095 : 0.062) * liftPhase)
        : (1.0 - 0.014 * std::sin(((t - 0.88) / 0.12) * kPi));
    drawChessPiece(p, piece, pal, QPointF(baseC.x() - s * 0.5, baseC.y() - s * 0.5 - liftPx), s, 1.0, rotationDeg + leanDeg, settleScale);
}

void drawWalnutCaptureFull(QPainter &p, qreal progress, QPointF fromTopLeft, QPointF toTopLeft,
                           QPointF captureSquareTopLeft, Piece attacker, Piece defender,
                           const TablePalette &pal, qreal s,
                           qreal attackerRotationBase, qreal defenderRotationBase) {
    const qreal t = clamp01(progress);
    const QPointF fromC(fromTopLeft.x() + s * 0.5, fromTopLeft.y() + s * 0.5);
    const QPointF toC(toTopLeft.x() + s * 0.5, toTopLeft.y() + s * 0.5);
    const QPointF capC(captureSquareTopLeft.x() + s * 0.5, captureSquareTopLeft.y() + s * 0.5);

    const qreal dx = toC.x() - fromC.x(), dy = toC.y() - fromC.y();
    const qreal dist = std::max(1.0, std::hypot(dx, dy));
    const qreal ux = dx / dist, uy = dy / dist;
    const qreal sweepSign = (dx >= 0.0) ? 1.0 : -1.0;

    const qreal advRaw = clamp01(t / 0.40);
    const qreal adv = easeInOutCubic(advRaw);
    const qreal liftPhase = clamp01(std::sin(advRaw * kPi));
    const qreal maxLift = (attacker.type == PieceType::Knight) ? s * 0.32 : s * 0.16;
    const qreal liftPx = (t < 0.40) ? (maxLift * liftPhase) : 0.0;
    const QPointF curC = (t < 0.40) ? QPointF(fromC.x() + dx * adv, fromC.y() + dy * adv) : toC;

    const qreal trailFade = (1.0 - clamp01((t - 0.34) / 0.32)) * 0.55;
    if (trailFade > 0.01 && adv > 0.03) {
        strokeLine(p, withAlpha(WN_BRASS, 0.24 * trailFade), fromC, curC, s * 0.12);
        strokeLine(p, withAlpha(WN_CANDLE, 0.18 * trailFade), fromC, curC, s * 0.04);
    }

    if (t > 0.37) {
        const qreal kt = clamp01((t - 0.37) / 0.59);
        const qreal kEase = easeOutCubic(kt);
        const qreal kFade = (1.0 - kt) * (1.0 - kt);
        const qreal glowR = s * (0.42 + 0.72 * kEase);
        QRadialGradient g(capC, glowR);
        g.setColorAt(0.0, withAlpha(WN_CANDLE, 0.30 * kFade));
        g.setColorAt(0.55, withAlpha(WN_BRASS, 0.14 * kFade));
        g.setColorAt(1.0, Qt::transparent);
        p.setPen(Qt::NoPen);
        p.setBrush(g);
        p.drawEllipse(capC, glowR, glowR);

        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlpha(WN_BRASS, 0.62 * kFade), std::max(0.8, 2.3 * (1.0 - kt * 0.5))));
        p.drawEllipse(capC, s * (0.28 + 0.58 * kEase), s * (0.28 + 0.58 * kEase));
        if (kt > 0.12) {
            const qreal kt2 = clamp01((kt - 0.12) / 0.88);
            const qreal kEase2 = easeOutCubic(kt2);
            p.setPen(QPen(withAlpha(WN_CREAM, 0.30 * (1.0 - kt2) * (1.0 - kt2)), 1.2));
            p.drawEllipse(capC, s * (0.22 + 0.72 * kEase2), s * (0.22 + 0.72 * kEase2));
        }
    }

    const qreal sweepT = clamp01((t - 0.36) / 0.54);
    const qreal defAlpha = (t < 0.36) ? 1.0 : (1.0 - sweepT * sweepT);
    if (defAlpha > 0.015) {
        const qreal slideEase = easeOutCubic(sweepT);
        const qreal slideDist = s * 0.68 * slideEase;
        const qreal defX = captureSquareTopLeft.x() + ux * slideDist;
        const qreal defY = captureSquareTopLeft.y() + uy * slideDist + s * 0.06 * slideEase;
        const qreal tipDeg = sweepSign * 74.0 * easeOutCubic(clamp01(sweepT * 1.15));
        if (sweepT > 0.02) {
            p.setPen(Qt::NoPen);
            p.setBrush(withAlpha(WN_SHADOW, 0.24 * defAlpha));
            p.drawEllipse(QRectF(defX + s * 0.5 - s * 0.32, defY + s * 0.5 + s * 0.22, s * 0.64, s * 0.18));
        }
        drawChessPiece(p, defender, pal, QPointF(defX, defY), s, defAlpha, defenderRotationBase + tipDeg, 1.0 - 0.08 * sweepT);
    }

    const qreal shadowAlpha = (t < 0.42) ? (0.30 * (0.45 + 0.55 * liftPhase)) : (0.16 * (1.0 - clamp01((t - 0.42) / 0.25)));
    if (shadowAlpha > 0.01) {
        const qreal shW = s * (0.58 + 0.12 * liftPhase), shH = s * (0.19 + 0.05 * liftPhase);
        p.setPen(Qt::NoPen);
        p.setBrush(withAlpha(WN_SHADOW, shadowAlpha));
        p.drawEllipse(QRectF(curC.x() - shW * 0.5 + liftPx * 0.36, curC.y() + s * 0.28 + liftPx * 0.18 - shH * 0.5, shW, shH));
    }

    const qreal settleT = clamp01((t - 0.40) / 0.24);
    qreal attackerScale = 1.0;
    if (t < 0.40) attackerScale = 1.0 + ((attacker.type == PieceType::Knight) ? 0.11 : 0.075) * liftPhase;
    else if (settleT < 0.45) attackerScale = 1.0 - 0.028 * std::sin((settleT / 0.45) * kPi);
    else attackerScale = 1.0 + 0.012 * std::sin(((settleT - 0.45) / 0.55) * kPi);
    const qreal leanDeg = (t < 0.40) ? (sweepSign * 5.2 * liftPhase) : 0.0;
    drawChessPiece(p, attacker, pal, QPointF(curC.x() - s * 0.5, curC.y() - s * 0.5 - liftPx), s, 1.0, attackerRotationBase + leanDeg, attackerScale);

    if (t > 0.38) {
        const qreal mt = clamp01((t - 0.38) / 0.62);
        const qreal mEase = easeOutCubic(mt);
        const qreal mFade = clamp01(std::sin(std::min(0.99, mt) * kPi));
        if (mFade > 0.01) {
            const qreal baseAngle = std::atan2(dy, dx);
            p.setPen(Qt::NoPen);
            for (int i = 0; i < 10; ++i) {
                const qreal a = baseAngle + (i - 4.5) * 0.58;
                const qreal spread = s * (0.24 + (0.48 + (i % 3) * 0.16) * mEase);
                const qreal mx = capC.x() + std::cos(a) * spread + std::sin(mt * 4.2 + i) * s * 0.06;
                const qreal my = capC.y() + std::sin(a) * spread - s * (0.26 + (i % 3) * 0.08) * mEase;
                const qreal r = s * (0.026 + (i % 3) * 0.010) * (1.0 - mt * 0.35);
                p.setBrush(withAlpha((i % 2 == 0) ? WN_CANDLE : WN_CREAM, 0.78 * mFade));
                p.drawEllipse(QPointF(mx, my), r, r);
            }
        }
    }
}

} // namespace reti
