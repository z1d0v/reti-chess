#pragma once

#include "chess.h"
#include "tables.h"

#include <QPainter>
#include <QPointF>
#include <QQuickPaintedItem>

namespace reti {

enum class FableExpression : uint8_t { Normal = 0, Charging, Dazed };

void drawChessPiece(QPainter &p,
                    Piece piece,
                    const TablePalette &palette,
                    QPointF topLeft,
                    qreal squareSize,
                    qreal alpha = 1.0,
                    qreal rotationDeg = 0.0,
                    qreal scale = 1.0,
                    FableExpression expr = FableExpression::Normal);

} // namespace reti

// Lightweight QML item rendering any Reti vector piece for Play Hub cards,
// Ascent rank badges, captured-piece strips, Settings previews, and promotion pickers.
class PieceGlyphItem : public QQuickPaintedItem {
    Q_OBJECT
    Q_PROPERTY(QString pieceType READ pieceType WRITE setPieceType NOTIFY changed)
    Q_PROPERTY(bool isWhite READ isWhite WRITE setIsWhite NOTIFY changed)
    Q_PROPERTY(QString tableKey READ tableKey WRITE setTableKey NOTIFY changed)
    Q_PROPERTY(QObject *themeSource READ themeSource WRITE setThemeSource NOTIFY changed)
    Q_PROPERTY(qreal opacityScale READ opacityScale WRITE setOpacityScale NOTIFY changed)

public:
    explicit PieceGlyphItem(QQuickItem *parent = nullptr);

    QString pieceType() const { return pieceType_; }
    void setPieceType(const QString &t);

    bool isWhite() const { return isWhite_; }
    void setIsWhite(bool w);

    QString tableKey() const { return tableKey_; }
    void setTableKey(const QString &k);

    QObject *themeSource() const { return themeSource_; }
    void setThemeSource(QObject *t);

    qreal opacityScale() const { return opacityScale_; }
    void setOpacityScale(qreal a);

    void paint(QPainter *painter) override;

signals:
    void changed();

private:
    QString pieceType_ = "knight";
    bool isWhite_ = true;
    QString tableKey_ = "ronin";
    QObject *themeSource_ = nullptr;
    qreal opacityScale_ = 1.0;
};
