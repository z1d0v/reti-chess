#include "board_item.h"
#include "piece_painter.h"
#include "ronin_fight.h"
#include "table_animations.h"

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
    const qreal t = std::clamp((x - e0) / (e1 - e0), 0.0, 1.0);
    return t * t * (3.0 - 2.0 * t);
}

qreal easeOutCubic(qreal t) {
    t = std::clamp(t, 0.0, 1.0);
    const qreal u = 1.0 - t;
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
    const qreal raw = static_cast<qreal>(animClock_.elapsed()) / animDurationMs_;
    if (raw >= 1.0) {
        animProgress_ = 1.0;
        frameTimer_.stop();
    } else {
        animProgress_ = raw;
    }
    update();
}

QPointF ChessBoardItem::squareToTopLeft(int sq, qreal sqPx, reti::Side orient) const {
    const int file = reti::fileOf(sq);
    const int rank = reti::rankOf(sq);
    const int col = (orient == reti::Side::White) ? file : (7 - file);
    const int row = (orient == reti::Side::White) ? (7 - rank) : rank;
    return QPointF(col * sqPx, row * sqPx);
}

int ChessBoardItem::pointToSquare(QPointF pos, qreal sqPx, reti::Side orient) const {
    if (sqPx <= 0.1) return reti::SQ_NONE;
    const int col = std::clamp(static_cast<int>(std::floor(pos.x() / sqPx)), 0, 7);
    const int row = std::clamp(static_cast<int>(std::floor(pos.y() / sqPx)), 0, 7);
    const int file = (orient == reti::Side::White) ? col : (7 - col);
    const int rank = (orient == reti::Side::White) ? (7 - row) : row;
    return reti::sqOf(file, rank);
}

// -----------------------------------------------------------------------------
// Mouse Interaction (including Tap-to-Skip on Ongoing Fight Animations!)
// -----------------------------------------------------------------------------

void ChessBoardItem::mousePressEvent(QMouseEvent *event) {
    if (!backend_) return;

    if (event->button() == Qt::LeftButton && !backend_->hasPendingPromotion() && isCustomCaptureRunning()) {
        skipAnimationNow();
        backend_->skipActiveCaptureAnimation();
        event->accept();
        return;
    }

    const qreal sqPx = std::min(width(), height()) / 8.0;
    const int sq = pointToSquare(event->position(), sqPx, backend_->boardOrientation());
    if (sq == reti::SQ_NONE) return;

    if (event->button() == Qt::RightButton && backend_->canResign()) {
        const auto piece = backend_->boardState().pieceAt(sq);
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

    const auto piece = backend_->boardState().pieceAt(sq);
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
        const QPointF d = dragPos_ - pressPos_;
        if (std::hypot(d.x(), d.y()) >= 7.0) {
            dragging_ = true;
            kingHoldTimer_.stop();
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
        const int targetSq = pointToSquare(releasePos, sqPx, backend_->boardOrientation());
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
            const auto pc = backend_->boardState().pieceAt(sq);
            if (!pc.isEmpty() && pc.side == backend_->boardState().turn) {
                clickable = true;
            } else {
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
    p.setClipRect(QRectF(0.0, 0.0, sidePx, sidePx));

    const auto pal = backend_->activeTablePalette();
    const auto &state = backend_->boardState();
    const auto orient = backend_->boardOrientation();
    const bool tabletop = backend_->tabletopMode();

    auto pieceRot = [&](reti::Side s) -> qreal {
        return (tabletop && s == reti::Side::Black) ? 180.0 : 0.0;
    };

    // 1. Board squares & tucked corner coordinates
    QFont coordFont(QStringLiteral("JetBrains Mono"));
    coordFont.setPixelSize(std::max(10, static_cast<int>(sqPx * 0.165)));
    coordFont.setWeight(QFont::Medium);
    p.setFont(coordFont);

    for (int row = 0; row < 8; ++row) {
        for (int col = 0; col < 8; ++col) {
            const int file = (orient == reti::Side::White) ? col : (7 - col);
            const int rank = (orient == reti::Side::White) ? (7 - row) : row;
            const bool isLight = ((file + rank) & 1) == 1;
            const QRectF r(col * sqPx, row * sqPx, sqPx, sqPx);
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
            const bool isLight = ((reti::fileOf(sq) + reti::rankOf(sq)) & 1) == 1;
            const QPointF tl = squareToTopLeft(sq, sqPx, orient);
            p.fillRect(QRectF(tl, QSizeF(sqPx, sqPx)), isLight ? pal.lastMoveLight : pal.lastMoveDark);
        }
    }

    if (const int sel = backend_->selectedSquare(); sel != reti::SQ_NONE) {
        const QPointF tl = squareToTopLeft(sel, sqPx, orient);
        p.fillRect(QRectF(tl, QSizeF(sqPx, sqPx)), pal.selectedSquare);
    }

    if (const int ck = backend_->checkedKingSquare(); ck != reti::SQ_NONE) {
        const QPointF tl = squareToTopLeft(ck, sqPx, orient);
        const QPointF c(tl.x() + sqPx * 0.5, tl.y() + sqPx * 0.5);
        QRadialGradient rg(c, sqPx * 0.58);
        rg.setColorAt(0.0, pal.checkHalo);
        rg.setColorAt(0.55, withAlphaF(pal.checkHalo, 0.45));
        rg.setColorAt(1.0, Qt::transparent);
        p.setPen(Qt::NoPen);
        p.setBrush(rg);
        p.drawEllipse(c, sqPx * 0.58, sqPx * 0.58);
    }

    if (backend_->cursorVisible() && backend_->cursorSquare() != reti::SQ_NONE) {
        const QPointF tl = squareToTopLeft(backend_->cursorSquare(), sqPx, orient);
        const QRectF r(tl.x() + 2.5, tl.y() + 2.5, sqPx - 5.0, sqPx - 5.0);
        const qreal arm = sqPx * 0.22;
        p.fillRect(QRectF(tl, QSizeF(sqPx, sqPx)), withAlphaF(pal.accent, 0.11));
        p.setBrush(Qt::NoBrush);
        p.setPen(QPen(pal.accent, 2.4, Qt::SolidLine, Qt::RoundCap, Qt::RoundJoin));
        // Four crisp architectural L-brackets around the focused square
        p.drawLine(QPointF(r.left(), r.top() + arm), r.topLeft());
        p.drawLine(r.topLeft(), QPointF(r.left() + arm, r.top()));
        p.drawLine(QPointF(r.right() - arm, r.top()), r.topRight());
        p.drawLine(r.topRight(), QPointF(r.right(), r.top() + arm));
        p.drawLine(QPointF(r.left(), r.bottom() - arm), r.bottomLeft());
        p.drawLine(r.bottomLeft(), QPointF(r.left() + arm, r.bottom()));
        p.drawLine(QPointF(r.right() - arm, r.bottom()), r.bottomRight());
        p.drawLine(r.bottomRight(), QPointF(r.right(), r.bottom() - arm));
    }

    if (const int pHint = backend_->puzzleHintSquare(); pHint != reti::SQ_NONE) {
        const QPointF tl = squareToTopLeft(pHint, sqPx, orient);
        p.setBrush(withAlphaF(pal.accent, 0.22));
        p.setPen(QPen(pal.accent, 2.6));
        p.drawRect(QRectF(tl.x() + 2.0, tl.y() + 2.0, sqPx - 4.0, sqPx - 4.0));
    }

    if (dragging_ && !dragPiece_.isEmpty()) {
        const int tSq = pointToSquare(dragPos_, sqPx, orient);
        if (tSq != reti::SQ_NONE) {
            bool isLegal = false;
            for (const auto &m : backend_->legalMovesFromSelected()) {
                if (m.to == tSq) { isLegal = true; break; }
            }
            const QPointF tl = squareToTopLeft(tSq, sqPx, orient);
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
        const qreal pr = animProgress_;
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
        const QPointF ftl = squareToTopLeft(fightSq, sqPx, orient);
        fightCenter = QPointF(ftl.x() + sqPx * 0.5, ftl.y() + sqPx * 0.5);
    }

    for (int sq = 0; sq < 64; ++sq) {
        if (sq == draggedSq || sq == hiddenDestSq || sq == hiddenRookSq) continue;
        const reti::Piece pc = state.pieceAt(sq);
        if (pc.isEmpty()) continue;

        QPointF tl = squareToTopLeft(sq, sqPx, orient);
        qreal extraRot = 0.0;
        if (specEnv > 0.01 && fightSq != reti::SQ_NONE) {
            const int cheb = std::max(std::abs(reti::fileOf(sq) - reti::fileOf(fightSq)),
                                      std::abs(reti::rankOf(sq) - reti::rankOf(fightSq)));
            const QPointF myC(tl.x() + sqPx * 0.5, tl.y() + sqPx * 0.5);
            const qreal vx = myC.x() - fightCenter.x(), vy = myC.y() - fightCenter.y();
            const qreal dist = std::max(1.0, std::hypot(vx, vy));
            const bool isRonin = (activeAnim_.captureStyle == reti::CaptureAnimStyle::RoninDuel);
            const qreal push = (cheb == 1) ? (isRonin ? 0.26 : 0.16)
                                           : (cheb == 2 ? (isRonin ? 0.14 : 0.07) : (isRonin ? 0.045 : 0.0));
            if (push > 0.0) {
                const qreal step = sqPx * (push * specEnv + 0.075 * impactFlinch * (cheb <= 2 ? 1.0 : 0.6));
                const qreal hopY = -sqPx * 0.085 * impactFlinch * (cheb <= 2 ? 1.0 : 0.55);
                tl = QPointF(tl.x() + (vx / dist) * step, tl.y() + (vy / dist) * step + hopY);
                const qreal towardX = (vx > 1.0) ? -1.0 : (vx < -1.0 ? 1.0 : 0.0);
                extraRot = towardX * (cheb <= 2 ? 10.0 : 5.5) * specEnv - towardX * 4.5 * impactFlinch;
            }
        }
        reti::drawChessPiece(p, pc, pal, tl, sqPx, 1.0, pieceRot(pc.side) + extraRot);
    }

    // 4. Legal move dots (selected piece OR soft preview under keyboard cursor) & arrows
    if (!isCustomCaptureRunning() && backend_->showLegalHints()) {
        if (!backend_->legalMovesFromSelected().empty()) {
            p.setPen(Qt::NoPen);
            p.setBrush(pal.legalDot);
            bool seen[64]{};
            for (const auto &m : backend_->legalMovesFromSelected()) {
                if (seen[m.to]) continue;
                seen[m.to] = true;
                const QPointF tl = squareToTopLeft(m.to, sqPx, orient);
                if (m.isCapture()) {
                    p.setBrush(Qt::NoBrush);
                    p.setPen(QPen(pal.captureRing, std::max(2.2, sqPx * 0.055)));
                    p.drawEllipse(QPointF(tl.x() + sqPx * 0.5, tl.y() + sqPx * 0.5), sqPx * 0.43, sqPx * 0.43);
                    p.setPen(Qt::NoPen);
                    p.setBrush(pal.legalDot);
                } else {
                    p.drawEllipse(QPointF(tl.x() + sqPx * 0.5, tl.y() + sqPx * 0.5), sqPx * 0.145, sqPx * 0.145);
                }
            }
        } else {
            const auto preview = backend_->cursorPreviewMoves();
            if (!preview.empty()) {
                p.setPen(Qt::NoPen);
                p.setBrush(withAlphaF(pal.legalDot, pal.legalDot.alphaF() * 0.55));
                bool seen[64]{};
                for (const auto &m : preview) {
                    if (seen[m.to]) continue;
                    seen[m.to] = true;
                    const QPointF tl = squareToTopLeft(m.to, sqPx, orient);
                    if (m.isCapture()) {
                        p.setBrush(Qt::NoBrush);
                        p.setPen(QPen(withAlphaF(pal.captureRing, 0.48), std::max(1.8, sqPx * 0.042)));
                        p.drawEllipse(QPointF(tl.x() + sqPx * 0.5, tl.y() + sqPx * 0.5), sqPx * 0.42, sqPx * 0.42);
                        p.setPen(Qt::NoPen);
                        p.setBrush(withAlphaF(pal.legalDot, pal.legalDot.alphaF() * 0.55));
                    } else {
                        p.drawEllipse(QPointF(tl.x() + sqPx * 0.5, tl.y() + sqPx * 0.5), sqPx * 0.12, sqPx * 0.12);
                    }
                }
            }
        }
    }

    if (!isCustomCaptureRunning()) {
        if (auto arrow = backend_->coachingHintArrow(); arrow.has_value()) {
            drawHintOverlay(p, arrow->first, arrow->second, pal, sqPx, orient);
        }
        if (auto alg = backend_->algebraicPreviewArrow(); alg.has_value()) {
            p.save();
            p.setOpacity(0.72);
            drawHintOverlay(p, alg->first, alg->second, pal, sqPx, orient);
            p.restore();
        }
    }

    // 5. Active move signature glide / castling rook / ALL 5 full-craft capture choreographies!
    if (animRunning) {
        const QPointF fromTl = squareToTopLeft(activeAnim_.from, sqPx, orient);
        const QPointF toTl = squareToTopLeft(activeAnim_.to, sqPx, orient);
        const int capSq = activeAnim_.isEnPassant
                              ? reti::sqOf(reti::fileOf(activeAnim_.to), reti::rankOf(activeAnim_.from))
                              : activeAnim_.to;
        const QPointF capTl = squareToTopLeft(capSq, sqPx, orient);
        reti::Piece dispAtk = activeAnim_.movedPiece;
        if (activeAnim_.promotion != reti::PieceType::None) dispAtk.type = activeAnim_.promotion;

        switch (activeAnim_.captureStyle) {
        case reti::CaptureAnimStyle::RoninDuel:
            reti::drawRoninDuelFull(p, QSizeF(sidePx, sidePx), animProgress_, fromTl, toTl,
                                    dispAtk, activeAnim_.capturedPiece, pal, sqPx,
                                    pieceRot(dispAtk.side), pieceRot(activeAnim_.capturedPiece.side));
            break;
        case reti::CaptureAnimStyle::WashiZen:
            reti::drawWashiZenCaptureFull(p, animProgress_, fromTl, toTl, capTl,
                                          dispAtk, activeAnim_.capturedPiece, pal, sqPx,
                                          pieceRot(dispAtk.side), pieceRot(activeAnim_.capturedPiece.side));
            break;
        case reti::CaptureAnimStyle::FableScuffle:
            reti::drawFableFightFull(p, animProgress_, fromTl, toTl,
                                     dispAtk, activeAnim_.capturedPiece, pal, sqPx,
                                     pieceRot(dispAtk.side), pieceRot(activeAnim_.capturedPiece.side));
            break;
        case reti::CaptureAnimStyle::ModernArchitectural:
            reti::drawModernCaptureFull(p, animProgress_, fromTl, toTl, capTl,
                                        dispAtk, activeAnim_.capturedPiece, pal, sqPx,
                                        pieceRot(dispAtk.side), pieceRot(activeAnim_.capturedPiece.side));
            break;
        case reti::CaptureAnimStyle::WalnutHeirloom:
            reti::drawWalnutCaptureFull(p, animProgress_, fromTl, toTl, capTl,
                                        dispAtk, activeAnim_.capturedPiece, pal, sqPx,
                                        pieceRot(dispAtk.side), pieceRot(activeAnim_.capturedPiece.side));
            break;
        case reti::CaptureAnimStyle::CalmFade: {
            const qreal e = easeOutCubic(animProgress_);
            if (!activeAnim_.capturedPiece.isEmpty()) {
                const qreal fade = std::clamp(1.0 - animProgress_ * 1.4, 0.0, 1.0);
                if (fade > 0.02) {
                    reti::drawChessPiece(p, activeAnim_.capturedPiece, pal, capTl, sqPx, fade,
                                         pieceRot(activeAnim_.capturedPiece.side), 1.0 - 0.12 * (1.0 - fade));
                }
            }
            if (activeAnim_.isCastleKingSide || activeAnim_.isCastleQueenSide) {
                const int rf = castleRookFrom(activeAnim_.isCastleKingSide, dispAtk.side);
                const int rt = castleRookTo(activeAnim_.isCastleKingSide, dispAtk.side);
                const QPointF rPos = lerpPt(squareToTopLeft(rf, sqPx, orient), squareToTopLeft(rt, sqPx, orient), e);
                reti::drawChessPiece(p, {dispAtk.side, reti::PieceType::Rook}, pal, rPos, sqPx, 1.0, pieceRot(dispAtk.side));
            }
            if (backend_->tableAnimations() && activeAnim_.capturedPiece.isEmpty()) {
                if (pal.id == reti::TableId::Washi) {
                    reti::drawWashiSlowGlide(p, animProgress_, fromTl, toTl, dispAtk, pal, sqPx, pieceRot(dispAtk.side));
                    break;
                }
                if (pal.id == reti::TableId::Modern || pal.id == reti::TableId::Omarchy) {
                    reti::drawModernSignatureGlide(p, animProgress_, fromTl, toTl, dispAtk, pal, sqPx, pieceRot(dispAtk.side));
                    break;
                }
                if (pal.id == reti::TableId::Walnut) {
                    reti::drawWalnutSignatureGlide(p, animProgress_, fromTl, toTl, dispAtk, pal, sqPx, pieceRot(dispAtk.side));
                    break;
                }
            }
            const QPointF curPos = lerpPt(fromTl, toTl, e);
            reti::drawChessPiece(p, dispAtk, pal, curPos, sqPx, 1.0, pieceRot(dispAtk.side));
            break;
        }
        }
    }

    // 6. Floating dragged piece
    if (dragging_ && !dragPiece_.isEmpty()) {
        const QPointF tl(dragPos_.x() - sqPx * 0.5, dragPos_.y() - sqPx * 0.55);
        reti::drawChessPiece(p, dragPiece_, pal, tl, sqPx, 0.96, pieceRot(dragPiece_.side), 1.12);
    }

    // Subtle board frame hairline
    p.setBrush(Qt::NoBrush);
    p.setPen(QPen(pal.boardBorder, 1.5));
    p.drawRect(QRectF(0.75, 0.75, sidePx - 1.5, sidePx - 1.5));
}

void ChessBoardItem::drawHintOverlay(QPainter &p, int fromSq, int toSq, const reti::TablePalette &pal,
                                     qreal sqPx, reti::Side orient) const {
    const QPointF fTl = squareToTopLeft(fromSq, sqPx, orient);
    const QPointF tTl = squareToTopLeft(toSq, sqPx, orient);
    const QPointF fC(fTl.x() + sqPx * 0.5, fTl.y() + sqPx * 0.5);
    const QPointF tC(tTl.x() + sqPx * 0.5, tTl.y() + sqPx * 0.5);

    p.save();
    p.setBrush(withAlphaF(pal.accent, 0.22));
    p.setPen(QPen(withAlphaF(pal.accent, 0.88), 2.5));
    p.drawEllipse(fC, sqPx * 0.38, sqPx * 0.38);
    p.drawEllipse(tC, sqPx * 0.42, sqPx * 0.42);

    const QPointF dv = tC - fC;
    const qreal len = std::max(1.0, std::hypot(dv.x(), dv.y()));
    const QPointF u(dv.x() / len, dv.y() / len);
    const QPointF start = fC + u * (sqPx * 0.24);
    const QPointF tip = tC - u * (sqPx * 0.14);
    const QPointF shaftEnd = tip - u * (sqPx * 0.24);

    p.setPen(QPen(withAlphaF(pal.accent, 0.85), sqPx * 0.11, Qt::SolidLine, Qt::RoundCap));
    p.drawLine(start, shaftEnd);

    const QPointF perp(-u.y(), u.x());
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
