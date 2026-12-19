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
import com.reti.app.ui.RetiScreen

class MainActivity : ComponentActivity() {

    private val viewModel: RetiViewModel by viewModels()
    private val appIconController: AppIconController by lazy { AndroidAppIconController(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val controller = viewModel.controller

        setContent {
            val ui by controller.ui.collectAsState()
            val activeSet = ChessSets.of(ui.settings.activeSet)

            LaunchedEffect(activeSet.isDark) {
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.isAppearanceLightStatusBars = !activeSet.isDark
                insetsController.isAppearanceLightNavigationBars = !activeSet.isDark
            }

            RetiTheme(chessSet = activeSet) {
                RetiScreen(
                    ui = ui,
                    appVersion = BuildConfig.VERSION_NAME,
                    onSquareTap = controller::onSquareTap,
                    onPiecePickup = controller::onPiecePickup,
                    onDragMove = controller::onDragMoveAttempt,
                    onPromotionSelect = controller::onPromotionSelect,
                    onPromotionDismiss = controller::onPromotionDismiss,
                    onSkipCaptureAnimation = controller::skipActiveCaptureAnimation,
                    onOpenSheet = controller::openSheet,
                    onCloseSheet = controller::closeSheet,
                    onStartGame = { mode, side, diff, clock ->
                        controller.startNewGame(mode, side, diff, clock)
                    },
                    onSelectSet = controller::selectChessSet,
                    onSelectEngine = controller::selectEngineKind,
                    onSoundChange = controller::setSoundEnabled,
                    onHapticsChange = controller::setHapticsEnabled,
                    onTableAnimationsChange = controller::setTableAnimations,
                    onCoordsChange = controller::setShowCoordinates,
                    onHintsChange = controller::setShowLegalHints,
                    onCommentaryChange = controller::setMoveCommentary,
                    onCoachingHintsChange = controller::setCoachingHints,
                    onToggleZen = controller::toggleZenMode,
                    onMatchIconChange = controller::setMatchAppIcon,
                    onUndo = controller::undoMove,
                    onKingLongPressFeedback = controller::onKingLongPressFeedback,
                    onResignGame = controller::resignCurrentGame,
                    onQuickPlay = controller::quickRestartLastMode,
                    onRematch = controller::rematchSwapColors,
                    onPlayRetiStudy = controller::startReti1921Study,
                    onStartAscent = controller::startAscent,
                    onNextAscentRung = controller::launchNextAscentRungOrOpenSheet,
                    onReplayAscent = controller::replayAscentSameSetup,
                    onEndAscent = controller::endAscentRun,
                    onReplayCeremony = controller::replayAscentCeremony,
                    onDismissCeremony = controller::dismissAscentCeremony,
                    onDismissGameEnd = controller::dismissGameEndAnimation,
                    onStartPuzzle = controller::startPuzzle,
                    onStartNextPuzzle = controller::startNextPuzzle,
                    onPuzzleHint = controller::requestPuzzleHint,
                    onRetryPuzzle = controller::retryCurrentPuzzle,
                    onCoachingHint = controller::requestCoachingHint,
                    onShowPreviousComment = controller::showPreviousComment,
                    onShowCurrentComment = controller::showCurrentComment,
                    onToggleCommentView = controller::toggleCommentView,
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        val settings = viewModel.controller.ui.value.settings
        appIconController.syncLauncherIcon(settings.activeSet, settings.matchAppIcon)
    }
}
