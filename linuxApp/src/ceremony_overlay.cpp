#include "ceremony_overlay.h"
#include "chess.h"
#include "piece_painter.h"
#include "ronin_fight.h"
#include "tables.h"
#include "theme.h"

#include <QLinearGradient>
#include <QPainter>
#include <QPainterPath>
#include <QRadialGradient>

#include <algorithm>
#include <cmath>

namespace {

constexpr qreal kPi = 3.14159265358979323846;

inline qreal clamp01(qreal v) { return std::clamp(v, 0.0, 1.0); }

inline QColor withAlpha(QColor c, qreal a) {
    c.setAlphaF(std::clamp(a, 0.0, 1.0));
    return c;
}

void strokeLine(QPainter &p, QColor col, QPointF a, QPointF b, qreal w, Qt::PenCapStyle cap = Qt::RoundCap) {
    p.setPen(QPen(col, w, Qt::SolidLine, cap, Qt::RoundJoin));
    p.drawLine(a, b);
}

void drawArcCompose(QPainter &p, const QRectF &r, qreal startDeg, qreal sweepDeg, QColor col, qreal w, Qt::PenCapStyle cap = Qt::RoundCap) {
    p.setBrush(Qt::NoBrush);
    p.setPen(QPen(col, w, Qt::SolidLine, cap));
    p.drawArc(r, static_cast<int>(std::lround(-startDeg * 16.0)), static_cast<int>(std::lround(-sweepDeg * 16.0)));
}

void drawDiamond(QPainter &p, QPointF c, qreal r, QColor col) {
    if (r <= 0.5) return;
    QPainterPath path;
    path.moveTo(c.x(), c.y() - r);
    path.lineTo(c.x() + r, c.y());
    path.lineTo(c.x(), c.y() + r);
    path.lineTo(c.x() - r, c.y());
    path.closeSubpath();
    p.fillPath(path, col);
}

void drawStar8(QPainter &p, QPointF c, qreal radius, QColor col) {
    QPainterPath path;
    for (int i = 0; i < 8; ++i) {
        const qreal r = (i % 2 == 0) ? radius : radius * 0.42;
        const qreal a = i * (kPi / 4.0);
        const QPointF pt(c.x() + std::cos(a) * r, c.y() + std::sin(a) * r);
        if (i == 0) path.moveTo(pt); else path.lineTo(pt);
    }
    path.closeSubpath();
    p.fillPath(path, col);
}

void drawOctagon(QPainter &p, QPointF c, qreal radius, qreal angleDeg, QColor col, qreal sw) {
    if (radius <= 1.0) return;
    QPainterPath path;
    const qreal rot = angleDeg * kPi / 180.0;
    for (int i = 0; i < 8; ++i) {
        const qreal a = rot + i * (kPi / 4.0);
        const QPointF pt(c.x() + std::cos(a) * radius, c.y() + std::sin(a) * radius);
        if (i == 0) path.moveTo(pt); else path.lineTo(pt);
    }
    path.closeSubpath();
    p.strokePath(path, QPen(col, sw));
}

void drawCloudPuff(QPainter &p, QPointF c, qreal r, QColor col) {
    p.setPen(Qt::NoPen);
    p.setBrush(col);
    p.drawEllipse(QPointF(c.x() - r * 0.58, c.y() + r * 0.14), r * 0.76, r * 0.76);
    p.drawEllipse(QPointF(c.x(), c.y() - r * 0.08), r, r);
    p.drawEllipse(QPointF(c.x() + r * 0.62, c.y() + r * 0.16), r * 0.72, r * 0.72);
}

void drawBalancedPair(QPainter &p, qreal cx, qreal cy, qreal unit, reti::PieceType pt, const reti::TablePalette &pal) {
    const qreal sz = unit * 0.84;
    reti::drawChessPiece(p, {reti::Side::White, pt}, pal, QPointF(cx - sz * 1.02, cy - sz * 0.46), sz);
    reti::drawChessPiece(p, {reti::Side::Black, pt}, pal, QPointF(cx + sz * 0.02, cy - sz * 0.46), sz);
}

// =============================================================================
// GAME END OVERLAYS (Modern/Omarchy, Washi, Walnut, Fable, Ronin)
// =============================================================================

void drawModernGameEnd(QPainter &p, qreal w, qreal h, qreal t, const QString &kind, reti::Side side, const reti::TablePalette &pal, bool isCm) {
    const qreal cx = w * 0.5, cy = h * 0.42;
    const qreal unit = std::min(w, h) * 0.28;
    const qreal e0 = clamp01(t / 0.45);
    const qreal ease = 1.0 - (1.0 - e0) * (1.0 - e0);

    if (kind == "victory") {
        const qreal flash = 1.0 - clamp01(t / (isCm ? 0.34 : 0.24));
        if (flash > 0.0) {
            p.setPen(Qt::NoPen);
            p.setBrush(withAlpha(pal.accentBright, (isCm ? 0.34 : 0.22) * flash));
            const qreal fr = unit * (0.4 + (1.0 - flash) * 1.45);
            p.drawEllipse(QPointF(cx, cy), fr, fr);
        }
        const int rays = isCm ? 28 : 20;
        for (int i = 0; i < rays; ++i) {
            const qreal a = (i / static_cast<qreal>(rays)) * 2.0 * kPi + t * 0.48;
            const qreal r0 = unit * 0.38, r1 = unit * (0.90 + 0.62 * ease);
            strokeLine(p, withAlpha(pal.accent, (0.20 + 0.18 * (i % 2)) * ease),
                       QPointF(cx + std::cos(a) * r0, cy + std::sin(a) * r0),
                       QPointF(cx + std::cos(a) * r1, cy + std::sin(a) * r1), (i % 2 == 0) ? 2.6 : 1.2);
        }
        drawOctagon(p, QPointF(cx, cy), unit * 0.84 * ease, t * 22.0, withAlpha(pal.accent, 0.54 * ease), 2.0);
        if (isCm) drawOctagon(p, QPointF(cx, cy), unit * 1.08 * ease, -t * 16.0, withAlpha(pal.accentBright, 0.36 * ease), 1.4);
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlpha(pal.accent, 0.78 * ease), 3.0));
        p.drawEllipse(QPointF(cx, cy), unit * 0.72 * ease, unit * 0.72 * ease);
        p.setPen(QPen(withAlpha(pal.accentBright, 0.40 * ease), 1.5));
        p.drawEllipse(QPointF(cx, cy), unit * 0.96 * ease, unit * 0.96 * ease);
        const int dias = isCm ? 18 : 12;
        for (int i = 0; i < dias; ++i) {
            const qreal a = i * 0.42 + t * 1.5;
            const qreal d = unit * (0.48 + 0.68 * t);
            drawDiamond(p, QPointF(cx + std::cos(a) * d, cy + std::sin(a) * d), 6.5 * (1.0 - t * 0.35), withAlpha(pal.accentBright, 0.88 * (1.0 - t * 0.35)));
        }
        if (isCm) {
            const qreal fall = clamp01((t - 0.12) / 0.36);
            const qreal fSz = unit * 0.76;
            reti::drawChessPiece(p, {reti::opposite(side), reti::PieceType::King}, pal,
                                 QPointF(cx + unit * (0.30 + 0.18 * fall) - fSz * 0.5, cy + unit * 0.24 - fSz * 0.5),
                                 fSz, 0.52 * (1.0 - t * 0.25), 86.0 * fall);
        }
        const qreal pieceSz = unit * (isCm ? 1.12 : 1.04);
        reti::drawChessPiece(p, {side, reti::PieceType::King}, pal,
                             QPointF(cx - pieceSz * 0.5 - (isCm ? unit * 0.12 : 0.0), cy - pieceSz * 0.5 - std::sin(t * kPi) * 16.0), pieceSz);
    } else if (kind == "defeat") {
        const qreal tilt = ease * 78.0, split = ease * 14.0, r = unit * 0.72;
        drawArcCompose(p, QRectF(cx - r + split, cy - r, r * 2.0, r * 2.0), 25.0 + t * 35.0, 130.0, withAlpha(pal.muted, 0.55), 2.2);
        drawArcCompose(p, QRectF(cx - r - split, cy - r, r * 2.0, r * 2.0), 205.0 - t * 30.0, 115.0, withAlpha(pal.muted, 0.38), 1.8);
        const qreal pieceSz = unit * 0.96;
        reti::drawChessPiece(p, {reti::opposite(side), reti::PieceType::King}, pal, QPointF(cx - pieceSz * 0.5, cy - pieceSz * 0.48), pieceSz, 1.0, tilt);
    } else {
        const qreal r = unit * 0.76 * ease;
        drawArcCompose(p, QRectF(cx - r, cy - r, r * 2.0, r * 2.0), -90.0 + t * 60.0, 155.0, withAlpha(pal.accent, 0.75), 2.8);
        drawArcCompose(p, QRectF(cx - r, cy - r, r * 2.0, r * 2.0), 90.0 - t * 60.0, 155.0, withAlpha(pal.inkSoft, 0.55), 2.8);
        strokeLine(p, withAlpha(pal.accent, 0.55 * ease), QPointF(cx - unit * 0.72 * ease, cy + unit * 0.46), QPointF(cx + unit * 0.72 * ease, cy + unit * 0.46), 2.2);
        drawBalancedPair(p, cx, cy, unit, reti::PieceType::King, pal);
    }
}

void drawWashiGameEnd(QPainter &p, qreal w, qreal h, qreal t, const QString &kind, reti::Side side, const reti::TablePalette &pal, bool isCm) {
    const qreal cx = w * 0.5, cy = h * 0.42;
    const qreal unit = std::min(w, h) * 0.28;
    const QColor sumi(0x24, 0x21, 0x1E), vermilion(0xB3, 0x30, 0x2A), gold(0x9C, 0x76, 0x38), leaf(0xC2, 0x9B, 0x59);

    if (kind == "victory") {
        const qreal rawSweep = clamp01((t - 0.04) / (isCm ? 0.44 : 0.48));
        const qreal sweep = (1.0 - std::pow(1.0 - rawSweep, 3.0)) * 340.0;
        const qreal r = unit * (isCm ? 0.90 : 0.84);
        p.setBrush(Qt::NoBrush);
        for (int ring = 0; ring <= 1; ++ring) {
            const qreal rt = clamp01((t - ring * 0.16) / 0.84);
            if (rt > 0.0) {
                const qreal re = 1.0 - std::pow(1.0 - rt, 3.0);
                p.setPen(QPen(withAlpha(gold, 0.24 * (1.0 - rt)), 2.0));
                p.drawEllipse(QPointF(cx, cy), r * (0.65 + 0.85 * re), r * (0.65 + 0.85 * re));
            }
        }
        drawArcCompose(p, QRectF(cx - r, cy - r, r * 2.0, r * 2.0), -108.0, sweep, withAlpha(sumi, 0.88), isCm ? 16.0 : 13.0);
        drawArcCompose(p, QRectF(cx - r + 5.0, cy - r + 5.0, (r - 5.0) * 2.0, (r - 5.0) * 2.0), -102.0, sweep * 0.9, withAlpha(sumi, 0.28), 5.5);

        const int flecks = isCm ? 28 : 18;
        for (int i = 0; i < flecks; ++i) {
            const qreal fx = cx + std::cos(i * 1.9 + t * 0.95) * unit * (0.45 + (i % 4) * 0.24);
            const qreal fy = cy + std::sin(i * 2.1 - t * 0.82) * unit * (0.35 + (i % 3) * 0.26);
            p.save(); p.translate(fx, fy); p.rotate(t * 85.0 + i * 35.0);
            p.fillRect(QRectF(-4.5, -4.5, 9.0, 9.0), withAlpha(leaf, 0.74));
            p.restore();
        }
        if (isCm) {
            const qreal bow = clamp01((t - 0.16) / 0.34);
            const qreal fSz = unit * 0.74;
            reti::drawChessPiece(p, {reti::opposite(side), reti::PieceType::King}, pal,
                                 QPointF(cx + unit * 0.42 - fSz * 0.5, cy + unit * 0.20 - fSz * 0.5), fSz, 0.52, 76.0 * bow);
        }
        const qreal pieceSz = unit * (isCm ? 1.08 : 1.02);
        reti::drawChessPiece(p, {side, reti::PieceType::King}, pal, QPointF(cx - pieceSz * 0.5 - (isCm ? unit * 0.10 : 0.0), cy - pieceSz * 0.5), pieceSz);

        const qreal sealT = clamp01((t - 0.34) / 0.16);
        if (sealT > 0.0) {
            const qreal sz = unit * 0.30 * (1.6 - 0.6 * sealT);
            const qreal sealCx = cx + unit * 0.66, sealCy = cy - unit * 0.50;
            const qreal sx = sealCx - sz * 0.5, sy = sealCy - sz * 0.5;
            if (sealT > 0.85) {
                const qreal rip = clamp01((t - 0.48) / 0.25);
                p.setBrush(Qt::NoBrush);
                p.setPen(QPen(withAlpha(vermilion, 0.42 * (1.0 - rip)), 2.4));
                p.drawEllipse(QPointF(sealCx, sealCy), sz * (0.65 + rip * 0.55), sz * (0.65 + rip * 0.55));
            }
            p.setPen(Qt::NoPen);
            p.setBrush(withAlpha(vermilion, 0.94 * sealT));
            p.drawRoundedRect(QRectF(sx, sy, sz, sz), 5.0, 5.0);
            const QColor inkW = withAlpha(QColor(0xF5, 0xF0, 0xE6), 0.88 * sealT);
            p.setBrush(Qt::NoBrush);
            p.setPen(QPen(inkW, 2.0));
            p.drawRoundedRect(QRectF(sx + 4.5, sy + 4.5, sz - 9.0, sz - 9.0), 3.0, 3.0);
            strokeLine(p, inkW, QPointF(sx + sz * 0.30, sy + sz * 0.34), QPointF(sx + sz * 0.70, sy + sz * 0.34), 2.2);
            strokeLine(p, inkW, QPointF(sx + sz * 0.50, sy + sz * 0.28), QPointF(sx + sz * 0.50, sy + sz * 0.72), 2.2);
            strokeLine(p, inkW, QPointF(sx + sz * 0.32, sy + sz * 0.64), QPointF(sx + sz * 0.68, sy + sz * 0.56), 2.0);
        }
    } else if (kind == "defeat") {
        const qreal bow = clamp01(t / 0.45) * 28.0;
        const qreal pieceSz = unit * 0.96;
        reti::drawChessPiece(p, {reti::opposite(side), reti::PieceType::King}, pal, QPointF(cx - pieceSz * 0.5, cy - pieceSz * 0.48), pieceSz, 1.0, bow);
        p.setPen(Qt::NoPen);
        p.setBrush(withAlpha(vermilion, 0.78));
        for (int i = 0; i < 10; ++i) {
            const qreal lx = cx - unit * 1.05 + std::fmod(t * 0.95 + i * 0.13, 1.2) * unit * 2.0 + std::sin(t * 8.0 + i) * 24.0;
            const qreal ly = cy - unit * 0.95 + std::fmod(t * 0.85 + i * 0.17, 1.15) * unit * 1.85;
            p.save(); p.translate(lx, ly); p.rotate(t * 220.0 + i * 44.0);
            p.drawEllipse(QRectF(-9.0, -4.5, 18.0, 9.0));
            p.restore();
        }
    } else {
        const qreal sweep = clamp01(t / 0.42) * 165.0;
        const qreal r = unit * 0.82;
        drawArcCompose(p, QRectF(cx - r, cy - r, r * 2.0, r * 2.0), -90.0, sweep, withAlpha(sumi, 0.72), 8.0);
        drawArcCompose(p, QRectF(cx - r, cy - r, r * 2.0, r * 2.0), 90.0, sweep, withAlpha(gold, 0.72), 8.0);
        drawBalancedPair(p, cx, cy, unit, reti::PieceType::Knight, pal);
    }
}

void drawWalnutGameEnd(QPainter &p, qreal w, qreal h, qreal t, const QString &kind, reti::Side side, const reti::TablePalette &pal, bool isCm) {
    const qreal cx = w * 0.5, cy = h * 0.42;
    const qreal unit = std::min(w, h) * 0.28;
    const qreal ease = clamp01(t / 0.40);

    if (kind == "victory") {
        QRadialGradient g(QPointF(cx, cy), unit * 1.55);
        g.setColorAt(0.0, withAlpha(pal.accent, (isCm ? 0.44 : 0.34) * ease));
        g.setColorAt(1.0, Qt::transparent);
        p.setPen(Qt::NoPen);
        p.setBrush(g);
        p.drawEllipse(QPointF(cx, cy), unit * 1.55, unit * 1.55);

        const int embers = isCm ? 40 : 28;
        for (int i = 0; i < embers; ++i) {
            const qreal drift = std::fmod(t * 1.35 + i * 0.11, 1.0);
            const qreal ex = cx + std::sin(i * 2.5 + t * 3.4) * unit * 1.25;
            const qreal ey = cy + unit * 0.92 - drift * unit * 2.1;
            const qreal a = clamp01(std::sin(drift * kPi)) * 0.82;
            p.setBrush(withAlpha(QColor(0xF3, 0xC6, 0x77), a));
            const qreal r = 2.5 + (i % 3) * 1.5;
            p.drawEllipse(QPointF(ex, ey), r, r);
        }
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlpha(pal.accent, 0.82 * ease), 3.4));
        p.drawEllipse(QPointF(cx, cy), unit * 0.82 * ease, unit * 0.82 * ease);
        p.setPen(QPen(withAlpha(pal.accentBright, 0.46 * ease), 1.8));
        p.drawEllipse(QPointF(cx, cy), unit * 0.94 * ease, unit * 0.94 * ease);
        for (int k = 0; k < 4; ++k) {
            const qreal ka = k * kPi * 0.5;
            drawDiamond(p, QPointF(cx + std::cos(ka) * unit * 0.88 * ease, cy + std::sin(ka) * unit * 0.88 * ease), 6.0 * ease, withAlpha(pal.accentBright, 0.92));
        }
        if (isCm) {
            const qreal tableY = cy + unit * 0.48;
            strokeLine(p, pal.accentHairline, QPointF(cx - unit * 1.2, tableY), QPointF(cx + unit * 1.2, tableY), 3.0);
            const qreal roll = clamp01((t - 0.12) / 0.36);
            const qreal fSz = unit * 0.78;
            reti::drawChessPiece(p, {reti::opposite(side), reti::PieceType::King}, pal,
                                 QPointF(cx + unit * (0.28 + 0.22 * roll) - fSz * 0.5, tableY - fSz * 0.82), fSz, 0.78, 88.0 * roll);
        }
        const qreal pieceSz = unit * (isCm ? 1.10 : 1.06);
        reti::drawChessPiece(p, {side, reti::PieceType::King}, pal, QPointF(cx - pieceSz * 0.5 - (isCm ? unit * 0.14 : 0.0), cy - pieceSz * 0.5), pieceSz);
    } else if (kind == "defeat") {
        const qreal tableY = cy + unit * 0.42;
        strokeLine(p, pal.accentHairline, QPointF(cx - unit * 1.1, tableY), QPointF(cx + unit * 1.1, tableY), 3.0);
        const qreal roll = clamp01((t - 0.10) / 0.55);
        const qreal pieceSz = unit * 0.96;
        reti::drawChessPiece(p, {reti::opposite(side), reti::PieceType::King}, pal,
                             QPointF(cx - pieceSz * 0.5 + roll * unit * 0.28, tableY - pieceSz * 0.84), pieceSz, 1.0, std::min(88.0, roll * 88.0));
    } else {
        drawBalancedPair(p, cx, cy, unit, reti::PieceType::Knight, pal);
    }
}

void drawFableGameEnd(QPainter &p, qreal w, qreal h, qreal t, const QString &kind, reti::Side side, const reti::TablePalette &pal, bool isCm) {
    const qreal cx = w * 0.5, cy = h * 0.42;
    const qreal unit = std::min(w, h) * 0.28;
    const QColor cols[5] = {QColor(0xE5, 0x9B, 0x38), QColor(0x83, 0xB2, 0x7A), QColor(0xE0, 0x5A, 0x52), QColor(0xF3, 0xC9, 0x69), QColor(0x5D, 0x8B, 0xD4)};

    if (kind == "victory") {
        if (isCm) {
            const qreal sweep = clamp01(t / 0.34) * 180.0;
            for (int idx = 0; idx < 4; ++idx) {
                const qreal r = unit * (1.24 - idx * 0.08);
                drawArcCompose(p, QRectF(cx - r, cy - r + unit * 0.25, r * 2.0, r * 2.0), 180.0, sweep, withAlpha(cols[idx], 0.55), 8.0);
            }
        }
        const int stars = isCm ? 44 : 30;
        for (int i = 0; i < stars; ++i) {
            const qreal a = i * 2.39996;
            const qreal d = unit * (0.34 + (i % 5) * 0.26) * std::min(1.18, t * 1.7);
            drawStar8(p, QPointF(cx + std::cos(a + t) * d, cy + std::sin(a + t) * d + t * t * unit * 0.32),
                      7.5 + (i % 3) * 3.2, withAlpha(cols[i % 5], 0.92));
        }
        if (isCm) {
            const qreal tum = clamp01((t - 0.10) / 0.45);
            if (tum < 0.95) {
                const qreal fSz = unit * 0.80;
                reti::drawChessPiece(p, {reti::opposite(side), reti::PieceType::King}, pal,
                                     QPointF(cx + unit * (0.32 + 0.55 * tum) - fSz * 0.5, cy - std::sin(tum * kPi) * unit * 0.38 - fSz * 0.4),
                                     fSz, clamp01(1.0 - tum), 180.0 * tum, 1.0, reti::FableExpression::Dazed);
            }
        }
        const qreal hop = std::abs(std::sin(t * kPi * (isCm ? 5.0 : 4.0))) * unit * 0.28;
        const qreal pieceSz = unit * (isCm ? 1.12 : 1.06);
        reti::drawChessPiece(p, {side, reti::PieceType::King}, pal,
                             QPointF(cx - pieceSz * 0.5, cy - pieceSz * 0.45 - hop), pieceSz, 1.0, std::sin(t * kPi * 4.0) * 8.0);
        drawStar8(p, QPointF(cx, cy - pieceSz * 0.62 - hop * 1.18), 15.0, withAlpha(QColor(0xF3, 0xC9, 0x69), 0.96));
    } else if (kind == "defeat") {
        const qreal pieceSz = unit * 1.02;
        reti::drawChessPiece(p, {reti::opposite(side), reti::PieceType::King}, pal,
                             QPointF(cx - pieceSz * 0.5, cy - pieceSz * 0.46), pieceSz, 1.0, std::sin(t * kPi * 5.0) * 16.0, 1.0, reti::FableExpression::Dazed);
        for (int i = 0; i < 4; ++i) {
            const qreal a = t * 7.5 + i * kPi * 0.5;
            drawStar8(p, QPointF(cx + std::cos(a) * unit * 0.54, cy - unit * 0.52 + std::sin(a) * unit * 0.15), 11.0, QColor(0xF3, 0xC9, 0x69));
        }
        drawCloudPuff(p, QPointF(cx - unit * 0.78, cy + unit * 0.34 - std::sin(t * kPi * 2.0) * 6.0), 18.0, withAlpha(Qt::white, 0.76));
        drawCloudPuff(p, QPointF(cx + unit * 0.78, cy + unit * 0.32 + std::sin(t * kPi * 2.0) * 6.0), 16.0, withAlpha(Qt::white, 0.72));
    } else {
        const QColor rainbow[4] = {QColor(0xEA, 0x6B, 0x5C), QColor(0xF5, 0xC4, 0x43), QColor(0x83, 0xB2, 0x7A), QColor(0x66, 0xBF, 0xE0)};
        const qreal sweep = clamp01(t / 0.40) * 180.0;
        for (int idx = 0; idx < 4; ++idx) {
            const qreal r = unit * (1.02 - idx * 0.08);
            drawArcCompose(p, QRectF(cx - r, cy - r + unit * 0.15, r * 2.0, r * 2.0), 180.0, sweep, withAlpha(rainbow[idx], 0.72), 8.0);
        }
        const qreal hop = std::abs(std::sin(t * kPi * 3.0)) * unit * 0.16;
        const qreal sz = unit * 0.80;
        reti::drawChessPiece(p, {reti::Side::White, reti::PieceType::King}, pal, QPointF(cx - sz * 1.02, cy - sz * 0.42 - hop), sz);
        reti::drawChessPiece(p, {reti::Side::Black, reti::PieceType::King}, pal, QPointF(cx + sz * 0.02, cy - sz * 0.42 - hop), sz);
    }
}

void drawRoninGameEnd(QPainter &p, qreal w, qreal h, qreal t, const QString &kind, reti::Side side, const reti::TablePalette &pal, bool isCm) {
    if (isCm && kind != "draw") {
        reti::drawRoninCheckmateClimax(p, QSizeF(w, h), t, kind == "victory", side);
        return;
    }
    const qreal cx = w * 0.5, cy = h * 0.42;
    const qreal unit = std::min(w, h) * 0.28;
    const QColor gold(0xD9, 0xA6, 0x43);

    if (kind == "victory") {
        const qreal grow = clamp01(t / 0.36);
        QRadialGradient g(QPointF(cx, cy), unit * 1.48);
        g.setColorAt(0.0, withAlpha(gold, 0.36 * grow));
        g.setColorAt(0.55, withAlpha(QColor(0x2E, 0x6B, 0x4E), 0.14 * grow));
        g.setColorAt(1.0, Qt::transparent);
        p.setPen(Qt::NoPen);
        p.setBrush(g);
        p.drawEllipse(QPointF(cx, cy), unit * 1.48, unit * 1.48);

        const qreal s1 = clamp01((t - 0.05) / 0.22), f1 = 1.0 - clamp01((t - 0.30) / 0.28);
        if (s1 > 0.0 && f1 > 0.0) {
            const qreal x0 = cx - unit * 1.25, y0 = cy + unit * 0.72;
            strokeLine(p, withAlpha(gold, 0.70 * f1), QPointF(x0, y0), QPointF(x0 + unit * 2.50 * s1, y0 - unit * 1.44 * s1), 18.0 * f1);
            strokeLine(p, withAlpha(Qt::white, 0.96 * f1), QPointF(x0, y0), QPointF(x0 + unit * 2.50 * s1, y0 - unit * 1.44 * s1), 8.0 * f1);
        }
        const qreal s2 = clamp01((t - 0.16) / 0.22), f2 = 1.0 - clamp01((t - 0.40) / 0.28);
        if (s2 > 0.0 && f2 > 0.0) {
            const qreal x0 = cx + unit * 1.25, y0 = cy + unit * 0.72;
            strokeLine(p, withAlpha(QColor(0xB9, 0x38, 0x2C), 0.62 * f2), QPointF(x0, y0), QPointF(x0 - unit * 2.50 * s2, y0 - unit * 1.44 * s2), 18.0 * f2);
            strokeLine(p, withAlpha(Qt::white, 0.96 * f2), QPointF(x0, y0), QPointF(x0 - unit * 2.50 * s2, y0 - unit * 1.44 * s2), 8.0 * f2);
        }
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlpha(gold, 0.84 * grow), 3.6));
        p.drawEllipse(QPointF(cx, cy), unit * 0.86 * grow, unit * 0.86 * grow);
        p.setPen(Qt::NoPen);
        for (int i = 0; i < 34; ++i) {
            const qreal ph = i * 1.618;
            const qreal px = (std::fmod(ph * 0.37 + t * (0.65 + (i % 4) * 0.14), 1.2) - 0.1) * w;
            const qreal py = std::fmod(ph * 0.51 + t * (0.28 + (i % 3) * 0.10), 0.88) * h + std::sin(t * 8.0 + ph) * 20.0;
            p.save(); p.translate(px, py); p.rotate(t * 300.0 + i * 47.0);
            p.setBrush(withAlpha((i % 3 == 0) ? QColor(0xFF, 0xF5, 0xE1) : QColor(0xE8, 0xA4, 0x98), 0.84));
            p.drawEllipse(QRectF(-7.5, -3.6, 15.0, 7.2));
            p.restore();
        }
        const qreal pieceSz = unit * 1.08;
        reti::drawChessPiece(p, {side, reti::PieceType::King}, pal, QPointF(cx - pieceSz * 0.5, cy - pieceSz * 0.5 - std::sin(t * kPi) * 10.0), pieceSz);
    } else if (kind == "defeat") {
        const qreal sf = 1.0 - clamp01(t / 0.48);
        if (sf > 0.0) strokeLine(p, withAlpha(Qt::white, 0.9 * sf), QPointF(cx - unit * 1.15, cy), QPointF(cx + unit * 1.15, cy - unit * 0.12), 7.0 * sf);
        const qreal pieceSz = unit * 0.98;
        reti::drawChessPiece(p, {reti::opposite(side), reti::PieceType::King}, pal, QPointF(cx - pieceSz * 0.5, cy - pieceSz * 0.46), pieceSz, 1.0, clamp01((t - 0.10) / 0.45) * 32.0);
    } else {
        const qreal half = unit * 0.94 * clamp01(t / 0.38);
        strokeLine(p, withAlpha(QColor(0x23, 0x2B, 0x33), 0.78), QPointF(cx - half, cy + half * 0.56), QPointF(cx + half, cy - half * 0.56), 7.5);
        strokeLine(p, withAlpha(QColor(0x23, 0x2B, 0x33), 0.78), QPointF(cx + half, cy + half * 0.56), QPointF(cx - half, cy - half * 0.56), 7.5);
        drawBalancedPair(p, cx, cy, unit, reti::PieceType::King, pal);
    }
}

// =============================================================================
// ASCENT FINALE CEREMONY CANVAS (All 6 tables x NewRecord / Milestone / EarlyFall)
// =============================================================================

void drawAscentCeremony(QPainter &p, qreal w, qreal h, qreal t, const QString &tier, const reti::TablePalette &pal) {
    const qreal cx = w * 0.5, cy = h * 0.34;
    const qreal unit = std::min(w, h) * 0.27;
    const bool isNew = (tier == "new_record");
    const bool isEarly = (tier == "early_fall");
    const QColor medal = isNew ? QColor(0xD9, 0xAE, 0x54) : (isEarly ? pal.muted : QColor(0xBF, 0xC8, 0xD4));

    if (pal.id == reti::TableId::Ronin) {
        if (isEarly) {
            const qreal smokeT = clamp01((t - 0.20) / 0.50);
            p.setPen(Qt::NoPen);
            for (int i = 0; i < 5; ++i) {
                const qreal a = i * 1.25 + 0.4;
                const qreal pr = (14.0 + (i % 3) * 9.0) * (0.4 + smokeT * 0.9);
                const qreal d = smokeT * unit * 0.52;
                p.setBrush(withAlpha(QColor(0xE6, 0xE0, 0xD4), (1.0 - smokeT) * 0.72));
                p.drawEllipse(QPointF(cx + std::cos(a) * d, cy + unit * 0.28 + std::sin(a) * d * 0.5), pr, pr);
            }
            const qreal pieceSz = unit * 0.96;
            reti::drawChessPiece(p, {reti::Side::White, reti::PieceType::Pawn}, pal, QPointF(cx - pieceSz * 0.5, cy - pieceSz * 0.48), pieceSz, 1.0, 22.0 * clamp01(t / 0.28));
            const qreal dropY = cy + unit * 0.42 - std::abs(std::sin(std::min(1.0, t * 3.5) * kPi)) * 24.0;
            strokeLine(p, QColor(0x4A, 0x55, 0x64), QPointF(cx - unit * 0.65, dropY + 4.0), QPointF(cx + unit * 0.68, dropY - 5.0), 5.5);
            strokeLine(p, withAlpha(Qt::white, 0.85), QPointF(cx - unit * 0.32, dropY + 1.0), QPointF(cx + unit * 0.66, dropY - 5.0), 2.5);
            return;
        }
        const qreal grow = clamp01(t / 0.34);
        QRadialGradient g(QPointF(cx, cy), unit * 1.48);
        g.setColorAt(0.0, withAlpha(medal, 0.34 * grow));
        g.setColorAt(0.55, withAlpha(QColor(0x2E, 0x6B, 0x4E), 0.12 * grow));
        g.setColorAt(1.0, Qt::transparent);
        p.setPen(Qt::NoPen); p.setBrush(g); p.drawEllipse(QPointF(cx, cy), unit * 1.48, unit * 1.48);
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlpha(medal, 0.80 * grow), 3.6));
        p.drawEllipse(QPointF(cx, cy), unit * 0.88 * grow, unit * 0.88 * grow);
        p.setPen(Qt::NoPen);
        const int petals = isNew ? 38 : 22;
        for (int i = 0; i < petals; ++i) {
            const qreal ph = i * 1.618;
            const qreal x = (std::fmod(ph * 0.37 + t * (0.55 + (i % 4) * 0.14), 1.2) - 0.1) * w;
            const qreal y = std::fmod(ph * 0.53 + t * (0.28 + (i % 3) * 0.10), 1.0) * h * 0.72 + std::sin(t * 7.0 + ph) * 22.0;
            p.save(); p.translate(x, y); p.rotate(t * 280.0 + i * 47.0);
            p.setBrush(withAlpha((i % 3 == 0) ? QColor(0xFF, 0xF5, 0xE1) : QColor(0xE8, 0xA4, 0x98), 0.82));
            p.drawEllipse(QRectF(-7.5, -3.6, 15.0, 7.2));
            p.restore();
        }
        const qreal pieceSz = unit * 1.12 * (0.86 + 0.14 * grow);
        reti::drawChessPiece(p, {reti::Side::White, isNew ? reti::PieceType::Knight : reti::PieceType::Queen}, pal,
                             QPointF(cx - pieceSz * 0.5, cy - pieceSz * 0.5 - std::sin(t * kPi * 2.0) * 7.0), pieceSz);
        return;
    }

    if (pal.id == reti::TableId::Fable) {
        if (isEarly) {
            const qreal pieceSz = unit * 1.05;
            reti::drawChessPiece(p, {reti::Side::White, reti::PieceType::Pawn}, pal, QPointF(cx - pieceSz * 0.5, cy - pieceSz * 0.45), pieceSz, 1.0, std::sin(t * kPi * 7.0) * 18.0, 1.0, reti::FableExpression::Dazed);
            for (int i = 0; i < 4; ++i) {
                const qreal a = t * 8.5 + i * kPi * 0.5;
                drawStar8(p, QPointF(cx + std::cos(a) * unit * 0.56, cy - unit * 0.54 + std::sin(a) * unit * 0.16), 11.0, QColor(0xF3, 0xC9, 0x69));
            }
            return;
        }
        const QColor cols[5] = {QColor(0xE5, 0x9B, 0x38), QColor(0x83, 0xB2, 0x7A), QColor(0xE0, 0x5A, 0x52), QColor(0xF3, 0xC9, 0x69), QColor(0x5D, 0x8B, 0xD4)};
        const int cnt = isNew ? 34 : 20;
        for (int i = 0; i < cnt; ++i) {
            const qreal a = i * 2.39996;
            const qreal d = unit * (0.35 + (i % 6) * 0.22) * std::min(1.1, t * 1.5);
            drawStar8(p, QPointF(cx + std::cos(a + t * 0.8) * d, cy + std::sin(a + t * 0.8) * d + t * t * unit * 0.35), 7.0 + (i % 3) * 3.0, withAlpha(cols[i % 5], 0.88));
        }
        const qreal hop = std::abs(std::sin(t * kPi * 5.0)) * unit * 0.30;
        const qreal pieceSz = unit * 1.08;
        reti::drawChessPiece(p, {reti::Side::White, isNew ? reti::PieceType::King : reti::PieceType::Knight}, pal,
                             QPointF(cx - pieceSz * 0.5, cy - pieceSz * 0.45 - hop), pieceSz, 1.0, std::sin(t * kPi * 5.0) * 8.0);
        if (isNew) {
            const qreal sSz = unit * 0.65;
            const qreal sHop = std::abs(std::sin(t * kPi * 5.0 + 1.2)) * unit * 0.22;
            reti::drawChessPiece(p, {reti::Side::White, reti::PieceType::Pawn}, pal, QPointF(cx - unit * 0.92, cy - sHop), sSz);
            reti::drawChessPiece(p, {reti::Side::White, reti::PieceType::Pawn}, pal, QPointF(cx + unit * 0.30, cy - sHop), sSz);
        }
        return;
    }

    if (pal.id == reti::TableId::Washi) {
        drawWashiGameEnd(p, w, h * 0.86, t, isEarly ? QStringLiteral("defeat") : QStringLiteral("victory"), reti::Side::Black, pal, false);
        return;
    }

    if (pal.id == reti::TableId::Walnut) {
        drawWalnutGameEnd(p, w, h * 0.86, t, isEarly ? QStringLiteral("defeat") : QStringLiteral("victory"), reti::Side::White, pal, false);
        return;
    }

    // Modern & Omarchy: orbital gold/accent constellation or tumbling minimal pawn
    if (isEarly) {
        const qreal u = clamp01(t / 0.45);
        const qreal tilt = u * u * (3.0 - 2.0 * u) * 86.0;
        const qreal r = unit * 0.72;
        drawArcCompose(p, QRectF(cx - r, cy - r, r * 2.0, r * 2.0), 25.0 + t * 30.0, 140.0, withAlpha(pal.mutedDim, 0.5), 2.2);
        drawArcCompose(p, QRectF(cx - r, cy - r, r * 2.0, r * 2.0), 205.0 - t * 24.0, 120.0, withAlpha(pal.mutedDim, 0.35), 1.8);
        const qreal pieceSz = unit * 0.85;
        reti::drawChessPiece(p, {reti::Side::White, reti::PieceType::Pawn}, pal, QPointF(cx - pieceSz * 0.5, cy - pieceSz * 0.48), pieceSz, 1.0, tilt);
        return;
    }
    const qreal expand = clamp01(t / 0.38);
    const QColor accentOrb = (pal.id == reti::TableId::Omarchy) ? pal.accent : medal;
    const int rayCount = isNew ? 24 : 14;
    for (int i = 0; i < rayCount; ++i) {
        const qreal a = (i / static_cast<qreal>(rayCount)) * 2.0 * kPi + t * 0.35;
        const qreal r0 = unit * 0.42, r1 = unit * (0.78 + 0.42 * expand);
        strokeLine(p, withAlpha(accentOrb, (0.16 + 0.16 * (i % 2)) * expand),
                   QPointF(cx + std::cos(a) * r0, cy + std::sin(a) * r0),
                   QPointF(cx + std::cos(a) * r1, cy + std::sin(a) * r1), (i % 2 == 0) ? 2.2 : 1.2);
    }
    for (int ring = 1; ring <= 3; ++ring) {
        const qreal rr = unit * (0.42 + ring * 0.24) * (0.65 + 0.35 * expand);
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlpha(accentOrb, 0.55 / ring), (ring == 1) ? 2.8 : 1.4));
        p.drawEllipse(QPointF(cx, cy), rr, rr);
        const qreal orbAngle = t * (2.6 * ((ring % 2 == 0) ? -1.0 : 1.0)) + ring * 1.4;
        p.setPen(Qt::NoPen); p.setBrush(accentOrb);
        p.drawEllipse(QPointF(cx + std::cos(orbAngle) * rr, cy + std::sin(orbAngle) * rr), 4.5, 4.5);
    }
    const qreal pieceSz = unit * 1.05 * (0.85 + 0.15 * expand);
    reti::drawChessPiece(p, {reti::Side::White, isNew ? reti::PieceType::King : reti::PieceType::Queen}, pal,
                         QPointF(cx - pieceSz * 0.5, cy - pieceSz * 0.5 - std::sin(t * kPi * 2.0) * 8.0), pieceSz);
}

} // namespace

CeremonyOverlayItem::CeremonyOverlayItem(QQuickItem *parent) : QQuickPaintedItem(parent) {
    setAntialiasing(true);
    timer_.setInterval(14);
    connect(&timer_, &QTimer::timeout, this, &CeremonyOverlayItem::tick);
}

void CeremonyOverlayItem::setOverlayKind(const QString &k) {
    if (overlayKind_ == k) return;
    overlayKind_ = k;
    emit changed();
    if (active_) restart();
}

void CeremonyOverlayItem::setTableKey(const QString &k) {
    if (tableKey_ == k) return;
    tableKey_ = k;
    update();
    emit changed();
}

void CeremonyOverlayItem::setOutcomeKind(const QString &k) {
    if (outcomeKind_ == k) return;
    outcomeKind_ = k;
    update();
    emit changed();
}

void CeremonyOverlayItem::setIsCheckmate(bool c) {
    if (isCheckmate_ == c) return;
    isCheckmate_ = c;
    update();
    emit changed();
}

void CeremonyOverlayItem::setWinnerIsWhite(bool w) {
    if (winnerIsWhite_ == w) return;
    winnerIsWhite_ = w;
    update();
    emit changed();
}

void CeremonyOverlayItem::setNonce(int n) {
    if (nonce_ == n) return;
    nonce_ = n;
    emit changed();
    if (active_) restart();
}

void CeremonyOverlayItem::setActive(bool a) {
    if (active_ == a) return;
    active_ = a;
    emit changed();
    if (active_) restart();
    else timer_.stop();
}

void CeremonyOverlayItem::setThemeSource(QObject *t) {
    if (themeSource_ == t) return;
    themeSource_ = t;
    update();
    emit changed();
}

qreal CeremonyOverlayItem::envelope() const {
    if (overlayKind_ == "ascent") {
        if (progress_ < 0.09) return clamp01(progress_ / 0.09);
        if (progress_ > 0.89) return clamp01((1.0 - progress_) / 0.11);
        return 1.0;
    }
    if (progress_ < 0.08) return clamp01(progress_ / 0.08);
    if (progress_ > 0.87) return clamp01((1.0 - progress_) / 0.13);
    return 1.0;
}

qreal CeremonyOverlayItem::bannerAlpha() const {
    if (overlayKind_ == "ascent") return clamp01((progress_ - 0.32) / 0.18) * envelope();
    const qreal start = isCheckmate_ ? 0.42 : 0.18;
    return clamp01((progress_ - start) / 0.14) * envelope();
}

qreal CeremonyOverlayItem::bannerLift() const {
    if (overlayKind_ == "ascent") return (1.0 - clamp01((progress_ - 0.32) / 0.22)) * 36.0;
    const qreal start = isCheckmate_ ? 0.42 : 0.18;
    return (1.0 - clamp01((progress_ - start) / 0.18)) * 32.0;
}

void CeremonyOverlayItem::restart() {
    if (overlayKind_ == "ascent") {
        durationMs_ = 4400;
    } else if (tableKey_ == "washi") {
        durationMs_ = isCheckmate_ ? 4800 : 3300;
    } else {
        durationMs_ = isCheckmate_ ? 4200 : 2800;
    }
    progress_ = 0.0;
    clock_.restart();
    timer_.start();
    emit progressChanged();
    update();
}

void CeremonyOverlayItem::tick() {
    const qreal raw = static_cast<qreal>(clock_.elapsed()) / std::max(1, durationMs_);
    if (raw >= 1.0) {
        progress_ = 1.0;
        timer_.stop();
        emit progressChanged();
        update();
        emit finished();
        return;
    }
    progress_ = raw;
    emit progressChanged();
    update();
}

void CeremonyOverlayItem::paint(QPainter *painter) {
    const qreal w = width(), h = height();
    if (w <= 4.0 || h <= 4.0 || !active_) return;

    const auto *th = qobject_cast<Theme *>(themeSource_);
    const auto pal = reti::buildTablePalette(reti::tableIdFromKey(tableKey_), th);
    QPainter &p = *painter;
    p.setRenderHint(QPainter::Antialiasing, true);

    if (overlayKind_ == "ascent") {
        QLinearGradient bg(0, 0, 0, h);
        bg.setColorAt(0.0, withAlpha(pal.bg, 0.94));
        bg.setColorAt(0.5, withAlpha(pal.surface, 0.97));
        bg.setColorAt(1.0, withAlpha(pal.bg, 0.96));
        p.fillRect(QRectF(0, 0, w, h), bg);
        drawAscentCeremony(p, w, h, progress_, outcomeKind_, pal);
        return;
    }

    QRadialGradient bg(QPointF(w * 0.5, h * 0.5), std::max(w, h) * 0.72);
    bg.setColorAt(0.0, withAlpha(pal.bg, isCheckmate_ ? 0.86 : 0.74));
    bg.setColorAt(1.0, withAlpha(pal.bg, isCheckmate_ ? 0.58 : 0.44));
    p.fillRect(QRectF(0, 0, w, h), bg);

    const reti::Side winSide = winnerIsWhite_ ? reti::Side::White : reti::Side::Black;
    switch (pal.id) {
    case reti::TableId::Ronin:  drawRoninGameEnd(p, w, h, progress_, outcomeKind_, winSide, pal, isCheckmate_); break;
    case reti::TableId::Washi:  drawWashiGameEnd(p, w, h, progress_, outcomeKind_, winSide, pal, isCheckmate_); break;
    case reti::TableId::Fable:  drawFableGameEnd(p, w, h, progress_, outcomeKind_, winSide, pal, isCheckmate_); break;
    case reti::TableId::Walnut: drawWalnutGameEnd(p, w, h, progress_, outcomeKind_, winSide, pal, isCheckmate_); break;
    case reti::TableId::Modern:
    case reti::TableId::Omarchy:
        drawModernGameEnd(p, w, h, progress_, outcomeKind_, winSide, pal, isCheckmate_);
        break;
    }

    if (isCheckmate_) {
        qreal barSlide = 1.0;
        if (progress_ < 0.14) {
            const qreal u = progress_ / 0.14;
            barSlide = 1.0 - (1.0 - u) * (1.0 - u);
        } else if (progress_ > 0.88) {
            barSlide = clamp01((1.0 - progress_) / 0.12);
        }
        const qreal barH = h * 0.088 * barSlide;
        p.fillRect(QRectF(0, 0, w, barH), QColor(0x0A, 0x0C, 0x0B));
        p.fillRect(QRectF(0, h - barH, w, barH), QColor(0x0A, 0x0C, 0x0B));
        strokeLine(p, withAlpha(pal.accent, 0.55 * barSlide), QPointF(0, barH), QPointF(w, barH), 2.2, Qt::FlatCap);
        strokeLine(p, withAlpha(pal.accent, 0.55 * barSlide), QPointF(0, h - barH), QPointF(w, h - barH), 2.2, Qt::FlatCap);
    }
}
