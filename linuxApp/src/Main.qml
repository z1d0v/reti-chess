import QtQuick
import QtQuick.Controls
import QtQuick.Controls.Material
import QtQuick.Layouts
import Reti 1.0

ApplicationWindow {
    id: win
    width: 1120
    height: 740
    minimumWidth: 520
    minimumHeight: 620
    visible: true
    title: "Reti"
    color: pal.bg

    readonly property var pal: backend.palette
    readonly property bool wideLayout: win.width >= 860
    readonly property bool rightToLeft: Qt.application.layoutDirection === Qt.RightToLeft
    readonly property int cornerRadius: Math.max(10, Math.min(14, theme.radius + 6))
    readonly property int smallRadius: Math.max(7, Math.min(10, theme.radius + 4))
    readonly property bool modalOpen: playHubDialog.visible || ascentDialog.visible || settingsDialog.visible || shortcutsDialog.visible || resignDialog.visible || endAscentDialog.visible

    Material.theme: pal.isDark ? Material.Dark : Material.Light
    Material.accent: pal.accent
    Material.background: pal.bg
    Material.foreground: pal.ink

    Connections {
        target: backend
        function onRequestResignConfirm() {
            if (backend.canResign) resignDialog.open()
        }
    }

    // Keyboard-first Omarchy controls (1–6 table switching kept silently bound)
    Shortcut { sequence: "1"; enabled: !win.modalOpen; onActivated: backend.selectTableByIndex(0) }
    Shortcut { sequence: "2"; enabled: !win.modalOpen; onActivated: backend.selectTableByIndex(1) }
    Shortcut { sequence: "3"; enabled: !win.modalOpen; onActivated: backend.selectTableByIndex(2) }
    Shortcut { sequence: "4"; enabled: !win.modalOpen; onActivated: backend.selectTableByIndex(3) }
    Shortcut { sequence: "5"; enabled: !win.modalOpen; onActivated: backend.selectTableByIndex(4) }
    Shortcut { sequence: "6"; enabled: !win.modalOpen; onActivated: backend.selectTableByIndex(5) }
    Shortcut { sequence: "N"; enabled: !win.modalOpen; onActivated: playHubDialog.open() }
    Shortcut { sequence: "A"; enabled: !win.modalOpen; onActivated: ascentDialog.open() }
    Shortcut { sequence: "Ctrl+N"; enabled: !win.modalOpen; onActivated: backend.quickRestartLastMode() }
    Shortcut { sequence: "H"; enabled: !win.modalOpen; onActivated: backend.requestCoachingHint() }
    Shortcut { sequences: [StandardKey.Undo]; enabled: !win.modalOpen && backend.canUndo; onActivated: backend.undoMove() }
    Shortcut { sequence: "F"; enabled: !win.modalOpen; onActivated: backend.toggleFlipBoard() }
    Shortcut { sequence: "Tab"; enabled: !win.modalOpen; onActivated: backend.toggleZenMode() }
    Shortcut { sequence: ","; enabled: !win.modalOpen; onActivated: settingsDialog.open() }
    Shortcut { sequence: "Ctrl+,"; enabled: !win.modalOpen; onActivated: settingsDialog.open() }
    Shortcut { sequence: "?"; enabled: !win.modalOpen; onActivated: shortcutsDialog.open() }
    Shortcut { sequence: "F1"; enabled: !win.modalOpen; onActivated: shortcutsDialog.open() }
    Shortcut { sequence: "Left"; enabled: !win.modalOpen; onActivated: backend.moveCursor(-1, 0) }
    Shortcut { sequence: "Right"; enabled: !win.modalOpen; onActivated: backend.moveCursor(1, 0) }
    Shortcut { sequence: "Up"; enabled: !win.modalOpen; onActivated: backend.moveCursor(0, -1) }
    Shortcut { sequence: "Down"; enabled: !win.modalOpen; onActivated: backend.moveCursor(0, 1) }
    Shortcut { sequence: "["; enabled: !win.modalOpen; onActivated: backend.showPreviousComment() }
    Shortcut { sequence: "]"; enabled: !win.modalOpen; onActivated: backend.showCurrentComment() }
    Shortcut {
        sequence: "Space"
        enabled: !win.modalOpen
        onActivated: {
            if (backend.ascentCeremonyVisible) { backend.dismissAscentCeremony(); return }
            if (backend.gameEndOverlayVisible) { backend.dismissGameEndOverlay(); return }
            if (boardView.isCustomCaptureRunning()) { backend.skipActiveCaptureAnimation(); return }
            backend.activateCursor()
        }
    }
    Shortcut {
        sequence: "Return"
        enabled: !win.modalOpen
        onActivated: {
            if (backend.ascentCeremonyVisible) { backend.dismissAscentCeremony(); return }
            if (backend.gameEndOverlayVisible) { backend.dismissGameEndOverlay(); return }
            if (boardView.isCustomCaptureRunning()) { backend.skipActiveCaptureAnimation(); return }
            backend.activateCursor()
        }
    }
    Shortcut {
        sequence: "Escape"
        enabled: true
        onActivated: {
            if (shortcutsDialog.opened) { shortcutsDialog.close(); return }
            if (playHubDialog.opened) { playHubDialog.close(); return }
            if (ascentDialog.opened) { ascentDialog.close(); return }
            if (settingsDialog.opened) { settingsDialog.close(); return }
            if (resignDialog.opened) { resignDialog.close(); return }
            if (endAscentDialog.opened) { endAscentDialog.close(); return }
            if (backend.ascentCeremonyVisible) { backend.dismissAscentCeremony(); return }
            if (backend.gameEndOverlayVisible) { backend.dismissGameEndOverlay(); return }
            if (backend.zenMode) { backend.toggleZenMode(); return }
            backend.clearSelection()
        }
    }
    Shortcut { sequence: "Q"; enabled: !win.modalOpen; onActivated: Qt.quit() }
    Shortcut { sequence: "Ctrl+Q"; onActivated: Qt.quit() }

    // Reusable mobile-faithful footer action button (icon + crisp 10px mono label)
    component FooterActionButton: Rectangle {
        id: fab
        property string iconName: ""
        property string label: ""
        property bool activeAccent: false
        property bool showBadgeDot: false
        property bool actionEnabled: true
        property string tooltipText: ""
        signal clicked()
        signal rightClicked()

        implicitWidth: Math.max(46, fabCol.implicitWidth + 12)
        Layout.preferredHeight: 42
        radius: win.smallRadius
        color: fabArea.containsMouse && fab.actionEnabled ? pal.surfaceElev : "transparent"

        ColumnLayout {
            id: fabCol
            anchors.centerIn: parent
            spacing: 2

            Item {
                Layout.alignment: Qt.AlignHCenter
                Layout.preferredWidth: 18
                Layout.preferredHeight: 18

                RetiIconItem {
                    anchors.fill: parent
                    iconName: fab.iconName
                    color: !fab.actionEnabled
                               ? pal.mutedDim
                               : (fab.activeAccent ? pal.accent : (fabArea.containsMouse ? pal.ink : pal.inkSoft))
                    strokeWidth: 1.8
                }

                Rectangle {
                    visible: fab.showBadgeDot
                    anchors.top: parent.top
                    anchors.right: parent.right
                    anchors.topMargin: -2
                    anchors.rightMargin: -3
                    width: 6
                    height: 6
                    radius: 3
                    color: pal.accent
                }
            }

            Label {
                Layout.alignment: Qt.AlignHCenter
                text: fab.label
                font.family: "JetBrains Mono"
                font.pixelSize: 10
                font.weight: fab.activeAccent ? Font.DemiBold : Font.Medium
                color: !fab.actionEnabled
                           ? pal.mutedDim
                           : (fab.activeAccent ? pal.accent : pal.muted)
            }
        }

        MouseArea {
            id: fabArea
            anchors.fill: parent
            enabled: fab.actionEnabled
            hoverEnabled: true
            acceptedButtons: Qt.LeftButton | Qt.RightButton
            cursorShape: fab.actionEnabled ? Qt.PointingHandCursor : Qt.ArrowCursor
            onClicked: function(mouse) {
                if (mouse.button === Qt.RightButton) fab.rightClicked()
                else fab.clicked()
            }
            onPressAndHold: fab.rightClicked()
        }

        ToolTip.visible: fabArea.containsMouse && fab.tooltipText.length > 0
        ToolTip.text: fab.tooltipText
    }

    // Reusable accent-washed `+ Play` pill (matches mobile RetiFooterBar)
    component PlayPillButton: Rectangle {
        id: playPill
        Layout.preferredHeight: 38
        implicitWidth: pillRow.implicitWidth + 24
        radius: 19
        color: pillArea.containsMouse ? pal.accent : pal.accentWash
        border.width: 1
        border.color: pillArea.containsMouse ? pal.accent : pal.accentHairline

        RowLayout {
            id: pillRow
            anchors.centerIn: parent
            spacing: 6

            RetiIconItem {
                Layout.preferredWidth: 15
                Layout.preferredHeight: 15
                iconName: "add"
                color: pillArea.containsMouse ? pal.onAccent : pal.accent
                strokeWidth: 2.1
            }

            Label {
                text: qsTr("Play")
                font.pixelSize: 13
                font.weight: Font.DemiBold
                color: pillArea.containsMouse ? pal.onAccent : pal.accent
            }
        }

        MouseArea {
            id: pillArea
            anchors.fill: parent
            hoverEnabled: true
            acceptedButtons: Qt.LeftButton | Qt.RightButton
            cursorShape: Qt.PointingHandCursor
            onClicked: function(mouse) {
                if (mouse.button === Qt.RightButton) backend.quickRestartLastMode()
                else playHubDialog.open()
            }
            onPressAndHold: backend.quickRestartLastMode()
        }

        ToolTip.visible: pillArea.containsMouse
        ToolTip.text: qsTr("Play hub (N) · Right-click for quick rematch")
    }

    // Reusable 3-Band Pixel-Locked Commentary / Hint / GameOver / PuzzleSolved Component
    component CommentaryOrBannerCard: Item {
        id: commCard
        property bool framed: true
        implicitHeight: (backend.isGameOver || (backend.isPuzzleMode && backend.puzzleSolved))
                            ? Math.max(118, statusBanner.implicitHeight)
                            : (commCard.framed ? 156 : 128)

        // Game-over or Puzzle-solved inline banner
        Rectangle {
            id: statusBanner
            visible: backend.isGameOver || (backend.isPuzzleMode && backend.puzzleSolved)
            anchors.fill: parent
            implicitHeight: bannerLayout.implicitHeight + 28
            radius: commCard.framed ? win.cornerRadius : 12
            color: pal.surfaceElev
            border.width: 1
            border.color: pal.accentHairline

            ColumnLayout {
                id: bannerLayout
                anchors.left: parent.left
                anchors.right: parent.right
                anchors.verticalCenter: parent.verticalCenter
                anchors.margins: 14
                spacing: 8

                RowLayout {
                    Layout.fillWidth: true
                    spacing: 10

                    ColumnLayout {
                        Layout.fillWidth: true
                        spacing: 2
                        Label {
                            Layout.fillWidth: true
                            text: backend.isPuzzleMode
                                      ? (qsTr("Solved") + " · " + backend.puzzleTitle)
                                      : backend.outcomeTitle
                            font.pixelSize: 15
                            font.weight: Font.DemiBold
                            color: pal.accent
                            elide: Text.ElideRight
                        }
                        Label {
                            Layout.fillWidth: true
                            visible: !backend.isPuzzleMode
                            text: backend.outcomeSubtitle
                            font.pixelSize: 12
                            color: pal.muted
                            elide: Text.ElideRight
                        }
                    }

                    RowLayout {
                        spacing: 6

                        Rectangle {
                            id: retryPill
                            visible: backend.isPuzzleMode
                            Layout.preferredHeight: 30
                            implicitWidth: retryLbl.implicitWidth + 18
                            radius: 8
                            color: retryArea.containsMouse ? pal.surfacePressed : pal.surface
                            border.width: 1
                            border.color: pal.hairline
                            Label {
                                id: retryLbl
                                anchors.centerIn: parent
                                text: qsTr("Retry")
                                font.pixelSize: 12
                                font.weight: Font.Medium
                                color: pal.ink
                            }
                            MouseArea {
                                id: retryArea
                                anchors.fill: parent
                                hoverEnabled: true
                                cursorShape: Qt.PointingHandCursor
                                onClicked: backend.retryCurrentPuzzle()
                            }
                        }

                        Rectangle {
                            id: primaryCta
                            Layout.preferredHeight: 30
                            implicitWidth: ctaRow.implicitWidth + 20
                            radius: 8
                            color: ctaArea.containsMouse ? pal.accentBright : pal.accent

                            RowLayout {
                                id: ctaRow
                                anchors.centerIn: parent
                                spacing: 5
                                RetiIconItem {
                                    Layout.preferredWidth: 13
                                    Layout.preferredHeight: 13
                                    iconName: backend.isPuzzleMode
                                                  ? "next"
                                                  : (backend.isAscentGame ? "ascent" : "rematch")
                                    color: pal.onAccent
                                    strokeWidth: 2.0
                                }
                                Label {
                                    text: backend.isPuzzleMode
                                              ? qsTr("Next puzzle")
                                              : (backend.isAscentGame
                                                     ? (backend.ascentFinished
                                                            ? qsTr("Run summary")
                                                            : (qsTr("Climb") + " · " + backend.ascentCurrentRungElo))
                                                     : qsTr("Rematch"))
                                    font.pixelSize: 12
                                    font.weight: Font.DemiBold
                                    color: pal.onAccent
                                }
                            }
                            MouseArea {
                                id: ctaArea
                                anchors.fill: parent
                                hoverEnabled: true
                                cursorShape: Qt.PointingHandCursor
                                onClicked: {
                                    if (backend.isPuzzleMode) backend.startNextPuzzle()
                                    else if (backend.isAscentGame && backend.ascentFinished) ascentDialog.open()
                                    else if (backend.isAscentGame) backend.launchNextAscentRung()
                                    else backend.rematchSwapColors()
                                }
                            }
                        }
                    }
                }

                Label {
                    Layout.fillWidth: true
                    visible: backend.isPuzzleMode || backend.displayComment.length > 0
                    text: backend.isPuzzleMode ? backend.puzzleSolvedNote : backend.displayComment
                    font.pixelSize: 13
                    lineHeight: 1.38
                    color: pal.inkSoft
                    wrapMode: Text.Wrap
                    maximumLineCount: 3
                    elide: Text.ElideRight
                }
            }
        }

        // Pixel-locked 3-band Move Commentary / Coaching Hint card
        Rectangle {
            visible: !backend.isGameOver && !(backend.isPuzzleMode && backend.puzzleSolved)
            anchors.fill: parent
            radius: commCard.framed ? win.cornerRadius : 0
            color: commCard.framed ? pal.surfaceElev : "transparent"
            border.width: commCard.framed ? 1 : 0
            border.color: backend.hasCoachingHint ? pal.accentHairline : pal.hairline

            WheelHandler {
                enabled: backend.canSwipeToPreviousComment
                onWheel: function(event) {
                    if (event.angleDelta.y > 0 || event.angleDelta.x > 0) backend.showPreviousComment()
                    else if (event.angleDelta.y < 0 || event.angleDelta.x < 0) backend.showCurrentComment()
                }
            }

            ColumnLayout {
                anchors.fill: parent
                anchors.leftMargin: commCard.framed ? 16 : 8
                anchors.rightMargin: commCard.framed ? 16 : 8
                anchors.topMargin: commCard.framed ? 14 : 4
                anchors.bottomMargin: commCard.framed ? 12 : 4
                spacing: 4

                // Band 1: fixed 18px context tag
                Item {
                    Layout.fillWidth: true
                    Layout.preferredHeight: 18
                    Label {
                        objectName: commCard.framed ? "commentTag" : ""
                        anchors.centerIn: parent
                        width: parent.width
                        horizontalAlignment: Text.AlignHCenter
                        text: backend.displayCommentTag.length > 0
                                  ? backend.displayCommentTag
                                  : (backend.openingWhisper.length > 0 ? backend.openingWhisper : "")
                        font.family: "JetBrains Mono"
                        font.pixelSize: 11
                        font.weight: backend.displayCommentAccent ? Font.DemiBold : Font.Normal
                        color: backend.displayCommentAccent
                                   ? pal.accent
                                   : (backend.displayCommentTag.length > 0 ? pal.muted : pal.accent)
                        elide: Text.ElideRight
                    }
                }

                // Band 2: fixed 4-line commentary body (zero vertical bounce on real commentary)
                Item {
                    Layout.fillWidth: true
                    Layout.fillHeight: true
                    Label {
                        objectName: commCard.framed ? "commentBody" : ""
                        anchors.top: (backend.displayComment.length > 0 || backend.displayCommentTag.length > 0) ? parent.top : undefined
                        anchors.verticalCenter: (backend.displayComment.length === 0 && backend.displayCommentTag.length === 0) ? parent.verticalCenter : undefined
                        anchors.left: parent.left
                        anchors.right: parent.right
                        text: backend.displayComment.length > 0
                                  ? backend.displayComment
                                  : (backend.openingWhisper.length > 0
                                         ? backend.openingWhisper
                                         : qsTr("Make your opening move."))
                        font.pixelSize: 13
                        lineHeight: 1.40
                        color: backend.displayComment.length > 0 ? pal.inkSoft : pal.muted
                        horizontalAlignment: Text.AlignHCenter
                        wrapMode: Text.Wrap
                        maximumLineCount: 4
                        elide: Text.ElideRight
                    }
                }

                // Band 3: permanently reserved 22px timeline indicator (`‹ Previous  ● ○  Latest ›`)
                Item {
                    Layout.fillWidth: true
                    Layout.preferredHeight: 22

                    RowLayout {
                        visible: backend.canSwipeToPreviousComment
                        anchors.fill: parent
                        spacing: 8

                        Item {
                            Layout.fillWidth: true
                            Layout.fillHeight: true
                            Label {
                                visible: !backend.viewingPreviousComment
                                anchors.right: parent.right
                                anchors.verticalCenter: parent.verticalCenter
                                text: "‹ " + qsTr("Previous")
                                font.family: "JetBrains Mono"
                                font.pixelSize: 11
                                font.weight: Font.Medium
                                color: pal.accent
                                MouseArea {
                                    anchors.fill: parent
                                    cursorShape: Qt.PointingHandCursor
                                    onClicked: backend.showPreviousComment()
                                }
                            }
                        }

                        Item {
                            implicitWidth: dotsRow.implicitWidth + 12
                            implicitHeight: 18
                            Row {
                                id: dotsRow
                                anchors.centerIn: parent
                                spacing: 6
                                Rectangle {
                                    width: 5; height: 5; radius: 3
                                    color: backend.viewingPreviousComment ? pal.accent : pal.mutedDim
                                }
                                Rectangle {
                                    width: 5; height: 5; radius: 3
                                    color: !backend.viewingPreviousComment ? pal.accent : pal.mutedDim
                                }
                            }
                            MouseArea {
                                anchors.fill: parent
                                cursorShape: Qt.PointingHandCursor
                                onClicked: backend.toggleCommentView()
                            }
                        }

                        Item {
                            Layout.fillWidth: true
                            Layout.fillHeight: true
                            Label {
                                visible: backend.viewingPreviousComment
                                anchors.left: parent.left
                                anchors.verticalCenter: parent.verticalCenter
                                text: qsTr("Latest") + " ›"
                                font.family: "JetBrains Mono"
                                font.pixelSize: 11
                                font.weight: Font.Medium
                                color: pal.accent
                                MouseArea {
                                    anchors.fill: parent
                                    cursorShape: Qt.PointingHandCursor
                                    onClicked: backend.showCurrentComment()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Item {
        anchors.fill: parent
        LayoutMirroring.enabled: win.rightToLeft
        LayoutMirroring.childrenInherit: true

        ColumnLayout {
            anchors.fill: parent
            spacing: 0

            // 1. QUIET STUDIO TOP HEADER (exact mobile simplicity — zero theme pill clutter)
            Rectangle {
                Layout.fillWidth: true
                Layout.preferredHeight: 46
                visible: !backend.zenMode
                color: pal.bg

                RowLayout {
                    anchors.fill: parent
                    anchors.leftMargin: 18
                    anchors.rightMargin: 14
                    spacing: 10

                    RowLayout {
                        spacing: 9
                        RetiMarkItem {
                            Layout.preferredWidth: 24
                            Layout.preferredHeight: 24
                            tableKey: backend.activeTable
                            themeSource: theme
                        }
                        Label {
                            text: "RETI"
                            font.pixelSize: 15
                            font.weight: Font.DemiBold
                            font.letterSpacing: 2.6
                            color: pal.ink
                        }
                    }

                    Item { Layout.fillWidth: true }

                    Label {
                        objectName: "modeTag"
                        text: backend.headerModeTag
                        font.family: "JetBrains Mono"
                        font.pixelSize: 12
                        color: pal.muted
                    }

                    RowLayout {
                        spacing: 2

                        Rectangle {
                            Layout.preferredWidth: 30
                            Layout.preferredHeight: 30
                            radius: win.smallRadius
                            color: helpBtnArea.containsMouse ? pal.surface : "transparent"

                            RetiIconItem {
                                anchors.centerIn: parent
                                width: 16
                                height: 16
                                iconName: "help"
                                color: helpBtnArea.containsMouse ? pal.ink : pal.muted
                                strokeWidth: 1.75
                            }
                            MouseArea {
                                id: helpBtnArea
                                anchors.fill: parent
                                hoverEnabled: true
                                cursorShape: Qt.PointingHandCursor
                                onClicked: shortcutsDialog.open()
                            }
                            ToolTip.visible: helpBtnArea.containsMouse
                            ToolTip.text: qsTr("Shortcuts (?)")
                        }

                        Rectangle {
                            Layout.preferredWidth: 30
                            Layout.preferredHeight: 30
                            radius: win.smallRadius
                            color: zenBtnArea.containsMouse ? pal.surface : "transparent"

                            RetiIconItem {
                                anchors.centerIn: parent
                                width: 16
                                height: 16
                                iconName: "zenEnter"
                                color: zenBtnArea.containsMouse ? pal.ink : pal.muted
                                strokeWidth: 1.75
                            }
                            MouseArea {
                                id: zenBtnArea
                                anchors.fill: parent
                                hoverEnabled: true
                                cursorShape: Qt.PointingHandCursor
                                onClicked: backend.toggleZenMode()
                            }
                            ToolTip.visible: zenBtnArea.containsMouse
                            ToolTip.text: qsTr("Zen mode (Tab)")
                        }
                    }
                }

                Rectangle {
                    anchors.left: parent.left
                    anchors.right: parent.right
                    anchors.bottom: parent.bottom
                    height: 1
                    color: pal.hairline
                }
            }

            // 2. ADAPTIVE WORKSPACE: Wide Studio (Board + 364px Companion) vs Narrow Mobile Column
            RowLayout {
                Layout.fillWidth: true
                Layout.fillHeight: true
                spacing: 0

                // PRIMARY BOARD STAGE
                Item {
                    Layout.fillWidth: true
                    Layout.fillHeight: true

                    ColumnLayout {
                        anchors.fill: parent
                        anchors.margins: backend.zenMode ? 12 : 16
                        spacing: 8

                        // Top Player Strip
                        Item {
                            Layout.fillWidth: true
                            Layout.preferredHeight: (!backend.zenMode || backend.isTimed) ? 28 : 0
                            visible: !backend.zenMode || backend.isTimed

                            RowLayout {
                                width: boardFrame.width
                                height: parent.height
                                anchors.horizontalCenter: parent.horizontalCenter
                                spacing: 8

                                Rectangle {
                                    Layout.preferredWidth: 7
                                    Layout.preferredHeight: 7
                                    radius: 4
                                    color: backend.topPlayerActive ? pal.accent : pal.mutedDim
                                }
                                Label {
                                    text: backend.topPlayerThinking
                                              ? (backend.topPlayerLabel + " · …")
                                              : backend.topPlayerLabel
                                    font.pixelSize: 13
                                    font.weight: backend.topPlayerActive ? Font.DemiBold : Font.Normal
                                    color: backend.topPlayerActive ? pal.ink : pal.muted
                                }
                                Row {
                                    spacing: -3
                                    visible: !backend.zenMode
                                    Repeater {
                                        model: backend.topCaptured
                                        delegate: PieceGlyphItem {
                                            required property string modelData
                                            width: 17
                                            height: 17
                                            pieceType: modelData
                                            isWhite: !backend.boardFlipped
                                            tableKey: backend.activeTable
                                            themeSource: theme
                                        }
                                    }
                                }
                                Label {
                                    visible: !backend.zenMode && backend.topMaterialLead > 0
                                    text: "+" + backend.topMaterialLead
                                    font.family: "JetBrains Mono"
                                    font.pixelSize: 12
                                    color: pal.muted
                                }
                                Item { Layout.fillWidth: true }
                                Label {
                                    visible: backend.isTimed
                                    text: backend.topClockText
                                    font.family: "JetBrains Mono"
                                    font.pixelSize: 16
                                    font.weight: Font.Medium
                                    color: backend.topPlayerActive ? pal.ink : pal.muted
                                }
                            }
                        }

                        // Optical-center Square Board Container
                        Item {
                            id: boardArea
                            Layout.fillWidth: true
                            Layout.fillHeight: true

                            readonly property real boardSide: Math.max(240, Math.floor(Math.min(width, height)))

                            Rectangle {
                                id: boardFrame
                                width: boardArea.boardSide
                                height: boardArea.boardSide
                                anchors.centerIn: parent
                                color: pal.boardBorder
                                radius: Math.min(4, theme.radius)

                                ChessBoardItem {
                                    id: boardView
                                    objectName: "chessBoard"
                                    anchors.fill: parent
                                    gameBackend: backend
                                }

                                // Inline Pawn Promotion Popover
                                Rectangle {
                                    visible: backend.hasPendingPromotion
                                    anchors.centerIn: parent
                                    width: 248
                                    height: 82
                                    radius: win.cornerRadius
                                    color: pal.surfaceElev
                                    border.width: 1
                                    border.color: pal.accentHairline

                                    RowLayout {
                                        anchors.fill: parent
                                        anchors.margins: 10
                                        spacing: 8
                                        Repeater {
                                            model: ["queen", "rook", "bishop", "knight"]
                                            delegate: Rectangle {
                                                required property string modelData
                                                Layout.fillWidth: true
                                                Layout.fillHeight: true
                                                radius: win.smallRadius
                                                color: promoArea.containsMouse ? pal.accentWash : pal.surface
                                                border.width: 1
                                                border.color: promoArea.containsMouse ? pal.accent : pal.hairline

                                                PieceGlyphItem {
                                                    anchors.centerIn: parent
                                                    width: 44
                                                    height: 44
                                                    pieceType: modelData
                                                    isWhite: backend.pendingPromotionIsWhite
                                                    tableKey: backend.activeTable
                                                    themeSource: theme
                                                }
                                                MouseArea {
                                                    id: promoArea
                                                    anchors.fill: parent
                                                    hoverEnabled: true
                                                    cursorShape: Qt.PointingHandCursor
                                                    onClicked: backend.selectPromotion(modelData)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Bottom Player Strip
                        Item {
                            Layout.fillWidth: true
                            Layout.preferredHeight: (!backend.zenMode || backend.isTimed) ? 28 : 0
                            visible: !backend.zenMode || backend.isTimed

                            RowLayout {
                                width: boardFrame.width
                                height: parent.height
                                anchors.horizontalCenter: parent.horizontalCenter
                                spacing: 8

                                Rectangle {
                                    Layout.preferredWidth: 7
                                    Layout.preferredHeight: 7
                                    radius: 4
                                    color: backend.bottomPlayerActive ? pal.accent : pal.mutedDim
                                }
                                Label {
                                    text: backend.bottomPlayerThinking
                                              ? (backend.bottomPlayerLabel + " · …")
                                              : backend.bottomPlayerLabel
                                    font.pixelSize: 13
                                    font.weight: backend.bottomPlayerActive ? Font.DemiBold : Font.Normal
                                    color: backend.bottomPlayerActive ? pal.ink : pal.muted
                                }
                                Row {
                                    spacing: -3
                                    visible: !backend.zenMode
                                    Repeater {
                                        model: backend.bottomCaptured
                                        delegate: PieceGlyphItem {
                                            required property string modelData
                                            width: 17
                                            height: 17
                                            pieceType: modelData
                                            isWhite: backend.boardFlipped
                                            tableKey: backend.activeTable
                                            themeSource: theme
                                        }
                                    }
                                }
                                Label {
                                    visible: !backend.zenMode && backend.bottomMaterialLead > 0
                                    text: "+" + backend.bottomMaterialLead
                                    font.family: "JetBrains Mono"
                                    font.pixelSize: 12
                                    color: pal.muted
                                }
                                Item { Layout.fillWidth: true }
                                Label {
                                    visible: backend.isTimed
                                    text: backend.bottomClockText
                                    font.family: "JetBrains Mono"
                                    font.pixelSize: 16
                                    font.weight: Font.Medium
                                    color: backend.bottomPlayerActive ? pal.ink : pal.muted
                                }
                            }
                        }

                        // NARROW TILED LAYOUT: Exact Mobile Commentary + RetiFooterBar
                        ColumnLayout {
                            visible: !win.wideLayout && !backend.zenMode
                            Layout.fillWidth: true
                            spacing: 6

                            CommentaryOrBannerCard {
                                Layout.fillWidth: true
                                framed: false
                            }

                            Rectangle {
                                Layout.fillWidth: true
                                Layout.preferredHeight: 1
                                color: pal.hairline
                            }

                            RowLayout {
                                Layout.fillWidth: true
                                Layout.preferredHeight: 48
                                spacing: 4

                                PlayPillButton {}

                                FooterActionButton {
                                    iconName: "ascent"
                                    label: (backend.hasAscentRun && !backend.ascentFinished)
                                               ? String(backend.ascentCurrentRungElo)
                                               : qsTr("Ascent")
                                    activeAccent: backend.hasAscentRun && !backend.ascentFinished
                                    showBadgeDot: backend.hasAscentRun && !backend.ascentFinished
                                    tooltipText: qsTr("Ascent Elo ladder (A)")
                                    onClicked: ascentDialog.open()
                                    onRightClicked: {
                                        if (backend.hasAscentRun && !backend.ascentFinished)
                                            endAscentDialog.open()
                                    }
                                }

                                FooterActionButton {
                                    visible: backend.allowsCoachingHint || backend.isPuzzleMode
                                    actionEnabled: backend.canRequestCoachingHint || (backend.isPuzzleMode && !backend.puzzleSolved)
                                    iconName: "hint"
                                    label: qsTr("Hint")
                                    activeAccent: backend.hasCoachingHint
                                    tooltipText: qsTr("Coaching hint (H)")
                                    onClicked: backend.requestCoachingHint()
                                }

                                FooterActionButton {
                                    visible: backend.isPuzzleMode
                                    iconName: "next"
                                    label: qsTr("Next")
                                    tooltipText: qsTr("Next puzzle")
                                    onClicked: backend.startNextPuzzle()
                                }

                                FooterActionButton {
                                    visible: backend.allowsUndo
                                    actionEnabled: backend.canUndo
                                    iconName: "undo"
                                    label: qsTr("Undo")
                                    tooltipText: qsTr("Undo move (Ctrl+Z)")
                                    onClicked: backend.undoMove()
                                }

                                FooterActionButton {
                                    visible: backend.mode !== "vs_computer" && !backend.isPuzzleMode
                                    iconName: "flip"
                                    label: qsTr("Flip")
                                    tooltipText: qsTr("Flip board (F)")
                                    onClicked: backend.toggleFlipBoard()
                                }

                                Item { Layout.fillWidth: true }

                                FooterActionButton {
                                    iconName: "settings"
                                    label: qsTr("Settings")
                                    tooltipText: qsTr("Tables & Settings (,)")
                                    onClicked: settingsDialog.open()
                                }
                            }
                        }
                    }
                }

                // 3. WIDE DESKTOP COMPANION COLUMN (Zero MOVES clutter — Commentary + Visual Mode Launchers + Mobile Footer)
                Rectangle {
                    visible: win.wideLayout && !backend.zenMode
                    Layout.preferredWidth: 364
                    Layout.fillHeight: true
                    color: pal.surface

                    Rectangle {
                        anchors.top: parent.top
                        anchors.bottom: parent.bottom
                        anchors.left: parent.left
                        width: 1
                        color: pal.hairline
                    }

                    ColumnLayout {
                        anchors.fill: parent
                        anchors.leftMargin: 20
                        anchors.rightMargin: 20
                        anchors.topMargin: 18
                        anchors.bottomMargin: 12
                        spacing: 14

                        // Top: Commentary / Coaching Hint / GameOverBanner / PuzzleSolvedBanner
                        CommentaryOrBannerCard {
                            Layout.fillWidth: true
                            framed: true
                        }

                        // Middle: Always-visible Ascent Hero Card (mobile PlayHub aesthetic!)
                        Rectangle {
                            id: ascentHeroCard
                            Layout.fillWidth: true
                            implicitHeight: Math.max(138, ascentHeroRow.implicitHeight + 28)
                            radius: win.cornerRadius + 2
                            clip: true
                            border.width: 1.25
                            border.color: ascentCardArea.containsMouse ? pal.accent : pal.accentHairline

                            gradient: Gradient {
                                orientation: Gradient.Horizontal
                                GradientStop { position: 0.0; color: pal.accentWash }
                                GradientStop { position: 0.65; color: pal.surfaceElev }
                                GradientStop { position: 1.0; color: pal.surfaceElev }
                            }

                            // Subtle live ascending staircase backdrop
                            MiniBoardPreviewItem {
                                anchors.right: parent.right
                                anchors.top: parent.top
                                anchors.bottom: parent.bottom
                                width: 170
                                opacity: 0.85
                                tableKey: backend.activeTable
                                layoutKind: "ascentStaircase"
                                themeSource: theme
                            }

                            RowLayout {
                                id: ascentHeroRow
                                anchors.left: parent.left
                                anchors.right: parent.right
                                anchors.verticalCenter: parent.verticalCenter
                                anchors.margins: 14
                                spacing: 12

                                ColumnLayout {
                                    Layout.fillWidth: true
                                    spacing: 4

                                    Label {
                                        text: (backend.hasAscentRun && !backend.ascentFinished)
                                                  ? (qsTr("LIVE CLIMB") + " · " + backend.ascentCurrentRungElo + " ELO")
                                                  : (backend.ascentRecordMap.hasRecord
                                                         ? (qsTr("RECORD") + " · " + backend.ascentRecordMap.bestRunElo + " · " + (backend.ascentRecordMap.rankLabel || "").toUpperCase())
                                                         : qsTr("ELO LADDER"))
                                        font.family: "JetBrains Mono"
                                        font.pixelSize: 10
                                        font.weight: Font.DemiBold
                                        color: pal.accent
                                        elide: Text.ElideRight
                                        Layout.fillWidth: true
                                    }

                                    Label {
                                        text: qsTr("Ascent")
                                        font.pixelSize: 18
                                        font.weight: Font.DemiBold
                                        color: pal.ink
                                    }

                                    Label {
                                        Layout.fillWidth: true
                                        text: (backend.hasAscentRun && !backend.ascentFinished)
                                                  ? (backend.ascentRunMap.wins + "W · " + backend.ascentRunMap.draws + "D · " + qsTr("Next vs") + " " + backend.ascentCurrentRungElo)
                                                  : qsTr("Climb stronger bots until one loss ends the run")
                                        font.pixelSize: 12
                                        lineHeight: 1.3
                                        color: pal.muted
                                        wrapMode: Text.Wrap
                                        maximumLineCount: 2
                                    }

                                    Rectangle {
                                        Layout.topMargin: 6
                                        Layout.preferredHeight: 26
                                        implicitWidth: climbPillRow.implicitWidth + 16
                                        radius: 13
                                        color: ascentCardArea.containsMouse ? pal.accent : pal.surfaceElev
                                        border.width: 1
                                        border.color: pal.accentHairline

                                        RowLayout {
                                            id: climbPillRow
                                            anchors.centerIn: parent
                                            spacing: 4
                                            Label {
                                                text: (backend.hasAscentRun && !backend.ascentFinished)
                                                          ? qsTr("Continue")
                                                          : qsTr("Climb")
                                                font.family: "JetBrains Mono"
                                                font.pixelSize: 11
                                                font.weight: Font.DemiBold
                                                color: ascentCardArea.containsMouse ? pal.onAccent : pal.accent
                                            }
                                            RetiIconItem {
                                                Layout.preferredWidth: 11
                                                Layout.preferredHeight: 11
                                                iconName: "chevronRight"
                                                color: ascentCardArea.containsMouse ? pal.onAccent : pal.accent
                                                strokeWidth: 2.0
                                            }
                                        }
                                    }
                                }

                                // Circular Rank Medal
                                MiniBoardPreviewItem {
                                    Layout.preferredWidth: 50
                                    Layout.preferredHeight: 50
                                    Layout.alignment: Qt.AlignVCenter
                                    tableKey: backend.activeTable
                                    layoutKind: "ascentBadge"
                                    pieceType: (backend.hasAscentRun && !backend.ascentFinished)
                                                   ? (backend.ascentRunMap.rankPiece || "pawn")
                                                   : (backend.ascentRecordMap.hasRecord
                                                          ? (backend.ascentRecordMap.rankPiece || "knight")
                                                          : "knight")
                                    themeSource: theme
                                }
                            }

                            MouseArea {
                                id: ascentCardArea
                                anchors.fill: parent
                                hoverEnabled: true
                                acceptedButtons: Qt.LeftButton | Qt.RightButton
                                cursorShape: Qt.PointingHandCursor
                                onClicked: function(mouse) {
                                    if (mouse.button === Qt.RightButton && backend.hasAscentRun && !backend.ascentFinished)
                                        endAscentDialog.open()
                                    else
                                        ascentDialog.open()
                                }
                            }
                        }

                        // Side-by-side Visual Quick Mode Cards (`vs Computer` + `2 Players`)
                        RowLayout {
                            Layout.fillWidth: true
                            spacing: 10

                            Rectangle {
                                id: vsCompCard
                                readonly property bool isActive: !backend.isPuzzleMode && !backend.isAscentGame && backend.mode === "vs_computer"
                                Layout.fillWidth: true
                                implicitHeight: 96
                                radius: win.cornerRadius
                                color: vsCompArea.containsMouse ? pal.surfacePressed : (vsCompCard.isActive ? pal.accentWash : pal.surfaceElev)
                                border.width: vsCompCard.isActive ? 1.25 : 1
                                border.color: vsCompCard.isActive ? pal.accentHairline : pal.hairline

                                ColumnLayout {
                                    anchors.fill: parent
                                    anchors.margins: 11
                                    spacing: 4

                                    MiniBoardPreviewItem {
                                        Layout.alignment: Qt.AlignHCenter
                                        Layout.preferredWidth: 74
                                        Layout.preferredHeight: 38
                                        tableKey: backend.activeTable
                                        layoutKind: "computerVignette"
                                        themeSource: theme
                                    }
                                    Label {
                                        Layout.alignment: Qt.AlignHCenter
                                        text: qsTr("vs Computer")
                                        font.pixelSize: 13
                                        font.weight: Font.DemiBold
                                        color: vsCompCard.isActive ? pal.accent : pal.ink
                                    }
                                    Label {
                                        Layout.alignment: Qt.AlignHCenter
                                        text: qsTr("Single match")
                                        font.pixelSize: 11
                                        color: pal.muted
                                    }
                                }

                                MouseArea {
                                    id: vsCompArea
                                    anchors.fill: parent
                                    hoverEnabled: true
                                    cursorShape: Qt.PointingHandCursor
                                    onClicked: playHubDialog.openSection("computer")
                                }
                            }

                            Rectangle {
                                id: twoPlayerCard
                                readonly property bool isActive: !backend.isPuzzleMode && backend.mode !== "vs_computer"
                                Layout.fillWidth: true
                                implicitHeight: 96
                                radius: win.cornerRadius
                                color: twoPlayerArea.containsMouse ? pal.surfacePressed : (twoPlayerCard.isActive ? pal.accentWash : pal.surfaceElev)
                                border.width: twoPlayerCard.isActive ? 1.25 : 1
                                border.color: twoPlayerCard.isActive ? pal.accentHairline : pal.hairline

                                ColumnLayout {
                                    anchors.fill: parent
                                    anchors.margins: 11
                                    spacing: 4

                                    MiniBoardPreviewItem {
                                        Layout.alignment: Qt.AlignHCenter
                                        Layout.preferredWidth: 74
                                        Layout.preferredHeight: 38
                                        tableKey: backend.activeTable
                                        layoutKind: "humanVignette"
                                        themeSource: theme
                                    }
                                    Label {
                                        Layout.alignment: Qt.AlignHCenter
                                        text: qsTr("2 Players")
                                        font.pixelSize: 13
                                        font.weight: Font.DemiBold
                                        color: twoPlayerCard.isActive ? pal.accent : pal.ink
                                    }
                                    Label {
                                        Layout.alignment: Qt.AlignHCenter
                                        text: qsTr("Human vs Human")
                                        font.pixelSize: 11
                                        color: pal.muted
                                    }
                                }

                                MouseArea {
                                    id: twoPlayerArea
                                    anchors.fill: parent
                                    hoverEnabled: true
                                    cursorShape: Qt.PointingHandCursor
                                    onClicked: playHubDialog.openSection("two_player")
                                }
                            }
                        }

                        // Compact Puzzles & Studies Strip
                        Rectangle {
                            id: puzzlesStrip
                            Layout.fillWidth: true
                            implicitHeight: 54
                            radius: win.cornerRadius
                            color: puzzlesStripArea.containsMouse ? pal.surfacePressed : (backend.isPuzzleMode ? pal.accentWash : pal.surfaceElev)
                            border.width: backend.isPuzzleMode ? 1.25 : 1
                            border.color: backend.isPuzzleMode ? pal.accentHairline : pal.hairline

                            RowLayout {
                                anchors.fill: parent
                                anchors.leftMargin: 12
                                anchors.rightMargin: 12
                                spacing: 10

                                Rectangle {
                                    Layout.preferredWidth: 32
                                    Layout.preferredHeight: 32
                                    radius: 16
                                    color: backend.isPuzzleMode ? pal.accent : pal.surface
                                    border.width: 1
                                    border.color: backend.isPuzzleMode ? pal.accent : pal.hairline

                                    RetiIconItem {
                                        anchors.centerIn: parent
                                        width: 16
                                        height: 16
                                        iconName: "puzzle"
                                        color: backend.isPuzzleMode ? pal.onAccent : pal.accent
                                        strokeWidth: 1.85
                                    }
                                }

                                ColumnLayout {
                                    Layout.fillWidth: true
                                    spacing: 1
                                    Label {
                                        text: qsTr("Puzzles & Studies")
                                        font.pixelSize: 13
                                        font.weight: Font.DemiBold
                                        color: backend.isPuzzleMode ? pal.accent : pal.ink
                                    }
                                    Label {
                                        text: backend.solvedPuzzleCount + " / " + backend.totalPuzzleCount + " " + qsTr("classic tactics & endgames")
                                        font.family: "JetBrains Mono"
                                        font.pixelSize: 11
                                        color: pal.muted
                                    }
                                }

                                RetiIconItem {
                                    Layout.preferredWidth: 15
                                    Layout.preferredHeight: 15
                                    iconName: "chevronRight"
                                    color: backend.isPuzzleMode ? pal.accent : pal.muted
                                    strokeWidth: 1.85
                                }
                            }

                            MouseArea {
                                id: puzzlesStripArea
                                anchors.fill: parent
                                hoverEnabled: true
                                cursorShape: Qt.PointingHandCursor
                                onClicked: playHubDialog.openSection("puzzles")
                            }
                        }

                        Item { Layout.fillHeight: true }

                        // Bottom Mobile-Faithful RetiFooterBar
                        Rectangle {
                            Layout.fillWidth: true
                            Layout.preferredHeight: 1
                            color: pal.hairline
                        }

                        RowLayout {
                            Layout.fillWidth: true
                            Layout.preferredHeight: 46
                            spacing: 4

                            PlayPillButton {
                                objectName: "playButton"
                            }

                            FooterActionButton {
                                visible: backend.allowsCoachingHint || backend.isPuzzleMode
                                actionEnabled: backend.canRequestCoachingHint || (backend.isPuzzleMode && !backend.puzzleSolved)
                                iconName: "hint"
                                label: qsTr("Hint")
                                activeAccent: backend.hasCoachingHint
                                tooltipText: qsTr("Coaching hint (H)")
                                onClicked: backend.requestCoachingHint()
                            }

                            FooterActionButton {
                                visible: backend.isPuzzleMode
                                iconName: "next"
                                label: qsTr("Next")
                                tooltipText: qsTr("Next puzzle")
                                onClicked: backend.startNextPuzzle()
                            }

                            FooterActionButton {
                                visible: backend.allowsUndo
                                actionEnabled: backend.canUndo
                                iconName: "undo"
                                label: qsTr("Undo")
                                tooltipText: qsTr("Undo move (Ctrl+Z)")
                                onClicked: backend.undoMove()
                            }

                            FooterActionButton {
                                visible: backend.mode !== "vs_computer" && !backend.isPuzzleMode
                                iconName: "flip"
                                label: qsTr("Flip")
                                tooltipText: qsTr("Flip board (F)")
                                onClicked: backend.toggleFlipBoard()
                            }

                            Item { Layout.fillWidth: true }

                            FooterActionButton {
                                objectName: "settingsButton"
                                iconName: "settings"
                                label: qsTr("Settings")
                                tooltipText: qsTr("Tables & Settings (,)")
                                onClicked: settingsDialog.open()
                            }
                        }
                    }
                }
            }
        }

        // Zen exit corner pill
        Rectangle {
            visible: backend.zenMode
            anchors.top: parent.top
            anchors.right: parent.right
            anchors.margins: 12
            width: 34
            height: 34
            radius: win.smallRadius
            color: pal.surfaceElev
            border.width: 1
            border.color: pal.hairline
            opacity: zenExitArea.containsMouse ? 0.95 : 0.62

            RetiIconItem {
                anchors.centerIn: parent
                width: 16
                height: 16
                iconName: "zenExit"
                color: zenExitArea.containsMouse ? pal.ink : pal.muted
                strokeWidth: 1.85
            }
            MouseArea {
                id: zenExitArea
                anchors.fill: parent
                hoverEnabled: true
                cursorShape: Qt.PointingHandCursor
                onClicked: backend.toggleZenMode()
            }
            ToolTip.visible: zenExitArea.containsMouse
            ToolTip.text: qsTr("Exit Zen mode (Tab)")
        }

        // KINETIC GAME-END / EXTENDED CHECKMATE CINEMA OVERLAY (60+ FPS, click/Space to dismiss)
        Item {
            visible: backend.gameEndOverlayVisible
            anchors.fill: parent

            CeremonyOverlayItem {
                id: gameEndCanvas
                anchors.fill: parent
                overlayKind: "gameEnd"
                tableKey: backend.gameEndOverlayData.tableKey || backend.activeTable
                outcomeKind: backend.gameEndOverlayData.kind || "victory"
                isCheckmate: Boolean(backend.gameEndOverlayData.isCheckmate)
                winnerIsWhite: Boolean(backend.gameEndOverlayData.winnerIsWhite)
                nonce: backend.gameEndOverlayData.nonce || 0
                active: backend.gameEndOverlayVisible
                themeSource: theme
                onFinished: backend.dismissGameEndOverlay()
            }

            // Floating lower-third outcome badge (stays clear of central checkmate climax)
            ColumnLayout {
                anchors.horizontalCenter: parent.horizontalCenter
                anchors.bottom: parent.bottom
                anchors.bottomMargin: Math.max(44, parent.height * 0.11)
                width: Math.min(380, parent.width - 48)
                spacing: 10
                opacity: gameEndCanvas.bannerAlpha
                transform: Translate { y: gameEndCanvas.bannerLift }

                Rectangle {
                    Layout.fillWidth: true
                    implicitHeight: gePillCol.implicitHeight + 30
                    radius: 16
                    color: Qt.rgba(pal.surfaceElev.r, pal.surfaceElev.g, pal.surfaceElev.b, 0.94)
                    border.width: Boolean(backend.gameEndOverlayData.isCheckmate) ? 1.5 : 1
                    border.color: (backend.gameEndOverlayData.kind === "defeat") ? pal.danger : pal.accent

                    ColumnLayout {
                        id: gePillCol
                        anchors.fill: parent
                        anchors.margins: 15
                        spacing: 4

                        Label {
                            Layout.alignment: Qt.AlignHCenter
                            text: backend.gameEndOverlayData.title || ""
                            font.pixelSize: 22
                            font.weight: Font.DemiBold
                            color: (backend.gameEndOverlayData.kind === "defeat") ? pal.danger : pal.accent
                        }
                        Label {
                            Layout.alignment: Qt.AlignHCenter
                            text: backend.gameEndOverlayData.subtitle || ""
                            font.pixelSize: 13
                            color: pal.inkSoft
                        }
                    }
                }

                Label {
                    Layout.alignment: Qt.AlignHCenter
                    text: qsTr("Click anywhere or press Space to continue")
                    font.family: "JetBrains Mono"
                    font.pixelSize: 11
                    color: pal.muted
                    opacity: Math.max(0, Math.min(0.75, (gameEndCanvas.progress - 0.28) / 0.18))
                }
            }

            MouseArea {
                anchors.fill: parent
                cursorShape: Qt.PointingHandCursor
                onClicked: backend.dismissGameEndOverlay()
            }
        }

        // KINETIC ASCENT FINALE CEREMONY OVERLAY (60+ FPS, click/Space to dismiss)
        Item {
            visible: backend.ascentCeremonyVisible
            anchors.fill: parent

            CeremonyOverlayItem {
                id: ascentCanvas
                anchors.fill: parent
                overlayKind: "ascent"
                tableKey: backend.ascentCeremonyData.tableKey || backend.activeTable
                outcomeKind: backend.ascentCeremonyData.tier || "milestone"
                nonce: backend.ascentCeremonyData.nonce || 0
                active: backend.ascentCeremonyVisible
                themeSource: theme
                onFinished: backend.dismissAscentCeremony()
            }

            // Lower-third glass reveal card (exact mobile AscentCeremonyOverlay layout)
            ColumnLayout {
                anchors.horizontalCenter: parent.horizontalCenter
                anchors.bottom: parent.bottom
                anchors.bottomMargin: Math.max(36, parent.height * 0.08)
                width: Math.min(430, parent.width - 48)
                spacing: 12
                opacity: ascentCanvas.bannerAlpha
                transform: Translate { y: ascentCanvas.bannerLift }

                Rectangle {
                    Layout.fillWidth: true
                    implicitHeight: ascCerCol.implicitHeight + 36
                    radius: 16
                    color: Qt.rgba(pal.surfaceElev.r, pal.surfaceElev.g, pal.surfaceElev.b, 0.94)
                    border.width: (backend.ascentCeremonyData.tier === "new_record") ? 1.5 : 1
                    border.color: (backend.ascentCeremonyData.tier === "early_fall") ? pal.hairline : pal.accent

                    ColumnLayout {
                        id: ascCerCol
                        anchors.fill: parent
                        anchors.margins: 18
                        spacing: 6

                        Label {
                            Layout.alignment: Qt.AlignHCenter
                            text: ((backend.ascentCeremonyData.tableDisplayName || "RETI").toUpperCase())
                                      + " · "
                                      + ((backend.ascentCeremonyData.rankLabel || "").toUpperCase())
                            font.family: "JetBrains Mono"
                            font.pixelSize: 11
                            font.weight: Font.DemiBold
                            color: (backend.ascentCeremonyData.tier === "early_fall") ? pal.muted : pal.accent
                        }
                        Label {
                            Layout.alignment: Qt.AlignHCenter
                            Layout.fillWidth: true
                            horizontalAlignment: Text.AlignHCenter
                            text: backend.ascentCeremonyData.headline || ""
                            font.pixelSize: 22
                            font.weight: Font.DemiBold
                            color: (backend.ascentCeremonyData.tier === "early_fall") ? pal.ink : pal.accent
                            wrapMode: Text.Wrap
                        }
                        Label {
                            Layout.alignment: Qt.AlignHCenter
                            text: (backend.ascentCeremonyData.accuracyPercent || 0) > 0
                                      ? (qsTr("Played like") + " ~" + (backend.ascentCeremonyData.playQualityElo || 0)
                                         + " · " + (backend.ascentCeremonyData.accuracyPercent || 0) + "% " + qsTr("accuracy"))
                                      : (qsTr("Run rating") + " · " + (backend.ascentCeremonyData.runElo || 0) + " Elo")
                            font.pixelSize: 13
                            font.weight: Font.Medium
                            color: pal.ink
                        }
                        Label {
                            Layout.alignment: Qt.AlignHCenter
                            Layout.fillWidth: true
                            horizontalAlignment: Text.AlignHCenter
                            text: backend.ascentCeremonyData.flavorLine || ""
                            font.pixelSize: 13
                            lineHeight: 1.38
                            color: pal.inkSoft
                            wrapMode: Text.Wrap
                        }
                        Label {
                            Layout.alignment: Qt.AlignHCenter
                            Layout.topMargin: 4
                            text: backend.ascentCeremonyData.summary || ""
                            font.family: "JetBrains Mono"
                            font.pixelSize: 12
                            font.weight: Font.Medium
                            color: pal.accent
                        }
                    }
                }

                Label {
                    Layout.alignment: Qt.AlignHCenter
                    text: qsTr("Click anywhere or press Space to continue")
                    font.family: "JetBrains Mono"
                    font.pixelSize: 11
                    color: pal.muted
                    opacity: Math.max(0, Math.min(0.75, (ascentCanvas.progress - 0.30) / 0.15))
                }
            }

            MouseArea {
                anchors.fill: parent
                cursorShape: Qt.PointingHandCursor
                onClicked: backend.dismissAscentCeremony()
            }
        }
    }

    // Modal Dialogs
    PlayHubDialog {
        id: playHubDialog
        objectName: "playHubDialog"
        onOpenAscentRequested: ascentDialog.open()
        onRequestResign: resignDialog.open()
    }

    AscentDialog {
        id: ascentDialog
        objectName: "ascentDialog"
        onRequestEndAscent: endAscentDialog.open()
    }

    SettingsDialog {
        id: settingsDialog
        objectName: "settingsDialog"
    }

    ShortcutsDialog {
        id: shortcutsDialog
        objectName: "help"
    }

    Dialog {
        id: resignDialog
        anchors.centerIn: Overlay.overlay
        width: Math.min(360, win.width - 40)
        modal: true
        title: qsTr("Resign game?")
        Material.roundedScale: theme.radius
        background: Rectangle {
            color: pal.surfaceElev
            border.color: pal.hairline
            radius: win.cornerRadius
        }
        standardButtons: Dialog.Ok | Dialog.Cancel
        onAccepted: backend.resignCurrentGame()
        contentItem: Label {
            text: backend.resignPromptText
            wrapMode: Text.Wrap
            color: pal.inkSoft
            font.pixelSize: 13
        }
    }

    Dialog {
        id: endAscentDialog
        anchors.centerIn: Overlay.overlay
        width: Math.min(380, win.width - 40)
        modal: true
        title: qsTr("End Ascent run?")
        Material.roundedScale: theme.radius
        background: Rectangle {
            color: pal.surfaceElev
            border.color: pal.hairline
            radius: win.cornerRadius
        }
        standardButtons: Dialog.Ok | Dialog.Cancel
        onAccepted: backend.endAscentRun()
        contentItem: Label {
            text: qsTr("This clears the current climb. Your all-time Personal Best and rank badge stay saved.")
            wrapMode: Text.Wrap
            color: pal.inkSoft
            font.pixelSize: 13
        }
    }
}
