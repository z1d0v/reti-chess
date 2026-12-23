#include "ui_canvas_items.h"
#include "chess.h"
#include "piece_painter.h"
#include "tables.h"
#include "theme.h"

#include <QPainter>
#include <QPainterPath>

#include <algorithm>
#include <cmath>

namespace {

QColor withAlpha(QColor c, qreal a) {
    c.setAlphaF(std::clamp(a, 0.0, 1.0));
    return c;
}

reti::PieceType pieceTypeFromString(const QString &s) {
    const QString l = s.toLower();
    if (l == "pawn" || l == "p")   return reti::PieceType::Pawn;
    if (l == "knight" || l == "n") return reti::PieceType::Knight;
    if (l == "bishop" || l == "b") return reti::PieceType::Bishop;
    if (l == "rook" || l == "r")   return reti::PieceType::Rook;
    if (l == "queen" || l == "q")  return reti::PieceType::Queen;
    return reti::PieceType::King;
}

} // namespace

// =============================================================================
// RetiIconItem — Crisp 24x24 geometric hairline icons (exact RetiIcons.kt port)
// =============================================================================

RetiIconItem::RetiIconItem(QQuickItem *parent) : QQuickPaintedItem(parent) {
    setAntialiasing(true);
}

void RetiIconItem::setIconName(const QString &n) {
    if (iconName_ == n) return;
    iconName_ = n;
    update();
    emit changed();
}

void RetiIconItem::setColor(const QColor &c) {
    if (color_ == c) return;
    color_ = c;
    update();
    emit changed();
}

void RetiIconItem::setStrokeWidth(qreal w) {
    if (qFuzzyCompare(strokeWidth_, w)) return;
    strokeWidth_ = w;
    update();
    emit changed();
}

void RetiIconItem::paint(QPainter *painter) {
    const qreal s = std::min(width(), height());
    if (s <= 2.0) return;

    QPainter &p = *painter;
    p.setRenderHint(QPainter::Antialiasing, true);
    p.save();
    p.translate((width() - s) * 0.5, (height() - s) * 0.5);
    p.scale(s / 24.0, s / 24.0);

    QPen pen(color_, strokeWidth_, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin);
    p.setPen(pen);
    p.setBrush(Qt::NoBrush);

    if (iconName_ == "add") {
        p.drawLine(QPointF(12, 5), QPointF(12, 19));
        p.drawLine(QPointF(5, 12), QPointF(19, 12));
    } else if (iconName_ == "close") {
        p.drawLine(QPointF(6.5, 6.5), QPointF(17.5, 17.5));
        p.drawLine(QPointF(17.5, 6.5), QPointF(6.5, 17.5));
    } else if (iconName_ == "check") {
        QPainterPath path;
        path.moveTo(4.5, 12.5);
        path.lineTo(9.5, 17.5);
        path.lineTo(19.5, 6.5);
        p.drawPath(path);
    } else if (iconName_ == "undo") {
        QPainterPath path;
        path.moveTo(9, 7);
        path.lineTo(4.5, 11.5);
        path.lineTo(9, 16);
        path.moveTo(5, 11.5);
        path.lineTo(14.5, 11.5);
        path.cubicTo(17.8, 11.5, 19.5, 13.4, 19.5, 16.2);
        path.cubicTo(19.5, 17.7, 18.8, 18.8, 17.8, 19.4);
        p.drawPath(path);
    } else if (iconName_ == "chevronRight") {
        QPainterPath path;
        path.moveTo(9.5, 6.5);
        path.lineTo(15, 12);
        path.lineTo(9.5, 17.5);
        p.drawPath(path);
    } else if (iconName_ == "chevronLeft") {
        QPainterPath path;
        path.moveTo(14.5, 6.5);
        path.lineTo(9, 12);
        path.lineTo(14.5, 17.5);
        p.drawPath(path);
    } else if (iconName_ == "settings") {
        p.drawLine(QPointF(4, 7), QPointF(20, 7));
        p.drawLine(QPointF(4, 12), QPointF(20, 12));
        p.drawLine(QPointF(4, 17), QPointF(20, 17));
        p.setPen(Qt::NoPen);
        p.setBrush(color_);
        p.drawEllipse(QPointF(9.5, 7), 2.1, 2.1);
        p.drawEllipse(QPointF(15.5, 12), 2.1, 2.1);
        p.drawEllipse(QPointF(10.5, 17), 2.1, 2.1);
    } else if (iconName_ == "zenEnter") {
        QPainterPath path;
        path.moveTo(4.5, 9); path.lineTo(4.5, 4.5); path.lineTo(9, 4.5);
        path.moveTo(15, 4.5); path.lineTo(19.5, 4.5); path.lineTo(19.5, 9);
        path.moveTo(19.5, 15); path.lineTo(19.5, 19.5); path.lineTo(15, 19.5);
        path.moveTo(9, 19.5); path.lineTo(4.5, 19.5); path.lineTo(4.5, 15);
        p.drawPath(path);
    } else if (iconName_ == "zenExit") {
        QPainterPath path;
        path.moveTo(9, 4.5); path.lineTo(9, 9); path.lineTo(4.5, 9);
        path.moveTo(19.5, 9); path.lineTo(15, 9); path.lineTo(15, 4.5);
        path.moveTo(15, 19.5); path.lineTo(15, 15); path.lineTo(19.5, 15);
        path.moveTo(4.5, 15); path.lineTo(9, 15); path.lineTo(9, 19.5);
        p.drawPath(path);
    } else if (iconName_ == "ascent") {
        QPainterPath path;
        path.moveTo(4, 19); path.lineTo(9, 19); path.lineTo(9, 14.5);
        path.lineTo(14, 14.5); path.lineTo(14, 10); path.lineTo(19, 10);
        path.moveTo(14.5, 5.2); path.lineTo(19.2, 5.2); path.lineTo(19.2, 9.8);
        path.moveTo(13.2, 11.2); path.lineTo(19.2, 5.2);
        p.drawPath(path);
    } else if (iconName_ == "puzzle") {
        QPainterPath path;
        path.moveTo(12, 3.8);
        path.lineTo(14.3, 9.7); path.lineTo(20.2, 12);
        path.lineTo(14.3, 14.3); path.lineTo(12, 20.2);
        path.lineTo(9.7, 14.3); path.lineTo(3.8, 12);
        path.lineTo(9.7, 9.7); path.closeSubpath();
        p.drawPath(path);
    } else if (iconName_ == "hint") {
        QPainterPath path;
        path.moveTo(8.5, 14.5);
        path.cubicTo(6.6, 13.2, 6, 10.6, 7.2, 8.2);
        path.cubicTo(8.2, 6.2, 10, 5, 12, 5);
        path.cubicTo(14, 5, 15.8, 6.2, 16.8, 8.2);
        path.cubicTo(18, 10.6, 17.4, 13.2, 15.5, 14.5);
        path.lineTo(14.8, 16.6); path.lineTo(9.2, 16.6); path.closeSubpath();
        p.drawPath(path);
        p.drawLine(QPointF(9.8, 19.2), QPointF(14.2, 19.2));
    } else if (iconName_ == "next") {
        p.drawLine(QPointF(5.5, 12), QPointF(18.5, 12));
        QPainterPath tip;
        tip.moveTo(13.5, 7); tip.lineTo(18.5, 12); tip.lineTo(13.5, 17);
        p.drawPath(tip);
    } else if (iconName_ == "rematch") {
        p.drawArc(QRectF(5, 4.5, 14, 14), 45 * 16, 290 * 16);
        QPainterPath tip;
        tip.moveTo(17.5, 3.8); tip.lineTo(17.8, 7.6); tip.lineTo(14.0, 7.4);
        p.drawPath(tip);
    } else if (iconName_ == "flip") {
        QPainterPath up;
        up.moveTo(8, 18); up.lineTo(8, 6);
        up.moveTo(5, 9); up.lineTo(8, 6); up.lineTo(11, 9);
        p.drawPath(up);
        QPainterPath dn;
        dn.moveTo(16, 6); dn.lineTo(16, 18);
        dn.moveTo(13, 15); dn.lineTo(16, 18); dn.lineTo(19, 15);
        p.drawPath(dn);
    } else if (iconName_ == "flag") {
        // Minimalist geometric resign flag (pole + crisp banner wave)
        p.drawLine(QPointF(6.5, 4.5), QPointF(6.5, 19.5));
        QPainterPath banner;
        banner.moveTo(6.5, 5.5);
        banner.cubicTo(10.0, 4.2, 13.5, 7.2, 18.0, 5.8);
        banner.lineTo(18.0, 13.2);
        banner.cubicTo(13.5, 14.6, 10.0, 11.6, 6.5, 12.9);
        p.drawPath(banner);
    } else if (iconName_ == "help") {
        QPainterPath q;
        q.moveTo(9.2, 9.2);
        q.cubicTo(9.2, 7.1, 10.6, 5.8, 12.2, 5.8);
        q.cubicTo(14.0, 5.8, 15.2, 7.0, 15.2, 8.6);
        q.cubicTo(15.2, 10.4, 13.4, 11.0, 12.4, 12.2);
        q.cubicTo(12.0, 12.7, 12.0, 13.3, 12.0, 14.0);
        p.drawPath(q);
        p.setPen(Qt::NoPen);
        p.setBrush(color_);
        p.drawEllipse(QPointF(12.0, 17.6), 1.25, 1.25);
    } else if (iconName_ == "externalLink") {
        QPainterPath box;
        box.moveTo(14, 5.5); box.lineTo(18.5, 5.5); box.lineTo(18.5, 10);
        box.moveTo(11.5, 12.5); box.lineTo(18.5, 5.5);
        p.drawPath(box);
        QPainterPath frame;
        frame.moveTo(10.5, 6.5); frame.lineTo(6.5, 6.5); frame.lineTo(6.5, 17.5);
        frame.lineTo(17.5, 17.5); frame.lineTo(17.5, 13.5);
        p.drawPath(frame);
    }

    p.restore();
}

// =============================================================================
// RetiMarkItem — Contrast-aware live Knight mark
// =============================================================================

RetiMarkItem::RetiMarkItem(QQuickItem *parent) : QQuickPaintedItem(parent) {
    setAntialiasing(true);
}

void RetiMarkItem::setTableKey(const QString &k) {
    if (tableKey_ == k) return;
    tableKey_ = k;
    update();
    emit changed();
}

void RetiMarkItem::setThemeSource(QObject *t) {
    if (themeSource_ == t) return;
    if (themeSource_) disconnect(themeSource_, nullptr, this, nullptr);
    themeSource_ = t;
    if (auto *th = qobject_cast<Theme *>(themeSource_)) {
        connect(th, &Theme::changed, this, [this] { update(); });
    }
    update();
    emit changed();
}

void RetiMarkItem::paint(QPainter *painter) {
    const qreal s = std::min(width(), height());
    if (s <= 2.0) return;
    const auto *th = qobject_cast<Theme *>(themeSource_);
    const auto pal = reti::buildTablePalette(reti::tableIdFromKey(tableKey_), th);

    // Match RetiMarkIcon in RetiSheetChrome.kt: Black Knight on Modern, Washi & light Omarchy;
    // White Knight on Ronin, Fable, Walnut & dark Omarchy so silhouette contrast is always razor sharp.
    const bool useBlack = (pal.id == reti::TableId::Modern || pal.id == reti::TableId::Washi ||
                           (pal.id == reti::TableId::Omarchy && !pal.isDark));
    const reti::Side side = useBlack ? reti::Side::Black : reti::Side::White;
    QPainter &p = *painter;
    p.setRenderHint(QPainter::Antialiasing, true);
    reti::drawChessPiece(p, {side, reti::PieceType::Knight}, pal,
                         QPointF((width() - s) * 0.5, (height() - s) * 0.5), s);
}

// =============================================================================
// MiniBoardPreviewItem — Live Theme-Rendered Vignettes & Mini-Boards
// =============================================================================

MiniBoardPreviewItem::MiniBoardPreviewItem(QQuickItem *parent) : QQuickPaintedItem(parent) {
    setAntialiasing(true);
}

void MiniBoardPreviewItem::setTableKey(const QString &k) {
    if (tableKey_ == k) return;
    tableKey_ = k;
    update();
    emit changed();
}

void MiniBoardPreviewItem::setLayoutKind(const QString &l) {
    if (layoutKind_ == l) return;
    layoutKind_ = l;
    update();
    emit changed();
}

void MiniBoardPreviewItem::setPieceType(const QString &pt) {
    if (pieceType_ == pt) return;
    pieceType_ = pt;
    update();
    emit changed();
}

void MiniBoardPreviewItem::setSelected(bool s) {
    if (selected_ == s) return;
    selected_ = s;
    update();
    emit changed();
}

void MiniBoardPreviewItem::setThemeSource(QObject *t) {
    if (themeSource_ == t) return;
    if (themeSource_) disconnect(themeSource_, nullptr, this, nullptr);
    themeSource_ = t;
    if (auto *th = qobject_cast<Theme *>(themeSource_)) {
        connect(th, &Theme::changed, this, [this] { update(); });
    }
    update();
    emit changed();
}

void MiniBoardPreviewItem::paint(QPainter *painter) {
    const qreal w = width(), h = height();
    if (w <= 2.0 || h <= 2.0) return;

    const auto *th = qobject_cast<Theme *>(themeSource_);
    const auto pal = reti::buildTablePalette(reti::tableIdFromKey(tableKey_), th);
    QPainter &p = *painter;
    p.setRenderHint(QPainter::Antialiasing, true);

    if (layoutKind_ == "setPreview") {
        // Exact 1:1 square 2x2 MiniBoardPreview (Black Queen, Black Knight, White Pawn, White King)
        const qreal s = std::min(w, h);
        const qreal ox = (w - s) * 0.5, oy = (h - s) * 0.5;
        const qreal sq = s * 0.5;
        QPainterPath clip;
        clip.addRoundedRect(QRectF(ox, oy, s, s), 8.0, 8.0);
        p.save();
        p.setClipPath(clip);
        p.fillRect(QRectF(ox, oy, sq, sq), pal.lightSquare);
        p.fillRect(QRectF(ox + sq, oy, sq, sq), pal.darkSquare);
        p.fillRect(QRectF(ox, oy + sq, sq, sq), pal.darkSquare);
        p.fillRect(QRectF(ox + sq, oy + sq, sq, sq), pal.lightSquare);

        reti::drawChessPiece(p, {reti::Side::Black, reti::PieceType::Queen}, pal, QPointF(ox, oy), sq);
        reti::drawChessPiece(p, {reti::Side::Black, reti::PieceType::Knight}, pal, QPointF(ox + sq, oy), sq);
        reti::drawChessPiece(p, {reti::Side::White, reti::PieceType::Pawn}, pal, QPointF(ox, oy + sq), sq);
        reti::drawChessPiece(p, {reti::Side::White, reti::PieceType::King}, pal, QPointF(ox + sq, oy + sq), sq);
        p.restore();
        p.setPen(QPen(pal.boardBorder, 1.0));
        p.setBrush(Qt::NoBrush);
        p.drawRoundedRect(QRectF(ox + 0.5, oy + 0.5, s - 1.0, s - 1.0), 8.0, 8.0);
        return;
    }

    if (layoutKind_ == "computerVignette" || layoutKind_ == "humanVignette") {
        const qreal sq = std::min(h, w * 0.5);
        const qreal ox = (w - sq * 2.0) * 0.5;
        const qreal oy = (h - sq) * 0.5;
        QPainterPath clip;
        clip.addRoundedRect(QRectF(ox, oy, sq * 2.0, sq), 9.0, 9.0);
        p.save();
        p.setClipPath(clip);
        p.fillRect(QRectF(ox, oy, sq, sq), pal.lightSquare);
        p.fillRect(QRectF(ox + sq, oy, sq, sq), pal.darkSquare);

        const qreal pad = sq * 0.075;
        const qreal psz = sq - pad * 2.0;
        if (layoutKind_ == "computerVignette") {
            // Subtle AI precision halo behind right-hand Black Knight
            p.setBrush(Qt::NoBrush);
            p.setPen(QPen(withAlpha(pal.accent, 0.34), 1.4));
            p.drawEllipse(QPointF(ox + sq * 1.5, oy + sq * 0.5), sq * 0.39, sq * 0.39);
            reti::drawChessPiece(p, {reti::Side::White, reti::PieceType::Knight}, pal, QPointF(ox + pad, oy + pad), psz);
            reti::drawChessPiece(p, {reti::Side::Black, reti::PieceType::Knight}, pal, QPointF(ox + sq + pad, oy + pad), psz);
        } else {
            reti::drawChessPiece(p, {reti::Side::White, reti::PieceType::King}, pal, QPointF(ox + pad, oy + pad), psz);
            reti::drawChessPiece(p, {reti::Side::Black, reti::PieceType::King}, pal, QPointF(ox + sq + pad, oy + pad), psz);
        }
        p.restore();
        p.setPen(QPen(withAlpha(pal.boardBorder, 0.78), 1.0));
        p.setBrush(Qt::NoBrush);
        p.drawRoundedRect(QRectF(ox + 0.5, oy + 0.5, sq * 2.0 - 1.0, sq - 1.0), 9.0, 9.0);
        return;
    }

    if (layoutKind_ == "passAndPlay4x4" || layoutKind_ == "tabletop4x4") {
        const bool tabletop = (layoutKind_ == "tabletop4x4");
        const qreal s = std::min(w, h);
        const qreal ox = (w - s) * 0.5, oy = (h - s) * 0.5;
        const qreal sq = s / 4.0;
        QPainterPath clip;
        clip.addRoundedRect(QRectF(ox, oy, s, s), 8.0, 8.0);
        p.save();
        p.setClipPath(clip);
        for (int r = 0; r < 4; ++r) {
            for (int c = 0; c < 4; ++c) {
                const bool isLight = ((r + c) & 1) == 0;
                p.fillRect(QRectF(ox + c * sq, oy + r * sq, sq, sq), isLight ? pal.lightSquare : pal.darkSquare);
            }
        }
        const qreal topRot = tabletop ? 180.0 : 0.0;
        reti::drawChessPiece(p, {reti::Side::Black, reti::PieceType::King}, pal, QPointF(ox + sq, oy), sq, 1.0, topRot);
        reti::drawChessPiece(p, {reti::Side::Black, reti::PieceType::Knight}, pal, QPointF(ox + sq * 2.0, oy), sq, 1.0, topRot);
        reti::drawChessPiece(p, {reti::Side::White, reti::PieceType::Knight}, pal, QPointF(ox + sq, oy + sq * 3.0), sq);
        reti::drawChessPiece(p, {reti::Side::White, reti::PieceType::King}, pal, QPointF(ox + sq * 2.0, oy + sq * 3.0), sq);

        const qreal cx = ox + s * 0.5, cy = oy + s * 0.5;
        const QColor cueCol = selected_ ? pal.accent : withAlpha(pal.ink, 0.58);
        p.setPen(QPen(cueCol, 1.8, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
        p.setBrush(Qt::NoBrush);
        if (tabletop) {
            p.drawLine(QPointF(cx - 5, cy - 3), QPointF(cx, cy - 8));
            p.drawLine(QPointF(cx + 5, cy - 3), QPointF(cx, cy - 8));
            p.drawLine(QPointF(cx - 5, cy + 3), QPointF(cx, cy + 8));
            p.drawLine(QPointF(cx + 5, cy + 3), QPointF(cx, cy + 8));
        } else {
            const qreal rad = 7.5;
            p.drawArc(QRectF(cx - rad, cy - rad, rad * 2.0, rad * 2.0), 55 * 16, -250 * 16);
        }
        p.restore();
        p.setPen(QPen(selected_ ? pal.accent : pal.boardBorder, 1.0));
        p.setBrush(Qt::NoBrush);
        p.drawRoundedRect(QRectF(ox + 0.5, oy + 0.5, s - 1.0, s - 1.0), 8.0, 8.0);
        return;
    }

    if (layoutKind_ == "ascentStaircase") {
        constexpr int steps = 5;
        const qreal startX = w * 0.42;
        const qreal stepW = (w - startX - 16.0) / steps;
        const qreal baseY = h * 0.92;
        const qreal peakY = h * 0.22;
        const qreal stepH = (baseY - peakY) / steps;
        QPainterPath stair;
        stair.moveTo(startX, h);
        stair.lineTo(startX, baseY);
        for (int i = 0; i < steps; ++i) {
            const qreal x0 = startX + i * stepW;
            const qreal yTop = baseY - (i + 1) * stepH;
            stair.lineTo(x0, yTop);
            stair.lineTo(x0 + stepW, yTop);
        }
        stair.lineTo(w, peakY);
        stair.lineTo(w, h);
        stair.closeSubpath();
        p.fillPath(stair, withAlpha(pal.accent, pal.isDark ? 0.12 : 0.09));
        p.setPen(QPen(withAlpha(pal.accent, 0.24), 1.4, Qt::SolidLine, Qt::RoundCap));
        for (int i = 0; i < steps; ++i) {
            const qreal x0 = startX + i * stepW;
            const qreal y0 = baseY - i * stepH;
            const qreal y1 = baseY - (i + 1) * stepH;
            p.drawLine(QPointF(x0, y0), QPointF(x0, y1));
            p.drawLine(QPointF(x0, y1), QPointF(x0 + stepW, y1));
        }
        return;
    }

    if (layoutKind_ == "yinYangSide") {
        const qreal s = std::min(w, h);
        const qreal r = s * 0.40;
        const QRectF rect((w - r * 2.0) * 0.5, (h - r * 2.0) * 0.5, r * 2.0, r * 2.0);
        p.setPen(Qt::NoPen);
        p.setBrush(pal.whiteFill);
        p.drawPie(rect, 90 * 16, 180 * 16);
        p.setBrush(pal.blackFill);
        p.drawPie(rect, -90 * 16, 180 * 16);
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(selected_ ? pal.accent : pal.muted, 1.4));
        p.drawEllipse(rect);
        return;
    }

    if (layoutKind_ == "ascentBadge") {
        const qreal s = std::min(w, h);
        const qreal ox = (w - s) * 0.5, oy = (h - s) * 0.5;
        const QPointF c(w * 0.5, h * 0.5);
        p.setPen(QPen(withAlpha(pal.accent, 0.72), 1.3));
        p.setBrush(selected_ ? pal.accentWash : pal.surface);
        p.drawEllipse(QRectF(ox + 1.0, oy + 1.0, s - 2.0, s - 2.0));
        p.setPen(QPen(withAlpha(pal.accent, 0.24), 1.1));
        p.setBrush(Qt::NoBrush);
        p.drawEllipse(c, s * 0.37, s * 0.37);
        const qreal psz = s * 0.68;
        reti::drawChessPiece(p, {reti::Side::White, pieceTypeFromString(pieceType_)}, pal,
                             QPointF(c.x() - psz * 0.5, c.y() - psz * 0.5), psz);
        return;
    }
}
