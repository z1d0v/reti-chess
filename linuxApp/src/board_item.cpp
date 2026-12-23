#include "board_item.h"
#include "piece_painter.h"

#include <QCursor>
#include <QFont>
#include <QHoverEvent>
#include <QMouseEvent>
#include <QPainter>
#include <QPainterPath>
#include <QRadialGradient>

#include <algorithm>
#include <cmath>

namespace {

constexpr qreal kPi = 3.14159265358979323846;

qreal smoothstep(qreal e0, qreal e1, qreal x) {
    qreal t = std::clamp((x - e0) / (e1 - e0), 0.0, 1.0);
    return t * t * (3.0 - 2.0 * t);
}

qreal easeOutCubic(qreal t) {
    t = std::clamp(t, 0.0, 1.0);
    qreal u = 1.0 - t;
    return 1.0 - u * u * u;
}

QPointF lerpPt(QPointF a, QPointF b, qreal t) {
    return QPointF(a.x() + (b.x() - a.x()) * t, a.y() + (b.y() - a.y()) * t);
}

QColor withAlphaF(QColor c, qreal a) {
    c.setAlphaF(std::clamp(a, 0.0, 1.0));
    return c;
}

int castleRookFrom(bool kingSide, reti::Side side) {
    if (side == reti::Side::White) return kingSide ? reti::SQ_H1 : reti::SQ_A1;
    return kingSide ? reti::SQ_H8 : reti::SQ_A8;
}

int castleRookTo(bool kingSide, reti::Side side) {
    if (side == reti::Side::White) return kingSide ? reti::SQ_F1 : reti::SQ_D1;
    return kingSide ? reti::SQ_F8 : reti::SQ_D8;
}

} // namespace

ChessBoardItem::ChessBoardItem(QQuickItem *parent) : QQuickPaintedItem(parent) {
    setAcceptedMouseButtons(Qt::LeftButton | Qt::RightButton);
    setAcceptHoverEvents(true);
    setAntialiasing(true);
    setOpaquePainting(true);

    frameTimer_.setInterval(12); // ~80+ Hz smooth desktop frame cadence
    connect(&frameTimer_, &QTimer::timeout, this, &ChessBoardItem::tickAnimation);

    kingHoldTimer_.setSingleShot(true);
    kingHoldTimer_.setInterval(550);
    connect(&kingHoldTimer_, &QTimer::timeout, this, [this] {
        if (!pressed_ || dragging_ || !backend_ || !backend_->canResign()) return;
        kingHoldTriggered_ = true;
        emit backend_->requestResignConfirm();
    });
}

void ChessBoardItem::setBackend(Backend *b) {
    if (backend_ == b) return;
    if (backend_) disconnect(backend_, nullptr, this, nullptr);
    backend_ = b;
    if (backend_) {
        connect(backend_, &Backend::boardChanged, this, [this] {
            syncAnimationFromBackend();
            update();
        });
        connect(backend_, &Backend::paletteChanged, this, [this] { update(); });
        connect(backend_, &Backend::stateChanged, this, [this] {
            if (!backend_->isHumanTurn() || backend_->hasPendingPromotion()) {
                pressed_ = false;
                dragging_ = false;
                kingHoldTimer_.stop();
            }
            update();
        });
        connect(backend_, &Backend::animationSkipped, this, [this] {
            skipAnimationNow();
        });
        syncAnimationFromBackend();
    }
    update();
    emit backendChanged();
}

bool ChessBoardItem::isCustomCaptureRunning() const {
    return activeAnim_.id > 0 &&
           activeAnim_.captureStyle != reti::CaptureAnimStyle::CalmFade &&
           animProgress_ < 0.999;
}

void ChessBoardItem::skipAnimationNow() {
    if (animProgress_ < 1.0) {
        animProgress_ = 1.0;
        frameTimer_.stop();
        update();
    }
}

void ChessBoardItem::syncAnimationFromBackend() {
    if (!backend_) return;
    const auto &snap = backend_->lastAnim();
    if (snap.id == lastSeenAnimId_) return;
    lastSeenAnimId_ = snap.id;
    activeAnim_ = snap;

    const bool hasCustom = (snap.captureStyle != reti::CaptureAnimStyle::CalmFade);
    if (snap.id > 0 && (snap.animateGlide || hasCustom)) {
        const auto pal = backend_->activeTablePalette();
        switch (snap.captureStyle) {
        case reti::CaptureAnimStyle::RoninDuel:           animDurationMs_ = 1850; break;
        case reti::CaptureAnimStyle::WashiZen:            animDurationMs_ = 1320; break;
        case reti::CaptureAnimStyle::WalnutHeirloom:      animDurationMs_ = 860; break;
        case reti::CaptureAnimStyle::FableScuffle:        animDurationMs_ = 680; break;
        case reti::CaptureAnimStyle::ModernArchitectural: animDurationMs_ = 640; break;
        case reti::CaptureAnimStyle::CalmFade:
            animDurationMs_ = backend_->tableAnimations() ? pal.slideDurationMs : 115;
            break;
        }
        animProgress_ = 0.0;
        animClock_.restart();
        frameTimer_.start();
    } else {
        animProgress_ = 1.0;
        frameTimer_.stop();
    }
}

void ChessBoardItem::tickAnimation() {
    if (animDurationMs_ <= 0) {
        animProgress_ = 1.0;
        frameTimer_.stop();
        update();
        return;
    }
    qreal raw = static_cast<qreal>(animClock_.elapsed()) / animDurationMs_;
    if (raw >= 1.0) {
        animProgress_ = 1.0;
        frameTimer_.stop();
    } else {
        animProgress_ = raw;
    }
    update();
}

QPointF ChessBoardItem::squareToTopLeft(int sq, qreal sqPx, reti::Side orient) const {
    int file = reti::fileOf(sq);
    int rank = reti::rankOf(sq);
    int col = (orient == reti::Side::White) ? file : (7 - file);
    int row = (orient == reti::Side::White) ? (7 - rank) : rank;
    return QPointF(col * sqPx, row * sqPx);
}

int ChessBoardItem::pointToSquare(QPointF pos, qreal sqPx, reti::Side orient) const {
    if (sqPx <= 0.1) return reti::SQ_NONE;
    int col = std::clamp(static_cast<int>(std::floor(pos.x() / sqPx)), 0, 7);
    int row = std::clamp(static_cast<int>(std::floor(pos.y() / sqPx)), 0, 7);
    int file = (orient == reti::Side::White) ? col : (7 - col);
    int rank = (orient == reti::Side::White) ? (7 - row) : row;
    return reti::sqOf(file, rank);
}

// -----------------------------------------------------------------------------
// Mouse Interaction (including Tap-to-Skip on Ongoing Fight Animations!)
// -----------------------------------------------------------------------------

void ChessBoardItem::mousePressEvent(QMouseEvent *event) {
    if (!backend_) return;

    // Tap anywhere on the board during a custom capture/fight animation to finish it
    // immediately and wake any pending AI, puzzle, or end-of-game delay.
    if (event->button() == Qt::LeftButton && !backend_->hasPendingPromotion() && isCustomCaptureRunning()) {
        skipAnimationNow();
        backend_->skipActiveCaptureAnimation();
        event->accept();
        return;
    }

    const qreal sqPx = std::min(width(), height()) / 8.0;
    const int sq = pointToSquare(event->position(), sqPx, backend_->boardOrientation());
    if (sq == reti::SQ_NONE) return;

    // Right-clicking your own King opens the resign confirmation cleanly on desktop.
    if (event->button() == Qt::RightButton && backend_->canResign()) {
        auto piece = backend_->boardState().pieceAt(sq);
        if (piece.type == reti::PieceType::King && piece.side == backend_->boardState().turn) {
            emit backend_->requestResignConfirm();
            event->accept();
            return;
        }
        backend_->clearSelection();
        event->accept();
        return;
    }

    if (event->button() != Qt::LeftButton || !backend_->isHumanTurn() || backend_->hasPendingPromotion()) {
        return;
    }

    pressed_ = true;
    dragging_ = false;
    kingHoldTriggered_ = false;
    pressSq_ = sq;
    pressPos_ = event->position();
    dragPos_ = pressPos_;

    auto piece = backend_->boardState().pieceAt(sq);
    if (!piece.isEmpty() && piece.side == backend_->boardState().turn) {
        dragPiece_ = piece;
        if (piece.type == reti::PieceType::King && backend_->canResign()) {
            kingHoldTimer_.start();
        }
    } else {
        dragPiece_ = {};
    }
    event->accept();
}

void ChessBoardItem::mouseMoveEvent(QMouseEvent *event) {
    if (!pressed_ || !backend_ || dragPiece_.isEmpty()) return;
    dragPos_ = event->position();
    if (!dragging_) {
        QPointF d = dragPos_ - pressPos_;
        if (std::hypot(d.x(), d.y()) >= 7.0) {
            dragging_ = true;
            kingHoldTimer_.stop();
            // Select the lifted piece so legal destination dots appear while dragging
            if (backend_->selectedSquare() != pressSq_) backend_->tapSquare(pressSq_);
        }
    }
    if (dragging_) update();
    event->accept();
}

void ChessBoardItem::mouseReleaseEvent(QMouseEvent *event) {
    if (!pressed_ || !backend_) return;
    kingHoldTimer_.stop();
    const bool wasDragging = dragging_;
    const bool wasHold = kingHoldTriggered_;
    const int fromSq = pressSq_;
    const QPointF releasePos = event->position();

    pressed_ = false;
    dragging_ = false;
    dragPiece_ = {};
    pressSq_ = reti::SQ_NONE;

    if (wasHold) {
        update();
        event->accept();
        return;
    }

    const qreal sqPx = std::min(width(), height()) / 8.0;
    if (wasDragging) {
        int targetSq = pointToSquare(releasePos, sqPx, backend_->boardOrientation());
        if (targetSq != reti::SQ_NONE && targetSq != fromSq) {
            backend_->dragMoveAttempt(fromSq, targetSq);
        }
    } else {
        backend_->tapSquare(fromSq);
    }
    update();
    event->accept();
}

void ChessBoardItem::hoverMoveEvent(QHoverEvent *event) {
    if (!backend_) return;
    const qreal sqPx = std::min(width(), height()) / 8.0;
    const int sq = pointToSquare(event->position(), sqPx, backend_->boardOrientation());
    if (sq != hoverSq_) {
        hoverSq_ = sq;
        bool clickable = isCustomCaptureRunning();
        if (!clickable && backend_->isHumanTurn() && sq != reti::SQ_NONE) {
            auto p = backend_->boardState().pieceAt(sq);
            if (!p.isEmpty() && p.side == backend_->boardState().turn) clickable = true;
            else {
                for (const auto &m : backend_->legalMovesFromSelected()) {
                    if (m.to == sq) { clickable = true; break; }
                }
            }
        }
        setCursor(clickable ? Qt::PointingHandCursor : Qt::ArrowCursor);
    }
}

void ChessBoardItem::hoverLeaveEvent(QHoverEvent *) {
    hoverSq_ = reti::SQ_NONE;
    setCursor(Qt::ArrowCursor);
}

// -----------------------------------------------------------------------------
// Main High-FPS Paint Pass
// -----------------------------------------------------------------------------

void ChessBoardItem::paint(QPainter *painter) {
    if (!backend_) return;
    const qreal sidePx = std::min(width(), height());
    if (sidePx <= 4.0) return;
    const qreal sqPx = sidePx / 8.0;

    QPainter &p = *painter;
    p.setRenderHint(QPainter::Antialiasing, true);

    const auto pal = backend_->activeTablePalette();
    const auto &state = backend_->boardState();
    const auto orient = backend_->boardOrientation();
    const bool tabletop = backend_->tabletopMode();

    auto pieceRot = [&](reti::Side s) -> qreal {
        return (tabletop && s == reti::Side::Black) ? 180.0 : 0.0;
    };

    // 1. Board squares & tucked corner coordinates
    QFont coordFont("JetBrains Mono");
    coordFont.setPixelSize(std::max(10, static_cast<int>(sqPx * 0.165)));
    coordFont.setWeight(QFont::Medium);
    p.setFont(coordFont);

    for (int row = 0; row < 8; ++row) {
        for (int col = 0; col < 8; ++col) {
            int file = (orient == reti::Side::White) ? col : (7 - col);
            int rank = (orient == reti::Side::White) ? (7 - row) : row;
            bool isLight = ((file + rank) & 1) == 1;
            QRectF r(col * sqPx, row * sqPx, sqPx, sqPx);
            p.fillRect(r, isLight ? pal.lightSquare : pal.darkSquare);

            if (backend_->showCoordinates()) {
                p.setPen(isLight ? pal.coordOnLight : pal.coordOnDark);
                if (col == 0) {
                    p.drawText(r.adjusted(sqPx * 0.06, sqPx * 0.04, 0, 0),
                               Qt::AlignTop | Qt::AlignLeft, QString::number(rank + 1));
                }
                if (row == 7) {
                    p.drawText(r.adjusted(0, 0, -sqPx * 0.06, -sqPx * 0.03),
                               Qt::AlignBottom | Qt::AlignRight, QString(QChar('a' + file)));
                }
            }
        }
    }

    // 2. Last move, selected square, keyboard cursor, check halo, drag target
    if (auto lm = backend_->lastMove(); lm.has_value()) {
        for (int sq : {lm->from, lm->to}) {
            bool isLight = ((reti::fileOf(sq) + reti::rankOf(sq)) & 1) == 1;
            QPointF tl = squareToTopLeft(sq, sqPx, orient);
            p.fillRect(QRectF(tl, QSizeF(sqPx, sqPx)), isLight ? pal.lastMoveLight : pal.lastMoveDark);
        }
    }

    if (int sel = backend_->selectedSquare(); sel != reti::SQ_NONE) {
        QPointF tl = squareToTopLeft(sel, sqPx, orient);
        p.fillRect(QRectF(tl, QSizeF(sqPx, sqPx)), pal.selectedSquare);
    }

    if (int ck = backend_->checkedKingSquare(); ck != reti::SQ_NONE) {
        QPointF tl = squareToTopLeft(ck, sqPx, orient);
        QPointF c(tl.x() + sqPx * 0.5, tl.y() + sqPx * 0.5);
        QRadialGradient rg(c, sqPx * 0.58);
        rg.setColorAt(0.0, pal.checkHalo);
        rg.setColorAt(0.55, withAlphaF(pal.checkHalo, 0.45));
        rg.setColorAt(1.0, Qt::transparent);
        p.setPen(Qt::NoPen);
        p.setBrush(rg);
        p.drawEllipse(c, sqPx * 0.58, sqPx * 0.58);
    }

    if (backend_->cursorVisible() && backend_->cursorSquare() != reti::SQ_NONE) {
        QPointF tl = squareToTopLeft(backend_->cursorSquare(), sqPx, orient);
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(pal.accent, 2.5));
        p.drawRect(QRectF(tl.x() + 2.0, tl.y() + 2.0, sqPx - 4.0, sqPx - 4.0));
    }

    if (int pHint = backend_->puzzleHintSquare(); pHint != reti::SQ_NONE) {
        QPointF tl = squareToTopLeft(pHint, sqPx, orient);
        p.setBrush(withAlphaF(pal.accent, 0.22));
        p.setPen(QPen(pal.accent, 2.6));
        p.drawRect(QRectF(tl.x() + 2.0, tl.y() + 2.0, sqPx - 4.0, sqPx - 4.0));
    }

    if (dragging_ && !dragPiece_.isEmpty()) {
        int tSq = pointToSquare(dragPos_, sqPx, orient);
        if (tSq != reti::SQ_NONE) {
            bool isLegal = false;
            for (const auto &m : backend_->legalMovesFromSelected()) {
                if (m.to == tSq) { isLegal = true; break; }
            }
            QPointF tl = squareToTopLeft(tSq, sqPx, orient);
            p.fillRect(QRectF(tl, QSizeF(sqPx, sqPx)),
                       isLegal ? withAlphaF(pal.accent, 0.28) : withAlphaF(pal.ink, 0.12));
            p.setBrush(Qt::NoBrush);
            p.setPen(QPen(isLegal ? pal.accent : withAlphaF(pal.ink, 0.35), 2.5));
            p.drawRect(QRectF(tl.x() + 1.5, tl.y() + 1.5, sqPx - 3.0, sqPx - 3.0));
        }
    }

    // 3. Resting pieces + cinematic spectator reactions during Ronin & Fable fights
    const bool animRunning = (activeAnim_.id > 0 && animProgress_ < 0.999);
    const int hiddenDestSq = animRunning ? activeAnim_.to : reti::SQ_NONE;
    const int hiddenRookSq = (animRunning && (activeAnim_.isCastleKingSide || activeAnim_.isCastleQueenSide))
                                 ? castleRookTo(activeAnim_.isCastleKingSide, activeAnim_.movedPiece.side)
                                 : reti::SQ_NONE;
    const int draggedSq = dragging_ ? pressSq_ : reti::SQ_NONE;

    const bool hasSpectators = animRunning &&
                               (activeAnim_.captureStyle == reti::CaptureAnimStyle::RoninDuel ||
                                activeAnim_.captureStyle == reti::CaptureAnimStyle::FableScuffle);
    qreal specEnv = 0.0, impactFlinch = 0.0;
    if (hasSpectators) {
        qreal pr = animProgress_;
        if (activeAnim_.captureStyle == reti::CaptureAnimStyle::RoninDuel) {
            specEnv = (pr < 0.16) ? smoothstep(0.0, 0.16, pr)
                                  : (pr > 0.84 ? smoothstep(1.0, 0.84, pr) : 1.0);
            if (pr >= 0.585 && pr <= 0.72) impactFlinch = std::sin(((pr - 0.585) / 0.135) * kPi);
        } else {
            specEnv = std::sin(pr * kPi);
            if (pr >= 0.42 && pr <= 0.64) impactFlinch = std::sin(((pr - 0.42) / 0.22) * kPi);
        }
    }

    const int fightSq = hasSpectators ? activeAnim_.to : reti::SQ_NONE;
    QPointF fightCenter;
    if (fightSq != reti::SQ_NONE) {
        QPointF ftl = squareToTopLeft(fightSq, sqPx, orient);
        fightCenter = QPointF(ftl.x() + sqPx * 0.5, ftl.y() + sqPx * 0.5);
    }

    for (int sq = 0; sq < 64; ++sq) {
        if (sq == draggedSq || sq == hiddenDestSq || sq == hiddenRookSq) continue;
        reti::Piece pc = state.pieceAt(sq);
        if (pc.isEmpty()) continue;

        QPointF tl = squareToTopLeft(sq, sqPx, orient);
        qreal extraRot = 0.0;
        if (specEnv > 0.01 && fightSq != reti::SQ_NONE) {
            int cheb = std::max(std::abs(reti::fileOf(sq) - reti::fileOf(fightSq)),
                                std::abs(reti::rankOf(sq) - reti::rankOf(fightSq)));
            QPointF myC(tl.x() + sqPx * 0.5, tl.y() + sqPx * 0.5);
            qreal vx = myC.x() - fightCenter.x(), vy = myC.y() - fightCenter.y();
            qreal dist = std::max(1.0, std::hypot(vx, vy));
            bool isRonin = (activeAnim_.captureStyle == reti::CaptureAnimStyle::RoninDuel);
            qreal push = (cheb == 1) ? (isRonin ? 0.26 : 0.16)
                                     : (cheb == 2 ? (isRonin ? 0.14 : 0.07) : (isRonin ? 0.045 : 0.0));
            if (push > 0.0) {
                qreal step = sqPx * (push * specEnv + 0.075 * impactFlinch * (cheb <= 2 ? 1.0 : 0.6));
                qreal hopY = -sqPx * 0.085 * impactFlinch * (cheb <= 2 ? 1.0 : 0.55);
                tl = QPointF(tl.x() + (vx / dist) * step, tl.y() + (vy / dist) * step + hopY);
                qreal towardX = (vx > 1.0) ? -1.0 : (vx < -1.0 ? 1.0 : 0.0);
                extraRot = towardX * (cheb <= 2 ? 10.0 : 5.5) * specEnv - towardX * 4.5 * impactFlinch;
            }
        }
        reti::drawChessPiece(p, pc, pal, tl, sqPx, 1.0, pieceRot(pc.side) + extraRot);
    }

    // 4. Active move glide / castling rook / all 5 custom capture choreographies!
    if (animRunning) {
        QPointF fromTl = squareToTopLeft(activeAnim_.from, sqPx, orient);
        QPointF toTl = squareToTopLeft(activeAnim_.to, sqPx, orient);
        int capSq = activeAnim_.isEnPassant
                        ? reti::sqOf(reti::fileOf(activeAnim_.to), reti::rankOf(activeAnim_.from))
                        : activeAnim_.to;
        QPointF capTl = squareToTopLeft(capSq, sqPx, orient);
        reti::Piece dispAtk = activeAnim_.movedPiece;
        if (activeAnim_.promotion != reti::PieceType::None) dispAtk.type = activeAnim_.promotion;

        switch (activeAnim_.captureStyle) {
        case reti::CaptureAnimStyle::RoninDuel:
            drawRoninDuel(p, animProgress_, fromTl, toTl, dispAtk, activeAnim_.capturedPiece, pal,
                          sqPx, pieceRot(dispAtk.side), pieceRot(activeAnim_.capturedPiece.side));
            break;
        case reti::CaptureAnimStyle::WashiZen:
            drawWashiZenCapture(p, animProgress_, fromTl, toTl, capTl, dispAtk, activeAnim_.capturedPiece, pal,
                                sqPx, pieceRot(dispAtk.side), pieceRot(activeAnim_.capturedPiece.side));
            break;
        case reti::CaptureAnimStyle::FableScuffle:
            drawFableScuffle(p, animProgress_, fromTl, toTl, dispAtk, activeAnim_.capturedPiece, pal,
                             sqPx, pieceRot(dispAtk.side), pieceRot(activeAnim_.capturedPiece.side));
            break;
        case reti::CaptureAnimStyle::ModernArchitectural:
            drawModernCapture(p, animProgress_, fromTl, toTl, capTl, dispAtk, activeAnim_.capturedPiece, pal,
                              sqPx, pieceRot(dispAtk.side), pieceRot(activeAnim_.capturedPiece.side));
            break;
        case reti::CaptureAnimStyle::WalnutHeirloom:
            drawWalnutCapture(p, animProgress_, fromTl, toTl, capTl, dispAtk, activeAnim_.capturedPiece, pal,
                              sqPx, pieceRot(dispAtk.side), pieceRot(activeAnim_.capturedPiece.side));
            break;
        case reti::CaptureAnimStyle::CalmFade: {
            qreal e = easeOutCubic(animProgress_);
            if (!activeAnim_.capturedPiece.isEmpty()) {
                qreal fade = std::clamp(1.0 - animProgress_ * 1.4, 0.0, 1.0);
                if (fade > 0.02) {
                    reti::drawChessPiece(p, activeAnim_.capturedPiece, pal, capTl, sqPx, fade,
                                         pieceRot(activeAnim_.capturedPiece.side), 1.0 - 0.12 * (1.0 - fade));
                }
            }
            if (activeAnim_.isCastleKingSide || activeAnim_.isCastleQueenSide) {
                int rf = castleRookFrom(activeAnim_.isCastleKingSide, dispAtk.side);
                int rt = castleRookTo(activeAnim_.isCastleKingSide, dispAtk.side);
                QPointF rPos = lerpPt(squareToTopLeft(rf, sqPx, orient), squareToTopLeft(rt, sqPx, orient), e);
                reti::drawChessPiece(p, {dispAtk.side, reti::PieceType::Rook}, pal, rPos, sqPx, 1.0, pieceRot(dispAtk.side));
            }
            QPointF curPos = lerpPt(fromTl, toTl, e);
            qreal lift = (pal.id == reti::TableId::Washi) ? (1.0 + 0.07 * std::sin(animProgress_ * kPi)) : 1.0;
            reti::drawChessPiece(p, dispAtk, pal, curPos, sqPx, 1.0, pieceRot(dispAtk.side), lift);
            break;
        }
        }
    }

    // 5. Quiet legal move dots (empty destination squares — calm, uncluttered)
    if (backend_->showLegalHints() && !backend_->legalMovesFromSelected().empty()) {
        p.setPen(Qt::NoPen);
        p.setBrush(pal.legalDot);
        bool seen[64]{};
        for (const auto &m : backend_->legalMovesFromSelected()) {
            if (m.isCapture() || seen[m.to]) continue;
            seen[m.to] = true;
            QPointF tl = squareToTopLeft(m.to, sqPx, orient);
            p.drawEllipse(QPointF(tl.x() + sqPx * 0.5, tl.y() + sqPx * 0.5), sqPx * 0.145, sqPx * 0.145);
        }
    }

    // 6. Coaching Hint arrow & beacon
    if (auto arrow = backend_->coachingHintArrow(); arrow.has_value()) {
        drawHintOverlay(p, arrow->first, arrow->second, pal, sqPx, orient);
    }

    // 7. Floating dragged piece
    if (dragging_ && !dragPiece_.isEmpty()) {
        QPointF tl(dragPos_.x() - sqPx * 0.5, dragPos_.y() - sqPx * 0.55);
        reti::drawChessPiece(p, dragPiece_, pal, tl, sqPx, 0.96, pieceRot(dragPiece_.side), 1.12);
    }

    // Subtle board frame hairline
    p.setBrush(Qt::NoBrush);
    p.setPen(QPen(pal.boardBorder, 1.5));
    p.drawRect(QRectF(0.75, 0.75, sidePx - 1.5, sidePx - 1.5));
}

// -----------------------------------------------------------------------------
// Signature Capture Choreographies
// -----------------------------------------------------------------------------

void ChessBoardItem::drawRoninDuel(QPainter &p, qreal pr, QPointF fromTl, QPointF toTl,
                                   reti::Piece atk, reti::Piece def, const reti::TablePalette &pal,
                                   qreal sqPx, qreal atkRot, qreal defRot) const {
    const qreal sidePx = sqPx * 8.0;
    const QPointF arena(toTl.x() + sqPx * 0.5, toTl.y() + sqPx * 0.5);

    // Phase envelope: arena dim + manga speed lines
    const qreal dim = (pr < 0.15) ? smoothstep(0.0, 0.15, pr)
                                  : (pr > 0.85 ? smoothstep(1.0, 0.85, pr) : 1.0);
    p.fillRect(QRectF(0, 0, sidePx, sidePx), QColor(12, 16, 14, static_cast<int>(138 * dim)));

    // Radial manga speed-lines converging on the duel square
    p.save();
    p.setPen(QPen(QColor(250, 246, 235, static_cast<int>(56 * dim)), 1.6));
    for (int i = 0; i < 28; ++i) {
        qreal ang = (i * 2.0 * kPi / 28.0) + pr * 0.25;
        qreal rIn = sqPx * (1.25 + 0.15 * std::sin(i * 3.1 + pr * 9.0));
        qreal rOut = sidePx * 1.1;
        p.drawLine(QPointF(arena.x() + std::cos(ang) * rIn, arena.y() + std::sin(ang) * rIn),
                   QPointF(arena.x() + std::cos(ang) * rOut, arena.y() + std::sin(ang) * rOut));
    }
    p.restore();

    // Glowing courtyard dojo duel ring
    p.save();
    QRadialGradient ringGrad(arena, sqPx * 1.35);
    ringGrad.setColorAt(0.0, QColor(218, 168, 75, static_cast<int>(70 * dim)));
    ringGrad.setColorAt(0.6, QColor(46, 107, 78, static_cast<int>(38 * dim)));
    ringGrad.setColorAt(1.0, Qt::transparent);
    p.setPen(Qt::NoPen); p.setBrush(ringGrad);
    p.drawEllipse(arena, sqPx * 1.35, sqPx * 1.35);
    p.setBrush(Qt::NoBrush);
    p.setPen(QPen(QColor(218, 168, 75, static_cast<int>(155 * dim)), 2.0));
    p.drawEllipse(arena, sqPx * 0.92, sqPx * 0.92);
    p.restore();

    // Attacker approaches to dueling stance (0..0.28), executes weapon-specific art (0.28..0.68), settles (0.68..1.0)
    const QPointF dirVec = toTl - fromTl;
    const qreal dirLen = std::max(1.0, std::hypot(dirVec.x(), dirVec.y()));
    const QPointF ux(dirVec.x() / dirLen, dirVec.y() / dirLen);
    const QPointF stanceTl = toTl - ux * (sqPx * 0.78);

    QPointF atkPos = toTl;
    QPointF defPos = toTl;
    qreal atkScale = 1.0, defScale = 1.0, defAlpha = 1.0, atkLean = 0.0, defLean = 0.0;

    if (pr < 0.28) {
        qreal u = easeOutCubic(pr / 0.28);
        atkPos = lerpPt(fromTl, stanceTl, u);
        atkScale = 1.0 + 0.16 * u;
        defScale = 1.0 + 0.10 * u;
    } else if (pr < 0.60) {
        qreal u = (pr - 0.28) / 0.32;
        if (atk.type == reti::PieceType::Pawn) {
            // Aikido circular irimi-tenkan spiral & throw
            qreal ang = u * kPi * 1.75;
            atkPos = toTl + QPointF(std::cos(ang) * sqPx * 0.55 * (1.0 - u * 0.5),
                                    std::sin(ang) * sqPx * 0.55 * (1.0 - u * 0.5));
            defPos = toTl + QPointF(std::cos(ang + kPi) * sqPx * 0.28 * u,
                                    std::sin(ang + kPi) * sqPx * 0.28 * u);
            atkLean = std::sin(u * kPi) * 18.0;
            defLean = u * 38.0;
        } else if (atk.type == reti::PieceType::Queen) {
            // Crimson-Lotus sweeping triple-petal arc dance
            qreal arc = std::sin(u * kPi * 3.0);
            atkPos = lerpPt(stanceTl, toTl, easeOutCubic(u)) + QPointF(-ux.y() * sqPx * 0.45 * arc, ux.x() * sqPx * 0.45 * arc);
            atkLean = arc * 20.0;
        } else {
            // Decisive dash strike (Yari spear / Onmyoji strike / Kanabo slam / Iaido draw)
            qreal dash = smoothstep(0.45, 0.95, u);
            atkPos = lerpPt(stanceTl, toTl + ux * (sqPx * 0.18), dash);
            atkLean = dash * 16.0;
        }
        atkScale = 1.18;
        defScale = 1.10;
    } else {
        qreal u = (pr - 0.60) / 0.40;
        atkPos = lerpPt(toTl + ux * (sqPx * 0.12), toTl, easeOutCubic(u));
        atkScale = 1.18 - 0.18 * easeOutCubic(u);
        defPos = toTl + ux * (sqPx * 1.15 * easeOutCubic(u));
        defLean = 52.0 * easeOutCubic(u);
        defAlpha = std::clamp(1.0 - u * 1.55, 0.0, 1.0);
        defScale = 1.10 - 0.35 * u;
    }

    // Piece-specific weapon / energy visual signature!
    if (pr >= 0.32 && pr <= 0.86) {
        qreal wu = std::clamp((pr - 0.32) / 0.54, 0.0, 1.0);
        qreal wAlpha = std::sin(wu * kPi);
        p.save();
        if (atk.type == reti::PieceType::Bishop) {
            // Onmyoji gold lightning talisman bolts!
            p.setPen(QPen(withAlphaF(QColor("#F7D87C"), wAlpha), 3.2, Qt::SolidLine, Qt::RoundCap));
            for (int b = -1; b <= 1; ++b) {
                QPainterPath bolt;
                QPointF p0(arena.x() + b * sqPx * 0.55, arena.y() - sqPx * 1.45);
                bolt.moveTo(p0);
                bolt.lineTo(arena.x() + b * sqPx * 0.22 + sqPx * 0.18, arena.y() - sqPx * 0.65);
                bolt.lineTo(arena.x() - sqPx * 0.12, arena.y() - sqPx * 0.25);
                bolt.lineTo(arena);
                p.drawPath(bolt);
            }
        } else if (atk.type == reti::PieceType::Queen) {
            // Crimson-Lotus swirling blossom petals & twin golden crescent arcs!
            for (int k = 0; k < 10; ++k) {
                qreal ang = k * (2.0 * kPi / 10.0) + pr * 7.5;
                qreal rad = sqPx * (0.35 + 0.95 * wu);
                QPointF pt(arena.x() + std::cos(ang) * rad, arena.y() + std::sin(ang) * rad);
                p.setPen(Qt::NoPen);
                p.setBrush(withAlphaF(k % 2 == 0 ? QColor("#D94238") : QColor("#F0C36B"), wAlpha * 0.9));
                p.drawEllipse(pt, sqPx * 0.09, sqPx * 0.045);
            }
            p.setBrush(Qt::NoBrush);
            p.setPen(QPen(withAlphaF(QColor("#D94238"), wAlpha), 4.0, Qt::SolidLine, Qt::RoundCap));
            p.drawArc(QRectF(arena.x() - sqPx * 0.95, arena.y() - sqPx * 0.95, sqPx * 1.9, sqPx * 1.9),
                      static_cast<int>(pr * 360 * 16), 140 * 16);
        } else if (atk.type == reti::PieceType::Rook) {
            // Kanabo seismic shockwave rings!
            qreal rad = sqPx * (0.25 + 1.35 * easeOutCubic(wu));
            p.setBrush(Qt::NoBrush);
            p.setPen(QPen(withAlphaF(QColor("#E3B252"), wAlpha), 5.0 * (1.0 - wu * 0.6)));
            p.drawEllipse(arena, rad, rad * 0.72);
        } else if (atk.type == reti::PieceType::Pawn) {
            // Aikido flowing circular ki-swirl
            p.setBrush(Qt::NoBrush);
            p.setPen(QPen(withAlphaF(QColor("#FAF6EB"), wAlpha * 0.9), 3.2, Qt::SolidLine, Qt::RoundCap));
            p.drawArc(QRectF(arena.x() - sqPx * 0.75, arena.y() - sqPx * 0.75, sqPx * 1.5, sqPx * 1.5),
                      static_cast<int>(wu * 540 * 16), 210 * 16);
        } else {
            // Knight Yari spear thrust / King Iaido crescent katana slash
            QPainterPath slash;
            slash.moveTo(arena.x() - sqPx * 1.1, arena.y() + sqPx * 0.65);
            slash.quadTo(arena.x(), arena.y() - sqPx * 0.65, arena.x() + sqPx * 1.15, arena.y() - sqPx * 0.45);
            p.setBrush(Qt::NoBrush);
            p.setPen(QPen(withAlphaF(QColor("#FFFDF8"), wAlpha), 6.5, Qt::SolidLine, Qt::RoundCap));
            p.drawPath(slash);
            p.setPen(QPen(withAlphaF(QColor("#DAA84B"), wAlpha), 2.8, Qt::SolidLine, Qt::RoundCap));
            p.drawPath(slash);
        }
        p.restore();
    }

    // Draw defender & attacker
    if (defAlpha > 0.02) {
        reti::drawChessPiece(p, def, pal, defPos, sqPx, defAlpha, defRot + defLean, defScale);
    }
    reti::drawChessPiece(p, atk, pal, atkPos, sqPx, 1.0, atkRot + atkLean, atkScale);

    // Classic manga black-and-white Impact Frame flash at decisive strike (0.58..0.64)!
    if (pr >= 0.58 && pr <= 0.64) {
        qreal flash = std::sin(((pr - 0.58) / 0.06) * kPi);
        p.fillRect(QRectF(0, 0, sidePx, sidePx), QColor(255, 253, 245, static_cast<int>(135 * flash)));
    }
}

void ChessBoardItem::drawWashiZenCapture(QPainter &p, qreal pr, QPointF fromTl, QPointF toTl, QPointF capTl,
                                         reti::Piece atk, reti::Piece def, const reti::TablePalette &pal,
                                         qreal sqPx, qreal atkRot, qreal defRot) const {
    const QPointF center(capTl.x() + sqPx * 0.5, capTl.y() + sqPx * 0.5);
    const qreal moveT = smoothstep(0.0, 0.52, pr);
    const QPointF atkPos = lerpPt(fromTl, toTl, moveT);
    const qreal atkLift = 1.0 + 0.08 * std::sin(moveT * kPi);

    // Hand-brushed sumi-e Enso circle blooming around capture square (0.28..0.95)
    if (pr >= 0.25) {
        qreal eu = std::clamp((pr - 0.25) / 0.70, 0.0, 1.0);
        qreal eAlpha = (eu < 0.7) ? smoothstep(0.0, 0.25, eu) : smoothstep(1.0, 0.65, eu);
        p.save();
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlphaF(QColor("#24211E"), 0.52 * eAlpha), sqPx * 0.065, Qt::SolidLine, Qt::RoundCap));
        qreal rad = sqPx * (0.46 + 0.22 * easeOutCubic(eu));
        p.drawArc(QRectF(center.x() - rad, center.y() - rad, rad * 2, rad * 2),
                  40 * 16, static_cast<int>(310 * std::min(1.0, eu * 1.6) * 16));
        // Restrained Kyoto vermilion seal ripple
        p.setPen(QPen(withAlphaF(pal.accent, 0.65 * eAlpha), 2.0));
        p.drawEllipse(center, rad * 0.76, rad * 0.76);
        p.restore();
    }

    // Captured piece dissolves serenely upward into drifting ink petals
    qreal defFade = 1.0 - smoothstep(0.32, 0.78, pr);
    if (defFade > 0.02) {
        QPointF drift(capTl.x(), capTl.y() - sqPx * 0.16 * (1.0 - defFade));
        reti::drawChessPiece(p, def, pal, drift, sqPx, defFade, defRot, 1.0 - 0.14 * (1.0 - defFade));
    }
    reti::drawChessPiece(p, atk, pal, atkPos, sqPx, 1.0, atkRot, atkLift);
}

void ChessBoardItem::drawFableScuffle(QPainter &p, qreal pr, QPointF fromTl, QPointF toTl,
                                      reti::Piece atk, reti::Piece def, const reti::TablePalette &pal,
                                      qreal sqPx, qreal atkRot, qreal defRot) const {
    const QPointF center(toTl.x() + sqPx * 0.5, toTl.y() + sqPx * 0.5);
    qreal hop = std::sin(std::clamp(pr / 0.36, 0.0, 1.0) * kPi) * sqPx * 0.32;
    QPointF atkPos = lerpPt(fromTl, toTl, easeOutCubic(std::clamp(pr / 0.38, 0.0, 1.0))) - QPointF(0, hop);

    qreal defAlpha = 1.0 - smoothstep(0.48, 0.85, pr);
    QPointF defPos = toTl;
    qreal defShake = 0.0;
    if (pr >= 0.34 && pr <= 0.78) {
        qreal su = (pr - 0.34) / 0.44;
        defShake = std::sin(su * kPi * 7.0) * 14.0;
        defPos += QPointF(std::cos(su * kPi * 5.0) * sqPx * 0.12, -sqPx * 0.18 * su);
    }

    if (defAlpha > 0.02) {
        reti::drawChessPiece(p, def, pal, defPos, sqPx, defAlpha, defRot + defShake, 1.0,
                             pr > 0.32 ? reti::FableExpression::Dazed : reti::FableExpression::Normal);
    }
    qreal winHop = (pr > 0.72) ? std::sin(((pr - 0.72) / 0.28) * kPi) * sqPx * 0.16 : 0.0;
    reti::drawChessPiece(p, atk, pal, atkPos - QPointF(0, winHop), sqPx, 1.0, atkRot, 1.05,
                         pr < 0.72 ? reti::FableExpression::Charging : reti::FableExpression::Normal);

    // Comic cloud puffs & bouncing gold stars during scuffle (0.30..0.78)
    if (pr >= 0.30 && pr <= 0.80) {
        qreal cu = (pr - 0.30) / 0.50;
        qreal cAlpha = std::sin(cu * kPi);
        p.save();
        p.setPen(Qt::NoPen);
        for (int i = 0; i < 6; ++i) {
            qreal ang = i * (2.0 * kPi / 6.0) + cu * 2.5;
            qreal r = sqPx * (0.28 + 0.36 * cu);
            QPointF pt(center.x() + std::cos(ang) * r, center.y() + std::sin(ang) * r);
            p.setBrush(withAlphaF(QColor("#FFFDF5"), 0.86 * cAlpha));
            p.drawEllipse(pt, sqPx * 0.22, sqPx * 0.22);
            p.setBrush(withAlphaF(QColor("#F3C969"), cAlpha));
            p.drawEllipse(pt + QPointF(std::cos(ang) * sqPx * 0.14, std::sin(ang) * sqPx * 0.14), sqPx * 0.07, sqPx * 0.07);
        }
        p.restore();
    }
}

void ChessBoardItem::drawModernCapture(QPainter &p, qreal pr, QPointF fromTl, QPointF toTl, QPointF capTl,
                                       reti::Piece atk, reti::Piece def, const reti::TablePalette &pal,
                                       qreal sqPx, qreal atkRot, qreal defRot) const {
    const QPointF center(capTl.x() + sqPx * 0.5, capTl.y() + sqPx * 0.5);
    const qreal t = easeOutCubic(std::clamp(pr / 0.62, 0.0, 1.0));
    const QPointF atkPos = lerpPt(fromTl, toTl, t);

    // Crisp geometric accent shock-ring on contact (0.38..0.95)
    if (pr >= 0.36) {
        qreal ru = std::clamp((pr - 0.36) / 0.60, 0.0, 1.0);
        qreal rAlpha = (1.0 - ru) * 0.85;
        qreal rad = sqPx * (0.24 + 0.62 * easeOutCubic(ru));
        p.save();
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlphaF(pal.accent, rAlpha), 2.4 * (1.0 - ru * 0.5)));
        p.drawEllipse(center, rad, rad);
        p.restore();
    }

    qreal defAlpha = 1.0 - smoothstep(0.32, 0.66, pr);
    if (defAlpha > 0.02) {
        reti::drawChessPiece(p, def, pal, capTl, sqPx, defAlpha, defRot, 1.0 - 0.20 * (1.0 - defAlpha));
    }
    reti::drawChessPiece(p, atk, pal, atkPos, sqPx, 1.0, atkRot, 1.0 + 0.06 * std::sin(t * kPi));
}

void ChessBoardItem::drawWalnutCapture(QPainter &p, qreal pr, QPointF fromTl, QPointF toTl, QPointF capTl,
                                       reti::Piece atk, reti::Piece def, const reti::TablePalette &pal,
                                       qreal sqPx, qreal atkRot, qreal defRot) const {
    const QPointF center(capTl.x() + sqPx * 0.5, capTl.y() + sqPx * 0.5);
    const qreal t = smoothstep(0.0, 0.56, pr);
    const QPointF atkPos = lerpPt(fromTl, toTl, t);

    // Dignified side-tip of the captured Staunton piece
    qreal tipU = smoothstep(0.34, 0.88, pr);
    qreal defAlpha = 1.0 - smoothstep(0.50, 0.90, pr);
    if (defAlpha > 0.02) {
        QPointF tipTl = capTl + QPointF(sqPx * 0.28 * tipU, sqPx * 0.08 * tipU);
        reti::drawChessPiece(p, def, pal, tipTl, sqPx, defAlpha, defRot + 44.0 * tipU, 1.0 - 0.10 * tipU);
    }
    if (pr >= 0.36 && pr <= 0.86) {
        qreal hu = (pr - 0.36) / 0.50;
        p.save();
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(withAlphaF(pal.accent, (1.0 - hu) * 0.65), 2.2));
        p.drawEllipse(center, sqPx * (0.28 + 0.42 * hu), sqPx * (0.28 + 0.42 * hu));
        p.restore();
    }
    reti::drawChessPiece(p, atk, pal, atkPos, sqPx, 1.0, atkRot, 1.0 + 0.05 * std::sin(t * kPi));
}

void ChessBoardItem::drawHintOverlay(QPainter &p, int fromSq, int toSq, const reti::TablePalette &pal,
                                     qreal sqPx, reti::Side orient) const {
    QPointF fTl = squareToTopLeft(fromSq, sqPx, orient);
    QPointF tTl = squareToTopLeft(toSq, sqPx, orient);
    QPointF fC(fTl.x() + sqPx * 0.5, fTl.y() + sqPx * 0.5);
    QPointF tC(tTl.x() + sqPx * 0.5, tTl.y() + sqPx * 0.5);

    p.save();
    // Origin ring & destination beacon
    p.setBrush(withAlphaF(pal.accent, 0.22));
    p.setPen(QPen(withAlphaF(pal.accent, 0.88), 2.5));
    p.drawEllipse(fC, sqPx * 0.38, sqPx * 0.38);
    p.drawEllipse(tC, sqPx * 0.42, sqPx * 0.42);

    // Sweeping arrow shaft + crisp arrowhead
    QPointF dv = tC - fC;
    qreal len = std::max(1.0, std::hypot(dv.x(), dv.y()));
    QPointF u(dv.x() / len, dv.y() / len);
    QPointF start = fC + u * (sqPx * 0.24);
    QPointF tip = tC - u * (sqPx * 0.14);
    QPointF shaftEnd = tip - u * (sqPx * 0.24);

    p.setPen(QPen(withAlphaF(pal.accent, 0.85), sqPx * 0.11, Qt::SolidLine, Qt::RoundCap));
    p.drawLine(start, shaftEnd);

    QPointF perp(-u.y(), u.x());
    QPainterPath head;
    head.moveTo(tip);
    head.lineTo(shaftEnd + perp * (sqPx * 0.18));
    head.lineTo(shaftEnd - perp * (sqPx * 0.18));
    head.closeSubpath();
    p.setPen(Qt::NoPen);
    p.setBrush(withAlphaF(pal.accent, 0.94));
    p.drawPath(head);
    p.restore();
}
