#include "backend.h"
#include "commentator.h"
#include "opening_book.h"
#include "theme.h"

#include <QClipboard>
#include <QCoreApplication>
#include <QDir>
#include <QFile>
#include <QFileInfo>
#include <QGuiApplication>
#include <QJsonArray>
#include <QJsonDocument>
#include <QJsonObject>
#include <QMetaObject>
#include <QRandomGenerator>
#include <QSaveFile>
#include <QStandardPaths>

#include <algorithm>
#include <thread>

namespace {

int64_t capturePaceMs(reti::CaptureAnimStyle style, int slideMs, bool tableAnims) {
    if (!tableAnims) return 260;
    switch (style) {
    case reti::CaptureAnimStyle::RoninDuel:           return 1920;
    case reti::CaptureAnimStyle::WashiZen:            return 1360;
    case reti::CaptureAnimStyle::WalnutHeirloom:      return 900;
    case reti::CaptureAnimStyle::FableScuffle:        return 800;
    case reti::CaptureAnimStyle::ModernArchitectural: return 680;
    case reti::CaptureAnimStyle::CalmFade:            return std::max<int64_t>(380, slideMs + 130);
    }
    return 400;
}

QString pieceKeyName(reti::PieceType t) {
    switch (t) {
    case reti::PieceType::Pawn:   return "pawn";
    case reti::PieceType::Knight: return "knight";
    case reti::PieceType::Bishop: return "bishop";
    case reti::PieceType::Rook:   return "rook";
    case reti::PieceType::Queen:  return "queen";
    case reti::PieceType::King:   return "king";
    default:                      return "";
    }
}

reti::PieceType pieceTypeFromKey(const QString &k) {
    const QString l = k.toLower();
    if (l == "queen" || l == "q")  return reti::PieceType::Queen;
    if (l == "rook" || l == "r")   return reti::PieceType::Rook;
    if (l == "bishop" || l == "b") return reti::PieceType::Bishop;
    if (l == "knight" || l == "n") return reti::PieceType::Knight;
    return reti::PieceType::Queen;
}

QVariantList capturedToVariant(const std::vector<reti::PieceType> &list) {
    QVariantList out;
    for (auto pt : list) out.append(pieceKeyName(pt));
    return out;
}

QString earlyFallTitleForTable(reti::TableId id) {
    switch (id) {
    case reti::TableId::Ronin:   return "Back to the Dojo";
    case reti::TableId::Washi:   return "Humble Apprentice";
    case reti::TableId::Fable:   return "Dizzy Tumble!";
    case reti::TableId::Walnut:  return "Toppled Pawn";
    case reti::TableId::Modern:
    case reti::TableId::Omarchy: return "First Step, Pure Zen";
    }
    return "Back to the Dojo";
}

QString ceremonyFlavorForTable(reti::TableId id, const QString &tier) {
    if (tier == "new_record") {
        switch (id) {
        case reti::TableId::Ronin:   return "The blade is sheathed under falling blossoms — a new personal peak across the courtyard.";
        case reti::TableId::Washi:   return "A single unbroken sumi stroke marks a new summit.";
        case reti::TableId::Fable:   return "The whole wooden kingdom is cheering your brand-new record!";
        case reti::TableId::Walnut:  return "Timeless precision — a new high mark across satin maple and roasted walnut.";
        case reti::TableId::Modern:
        case reti::TableId::Omarchy: return "Clarity, calculation, and quiet geometry — a new personal best.";
        }
    }
    if (tier == "milestone") {
        return "A sharp, composed climb — ready to push one rung higher next time.";
    }
    switch (id) {
    case reti::TableId::Ronin:   return "Your katana slipped right out of the scabbard — every master starts with a tumble.";
    case reti::TableId::Washi:   return "One autumn leaf falls quietly. Tomorrow's board begins fresh.";
    case reti::TableId::Fable:   return "A few dizzy stars and a wobbly crown — ready for an instant rematch!";
    case reti::TableId::Walnut:  return "Even a grandmaster knocks over a pawn once in a while.";
    case reti::TableId::Modern:
    case reti::TableId::Omarchy: return "Minimal steps, maximum humility. Try another climb.";
    }
    return "Minimal steps, maximum humility. Try another climb.";
}

} // namespace

Backend::Backend(Theme *omarchyTheme, const QString &stateFilePath, QObject *parent)
    : QObject(parent),
      omarchyTheme_(omarchyTheme),
      stateFilePath_(stateFilePath.isEmpty() ? defaultStatePath() : stateFilePath),
      sound_(std::make_unique<reti::SoundEngine>()),
      maia3_(std::make_shared<reti::Maia3Runner>()) {
    if (omarchyTheme_) {
        connect(omarchyTheme_, &Theme::changed, this, [this] {
            if (activeTable_ == reti::TableId::Omarchy) {
                emit paletteChanged();
                emit boardChanged();
            } else {
                emit paletteChanged();
            }
        });
    }

    clockTimer_.setInterval(100);
    connect(&clockTimer_, &QTimer::timeout, this, &Backend::tickClock);

    pacingTimer_.setSingleShot(true);
    connect(&pacingTimer_, &QTimer::timeout, this, [this] {
        pacingDone_ = true;
        if (engineMoveReady_ && pendingEngineGen_ == engineGen_ && isEngineThinking_) {
            auto move = pendingEngineMove_;
            pendingEngineMove_.reset();
            isEngineThinking_ = false;
            emit stateChanged();
            if (move.has_value()) commitMove(*move, true);
        }
    });

    gameEndDelayTimer_.setSingleShot(true);
    connect(&gameEndDelayTimer_, &QTimer::timeout, this, [this] {
        if (!isGameOver() || isPuzzleMode()) return;
        if (pendingGameEndIsAscentCeremony_ && ascentRun_.has_value() && ascentRun_->isFinished) {
            triggerAscentCeremony(*ascentRun_);
        } else {
            triggerGameEndOverlay(pendingGameEndOutcome_);
        }
    });

    puzzleReplyTimer_.setSingleShot(true);

    loadState();
    if (history_.empty()) {
        startNewGameInternal(reti::GameMode::VsComputer, reti::Side::White, reti::Difficulty::Casual,
                             reti::ClockPreset::Untimed, reti::BoardState::INITIAL_FEN, {}, true, 0);
    }
    clockTimer_.start();
}

Backend::~Backend() {
    {
        std::lock_guard<std::mutex> lock(life_->mu);
        life_->alive = false;
    }
    cancelAsyncWorkers();
}

QString Backend::defaultStatePath() const {
    const QString dir = QStandardPaths::writableLocation(QStandardPaths::GenericDataLocation) + "/reti";
    return dir + "/state.json";
}

reti::TablePalette Backend::activeTablePalette() const {
    return reti::buildTablePalette(activeTable_, omarchyTheme_);
}

QVariantList Backend::tables() const {
    QVariantList out;
    for (auto id : reti::allTableIds()) {
        out.append(reti::buildTablePalette(id, omarchyTheme_).toVariantMap());
    }
    return out;
}

reti::Side Backend::boardOrientation() const {
    if (activePuzzle_.has_value()) return activePuzzle_->playerSide();
    if (mode_ == reti::GameMode::Tabletop) return manualFlip_ ? reti::Side::Black : reti::Side::White;
    if (mode_ == reti::GameMode::PassAndPlay) return manualFlip_ ? reti::opposite(board_.turn) : board_.turn;
    return manualFlip_ ? reti::opposite(humanSide_) : humanSide_;
}

int Backend::checkedKingSquare() const {
    return reti::MoveGen::isInCheck(board_, board_.turn) ? board_.findKing(board_.turn) : reti::SQ_NONE;
}

std::optional<std::pair<int, int>> Backend::coachingHintArrow() const {
    if (!hasCoachingHint_ || hintFrom_ == reti::SQ_NONE || hintTo_ == reti::SQ_NONE) return std::nullopt;
    return std::make_pair(hintFrom_, hintTo_);
}

std::optional<std::pair<int, int>> Backend::algebraicPreviewArrow() const {
    if (algPreviewFrom_ == reti::SQ_NONE || algPreviewTo_ == reti::SQ_NONE) return std::nullopt;
    return std::make_pair(algPreviewFrom_, algPreviewTo_);
}

std::vector<reti::ChessMove> Backend::cursorPreviewMoves() const {
    if (!cursorVisible_ || selectedSquare_ != reti::SQ_NONE || !isHumanTurn() || hasPendingPromotion()) return {};
    if (cursorSquare_ < 0 || cursorSquare_ >= 64) return {};
    const auto pc = board_.pieceAt(cursorSquare_);
    if (pc.isEmpty() || pc.side != board_.turn) return {};
    std::vector<reti::ChessMove> out;
    for (const auto &m : reti::MoveGen::legalMoves(board_)) {
        if (m.from == cursorSquare_) out.push_back(m);
    }
    return out;
}

bool Backend::isHumanTurn() const {
    if (isGameOver() || isEngineThinking_) return false;
    if (activePuzzle_.has_value()) {
        return !puzzleSolved_ && board_.turn == activePuzzle_->playerSide();
    }
    if (mode_ == reti::GameMode::VsComputer) return board_.turn == humanSide_;
    return true;
}

QString Backend::resignPromptText() const {
    if (isAscentGame()) {
        return "Tip your King to resign this rung? One loss ends your Ascent run.";
    }
    if (mode_ == reti::GameMode::VsComputer) {
        return "Tip your King to concede this game?";
    }
    return QString("%1 tips the King to concede this match?")
        .arg(board_.turn == reti::Side::White ? "White" : "Black");
}

QString Backend::headerModeTag() const {
    if (activePuzzle_.has_value()) {
        return QString("Puzzle · %1").arg(QString::fromStdString(activePuzzle_->theme));
    }
    if (activeAscentRungElo_ > 0) {
        return QString("Ascent · %1").arg(activeAscentRungElo_);
    }
    if (mode_ == reti::GameMode::VsComputer) {
        const QString eng = (!studyLabel_.isEmpty() || !useMaia3_ || !maia3Available()) ? "Native" : "Maia-3";
        return QString("%1 · %2").arg(eng, QString::fromStdString(reti::difficultyLabel(difficulty_)));
    }
    return mode_ == reti::GameMode::PassAndPlay ? "Pass & play" : "Tabletop";
}

QString Backend::playerLabelFor(reti::Side side) const {
    if (activePuzzle_.has_value()) {
        return side == activePuzzle_->playerSide() ? "You" : "Puzzle";
    }
    if (mode_ == reti::GameMode::VsComputer) {
        if (side == humanSide_) return "You";
        if (activeAscentRungElo_ > 0) return QString("Bot · %1 Elo").arg(activeAscentRungElo_);
        const QString eng = (!studyLabel_.isEmpty() || !useMaia3_ || !maia3Available()) ? "Reti" : "Maia-3";
        return QString("%1 · %2").arg(eng, QString::fromStdString(reti::difficultyLabel(difficulty_)));
    }
    return side == reti::Side::White ? "White" : "Black";
}

QString Backend::topPlayerLabel() const { return playerLabelFor(reti::opposite(boardOrientation())); }
QString Backend::bottomPlayerLabel() const { return playerLabelFor(boardOrientation()); }

bool Backend::topPlayerActive() const {
    return !isGameOver() && !puzzleSolved_ && board_.turn == reti::opposite(boardOrientation());
}
bool Backend::bottomPlayerActive() const {
    return !isGameOver() && !puzzleSolved_ && board_.turn == boardOrientation();
}
bool Backend::topPlayerThinking() const { return isEngineThinking_ && topPlayerActive(); }
bool Backend::bottomPlayerThinking() const { return isEngineThinking_ && bottomPlayerActive(); }

QString Backend::topClockText() const {
    if (!isTimed()) return {};
    int64_t ms = (reti::opposite(boardOrientation()) == reti::Side::White) ? whiteTimeMs_ : blackTimeMs_;
    return QString::fromStdString(reti::formatClockMs(ms));
}
QString Backend::bottomClockText() const {
    if (!isTimed()) return {};
    int64_t ms = (boardOrientation() == reti::Side::White) ? whiteTimeMs_ : blackTimeMs_;
    return QString::fromStdString(reti::formatClockMs(ms));
}

bool Backend::topClockLow() const {
    if (!isTimed()) return false;
    int64_t ms = (reti::opposite(boardOrientation()) == reti::Side::White) ? whiteTimeMs_ : blackTimeMs_;
    return ms > 0 && ms <= 10000;
}

bool Backend::bottomClockLow() const {
    if (!isTimed()) return false;
    int64_t ms = (boardOrientation() == reti::Side::White) ? whiteTimeMs_ : blackTimeMs_;
    return ms > 0 && ms <= 10000;
}

QVariantList Backend::topCaptured() const {
    auto s = reti::opposite(boardOrientation());
    return capturedToVariant(s == reti::Side::White ? material_.capturedByWhite : material_.capturedByBlack);
}
QVariantList Backend::bottomCaptured() const {
    auto s = boardOrientation();
    return capturedToVariant(s == reti::Side::White ? material_.capturedByWhite : material_.capturedByBlack);
}
int Backend::topMaterialLead() const {
    return (reti::opposite(boardOrientation()) == reti::Side::White) ? material_.whiteLead : material_.blackLead;
}
int Backend::bottomMaterialLead() const {
    return (boardOrientation() == reti::Side::White) ? material_.whiteLead : material_.blackLead;
}

QStringList Backend::sanHistory() const {
    QStringList out;
    out.reserve(static_cast<int>(sanHistory_.size()));
    for (const auto &s : sanHistory_) out.append(QString::fromStdString(s));
    return out;
}

QString Backend::displayComment() const {
    if (isHintThinking_) return "Evaluating tactical & strategic ideas…";
    if (hasCoachingHint_) return hintExplanation_;
    if (isPuzzleMode() && !puzzleHintText_.isEmpty()) return puzzleHintText_;
    return moveCommentText();
}

QString Backend::displayCommentTag() const {
    if (isHintThinking_) return "Coach";
    if (hasCoachingHint_) return QString("Coach · %1").arg(hintSan_);
    if (isPuzzleMode() && !puzzleHintTag_.isEmpty()) return puzzleHintTag_;
    return moveCommentTagText();
}

bool Backend::displayCommentAccent() const {
    return isHintThinking_ || hasCoachingHint_ || isPuzzleMode();
}

QString Backend::moveCommentText() const {
    if (!moveCommentary_ && !isPuzzleMode()) return {};
    if (viewingPreviousComment_ && !previousMoveComment_.isEmpty()) return previousMoveComment_;
    return moveComment_;
}

QString Backend::moveCommentTagText() const {
    if (!moveCommentary_ && !isPuzzleMode()) return {};
    if (viewingPreviousComment_ && !previousMoveComment_.isEmpty()) return previousMoveCommentTag_;
    return moveCommentTag_;
}

QString Backend::topCommentTag() const {
    if (!moveCommentary_ || isPuzzleMode()) return {};
    const auto s = reti::opposite(boardOrientation());
    return (s == reti::Side::White) ? whiteCommentTag_ : blackCommentTag_;
}

QString Backend::topCommentText() const {
    if (!moveCommentary_ || isPuzzleMode()) return {};
    const auto s = reti::opposite(boardOrientation());
    return (s == reti::Side::White) ? whiteComment_ : blackComment_;
}

bool Backend::topCommentRecent() const {
    return moveCommentary_ && !isPuzzleMode() && lastCommentSide_.has_value() &&
           *lastCommentSide_ == reti::opposite(boardOrientation());
}

QString Backend::bottomCommentTag() const {
    if (!moveCommentary_ || isPuzzleMode()) return {};
    const auto s = boardOrientation();
    return (s == reti::Side::White) ? whiteCommentTag_ : blackCommentTag_;
}

QString Backend::bottomCommentText() const {
    if (!moveCommentary_ || isPuzzleMode()) return {};
    const auto s = boardOrientation();
    return (s == reti::Side::White) ? whiteComment_ : blackComment_;
}

bool Backend::bottomCommentRecent() const {
    return moveCommentary_ && !isPuzzleMode() && lastCommentSide_.has_value() &&
           *lastCommentSide_ == boardOrientation();
}

bool Backend::coachHintVisible() const {
    return isHintThinking_ || hasCoachingHint_ || (isPuzzleMode() && !puzzleHintText_.isEmpty());
}

QString Backend::coachHintTag() const {
    if (isHintThinking_) return "Coach";
    if (hasCoachingHint_) return QString("Coach · %1").arg(hintSan_);
    if (isPuzzleMode() && !puzzleHintTag_.isEmpty()) return puzzleHintTag_;
    return {};
}

QString Backend::coachHintText() const {
    if (isHintThinking_) return "Evaluating tactical & strategic ideas…";
    if (hasCoachingHint_) return hintExplanation_;
    if (isPuzzleMode() && !puzzleHintText_.isEmpty()) return puzzleHintText_;
    return {};
}

QString Backend::coachHintSan() const {
    if (hasCoachingHint_ && isHumanTurn() && !isPuzzleMode() && !hintSan_.isEmpty()) return hintSan_;
    return {};
}

bool Backend::canSwipeToPreviousComment() const {
    return !isPuzzleMode() &&
           moveCommentary_ && !previousMoveComment_.isEmpty() && !moveComment_.isEmpty();
}

QVariantMap Backend::ascentRunMap() const {
    if (!ascentRun_.has_value()) return {};
    const auto &r = *ascentRun_;
    QVariantList entries;
    for (const auto &e : r.entries) {
        QString res = (e.result == reti::AscentGameResult::Win)
                          ? "win"
                          : (e.result == reti::AscentGameResult::Draw ? "draw" : "loss");
        entries.append(QVariantMap{
            {"rung", e.rungNumber},
            {"elo", e.opponentElo},
            {"side", e.humanSide == reti::Side::White ? "White" : "Black"},
            {"result", res},
            {"moves", e.moveCount},
            {"accuracy", e.accuracyPercent},
            {"summary", QString::fromStdString(e.summary)},
        });
    }
    return {
        {"id", QString::fromStdString(r.id)},
        {"startElo", r.startElo},
        {"currentRungElo", r.currentRungElo},
        {"nextSide", r.nextHumanSide == reti::Side::White ? "White" : "Black"},
        {"clockPreset", QString::fromStdString(reti::clockPresetId(r.clockPreset))},
        {"wins", r.wins()},
        {"draws", r.draws()},
        {"losses", r.losses()},
        {"highestBotBeaten", r.highestBotBeaten()},
        {"aggregateAccuracy", r.aggregateAccuracyPercent()},
        {"totalMeasuredMoves", r.totalMeasuredMoves()},
        {"isFinished", r.isFinished},
        {"finalRunElo", r.finalRunElo},
        {"finalPlayQualityElo", r.finalPlayQualityElo},
        {"finalAccuracyPercent", r.finalAccuracyPercent},
        {"isNewRecord", r.isNewRecord},
        {"rankLabel", QString::fromStdString(reti::ascentRankLabel(reti::ascentRankForElo(r.isFinished ? r.finalRunElo : r.currentRungElo)))},
        {"rankPiece", pieceKeyName(reti::ascentRankPiece(reti::ascentRankForElo(r.isFinished ? r.finalRunElo : r.currentRungElo)))},
        {"entries", entries},
    };
}

QVariantMap Backend::ascentRecordMap() const {
    const auto &rec = ascentRecord_;
    return {
        {"hasRecord", rec.hasRecord()},
        {"bestRunElo", rec.bestRunElo},
        {"bestPlayElo", rec.bestPlayElo},
        {"bestStreak", rec.bestStreak},
        {"bestAccuracy", rec.bestAccuracy},
        {"highestBotBeaten", rec.highestBotBeaten},
        {"totalRuns", rec.totalRuns},
        {"rankLabel", QString::fromStdString(reti::ascentRankLabel(rec.rank()))},
        {"rankPiece", pieceKeyName(reti::ascentRankPiece(rec.rank()))},
    };
}

QVariantList Backend::puzzleList() const {
    QVariantList out;
    for (const auto &p : reti::PuzzleCatalog::all()) {
        out.append(QVariantMap{
            {"id", QString::fromStdString(p.id)},
            {"title", QString::fromStdString(p.title)},
            {"tier", QString::fromStdString(reti::puzzleTierId(p.tier))},
            {"tierLabel", QString::fromStdString(reti::puzzleTierLabel(p.tier))},
            {"theme", QString::fromStdString(p.theme)},
            {"solved", solvedPuzzleIds_.count(p.id) > 0},
            {"active", activePuzzle_.has_value() && activePuzzle_->id == p.id},
        });
    }
    return out;
}

// -----------------------------------------------------------------------------
// Board Interaction & Keyboard Cursor
// -----------------------------------------------------------------------------

void Backend::tapSquare(int sq) {
    if (!isHumanTurn() || sq < 0 || sq >= 64) return;
    cursorVisible_ = false;

    if (selectedSquare_ != reti::SQ_NONE) {
        std::vector<reti::ChessMove> matching;
        for (const auto &m : legalFromSelected_) {
            if (m.to == sq) matching.push_back(m);
        }
        if (!matching.empty()) {
            attemptMove(selectedSquare_, sq, matching, true);
            return;
        }
        if (sq == selectedSquare_) {
            selectedSquare_ = reti::SQ_NONE;
            legalFromSelected_.clear();
            ++boardRevision_;
            emit boardChanged();
            return;
        }
    }

    auto piece = board_.pieceAt(sq);
    if (!piece.isEmpty() && piece.side == board_.turn) {
        selectedSquare_ = sq;
        legalFromSelected_.clear();
        for (const auto &m : reti::MoveGen::legalMoves(board_)) {
            if (m.from == sq) legalFromSelected_.push_back(m);
        }
        ++boardRevision_;
        emit boardChanged();
    } else if (selectedSquare_ != reti::SQ_NONE) {
        selectedSquare_ = reti::SQ_NONE;
        legalFromSelected_.clear();
        ++boardRevision_;
        emit boardChanged();
    }
}

void Backend::dragMoveAttempt(int fromSq, int toSq) {
    if (!isHumanTurn() || fromSq < 0 || fromSq >= 64 || toSq < 0 || toSq >= 64) return;
    std::vector<reti::ChessMove> matching;
    for (const auto &m : reti::MoveGen::legalMoves(board_)) {
        if (m.from == fromSq && m.to == toSq) matching.push_back(m);
    }
    if (!matching.empty()) {
        bool runCustom = tableAnimations_ && matching.front().isCapture() &&
                         activeTablePalette().captureStyle != reti::CaptureAnimStyle::CalmFade;
        attemptMove(fromSq, toSq, matching, runCustom);
    } else {
        selectedSquare_ = reti::SQ_NONE;
        legalFromSelected_.clear();
        ++boardRevision_;
        emit boardChanged();
    }
}

void Backend::selectPromotion(const QString &pieceType) {
    if (!hasPendingPromotion()) return;
    reti::PieceType pt = pieceTypeFromKey(pieceType);
    int from = pendingPromoFrom_, to = pendingPromoTo_;
    pendingPromoFrom_ = reti::SQ_NONE;
    pendingPromoTo_ = reti::SQ_NONE;
    emit stateChanged();

    for (const auto &m : reti::MoveGen::legalMoves(board_)) {
        if (m.from == from && m.to == to && m.promotion == pt) {
            if (isPuzzleMode()) handlePuzzleHumanMove(m, true);
            else commitMove(m, true);
            return;
        }
    }
}

void Backend::dismissPromotion() {
    if (!hasPendingPromotion()) return;
    pendingPromoFrom_ = reti::SQ_NONE;
    pendingPromoTo_ = reti::SQ_NONE;
    selectedSquare_ = reti::SQ_NONE;
    legalFromSelected_.clear();
    ++boardRevision_;
    emit stateChanged();
    emit boardChanged();
}

void Backend::skipActiveCaptureAnimation() {
    emit animationSkipped();
    if (pacingTimer_.isActive()) {
        pacingTimer_.stop();
        pacingDone_ = true;
        if (engineMoveReady_ && pendingEngineGen_ == engineGen_ && isEngineThinking_) {
            auto move = pendingEngineMove_;
            pendingEngineMove_.reset();
            isEngineThinking_ = false;
            emit stateChanged();
            if (move.has_value()) commitMove(*move, true);
        }
    }
    if (gameEndDelayTimer_.isActive()) {
        gameEndDelayTimer_.stop();
        if (isGameOver() && !isPuzzleMode()) {
            if (pendingGameEndIsAscentCeremony_ && ascentRun_.has_value() && ascentRun_->isFinished) {
                triggerAscentCeremony(*ascentRun_);
            } else {
                triggerGameEndOverlay(pendingGameEndOutcome_);
            }
        }
    }
    if (puzzleReplyTimer_.isActive()) {
        puzzleReplyTimer_.stop();
        QMetaObject::invokeMethod(&puzzleReplyTimer_, "timeout", Qt::QueuedConnection);
    }
}

void Backend::moveCursor(int dCol, int dRow) {
    if (cursorSquare_ < 0 || cursorSquare_ >= 64) cursorSquare_ = reti::SQ_E2;
    const bool whiteBottom = (boardOrientation() == reti::Side::White);
    int f = reti::fileOf(cursorSquare_);
    int r = reti::rankOf(cursorSquare_);
    int col = whiteBottom ? f : (7 - f);
    int row = whiteBottom ? (7 - r) : r;
    col = std::clamp(col + dCol, 0, 7);
    row = std::clamp(row + dRow, 0, 7);
    int nf = whiteBottom ? col : (7 - col);
    int nr = whiteBottom ? (7 - row) : row;
    cursorSquare_ = reti::sqOf(nf, nr);
    cursorVisible_ = true;
    ++boardRevision_;
    emit boardChanged();
}

void Backend::cycleBoardCursor(int delta) {
    if (!isHumanTurn() || hasPendingPromotion() || delta == 0) return;
    const bool whiteBottom = (boardOrientation() == reti::Side::White);
    auto visualKey = [&](int sq) -> int {
        const int f = reti::fileOf(sq);
        const int r = reti::rankOf(sq);
        const int col = whiteBottom ? f : (7 - f);
        const int row = whiteBottom ? (7 - r) : r;
        return row * 8 + col;
    };

    std::vector<int> stops;
    if (selectedSquare_ != reti::SQ_NONE && !legalFromSelected_.empty()) {
        for (const auto &m : legalFromSelected_) {
            if (std::find(stops.begin(), stops.end(), m.to) == stops.end()) stops.push_back(m.to);
        }
    } else {
        for (const auto &m : reti::MoveGen::legalMoves(board_)) {
            if (std::find(stops.begin(), stops.end(), m.from) == stops.end()) stops.push_back(m.from);
        }
    }
    if (stops.empty()) return;

    std::sort(stops.begin(), stops.end(), [&](int a, int b) {
        return visualKey(a) < visualKey(b);
    });

    int idx = -1;
    if (cursorVisible_) {
        for (size_t i = 0; i < stops.size(); ++i) {
            if (stops[i] == cursorSquare_) { idx = static_cast<int>(i); break; }
        }
    }
    const int n = static_cast<int>(stops.size());
    int nextIdx = 0;
    if (idx < 0) {
        nextIdx = (delta > 0) ? 0 : (n - 1);
    } else {
        nextIdx = (idx + (delta > 0 ? 1 : -1) + n) % n;
    }
    cursorSquare_ = stops[nextIdx];
    cursorVisible_ = true;
    ++boardRevision_;
    emit boardChanged();
}

QVariantMap Backend::previewAlgebraicInput(const QString &text) {
    if (!isHumanTurn() || hasPendingPromotion()) {
        clearAlgebraicPreview();
        return {{"exact", false}, {"topSan", ""}, {"matches", QStringList{}}};
    }
    const auto res = reti::MoveGen::matchAlgebraic(board_, text.toStdString());
    QStringList matches;
    for (const auto &c : res.candidates) matches.append(QString::fromStdString(c.san));

    int nextFrom = reti::SQ_NONE;
    int nextTo = reti::SQ_NONE;
    QString topSan;
    if (res.exact.has_value()) {
        nextFrom = res.exact->move.from;
        nextTo = res.exact->move.to;
        topSan = QString::fromStdString(res.exact->san);
    } else if (!res.candidates.empty()) {
        nextFrom = res.candidates.front().move.from;
        nextTo = res.candidates.front().move.to;
        topSan = QString::fromStdString(res.candidates.front().san);
    }

    if (algPreviewFrom_ != nextFrom || algPreviewTo_ != nextTo) {
        algPreviewFrom_ = nextFrom;
        algPreviewTo_ = nextTo;
        ++boardRevision_;
        emit boardChanged();
    }
    return {
        {"exact", res.exact.has_value() || res.candidates.size() == 1},
        {"topSan", topSan},
        {"matches", matches},
    };
}

bool Backend::submitAlgebraicMove(const QString &text) {
    if (!isHumanTurn() || hasPendingPromotion()) return false;
    const auto res = reti::MoveGen::matchAlgebraic(board_, text.toStdString());
    std::optional<reti::ChessMove> chosen;
    if (res.exact.has_value()) chosen = res.exact->move;
    else if (res.candidates.size() == 1) chosen = res.candidates.front().move;
    if (!chosen.has_value()) return false;

    algPreviewFrom_ = reti::SQ_NONE;
    algPreviewTo_ = reti::SQ_NONE;
    if (isPuzzleMode()) handlePuzzleHumanMove(*chosen, true);
    else commitMove(*chosen, true);
    return true;
}

void Backend::clearAlgebraicPreview() {
    if (algPreviewFrom_ != reti::SQ_NONE || algPreviewTo_ != reti::SQ_NONE) {
        algPreviewFrom_ = reti::SQ_NONE;
        algPreviewTo_ = reti::SQ_NONE;
        ++boardRevision_;
        emit boardChanged();
    }
}

void Backend::activateCursor() {
    if (!cursorVisible_) {
        cursorVisible_ = true;
        ++boardRevision_;
        emit boardChanged();
        return;
    }
    tapSquare(cursorSquare_);
    cursorVisible_ = true;
    ++boardRevision_;
    emit boardChanged();
}

void Backend::clearSelection() {
    bool changed = false;
    if (hasPendingPromotion()) { dismissPromotion(); return; }
    if (selectedSquare_ != reti::SQ_NONE) {
        selectedSquare_ = reti::SQ_NONE;
        legalFromSelected_.clear();
        changed = true;
    }
    if (cursorVisible_) {
        cursorVisible_ = false;
        changed = true;
    }
    if (changed) {
        ++boardRevision_;
        emit boardChanged();
    }
}

void Backend::attemptMove(int from, int to, const std::vector<reti::ChessMove> &matching, bool animateGlide) {
    if (matching.size() > 1) {
        bool anyPromo = false;
        for (const auto &m : matching) if (m.promotion != reti::PieceType::None) anyPromo = true;
        if (anyPromo) {
            pendingPromoFrom_ = from;
            pendingPromoTo_ = to;
            selectedSquare_ = reti::SQ_NONE;
            legalFromSelected_.clear();
            ++boardRevision_;
            emit stateChanged();
            emit boardChanged();
            return;
        }
    }
    if (isPuzzleMode()) handlePuzzleHumanMove(matching.front(), animateGlide);
    else commitMove(matching.front(), animateGlide);
}

// -----------------------------------------------------------------------------
// Move Commit, Commentary, AI & Ascent
// -----------------------------------------------------------------------------

void Backend::commitMove(const reti::ChessMove &move, bool animateGlide) {
    if (isGameOver()) return;
    ++hintGen_;
    isHintThinking_ = false;

    const reti::BoardState before = board_;
    const reti::Piece movedPiece = before.pieceAt(move.from);
    if (movedPiece.isEmpty()) return;

    // Queue Ascent move quality evaluation off the GUI thread
    if (isAscentGame() && before.turn == humanSide_) {
        const int evalGen = ascentEvalGeneration_;
        auto life = life_;
        std::thread([this, life, before, move, evalGen]() {
            reti::NativeChessEngine probe;
            int cpLoss = probe.evaluateMoveCentipawnLoss(before, move);
            std::lock_guard<std::mutex> lock(life->mu);
            if (!life->alive) return;
            QMetaObject::invokeMethod(this, [this, cpLoss, evalGen]() {
                if (evalGen == ascentEvalGeneration_ && isAscentGame()) {
                    currentAscentCpLosses_.push_back(cpLoss);
                }
            }, Qt::QueuedConnection);
        }).detach();
    }

    reti::Piece capturedPiece{};
    if (move.isEnPassant) capturedPiece = {reti::opposite(before.turn), reti::PieceType::Pawn};
    else if (move.captured != reti::PieceType::None) capturedPiece = {reti::opposite(before.turn), move.captured};

    const auto allLegalBefore = reti::MoveGen::legalMoves(before);
    const std::string san = reti::MoveGen::toSan(before, move, &allLegalBefore);
    const std::string uci = move.uci();
    const reti::BoardState after = reti::MoveGen::applyMove(before, move);

    if (isTimed() && !uciHistory_.empty()) {
        int64_t inc = reti::clockIncrementMs(clockPreset_);
        if (before.turn == reti::Side::White) whiteTimeMs_ += inc;
        else blackTimeMs_ += inc;
    }

    history_.push_back({after, move, uci, san, whiteTimeMs_, blackTimeMs_});
    uciHistory_.push_back(uci);
    sanHistory_.push_back(san);

    int repCount = 0;
    for (const auto &h : history_) if (h.board.zobristHash == after.zobristHash) ++repCount;
    const auto legalAfter = reti::MoveGen::legalMoves(after);
    const reti::GameOutcome nextOutcome = reti::GameRules::evaluateOutcome(after, repCount, &legalAfter);
    const bool inCheck = reti::MoveGen::isInCheck(after, after.turn);

    if (!studyLabel_.isEmpty()) {
        openingWhisper_ = studyLabel_;
    } else if (auto om = reti::OpeningBook::identify(uciHistory_, initialFen_); om.has_value()) {
        openingWhisper_ = QString::fromStdString(om->name);
    }

    const auto pal = activeTablePalette();
    const reti::CaptureAnimStyle capStyle = (tableAnimations_ && !capturedPiece.isEmpty())
                                                ? pal.captureStyle
                                                : reti::CaptureAnimStyle::CalmFade;

    // Trigger acoustics
    if (!capturedPiece.isEmpty()) {
        if (tableAnimations_) sound_->playCapture(pal.soundProfile, soundEnabled_, movedPiece.type);
        else sound_->playMove(pal.soundProfile, soundEnabled_);
    } else if (!reti::isGameOver(nextOutcome) && inCheck) {
        sound_->playCheck(soundEnabled_);
    } else if (move.isCastle()) {
        sound_->playCastle(soundEnabled_);
    } else {
        sound_->playMove(pal.soundProfile, soundEnabled_);
    }

    // Post-hint AI commentary focus: when the human follows a requested Coaching Hint,
    // skip generating redundant commentary for that hinted move and show the AI reply directly.
    const bool isHumanVsAi = (mode_ == reti::GameMode::VsComputer && before.turn == humanSide_);
    const bool isAiVsHuman = (mode_ == reti::GameMode::VsComputer && before.turn != humanSide_);
    const int plyBefore = static_cast<int>(uciHistory_.size()) - 1;
    const bool followedHint = isHumanVsAi &&
                              requestedHintPly_ == plyBefore &&
                              move.from == hintFrom_ && move.to == hintTo_ &&
                              QString::fromStdString(san) == hintSan_;
    requestedHintPly_ = -1;
    const bool stayOnHumanMove = isAiVsHuman && !reti::isGameOver(nextOutcome) && !lastHumanFollowedHint_;
    lastHumanFollowedHint_ = isHumanVsAi ? followedHint : false;

    const QString moveTag = buildCommentTag(before.turn, san);

    board_ = after;
    outcome_ = nextOutcome;
    selectedSquare_ = reti::SQ_NONE;
    legalFromSelected_.clear();
    lastMove_ = move;
    lastAnim_ = MoveAnimSnapshot{
        ++animCounter_, move.from, move.to, movedPiece, capturedPiece,
        move.isCastleKingSide, move.isCastleQueenSide, move.isEnPassant,
        move.promotion, animateGlide, capStyle,
    };
    hasCoachingHint_ = false;
    hintFrom_ = reti::SQ_NONE;
    hintTo_ = reti::SQ_NONE;
    material_ = reti::GameRules::materialBalance(after, initialBoard_);
    if (reti::isGameOver(nextOutcome)) {
        moveComment_.clear();
        moveCommentTag_.clear();
        viewingPreviousComment_ = false;
    } else if (followedHint) {
        viewingPreviousComment_ = false;
        if (before.turn == reti::Side::White) {
            whiteCommentTag_ = moveTag;
            whiteComment_ = "Followed Coach's suggested move.";
        } else {
            blackCommentTag_ = moveTag;
            blackComment_ = "Followed Coach's suggested move.";
        }
        lastCommentSide_ = before.turn;
    }

    ++boardRevision_;
    emit boardChanged();
    emit stateChanged();
    emit commentaryChanged();
    emit clockChanged();
    saveState();

    if (!followedHint || reti::isGameOver(nextOutcome)) {
        scheduleCommentary(before, move, after, san, moveTag, uciHistory_, initialFen_, nextOutcome, studyLabel_, stayOnHumanMove);
    }

    if (reti::isGameOver(nextOutcome)) {
        int64_t endDelay = tableAnimations_
                               ? capturePaceMs(capStyle, pal.slideDurationMs, true)
                               : 160;
        recordGameOutcome(nextOutcome, endDelay);
    } else {
        maybeTriggerEngineMove(capStyle);
    }
}

QString Backend::buildCommentTag(reti::Side mover, const std::string &san) const {
    QString actor;
    if (mode_ == reti::GameMode::VsComputer) {
        if (mover == humanSide_) actor = "Your move";
        else if (activeAscentRungElo_ > 0) actor = QString("Bot %1").arg(activeAscentRungElo_);
        else if (!studyLabel_.isEmpty() || !useMaia3_ || !maia3Available()) actor = "Reti";
        else actor = "Maia-3";
    } else {
        actor = (mover == reti::Side::White) ? "White" : "Black";
    }
    return QString("%1 · %2").arg(actor, QString::fromStdString(san));
}

void Backend::scheduleCommentary(const reti::BoardState &before, const reti::ChessMove &move,
                                 const reti::BoardState &after, const std::string &san,
                                 const QString &moveTag, const std::vector<std::string> &ucis,
                                 const std::string &initialFen, reti::GameOutcome outcome,
                                 const QString &studyLabel, bool stayOnHumanMove) {
    if (!moveCommentary_) return;
    const int gen = ++commentaryGen_;
    const size_t expectedPly = ucis.size();

    bool havePrevNode = history_.size() >= 3;
    reti::BoardState prevBefore{}, prevAfter{};
    reti::ChessMove prevMove{};
    std::string prevSan;
    QString prevTag;
    bool needPrevBackfill = false;
    std::vector<std::string> prevUcis;

    if (havePrevNode) {
        prevBefore = history_[history_.size() - 3].board;
        prevAfter = history_[history_.size() - 2].board;
        if (history_[history_.size() - 2].move.has_value()) {
            prevMove = *history_[history_.size() - 2].move;
            prevSan = history_[history_.size() - 2].san;
            prevTag = buildCommentTag(prevBefore.turn, prevSan);
            bool reusable = (!moveComment_.isEmpty() && moveCommentTag_ == prevTag) ||
                            (!previousMoveComment_.isEmpty() && previousMoveCommentTag_ == prevTag);
            if (!reusable) {
                needPrevBackfill = true;
                prevUcis = ucis;
                if (!prevUcis.empty()) prevUcis.pop_back();
            }
        }
    }

    std::string studyStd = studyLabel.toStdString();
    auto life = life_;
    std::thread([this, life, gen, expectedPly, before, move, after, san, moveTag, ucis, initialFen,
                 outcome, studyStd, stayOnHumanMove, prevTag, needPrevBackfill,
                 prevBefore, prevMove, prevAfter, prevSan, prevUcis]() {
        std::string curText = reti::MoveCommentator::commentOnMove(
            before, move, after, san, ucis, initialFen, outcome, studyStd);
        std::string backfilled;
        if (needPrevBackfill) {
            backfilled = reti::MoveCommentator::commentOnMove(
                prevBefore, prevMove, prevAfter, prevSan, prevUcis, initialFen,
                reti::GameOutcome::InProgress, studyStd);
        }
        QString qCur = QString::fromStdString(curText);
        QString qBack = QString::fromStdString(backfilled);

        std::lock_guard<std::mutex> lock(life->mu);
        if (!life->alive) return;
        const reti::Side curSide = before.turn;
        const reti::Side prevSide = prevBefore.turn;
        QMetaObject::invokeMethod(this, [this, gen, expectedPly, qCur, moveTag, curSide, prevTag, prevSide, qBack, stayOnHumanMove]() {
            if (gen != commentaryGen_ || uciHistory_.size() != expectedPly || isPuzzleMode()) return;
            QString promotedPrev;
            QString promotedTag;
            if (!prevTag.isEmpty()) {
                if (!moveComment_.isEmpty() && moveCommentTag_ == prevTag) promotedPrev = moveComment_;
                else if (!previousMoveComment_.isEmpty() && previousMoveCommentTag_ == prevTag) promotedPrev = previousMoveComment_;
                else if (!qBack.isEmpty()) promotedPrev = qBack;
                if (!promotedPrev.isEmpty()) promotedTag = prevTag;
            }
            moveComment_ = qCur;
            moveCommentTag_ = moveTag;
            previousMoveComment_ = promotedPrev;
            previousMoveCommentTag_ = promotedTag;
            viewingPreviousComment_ = stayOnHumanMove && !promotedPrev.isEmpty();

            if (!qCur.isEmpty()) {
                if (curSide == reti::Side::White) {
                    whiteComment_ = qCur;
                    whiteCommentTag_ = moveTag;
                } else {
                    blackComment_ = qCur;
                    blackCommentTag_ = moveTag;
                }
                lastCommentSide_ = curSide;
            }
            if (!promotedPrev.isEmpty() && prevSide != curSide) {
                if (prevSide == reti::Side::White && whiteComment_.isEmpty()) {
                    whiteComment_ = promotedPrev;
                    whiteCommentTag_ = promotedTag;
                } else if (prevSide == reti::Side::Black && blackComment_.isEmpty()) {
                    blackComment_ = promotedPrev;
                    blackCommentTag_ = promotedTag;
                }
            }
            emit commentaryChanged();
        }, Qt::QueuedConnection);
    }).detach();
}

void Backend::recomputeCurrentCommentary() {
    if (!moveCommentary_ || isPuzzleMode()) return;
    if (outcome_ == reti::GameOutcome::WhiteWinsResignation || outcome_ == reti::GameOutcome::BlackWinsResignation) {
        moveComment_ = (outcome_ == reti::GameOutcome::WhiteWinsResignation)
                           ? "Black tips the king and concedes the board."
                           : "White tips the king and concedes the board.";
        moveCommentTag_.clear();
        viewingPreviousComment_ = false;
        emit commentaryChanged();
        return;
    }
    if (history_.size() < 2) {
        auto init = reti::MoveCommentator::initialComment(initialFen_, studyLabel_.toStdString());
        moveComment_ = init.has_value() ? QString::fromStdString(*init) : QString();
        moveCommentTag_.clear();
        previousMoveComment_.clear();
        previousMoveCommentTag_.clear();
        viewingPreviousComment_ = false;
        emit commentaryChanged();
        return;
    }
    const auto &prev = history_[history_.size() - 2];
    const auto &top = history_.back();
    if (!top.move.has_value()) return;
    scheduleCommentary(prev.board, *top.move, top.board, top.san,
                       buildCommentTag(prev.board.turn, top.san),
                       uciHistory_, initialFen_, outcome_, studyLabel_, false);
}

void Backend::maybeTriggerEngineMove(reti::CaptureAnimStyle afterCaptureStyle) {
    if (isPuzzleMode() || mode_ != reti::GameMode::VsComputer || isGameOver() || board_.turn == humanSide_) {
        return;
    }

    if (engineCancel_) engineCancel_->store(true, std::memory_order_relaxed);
    engineCancel_ = std::make_shared<std::atomic<bool>>(false);
    const auto cancelToken = engineCancel_;
    const int gen = ++engineGen_;

    isEngineThinking_ = true;
    engineMoveReady_ = false;
    pacingDone_ = false;
    pendingEngineMove_.reset();
    pendingEngineGen_ = gen;
    emit stateChanged();

    const int64_t paceMs = capturePaceMs(afterCaptureStyle, activeTablePalette().slideDurationMs, tableAnimations_);
    pacingTimer_.start(static_cast<int>(paceMs));

    const reti::BoardState snapBoard = board_;
    const auto snapUcis = uciHistory_;
    const auto snapFen = initialFen_;
    const auto snapDiff = difficulty_;
    const int snapAscentElo = activeAscentRungElo_;
    const bool wantMaia = useMaia3_ && studyLabel_.isEmpty() && maia3Available();
    std::vector<uint64_t> hashes;
    hashes.reserve(history_.size());
    for (const auto &h : history_) hashes.push_back(h.board.zobristHash);

    auto life = life_;
    auto maia = maia3_;
    std::thread([this, life, maia, gen, cancelToken, snapBoard, snapUcis, snapFen, snapDiff, snapAscentElo, wantMaia, hashes]() {
        std::optional<reti::ChessMove> chosen;
        if (wantMaia && maia) {
            int elo = (snapAscentElo > 0) ? snapAscentElo : reti::difficultyTargetElo(snapDiff);
            chosen = maia->chooseMove(snapBoard, elo);
        }
        if (!chosen.has_value() && !cancelToken->load(std::memory_order_relaxed)) {
            reti::NativeChessEngine eng;
            chosen = eng.chooseMove(snapBoard, snapUcis, snapFen, snapDiff, hashes, snapAscentElo, cancelToken.get());
        }
        std::lock_guard<std::mutex> lock(life->mu);
        if (!life->alive) return;
        QMetaObject::invokeMethod(this, [this, gen, cancelToken, chosen]() {
            if (gen != engineGen_ || cancelToken->load(std::memory_order_relaxed)) return;
            pendingEngineMove_ = chosen;
            engineMoveReady_ = true;
            if (pacingDone_) {
                pacingTimer_.stop();
                isEngineThinking_ = false;
                emit stateChanged();
                if (chosen.has_value()) commitMove(*chosen, true);
            }
        }, Qt::QueuedConnection);
    }).detach();
}

void Backend::recordGameOutcome(reti::GameOutcome outcome, int64_t endDelayMs) {
    pendingGameEndOutcome_ = outcome;
    pendingGameEndIsAscentCeremony_ = false;

    if (isAscentGame() && ascentRun_.has_value() && !ascentRun_->isFinished) {
        int moveCount = static_cast<int>((uciHistory_.size() + 1) / 2);
        auto [updatedRun, updatedRec] = reti::AscentEngine::recordRungOutcome(
            *ascentRun_, outcome, humanSide_, moveCount, currentAscentCpLosses_, ascentRecord_);
        ascentRun_ = updatedRun;
        ascentRecord_ = updatedRec;
        emit ascentChanged();
        saveState();

        if (updatedRun.isFinished) {
            if (tableAnimations_) {
                pendingGameEndIsAscentCeremony_ = true;
                gameEndDelayTimer_.start(static_cast<int>(std::max<int64_t>(0, endDelayMs)));
            } else {
                sound_->playGameOver(false, soundEnabled_, activeTablePalette().soundProfile, true, false);
            }
            return;
        }
    }

    if (endDelayMs <= 0) {
        triggerGameEndOverlay(outcome);
    } else {
        gameEndDelayTimer_.start(static_cast<int>(endDelayMs));
    }
}

void Backend::triggerGameEndOverlay(reti::GameOutcome outcome) {
    if (!reti::isGameOver(outcome) || ascentCeremonyVisible_ || isPuzzleMode()) return;
    bool isDraw = (outcome == reti::GameOutcome::DrawStalemate ||
                   outcome == reti::GameOutcome::DrawRepetition ||
                   outcome == reti::GameOutcome::DrawFiftyMove ||
                   outcome == reti::GameOutcome::DrawInsufficientMaterial);
    bool whiteWon = (outcome == reti::GameOutcome::WhiteWinsCheckmate ||
                     outcome == reti::GameOutcome::WhiteWinsTime ||
                     outcome == reti::GameOutcome::WhiteWinsResignation);
    bool isDefeat = !isDraw && mode_ == reti::GameMode::VsComputer &&
                    ((whiteWon && humanSide_ == reti::Side::Black) || (!whiteWon && humanSide_ == reti::Side::White));
    bool cm = reti::isCheckmate(outcome);
    const auto pal = activeTablePalette();
    sound_->playGameOver(isDraw, soundEnabled_, pal.soundProfile, isDefeat, cm);

    if (!tableAnimations_) return;
    gameEndOverlayData_ = {
        {"kind", isDraw ? "draw" : (isDefeat ? "defeat" : "victory")},
        {"tableKey", activeTable()},
        {"title", QString::fromStdString(reti::outcomeTitle(outcome))},
        {"subtitle", QString::fromStdString(reti::outcomeSubtitle(outcome))},
        {"isCheckmate", cm},
        {"winnerIsWhite", whiteWon},
        {"nonce", ++gameEndNonce_},
    };
    gameEndOverlayVisible_ = true;
    emit overlayChanged();
}

void Backend::triggerAscentCeremony(const reti::AscentRunState &r) {
    if (!r.isFinished) return;
    QString tier = (r.isNewRecord || r.highestBotBeaten() >= reti::AscentEngine::MAX_RUNG_ELO)
                       ? "new_record"
                       : ((r.wins() == 0 && r.draws() == 0) ? "early_fall" : "milestone");
    bool isFirst = (tier == "new_record");
    bool isLast = (tier == "early_fall");
    const auto pal = activeTablePalette();
    sound_->playCeremony(pal.soundProfile, isFirst, isLast, soundEnabled_);

    QString summary = (r.wins() == 0 && r.draws() == 0)
                          ? QString("Fell at %1").arg(r.startElo)
                          : (r.draws() > 0
                                 ? QString("%1W · %2D · Peak %3").arg(r.wins()).arg(r.draws()).arg(std::max(r.highestBotBeaten(), r.startElo))
                                 : QString("%1W · Peak %2").arg(r.wins()).arg(r.highestBotBeaten()));
    QString headline = (tier == "new_record")
                           ? QString("New Record · %1 Elo").arg(r.finalRunElo)
                           : (tier == "early_fall"
                                  ? earlyFallTitleForTable(activeTable_)
                                  : QString("Ascent · %1 Elo").arg(r.finalRunElo));
    auto rank = reti::ascentRankForElo(r.finalRunElo);
    ascentCeremonyData_ = {
        {"tier", tier},
        {"tableKey", activeTable()},
        {"tableDisplayName", pal.displayName},
        {"headline", headline},
        {"flavorLine", ceremonyFlavorForTable(activeTable_, tier)},
        {"runElo", r.finalRunElo},
        {"playQualityElo", r.finalPlayQualityElo},
        {"accuracyPercent", r.finalAccuracyPercent},
        {"rankLabel", QString::fromStdString(reti::ascentRankLabel(rank))},
        {"rankPiece", pieceKeyName(reti::ascentRankPiece(rank))},
        {"summary", summary},
        {"isNewRecord", r.isNewRecord},
        {"nonce", ++ceremonyNonce_},
    };
    gameEndOverlayVisible_ = false;
    ascentCeremonyVisible_ = true;
    emit overlayChanged();
}

// -----------------------------------------------------------------------------
// Game Lifecycle, Undo, Resign, Ascent & Puzzles
// -----------------------------------------------------------------------------

void Backend::clearTransientTurnSignals() {
    requestedHintPly_ = -1;
    lastHumanFollowedHint_ = false;
}

void Backend::cancelAsyncWorkers() {
    if (engineCancel_) engineCancel_->store(true, std::memory_order_relaxed);
    ++engineGen_;
    ++commentaryGen_;
    ++hintGen_;
    pacingTimer_.stop();
    gameEndDelayTimer_.stop();
    puzzleReplyTimer_.stop();
    pendingEngineMove_.reset();
    isEngineThinking_ = false;
    isHintThinking_ = false;
    clearTransientTurnSignals();
}

void Backend::startNewGame(const QString &modeId, const QString &sidePref,
                           const QString &difficultyId, const QString &clockId) {
    auto m = reti::gameModeFromId(modeId.toStdString());
    auto d = reti::difficultyFromId(difficultyId.toStdString());
    auto c = reti::clockPresetFromId(clockId.toStdString());
    lastSidePref_ = sidePref;
    reti::Side human = reti::Side::White;
    if (m == reti::GameMode::VsComputer) {
        if (sidePref == "black") human = reti::Side::Black;
        else if (sidePref == "random") human = (QRandomGenerator::global()->bounded(2) == 0) ? reti::Side::White : reti::Side::Black;
    }
    startNewGameInternal(m, human, d, c, reti::BoardState::INITIAL_FEN, {}, true, 0);
}

void Backend::startNewGameInternal(reti::GameMode mode, reti::Side humanSide, reti::Difficulty diff,
                                   reti::ClockPreset clock, const std::string &initialFen,
                                   const QString &studyLabel, bool persist, int ascentRungElo) {
    cancelAsyncWorkers();
    ++ascentEvalGeneration_;
    currentAscentCpLosses_.clear();
    activePuzzle_.reset();
    puzzleStepIndex_ = 0;
    puzzleSolved_ = false;
    puzzleHintSquare_ = reti::SQ_NONE;
    puzzleHintText_.clear();
    puzzleHintTag_.clear();
    algPreviewFrom_ = reti::SQ_NONE;
    algPreviewTo_ = reti::SQ_NONE;

    auto parsed = reti::BoardState::fromFen(initialFen).value_or(reti::BoardState::initial());
    initialFen_ = initialFen;
    initialBoard_ = parsed;
    board_ = parsed;
    mode_ = mode;
    humanSide_ = humanSide;
    difficulty_ = diff;
    clockPreset_ = clock;
    whiteTimeMs_ = reti::clockInitialMs(clock);
    blackTimeMs_ = reti::clockInitialMs(clock);
    lastLowTickSec_ = -1;
    outcome_ = reti::GameOutcome::InProgress;
    selectedSquare_ = reti::SQ_NONE;
    legalFromSelected_.clear();
    lastMove_.reset();
    lastAnim_ = MoveAnimSnapshot{};
    pendingPromoFrom_ = reti::SQ_NONE;
    pendingPromoTo_ = reti::SQ_NONE;
    uciHistory_.clear();
    sanHistory_.clear();
    studyLabel_ = studyLabel;
    openingWhisper_ = studyLabel;
    activeAscentRungElo_ = ascentRungElo;
    manualFlip_ = false;
    gameEndOverlayVisible_ = false;
    ascentCeremonyVisible_ = false;
    hasCoachingHint_ = false;
    hintFrom_ = reti::SQ_NONE;
    hintTo_ = reti::SQ_NONE;
    material_ = reti::GameRules::materialBalance(board_, initialBoard_);

    history_.clear();
    history_.push_back({board_, std::nullopt, "", "", whiteTimeMs_, blackTimeMs_});

    auto initNote = reti::MoveCommentator::initialComment(initialFen_, studyLabel_.toStdString());
    moveComment_ = initNote.has_value() ? QString::fromStdString(*initNote) : QString();
    moveCommentTag_.clear();
    previousMoveComment_.clear();
    previousMoveCommentTag_.clear();
    whiteComment_.clear();
    whiteCommentTag_.clear();
    blackComment_.clear();
    blackCommentTag_.clear();
    lastCommentSide_.reset();
    if (!moveComment_.isEmpty()) {
        if (board_.turn == reti::Side::White) whiteComment_ = moveComment_;
        else blackComment_ = moveComment_;
    }
    viewingPreviousComment_ = false;

    ++boardRevision_;
    emit boardChanged();
    emit stateChanged();
    emit commentaryChanged();
    emit clockChanged();
    emit ascentChanged();
    emit overlayChanged();

    if (persist) saveState();
    maybeTriggerEngineMove(reti::CaptureAnimStyle::CalmFade);
}

void Backend::rematchSwapColors() {
    QString nextSide = (mode_ == reti::GameMode::VsComputer)
                           ? (humanSide_ == reti::Side::White ? "black" : "white")
                           : "white";
    startNewGameInternal(mode_, nextSide == "black" ? reti::Side::Black : reti::Side::White,
                         difficulty_, clockPreset_,
                         studyLabel_.isEmpty() ? reti::BoardState::INITIAL_FEN : initialFen_,
                         studyLabel_, true, 0);
}

void Backend::quickRestartLastMode() {
    if (isPuzzleMode()) {
        if (puzzleSolved_) startNextPuzzle();
        else retryCurrentPuzzle();
        return;
    }
    if (!studyLabel_.isEmpty()) { startReti1921Study(); return; }
    if (isAscentGame()) {
        if (ascentRun_.has_value() && ascentRun_->isFinished) replayAscentSameSetup();
        else if (isGameOver()) launchNextAscentRung();
        return;
    }
    startNewGame(mode(), lastSidePref_, difficulty(), clockPreset());
}

void Backend::startReti1921Study() {
    startNewGameInternal(reti::GameMode::VsComputer, reti::Side::White, reti::Difficulty::Master,
                         reti::ClockPreset::Untimed, reti::BoardState::RETI_1921_STUDY_FEN,
                         "1921 Réti Study · White to move and draw", true, 0);
}

void Backend::undoMove() {
    if (!canUndo() || history_.size() <= 1) return;
    cancelAsyncWorkers();

    int target = static_cast<int>(history_.size()) - 1;
    if (target > 0 && history_[target].board.turn == humanSide_) target -= 2;
    else if (target > 0) target -= 1;
    target = std::max(0, target);

    if (humanSide_ == reti::Side::Black && target == 0) {
        startNewGameInternal(mode_, reti::Side::Black, difficulty_, clockPreset_, initialFen_, studyLabel_, true, 0);
        return;
    }

    while (static_cast<int>(history_.size()) - 1 > target) history_.pop_back();
    const auto &top = history_.back();
    board_ = top.board;
    whiteTimeMs_ = top.whiteTimeMs;
    blackTimeMs_ = top.blackTimeMs;
    outcome_ = reti::GameOutcome::InProgress;
    selectedSquare_ = reti::SQ_NONE;
    legalFromSelected_.clear();
    lastMove_ = top.move;
    lastAnim_ = MoveAnimSnapshot{};
    hasCoachingHint_ = false;
    hintFrom_ = reti::SQ_NONE;
    hintTo_ = reti::SQ_NONE;
    gameEndOverlayVisible_ = false;

    uciHistory_.clear();
    sanHistory_.clear();
    for (size_t i = 1; i < history_.size(); ++i) {
        uciHistory_.push_back(history_[i].uci);
        sanHistory_.push_back(history_[i].san);
    }
    if (!studyLabel_.isEmpty()) openingWhisper_ = studyLabel_;
    else if (auto om = reti::OpeningBook::identify(uciHistory_, initialFen_); om.has_value())
        openingWhisper_ = QString::fromStdString(om->name);
    else openingWhisper_.clear();

    material_ = reti::GameRules::materialBalance(board_, initialBoard_);
    moveComment_.clear();
    moveCommentTag_.clear();
    previousMoveComment_.clear();
    previousMoveCommentTag_.clear();
    whiteComment_.clear();
    whiteCommentTag_.clear();
    blackComment_.clear();
    blackCommentTag_.clear();
    lastCommentSide_.reset();
    viewingPreviousComment_ = false;

    ++boardRevision_;
    emit boardChanged();
    emit stateChanged();
    emit commentaryChanged();
    emit clockChanged();
    emit overlayChanged();
    recomputeCurrentCommentary();
    saveState();
}

void Backend::resignCurrentGame() {
    if (!canResign()) return;
    cancelAsyncWorkers();

    reti::Side resigning = (mode_ == reti::GameMode::VsComputer) ? humanSide_ : board_.turn;
    outcome_ = (resigning == reti::Side::White) ? reti::GameOutcome::BlackWinsResignation
                                                : reti::GameOutcome::WhiteWinsResignation;
    selectedSquare_ = reti::SQ_NONE;
    legalFromSelected_.clear();
    hasCoachingHint_ = false;
    hintFrom_ = reti::SQ_NONE;
    hintTo_ = reti::SQ_NONE;

    if (moveCommentary_) {
        moveComment_ = (resigning == reti::Side::White)
                           ? "White tips the king and concedes the board."
                           : "Black tips the king and concedes the board.";
        moveCommentTag_.clear();
        viewingPreviousComment_ = false;
    }

    ++boardRevision_;
    emit boardChanged();
    emit stateChanged();
    emit commentaryChanged();
    saveState();
    recordGameOutcome(outcome_, 0);
}

void Backend::toggleFlipBoard() {
    manualFlip_ = !manualFlip_;
    ++boardRevision_;
    emit stateChanged();
    emit boardChanged();
    emit commentaryChanged();
}

void Backend::startAscent(int startElo, const QString &clockId) {
    cancelAsyncWorkers();
    auto clock = reti::clockPresetFromId(clockId.toStdString());
    std::string runId = "asc_" + std::to_string(QRandomGenerator::global()->generate64());
    ascentRun_ = reti::AscentEngine::createRun(runId, startElo, clock);
    emit ascentChanged();
    startNewGameInternal(reti::GameMode::VsComputer, ascentRun_->nextHumanSide,
                         reti::AscentEngine::closestDifficulty(ascentRun_->currentRungElo),
                         clock, reti::BoardState::INITIAL_FEN, {}, true, ascentRun_->currentRungElo);
}

void Backend::launchNextAscentRung() {
    if (!ascentRun_.has_value() || ascentRun_->isFinished) return;
    startNewGameInternal(reti::GameMode::VsComputer, ascentRun_->nextHumanSide,
                         reti::AscentEngine::closestDifficulty(ascentRun_->currentRungElo),
                         ascentRun_->clockPreset, reti::BoardState::INITIAL_FEN, {}, true, ascentRun_->currentRungElo);
}

void Backend::replayAscentSameSetup() {
    int start = ascentRun_.has_value() ? ascentRun_->startElo : reti::AscentEngine::BASE_START_ELO;
    QString clk = ascentRun_.has_value()
                      ? QString::fromStdString(reti::clockPresetId(ascentRun_->clockPreset))
                      : "untimed";
    startAscent(start, clk);
}

void Backend::endAscentRun() {
    ascentRun_.reset();
    activeAscentRungElo_ = 0;
    ascentCeremonyVisible_ = false;
    emit ascentChanged();
    emit stateChanged();
    emit overlayChanged();
    saveState();
}

void Backend::replayAscentCeremony() {
    if (ascentRun_.has_value() && ascentRun_->isFinished) triggerAscentCeremony(*ascentRun_);
}

void Backend::dismissAscentCeremony() {
    if (!ascentCeremonyVisible_) return;
    ascentCeremonyVisible_ = false;
    emit overlayChanged();
}

void Backend::dismissGameEndOverlay() {
    gameEndDelayTimer_.stop();
    if (!gameEndOverlayVisible_) return;
    gameEndOverlayVisible_ = false;
    emit overlayChanged();
}

// -----------------------------------------------------------------------------
// Puzzles
// -----------------------------------------------------------------------------

void Backend::startPuzzle(const QString &puzzleId) {
    auto puz = reti::PuzzleCatalog::byId(puzzleId.toStdString());
    if (!puz.has_value()) return;
    cancelAsyncWorkers();

    activePuzzle_ = puz;
    puzzleStepIndex_ = 0;
    puzzleSolved_ = false;
    puzzleHintSquare_ = reti::SQ_NONE;
    puzzleHintText_.clear();
    puzzleHintTag_.clear();
    algPreviewFrom_ = reti::SQ_NONE;
    algPreviewTo_ = reti::SQ_NONE;
    activeAscentRungElo_ = 0;

    auto startBoard = reti::BoardState::fromFen(puz->fen).value_or(reti::BoardState::initial());
    initialFen_ = puz->fen;
    initialBoard_ = startBoard;
    board_ = startBoard;
    mode_ = reti::GameMode::VsComputer;
    humanSide_ = puz->playerSide();
    clockPreset_ = reti::ClockPreset::Untimed;
    whiteTimeMs_ = 0;
    blackTimeMs_ = 0;
    outcome_ = reti::GameOutcome::InProgress;
    selectedSquare_ = reti::SQ_NONE;
    legalFromSelected_.clear();
    lastMove_.reset();
    lastAnim_ = MoveAnimSnapshot{};
    uciHistory_.clear();
    sanHistory_.clear();
    studyLabel_.clear();
    openingWhisper_ = QString("%1 · %2").arg(QString::fromStdString(puz->title), QString::fromStdString(puz->theme));
    moveComment_ = QString::fromStdString(puz->prompt);
    moveCommentTag_ = QString("%1 · %2").arg(QString::fromStdString(puz->theme), QString::fromStdString(reti::puzzleTierLabel(puz->tier)));
    previousMoveComment_.clear();
    previousMoveCommentTag_.clear();
    viewingPreviousComment_ = false;
    hasCoachingHint_ = false;
    manualFlip_ = false;
    gameEndOverlayVisible_ = false;
    material_ = reti::GameRules::materialBalance(board_, initialBoard_);
    history_.clear();
    history_.push_back({board_, std::nullopt, "", "", 0, 0});

    ++boardRevision_;
    emit boardChanged();
    emit stateChanged();
    emit commentaryChanged();
    emit overlayChanged();
}

void Backend::startNextPuzzle(const QString &tierId) {
    std::optional<reti::PuzzleTier> tier;
    if (!tierId.isEmpty()) tier = reti::puzzleTierFromId(tierId.toStdString());
    std::string afterId = activePuzzle_.has_value() ? activePuzzle_->id : "";
    auto next = reti::PuzzleCatalog::nextUnsolved(solvedPuzzleIds_, tier, afterId);
    startPuzzle(QString::fromStdString(next.id));
}

void Backend::retryCurrentPuzzle() {
    if (activePuzzle_.has_value()) startPuzzle(QString::fromStdString(activePuzzle_->id));
}

void Backend::requestPuzzleHint() {
    if (!activePuzzle_.has_value() || puzzleSolved_ || isEngineThinking_) return;
    if (puzzleStepIndex_ >= static_cast<int>(activePuzzle_->solutionUcis.size())) return;
    auto expected = reti::MoveGen::parseUci(board_, activePuzzle_->solutionUcis[puzzleStepIndex_]);
    if (!expected.has_value()) return;
    auto p = board_.pieceAt(expected->from);
    puzzleHintSquare_ = expected->from;
    selectedSquare_ = expected->from;
    legalFromSelected_.clear();
    for (const auto &m : reti::MoveGen::legalMoves(board_)) {
        if (m.from == expected->from) legalFromSelected_.push_back(m);
    }
    QString promo = (expected->promotion != reti::PieceType::None && expected->promotion != reti::PieceType::Queen)
                        ? " Look closely at the promotion piece."
                        : "";
    puzzleHintText_ = QString("Look closely at your %1 on %2.%3")
                          .arg(pieceKeyName(p.type), QString::fromStdString(reti::sqName(expected->from)), promo);
    puzzleHintTag_ = QString("Hint · %1").arg(QString::fromStdString(activePuzzle_->theme));
    ++boardRevision_;
    emit boardChanged();
    emit commentaryChanged();
}

void Backend::handlePuzzleHumanMove(const reti::ChessMove &move, bool animateGlide) {
    if (!activePuzzle_.has_value() || puzzleSolved_ || isEngineThinking_) return;
    const auto &puz = *activePuzzle_;
    if (puzzleStepIndex_ >= static_cast<int>(puz.solutionUcis.size())) return;

    const std::string expectedUci = puz.solutionUcis[puzzleStepIndex_];
    const auto afterCand = reti::MoveGen::applyMove(board_, move);
    const auto candOut = reti::GameRules::evaluateOutcome(afterCand);
    const bool matesOnFinal = puz.expectMate &&
                              puzzleStepIndex_ == static_cast<int>(puz.solutionUcis.size()) - 1 &&
                              reti::isCheckmate(candOut);
    if (move.uci() != expectedUci && !matesOnFinal) {
        const std::string san = reti::MoveGen::toSan(board_, move);
        sound_->playMove(activeTablePalette().soundProfile, soundEnabled_);
        selectedSquare_ = reti::SQ_NONE;
        legalFromSelected_.clear();
        moveComment_ = puz.expectMate
                           ? QString("%1 doesn't finish the attack cleanly. Search for the most forcing move.").arg(QString::fromStdString(san))
                           : QString("%1 lets the tactic slip. Look for a sharper forcing move or press H for Hint.").arg(QString::fromStdString(san));
        moveCommentTag_ = QString("Try again · %1").arg(QString::fromStdString(puz.theme));
        ++boardRevision_;
        emit boardChanged();
        emit commentaryChanged();
        return;
    }

    reti::CaptureAnimStyle capStyle = reti::CaptureAnimStyle::CalmFade;
    applyPuzzleStepMove(move, animateGlide, &capStyle);
    ++puzzleStepIndex_;

    if (puzzleStepIndex_ >= static_cast<int>(puz.solutionUcis.size())) {
        solvedPuzzleIds_.insert(puz.id);
        puzzleSolved_ = true;
        puzzleHintSquare_ = reti::SQ_NONE;
        puzzleHintText_.clear();
        puzzleHintTag_.clear();
        sound_->playGameOver(false, soundEnabled_, activeTablePalette().soundProfile, false, puz.expectMate);
        moveComment_ = QString::fromStdString(puz.solvedNote);
        moveCommentTag_ = QString("Solved · %1").arg(QString::fromStdString(puz.title));
        emit stateChanged();
        emit commentaryChanged();
        saveState();
        return;
    }

    int rem = (static_cast<int>(puz.solutionUcis.size()) - puzzleStepIndex_ + 1) / 2;
    moveComment_ = (rem == 1) ? "Good move — find the finishing blow." : "Right on track — keep the forcing sequence going.";
    moveCommentTag_ = QString("Correct · %1").arg(QString::fromStdString(puz.theme));
    puzzleHintSquare_ = reti::SQ_NONE;
    puzzleHintText_.clear();
    puzzleHintTag_.clear();
    isEngineThinking_ = true;
    emit stateChanged();
    emit commentaryChanged();

    const std::string replyUci = puz.solutionUcis[puzzleStepIndex_];
    const std::string expectedId = puz.id;
    const int64_t pace = capturePaceMs(capStyle, activeTablePalette().slideDurationMs, tableAnimations_);

    disconnect(&puzzleReplyTimer_, nullptr, this, nullptr);
    connect(&puzzleReplyTimer_, &QTimer::timeout, this, [this, expectedId, replyUci]() {
        if (!activePuzzle_.has_value() || activePuzzle_->id != expectedId) return;
        if (auto rm = reti::MoveGen::parseUci(board_, replyUci); rm.has_value()) {
            applyPuzzleStepMove(*rm, true, nullptr);
        }
        ++puzzleStepIndex_;
        isEngineThinking_ = false;
        emit stateChanged();
    });
    puzzleReplyTimer_.start(static_cast<int>(pace));
}

void Backend::applyPuzzleStepMove(const reti::ChessMove &move, bool animateGlide, reti::CaptureAnimStyle *outStyle) {
    const reti::BoardState before = board_;
    const reti::Piece moved = before.pieceAt(move.from);
    reti::Piece cap{};
    if (move.isEnPassant) cap = {reti::opposite(before.turn), reti::PieceType::Pawn};
    else if (move.captured != reti::PieceType::None) cap = {reti::opposite(before.turn), move.captured};

    const std::string san = reti::MoveGen::toSan(before, move);
    board_ = reti::MoveGen::applyMove(before, move);
    const auto pal = activeTablePalette();
    const auto capStyle = (tableAnimations_ && !cap.isEmpty()) ? pal.captureStyle : reti::CaptureAnimStyle::CalmFade;
    if (outStyle) *outStyle = capStyle;

    if (!cap.isEmpty()) {
        if (tableAnimations_) sound_->playCapture(pal.soundProfile, soundEnabled_, moved.type);
        else sound_->playMove(pal.soundProfile, soundEnabled_);
    } else if (reti::MoveGen::isInCheck(board_, board_.turn)) {
        sound_->playCheck(soundEnabled_);
    } else {
        sound_->playMove(pal.soundProfile, soundEnabled_);
    }

    selectedSquare_ = reti::SQ_NONE;
    legalFromSelected_.clear();
    lastMove_ = move;
    lastAnim_ = MoveAnimSnapshot{
        ++animCounter_, move.from, move.to, moved, cap,
        move.isCastleKingSide, move.isCastleQueenSide, move.isEnPassant,
        move.promotion, animateGlide, capStyle,
    };
    uciHistory_.push_back(move.uci());
    sanHistory_.push_back(san);
    material_ = reti::GameRules::materialBalance(board_, initialBoard_);
    ++boardRevision_;
    emit boardChanged();
}

// -----------------------------------------------------------------------------
// Coaching Hint & Commentary Controls
// -----------------------------------------------------------------------------

void Backend::requestCoachingHint() {
    if (isPuzzleMode()) { requestPuzzleHint(); return; }
    if (!canRequestCoachingHint()) return;
    if (hasCoachingHint_) {
        hasCoachingHint_ = false;
        hintFrom_ = reti::SQ_NONE;
        hintTo_ = reti::SQ_NONE;
        ++boardRevision_;
        emit boardChanged();
        emit commentaryChanged();
        return;
    }

    const int gen = ++hintGen_;
    const int expectedPly = static_cast<int>(uciHistory_.size());
    isHintThinking_ = true;
    viewingPreviousComment_ = false;
    emit commentaryChanged();

    const reti::BoardState snapBoard = board_;
    const auto snapUcis = uciHistory_;
    const auto snapFen = initialFen_;
    std::vector<uint64_t> hashes;
    for (const auto &h : history_) hashes.push_back(h.board.zobristHash);

    auto life = life_;
    std::thread([this, life, gen, expectedPly, snapBoard, snapUcis, snapFen, hashes]() {
        reti::NativeChessEngine eng;
        auto move = eng.chooseMove(snapBoard, snapUcis, snapFen, reti::Difficulty::Strong, hashes);
        if (!move.has_value()) {
            std::lock_guard<std::mutex> lock(life->mu);
            if (!life->alive) return;
            QMetaObject::invokeMethod(this, [this, gen]() {
                if (gen == hintGen_) { isHintThinking_ = false; emit commentaryChanged(); }
            }, Qt::QueuedConnection);
            return;
        }
        std::string san = reti::MoveGen::toSan(snapBoard, *move);
        std::string explanation = reti::MoveCommentator::explainHint(snapBoard, *move, san, snapUcis, snapFen);
        std::lock_guard<std::mutex> lock(life->mu);
        if (!life->alive) return;
        QMetaObject::invokeMethod(this, [this, gen, expectedPly, move, san, explanation]() {
            if (gen != hintGen_) return;
            isHintThinking_ = false;
            if (static_cast<int>(uciHistory_.size()) == expectedPly && !isPuzzleMode() && isHumanTurn()) {
                hasCoachingHint_ = true;
                hintFrom_ = move->from;
                hintTo_ = move->to;
                hintSan_ = QString::fromStdString(san);
                hintExplanation_ = QString::fromStdString(explanation);
                requestedHintPly_ = expectedPly;
                ++boardRevision_;
                emit boardChanged();
            }
            emit commentaryChanged();
        }, Qt::QueuedConnection);
    }).detach();
}

void Backend::playCoachingHintMove() {
    if (!hasCoachingHint_ || !isHumanTurn() || isPuzzleMode() || hasPendingPromotion()) return;
    const int from = hintFrom_;
    const int to = hintTo_;
    const QString expectedSan = hintSan_;
    const auto legal = reti::MoveGen::legalMoves(board_);
    std::optional<reti::ChessMove> chosen;
    for (const auto &m : legal) {
        if (m.from == from && m.to == to) {
            if (QString::fromStdString(reti::MoveGen::toSan(board_, m, &legal)) == expectedSan) {
                chosen = m;
                break;
            }
            if (!chosen.has_value()) chosen = m;
        }
    }
    if (chosen.has_value()) commitMove(*chosen, true);
}

void Backend::dismissCoachingHint() {
    ++hintGen_;
    const bool hadAny = isHintThinking_ || hasCoachingHint_ ||
                        puzzleHintSquare_ != reti::SQ_NONE || !puzzleHintText_.isEmpty();
    isHintThinking_ = false;
    hasCoachingHint_ = false;
    hintFrom_ = reti::SQ_NONE;
    hintTo_ = reti::SQ_NONE;
    hintSan_.clear();
    hintExplanation_.clear();
    puzzleHintSquare_ = reti::SQ_NONE;
    puzzleHintText_.clear();
    puzzleHintTag_.clear();
    if (hadAny) {
        ++boardRevision_;
        emit boardChanged();
        emit commentaryChanged();
    }
}

void Backend::showPreviousComment() {
    if (canSwipeToPreviousComment() && !viewingPreviousComment_) {
        viewingPreviousComment_ = true;
        emit commentaryChanged();
    }
}

void Backend::showCurrentComment() {
    if (viewingPreviousComment_) {
        viewingPreviousComment_ = false;
        emit commentaryChanged();
    }
}

void Backend::toggleCommentView() {
    if (canSwipeToPreviousComment()) {
        viewingPreviousComment_ = !viewingPreviousComment_;
        emit commentaryChanged();
    }
}

// -----------------------------------------------------------------------------
// Settings & Clock
// -----------------------------------------------------------------------------

void Backend::selectTable(const QString &key) {
    auto next = reti::tableIdFromKey(key);
    if (next == activeTable_) return;
    activeTable_ = next;
    ++boardRevision_;
    emit paletteChanged();
    emit stateChanged();
    emit boardChanged();
    saveState();
}

void Backend::selectTableByIndex(int index) {
    auto all = reti::allTableIds();
    if (index >= 0 && index < static_cast<int>(all.size())) {
        selectTable(reti::tableKey(all[index]));
    }
}

void Backend::selectEngineKind(const QString &kind) {
    bool wantMaia = (kind == "maia3");
    if (wantMaia == useMaia3_) return;
    useMaia3_ = wantMaia;
    emit settingsChanged();
    emit stateChanged();
    saveState();
}

void Backend::setSoundEnabled(bool v) { if (soundEnabled_ != v) { soundEnabled_ = v; emit settingsChanged(); saveState(); } }
void Backend::setTableAnimations(bool v) { if (tableAnimations_ != v) { tableAnimations_ = v; emit settingsChanged(); saveState(); } }
void Backend::setShowCoordinates(bool v) { if (showCoordinates_ != v) { showCoordinates_ = v; ++boardRevision_; emit settingsChanged(); emit boardChanged(); saveState(); } }
void Backend::setShowLegalHints(bool v) { if (showLegalHints_ != v) { showLegalHints_ = v; ++boardRevision_; emit settingsChanged(); emit boardChanged(); saveState(); } }
void Backend::setMoveCommentary(bool v) {
    if (moveCommentary_ == v) return;
    moveCommentary_ = v;
    emit settingsChanged();
    emit commentaryChanged();
    if (v && moveComment_.isEmpty()) recomputeCurrentCommentary();
    saveState();
}
void Backend::setCoachingHints(bool v) {
    if (coachingHints_ == v) return;
    coachingHints_ = v;
    if (!v) { hasCoachingHint_ = false; hintFrom_ = reti::SQ_NONE; hintTo_ = reti::SQ_NONE; ++boardRevision_; emit boardChanged(); }
    emit settingsChanged();
    emit stateChanged();
    emit commentaryChanged();
    saveState();
}
void Backend::toggleZenMode() { zenMode_ = !zenMode_; emit settingsChanged(); saveState(); }

QString Backend::exportPgn() const {
    return QString::fromStdString(reti::GameRules::exportPgn(
        initialFen_, sanHistory_, outcome_,
        playerLabelFor(reti::Side::White).toStdString(),
        playerLabelFor(reti::Side::Black).toStdString(),
        openingWhisper_.toStdString()));
}

void Backend::copyPgnToClipboard() {
    if (qobject_cast<QGuiApplication *>(QCoreApplication::instance())) {
        if (auto *cb = QGuiApplication::clipboard()) cb->setText(exportPgn());
    }
    emit toastRequested("PGN copied to clipboard");
}

void Backend::copyFenToClipboard() {
    if (qobject_cast<QGuiApplication *>(QCoreApplication::instance())) {
        if (auto *cb = QGuiApplication::clipboard()) cb->setText(fen());
    }
    emit toastRequested("FEN copied to clipboard");
}

QVariantMap Backend::inspectSnapshot() const {
    return {
        {"fen", fen()},
        {"mode", mode()},
        {"table", activeTable()},
        {"difficulty", difficulty()},
        {"clock", clockPreset()},
        {"turn", isWhiteTurn() ? "white" : "black"},
        {"moves", sanHistory()},
        {"moveCount", static_cast<int>(sanHistory_.size())},
        {"gameOver", isGameOver()},
        {"result", QString::fromStdString(reti::outcomePgnResult(outcome_))},
        {"outcome", outcomeTitle()},
        {"opening", openingWhisper_},
    };
}

void Backend::tickClock() {
    if (!isTimed() || isGameOver() || uciHistory_.empty() || hasPendingPromotion() || ascentCeremonyVisible_) return;
    if (board_.turn == reti::Side::White) whiteTimeMs_ = std::max<int64_t>(0, whiteTimeMs_ - 100);
    else blackTimeMs_ = std::max<int64_t>(0, blackTimeMs_ - 100);

    int64_t activeMs = (board_.turn == reti::Side::White) ? whiteTimeMs_ : blackTimeMs_;
    if (activeMs > 0 && activeMs <= 10000) {
        int64_t sec = activeMs / 1000;
        if (sec != lastLowTickSec_) {
            lastLowTickSec_ = sec;
            sound_->playLowTimeTick(soundEnabled_);
        }
    } else {
        lastLowTickSec_ = -1;
    }

    emit clockChanged();
    if (whiteTimeMs_ == 0 || blackTimeMs_ == 0) {
        cancelAsyncWorkers();
        outcome_ = (whiteTimeMs_ == 0) ? reti::GameOutcome::BlackWinsTime : reti::GameOutcome::WhiteWinsTime;
        emit stateChanged();
        saveState();
        recordGameOutcome(outcome_, 0);
    }
}

// -----------------------------------------------------------------------------
// Atomic QSaveFile Persistence
// -----------------------------------------------------------------------------

void Backend::saveState() const {
    if (stateFilePath_.isEmpty()) return;
    QFileInfo fi(stateFilePath_);
    QDir().mkpath(fi.absolutePath());

    QJsonObject settings{
        {"activeTable", activeTable()},
        {"useMaia3", useMaia3_},
        {"soundEnabled", soundEnabled_},
        {"tableAnimations", tableAnimations_},
        {"showCoordinates", showCoordinates_},
        {"showLegalHints", showLegalHints_},
        {"moveCommentary", moveCommentary_},
        {"coachingHints", coachingHints_},
        {"zenMode", zenMode_},
    };

    QJsonArray ucis;
    for (const auto &u : uciHistory_) ucis.append(QString::fromStdString(u));
    QJsonObject game{
        {"initialFen", QString::fromStdString(initialFen_)},
        {"uciMoves", ucis},
        {"mode", mode()},
        {"humanSide", isWhiteHuman() ? "white" : "black"},
        {"difficulty", difficulty()},
        {"clockPreset", clockPreset()},
        {"whiteTimeMs", static_cast<qint64>(whiteTimeMs_)},
        {"blackTimeMs", static_cast<qint64>(blackTimeMs_)},
        {"studyLabel", studyLabel_},
        {"ascentRungElo", activeAscentRungElo_},
    };

    QJsonObject rec{
        {"bestRunElo", ascentRecord_.bestRunElo},
        {"bestPlayElo", ascentRecord_.bestPlayElo},
        {"bestStreak", ascentRecord_.bestStreak},
        {"bestAccuracy", ascentRecord_.bestAccuracy},
        {"highestBotBeaten", ascentRecord_.highestBotBeaten},
        {"totalRuns", ascentRecord_.totalRuns},
    };

    QJsonArray solved;
    for (const auto &id : solvedPuzzleIds_) solved.append(QString::fromStdString(id));

    QJsonObject root{
        {"settings", settings},
        {"game", game},
        {"ascentRecord", rec},
        {"solvedPuzzles", solved},
    };

    if (ascentRun_.has_value()) {
        const auto &r = *ascentRun_;
        QJsonArray ents;
        for (const auto &e : r.entries) {
            ents.append(QJsonObject{
                {"rung", e.rungNumber}, {"elo", e.opponentElo},
                {"side", e.humanSide == reti::Side::White ? "white" : "black"},
                {"result", static_cast<int>(e.result)}, {"moves", e.moveCount},
                {"accuracy", e.accuracyPercent}, {"avgCpLoss", e.avgCpLoss},
                {"measuredMoves", e.measuredMoves}, {"summary", QString::fromStdString(e.summary)},
            });
        }
        root["ascentRun"] = QJsonObject{
            {"id", QString::fromStdString(r.id)},
            {"startElo", r.startElo},
            {"currentRungElo", r.currentRungElo},
            {"nextSide", r.nextHumanSide == reti::Side::White ? "white" : "black"},
            {"clockPreset", QString::fromStdString(reti::clockPresetId(r.clockPreset))},
            {"isFinished", r.isFinished},
            {"finalRunElo", r.finalRunElo},
            {"finalPlayQualityElo", r.finalPlayQualityElo},
            {"finalAccuracyPercent", r.finalAccuracyPercent},
            {"isNewRecord", r.isNewRecord},
            {"entries", ents},
        };
    }

    QSaveFile file(stateFilePath_);
    file.setDirectWriteFallback(false);
    if (file.open(QIODevice::WriteOnly)) {
        file.write(QJsonDocument(root).toJson(QJsonDocument::Compact));
        file.commit();
    }
}

void Backend::loadState() {
    QFile file(stateFilePath_);
    if (!file.open(QIODevice::ReadOnly)) return;
    const QJsonObject root = QJsonDocument::fromJson(file.readAll()).object();
    if (root.isEmpty()) return;

    const QJsonObject s = root.value("settings").toObject();
    if (!s.isEmpty()) {
        activeTable_ = reti::tableIdFromKey(s.value("activeTable").toString("ronin"));
        useMaia3_ = s.value("useMaia3").toBool(false);
        soundEnabled_ = s.value("soundEnabled").toBool(true);
        tableAnimations_ = s.value("tableAnimations").toBool(true);
        showCoordinates_ = s.value("showCoordinates").toBool(true);
        showLegalHints_ = s.value("showLegalHints").toBool(true);
        moveCommentary_ = s.value("moveCommentary").toBool(true);
        coachingHints_ = s.value("coachingHints").toBool(false);
        zenMode_ = s.value("zenMode").toBool(false);
    }

    const QJsonObject rec = root.value("ascentRecord").toObject();
    if (!rec.isEmpty()) {
        ascentRecord_.bestRunElo = rec.value("bestRunElo").toInt(0);
        ascentRecord_.bestPlayElo = rec.value("bestPlayElo").toInt(0);
        ascentRecord_.bestStreak = rec.value("bestStreak").toInt(0);
        ascentRecord_.bestAccuracy = rec.value("bestAccuracy").toInt(0);
        ascentRecord_.highestBotBeaten = rec.value("highestBotBeaten").toInt(0);
        ascentRecord_.totalRuns = rec.value("totalRuns").toInt(0);
    }

    for (const auto &v : root.value("solvedPuzzles").toArray()) {
        if (v.isString()) solvedPuzzleIds_.insert(v.toString().toStdString());
    }

    const QJsonObject ar = root.value("ascentRun").toObject();
    if (!ar.isEmpty()) {
        reti::AscentRunState run;
        run.id = ar.value("id").toString().toStdString();
        run.startElo = ar.value("startElo").toInt(600);
        run.currentRungElo = ar.value("currentRungElo").toInt(600);
        run.nextHumanSide = (ar.value("nextSide").toString() == "black") ? reti::Side::Black : reti::Side::White;
        run.clockPreset = reti::clockPresetFromId(ar.value("clockPreset").toString("untimed").toStdString());
        run.isFinished = ar.value("isFinished").toBool(false);
        run.finalRunElo = ar.value("finalRunElo").toInt(0);
        run.finalPlayQualityElo = ar.value("finalPlayQualityElo").toInt(0);
        run.finalAccuracyPercent = ar.value("finalAccuracyPercent").toInt(0);
        run.isNewRecord = ar.value("isNewRecord").toBool(false);
        for (const auto &ev : ar.value("entries").toArray()) {
            const auto eo = ev.toObject();
            run.entries.push_back({
                eo.value("rung").toInt(1), eo.value("elo").toInt(600),
                eo.value("side").toString() == "black" ? reti::Side::Black : reti::Side::White,
                static_cast<reti::AscentGameResult>(eo.value("result").toInt(0)),
                eo.value("moves").toInt(0), eo.value("accuracy").toInt(0),
                eo.value("avgCpLoss").toInt(0), eo.value("measuredMoves").toInt(0),
                eo.value("summary").toString().toStdString(),
            });
        }
        ascentRun_ = run;
    }

    const QJsonObject g = root.value("game").toObject();
    if (!g.isEmpty()) {
        initialFen_ = g.value("initialFen").toString(reti::BoardState::INITIAL_FEN).toStdString();
        initialBoard_ = reti::BoardState::fromFen(initialFen_).value_or(reti::BoardState::initial());
        board_ = initialBoard_;
        mode_ = reti::gameModeFromId(g.value("mode").toString("vs_computer").toStdString());
        humanSide_ = (g.value("humanSide").toString() == "black") ? reti::Side::Black : reti::Side::White;
        difficulty_ = reti::difficultyFromId(g.value("difficulty").toString("casual").toStdString());
        clockPreset_ = reti::clockPresetFromId(g.value("clockPreset").toString("untimed").toStdString());
        whiteTimeMs_ = g.value("whiteTimeMs").toInteger(reti::clockInitialMs(clockPreset_));
        blackTimeMs_ = g.value("blackTimeMs").toInteger(reti::clockInitialMs(clockPreset_));
        studyLabel_ = g.value("studyLabel").toString();
        activeAscentRungElo_ = g.value("ascentRungElo").toInt(0);

        history_.clear();
        history_.push_back({board_, std::nullopt, "", "", whiteTimeMs_, blackTimeMs_});
        uciHistory_.clear();
        sanHistory_.clear();
        for (const auto &mv : g.value("uciMoves").toArray()) {
            auto parsed = reti::MoveGen::parseUci(board_, mv.toString().toStdString());
            if (!parsed.has_value()) break;
            std::string san = reti::MoveGen::toSan(board_, *parsed);
            board_ = reti::MoveGen::applyMove(board_, *parsed);
            history_.push_back({board_, *parsed, parsed->uci(), san, whiteTimeMs_, blackTimeMs_});
            uciHistory_.push_back(parsed->uci());
            sanHistory_.push_back(san);
            lastMove_ = *parsed;
        }
        int rep = 0;
        for (const auto &h : history_) if (h.board.zobristHash == board_.zobristHash) ++rep;
        outcome_ = reti::GameRules::evaluateOutcome(board_, rep);
        material_ = reti::GameRules::materialBalance(board_, initialBoard_);
        if (!studyLabel_.isEmpty()) openingWhisper_ = studyLabel_;
        else if (auto om = reti::OpeningBook::identify(uciHistory_, initialFen_); om.has_value())
            openingWhisper_ = QString::fromStdString(om->name);
        recomputeCurrentCommentary();
    }
}
