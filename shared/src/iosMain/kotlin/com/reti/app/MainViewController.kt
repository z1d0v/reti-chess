package com.reti.app

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import com.reti.app.data.RetiGameStore
import com.reti.app.platform.BridgedIosMaiaModelRunner
import com.reti.app.platform.IosAppIconController
import com.reti.app.platform.IosHapticsController
import com.reti.app.platform.IosKeyValueStorage
import com.reti.app.platform.IosMaiaBridge
import com.reti.app.platform.IosSoundPlayer
import com.reti.app.theme.ChessSets
import com.reti.app.theme.RetiTheme
import com.reti.app.ui.RetiGameController
import com.reti.app.ui.RetiScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import platform.UIKit.UIViewController

/**
 * Primary Compose Multiplatform iOS entry point embedded inside SwiftUI `ContentView`.
 *
 * @param appVersion Human-readable app version shown in Settings -> About (from `CFBundleShortVersionString`).
 * @param maiaBridge Optional Swift CoreML / ONNX Maia-3 inference backend (falls back to Kotlin engine if null).
 * @param onDarkThemeChanged Invoked whenever the active table flips between dark and light palettes so SwiftUI can
 *        update the iOS status bar style cleanly.
 */
fun MainViewController(
    appVersion: String,
    maiaBridge: IosMaiaBridge? = null,
    onDarkThemeChanged: ((Boolean) -> Unit)? = null,
): UIViewController = ComposeUIViewController {
    val controllerScope = remember { CoroutineScope(SupervisorJob() + Dispatchers.Main) }
    val haptics = remember { IosHapticsController() }
    val iconController = remember { IosAppIconController() }
    val controller = remember {
        RetiGameController(
            scope = controllerScope,
            store = RetiGameStore(IosKeyValueStorage()),
            soundEngine = IosSoundPlayer(),
            haptics = haptics,
            maiaModelRunner = BridgedIosMaiaModelRunner(maiaBridge),
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            controller.dispose()
            haptics.dispose()
            controllerScope.cancel()
        }
    }

    val ui by controller.ui.collectAsState()
    val activeSet = ChessSets.of(ui.settings.activeSet)

    LaunchedEffect(activeSet.isDark) {
        onDarkThemeChanged?.invoke(activeSet.isDark)
    }

    LaunchedEffect(ui.settings.activeSet, ui.settings.matchAppIcon) {
        iconController.syncLauncherIcon(ui.settings.activeSet, ui.settings.matchAppIcon)
    }

    RetiTheme(chessSet = activeSet) {
        RetiScreen(
            ui = ui,
            appVersion = appVersion,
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
