#pragma once

#include "backend.h"

#include <QElapsedTimer>
#include <QPointF>
#include <QQuickPaintedItem>
#include <QTimer>

// High-FPS native Qt Quick chessboard: renders squares, coordinates, highlights,
// vector pieces, spectator reactions, all 5 signature capture duels/animations,
// coaching hint arrow, drag-and-drop, click-to-move, keyboard cursor, and tap-to-skip.
class ChessBoardItem : public QQuickPaintedItem {
    Q_OBJECT
    Q_PROPERTY(Backend *gameBackend READ backend WRITE setBackend NOTIFY backendChanged)

public:
    explicit ChessBoardItem(QQuickItem *parent = nullptr);

    Backend *backend() const { return backend_; }
    void setBackend(Backend *b);

    Q_INVOKABLE bool isCustomCaptureRunning() const;
    Q_INVOKABLE void skipAnimationNow();

    void paint(QPainter *painter) override;

signals:
    void backendChanged();

protected:
    void mousePressEvent(QMouseEvent *event) override;
    void mouseMoveEvent(QMouseEvent *event) override;
    void mouseReleaseEvent(QMouseEvent *event) override;
    void hoverMoveEvent(QHoverEvent *event) override;
    void hoverLeaveEvent(QHoverEvent *event) override;

private:
    QPointF squareToTopLeft(int sq, qreal sqPx, reti::Side orient) const;
    int pointToSquare(QPointF pos, qreal sqPx, reti::Side orient) const;
    void syncAnimationFromBackend();
    void tickAnimation();

    void drawRoninDuel(QPainter &p, qreal prog, QPointF fromTl, QPointF toTl,
                       reti::Piece atk, reti::Piece def, const reti::TablePalette &pal,
                       qreal sqPx, qreal atkRot, qreal defRot) const;
    void drawWashiZenCapture(QPainter &p, qreal prog, QPointF fromTl, QPointF toTl, QPointF capTl,
                             reti::Piece atk, reti::Piece def, const reti::TablePalette &pal,
                             qreal sqPx, qreal atkRot, qreal defRot) const;
    void drawFableScuffle(QPainter &p, qreal prog, QPointF fromTl, QPointF toTl,
                          reti::Piece atk, reti::Piece def, const reti::TablePalette &pal,
                          qreal sqPx, qreal atkRot, qreal defRot) const;
    void drawModernCapture(QPainter &p, qreal prog, QPointF fromTl, QPointF toTl, QPointF capTl,
                           reti::Piece atk, reti::Piece def, const reti::TablePalette &pal,
                           qreal sqPx, qreal atkRot, qreal defRot) const;
    void drawWalnutCapture(QPainter &p, qreal prog, QPointF fromTl, QPointF toTl, QPointF capTl,
                           reti::Piece atk, reti::Piece def, const reti::TablePalette &pal,
                           qreal sqPx, qreal atkRot, qreal defRot) const;
    void drawHintOverlay(QPainter &p, int fromSq, int toSq, const reti::TablePalette &pal,
                         qreal sqPx, reti::Side orient) const;

    Backend *backend_ = nullptr;
    MoveAnimSnapshot activeAnim_;
    int lastSeenAnimId_ = 0;
    qreal animProgress_ = 1.0;
    int animDurationMs_ = 200;
    QElapsedTimer animClock_;
    QTimer frameTimer_;

    // Mouse interaction state
    bool pressed_ = false;
    bool dragging_ = false;
    int pressSq_ = reti::SQ_NONE;
    reti::Piece dragPiece_{};
    QPointF pressPos_;
    QPointF dragPos_;
    int hoverSq_ = reti::SQ_NONE;
    QTimer kingHoldTimer_;
    bool kingHoldTriggered_ = false;
};
