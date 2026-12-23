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
    readonly property bool wideLayout: win.width >= 820
    readonly property bool rightToLeft: Qt.application.layoutDirection === Qt.RightToLeft
    readonly property int cornerRadius: Math.max(8, Math.min(14, theme.radius + 6))
    readonly property int smallRadius: Math.max(6, Math.min(10, theme.radius + 4))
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

    // Keyboard-first Omarchy controls
    Shortcut { sequence: "1"; enabled: !win.modalOpen; onActivated: backend.selectTableByIndex(0) }
    Shortcut { sequence: "2"; enabled: !win.modalOpen; onActivated: backend.selectTableByIndex(1) }
    Shortcut { sequence: "3"; enabled: !win.modalOpen; onActivated: backend.selectTableByIndex(2) }
    Shortcut { sequence: "4"; enabled: !win.modalOpen; onActivated: backend.selectTableByIndex(3) }
    Shortcut { sequence: "5"; enabled: !win.modalOpen; onActivated: backend.selectTableByIndex(4) }
    Shortcut { sequence: "6"; enabled: !win.modalOpen; onActivated: backend.selectTableByIndex(5) }
    Shortcut { sequence: "N"; enabled: !win.modalOpen; onActivated: playHubDialog.open() }
    Shortcut { sequence: "Ctrl+N"; enabled: !win.modalOpen; onActivated: backend.quickRestartLastMode() }
    Shortcut { sequence: "H"; enabled: !win.modalOpen; onActivated: backend.requestCoachingHint() }
    Shortcut { sequences: [StandardKey.Undo]; enabled: !win.modalOpen && backend.canUndo; onActivated: backend.undoMove() }
    Shortcut { sequence: "F"; enabled: !win.modalOpen; onActivated: backend.toggleFlipBoard() }
    Shortcut { sequence: "B"; enabled: !win.modalOpen; onActivated: backend.toggleMoveHistory() }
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

    Item {
        anchors.fill: parent
        LayoutMirroring.enabled: win.rightToLeft
        LayoutMirroring.childrenInherit: true

        ColumnLayout {
            anchors.fill: parent
            spacing: 0

            // Top quiet studio header (hidden in Zen mode)
            Rectangle {
                Layout.fillWidth: true
                Layout.preferredHeight: 48
                visible: !backend.zenMode
                color: pal.bg

                RowLayout {
                    anchors.fill: parent
                    anchors.leftMargin: 16
                    anchors.rightMargin: 16
                    spacing: 12

                    RowLayout {
                        spacing: 8
                        PieceGlyphItem {
                            Layout.preferredWidth: 24
                            Layout.preferredHeight: 24
                            pieceType: "knight"
                            isWhite: true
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

                    // Quick 1-6 table switcher chips (wide windows)
                    RowLayout {
                        visible: win.wideLayout
                        spacing: 4
                        Repeater {
                            model: backend.tables
                            delegate: Rectangle {
                                required property var modelData
                                required property int index
                                readonly property bool selected: backend.activeTable === modelData.key
                                Layout.preferredHeight: 26
                                implicitWidth: chipRow.implicitWidth + 16
                                radius: Math.min(8, win.smallRadius)
                                color: selected ? pal.accentWash : (chipArea.containsMouse ? pal.surface : "transparent")
                                border.width: 1
                                border.color: selected ? pal.accentHairline : "transparent"

                                RowLayout {
                                    id: chipRow
                                    anchors.centerIn: parent
                                    spacing: 5
                                    Rectangle {
                                        Layout.preferredWidth: 8
                                        Layout.preferredHeight: 8
                                        radius: 4
                                        color: modelData.darkSquare
                                        border.width: 1
                                        border.color: modelData.boardBorder
                                    }
                                    Label {
                                        text: modelData.displayName
                                        font.pixelSize: 12
                                        font.weight: selected ? Font.Medium : Font.Normal
                                        color: selected ? pal.accent : pal.muted
                                    }
                                }
                                MouseArea {
                                    id: chipArea
                                    anchors.fill: parent
                                    hoverEnabled: true
                                    cursorShape: Qt.PointingHandCursor
                                    onClicked: backend.selectTable(modelData.key)
                                }
                            }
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

                    // Subtle icon action buttons: History, Flip, Shortcuts, Zen
                    RowLayout {
                        spacing: 4

                        Rectangle {
                            visible: win.wideLayout
                            Layout.preferredWidth: 30
                            Layout.preferredHeight: 28
                            radius: win.smallRadius
                            color: backend.showMoveHistory ? pal.accentWash : (histArea.containsMouse ? pal.surface : "transparent")
                            border.width: backend.showMoveHistory ? 1 : 0
                            border.color: pal.accentHairline
                            Label {
                                anchors.centerIn: parent
                                text: "≡"
                                font.pixelSize: 15
                                color: backend.showMoveHistory ? pal.accent : pal.muted
                            }
                            MouseArea {
                                id: histArea
                                anchors.fill: parent
                                hoverEnabled: true
                                cursorShape: Qt.PointingHandCursor
                                onClicked: backend.toggleMoveHistory()
                            }
                            ToolTip.visible: histArea.containsMouse
                            ToolTip.text: qsTr("Move history (B)")
                        }

                        Rectangle {
                            Layout.preferredWidth: 30
                            Layout.preferredHeight: 28
                            radius: win.smallRadius
                            color: helpBtnArea.containsMouse ? pal.surface : "transparent"
                            Label {
                                anchors.centerIn: parent
                                text: "?"
                                font.family: "JetBrains Mono"
                                font.pixelSize: 13
                                color: pal.muted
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
                            Layout.preferredHeight: 28
                            radius: win.smallRadius
                            color: zenBtnArea.containsMouse ? pal.surface : "transparent"
                            Label {
                                anchors.centerIn: parent
                                text: "⛶"
                                font.pixelSize: 14
                                color: pal.muted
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

            // Main adaptive workspace: Two-pane studio when wide, single-column when narrow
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
                                    text: backend.topPlayerThinking ? (backend.topPlayerLabel + " · …") : backend.topPlayerLabel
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
                                    text: backend.bottomPlayerThinking ? (backend.bottomPlayerLabel + " · …") : backend.bottomPlayerLabel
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

                        // Narrow-window commentary + action footer
                        ColumnLayout {
                            visible: !win.wideLayout && !backend.zenMode
                            Layout.fillWidth: true
                            spacing: 8

                            // Fixed-height 3-band commentary zone
                            Item {
                                Layout.fillWidth: true
                                Layout.preferredHeight: 132

                                ColumnLayout {
                                    anchors.centerIn: parent
                                    width: Math.min(parent.width, 460)
                                    spacing: 4

                                    Item {
                                        Layout.fillWidth: true
                                        Layout.preferredHeight: 18
                                        Label {
                                            anchors.centerIn: parent
                                            text: backend.displayCommentTag
                                            font.family: "JetBrains Mono"
                                            font.pixelSize: 12
                                            color: backend.displayCommentAccent ? pal.accent : pal.muted
                                            elide: Text.ElideRight
                                        }
                                    }
                                    Item {
                                        Layout.fillWidth: true
                                        Layout.preferredHeight: 80
                                        Label {
                                            anchors.top: parent.top
                                            anchors.left: parent.left
                                            anchors.right: parent.right
                                            text: backend.displayComment.length > 0
                                                      ? backend.displayComment
                                                      : (backend.openingWhisper.length > 0
                                                             ? backend.openingWhisper
                                                             : qsTr("Make your opening move."))
                                            font.pixelSize: 13
                                            lineHeight: 1.4
                                            color: backend.displayComment.length > 0 ? pal.inkSoft : pal.muted
                                            horizontalAlignment: Text.AlignHCenter
                                            wrapMode: Text.Wrap
                                            maximumLineCount: 4
                                            elide: Text.ElideRight
                                        }
                                    }
                                    Item {
                                        Layout.fillWidth: true
                                        Layout.preferredHeight: 24
                                        RowLayout {
                                            visible: backend.canSwipeToPreviousComment
                                            anchors.fill: parent
                                            Item {
                                                Layout.fillWidth: true
                                                Layout.fillHeight: true
                                                Label {
                                                    visible: !backend.viewingPreviousComment
                                                    anchors.right: parent.right
                                                    anchors.verticalCenter: parent.verticalCenter
                                                    text: "‹ " + qsTr("Previous")
                                                    font.family: "JetBrains Mono"
                                                    font.pixelSize: 12
                                                    color: pal.accent
                                                    MouseArea { anchors.fill: parent; cursorShape: Qt.PointingHandCursor; onClicked: backend.showPreviousComment() }
                                                }
                                            }
                                            Row {
                                                spacing: 6
                                                Rectangle { width: 5; height: 5; radius: 3; color: backend.viewingPreviousComment ? pal.accent : pal.mutedDim }
                                                Rectangle { width: 5; height: 5; radius: 3; color: !backend.viewingPreviousComment ? pal.accent : pal.mutedDim }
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
                                                    font.pixelSize: 12
                                                    color: pal.accent
                                                    MouseArea { anchors.fill: parent; cursorShape: Qt.PointingHandCursor; onClicked: backend.showCurrentComment() }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Compact bottom navbar
                            RowLayout {
                                Layout.fillWidth: true
                                spacing: 8
                                Button {
                                    highlighted: true
                                    Material.roundedScale: theme.radius
                                    onClicked: playHubDialog.open()
                                    contentItem: Label {
                                        text: "+ " + qsTr("Play")
                                        color: pal.onAccent
                                        font.pixelSize: 13
                                        font.weight: Font.Medium
                                        horizontalAlignment: Text.AlignHCenter
                                        verticalAlignment: Text.AlignVCenter
                                    }
                                }
                                Button {
                                    visible: backend.hasAscentRun
                                    flat: true
                                    Material.roundedScale: theme.radius
                                    text: backend.ascentFinished ? qsTr("Ascent") : String(backend.ascentCurrentRungElo)
                                    onClicked: ascentDialog.open()
                                }
                                Button {
                                    visible: backend.allowsCoachingHint || backend.isPuzzleMode
                                    enabled: backend.canRequestCoachingHint || (backend.isPuzzleMode && !backend.puzzleSolved)
                                    flat: true
                                    Material.roundedScale: theme.radius
                                    text: qsTr("Hint")
                                    onClicked: backend.requestCoachingHint()
                                }
                                Button {
                                    visible: backend.allowsUndo
                                    enabled: backend.canUndo
                                    flat: true
                                    Material.roundedScale: theme.radius
                                    text: qsTr("Undo")
                                    onClicked: backend.undoMove()
                                }
                                Item { Layout.fillWidth: true }
                                Button {
                                    flat: true
                                    Material.roundedScale: theme.radius
                                    text: qsTr("Settings")
                                    onClicked: settingsDialog.open()
                                }
                            }
                        }
                    }
                }

                // RIGHT STUDIO SIDE RAIL (wide desktop windows)
                Rectangle {
                    visible: win.wideLayout && !backend.zenMode
                    Layout.preferredWidth: 344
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
                        anchors.margins: 20
                        spacing: 16

                        // Opening whisper / Game over / Puzzle solved banner
                        Rectangle {
                            visible: backend.isGameOver || (backend.isPuzzleMode && backend.puzzleSolved)
                            Layout.fillWidth: true
                            implicitHeight: bannerCol.implicitHeight + 24
                            radius: win.cornerRadius
                            color: pal.surfaceElev
                            border.width: 1
                            border.color: pal.accentHairline

                            ColumnLayout {
                                id: bannerCol
                                anchors.fill: parent
                                anchors.margins: 12
                                spacing: 8

                                RowLayout {
                                    Layout.fillWidth: true
                                    ColumnLayout {
                                        Layout.fillWidth: true
                                        spacing: 2
                                        Label {
                                            text: backend.isPuzzleMode ? (qsTr("Solved") + " · " + backend.puzzleTitle) : backend.outcomeTitle
                                            font.pixelSize: 15
                                            font.weight: Font.DemiBold
                                            color: pal.accent
                                        }
                                        Label {
                                            visible: !backend.isPuzzleMode
                                            text: backend.outcomeSubtitle
                                            font.pixelSize: 12
                                            color: pal.muted
                                        }
                                    }
                                    Button {
                                        highlighted: true
                                        Material.roundedScale: theme.radius
                                        onClicked: {
                                            if (backend.isPuzzleMode) backend.startNextPuzzle()
                                            else if (backend.isAscentGame && backend.ascentFinished) ascentDialog.open()
                                            else if (backend.isAscentGame) backend.launchNextAscentRung()
                                            else backend.rematchSwapColors()
                                        }
                                        contentItem: Label {
                                            text: backend.isPuzzleMode
                                                      ? qsTr("Next puzzle")
                                                      : (backend.isAscentGame
                                                             ? (backend.ascentFinished ? qsTr("Summary") : (qsTr("Climb") + " · " + backend.ascentCurrentRungElo))
                                                             : qsTr("Rematch"))
                                            color: pal.onAccent
                                            font.pixelSize: 12
                                            font.weight: Font.Medium
                                        }
                                    }
                                }
                                Label {
                                    Layout.fillWidth: true
                                    visible: backend.isPuzzleMode || backend.displayComment.length > 0
                                    text: backend.isPuzzleMode ? backend.puzzleSolvedNote : backend.displayComment
                                    font.pixelSize: 13
                                    color: pal.inkSoft
                                    wrapMode: Text.Wrap
                                }
                            }
                        }

                        // Pixel-locked 3-band Move Commentary card
                        Rectangle {
                            visible: !backend.isGameOver && !(backend.isPuzzleMode && backend.puzzleSolved)
                            Layout.fillWidth: true
                            Layout.preferredHeight: 168
                            radius: win.cornerRadius
                            color: pal.surfaceElev
                            border.width: 1
                            border.color: backend.hasCoachingHint ? pal.accentHairline : pal.hairline

                            ColumnLayout {
                                anchors.fill: parent
                                anchors.margins: 16
                                spacing: 4

                                // Slot 1: fixed 18px move context tag
                                Item {
                                    Layout.fillWidth: true
                                    Layout.preferredHeight: 18
                                    Label {
                                        objectName: "commentTag"
                                        anchors.centerIn: parent
                                        text: backend.displayCommentTag
                                        font.family: "JetBrains Mono"
                                        font.pixelSize: 12
                                        font.weight: backend.displayCommentAccent ? Font.Medium : Font.Normal
                                        color: backend.displayCommentAccent ? pal.accent : pal.muted
                                        elide: Text.ElideRight
                                    }
                                }

                                // Slot 2: fixed 86px 4-line body container (zero vertical shift!)
                                Item {
                                    Layout.fillWidth: true
                                    Layout.preferredHeight: 86
                                    Label {
                                        objectName: "commentBody"
                                        anchors.top: parent.top
                                        anchors.left: parent.left
                                        anchors.right: parent.right
                                        text: backend.displayComment.length > 0
                                                  ? backend.displayComment
                                                  : (backend.openingWhisper.length > 0 ? backend.openingWhisper : qsTr("Make your opening move."))
                                        font.pixelSize: 13
                                        lineHeight: 1.42
                                        color: backend.displayComment.length > 0 ? pal.inkSoft : pal.muted
                                        horizontalAlignment: Text.AlignHCenter
                                        wrapMode: Text.Wrap
                                        maximumLineCount: 4
                                        elide: Text.ElideRight
                                    }
                                }

                                // Slot 3: permanently reserved 24px timeline row (`‹ Previous  ● ○  Latest ›`)
                                Item {
                                    Layout.fillWidth: true
                                    Layout.preferredHeight: 24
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
                                                font.pixelSize: 12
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
                                            implicitWidth: commentDotsRow.implicitWidth + 12
                                            implicitHeight: 18
                                            Row {
                                                id: commentDotsRow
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
                                                font.pixelSize: 12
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

                        // Optional Move History list (or calm opening/Ascent status card)
                        Rectangle {
                            Layout.fillWidth: true
                            Layout.fillHeight: true
                            radius: win.cornerRadius
                            color: pal.surfaceElev
                            border.width: 1
                            border.color: pal.hairline

                            ColumnLayout {
                                anchors.fill: parent
                                anchors.margins: 14
                                spacing: 8

                                RowLayout {
                                    Layout.fillWidth: true
                                    Label {
                                        text: qsTr("MOVES")
                                        font.pixelSize: 11
                                        font.weight: Font.DemiBold
                                        font.letterSpacing: 1.1
                                        color: pal.muted
                                    }
                                    Item { Layout.fillWidth: true }
                                    Label {
                                        visible: backend.openingWhisper.length > 0
                                        text: backend.openingWhisper
                                        font.pixelSize: 11
                                        color: pal.accent
                                        elide: Text.ElideRight
                                        Layout.maximumWidth: 210
                                    }
                                }

                                ListView {
                                    id: moveList
                                    Layout.fillWidth: true
                                    Layout.fillHeight: true
                                    clip: true
                                    spacing: 2
                                    model: Math.ceil(backend.sanHistory.length / 2)
                                    onCountChanged: positionViewAtEnd()
                                    delegate: Rectangle {
                                        required property int index
                                        width: ListView.view.width
                                        height: 28
                                        radius: 4
                                        color: (index % 2 === 0) ? pal.surface : "transparent"

                                        RowLayout {
                                            anchors.fill: parent
                                            anchors.leftMargin: 8
                                            anchors.rightMargin: 8
                                            spacing: 8
                                            Label {
                                                Layout.preferredWidth: 28
                                                text: (index + 1) + "."
                                                font.family: "JetBrains Mono"
                                                font.pixelSize: 12
                                                color: pal.muted
                                            }
                                            Label {
                                                Layout.fillWidth: true
                                                text: (index * 2 < backend.sanHistory.length) ? backend.sanHistory[index * 2] : ""
                                                font.family: "JetBrains Mono"
                                                font.pixelSize: 13
                                                color: pal.ink
                                            }
                                            Label {
                                                Layout.fillWidth: true
                                                text: (index * 2 + 1 < backend.sanHistory.length) ? backend.sanHistory[index * 2 + 1] : ""
                                                font.family: "JetBrains Mono"
                                                font.pixelSize: 13
                                                color: pal.ink
                                            }
                                        }
                                    }

                                    Label {
                                        anchors.centerIn: parent
                                        visible: backend.sanHistory.length === 0
                                        text: qsTr("No moves played yet")
                                        font.pixelSize: 12
                                        color: pal.mutedDim
                                    }
                                }
                            }
                        }

                        // Contextual Zen Action Controls
                        ColumnLayout {
                            Layout.fillWidth: true
                            spacing: 8

                            RowLayout {
                                Layout.fillWidth: true
                                spacing: 8

                                Button {
                                    objectName: "playButton"
                                    Layout.fillWidth: true
                                    highlighted: true
                                    Material.roundedScale: theme.radius
                                    onClicked: playHubDialog.open()
                                    contentItem: Label {
                                        text: "+ " + qsTr("Play")
                                        color: pal.onAccent
                                        font.pixelSize: 13
                                        font.weight: Font.DemiBold
                                        horizontalAlignment: Text.AlignHCenter
                                        verticalAlignment: Text.AlignVCenter
                                    }
                                }

                                Button {
                                    visible: backend.hasAscentRun
                                    Material.roundedScale: theme.radius
                                    onClicked: ascentDialog.open()
                                    contentItem: Label {
                                        text: backend.ascentFinished ? qsTr("Ascent") : ("▲ " + backend.ascentCurrentRungElo)
                                        color: pal.accent
                                        font.family: "JetBrains Mono"
                                        font.pixelSize: 12
                                        font.weight: Font.DemiBold
                                        horizontalAlignment: Text.AlignHCenter
                                        verticalAlignment: Text.AlignVCenter
                                    }
                                }
                            }

                            RowLayout {
                                Layout.fillWidth: true
                                spacing: 6

                                Button {
                                    visible: backend.allowsCoachingHint || backend.isPuzzleMode
                                    enabled: backend.canRequestCoachingHint || (backend.isPuzzleMode && !backend.puzzleSolved)
                                    Layout.fillWidth: true
                                    flat: true
                                    Material.roundedScale: theme.radius
                                    onClicked: backend.requestCoachingHint()
                                    contentItem: Label {
                                        text: qsTr("Hint")
                                        color: enabled ? (backend.hasCoachingHint ? pal.accent : pal.ink) : pal.mutedDim
                                        font.pixelSize: 12
                                        horizontalAlignment: Text.AlignHCenter
                                        verticalAlignment: Text.AlignVCenter
                                    }
                                }

                                Button {
                                    visible: backend.allowsUndo
                                    enabled: backend.canUndo
                                    Layout.fillWidth: true
                                    flat: true
                                    Material.roundedScale: theme.radius
                                    onClicked: backend.undoMove()
                                    contentItem: Label {
                                        text: qsTr("Undo")
                                        color: enabled ? pal.ink : pal.mutedDim
                                        font.pixelSize: 12
                                        horizontalAlignment: Text.AlignHCenter
                                        verticalAlignment: Text.AlignVCenter
                                    }
                                }

                                Button {
                                    visible: backend.mode !== "vs_computer" && !backend.isPuzzleMode
                                    Layout.fillWidth: true
                                    flat: true
                                    Material.roundedScale: theme.radius
                                    onClicked: backend.toggleFlipBoard()
                                    contentItem: Label {
                                        text: qsTr("Flip")
                                        color: pal.ink
                                        font.pixelSize: 12
                                        horizontalAlignment: Text.AlignHCenter
                                        verticalAlignment: Text.AlignVCenter
                                    }
                                }

                                Button {
                                    objectName: "settingsButton"
                                    Layout.fillWidth: true
                                    flat: true
                                    Material.roundedScale: theme.radius
                                    onClicked: settingsDialog.open()
                                    contentItem: Label {
                                        text: qsTr("Settings")
                                        color: pal.ink
                                        font.pixelSize: 12
                                        horizontalAlignment: Text.AlignHCenter
                                        verticalAlignment: Text.AlignVCenter
                                    }
                                }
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
            opacity: zenExitArea.containsMouse ? 0.95 : 0.55

            Label {
                anchors.centerIn: parent
                text: "✕"
                font.pixelSize: 13
                color: pal.muted
            }
            MouseArea {
                id: zenExitArea
                anchors.fill: parent
                hoverEnabled: true
                cursorShape: Qt.PointingHandCursor
                onClicked: backend.toggleZenMode()
            }
        }

        // Game-End Cinema Overlay (click or Space to dismiss immediately)
        Rectangle {
            visible: backend.gameEndOverlayVisible
            anchors.fill: parent
            color: pal.scrim

            Rectangle {
                anchors.centerIn: parent
                width: 380
                implicitHeight: gameEndCol.implicitHeight + 48
                radius: win.cornerRadius + 4
                color: pal.surfaceElev
                border.width: 1.5
                border.color: pal.accent

                ColumnLayout {
                    id: gameEndCol
                    anchors.fill: parent
                    anchors.margins: 24
                    spacing: 10

                    PieceGlyphItem {
                        Layout.alignment: Qt.AlignHCenter
                        Layout.preferredWidth: 64
                        Layout.preferredHeight: 64
                        pieceType: "king"
                        isWhite: Boolean(backend.gameEndOverlayData.winnerIsWhite)
                        tableKey: backend.activeTable
                        themeSource: theme
                    }
                    Label {
                        Layout.alignment: Qt.AlignHCenter
                        text: backend.gameEndOverlayData.title || ""
                        font.pixelSize: 24
                        font.weight: Font.DemiBold
                        color: pal.ink
                    }
                    Label {
                        Layout.alignment: Qt.AlignHCenter
                        text: backend.gameEndOverlayData.subtitle || ""
                        font.pixelSize: 14
                        color: pal.accent
                    }
                    Label {
                        Layout.alignment: Qt.AlignHCenter
                        text: qsTr("Click anywhere or press Space to continue")
                        font.family: "JetBrains Mono"
                        font.pixelSize: 11
                        color: pal.muted
                    }
                }
            }

            MouseArea {
                anchors.fill: parent
                cursorShape: Qt.PointingHandCursor
                onClicked: backend.dismissGameEndOverlay()
            }
        }

        // Ascent Finale Ceremony Overlay (click or Space to dismiss)
        Rectangle {
            visible: backend.ascentCeremonyVisible
            anchors.fill: parent
            color: pal.scrim

            Rectangle {
                anchors.centerIn: parent
                width: 420
                implicitHeight: cerCol.implicitHeight + 52
                radius: win.cornerRadius + 4
                color: pal.surfaceElev
                border.width: 2
                border.color: pal.accent

                ColumnLayout {
                    id: cerCol
                    anchors.fill: parent
                    anchors.margins: 26
                    spacing: 12

                    PieceGlyphItem {
                        Layout.alignment: Qt.AlignHCenter
                        Layout.preferredWidth: 72
                        Layout.preferredHeight: 72
                        pieceType: backend.ascentCeremonyData.rankPiece || "king"
                        isWhite: true
                        tableKey: backend.activeTable
                        themeSource: theme
                    }
                    Label {
                        Layout.alignment: Qt.AlignHCenter
                        text: Boolean(backend.ascentCeremonyData.isNewRecord)
                                  ? (qsTr("New Record") + " · " + (backend.ascentCeremonyData.runElo || 0))
                                  : (qsTr("Ascent Complete") + " · " + (backend.ascentCeremonyData.runElo || 0))
                        font.pixelSize: 22
                        font.weight: Font.DemiBold
                        color: pal.accent
                    }
                    Label {
                        Layout.alignment: Qt.AlignHCenter
                        text: (backend.ascentCeremonyData.rankLabel || "") + " · " + (backend.ascentCeremonyData.summary || "")
                        font.pixelSize: 14
                        color: pal.ink
                    }
                    RowLayout {
                        Layout.alignment: Qt.AlignHCenter
                        spacing: 24
                        ColumnLayout {
                            spacing: 2
                            Label { Layout.alignment: Qt.AlignHCenter; text: String(backend.ascentCeremonyData.runElo || 0); font.family: "JetBrains Mono"; font.pixelSize: 20; font.weight: Font.DemiBold; color: pal.ink }
                            Label { Layout.alignment: Qt.AlignHCenter; text: qsTr("Run Elo"); font.pixelSize: 11; color: pal.muted }
                        }
                        ColumnLayout {
                            spacing: 2
                            Label { Layout.alignment: Qt.AlignHCenter; text: String(backend.ascentCeremonyData.playQualityElo || 0); font.family: "JetBrains Mono"; font.pixelSize: 20; font.weight: Font.DemiBold; color: pal.ink }
                            Label { Layout.alignment: Qt.AlignHCenter; text: qsTr("Play Quality"); font.pixelSize: 11; color: pal.muted }
                        }
                        ColumnLayout {
                            spacing: 2
                            Label { Layout.alignment: Qt.AlignHCenter; text: String(backend.ascentCeremonyData.accuracyPercent || 0) + "%"; font.family: "JetBrains Mono"; font.pixelSize: 20; font.weight: Font.DemiBold; color: pal.accent }
                            Label { Layout.alignment: Qt.AlignHCenter; text: qsTr("Accuracy"); font.pixelSize: 11; color: pal.muted }
                        }
                    }
                    Label {
                        Layout.alignment: Qt.AlignHCenter
                        text: qsTr("Click anywhere or press Space to continue")
                        font.family: "JetBrains Mono"
                        font.pixelSize: 11
                        color: pal.muted
                    }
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
            text: qsTr("Tip your King to concede this game?")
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
