package com.reti.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import com.reti.app.platform.AndroidAppIconController
import com.reti.app.theme.AppIconController
import com.reti.app.theme.ChessSets
import com.reti.app.theme.RetiTheme
import com.reti.app.ui.GameViewModel
import com.reti.app.ui.RetiScreen

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()
    private val appIconController: AppIconController by lazy { AndroidAppIconController(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val ui by viewModel.ui.collectAsState()
            val activeSet = ChessSets.of(ui.settings.activeSet)

            LaunchedEffect(activeSet.isDark) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !activeSet.isDark
                controller.isAppearanceLightNavigationBars = !activeSet.isDark
            }

            RetiTheme(chessSet = activeSet) {
                RetiScreen(
                    ui = ui,
                    appVersion = BuildConfig.VERSION_NAME,
                    onSquareTap = viewModel::onSquareTap,
                    onPiecePickup = viewModel::onPiecePickup,
                    onDragMove = viewModel::onDragMoveAttempt,
                    onPromotionSelect = viewModel::onPromotionSelect,
                    onPromotionDismiss = viewModel::onPromotionDismiss,
                    onOpenSheet = viewModel::openSheet,
                    onCloseSheet = viewModel::closeSheet,
                    onStartGame = { mode, side, diff, clock ->
                        viewModel.startNewGame(mode, side, diff, clock)
                    },
                    onSelectSet = viewModel::selectChessSet,
                    onSelectEngine = viewModel::selectEngineKind,
                    onSoundChange = viewModel::setSoundEnabled,
                    onHapticsChange = viewModel::setHapticsEnabled,
                    onCoordsChange = viewModel::setShowCoordinates,
                    onHintsChange = viewModel::setShowLegalHints,
                    onCommentaryChange = viewModel::setMoveCommentary,
                    onCoachingHintsChange = viewModel::setCoachingHints,
                    onToggleZen = viewModel::toggleZenMode,
                    onMatchIconChange = viewModel::setMatchAppIcon,
                    onUndo = viewModel::undoMove,
                    onKingLongPressFeedback = viewModel::onKingLongPressFeedback,
                    onResignGame = viewModel::resignCurrentGame,
                    onQuickPlay = viewModel::quickRestartLastMode,
                    onRematch = viewModel::rematchSwapColors,
                    onPlayRetiStudy = viewModel::startReti1921Study,
                    onStartTournament = viewModel::startTournament,
                    onLaunchTournamentMatch = viewModel::launchTournamentMatch,
                    onNextTournamentMatch = viewModel::launchNextTournamentMatchOrOpenSheet,
                    onReplayTournament = viewModel::replayTournamentSameRoster,
                    onEndTournament = viewModel::endTournament,
                    onReplayCeremony = viewModel::replayTournamentCeremony,
                    onDismissCeremony = viewModel::dismissTournamentCeremony,
                    onDismissGameEnd = viewModel::dismissGameEndAnimation,
                    onStartPuzzle = viewModel::startPuzzle,
                    onStartNextPuzzle = viewModel::startNextPuzzle,
                    onPuzzleHint = viewModel::requestPuzzleHint,
                    onRetryPuzzle = viewModel::retryCurrentPuzzle,
                    onCoachingHint = viewModel::requestCoachingHint,
                    onShowPreviousComment = viewModel::showPreviousComment,
                    onShowCurrentComment = viewModel::showCurrentComment,
                    onToggleCommentView = viewModel::toggleCommentView,
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        val settings = viewModel.ui.value.settings
        appIconController.syncLauncherIcon(settings.activeSet, settings.matchAppIcon)
    }
}
