#pragma once

#include "ascent.h"
#include "chess.h"
#include "maia3.h"
#include "puzzles.h"
#include "sound.h"
#include "tables.h"

#include <QObject>
#include <QString>
#include <QTimer>
#include <QVariantList>
#include <QVariantMap>

#include <atomic>
#include <memory>
#include <mutex>
#include <set>
#include <vector>

class Theme;

struct MoveAnimSnapshot {
    int id = 0;
    int from = reti::SQ_NONE;
    int to = reti::SQ_NONE;
    reti::Piece movedPiece{};
    reti::Piece capturedPiece{};
    bool isCastleKingSide = false;
    bool isCastleQueenSide = false;
    bool isEnPassant = false;
    reti::PieceType promotion = reti::PieceType::None;
    bool animateGlide = true;
    reti::CaptureAnimStyle captureStyle = reti::CaptureAnimStyle::CalmFade;
};

class Backend : public QObject {
    Q_OBJECT

    // Active table & live Omarchy palette
    Q_PROPERTY(QString activeTable READ activeTable NOTIFY stateChanged)
    Q_PROPERTY(QVariantMap palette READ palette NOTIFY paletteChanged)
    Q_PROPERTY(QVariantList tables READ tables NOTIFY paletteChanged)

    // Board & game metadata
    Q_PROPERTY(int boardRevision READ boardRevision NOTIFY boardChanged)
    Q_PROPERTY(QString fen READ fen NOTIFY boardChanged)
    Q_PROPERTY(QString mode READ mode NOTIFY stateChanged)
    Q_PROPERTY(QString difficulty READ difficulty NOTIFY stateChanged)
    Q_PROPERTY(QString clockPreset READ clockPreset NOTIFY stateChanged)
    Q_PROPERTY(bool isWhiteHuman READ isWhiteHuman NOTIFY stateChanged)
    Q_PROPERTY(bool boardFlipped READ boardFlipped NOTIFY stateChanged)
    Q_PROPERTY(bool tabletopMode READ tabletopMode NOTIFY stateChanged)
    Q_PROPERTY(bool isWhiteTurn READ isWhiteTurn NOTIFY boardChanged)
    Q_PROPERTY(bool isHumanTurn READ isHumanTurn NOTIFY stateChanged)
    Q_PROPERTY(bool isEngineThinking READ isEngineThinking NOTIFY stateChanged)
    Q_PROPERTY(bool isGameOver READ isGameOver NOTIFY stateChanged)
    Q_PROPERTY(QString outcomeTitle READ outcomeTitle NOTIFY stateChanged)
    Q_PROPERTY(QString outcomeSubtitle READ outcomeSubtitle NOTIFY stateChanged)
    Q_PROPERTY(QString headerModeTag READ headerModeTag NOTIFY stateChanged)
    Q_PROPERTY(QString topPlayerLabel READ topPlayerLabel NOTIFY stateChanged)
    Q_PROPERTY(QString bottomPlayerLabel READ bottomPlayerLabel NOTIFY stateChanged)
    Q_PROPERTY(bool topPlayerActive READ topPlayerActive NOTIFY stateChanged)
    Q_PROPERTY(bool bottomPlayerActive READ bottomPlayerActive NOTIFY stateChanged)
    Q_PROPERTY(bool topPlayerThinking READ topPlayerThinking NOTIFY stateChanged)
    Q_PROPERTY(bool bottomPlayerThinking READ bottomPlayerThinking NOTIFY stateChanged)
    Q_PROPERTY(QString topClockText READ topClockText NOTIFY clockChanged)
    Q_PROPERTY(QString bottomClockText READ bottomClockText NOTIFY clockChanged)
    Q_PROPERTY(bool topClockLow READ topClockLow NOTIFY clockChanged)
    Q_PROPERTY(bool bottomClockLow READ bottomClockLow NOTIFY clockChanged)
    Q_PROPERTY(bool isTimed READ isTimed NOTIFY stateChanged)
    Q_PROPERTY(QVariantList topCaptured READ topCaptured NOTIFY boardChanged)
    Q_PROPERTY(QVariantList bottomCaptured READ bottomCaptured NOTIFY boardChanged)
    Q_PROPERTY(int topMaterialLead READ topMaterialLead NOTIFY boardChanged)
    Q_PROPERTY(int bottomMaterialLead READ bottomMaterialLead NOTIFY boardChanged)
    Q_PROPERTY(QStringList sanHistory READ sanHistory NOTIFY boardChanged)
    Q_PROPERTY(QString openingWhisper READ openingWhisper NOTIFY stateChanged)

    // Promotion picker
    Q_PROPERTY(bool hasPendingPromotion READ hasPendingPromotion NOTIFY stateChanged)
    Q_PROPERTY(bool pendingPromotionIsWhite READ pendingPromotionIsWhite NOTIFY stateChanged)

    // Commentary & Coaching Hint (separated streams for wide desktop + combined for narrow mobile)
    Q_PROPERTY(QString displayComment READ displayComment NOTIFY commentaryChanged)
    Q_PROPERTY(QString displayCommentTag READ displayCommentTag NOTIFY commentaryChanged)
    Q_PROPERTY(bool displayCommentAccent READ displayCommentAccent NOTIFY commentaryChanged)
    Q_PROPERTY(QString moveCommentText READ moveCommentText NOTIFY commentaryChanged)
    Q_PROPERTY(QString moveCommentTagText READ moveCommentTagText NOTIFY commentaryChanged)
    Q_PROPERTY(QString topCommentTag READ topCommentTag NOTIFY commentaryChanged)
    Q_PROPERTY(QString topCommentText READ topCommentText NOTIFY commentaryChanged)
    Q_PROPERTY(bool topCommentRecent READ topCommentRecent NOTIFY commentaryChanged)
    Q_PROPERTY(QString bottomCommentTag READ bottomCommentTag NOTIFY commentaryChanged)
    Q_PROPERTY(QString bottomCommentText READ bottomCommentText NOTIFY commentaryChanged)
    Q_PROPERTY(bool bottomCommentRecent READ bottomCommentRecent NOTIFY commentaryChanged)
    Q_PROPERTY(bool coachHintVisible READ coachHintVisible NOTIFY commentaryChanged)
    Q_PROPERTY(bool coachHintThinking READ coachHintThinking NOTIFY commentaryChanged)
    Q_PROPERTY(QString coachHintTag READ coachHintTag NOTIFY commentaryChanged)
    Q_PROPERTY(QString coachHintText READ coachHintText NOTIFY commentaryChanged)
    Q_PROPERTY(QString coachHintSan READ coachHintSan NOTIFY commentaryChanged)
    Q_PROPERTY(bool viewingPreviousComment READ viewingPreviousComment NOTIFY commentaryChanged)
    Q_PROPERTY(bool canSwipeToPreviousComment READ canSwipeToPreviousComment NOTIFY commentaryChanged)
    Q_PROPERTY(bool hasCoachingHint READ hasCoachingHint NOTIFY commentaryChanged)
    Q_PROPERTY(bool isHintThinking READ isHintThinking NOTIFY commentaryChanged)

    // Policy flags
    Q_PROPERTY(bool allowsUndo READ allowsUndo NOTIFY stateChanged)
    Q_PROPERTY(bool canUndo READ canUndo NOTIFY stateChanged)
    Q_PROPERTY(bool allowsCoachingHint READ allowsCoachingHint NOTIFY stateChanged)
    Q_PROPERTY(bool canRequestCoachingHint READ canRequestCoachingHint NOTIFY stateChanged)
    Q_PROPERTY(bool canResign READ canResign NOTIFY stateChanged)
    Q_PROPERTY(bool showResignAction READ showResignAction NOTIFY stateChanged)
    Q_PROPERTY(QString resignPromptText READ resignPromptText NOTIFY stateChanged)

    // Ascent Elo ladder
    Q_PROPERTY(bool hasAscentRun READ hasAscentRun NOTIFY ascentChanged)
    Q_PROPERTY(bool isAscentGame READ isAscentGame NOTIFY ascentChanged)
    Q_PROPERTY(bool ascentFinished READ ascentFinished NOTIFY ascentChanged)
    Q_PROPERTY(int ascentCurrentRungElo READ ascentCurrentRungElo NOTIFY ascentChanged)
    Q_PROPERTY(QVariantMap ascentRunMap READ ascentRunMap NOTIFY ascentChanged)
    Q_PROPERTY(QVariantMap ascentRecordMap READ ascentRecordMap NOTIFY ascentChanged)
    Q_PROPERTY(int ascentWarmStartElo READ ascentWarmStartElo NOTIFY ascentChanged)

    // Puzzles
    Q_PROPERTY(bool isPuzzleMode READ isPuzzleMode NOTIFY stateChanged)
    Q_PROPERTY(bool puzzleSolved READ puzzleSolved NOTIFY stateChanged)
    Q_PROPERTY(QString puzzleTitle READ puzzleTitle NOTIFY stateChanged)
    Q_PROPERTY(QString puzzleSolvedNote READ puzzleSolvedNote NOTIFY stateChanged)
    Q_PROPERTY(int solvedPuzzleCount READ solvedPuzzleCount NOTIFY stateChanged)
    Q_PROPERTY(int totalPuzzleCount READ totalPuzzleCount CONSTANT)
    Q_PROPERTY(QVariantList puzzleList READ puzzleList NOTIFY stateChanged)

    // Settings
    Q_PROPERTY(QString engineKind READ engineKind NOTIFY settingsChanged)
    Q_PROPERTY(QString activeEngineLabel READ activeEngineLabel NOTIFY settingsChanged)
    Q_PROPERTY(bool maia3Available READ maia3Available CONSTANT)
    Q_PROPERTY(QString maia3Status READ maia3Status CONSTANT)
    Q_PROPERTY(bool soundEnabled READ soundEnabled NOTIFY settingsChanged)
    Q_PROPERTY(bool tableAnimations READ tableAnimations NOTIFY settingsChanged)
    Q_PROPERTY(bool showCoordinates READ showCoordinates NOTIFY settingsChanged)
    Q_PROPERTY(bool showLegalHints READ showLegalHints NOTIFY settingsChanged)
    Q_PROPERTY(bool moveCommentary READ moveCommentary NOTIFY settingsChanged)
    Q_PROPERTY(bool coachingHints READ coachingHints NOTIFY settingsChanged)
    Q_PROPERTY(bool zenMode READ zenMode NOTIFY settingsChanged)

    // Overlays
    Q_PROPERTY(bool gameEndOverlayVisible READ gameEndOverlayVisible NOTIFY overlayChanged)
    Q_PROPERTY(QVariantMap gameEndOverlayData READ gameEndOverlayData NOTIFY overlayChanged)
    Q_PROPERTY(bool ascentCeremonyVisible READ ascentCeremonyVisible NOTIFY overlayChanged)
    Q_PROPERTY(QVariantMap ascentCeremonyData READ ascentCeremonyData NOTIFY overlayChanged)

public:
    explicit Backend(Theme *omarchyTheme = nullptr, const QString &stateFilePath = {}, QObject *parent = nullptr);
    ~Backend() override;

    // Direct C++ accessors for ChessBoardItem (zero QVariant marshalling at 60-240 FPS!)
    const reti::BoardState &boardState() const { return board_; }
    reti::TablePalette activeTablePalette() const;
    reti::Side boardOrientation() const;
    int selectedSquare() const { return selectedSquare_; }
    const std::vector<reti::ChessMove> &legalMovesFromSelected() const { return legalFromSelected_; }
    std::optional<reti::ChessMove> lastMove() const { return lastMove_; }
    int checkedKingSquare() const;
    int puzzleHintSquare() const { return puzzleHintSquare_; }
    std::optional<std::pair<int, int>> coachingHintArrow() const;
    std::optional<std::pair<int, int>> algebraicPreviewArrow() const;
    std::vector<reti::ChessMove> cursorPreviewMoves() const;
    const MoveAnimSnapshot &lastAnim() const { return lastAnim_; }
    int cursorSquare() const { return cursorSquare_; }
    bool cursorVisible() const { return cursorVisible_; }

    // Q_PROPERTY getters
    QString activeTable() const { return reti::tableKey(activeTable_); }
    QVariantMap palette() const { return activeTablePalette().toVariantMap(); }
    QVariantList tables() const;

    int boardRevision() const { return boardRevision_; }
    QString fen() const { return QString::fromStdString(board_.toFen()); }
    QString mode() const { return QString::fromStdString(reti::gameModeId(mode_)); }
    QString difficulty() const { return QString::fromStdString(reti::difficultyId(difficulty_)); }
    QString clockPreset() const { return QString::fromStdString(reti::clockPresetId(clockPreset_)); }
    bool isWhiteHuman() const { return humanSide_ == reti::Side::White; }
    bool boardFlipped() const { return manualFlip_; }
    bool tabletopMode() const { return mode_ == reti::GameMode::Tabletop && !isPuzzleMode(); }
    bool isWhiteTurn() const { return board_.turn == reti::Side::White; }
    bool isHumanTurn() const;
    bool isEngineThinking() const { return isEngineThinking_; }
    bool isGameOver() const { return reti::isGameOver(outcome_); }
    QString outcomeTitle() const { return QString::fromStdString(reti::outcomeTitle(outcome_)); }
    QString outcomeSubtitle() const { return QString::fromStdString(reti::outcomeSubtitle(outcome_)); }
    QString headerModeTag() const;
    QString topPlayerLabel() const;
    QString bottomPlayerLabel() const;
    bool topPlayerActive() const;
    bool bottomPlayerActive() const;
    bool topPlayerThinking() const;
    bool bottomPlayerThinking() const;
    QString topClockText() const;
    QString bottomClockText() const;
    bool topClockLow() const;
    bool bottomClockLow() const;
    bool isTimed() const { return reti::clockIsTimed(clockPreset_) && !isPuzzleMode(); }
    QVariantList topCaptured() const;
    QVariantList bottomCaptured() const;
    int topMaterialLead() const;
    int bottomMaterialLead() const;
    QStringList sanHistory() const;
    QString openingWhisper() const { return openingWhisper_; }

    bool hasPendingPromotion() const { return pendingPromoFrom_ != reti::SQ_NONE; }
    bool pendingPromotionIsWhite() const { return board_.turn == reti::Side::White; }

    QString displayComment() const;
    QString displayCommentTag() const;
    bool displayCommentAccent() const;
    QString moveCommentText() const;
    QString moveCommentTagText() const;
    QString topCommentTag() const;
    QString topCommentText() const;
    bool topCommentRecent() const;
    QString bottomCommentTag() const;
    QString bottomCommentText() const;
    bool bottomCommentRecent() const;
    bool coachHintVisible() const;
    bool coachHintThinking() const { return isHintThinking_; }
    QString coachHintTag() const;
    QString coachHintText() const;
    QString coachHintSan() const;
    bool viewingPreviousComment() const { return viewingPreviousComment_ && !previousMoveComment_.isEmpty(); }
    bool canSwipeToPreviousComment() const;
    bool hasCoachingHint() const { return hasCoachingHint_; }
    bool isHintThinking() const { return isHintThinking_; }

    bool allowsUndo() const { return reti::gameModeAllowsUndo(mode_) && !isAscentGame() && !isPuzzleMode(); }
    bool canUndo() const { return allowsUndo() && !uciHistory_.empty() && !hasPendingPromotion() && !isEngineThinking_; }
    bool allowsCoachingHint() const { return coachingHints_ && mode_ == reti::GameMode::VsComputer && !isAscentGame() && !isPuzzleMode(); }
    bool canRequestCoachingHint() const { return allowsCoachingHint() && isHumanTurn() && !hasPendingPromotion() && !isHintThinking_; }
    bool canResign() const { return !isGameOver() && !isPuzzleMode() && !hasPendingPromotion(); }
    bool showResignAction() const { return canResign() && !uciHistory_.empty(); }
    QString resignPromptText() const;

    bool hasAscentRun() const { return ascentRun_.has_value(); }
    bool isAscentGame() const { return activeAscentRungElo_ > 0; }
    bool ascentFinished() const { return ascentRun_.has_value() && ascentRun_->isFinished; }
    int ascentCurrentRungElo() const { return ascentRun_.has_value() ? ascentRun_->currentRungElo : 600; }
    QVariantMap ascentRunMap() const;
    QVariantMap ascentRecordMap() const;
    int ascentWarmStartElo() const { return reti::AscentEngine::resumeFloorFor(ascentRecord_).value_or(0); }

    bool isPuzzleMode() const { return activePuzzle_.has_value(); }
    bool puzzleSolved() const { return puzzleSolved_; }
    QString puzzleTitle() const { return activePuzzle_.has_value() ? QString::fromStdString(activePuzzle_->title) : QString(); }
    QString puzzleSolvedNote() const { return activePuzzle_.has_value() ? QString::fromStdString(activePuzzle_->solvedNote) : QString(); }
    int solvedPuzzleCount() const { return static_cast<int>(solvedPuzzleIds_.size()); }
    int totalPuzzleCount() const { return static_cast<int>(reti::PuzzleCatalog::all().size()); }
    QVariantList puzzleList() const;

    QString engineKind() const { return useMaia3_ ? "maia3" : "native"; }
    QString activeEngineLabel() const { return (useMaia3_ && maia3Available()) ? "Maia-3" : "Built-in C++"; }
    bool maia3Available() const { return maia3_ && maia3_->isAvailable(); }
    QString maia3Status() const { return maia3_ ? QString::fromStdString(maia3_->statusNote()) : QString(); }
    bool soundEnabled() const { return soundEnabled_; }
    bool tableAnimations() const { return tableAnimations_; }
    bool showCoordinates() const { return showCoordinates_; }
    bool showLegalHints() const { return showLegalHints_; }
    bool moveCommentary() const { return moveCommentary_; }
    bool coachingHints() const { return coachingHints_; }
    bool zenMode() const { return zenMode_; }

    bool gameEndOverlayVisible() const { return gameEndOverlayVisible_; }
    QVariantMap gameEndOverlayData() const { return gameEndOverlayData_; }
    bool ascentCeremonyVisible() const { return ascentCeremonyVisible_; }
    QVariantMap ascentCeremonyData() const { return ascentCeremonyData_; }

    // Board interactions
    Q_INVOKABLE void tapSquare(int sq);
    Q_INVOKABLE void dragMoveAttempt(int fromSq, int toSq);
    Q_INVOKABLE void selectPromotion(const QString &pieceType);
    Q_INVOKABLE void dismissPromotion();
    Q_INVOKABLE void skipActiveCaptureAnimation();

    // Keyboard board navigation & algebraic move entry
    Q_INVOKABLE void moveCursor(int dCol, int dRow);
    Q_INVOKABLE void cycleBoardCursor(int delta);
    Q_INVOKABLE void activateCursor();
    Q_INVOKABLE void clearSelection();
    Q_INVOKABLE QVariantMap previewAlgebraicInput(const QString &text);
    Q_INVOKABLE bool submitAlgebraicMove(const QString &text);
    Q_INVOKABLE void clearAlgebraicPreview();

    // Game lifecycle
    Q_INVOKABLE void startNewGame(const QString &modeId, const QString &sidePref,
                                  const QString &difficultyId, const QString &clockId);
    Q_INVOKABLE void rematchSwapColors();
    Q_INVOKABLE void quickRestartLastMode();
    Q_INVOKABLE void startReti1921Study();
    Q_INVOKABLE void undoMove();
    Q_INVOKABLE void resignCurrentGame();
    Q_INVOKABLE void toggleFlipBoard();

    // Ascent ladder
    Q_INVOKABLE void startAscent(int startElo, const QString &clockId);
    Q_INVOKABLE void launchNextAscentRung();
    Q_INVOKABLE void replayAscentSameSetup();
    Q_INVOKABLE void endAscentRun();
    Q_INVOKABLE void replayAscentCeremony();
    Q_INVOKABLE void dismissAscentCeremony();
    Q_INVOKABLE void dismissGameEndOverlay();

    // Puzzles
    Q_INVOKABLE void startPuzzle(const QString &puzzleId);
    Q_INVOKABLE void startNextPuzzle(const QString &tierId = {});
    Q_INVOKABLE void retryCurrentPuzzle();
    Q_INVOKABLE void requestPuzzleHint();

    // Commentary & Coaching Hint
    Q_INVOKABLE void requestCoachingHint();
    Q_INVOKABLE void playCoachingHintMove();
    Q_INVOKABLE void dismissCoachingHint();
    Q_INVOKABLE void showPreviousComment();
    Q_INVOKABLE void showCurrentComment();
    Q_INVOKABLE void toggleCommentView();

    // Settings
    Q_INVOKABLE void selectTable(const QString &tableKey);
    Q_INVOKABLE void selectTableByIndex(int index);
    Q_INVOKABLE void selectEngineKind(const QString &kind);
    Q_INVOKABLE void setSoundEnabled(bool v);
    Q_INVOKABLE void setTableAnimations(bool v);
    Q_INVOKABLE void setShowCoordinates(bool v);
    Q_INVOKABLE void setShowLegalHints(bool v);
    Q_INVOKABLE void setMoveCommentary(bool v);
    Q_INVOKABLE void setCoachingHints(bool v);
    Q_INVOKABLE void toggleZenMode();
    Q_INVOKABLE QString exportPgn() const;
    Q_INVOKABLE void copyPgnToClipboard();
    Q_INVOKABLE void copyFenToClipboard();

    // Headless CLI queries (for `reti inspect`, `reti export`, `reti legal`)
    QVariantMap inspectSnapshot() const;

signals:
    void stateChanged();
    void boardChanged();
    void commentaryChanged();
    void clockChanged();
    void settingsChanged();
    void paletteChanged();
    void ascentChanged();
    void overlayChanged();
    void requestResignConfirm();
    void animationSkipped();
    void toastRequested(const QString &message);

private:
    struct HistoryNode {
        reti::BoardState board;
        std::optional<reti::ChessMove> move;
        std::string uci;
        std::string san;
        int64_t whiteTimeMs = 0;
        int64_t blackTimeMs = 0;
    };

    void startNewGameInternal(reti::GameMode mode, reti::Side humanSide, reti::Difficulty diff,
                              reti::ClockPreset clock, const std::string &initialFen,
                              const QString &studyLabel, bool persist, int ascentRungElo);
    void attemptMove(int from, int to, const std::vector<reti::ChessMove> &matching, bool animateGlide);
    void commitMove(const reti::ChessMove &move, bool animateGlide);
    void handlePuzzleHumanMove(const reti::ChessMove &move, bool animateGlide);
    void applyPuzzleStepMove(const reti::ChessMove &move, bool animateGlide, reti::CaptureAnimStyle *outStyle);
    void scheduleCommentary(const reti::BoardState &before, const reti::ChessMove &move,
                            const reti::BoardState &after, const std::string &san,
                            const QString &moveTag, const std::vector<std::string> &ucis,
                            const std::string &initialFen, reti::GameOutcome outcome,
                            const QString &studyLabel, bool stayOnHumanMove);
    void recomputeCurrentCommentary();
    void maybeTriggerEngineMove(reti::CaptureAnimStyle afterCaptureStyle);
    void recordGameOutcome(reti::GameOutcome outcome, int64_t endDelayMs);
    void triggerGameEndOverlay(reti::GameOutcome outcome);
    void triggerAscentCeremony(const reti::AscentRunState &finishedRun);
    QString buildCommentTag(reti::Side mover, const std::string &san) const;
    QString playerLabelFor(reti::Side side) const;
    void clearTransientTurnSignals();
    void cancelAsyncWorkers();
    void tickClock();
    void loadState();
    void saveState() const;
    QString defaultStatePath() const;

    struct LifeGuard {
        std::mutex mu;
        bool alive = true;
    };

    Theme *omarchyTheme_ = nullptr;
    QString stateFilePath_;
    std::shared_ptr<LifeGuard> life_ = std::make_shared<LifeGuard>();
    std::unique_ptr<reti::SoundEngine> sound_;
    std::shared_ptr<reti::Maia3Runner> maia3_;

    // Settings
    reti::TableId activeTable_ = reti::TableId::Ronin;
    bool useMaia3_ = false;
    bool soundEnabled_ = true;
    bool tableAnimations_ = true;
    bool showCoordinates_ = true;
    bool showLegalHints_ = true;
    bool moveCommentary_ = true;
    bool coachingHints_ = false;
    bool zenMode_ = false;
    bool manualFlip_ = false;

    // Live game state
    std::string initialFen_ = reti::BoardState::INITIAL_FEN;
    reti::BoardState initialBoard_ = reti::BoardState::initial();
    reti::BoardState board_ = reti::BoardState::initial();
    std::vector<HistoryNode> history_;
    reti::GameMode mode_ = reti::GameMode::VsComputer;
    reti::Side humanSide_ = reti::Side::White;
    QString lastSidePref_ = "white";
    reti::Difficulty difficulty_ = reti::Difficulty::Casual;
    reti::ClockPreset clockPreset_ = reti::ClockPreset::Untimed;
    int64_t whiteTimeMs_ = 0;
    int64_t blackTimeMs_ = 0;
    int64_t lastLowTickSec_ = -1;
    reti::GameOutcome outcome_ = reti::GameOutcome::InProgress;
    int selectedSquare_ = reti::SQ_NONE;
    std::vector<reti::ChessMove> legalFromSelected_;
    std::optional<reti::ChessMove> lastMove_;
    MoveAnimSnapshot lastAnim_;
    int animCounter_ = 0;
    int boardRevision_ = 0;
    int pendingPromoFrom_ = reti::SQ_NONE;
    int pendingPromoTo_ = reti::SQ_NONE;
    bool isEngineThinking_ = false;
    std::vector<std::string> uciHistory_;
    std::vector<std::string> sanHistory_;
    QString openingWhisper_;
    QString studyLabel_;
    reti::MaterialBalance material_;

    // Keyboard cursor & algebraic preview
    int cursorSquare_ = reti::SQ_E2;
    bool cursorVisible_ = false;
    int algPreviewFrom_ = reti::SQ_NONE;
    int algPreviewTo_ = reti::SQ_NONE;

    // Commentary & Coaching Hint
    QString moveComment_;
    QString moveCommentTag_;
    QString previousMoveComment_;
    QString previousMoveCommentTag_;
    QString whiteComment_;
    QString whiteCommentTag_;
    QString blackComment_;
    QString blackCommentTag_;
    std::optional<reti::Side> lastCommentSide_;
    bool viewingPreviousComment_ = false;
    bool hasCoachingHint_ = false;
    bool isHintThinking_ = false;
    int hintFrom_ = reti::SQ_NONE;
    int hintTo_ = reti::SQ_NONE;
    QString hintSan_;
    QString hintExplanation_;
    int requestedHintPly_ = -1;
    bool lastHumanFollowedHint_ = false;

    // Ascent
    std::optional<reti::AscentRunState> ascentRun_;
    reti::AscentRecord ascentRecord_;
    int activeAscentRungElo_ = 0;
    std::vector<int> currentAscentCpLosses_;
    int ascentEvalGeneration_ = 0;

    // Puzzles
    std::optional<reti::ChessPuzzle> activePuzzle_;
    int puzzleStepIndex_ = 0;
    bool puzzleSolved_ = false;
    int puzzleHintSquare_ = reti::SQ_NONE;
    QString puzzleHintText_;
    QString puzzleHintTag_;
    std::set<std::string> solvedPuzzleIds_;

    // Overlays
    bool gameEndOverlayVisible_ = false;
    QVariantMap gameEndOverlayData_;
    int gameEndNonce_ = 0;
    bool ascentCeremonyVisible_ = false;
    QVariantMap ascentCeremonyData_;
    int ceremonyNonce_ = 0;

    // Async generation counters & timers (never block the GUI thread!)
    std::shared_ptr<std::atomic<bool>> engineCancel_;
    int engineGen_ = 0;
    int commentaryGen_ = 0;
    int hintGen_ = 0;
    QTimer clockTimer_;
    QTimer pacingTimer_;
    QTimer gameEndDelayTimer_;
    QTimer puzzleReplyTimer_;
    std::optional<reti::ChessMove> pendingEngineMove_;
    int pendingEngineGen_ = 0;
    bool engineMoveReady_ = false;
    bool pacingDone_ = false;
    reti::GameOutcome pendingGameEndOutcome_ = reti::GameOutcome::InProgress;
    bool pendingGameEndIsAscentCeremony_ = false;
};
