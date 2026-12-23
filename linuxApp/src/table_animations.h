#pragma once

#include "chess.h"
#include "tables.h"

#include <QPainter>
#include <QPointF>

namespace reti {

// Washi slow-motion Japanese Zen (sumi-e & kare-sansui) glides & captures
void drawWashiSlowGlide(QPainter &p, qreal progress, QPointF fromTopLeft, QPointF toTopLeft,
                        Piece piece, const TablePalette &pal, qreal squareSize, qreal rotationDeg);

void drawWashiZenCaptureFull(QPainter &p, qreal progress, QPointF fromTopLeft, QPointF toTopLeft,
                             QPointF captureSquareTopLeft, Piece attacker, Piece defender,
                             const TablePalette &pal, qreal squareSize,
                             qreal attackerRotationBase, qreal defenderRotationBase);

// Fable 6x6 storybook matchup fight (36 unique attacker x defender feels)
void drawFableFightFull(QPainter &p, qreal progress, QPointF fromTopLeft, QPointF toTopLeft,
                        Piece attacker, Piece defender, const TablePalette &pal, qreal squareSize,
                        qreal attackerRotationBase, qreal defenderRotationBase);

// Modern & Omarchy Swiss-horological architectural glides & captures
void drawModernSignatureGlide(QPainter &p, qreal progress, QPointF fromTopLeft, QPointF toTopLeft,
                              Piece piece, const TablePalette &pal, qreal squareSize, qreal rotationDeg);

void drawModernCaptureFull(QPainter &p, qreal progress, QPointF fromTopLeft, QPointF toTopLeft,
                           QPointF captureSquareTopLeft, Piece attacker, Piece defender,
                           const TablePalette &pal, qreal squareSize,
                           qreal attackerRotationBase, qreal defenderRotationBase);

// Walnut 1849 Collector Staunton weighted parlor glides & OTB sweep captures
void drawWalnutSignatureGlide(QPainter &p, qreal progress, QPointF fromTopLeft, QPointF toTopLeft,
                              Piece piece, const TablePalette &pal, qreal squareSize, qreal rotationDeg);

void drawWalnutCaptureFull(QPainter &p, qreal progress, QPointF fromTopLeft, QPointF toTopLeft,
                           QPointF captureSquareTopLeft, Piece attacker, Piece defender,
                           const TablePalette &pal, qreal squareSize,
                           qreal attackerRotationBase, qreal defenderRotationBase);

} // namespace reti
