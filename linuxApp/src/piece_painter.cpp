#include "piece_painter.h"
#include "theme.h"

#include <QLinearGradient>
#include <QPainterPath>
#include <QPen>
#include <QRadialGradient>

#include <algorithm>
#include <cmath>

namespace reti {

namespace {

struct PieceMat {
    QColor fill;
    QColor shade;
    QColor stroke;
    QColor detail;
    bool isWhite = true;
};

QColor alphaOf(QColor c, qreal a) {
    c.setAlphaF(std::clamp(c.alphaF() * a, 0.0, 1.0));
    return c;
}

QPen roundPen(const QColor &c, qreal w) {
    QPen pen(c, w, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin);
    return pen;
}

void drawVolumetric(QPainter &p, const QPainterPath &body, const QPainterPath &shade,
                    const PieceMat &c, qreal a, qreal sw, qreal shadeAlpha = 0.56) {
    p.setPen(Qt::NoPen);
    p.setBrush(alphaOf(c.fill, a));
    p.drawPath(body);
    p.setBrush(alphaOf(c.shade, shadeAlpha * a));
    p.drawPath(shade);
    p.setBrush(Qt::NoBrush);
    p.setPen(roundPen(alphaOf(c.stroke, a), sw));
    p.drawPath(body);
}

void fillAndStroke(QPainter &p, const QPainterPath &path, const PieceMat &c, qreal a, qreal sw) {
    p.setBrush(alphaOf(c.fill, a));
    p.setPen(roundPen(alphaOf(c.stroke, a), sw));
    p.drawPath(path);
}

// -----------------------------------------------------------------------------
// 1. RONIN — Sunlit Imperial Filigree Chessmen
// -----------------------------------------------------------------------------
void drawRoninPiece(QPainter &p, PieceType type, const PieceMat &c, qreal a) {
    constexpr qreal sw = 2.3;
    const QColor gold = alphaOf(c.detail, a);
    const QColor sheen = alphaOf(c.isWhite ? QColor("#FFFFFF") : QColor("#9EAAC0"), (c.isWhite ? 0.58 : 0.25) * a);
    const QColor jewel = alphaOf(c.isWhite ? QColor("#28609A") : QColor("#C43A32"), a);
    const QColor silkCrest = alphaOf(c.isWhite ? QColor("#B9382C") : QColor("#2D6B4E"), a);

    auto drawPedestal = [&](qreal hw) {
        QPainterPath upper;
        upper.moveTo(50 - hw + 5, 70.8); upper.lineTo(50 + hw - 5, 70.8);
        upper.lineTo(50 + hw - 2, 76.8); upper.lineTo(50 - hw + 2, 76.8); upper.closeSubpath();
        fillAndStroke(p, upper, c, a, 1.95);

        QPainterPath lower, lShade;
        lower.moveTo(50 - hw + 1, 76.8); lower.lineTo(50 + hw - 1, 76.8);
        lower.lineTo(50 + hw, 85.8); lower.lineTo(50 - hw, 85.8); lower.closeSubpath();
        lShade.moveTo(50, 76.8); lShade.lineTo(50 + hw - 1, 76.8);
        lShade.lineTo(50 + hw, 85.8); lShade.lineTo(50, 85.8); lShade.closeSubpath();
        drawVolumetric(p, lower, lShade, c, a, 2.2, 0.50);

        p.setPen(roundPen(gold, 2.0));
        p.drawLine(QPointF(50 - hw + 5, 81.4), QPointF(50 + hw - 5, 81.4));
        p.setPen(Qt::NoPen);
        p.setBrush(jewel);
        p.drawEllipse(QPointF(50, 81.4), 2.1, 2.1);
    };

    switch (type) {
    case PieceType::Pawn: {
        QPainterPath crest;
        crest.moveTo(50, 13.5); crest.quadTo(60.5, 14.5, 62, 24); crest.lineTo(54, 22); crest.closeSubpath();
        p.setBrush(silkCrest); p.setPen(roundPen(alphaOf(c.stroke, a), 1.65)); p.drawPath(crest);

        QPainterPath torso, shade;
        torso.moveTo(41.5, 42.5); torso.lineTo(58.5, 42.5);
        torso.cubicTo(60.5, 53.5, 66, 63, 69, 71.2); torso.lineTo(31, 71.2);
        torso.cubicTo(34, 63, 39.5, 53.5, 41.5, 42.5); torso.closeSubpath();
        shade.moveTo(50.5, 42.5); shade.lineTo(58.5, 42.5);
        shade.cubicTo(60.5, 53.5, 66, 63, 69, 71.2); shade.lineTo(50.5, 71.2); shade.closeSubpath();
        drawVolumetric(p, torso, shade, c, a, sw);

        p.setBrush(alphaOf(c.fill, a)); p.setPen(roundPen(alphaOf(c.stroke, a), 1.9));
        p.drawRoundedRect(QRectF(35.5, 40, 29, 4.8), 2.4, 2.4);
        p.setPen(roundPen(gold, 1.6)); p.drawLine(QPointF(37.5, 42.4), QPointF(62.5, 42.4));

        QPainterPath shield;
        shield.moveTo(43.5, 50); shield.lineTo(56.5, 50); shield.lineTo(55.2, 61.5);
        shield.lineTo(50, 66.5); shield.lineTo(44.8, 61.5); shield.closeSubpath();
        p.setBrush(Qt::NoBrush); p.setPen(roundPen(gold, 1.8)); p.drawPath(shield);
        p.setPen(Qt::NoPen); p.setBrush(jewel); p.drawEllipse(QPointF(50, 56), 1.9, 1.9);

        p.setBrush(alphaOf(c.fill, a)); p.setPen(roundPen(alphaOf(c.stroke, a), sw));
        p.drawEllipse(QPointF(50, 29.5), 11.8, 11.8);
        p.setBrush(Qt::NoBrush); p.setPen(roundPen(sheen, 2.1));
        p.drawArc(QRectF(41.2, 20.7, 17.6, 17.6), 105 * 16, 65 * 16);
        p.setPen(roundPen(gold, 1.9)); p.drawLine(QPointF(40.5, 30), QPointF(59.5, 30));
        drawPedestal(24.5);
        break;
    }
    case PieceType::Rook: {
        QPainterPath keep, shade;
        keep.moveTo(25, 17.5); keep.lineTo(35, 17.5); keep.lineTo(35, 26.5);
        keep.lineTo(44.5, 26.5); keep.lineTo(44.5, 16); keep.lineTo(55.5, 16);
        keep.lineTo(55.5, 26.5); keep.lineTo(65, 26.5); keep.lineTo(65, 17.5);
        keep.lineTo(75, 17.5); keep.lineTo(75, 33.8);
        keep.quadTo(69, 38.2, 64, 40.8); keep.lineTo(68, 71.2); keep.lineTo(32, 71.2);
        keep.lineTo(36, 40.8); keep.quadTo(31, 38.2, 25, 33.8); keep.closeSubpath();
        shade.moveTo(50, 16); shade.lineTo(55.5, 16); shade.lineTo(55.5, 26.5); shade.lineTo(65, 26.5);
        shade.lineTo(65, 17.5); shade.lineTo(75, 17.5); shade.lineTo(75, 33.8);
        shade.quadTo(69, 38.2, 64, 40.8); shade.lineTo(68, 71.2); shade.lineTo(50, 71.2); shade.closeSubpath();
        drawVolumetric(p, keep, shade, c, a, sw);

        p.setPen(roundPen(gold, 2.2)); p.drawLine(QPointF(28, 34), QPointF(72, 34));
        p.setPen(roundPen(alphaOf(c.detail, 0.85 * a), 1.8)); p.drawLine(QPointF(36, 40.8), QPointF(64, 40.8));

        QPainterPath arch;
        arch.moveTo(43, 67.5); arch.lineTo(43, 54.5); arch.quadTo(43, 46.5, 50, 44);
        arch.quadTo(57, 46.5, 57, 54.5); arch.lineTo(57, 67.5); arch.closeSubpath();
        p.setBrush(Qt::NoBrush); p.setPen(roundPen(gold, 2.0)); p.drawPath(arch);
        p.setPen(Qt::NoPen); p.setBrush(jewel); p.drawEllipse(QPointF(50, 52.5), 2.4, 2.4);
        p.setPen(roundPen(sheen, 2.2)); p.drawLine(QPointF(39.5, 45), QPointF(37.8, 66));
        drawPedestal(28.0);
        break;
    }
    case PieceType::Knight: {
        QPainterPath plume;
        plume.moveTo(54, 14); plume.cubicTo(74, 13, 84, 28, 79, 47);
        plume.quadTo(72, 37.5, 65, 35.5); plume.closeSubpath();
        p.setBrush(silkCrest); p.setPen(roundPen(alphaOf(c.stroke, a), 1.85)); p.drawPath(plume);
        p.setPen(roundPen(gold, 1.6)); p.drawLine(QPointF(58.5, 21), QPointF(74.5, 36));

        QPainterPath horse, shade;
        horse.moveTo(28.5, 71.2);
        horse.cubicTo(29.5, 58, 39.5, 51, 43.5, 43.5);
        horse.cubicTo(37.5, 48.5, 30.5, 51.5, 25.5, 49.5);
        horse.cubicTo(20.5, 47.5, 19.5, 41.5, 23, 35.5);
        horse.cubicTo(26.5, 29.5, 33, 23.5, 41, 19.5);
        horse.lineTo(44.5, 11.5); horse.lineTo(50.5, 17.5); horse.lineTo(56.5, 12.8); horse.lineTo(59.5, 21.5);
        horse.cubicTo(71.5, 27.5, 76.5, 45.5, 71.5, 71.2); horse.closeSubpath();
        shade.moveTo(55, 21); shade.cubicTo(70.5, 27.5, 76.5, 45.5, 71.5, 71.2);
        shade.lineTo(56.5, 71.2); shade.cubicTo(61.5, 51.5, 61.5, 34.5, 55, 21); shade.closeSubpath();
        drawVolumetric(p, horse, shade, c, a, sw);

        p.setBrush(Qt::NoBrush);
        p.setPen(roundPen(gold, 2.2)); p.drawLine(QPointF(24.5, 36.5), QPointF(44.5, 25.5));
        QPainterPath mane; mane.moveTo(56, 23); mane.cubicTo(66.5, 32.5, 68.5, 49.5, 63.5, 67.5);
        p.drawPath(mane);
        p.setPen(roundPen(alphaOf(c.detail, 0.80 * a), 1.5));
        p.drawLine(QPointF(61.5, 30), QPointF(69.5, 33.5));
        p.drawLine(QPointF(64.5, 39.5), QPointF(72.5, 43));
        p.drawLine(QPointF(65, 49.5), QPointF(72.5, 53));
        p.drawLine(QPointF(63.5, 59), QPointF(70.5, 62));

        QPainterPath barding; barding.moveTo(35.5, 56.5); barding.quadTo(52, 63, 66.5, 56.5);
        p.setPen(roundPen(gold, 2.1)); p.drawPath(barding);
        p.setPen(Qt::NoPen); p.setBrush(jewel); p.drawEllipse(QPointF(51, 59.8), 2.35, 2.35);

        p.setPen(roundPen(alphaOf(c.stroke, 0.90 * a), 1.8));
        p.drawLine(QPointF(34.5, 27.8), QPointF(41.5, 29.8));
        p.setPen(Qt::NoPen); p.setBrush(alphaOf(c.stroke, a)); p.drawEllipse(QPointF(38, 30.8), 2.3, 2.3);
        p.setBrush(sheen); p.drawEllipse(QPointF(37.3, 30.1), 0.9, 0.9);
        p.setBrush(alphaOf(c.stroke, 0.85 * a)); p.drawEllipse(QPointF(25.5, 41.5), 1.5, 1.5);
        p.setPen(roundPen(alphaOf(c.stroke, 0.85 * a), 1.6));
        p.drawLine(QPointF(24.5, 46.5), QPointF(32.5, 44.5));
        drawPedestal(28.0);
        break;
    }
    case PieceType::Bishop: {
        QPainterPath mitre, shade;
        mitre.moveTo(50, 16.5);
        mitre.cubicTo(64, 24.5, 68, 39.5, 60, 50);
        mitre.cubicTo(64, 57.5, 67.5, 64.5, 70, 71.2);
        mitre.lineTo(30, 71.2);
        mitre.cubicTo(32.5, 64.5, 36, 57.5, 40, 50);
        mitre.cubicTo(32, 39.5, 36, 24.5, 50, 16.5); mitre.closeSubpath();
        shade.moveTo(50, 16.5); shade.cubicTo(64, 24.5, 68, 39.5, 60, 50);
        shade.cubicTo(64, 57.5, 67.5, 64.5, 70, 71.2); shade.lineTo(50, 71.2); shade.closeSubpath();
        drawVolumetric(p, mitre, shade, c, a, sw);

        p.setPen(Qt::NoPen); p.setBrush(gold);
        p.drawEllipse(QPointF(50, 11.2), 3.2, 3.2);
        p.drawEllipse(QPointF(46, 13.8), 2.15, 2.15);
        p.drawEllipse(QPointF(54, 13.8), 2.15, 2.15);

        p.setPen(roundPen(alphaOf(c.stroke, a), 2.6)); p.drawLine(QPointF(43, 38), QPointF(60.5, 26));
        p.setPen(roundPen(gold, 2.0));
        p.drawLine(QPointF(50, 24), QPointF(50, 43.5));
        p.drawLine(QPointF(42.5, 33), QPointF(57.5, 33));
        p.setPen(Qt::NoPen); p.setBrush(jewel); p.drawEllipse(QPointF(50, 33), 2.5, 2.5);

        p.setBrush(alphaOf(c.fill, a)); p.setPen(roundPen(alphaOf(c.stroke, a), 1.9));
        p.drawRoundedRect(QRectF(36, 48.8, 28, 5.0), 2.5, 2.5);
        p.setPen(roundPen(gold, 1.8)); p.drawLine(QPointF(38, 51.3), QPointF(62, 51.3));
        p.setPen(roundPen(sheen, 2.1)); p.drawLine(QPointF(40.5, 27), QPointF(39, 41));
        drawPedestal(28.0);
        break;
    }
    case PieceType::Queen: {
        QPainterPath crown, shade;
        crown.moveTo(18.5, 26.5); crown.lineTo(31, 47.5); crown.lineTo(35, 19.5); crown.lineTo(43.5, 44);
        crown.lineTo(50, 15); crown.lineTo(56.5, 44); crown.lineTo(65, 19.5); crown.lineTo(69, 47.5);
        crown.lineTo(81.5, 26.5); crown.lineTo(70.5, 71.2); crown.lineTo(29.5, 71.2); crown.closeSubpath();
        shade.moveTo(50, 15); shade.lineTo(56.5, 44); shade.lineTo(65, 19.5); shade.lineTo(69, 47.5);
        shade.lineTo(81.5, 26.5); shade.lineTo(70.5, 71.2); shade.lineTo(50, 71.2); shade.closeSubpath();
        drawVolumetric(p, crown, shade, c, a, sw);

        const QPointF tips[5] = {{18.5, 23.8}, {35, 16.8}, {50, 12.2}, {65, 16.8}, {81.5, 23.8}};
        p.setBrush(gold); p.setPen(roundPen(alphaOf(c.stroke, a), 1.6));
        for (const auto &pt : tips) p.drawEllipse(pt, 3.2, 3.2);

        p.setBrush(Qt::NoBrush);
        QPainterPath a1, a2;
        a1.moveTo(31, 54.5); a1.quadTo(50, 49, 69, 54.5);
        a2.moveTo(30, 63.5); a2.quadTo(50, 58.5, 70, 63.5);
        p.setPen(roundPen(gold, 2.2)); p.drawPath(a1);
        p.setPen(roundPen(gold, 2.0)); p.drawPath(a2);
        p.setBrush(jewel); p.setPen(roundPen(gold, 1.5)); p.drawEllipse(QPointF(50, 57.5), 3.2, 3.2);
        drawPedestal(28.5);
        break;
    }
    case PieceType::King: {
        QPainterPath cross;
        cross.moveTo(47, 7.5); cross.lineTo(53, 7.5); cross.lineTo(51.8, 13.5);
        cross.lineTo(58, 12.2); cross.lineTo(58, 17.5); cross.lineTo(51.8, 16.5);
        cross.lineTo(52.2, 24.5); cross.lineTo(47.8, 24.5); cross.lineTo(48.2, 16.5);
        cross.lineTo(42, 17.5); cross.lineTo(42, 12.2); cross.lineTo(48.2, 13.5); cross.closeSubpath();
        p.setBrush(gold); p.setPen(roundPen(alphaOf(c.stroke, a), 1.8)); p.drawPath(cross);

        QPainterPath body, shade;
        body.moveTo(50, 32);
        body.cubicTo(45, 20.5, 24.5, 21, 24, 37.5);
        body.cubicTo(23.5, 48.5, 30.5, 55.5, 31, 71.2);
        body.lineTo(69, 71.2);
        body.cubicTo(69.5, 55.5, 76.5, 48.5, 76, 37.5);
        body.cubicTo(75.5, 21, 55, 20.5, 50, 32); body.closeSubpath();
        shade.moveTo(50, 32); shade.cubicTo(55, 20.5, 75.5, 21, 76, 37.5);
        shade.cubicTo(76.5, 48.5, 69.5, 55.5, 69, 71.2); shade.lineTo(50, 71.2); shade.closeSubpath();
        drawVolumetric(p, body, shade, c, a, sw);

        p.setBrush(Qt::NoBrush); p.setPen(roundPen(gold, 1.9));
        QPainterPath lr, rr, col1, col2;
        lr.moveTo(38, 28); lr.quadTo(34, 42, 39, 54.5); p.drawPath(lr);
        rr.moveTo(62, 28); rr.quadTo(66, 42, 61, 54.5); p.drawPath(rr);
        p.setPen(roundPen(gold, 2.2)); p.drawLine(QPointF(50, 31), QPointF(50, 55.5));
        col1.moveTo(31.5, 56.5); col1.quadTo(50, 52, 68.5, 56.5); p.drawPath(col1);
        p.setPen(roundPen(gold, 1.9));
        col2.moveTo(31, 63.5); col2.quadTo(50, 59, 69, 63.5); p.drawPath(col2);
        p.setBrush(jewel); p.setPen(roundPen(gold, 1.5)); p.drawEllipse(QPointF(50, 59), 3.2, 3.2);
        drawPedestal(29.0);
        break;
    }
    default: break;
    }
}

// -----------------------------------------------------------------------------
// 2. WASHI — Kyoto Zen Lacquer & Hinoki Woodblock Chessmen
// -----------------------------------------------------------------------------
void drawWashiPiece(QPainter &p, PieceType type, const PieceMat &c, qreal a) {
    constexpr qreal sw = 2.05;
    const QColor strokeCol = alphaOf(c.stroke, a);
    const QColor kintsugi = alphaOf(c.isWhite ? QColor("#A87E39") : QColor("#D9B87A"), 0.92 * a);
    const QColor vermilion = alphaOf(QColor("#B3302A"), (c.isWhite ? 0.90 : 0.94) * a);
    const QColor sheen = alphaOf(c.isWhite ? QColor("#FFFFFF") : QColor("#F3E6CF"), (c.isWhite ? 0.72 : 0.24) * a);
    const QColor recess = alphaOf(c.isWhite ? QColor("#CBBBA0") : QColor("#0A0908"), (c.isWhite ? 0.55 : 0.80) * a);

    auto zenGrad = [&](qreal lx, qreal rx) {
        QLinearGradient g(lx, 0, rx, 0);
        if (c.isWhite) {
            g.setColorAt(0.00, alphaOf(QColor("#F1E8D9"), a));
            g.setColorAt(0.26, alphaOf(QColor("#FFFEF9"), a));
            g.setColorAt(0.56, alphaOf(QColor("#F9F3E7"), a));
            g.setColorAt(0.85, alphaOf(QColor("#E5DAC6"), a));
            g.setColorAt(1.00, alphaOf(QColor("#ECE2D0"), a));
        } else {
            g.setColorAt(0.00, alphaOf(QColor("#2D2925"), a));
            g.setColorAt(0.26, alphaOf(QColor("#423C36"), a));
            g.setColorAt(0.56, alphaOf(QColor("#231F1C"), a));
            g.setColorAt(0.86, alphaOf(QColor("#13110F"), a));
            g.setColorAt(1.00, alphaOf(QColor("#272320"), a));
        }
        return g;
    };

    auto fillZen = [&](const QPainterPath &path, qreal lx, qreal rx, qreal outline = 2.05) {
        p.setBrush(zenGrad(lx, rx));
        p.setPen(roundPen(strokeCol, outline));
        p.drawPath(path);
    };

    auto drawOrb = [&](QPointF center, qreal r, bool red = false, qreal outline = 1.85) {
        QPointF hi(center.x() - r * 0.30, center.y() - r * 0.30);
        QRadialGradient rg(hi, r * 1.45);
        if (red) {
            rg.setColorAt(0.0, alphaOf(QColor("#DF5A50"), a));
            rg.setColorAt(0.55, alphaOf(QColor("#B3302A"), a));
            rg.setColorAt(1.0, alphaOf(QColor("#7D1C18"), a));
        } else if (c.isWhite) {
            rg.setColorAt(0.0, alphaOf(QColor("#FFFFFF"), a));
            rg.setColorAt(0.55, alphaOf(QColor("#F9F3E6"), a));
            rg.setColorAt(1.0, alphaOf(QColor("#DCCEB6"), a));
        } else {
            rg.setColorAt(0.0, alphaOf(QColor("#4D463F"), a));
            rg.setColorAt(0.55, alphaOf(QColor("#231F1C"), a));
            rg.setColorAt(1.0, alphaOf(QColor("#100E0C"), a));
        }
        p.setBrush(rg); p.setPen(roundPen(strokeCol, outline));
        p.drawEllipse(center, r, r);
        p.setPen(Qt::NoPen); p.setBrush(alphaOf(QColor("#FFFFFF"), (red || c.isWhite ? 0.70 : 0.34) * a));
        qreal hr = std::max(0.8, r * 0.23);
        p.drawEllipse(hi, hr, hr);
    };

    auto drawPlinth = [&](qreal hw, bool redLine = false) {
        qreal uw = hw - 4.2;
        QPainterPath up, pl;
        up.moveTo(50 - uw + 1.5, 70.6); up.lineTo(50 + uw - 1.5, 70.6);
        up.quadTo(50 + uw + 1.0, 73.2, 50 + uw, 75.4); up.lineTo(50 - uw, 75.4);
        up.quadTo(50 - uw - 1.0, 73.2, 50 - uw + 1.5, 70.6); up.closeSubpath();
        fillZen(up, 50 - hw, 50 + hw, 1.8);

        pl.moveTo(50 - hw + 1.6, 75.2); pl.quadTo(50, 74.2, 50 + hw - 1.6, 75.2);
        pl.cubicTo(50 + hw + 1.2, 78.2, 50 + hw + 0.6, 83.2, 50 + hw - 1.4, 85.6);
        pl.lineTo(50 - hw + 1.4, 85.6);
        pl.cubicTo(50 - hw - 0.6, 83.2, 50 - hw - 1.2, 78.2, 50 - hw + 1.6, 75.2); pl.closeSubpath();
        fillZen(pl, 50 - hw, 50 + hw, 2.05);

        p.setPen(roundPen(redLine ? vermilion : kintsugi, redLine ? 2.05 : 1.65));
        p.drawLine(QPointF(50 - hw + 5.2, 80.8), QPointF(50 + hw - 5.2, 80.8));
        p.setPen(roundPen(sheen, 1.25));
        p.drawLine(QPointF(50 - hw + 5.0, 77.2), QPointF(50 + hw * 0.25, 77.2));
    };

    switch (type) {
    case PieceType::Pawn: {
        QPainterPath body;
        body.moveTo(43.2, 44.5); body.lineTo(56.8, 44.5);
        body.cubicTo(57.8, 54.5, 62.6, 63.5, 66.8, 71.2); body.lineTo(33.2, 71.2);
        body.cubicTo(37.4, 63.5, 42.2, 54.5, 43.2, 44.5); body.closeSubpath();
        fillZen(body, 33, 67);
        p.setPen(roundPen(alphaOf(kintsugi, 0.78), 1.45)); p.drawLine(QPointF(50, 49.5), QPointF(50, 67.8));
        p.setPen(roundPen(sheen, 1.85)); p.drawLine(QPointF(44.2, 49.2), QPointF(38.6, 67.6));

        QPainterPath kasa;
        kasa.moveTo(33.2, 41.2); kasa.quadTo(50, 44.2, 66.8, 41.2);
        kasa.quadTo(63.5, 46.2, 58.2, 46.4); kasa.lineTo(41.8, 46.4);
        kasa.quadTo(36.5, 46.2, 33.2, 41.2); kasa.closeSubpath();
        fillZen(kasa, 33, 67, 1.85);
        p.setPen(roundPen(kintsugi, 1.5)); p.drawLine(QPointF(38.5, 44.2), QPointF(61.5, 44.2));

        drawOrb(QPointF(50, 29.4), 11.4, false, sw);
        p.setPen(Qt::NoPen); p.setBrush(kintsugi); p.drawEllipse(QPointF(50, 16.4), 2.0, 2.0);
        drawPlinth(24.0);
        break;
    }
    case PieceType::Rook: {
        QPainterPath wall;
        wall.moveTo(36.4, 38.2); wall.lineTo(63.6, 38.2);
        wall.cubicTo(63.8, 51, 66.8, 61.5, 70.6, 71.2); wall.lineTo(29.4, 71.2);
        wall.cubicTo(33.2, 61.5, 36.2, 51, 36.4, 38.2); wall.closeSubpath();
        fillZen(wall, 29, 71);
        p.setPen(roundPen(recess, 2.1)); p.drawLine(QPointF(36.5, 41.2), QPointF(63.5, 41.2));
        p.setPen(roundPen(alphaOf(kintsugi, 0.85), 1.45));
        p.drawLine(QPointF(43.2, 45.2), QPointF(41.4, 67.5));
        p.drawLine(QPointF(56.8, 45.2), QPointF(58.6, 67.5));

        QPainterPath arch;
        arch.moveTo(46.2, 61.8); arch.lineTo(46.2, 53.6); arch.quadTo(50, 49.6, 53.8, 53.6);
        arch.lineTo(53.8, 61.8); arch.closeSubpath();
        p.setBrush(alphaOf(vermilion, 0.82)); p.setPen(roundPen(strokeCol, 1.35)); p.drawPath(arch);

        QPainterPath pagoda;
        pagoda.moveTo(21.2, 30.8); pagoda.quadTo(26.5, 29.2, 29.5, 20.4);
        pagoda.lineTo(38.2, 20.4); pagoda.lineTo(38.2, 26.8); pagoda.lineTo(45.4, 26.8);
        pagoda.lineTo(45.4, 19.2); pagoda.lineTo(54.6, 19.2); pagoda.lineTo(54.6, 26.8);
        pagoda.lineTo(61.8, 26.8); pagoda.lineTo(61.8, 20.4); pagoda.lineTo(70.5, 20.4);
        pagoda.quadTo(73.5, 29.2, 78.8, 30.8); pagoda.quadTo(71.5, 38.2, 63.8, 39.2);
        pagoda.lineTo(36.2, 39.2); pagoda.quadTo(28.5, 38.2, 21.2, 30.8); pagoda.closeSubpath();
        fillZen(pagoda, 21, 79);
        QPainterPath eave; eave.moveTo(26.4, 32.8); eave.quadTo(50, 36.2, 73.6, 32.8);
        p.setBrush(Qt::NoBrush); p.setPen(roundPen(kintsugi, 1.85)); p.drawPath(eave);
        drawPlinth(27.5);
        break;
    }
    case PieceType::Knight: {
        QPainterPath ear;
        ear.moveTo(50.2, 19.5); ear.lineTo(56.6, 13.0); ear.lineTo(59.2, 21.5); ear.closeSubpath();
        p.setBrush(alphaOf(c.isWhite ? QColor("#E2D6C2") : QColor("#181614"), a));
        p.setPen(roundPen(strokeCol, 1.85)); p.drawPath(ear);

        QPainterPath horse;
        horse.moveTo(30.4, 71.2);
        horse.cubicTo(30.6, 58.2, 41.2, 52.0, 44.4, 43.4);
        horse.quadTo(38.4, 46.8, 32.4, 48.0);
        horse.cubicTo(25.8, 48.8, 21.4, 45.0, 22.4, 39.2);
        horse.cubicTo(23.5, 33.2, 30.6, 27.2, 39.0, 22.0);
        horse.lineTo(43.8, 12.6); horse.lineTo(50.4, 18.8);
        horse.cubicTo(64.5, 22.5, 75.4, 36.5, 74.2, 53.5);
        horse.cubicTo(73.6, 60.5, 72.4, 66.2, 70.8, 71.2); horse.closeSubpath();
        fillZen(horse, 22, 75);

        p.setBrush(Qt::NoBrush);
        QPainterPath mane; mane.moveTo(55.4, 22.8); mane.cubicTo(66.2, 32.5, 68.5, 50.2, 63.2, 68.0);
        p.setPen(roundPen(kintsugi, 2.25)); p.drawPath(mane);
        QPainterPath cord; cord.moveTo(36.2, 56.2); cord.quadTo(47.0, 60.4, 58.5, 55.2);
        p.setPen(roundPen(vermilion, 1.85)); p.drawPath(cord);
        p.setPen(Qt::NoPen); p.setBrush(kintsugi); p.drawEllipse(QPointF(46.8, 58.4), 2.0, 2.0);
        p.setBrush(strokeCol); p.drawEllipse(QRectF(36.4, 28.8, 4.4, 3.0));
        p.setBrush(sheen); p.drawEllipse(QPointF(37.8, 29.8), 0.85, 0.85);
        p.setPen(roundPen(kintsugi, 1.55)); p.drawLine(QPointF(25.2, 43.2), QPointF(33.2, 41.6));
        p.setPen(roundPen(sheen, 1.9)); p.drawLine(QPointF(30.4, 30.8), QPointF(41.2, 22.0));
        drawPlinth(27.5);
        break;
    }
    case PieceType::Bishop: {
        QPainterPath robe;
        robe.moveTo(41.2, 51.2); robe.lineTo(58.8, 51.2);
        robe.cubicTo(61.4, 58.8, 66.0, 65.2, 69.6, 71.2); robe.lineTo(30.4, 71.2);
        robe.cubicTo(34.0, 65.2, 38.6, 58.8, 41.2, 51.2); robe.closeSubpath();
        fillZen(robe, 30, 70);
        p.setPen(roundPen(kintsugi, 1.6)); p.drawLine(QPointF(43.4, 54.0), QPointF(60.5, 68.4));

        QPainterPath mitre;
        mitre.moveTo(50, 15.6); mitre.cubicTo(59.2, 21.8, 64.4, 27.5, 64.6, 31.8);
        mitre.lineTo(50.2, 40.6); mitre.lineTo(53.0, 42.6); mitre.lineTo(64.8, 35.4);
        mitre.cubicTo(64.8, 42.4, 61.8, 47.8, 57.6, 51.2); mitre.lineTo(42.4, 51.2);
        mitre.cubicTo(33.4, 44.2, 34.4, 26.2, 50, 15.6); mitre.closeSubpath();
        fillZen(mitre, 34, 66);
        p.setPen(roundPen(kintsugi, 2.0)); p.drawLine(QPointF(50.4, 40.8), QPointF(64.2, 32.8));

        QPainterPath col;
        col.moveTo(35.6, 49.4); col.quadTo(50, 52.4, 64.4, 49.4);
        col.quadTo(62.2, 54.0, 58.6, 54.2); col.lineTo(41.4, 54.2);
        col.quadTo(37.8, 54.0, 35.6, 49.4); col.closeSubpath();
        fillZen(col, 35, 65, 1.8);
        p.setPen(roundPen(vermilion, 1.9)); p.drawLine(QPointF(40.2, 52.0), QPointF(59.8, 52.0));
        drawOrb(QPointF(50, 12.6), 3.6, false, 1.75);
        drawPlinth(27.5);
        break;
    }
    case PieceType::Queen: {
        QPainterPath kimono;
        kimono.moveTo(35.4, 51.4); kimono.lineTo(64.6, 51.4);
        kimono.cubicTo(65.0, 59.0, 67.6, 65.2, 70.6, 71.2); kimono.lineTo(29.4, 71.2);
        kimono.cubicTo(32.4, 65.2, 35.0, 59.0, 35.4, 51.4); kimono.closeSubpath();
        fillZen(kimono, 29, 71);

        QPainterPath crown;
        crown.moveTo(19.6, 28.4); crown.quadTo(28.0, 39.2, 33.4, 42.4); crown.quadTo(34.6, 31.8, 36.4, 21.8);
        crown.quadTo(41.8, 35.2, 44.6, 39.6); crown.quadTo(47.4, 27.8, 50.0, 17.4);
        crown.quadTo(52.6, 27.8, 55.4, 39.6); crown.quadTo(58.2, 35.2, 63.6, 21.8);
        crown.quadTo(65.4, 31.8, 66.6, 42.4); crown.quadTo(72.0, 39.2, 80.4, 28.4);
        crown.cubicTo(75.5, 39.8, 70.2, 46.8, 65.2, 51.8); crown.lineTo(34.8, 51.8);
        crown.cubicTo(29.8, 46.8, 24.5, 39.8, 19.6, 28.4); crown.closeSubpath();
        fillZen(crown, 19, 81);

        p.setPen(roundPen(alphaOf(kintsugi, 0.72), 1.5)); p.drawLine(QPointF(50, 46.5), QPointF(50, 25));
        drawOrb(QPointF(19.6, 26.2), 2.9, false, 1.65);
        drawOrb(QPointF(36.4, 19.6), 3.1, false, 1.65);
        drawOrb(QPointF(50.0, 14.4), 3.9, true, 1.75);
        drawOrb(QPointF(63.6, 19.6), 3.1, false, 1.65);
        drawOrb(QPointF(80.4, 26.2), 2.9, false, 1.65);

        p.setBrush(zenGrad(32, 68)); p.setPen(roundPen(strokeCol, 1.85));
        p.drawRoundedRect(QRectF(33.2, 50.0, 33.6, 7.2), 3.4, 3.4);
        p.setPen(roundPen(kintsugi, 1.9)); p.drawLine(QPointF(36.5, 53.6), QPointF(63.5, 53.6));
        p.setPen(Qt::NoPen); p.setBrush(vermilion); p.drawEllipse(QPointF(50, 53.6), 2.1, 2.1);
        drawPlinth(28.5);
        break;
    }
    case PieceType::King: {
        QPainterPath robe;
        robe.moveTo(34.5, 51.6); robe.lineTo(65.5, 51.6);
        robe.cubicTo(66.2, 59.2, 68.6, 65.2, 71.4, 71.2); robe.lineTo(28.6, 71.2);
        robe.cubicTo(31.4, 65.2, 33.8, 59.2, 34.5, 51.6); robe.closeSubpath();
        fillZen(robe, 28, 72);

        QPainterPath torii;
        torii.moveTo(41.2, 11.4); torii.quadTo(50, 14.0, 58.8, 11.4); torii.lineTo(57.8, 15.8);
        torii.quadTo(54.2, 16.8, 52.0, 16.8); torii.lineTo(52.0, 24.4); torii.lineTo(48.0, 24.4);
        torii.lineTo(48.0, 16.8); torii.quadTo(45.8, 16.8, 42.2, 15.8); torii.closeSubpath();
        fillZen(torii, 41, 59, 1.75);
        p.setPen(roundPen(strokeCol, 2.4)); p.drawLine(QPointF(50, 8.2), QPointF(50, 13.0));

        QPainterPath crown;
        crown.moveTo(50, 24.2);
        crown.cubicTo(65.5, 24.2, 75.5, 33.2, 73.6, 43.2);
        crown.cubicTo(72.6, 47.6, 69.2, 50.6, 65.5, 52.2); crown.lineTo(34.5, 52.2);
        crown.cubicTo(30.8, 50.6, 27.4, 47.6, 26.4, 43.2);
        crown.cubicTo(24.5, 33.2, 34.5, 24.2, 50, 24.2); crown.closeSubpath();
        fillZen(crown, 26, 74);

        QPainterPath cresc; cresc.moveTo(33.2, 34.4); cresc.quadTo(50, 45.8, 66.8, 34.4);
        p.setBrush(Qt::NoBrush); p.setPen(roundPen(kintsugi, 2.45)); p.drawPath(cresc);
        p.setBrush(vermilion); p.setPen(roundPen(kintsugi, 1.1)); p.drawEllipse(QPointF(50, 33.6), 3.0, 3.0);

        p.setBrush(zenGrad(32, 68)); p.setPen(roundPen(strokeCol, 1.9));
        p.drawRoundedRect(QRectF(32.5, 50.4, 35.0, 7.6), 3.6, 3.6);
        p.setPen(roundPen(kintsugi, 2.0)); p.drawLine(QPointF(35.8, 54.2), QPointF(64.2, 54.2));
        drawPlinth(29.0, true);
        break;
    }
    default: break;
    }
}

// -----------------------------------------------------------------------------
// 3. FABLE — Friendly Storybook Characters
// -----------------------------------------------------------------------------
void drawFablePiece(QPainter &p, PieceType type, const PieceMat &c, qreal a, FableExpression expr) {
    constexpr qreal sw = 2.8;
    const QColor cheek = alphaOf(c.isWhite ? QColor("#F2A594") : QColor("#E68A8A"), 0.55 * a);
    const QColor eyeCol = alphaOf(c.isWhite ? QColor("#2B2219") : QColor("#FFF8E8"), a);
    const QColor spark = alphaOf(c.isWhite ? QColor("#FFFFFF") : QColor("#232B3D"), a);

    auto drawFace = [&](qreal cx, qreal cy, qreal sp = 7.5, qreal er = 2.9) {
        p.setPen(Qt::NoPen); p.setBrush(cheek);
        p.drawEllipse(QPointF(cx - sp - 2.8, cy + 3.5), 3.2, 3.2);
        p.drawEllipse(QPointF(cx + sp + 2.8, cy + 3.5), 3.2, 3.2);

        if (expr == FableExpression::Dazed) {
            p.setPen(roundPen(eyeCol, 2.2));
            for (qreal ex : {cx - sp, cx + sp}) {
                p.drawLine(QPointF(ex - 2.7, cy - 2.7), QPointF(ex + 2.7, cy + 2.7));
                p.drawLine(QPointF(ex + 2.7, cy - 2.7), QPointF(ex - 2.7, cy + 2.7));
            }
            p.setBrush(Qt::NoBrush); p.setPen(roundPen(eyeCol, 2.0));
            p.drawEllipse(QPointF(cx, cy + 5.8), 2.4, 2.4);
        } else {
            for (qreal ex : {cx - sp, cx + sp}) {
                p.setPen(Qt::NoPen); p.setBrush(eyeCol); p.drawEllipse(QPointF(ex, cy), er, er);
                p.setBrush(spark); p.drawEllipse(QPointF(ex - 0.8, cy - 0.9), er * 0.39, er * 0.39);
            }
            if (expr == FableExpression::Charging) {
                p.setPen(roundPen(eyeCol, 2.2));
                p.drawLine(QPointF(cx - sp - 3, cy - 5.2), QPointF(cx - sp + 3, cy - 3.0));
                p.drawLine(QPointF(cx + sp + 3, cy - 5.2), QPointF(cx + sp - 3, cy - 3.0));
            }
            QPainterPath smile;
            smile.moveTo(cx - 4, cy + 4.4);
            smile.quadTo(cx, cy + (expr == FableExpression::Charging ? 7.5 : 8.0), cx + 4, cy + 4.4);
            p.setBrush(Qt::NoBrush); p.setPen(roundPen(eyeCol, 2.0)); p.drawPath(smile);
        }
    };

    switch (type) {
    case PieceType::Pawn: {
        QPainterPath body;
        body.moveTo(31, 83); body.cubicTo(29, 65, 34, 54, 40, 50);
        body.lineTo(60, 50); body.cubicTo(66, 54, 71, 65, 69, 83); body.closeSubpath();
        fillAndStroke(p, body, c, a, sw);
        p.setPen(Qt::NoPen); p.setBrush(alphaOf(c.detail, a)); p.drawRoundedRect(QRectF(37, 49, 26, 6), 3, 3);
        p.setBrush(alphaOf(c.fill, a)); p.setPen(roundPen(alphaOf(c.stroke, a), sw));
        p.drawEllipse(QPointF(50, 36), 16.5, 16.5);
        p.setPen(Qt::NoPen); p.setBrush(alphaOf(c.detail, a)); p.drawEllipse(QPointF(50, 18), 4.2, 4.2);
        drawFace(50, 36, 6.5, 2.6);
        break;
    }
    case PieceType::Rook: {
        QPainterPath tower;
        tower.moveTo(26, 22); tower.lineTo(37, 22); tower.lineTo(37, 30); tower.lineTo(44.5, 30); tower.lineTo(44.5, 22);
        tower.lineTo(55.5, 22); tower.lineTo(55.5, 30); tower.lineTo(63, 30); tower.lineTo(63, 22); tower.lineTo(74, 22);
        tower.lineTo(74, 39); tower.lineTo(70, 43); tower.lineTo(73, 83); tower.lineTo(27, 83);
        tower.lineTo(30, 43); tower.lineTo(26, 39); tower.closeSubpath();
        fillAndStroke(p, tower, c, a, sw);
        QPainterPath door;
        door.moveTo(43, 83); door.lineTo(43, 72); door.cubicTo(43, 66, 57, 66, 57, 72); door.lineTo(57, 83); door.closeSubpath();
        p.setBrush(alphaOf(c.detail, 0.85 * a)); p.setPen(roundPen(alphaOf(c.stroke, a), 2.0)); p.drawPath(door);
        drawFace(50, 51, 8.5, 2.9);
        break;
    }
    case PieceType::Knight: {
        QPainterPath pony;
        pony.moveTo(29, 83); pony.cubicTo(29, 66, 38, 57, 41, 50);
        pony.cubicTo(32, 54, 22, 51, 21, 42); pony.cubicTo(20, 34, 28, 26, 38, 23);
        pony.lineTo(42, 13); pony.quadTo(49, 15, 52, 22); pony.lineTo(59, 15); pony.lineTo(62, 25);
        pony.cubicTo(74, 33, 77, 55, 72, 83); pony.closeSubpath();
        fillAndStroke(p, pony, c, a, sw);
        p.setPen(Qt::NoPen); p.setBrush(alphaOf(c.detail, a));
        p.drawEllipse(QPointF(64, 34), 5.0, 5.0);
        p.drawEllipse(QPointF(67, 45), 5.0, 5.0);
        p.drawEllipse(QPointF(67, 57), 5.0, 5.0);
        p.setBrush(cheek); p.drawEllipse(QPointF(34, 41), 3.5, 3.5);
        if (expr == FableExpression::Dazed) {
            p.setPen(roundPen(eyeCol, 2.3));
            p.drawLine(QPointF(37, 31), QPointF(43, 37));
            p.drawLine(QPointF(43, 31), QPointF(37, 37));
        } else {
            p.setBrush(eyeCol); p.drawEllipse(QPointF(40, 34), 3.3, 3.3);
            p.setBrush(spark); p.drawEllipse(QPointF(39, 33), 1.3, 1.3);
        }
        p.setBrush(alphaOf(c.stroke, 0.7 * a)); p.drawEllipse(QPointF(26.5, 41), 1.6, 1.6);
        break;
    }
    case PieceType::Bishop: {
        QPainterPath robe;
        robe.moveTo(30, 83); robe.cubicTo(31, 65, 36, 54, 42, 50);
        robe.lineTo(58, 50); robe.cubicTo(64, 54, 69, 65, 70, 83); robe.closeSubpath();
        fillAndStroke(p, robe, c, a, sw);
        p.setBrush(alphaOf(c.fill, a)); p.setPen(roundPen(alphaOf(c.stroke, a), sw));
        p.drawEllipse(QPointF(50, 46), 14, 14);
        QPainterPath hat;
        hat.moveTo(27, 38); hat.quadTo(50, 33, 73, 38); hat.lineTo(62, 32);
        hat.quadTo(59, 18, 52, 11); hat.quadTo(42, 19, 37, 32); hat.closeSubpath();
        p.setBrush(alphaOf(c.detail, a)); p.setPen(roundPen(alphaOf(c.stroke, a), 2.4)); p.drawPath(hat);
        p.setPen(Qt::NoPen); p.setBrush(alphaOf(c.fill, a)); p.drawEllipse(QPointF(50, 24), 2.8, 2.8);
        drawFace(50, 48, 6.2, 2.5);
        break;
    }
    case PieceType::Queen: {
        QPainterPath gown;
        gown.moveTo(26, 83); gown.cubicTo(28, 64, 34, 54, 40, 50);
        gown.lineTo(60, 50); gown.cubicTo(66, 54, 72, 64, 74, 83); gown.closeSubpath();
        fillAndStroke(p, gown, c, a, sw);
        p.setPen(Qt::NoPen); p.setBrush(alphaOf(c.detail, a)); p.drawRoundedRect(QRectF(36, 52, 28, 6), 3, 3);
        p.setBrush(alphaOf(c.fill, a)); p.setPen(roundPen(alphaOf(c.stroke, a), sw));
        p.drawEllipse(QPointF(50, 42), 15.5, 15.5);
        QPainterPath tiara;
        tiara.moveTo(33, 30); tiara.lineTo(35, 17); tiara.lineTo(43, 24); tiara.lineTo(50, 13);
        tiara.lineTo(57, 24); tiara.lineTo(65, 17); tiara.lineTo(67, 30); tiara.closeSubpath();
        p.setBrush(alphaOf(c.detail, a)); p.setPen(roundPen(alphaOf(c.stroke, a), 2.2)); p.drawPath(tiara);
        p.setPen(Qt::NoPen); p.setBrush(alphaOf(QColor("#E05A52"), a)); p.drawEllipse(QPointF(50, 23), 2.7, 2.7);
        drawFace(50, 43, 6.8, 2.6);
        break;
    }
    case PieceType::King: {
        QPainterPath cloak;
        cloak.moveTo(25, 83); cloak.cubicTo(26, 62, 32, 52, 38, 49);
        cloak.lineTo(62, 49); cloak.cubicTo(68, 52, 74, 62, 75, 83); cloak.closeSubpath();
        fillAndStroke(p, cloak, c, a, sw);
        p.setPen(Qt::NoPen); p.setBrush(alphaOf(c.detail, a)); p.drawRoundedRect(QRectF(35, 51, 30, 6.5), 3.2, 3.2);
        p.setBrush(alphaOf(c.fill, a)); p.setPen(roundPen(alphaOf(c.stroke, a), sw));
        p.drawEllipse(QPointF(50, 42), 16.5, 16.5);
        QPainterPath crown;
        crown.moveTo(33, 29); crown.lineTo(31, 17); crown.lineTo(42, 22); crown.lineTo(50, 14);
        crown.lineTo(58, 22); crown.lineTo(69, 17); crown.lineTo(67, 29); crown.closeSubpath();
        p.setBrush(alphaOf(c.detail, a)); p.setPen(roundPen(alphaOf(c.stroke, a), 2.3)); p.drawPath(crown);
        p.setPen(roundPen(alphaOf(c.stroke, a), 2.8)); p.drawLine(QPointF(50, 7.5), QPointF(50, 15));
        p.setPen(roundPen(alphaOf(c.stroke, a), 2.6)); p.drawLine(QPointF(46, 11), QPointF(54, 11));
        drawFace(50, 43, 7.2, 2.7);
        break;
    }
    default: break;
    }
}

// -----------------------------------------------------------------------------
// 4. MODERN & OMARCHY — Crisp Flat Architectural Silhouettes
// -----------------------------------------------------------------------------
void drawModernPiece(QPainter &p, PieceType type, const PieceMat &c, qreal a) {
    constexpr qreal sw = 2.0;
    const QColor bodyFill = alphaOf(c.fill, a);
    const QColor secFill = alphaOf(c.shade, a);
    const QColor strokeCol = alphaOf(c.stroke, a);
    const QColor gold = alphaOf(c.detail, a);

    auto fillFlat = [&](const QPainterPath &path, const QColor &fill, qreal outline = 2.0) {
        p.setBrush(fill); p.setPen(roundPen(strokeCol, outline)); p.drawPath(path);
    };
    auto flatOrb = [&](QPointF center, qreal r, bool solidGold = false, qreal outline = 1.85) {
        p.setBrush(solidGold ? gold : bodyFill); p.setPen(roundPen(strokeCol, outline));
        p.drawEllipse(center, r, r);
    };
    auto flatCollar = [&](qreal yTop, qreal hw, qreal h) {
        p.setBrush(gold); p.setPen(roundPen(strokeCol, 1.5));
        p.drawRoundedRect(QRectF(50 - hw, yTop, hw * 2, h), h * 0.5, h * 0.5);
    };
    auto flatPlinth = [&](qreal hw, bool doubleGold = false) {
        qreal cw = hw - 4.4;
        QPainterPath up, pl;
        up.moveTo(50 - cw + 2.2, 70.8); up.lineTo(50 + cw - 2.2, 70.8);
        up.lineTo(50 + cw, 75.2); up.lineTo(50 - cw, 75.2); up.closeSubpath();
        fillFlat(up, bodyFill, 1.8);
        pl.moveTo(50 - hw + 2.4, 75.2); pl.lineTo(50 + hw - 2.4, 75.2);
        pl.lineTo(50 + hw, 85.4); pl.lineTo(50 - hw, 85.4); pl.closeSubpath();
        fillFlat(pl, bodyFill, 2.0);
        p.setPen(QPen(gold, doubleGold ? 2.2 : 1.8, Qt::SolidLine, Qt::FlatCap));
        p.drawLine(QPointF(50 - hw + 4.8, 80.5), QPointF(50 + hw - 4.8, 80.5));
        if (doubleGold) {
            p.setPen(QPen(gold, 1.45, Qt::SolidLine, Qt::FlatCap));
            p.drawLine(QPointF(50 - cw + 4.4, 73.0), QPointF(50 + cw - 4.4, 73.0));
        }
    };

    switch (type) {
    case PieceType::Pawn: {
        QPainterPath col;
        col.moveTo(43.2, 44.2); col.lineTo(56.8, 44.2);
        col.cubicTo(57.4, 54.4, 62.6, 63.4, 66.8, 71.0); col.lineTo(33.2, 71.0);
        col.cubicTo(37.4, 63.4, 42.6, 54.4, 43.2, 44.2); col.closeSubpath();
        fillFlat(col, bodyFill);
        p.setPen(roundPen(alphaOf(c.detail, 0.78 * a), 1.5)); p.drawLine(QPointF(50, 49), QPointF(50, 68.4));
        flatCollar(41.2, 13.6, 4.0);
        flatOrb(QPointF(50, 29.0), 11.4, false, sw);
        flatPlinth(24.5);
        break;
    }
    case PieceType::Rook: {
        QPainterPath shaft, crown;
        shaft.moveTo(35.8, 38.2); shaft.lineTo(64.2, 38.2); shaft.lineTo(68.2, 71.0); shaft.lineTo(31.8, 71.0); shaft.closeSubpath();
        fillFlat(shaft, bodyFill);
        p.setPen(roundPen(alphaOf(c.detail, 0.82 * a), 1.9)); p.drawLine(QPointF(50, 43), QPointF(50, 67.6));
        crown.moveTo(25.4, 18.8); crown.lineTo(35.8, 18.8); crown.lineTo(35.8, 26.8);
        crown.lineTo(44.4, 26.8); crown.lineTo(44.4, 18.8); crown.lineTo(55.6, 18.8);
        crown.lineTo(55.6, 26.8); crown.lineTo(64.2, 26.8); crown.lineTo(64.2, 18.8);
        crown.lineTo(74.6, 18.8); crown.lineTo(74.6, 32.4); crown.lineTo(65.2, 37.8);
        crown.lineTo(34.8, 37.8); crown.lineTo(25.4, 32.4); crown.closeSubpath();
        fillFlat(crown, bodyFill);
        flatCollar(35.6, 17.6, 3.8);
        flatPlinth(27.5);
        break;
    }
    case PieceType::Knight: {
        QPainterPath rearEar, st;
        rearEar.moveTo(50.0, 19.6); rearEar.lineTo(56.4, 11.8); rearEar.lineTo(59.4, 21.4); rearEar.closeSubpath();
        fillFlat(rearEar, secFill, 1.8);
        st.moveTo(29.8, 71.0);
        st.cubicTo(30.4, 57.6, 41.2, 52.0, 44.6, 43.2);
        st.quadTo(38.4, 46.8, 31.8, 48.0);
        st.cubicTo(25.4, 48.8, 21.0, 45.2, 22.0, 39.0);
        st.cubicTo(23.0, 33.0, 30.2, 26.8, 38.8, 21.4);
        st.lineTo(43.8, 11.4); st.lineTo(50.6, 18.2);
        st.cubicTo(65.6, 21.6, 76.2, 36.2, 74.6, 54.6);
        st.cubicTo(74.0, 61.2, 72.6, 66.4, 70.8, 71.0); st.closeSubpath();
        fillFlat(st, bodyFill);

        QPainterPath mane; mane.moveTo(54.8, 22.0); mane.cubicTo(66.8, 31.2, 69.2, 49.4, 63.8, 68.4);
        p.setBrush(Qt::NoBrush); p.setPen(roundPen(gold, 2.2)); p.drawPath(mane);
        QPainterPath eye; eye.moveTo(35.2, 30.6); eye.lineTo(38.4, 28.4); eye.lineTo(41.4, 30.4); eye.lineTo(38.2, 32.2); eye.closeSubpath();
        p.setPen(Qt::NoPen); p.setBrush(gold); p.drawPath(eye);
        p.setPen(roundPen(gold, 1.55)); p.drawLine(QPointF(25.2, 43.2), QPointF(33.4, 41.4));
        flatPlinth(27.5);
        break;
    }
    case PieceType::Bishop: {
        QPainterPath stem, mitre;
        stem.moveTo(41.4, 51.6); stem.lineTo(58.6, 51.6);
        stem.cubicTo(60.4, 59.0, 64.6, 65.2, 67.8, 71.0); stem.lineTo(32.2, 71.0);
        stem.cubicTo(35.4, 65.2, 39.6, 59.0, 41.4, 51.6); stem.closeSubpath();
        fillFlat(stem, bodyFill);
        p.setPen(roundPen(alphaOf(c.detail, 0.78 * a), 1.5)); p.drawLine(QPointF(50, 55.4), QPointF(50, 68.6));

        mitre.moveTo(50, 17.6); mitre.cubicTo(58.4, 22.0, 63.4, 27.4, 64.4, 31.4);
        mitre.lineTo(49.2, 40.4); mitre.lineTo(52.2, 42.6); mitre.lineTo(64.8, 35.0);
        mitre.cubicTo(65.0, 42.2, 62.0, 47.6, 57.8, 51.6); mitre.lineTo(42.2, 51.6);
        mitre.cubicTo(33.4, 44.0, 34.4, 26.0, 50, 17.6); mitre.closeSubpath();
        fillFlat(mitre, bodyFill);
        p.setPen(roundPen(gold, 2.15)); p.drawLine(QPointF(49.8, 40.4), QPointF(64.2, 32.0));
        flatOrb(QPointF(50, 12.6), 3.9, true, 1.6);
        flatCollar(49.4, 14.8, 4.0);
        flatPlinth(27.5);
        break;
    }
    case PieceType::Queen: {
        QPainterPath col, cor;
        col.moveTo(35.8, 50.6); col.lineTo(64.2, 50.6);
        col.cubicTo(64.6, 58.2, 67.2, 64.8, 70.0, 71.0); col.lineTo(30.0, 71.0);
        col.cubicTo(32.8, 64.8, 35.4, 58.2, 35.8, 50.6); col.closeSubpath();
        fillFlat(col, bodyFill);

        cor.moveTo(19.6, 27.2); cor.quadTo(27.8, 39.2, 32.8, 42.8); cor.quadTo(34.2, 32.0, 36.0, 21.0);
        cor.quadTo(41.2, 34.8, 44.4, 39.8); cor.quadTo(47.4, 28.0, 50.0, 16.6);
        cor.quadTo(52.6, 28.0, 55.6, 39.8); cor.quadTo(58.8, 34.8, 64.0, 21.0);
        cor.quadTo(65.8, 32.0, 67.2, 42.8); cor.quadTo(72.2, 39.2, 80.4, 27.2);
        cor.cubicTo(75.4, 39.0, 70.0, 46.2, 65.2, 51.0); cor.lineTo(34.8, 51.0);
        cor.cubicTo(30.0, 46.2, 24.6, 39.0, 19.6, 27.2); cor.closeSubpath();
        fillFlat(cor, bodyFill);

        flatOrb(QPointF(19.6, 24.6), 2.9, true, 1.5);
        flatOrb(QPointF(36.0, 18.4), 3.1, true, 1.5);
        flatOrb(QPointF(50.0, 13.6), 3.8, true, 1.5);
        flatOrb(QPointF(64.0, 18.4), 3.1, true, 1.5);
        flatOrb(QPointF(80.4, 24.6), 2.9, true, 1.5);
        flatCollar(49.4, 16.6, 4.2);
        QPainterPath gem; gem.moveTo(50, 58.2); gem.lineTo(53.4, 62.0); gem.lineTo(50, 65.8); gem.lineTo(46.6, 62.0); gem.closeSubpath();
        p.setPen(Qt::NoPen); p.setBrush(gold); p.drawPath(gem);
        flatPlinth(28.5);
        break;
    }
    case PieceType::King: {
        QPainterPath col, cross, ch;
        col.moveTo(35.0, 50.8); col.lineTo(65.0, 50.8);
        col.cubicTo(65.6, 58.4, 68.0, 65.0, 70.8, 71.0); col.lineTo(29.2, 71.0);
        col.cubicTo(32.0, 65.0, 34.4, 58.4, 35.0, 50.8); col.closeSubpath();
        fillFlat(col, bodyFill);
        p.setPen(roundPen(alphaOf(c.detail, 0.82 * a), 1.85)); p.drawLine(QPointF(50, 55), QPointF(50, 68.6));

        cross.moveTo(47.4, 7.0); cross.lineTo(52.6, 7.0); cross.lineTo(52.0, 12.6);
        cross.lineTo(57.8, 12.0); cross.lineTo(57.8, 16.6); cross.lineTo(52.0, 16.0);
        cross.lineTo(52.4, 22.8); cross.lineTo(47.6, 22.8); cross.lineTo(48.0, 16.0);
        cross.lineTo(42.2, 16.6); cross.lineTo(42.2, 12.0); cross.lineTo(48.0, 12.6); cross.closeSubpath();
        fillFlat(cross, gold, 1.6);
        flatOrb(QPointF(50, 23.6), 3.4, true, 1.5);

        ch.moveTo(26.8, 31.2); ch.quadTo(50, 21.8, 73.2, 31.2);
        ch.cubicTo(73.4, 41.2, 68.6, 47.4, 64.8, 51.4); ch.lineTo(35.2, 51.4);
        ch.cubicTo(31.4, 47.4, 26.6, 41.2, 26.8, 31.2); ch.closeSubpath();
        fillFlat(ch, bodyFill);
        p.setBrush(Qt::NoBrush); p.setPen(roundPen(gold, 2.15)); p.drawLine(QPointF(50, 27.6), QPointF(50, 49.0));
        QPainterPath rim; rim.moveTo(31.8, 45.2); rim.quadTo(50, 41.6, 68.2, 45.2);
        p.setPen(roundPen(gold, 1.75)); p.drawPath(rim);
        flatCollar(49.4, 17.6, 4.4);
        flatPlinth(29.0, true);
        break;
    }
    default: break;
    }
}

// -----------------------------------------------------------------------------
// 5. WALNUT — 1849 Collector Staunton (Lathe-Turned Boxwood & Rosewood)
// -----------------------------------------------------------------------------
void drawWalnutPiece(QPainter &p, PieceType type, const PieceMat &c, qreal a) {
    constexpr qreal sw = 2.15;
    const QColor strokeCol = alphaOf(c.stroke, a);
    const QColor deepShadow = alphaOf(c.isWhite ? QColor("#9F7747") : QColor("#100703"), (c.isWhite ? 0.45 : 0.72) * a);
    const QColor warmGroove = alphaOf(c.isWhite ? QColor("#AE834E") : QColor("#C99D68"), (c.isWhite ? 0.78 : 0.62) * a);
    const QColor sheen = alphaOf(c.isWhite ? QColor("#FFFEFA") : QColor("#F3CFA0"), (c.isWhite ? 0.76 : 0.36) * a);
    const QColor goldInlay = alphaOf(QColor("#E0B462"), 0.94 * a);

    auto woodGrad = [&](qreal lx, qreal rx) {
        QLinearGradient g(lx, 0, rx, 0);
        if (c.isWhite) {
            g.setColorAt(0.00, alphaOf(QColor("#E6CFA9"), a));
            g.setColorAt(0.22, alphaOf(QColor("#FFFDF7"), a));
            g.setColorAt(0.46, alphaOf(QColor("#F7E9CF"), a));
            g.setColorAt(0.76, alphaOf(QColor("#D5B380"), a));
            g.setColorAt(0.92, alphaOf(QColor("#BC925B"), a));
            g.setColorAt(1.00, alphaOf(QColor("#D7B685"), a));
        } else {
            g.setColorAt(0.00, alphaOf(QColor("#492917"), a));
            g.setColorAt(0.22, alphaOf(QColor("#6E4327"), a));
            g.setColorAt(0.46, alphaOf(QColor("#402313"), a));
            g.setColorAt(0.76, alphaOf(QColor("#251209"), a));
            g.setColorAt(0.92, alphaOf(QColor("#150904"), a));
            g.setColorAt(1.00, alphaOf(QColor("#391F11"), a));
        }
        return g;
    };

    auto fillLathe = [&](const QPainterPath &path, qreal lx, qreal rx, qreal outline = 2.15) {
        p.setBrush(woodGrad(lx, rx)); p.setPen(roundPen(strokeCol, outline)); p.drawPath(path);
    };

    auto turnedSphere = [&](QPointF center, qreal r, qreal outline = 2.0) {
        QPointF hi(center.x() - r * 0.32, center.y() - r * 0.32);
        QRadialGradient rg(hi, r * 1.48);
        if (c.isWhite) {
            rg.setColorAt(0.0, alphaOf(QColor("#FFFFFF"), a));
            rg.setColorAt(0.35, alphaOf(QColor("#F9EED8"), a));
            rg.setColorAt(0.75, alphaOf(QColor("#D8B785"), a));
            rg.setColorAt(1.0, alphaOf(QColor("#B78C56"), a));
        } else {
            rg.setColorAt(0.0, alphaOf(QColor("#835434"), a));
            rg.setColorAt(0.35, alphaOf(QColor("#4C2B17"), a));
            rg.setColorAt(0.75, alphaOf(QColor("#281309"), a));
            rg.setColorAt(1.0, alphaOf(QColor("#130803"), a));
        }
        p.setBrush(rg); p.setPen(roundPen(strokeCol, outline)); p.drawEllipse(center, r, r);
        p.setPen(Qt::NoPen); p.setBrush(sheen);
        qreal hr = std::max(0.85, r * 0.24);
        p.drawEllipse(hi, hr, hr);
    };

    auto turnedCollar = [&](qreal yTop, qreal hw, qreal h, qreal outline = 1.9) {
        qreal l = 50 - hw;
        p.setBrush(woodGrad(l, 50 + hw)); p.setPen(roundPen(strokeCol, outline));
        p.drawRoundedRect(QRectF(l, yTop, hw * 2, h), h * 0.5, h * 0.5);
        p.setPen(roundPen(sheen, 1.2));
        p.drawLine(QPointF(l + 3.5, yTop + h * 0.30), QPointF(50 + hw * 0.28, yTop + h * 0.30));
    };

    auto pedestal = [&](qreal hw, bool goldRim = false) {
        qreal tw = hw - 9.5, mw = hw - 4.0;
        QPainterPath sc, pl;
        sc.moveTo(50 - tw, 67.2); sc.lineTo(50 + tw, 67.2);
        sc.quadTo(50 + tw + 1.2, 70.6, 50 + mw, 72.2); sc.lineTo(50 - mw, 72.2);
        sc.quadTo(50 - tw - 1.2, 70.6, 50 - tw, 67.2); sc.closeSubpath();
        fillLathe(sc, 50 - hw, 50 + hw, 1.85);
        turnedCollar(71.4, hw - 2.6, 4.6, 1.85);

        pl.moveTo(50 - hw + 2.2, 75.8); pl.lineTo(50 + hw - 2.2, 75.8);
        pl.cubicTo(50 + hw + 0.6, 77.6, 50 + hw + 0.4, 82.6, 50 + hw - 0.8, 85.4);
        pl.lineTo(50 - hw + 0.8, 85.4);
        pl.cubicTo(50 - hw - 0.4, 82.6, 50 - hw - 0.6, 77.6, 50 - hw + 2.2, 75.8); pl.closeSubpath();
        fillLathe(pl, 50 - hw, 50 + hw, 2.15);

        p.setPen(roundPen(goldRim ? goldInlay : warmGroove, goldRim ? 2.0 : 1.45));
        p.drawLine(QPointF(50 - hw + 4.2, 81.4), QPointF(50 + hw - 4.2, 81.4));
    };

    switch (type) {
    case PieceType::Pawn: {
        QPainterPath stem;
        stem.moveTo(43.4, 43.2); stem.lineTo(56.6, 43.2);
        stem.cubicTo(57.2, 53.0, 62.5, 61.5, 66.2, 68.0); stem.lineTo(33.8, 68.0);
        stem.cubicTo(37.5, 61.5, 42.8, 53.0, 43.4, 43.2); stem.closeSubpath();
        fillLathe(stem, 33, 67);
        turnedCollar(40.0, 15.2, 4.6, 1.9);
        turnedCollar(37.2, 9.8, 3.4, 1.65);
        turnedSphere(QPointF(50, 26.8), 11.8, sw);
        pedestal(24.5);
        break;
    }
    case PieceType::Rook: {
        QPainterPath col, tur;
        col.moveTo(35.8, 39.2); col.lineTo(64.2, 39.2);
        col.cubicTo(64.2, 51, 66.5, 61, 68.5, 68.0); col.lineTo(31.5, 68.0);
        col.cubicTo(33.5, 61, 35.8, 51, 35.8, 39.2); col.closeSubpath();
        fillLathe(col, 31, 69);
        turnedCollar(35.8, 16.5, 4.4, 1.9);
        p.setPen(Qt::NoPen); p.setBrush(deepShadow); p.drawRect(QRectF(33.5, 20.5, 33, 8.5));

        tur.moveTo(25.2, 17.6); tur.lineTo(35.4, 17.6); tur.lineTo(35.4, 26.2);
        tur.lineTo(44.2, 26.2); tur.lineTo(44.2, 17.6); tur.lineTo(55.8, 17.6);
        tur.lineTo(55.8, 26.2); tur.lineTo(64.6, 26.2); tur.lineTo(64.6, 17.6);
        tur.lineTo(74.8, 17.6); tur.lineTo(74.8, 31.8);
        tur.quadTo(71.5, 35.5, 66.2, 36.6); tur.lineTo(33.8, 36.6);
        tur.quadTo(28.5, 35.5, 25.2, 31.8); tur.closeSubpath();
        fillLathe(tur, 25, 75);
        p.setPen(roundPen(warmGroove, 1.75)); p.drawLine(QPointF(28, 31.6), QPointF(72, 31.6));
        pedestal(28.0);
        break;
    }
    case PieceType::Knight: {
        QPainterPath ear, horse;
        ear.moveTo(49.5, 19.5); ear.lineTo(56.2, 11.4); ear.lineTo(59.4, 20.6); ear.closeSubpath();
        p.setBrush(alphaOf(c.isWhite ? QColor("#D5B380") : QColor("#281309"), a));
        p.setPen(roundPen(strokeCol, 1.9)); p.drawPath(ear);

        horse.moveTo(29.0, 68.4);
        horse.cubicTo(29.8, 56.8, 40.5, 51.5, 44.2, 43.2);
        horse.quadTo(38.2, 46.8, 32.5, 48.2);
        horse.cubicTo(25.2, 49.4, 19.8, 45.2, 20.8, 39.2);
        horse.cubicTo(21.8, 33.4, 28.4, 27.6, 36.8, 22.6);
        horse.quadTo(39.4, 20.6, 41.2, 18.8); horse.lineTo(43.2, 10.8); horse.lineTo(49.8, 17.8);
        horse.cubicTo(56.5, 19.2, 62.0, 21.8, 66.2, 25.4); horse.lineTo(64.8, 27.4);
        horse.quadTo(71.5, 30.8, 73.2, 35.8); horse.lineTo(70.8, 37.2);
        horse.quadTo(76.2, 42.2, 75.8, 48.0); horse.lineTo(73.2, 49.2);
        horse.quadTo(76.8, 55.2, 74.6, 61.5); horse.quadTo(73.4, 65.2, 71.2, 68.4); horse.closeSubpath();
        fillLathe(horse, 20, 77);

        p.setBrush(Qt::NoBrush);
        QPainterPath mv; mv.moveTo(54.2, 20.2); mv.cubicTo(63.8, 29.8, 66.2, 48.0, 61.0, 66.5);
        p.setPen(roundPen(deepShadow, 3.0)); p.drawPath(mv);
        p.setPen(roundPen(warmGroove, 1.65)); p.drawPath(mv);

        p.setPen(roundPen(alphaOf(strokeCol, 0.88), 1.65)); p.drawLine(QPointF(22.2, 44.0), QPointF(31.8, 42.2));
        p.setPen(Qt::NoPen); p.setBrush(strokeCol); p.drawEllipse(QRectF(35.8, 28.4, 4.8, 3.3));
        p.setBrush(sheen); p.drawEllipse(QPointF(37.4, 29.5), 0.95, 0.95);
        p.setPen(roundPen(sheen, 1.9)); p.drawLine(QPointF(29.8, 31.2), QPointF(39.8, 22.8));
        turnedCollar(65.8, 21.8, 4.0, 1.85);
        pedestal(28.0);
        break;
    }
    case PieceType::Bishop: {
        QPainterPath stem, mitre;
        stem.moveTo(41.8, 50.8); stem.lineTo(58.2, 50.8);
        stem.cubicTo(59.8, 57.5, 64.5, 63.0, 67.8, 68.0); stem.lineTo(32.2, 68.0);
        stem.cubicTo(35.5, 63.0, 40.2, 57.5, 41.8, 50.8); stem.closeSubpath();
        fillLathe(stem, 32, 68);

        mitre.moveTo(50, 17.6); mitre.cubicTo(57.2, 20.6, 62.2, 25.0, 63.8, 28.8);
        mitre.lineTo(48.8, 38.6); mitre.lineTo(52.2, 41.0); mitre.lineTo(65.0, 32.8);
        mitre.cubicTo(65.6, 40.2, 62.8, 46.5, 58.2, 50.6); mitre.lineTo(41.8, 50.6);
        mitre.cubicTo(33.5, 42.6, 34.8, 25.2, 50, 17.6); mitre.closeSubpath();
        fillLathe(mitre, 33, 67);
        p.setPen(roundPen(deepShadow, 2.0)); p.drawLine(QPointF(49.8, 38.4), QPointF(63.4, 29.8));
        turnedCollar(16.0, 5.4, 2.8, 1.55);
        turnedSphere(QPointF(50, 12.2), 4.3, 1.9);
        turnedCollar(48.4, 15.8, 4.6, 1.9);
        turnedCollar(52.6, 11.4, 3.2, 1.65);
        pedestal(28.0);
        break;
    }
    case PieceType::Queen: {
        QPainterPath waist, cor;
        waist.moveTo(36.2, 48.0); waist.lineTo(63.8, 48.0);
        waist.cubicTo(63.5, 56.0, 66.2, 62.5, 68.8, 68.0); waist.lineTo(31.2, 68.0);
        waist.cubicTo(33.8, 62.5, 36.5, 56.0, 36.2, 48.0); waist.closeSubpath();
        fillLathe(waist, 31, 69);

        cor.moveTo(19.2, 26.8); cor.quadTo(27.5, 38.8, 32.0, 42.2); cor.quadTo(33.5, 31.8, 35.4, 20.6);
        cor.quadTo(40.8, 34.5, 44.0, 39.2); cor.quadTo(47.2, 28.0, 50.0, 16.6);
        cor.quadTo(52.8, 28.0, 56.0, 39.2); cor.quadTo(59.2, 34.5, 64.6, 20.6);
        cor.quadTo(66.5, 31.8, 68.0, 42.2); cor.quadTo(72.5, 38.8, 80.8, 26.8);
        cor.cubicTo(76.2, 37.8, 70.2, 44.8, 65.5, 49.0); cor.lineTo(34.5, 49.0);
        cor.cubicTo(29.8, 44.8, 23.8, 37.8, 19.2, 26.8); cor.closeSubpath();
        fillLathe(cor, 19, 81);
        turnedSphere(QPointF(19.2, 24.4), 3.2, 1.75);
        turnedSphere(QPointF(35.4, 18.2), 3.4, 1.75);
        turnedSphere(QPointF(50.0, 13.8), 3.8, 1.75);
        turnedSphere(QPointF(64.6, 18.2), 3.4, 1.75);
        turnedSphere(QPointF(80.8, 24.4), 3.2, 1.75);
        turnedCollar(47.0, 18.4, 4.8, 1.95);
        turnedCollar(51.6, 13.8, 3.2, 1.65);
        pedestal(28.5);
        break;
    }
    case PieceType::King: {
        QPainterPath shaft, cross, crown;
        shaft.moveTo(36.0, 49.2); shaft.lineTo(64.0, 49.2);
        shaft.cubicTo(64.2, 56.8, 66.6, 62.8, 69.0, 68.0); shaft.lineTo(31.0, 68.0);
        shaft.cubicTo(33.4, 62.8, 35.8, 56.8, 36.0, 49.2); shaft.closeSubpath();
        fillLathe(shaft, 31, 69);

        cross.moveTo(46.8, 6.8); cross.lineTo(53.2, 6.8); cross.quadTo(51.8, 10.2, 51.6, 12.2);
        cross.lineTo(58.0, 11.2); cross.lineTo(58.0, 16.4); cross.lineTo(51.6, 15.4);
        cross.lineTo(52.2, 21.8); cross.lineTo(47.8, 21.8); cross.lineTo(48.4, 15.4);
        cross.lineTo(42.0, 16.4); cross.lineTo(42.0, 11.2); cross.lineTo(48.4, 12.2);
        cross.quadTo(48.2, 10.2, 46.8, 6.8); cross.closeSubpath();
        fillLathe(cross, 42, 58, 1.85);
        turnedSphere(QPointF(50, 23.2), 3.8, 1.7);

        crown.moveTo(50, 27.6);
        crown.cubicTo(42.5, 22.8, 24.8, 23.8, 24.4, 36.2);
        crown.cubicTo(24.2, 43.2, 29.8, 47.4, 34.4, 50.0); crown.lineTo(65.6, 50.0);
        crown.cubicTo(70.2, 47.4, 75.8, 43.2, 75.6, 36.2);
        crown.cubicTo(75.2, 23.8, 57.5, 22.8, 50, 27.6); crown.closeSubpath();
        fillLathe(crown, 24, 76);

        p.setBrush(Qt::NoBrush); p.setPen(roundPen(warmGroove, 1.85));
        p.drawLine(QPointF(50, 28.4), QPointF(50, 46.2));
        QPainterPath brow; brow.moveTo(31.5, 44.2); brow.quadTo(50, 40.4, 68.5, 44.2); p.drawPath(brow);
        turnedCollar(48.0, 19.6, 5.0, 1.95);
        turnedCollar(52.8, 14.5, 3.4, 1.7);
        pedestal(29.0, true);
        break;
    }
    default: break;
    }
}

PieceType parsePieceName(const QString &name) {
    const QString low = name.toLower();
    if (low == "pawn" || low == "p")   return PieceType::Pawn;
    if (low == "rook" || low == "r")   return PieceType::Rook;
    if (low == "bishop" || low == "b") return PieceType::Bishop;
    if (low == "queen" || low == "q")  return PieceType::Queen;
    if (low == "king" || low == "k")   return PieceType::King;
    return PieceType::Knight;
}

} // namespace

void drawChessPiece(QPainter &p,
                    Piece piece,
                    const TablePalette &palette,
                    QPointF topLeft,
                    qreal squareSize,
                    qreal alpha,
                    qreal rotationDeg,
                    qreal scale,
                    FableExpression expr) {
    if (piece.isEmpty() || squareSize <= 0.5 || alpha <= 0.01) return;

    PieceMat mat = (piece.side == Side::White)
                       ? PieceMat{palette.whiteFill, palette.whiteShade, palette.whiteStroke, palette.whiteDetail, true}
                       : PieceMat{palette.blackFill, palette.blackShade, palette.blackStroke, palette.blackDetail, false};

    const qreal factor = squareSize / 100.0;
    const qreal cx = topLeft.x() + squareSize * 0.5;
    const qreal cy = topLeft.y() + squareSize * 0.5;

    p.save();
    p.setRenderHint(QPainter::Antialiasing, true);
    if (std::abs(rotationDeg) > 0.01 || std::abs(scale - 1.0) > 0.001) {
        p.translate(cx, cy);
        if (std::abs(rotationDeg) > 0.01) p.rotate(rotationDeg);
        if (std::abs(scale - 1.0) > 0.001) p.scale(scale, scale);
        p.translate(-cx, -cy);
    }
    p.translate(topLeft);
    p.scale(factor, factor);

    // Subtle grounded contact shadow
    p.setPen(Qt::NoPen);
    p.setBrush(QColor(0, 0, 0, static_cast<int>((palette.isDark ? 86 : 40) * alpha)));
    p.drawEllipse(QRectF(20.0, 83.5, 60.0, 8.5));

    switch (palette.id) {
    case TableId::Ronin:   drawRoninPiece(p, piece.type, mat, alpha); break;
    case TableId::Washi:   drawWashiPiece(p, piece.type, mat, alpha); break;
    case TableId::Fable:   drawFablePiece(p, piece.type, mat, alpha, expr); break;
    case TableId::Walnut:  drawWalnutPiece(p, piece.type, mat, alpha); break;
    case TableId::Modern:
    case TableId::Omarchy: drawModernPiece(p, piece.type, mat, alpha); break;
    }

    p.restore();
}

} // namespace reti

PieceGlyphItem::PieceGlyphItem(QQuickItem *parent) : QQuickPaintedItem(parent) {
    setAntialiasing(true);
    setOpaquePainting(false);
}

void PieceGlyphItem::setPieceType(const QString &t) {
    if (pieceType_ == t) return;
    pieceType_ = t;
    update();
    emit changed();
}

void PieceGlyphItem::setIsWhite(bool w) {
    if (isWhite_ == w) return;
    isWhite_ = w;
    update();
    emit changed();
}

void PieceGlyphItem::setTableKey(const QString &k) {
    if (tableKey_ == k) return;
    tableKey_ = k;
    update();
    emit changed();
}

void PieceGlyphItem::setThemeSource(QObject *t) {
    if (themeSource_ == t) return;
    if (themeSource_) disconnect(themeSource_, nullptr, this, nullptr);
    themeSource_ = t;
    if (auto *th = qobject_cast<Theme *>(themeSource_)) {
        connect(th, &Theme::changed, this, [this] { update(); });
    }
    update();
    emit changed();
}

void PieceGlyphItem::setOpacityScale(qreal a) {
    if (qFuzzyCompare(opacityScale_, a)) return;
    opacityScale_ = a;
    update();
    emit changed();
}

void PieceGlyphItem::paint(QPainter *painter) {
    const qreal s = std::min(width(), height());
    if (s <= 1.0) return;
    const auto *th = qobject_cast<const Theme *>(themeSource_);
    const reti::TablePalette pal = reti::buildTablePalette(reti::tableIdFromKey(tableKey_), th);
    const reti::Piece piece{isWhite_ ? reti::Side::White : reti::Side::Black, reti::parsePieceName(pieceType_)};
    reti::drawChessPiece(*painter, piece, pal, QPointF((width() - s) * 0.5, (height() - s) * 0.5), s, opacityScale_);
}
