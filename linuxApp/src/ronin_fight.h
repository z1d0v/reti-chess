#pragma once

#include "chess.h"
#include "tables.h"

#include <QPainter>
#include <QPointF>
#include <QSizeF>

namespace reti {

struct RoninFighterPose {
    QPointF root;
    qreal facing = 1.0;
    qreal torsoLean = 0.0;
    qreal crouch = 0.2;
    qreal frontArmAngle = -0.6;
    qreal backArmAngle = 1.2;
    qreal weaponAngle = -0.8;
    qreal offhandWeaponAngle = 2.2;
    qreal gallopPhase = 0.0;
    qreal horseRear = 0.0;
    qreal hoverHeight = 0.0;
    qreal bodyRollDeg = 0.0;
    qreal cloakBillow = 0.8;
    qreal sashPhase = 0.0;
    qreal expressionIntensity = 0.7;
    bool silhouetteOnly = false;
};

// Full ~1,850 ms Feudal Japanese Manga Clash Cut-In for Ronin:
// 6 distinct Feudal Japanese warrior archetypes x 6 bespoke choreographies.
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
                       qreal defenderRotationBase);

// Full-window 4.2-second Ronin Manga Checkmate Climax (Shobu Ari!).
void drawRoninCheckmateClimax(QPainter &p,
                              QSizeF canvasSize,
                              qreal progress,
                              bool isVictory,
                              Side winnerSide);

} // namespace reti
