import QtQuick
import QtQuick.Controls
import QtQuick.Controls.Material
import QtQuick.Layouts
import Reti 1.0

Dialog {
    id: dlg
    anchors.centerIn: Overlay.overlay
    modal: true
    focus: true
    padding: 0
    width: Math.min(540, parent ? parent.width - 32 : 540)
    Material.roundedScale: theme.radius

    signal openAscentRequested()

    readonly property var pal: backend.palette
    property string section: "computer" // "computer" | "two_player" | "puzzles"
    property string twoPlayerMode: backend.mode === "tabletop" ? "tabletop" : "pass_and_play"
    property string chosenSide: "white"
    property string chosenDifficulty: backend.difficulty
    property string chosenClock: backend.clockPreset
    property string puzzleTier: ""
    property int focusGroup: -1

    readonly property var difficultyTiers: [
        { id: "sprout", label: qsTr("Sprout"), elo: "~600" },
        { id: "casual", label: qsTr("Casual"), elo: "~1000" },
        { id: "club",   label: qsTr("Club"),   elo: "~1400" },
        { id: "strong", label: qsTr("Strong"), elo: "~1800" },
        { id: "master", label: qsTr("Master"), elo: "~2200" }
    ]
    readonly property int difficultyIndex: {
        for (var i = 0; i < dlg.difficultyTiers.length; ++i) {
            if (dlg.difficultyTiers[i].id === dlg.chosenDifficulty) return i
        }
        return 1
    }

    function openSection(sec) {
        dlg.section = sec
        dlg.open()
    }

    function cycleArray(arr, cur, delta) {
        var idx = arr.indexOf(cur)
        if (idx < 0) idx = 0
        return arr[(idx + delta + arr.length) % arr.length]
    }

    function stepGroupHorizontal(delta) {
        var clocks = ["untimed", "3+2", "5+0", "10+0", "15+10"]
        if (dlg.section === "computer") {
            if (dlg.focusGroup <= 0) {
                dlg.focusGroup = 0
                dlg.chosenSide = dlg.cycleArray(["white", "random", "black"], dlg.chosenSide, delta)
            } else if (dlg.focusGroup === 1) {
                var nextIdx = Math.max(0, Math.min(4, dlg.difficultyIndex + delta))
                dlg.chosenDifficulty = dlg.difficultyTiers[nextIdx].id
            } else {
                dlg.chosenClock = dlg.cycleArray(clocks, dlg.chosenClock, delta)
            }
        } else if (dlg.section === "two_player") {
            if (dlg.focusGroup <= 0) {
                dlg.focusGroup = 0
                dlg.twoPlayerMode = (dlg.twoPlayerMode === "pass_and_play") ? "tabletop" : "pass_and_play"
            } else {
                dlg.chosenClock = dlg.cycleArray(clocks, dlg.chosenClock, delta)
            }
        } else {
            dlg.puzzleTier = dlg.cycleArray(["", "warmup", "club", "sharp", "master"], dlg.puzzleTier, delta)
        }
    }

    function launchCurrentSelection() {
        if (dlg.section === "puzzles") {
            backend.startNextPuzzle(dlg.puzzleTier)
        } else {
            var modeToStart = (dlg.section === "computer") ? "vs_computer" : dlg.twoPlayerMode
            backend.startNewGame(modeToStart, dlg.chosenSide, dlg.chosenDifficulty, dlg.chosenClock)
        }
        dlg.close()
    }

    onAboutToShow: {
        dlg.focusGroup = -1
        dlg.chosenDifficulty = backend.difficulty
        dlg.chosenClock = backend.clockPreset
        if (backend.mode === "tabletop") dlg.twoPlayerMode = "tabletop"
        else if (backend.mode === "pass_and_play") dlg.twoPlayerMode = "pass_and_play"
    }
    onOpened: hubFlick.forceActiveFocus()

    background: Rectangle {
        color: pal.surfaceElev
        border.width: 1
        border.color: pal.hairline
        radius: Math.max(12, Math.min(16, theme.radius + 8))
    }

    contentItem: Flickable {
        id: hubFlick
        objectName: "playHubFlickable"
        focus: true
        implicitWidth: 536
        implicitHeight: Math.min((Overlay.overlay ? Overlay.overlay.height - 64 : 640), contentCol.implicitHeight + 36)
        contentWidth: width
        contentHeight: contentCol.implicitHeight + 36
        clip: true
        boundsBehavior: Flickable.StopAtBounds
        ScrollBar.vertical: ScrollBar { policy: ScrollBar.AsNeeded }

        Keys.onPressed: function(event) {
            var maxGrp = (dlg.section === "computer") ? 2 : (dlg.section === "two_player" ? 1 : 0)
            if (event.key === Qt.Key_1) { dlg.section = "computer"; dlg.focusGroup = 0; event.accepted = true }
            else if (event.key === Qt.Key_2) { dlg.section = "two_player"; dlg.focusGroup = 0; event.accepted = true }
            else if (event.key === Qt.Key_3) { dlg.section = "puzzles"; dlg.focusGroup = 0; event.accepted = true }
            else if (event.key === Qt.Key_A) { dlg.close(); dlg.openAscentRequested(); event.accepted = true }
            else if (event.key === Qt.Key_Down) {
                dlg.focusGroup = (dlg.focusGroup < 0) ? 0 : Math.min(maxGrp, dlg.focusGroup + 1)
                event.accepted = true
            } else if (event.key === Qt.Key_Up) {
                dlg.focusGroup = (dlg.focusGroup <= 0) ? 0 : (dlg.focusGroup - 1)
                event.accepted = true
            } else if (event.key === Qt.Key_Left) {
                dlg.stepGroupHorizontal(-1); event.accepted = true
            } else if (event.key === Qt.Key_Right) {
                dlg.stepGroupHorizontal(1); event.accepted = true
            } else if (event.key === Qt.Key_Return || event.key === Qt.Key_Enter) {
                dlg.launchCurrentSelection(); event.accepted = true
            } else if (event.key === Qt.Key_Escape) {
                dlg.close(); event.accepted = true
            }
        }

        ColumnLayout {
            id: contentCol
            x: 22
            y: 18
            width: hubFlick.width - 44
            spacing: 11

            // Sheet Header
            RowLayout {
                Layout.fillWidth: true
                spacing: 10
                ColumnLayout {
                    Layout.fillWidth: true
                    spacing: 1
                    Label {
                        Layout.fillWidth: true
                        text: qsTr("Play")
                        font.pixelSize: 20
                        font.weight: Font.DemiBold
                        color: pal.ink
                    }
                    Label {
                        Layout.fillWidth: true
                        text: qsTr("Choose a mode and set the table.")
                        font.pixelSize: 12
                        color: pal.muted
                    }
                }
                Rectangle {
                    Layout.preferredWidth: 30
                    Layout.preferredHeight: 30
                    radius: 15
                    color: closeArea.containsMouse ? pal.surfacePressed : pal.surface
                    border.width: 1
                    border.color: pal.hairline
                    RetiIconItem {
                        anchors.centerIn: parent
                        width: 13; height: 13
                        iconName: "close"
                        color: pal.muted
                        strokeWidth: 2.0
                    }
                    MouseArea {
                        id: closeArea
                        anchors.fill: parent
                        hoverEnabled: true
                        cursorShape: Qt.PointingHandCursor
                        onClicked: dlg.close()
                    }
                }
            }

            // 1. HERO BANNER — Ascent (Climb to Elo Fame)
            Rectangle {
                id: hubAscentBanner
                Layout.fillWidth: true
                implicitHeight: 88
                radius: 13
                clip: true
                border.width: 1.25
                border.color: hubAscentArea.containsMouse ? pal.accent : pal.accentHairline

                gradient: Gradient {
                    orientation: Gradient.Horizontal
                    GradientStop { position: 0.0; color: pal.accentWash }
                    GradientStop { position: 0.65; color: pal.surface }
                    GradientStop { position: 1.0; color: pal.surface }
                }

                MiniBoardPreviewItem {
                    anchors.right: parent.right
                    anchors.top: parent.top
                    anchors.bottom: parent.bottom
                    width: 196
                    opacity: 0.88
                    tableKey: backend.activeTable
                    layoutKind: "ascentStaircase"
                    themeSource: theme
                }

                RowLayout {
                    anchors.fill: parent
                    anchors.leftMargin: 14
                    anchors.rightMargin: 14
                    anchors.topMargin: 10
                    anchors.bottomMargin: 10
                    spacing: 12

                    ColumnLayout {
                        Layout.fillWidth: true
                        spacing: 2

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
                        }
                        Label {
                            text: qsTr("Ascent")
                            font.pixelSize: 17
                            font.weight: Font.DemiBold
                            color: pal.ink
                        }
                        Label {
                            Layout.fillWidth: true
                            text: qsTr("Climb against stronger bots until one loss ends the run.")
                            font.pixelSize: 11
                            color: pal.muted
                            elide: Text.ElideRight
                        }
                    }

                    MiniBoardPreviewItem {
                        Layout.preferredWidth: 42
                        Layout.preferredHeight: 42
                        tableKey: backend.activeTable
                        layoutKind: "ascentBadge"
                        pieceType: (backend.hasAscentRun && !backend.ascentFinished)
                                       ? (backend.ascentRunMap.rankPiece || "pawn")
                                       : (backend.ascentRecordMap.hasRecord
                                              ? (backend.ascentRecordMap.rankPiece || "knight")
                                              : "knight")
                        themeSource: theme
                    }

                    Rectangle {
                        Layout.preferredHeight: 28
                        implicitWidth: climbBtnRow.implicitWidth + 16
                        radius: 14
                        color: hubAscentArea.containsMouse ? pal.accentBright : pal.accent

                        RowLayout {
                            id: climbBtnRow
                            anchors.centerIn: parent
                            spacing: 4
                            Label {
                                text: (backend.hasAscentRun && !backend.ascentFinished) ? qsTr("Continue") : qsTr("Climb")
                                font.pixelSize: 12
                                font.weight: Font.DemiBold
                                color: pal.onAccent
                            }
                            RetiIconItem {
                                Layout.preferredWidth: 11
                                Layout.preferredHeight: 11
                                iconName: "chevronRight"
                                color: pal.onAccent
                                strokeWidth: 2.1
                            }
                        }
                    }
                }

                MouseArea {
                    id: hubAscentArea
                    anchors.fill: parent
                    hoverEnabled: true
                    cursorShape: Qt.PointingHandCursor
                    onClicked: {
                        dlg.close()
                        dlg.openAscentRequested()
                    }
                }
            }

            // 2. VISUAL MATCH CARDS — vs Computer | 2 Players
            RowLayout {
                Layout.fillWidth: true
                spacing: 10

                Rectangle {
                    id: compModeCard
                    readonly property bool sel: dlg.section === "computer"
                    Layout.fillWidth: true
                    implicitHeight: 84
                    radius: 12
                    color: compModeCard.sel ? pal.accentWash : (compModeArea.containsMouse ? pal.surfacePressed : pal.surface)
                    border.width: compModeCard.sel ? 1.5 : 1
                    border.color: compModeCard.sel ? pal.accent : pal.hairline

                    ColumnLayout {
                        anchors.fill: parent
                        anchors.margins: 9
                        spacing: 3

                        MiniBoardPreviewItem {
                            Layout.alignment: Qt.AlignHCenter
                            Layout.preferredWidth: 70
                            Layout.preferredHeight: 34
                            tableKey: backend.activeTable
                            layoutKind: "computerVignette"
                            themeSource: theme
                        }
                        Label {
                            Layout.alignment: Qt.AlignHCenter
                            text: qsTr("vs Computer")
                            font.pixelSize: 13
                            font.weight: Font.DemiBold
                            color: compModeCard.sel ? pal.accent : pal.ink
                        }
                        Label {
                            Layout.alignment: Qt.AlignHCenter
                            text: qsTr("Single match")
                            font.pixelSize: 11
                            color: pal.muted
                        }
                    }

                    MouseArea {
                        id: compModeArea
                        anchors.fill: parent
                        hoverEnabled: true
                        cursorShape: Qt.PointingHandCursor
                        onClicked: dlg.section = "computer"
                    }
                }

                Rectangle {
                    id: twoModeCard
                    readonly property bool sel: dlg.section === "two_player"
                    Layout.fillWidth: true
                    implicitHeight: 84
                    radius: 12
                    color: twoModeCard.sel ? pal.accentWash : (twoModeArea.containsMouse ? pal.surfacePressed : pal.surface)
                    border.width: twoModeCard.sel ? 1.5 : 1
                    border.color: twoModeCard.sel ? pal.accent : pal.hairline

                    ColumnLayout {
                        anchors.fill: parent
                        anchors.margins: 9
                        spacing: 3

                        MiniBoardPreviewItem {
                            Layout.alignment: Qt.AlignHCenter
                            Layout.preferredWidth: 70
                            Layout.preferredHeight: 34
                            tableKey: backend.activeTable
                            layoutKind: "humanVignette"
                            themeSource: theme
                        }
                        Label {
                            Layout.alignment: Qt.AlignHCenter
                            text: qsTr("2 Players")
                            font.pixelSize: 13
                            font.weight: Font.DemiBold
                            color: twoModeCard.sel ? pal.accent : pal.ink
                        }
                        Label {
                            Layout.alignment: Qt.AlignHCenter
                            text: qsTr("Human vs Human")
                            font.pixelSize: 11
                            color: pal.muted
                        }
                    }

                    MouseArea {
                        id: twoModeArea
                        anchors.fill: parent
                        hoverEnabled: true
                        cursorShape: Qt.PointingHandCursor
                        onClicked: dlg.section = "two_player"
                    }
                }
            }

            // 3. PUZZLES & STUDIES SELECTABLE STRIP
            Rectangle {
                id: puzModeCard
                readonly property bool sel: dlg.section === "puzzles"
                Layout.fillWidth: true
                implicitHeight: 46
                radius: 11
                color: puzModeCard.sel ? pal.accentWash : (puzModeArea.containsMouse ? pal.surfacePressed : pal.surface)
                border.width: puzModeCard.sel ? 1.25 : 1
                border.color: puzModeCard.sel ? pal.accent : pal.hairline

                RowLayout {
                    anchors.fill: parent
                    anchors.leftMargin: 12
                    anchors.rightMargin: 12
                    spacing: 10

                    Rectangle {
                        Layout.preferredWidth: 28
                        Layout.preferredHeight: 28
                        radius: 14
                        color: puzModeCard.sel ? pal.accent : pal.surfaceElev
                        border.width: 1
                        border.color: puzModeCard.sel ? pal.accent : pal.hairline

                        RetiIconItem {
                            anchors.centerIn: parent
                            width: 14; height: 14
                            iconName: "puzzle"
                            color: puzModeCard.sel ? pal.onAccent : pal.accent
                            strokeWidth: 1.85
                        }
                    }

                    Label {
                        text: qsTr("Puzzles & Studies")
                        font.pixelSize: 13
                        font.weight: Font.DemiBold
                        color: puzModeCard.sel ? pal.accent : pal.ink
                    }

                    Label {
                        Layout.fillWidth: true
                        text: "· " + backend.solvedPuzzleCount + " / " + backend.totalPuzzleCount + " " + qsTr("classic tactics & endgames")
                        font.family: "JetBrains Mono"
                        font.pixelSize: 11
                        color: pal.muted
                        elide: Text.ElideRight
                    }

                    RetiIconItem {
                        Layout.preferredWidth: 15
                        Layout.preferredHeight: 15
                        iconName: "chevronRight"
                        color: puzModeCard.sel ? pal.accent : pal.muted
                        strokeWidth: 1.85
                    }
                }

                MouseArea {
                    id: puzModeArea
                    anchors.fill: parent
                    hoverEnabled: true
                    cursorShape: Qt.PointingHandCursor
                    onClicked: dlg.section = puzModeCard.sel ? "computer" : "puzzles"
                }
            }

            Rectangle {
                Layout.fillWidth: true
                Layout.preferredHeight: 1
                color: pal.hairline
            }

            // 4A. CONTEXTUAL CONFIGURATOR: vs COMPUTER (Zero-Scroll Fit!)
            ColumnLayout {
                visible: dlg.section === "computer"
                Layout.fillWidth: true
                spacing: 9

                Label {
                    text: qsTr("PLAY AS")
                    font.pixelSize: 11
                    font.weight: Font.DemiBold
                    font.letterSpacing: 1.0
                    color: dlg.focusGroup === 0 ? pal.accent : pal.muted
                }

                // Visual Side Chips (White King / Yin-Yang / Black King)
                RowLayout {
                    Layout.fillWidth: true
                    spacing: 8

                    Repeater {
                        model: [
                            { id: "white", label: qsTr("White") },
                            { id: "random", label: qsTr("Random") },
                            { id: "black", label: qsTr("Black") }
                        ]
                        delegate: Rectangle {
                            id: sideChip
                            required property var modelData
                            readonly property bool sel: dlg.chosenSide === modelData.id
                            Layout.fillWidth: true
                            Layout.preferredHeight: 44
                            radius: 10
                            color: sideChip.sel ? pal.accentWash : (sideArea.containsMouse ? pal.surfacePressed : pal.surface)
                            border.width: sideChip.sel ? 1.5 : 1
                            border.color: sideChip.sel ? pal.accent : pal.hairline

                            RowLayout {
                                anchors.centerIn: parent
                                spacing: 7

                                Item {
                                    Layout.preferredWidth: 26
                                    Layout.preferredHeight: 26
                                    PieceGlyphItem {
                                        visible: sideChip.modelData.id !== "random"
                                        anchors.fill: parent
                                        pieceType: "king"
                                        isWhite: sideChip.modelData.id === "white"
                                        tableKey: backend.activeTable
                                        themeSource: theme
                                    }
                                    MiniBoardPreviewItem {
                                        visible: sideChip.modelData.id === "random"
                                        anchors.fill: parent
                                        tableKey: backend.activeTable
                                        layoutKind: "yinYangSide"
                                        themeSource: theme
                                    }
                                }

                                Label {
                                    text: sideChip.modelData.label
                                    font.pixelSize: 13
                                    font.weight: sideChip.sel ? Font.DemiBold : Font.Medium
                                    color: sideChip.sel ? pal.accent : pal.ink
                                }
                            }

                            MouseArea {
                                id: sideArea
                                anchors.fill: parent
                                hoverEnabled: true
                                cursorShape: Qt.PointingHandCursor
                                onClicked: dlg.chosenSide = sideChip.modelData.id
                            }
                        }
                    }
                }

                // TACTILE 5-STOP STRENGTH SLIDER (Sprout ~600 -> Master ~2200)
                RowLayout {
                    Layout.fillWidth: true
                    Layout.topMargin: 2
                    spacing: 8
                    Label {
                        text: qsTr("STRENGTH")
                        font.pixelSize: 11
                        font.weight: Font.DemiBold
                        font.letterSpacing: 1.0
                        color: dlg.focusGroup === 1 ? pal.accent : pal.muted
                    }
                    Rectangle {
                        Layout.preferredHeight: 20
                        implicitWidth: tierBadgeLbl.implicitWidth + 14
                        radius: 6
                        color: pal.accentWash
                        border.width: 1
                        border.color: pal.accentHairline
                        Label {
                            id: tierBadgeLbl
                            anchors.centerIn: parent
                            text: dlg.difficultyTiers[dlg.difficultyIndex].label + " · " + dlg.difficultyTiers[dlg.difficultyIndex].elo
                            font.family: "JetBrains Mono"
                            font.pixelSize: 11
                            font.weight: Font.DemiBold
                            color: pal.accent
                        }
                    }
                    Item { Layout.fillWidth: true }
                    Label {
                        text: backend.activeEngineLabel
                        font.family: "JetBrains Mono"
                        font.pixelSize: 11
                        color: pal.muted
                    }
                }

                Rectangle {
                    id: strengthCard
                    Layout.fillWidth: true
                    Layout.preferredHeight: 62
                    radius: 11
                    color: pal.surface
                    border.width: dlg.focusGroup === 1 ? 1.25 : 1
                    border.color: dlg.focusGroup === 1 ? pal.accent : pal.hairline

                    ColumnLayout {
                        anchors.fill: parent
                        anchors.leftMargin: 14
                        anchors.rightMargin: 14
                        anchors.topMargin: 10
                        anchors.bottomMargin: 8
                        spacing: 6

                        // Stepped Track + Interactive Thumb
                        Item {
                            id: trackArea
                            Layout.fillWidth: true
                            Layout.preferredHeight: 22
                            readonly property real padX: 12
                            readonly property real spanW: Math.max(1, width - padX * 2)
                            readonly property real thumbX: padX + (dlg.difficultyIndex / 4.0) * spanW

                            // Background track
                            Rectangle {
                                x: trackArea.padX
                                width: trackArea.spanW
                                height: 4
                                radius: 2
                                anchors.verticalCenter: parent.verticalCenter
                                color: pal.hairline
                            }

                            // Active filled track
                            Rectangle {
                                x: trackArea.padX
                                width: Math.max(0, trackArea.thumbX - trackArea.padX)
                                height: 4
                                radius: 2
                                anchors.verticalCenter: parent.verticalCenter
                                color: pal.accent
                                Behavior on width { NumberAnimation { duration: 120; easing.type: Easing.OutCubic } }
                            }

                            // 5 crisp stop dots
                            Repeater {
                                model: 5
                                delegate: Rectangle {
                                    required property int index
                                    width: 8
                                    height: 8
                                    radius: 4
                                    x: trackArea.padX + (index / 4.0) * trackArea.spanW - 4
                                    anchors.verticalCenter: parent.verticalCenter
                                    color: (index <= dlg.difficultyIndex) ? pal.accent : pal.surfaceElev
                                    border.width: 1.5
                                    border.color: (index <= dlg.difficultyIndex) ? pal.accent : pal.mutedDim
                                }
                            }

                            // Tactile circular thumb
                            Rectangle {
                                width: 18
                                height: 18
                                radius: 9
                                x: trackArea.thumbX - 9
                                anchors.verticalCenter: parent.verticalCenter
                                color: pal.accent
                                border.width: 2
                                border.color: pal.surfaceElev
                                Behavior on x { NumberAnimation { duration: 120; easing.type: Easing.OutCubic } }

                                Rectangle {
                                    anchors.centerIn: parent
                                    width: 6
                                    height: 6
                                    radius: 3
                                    color: pal.onAccent
                                }
                            }

                            MouseArea {
                                anchors.fill: parent
                                cursorShape: Qt.PointingHandCursor
                                function updateFromX(mx) {
                                    var t = Math.max(0, Math.min(1, (mx - trackArea.padX) / trackArea.spanW))
                                    var idx = Math.round(t * 4)
                                    dlg.chosenDifficulty = dlg.difficultyTiers[idx].id
                                }
                                onPressed: function(mouse) { updateFromX(mouse.x) }
                                onPositionChanged: function(mouse) { if (pressed) updateFromX(mouse.x) }
                            }
                        }

                        // Aligned 5-stop tier labels positioned dead-center beneath each stop dot!
                        Item {
                            Layout.fillWidth: true
                            Layout.preferredHeight: 16

                            Repeater {
                                model: dlg.difficultyTiers
                                delegate: Label {
                                    required property var modelData
                                    required property int index
                                    readonly property bool sel: dlg.difficultyIndex === index
                                    readonly property real stopX: trackArea.padX + (index / 4.0) * trackArea.spanW
                                    x: index === 0
                                           ? Math.max(0, stopX - 6)
                                           : (index === 4
                                                  ? Math.min(parent.width - width, stopX - width + 6)
                                                  : Math.round(stopX - width * 0.5))
                                    anchors.verticalCenter: parent.verticalCenter
                                    text: modelData.label
                                    font.pixelSize: 11
                                    font.weight: sel ? Font.DemiBold : Font.Normal
                                    color: sel ? pal.accent : pal.muted

                                    MouseArea {
                                        anchors.fill: parent
                                        anchors.margins: -4
                                        cursorShape: Qt.PointingHandCursor
                                        onClicked: dlg.chosenDifficulty = modelData.id
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4B. CONTEXTUAL CONFIGURATOR: 2 PLAYERS (Visual 4×4 Mini-Boards)
            ColumnLayout {
                visible: dlg.section === "two_player"
                Layout.fillWidth: true
                spacing: 9

                Label {
                    text: qsTr("BOARD LAYOUT")
                    font.pixelSize: 11
                    font.weight: Font.DemiBold
                    font.letterSpacing: 1.0
                    color: dlg.focusGroup === 0 ? pal.accent : pal.muted
                }

                RowLayout {
                    Layout.fillWidth: true
                    spacing: 10

                    Repeater {
                        model: [
                            { id: "pass_and_play", kind: "passAndPlay4x4", title: qsTr("Pass & play"), sub: qsTr("Auto-flips each turn") },
                            { id: "tabletop", kind: "tabletop4x4", title: qsTr("Tabletop"), sub: qsTr("Opposite pieces rotated 180°") }
                        ]
                        delegate: Rectangle {
                            id: layoutCard
                            required property var modelData
                            readonly property bool sel: dlg.twoPlayerMode === modelData.id
                            Layout.fillWidth: true
                            implicitHeight: 138
                            radius: 12
                            color: layoutCard.sel ? pal.accentWash : (layoutArea.containsMouse ? pal.surfacePressed : pal.surface)
                            border.width: layoutCard.sel ? 1.5 : 1
                            border.color: layoutCard.sel ? pal.accent : pal.hairline

                            ColumnLayout {
                                anchors.fill: parent
                                anchors.margins: 10
                                spacing: 5

                                MiniBoardPreviewItem {
                                    Layout.alignment: Qt.AlignHCenter
                                    Layout.preferredWidth: 74
                                    Layout.preferredHeight: 74
                                    tableKey: backend.activeTable
                                    layoutKind: layoutCard.modelData.kind
                                    themeSource: theme
                                }
                                Label {
                                    Layout.alignment: Qt.AlignHCenter
                                    text: layoutCard.modelData.title
                                    font.pixelSize: 13
                                    font.weight: Font.DemiBold
                                    color: layoutCard.sel ? pal.accent : pal.ink
                                }
                                Label {
                                    Layout.alignment: Qt.AlignHCenter
                                    text: layoutCard.modelData.sub
                                    font.pixelSize: 11
                                    color: pal.muted
                                }
                            }

                            MouseArea {
                                id: layoutArea
                                anchors.fill: parent
                                hoverEnabled: true
                                cursorShape: Qt.PointingHandCursor
                                onClicked: dlg.twoPlayerMode = layoutCard.modelData.id
                            }
                        }
                    }
                }
            }

            // SHARED CLOCK & START MATCH CTA (for vs Computer & 2 Players)
            ColumnLayout {
                visible: dlg.section !== "puzzles"
                Layout.fillWidth: true
                spacing: 8

                Label {
                    text: qsTr("CLOCK")
                    font.pixelSize: 11
                    font.weight: Font.DemiBold
                    font.letterSpacing: 1.0
                    color: ((dlg.section === "computer" && dlg.focusGroup === 2) ||
                            (dlg.section === "two_player" && dlg.focusGroup === 1))
                               ? pal.accent : pal.muted
                }

                RowLayout {
                    Layout.fillWidth: true
                    spacing: 6
                    Repeater {
                        model: ["untimed", "3+2", "5+0", "10+0", "15+10"]
                        delegate: Rectangle {
                            id: clkChip
                            required property string modelData
                            readonly property bool sel: dlg.chosenClock === modelData
                            Layout.fillWidth: true
                            Layout.preferredHeight: 34
                            radius: 8
                            color: clkChip.sel ? pal.accent : (clkArea.containsMouse ? pal.surfacePressed : pal.surface)
                            border.width: 1
                            border.color: clkChip.sel ? pal.accent : pal.hairline

                            Label {
                                anchors.centerIn: parent
                                text: clkChip.modelData === "untimed" ? qsTr("Untimed") : clkChip.modelData
                                font.family: "JetBrains Mono"
                                font.pixelSize: 12
                                font.weight: clkChip.sel ? Font.DemiBold : Font.Normal
                                color: clkChip.sel ? pal.onAccent : pal.ink
                            }
                            MouseArea {
                                id: clkArea
                                anchors.fill: parent
                                hoverEnabled: true
                                cursorShape: Qt.PointingHandCursor
                                onClicked: dlg.chosenClock = clkChip.modelData
                            }
                        }
                    }
                }

                Rectangle {
                    Layout.fillWidth: true
                    Layout.topMargin: 4
                    Layout.preferredHeight: 42
                    radius: 11
                    color: startBtnArea.containsMouse ? pal.accentBright : pal.accent

                    Label {
                        anchors.centerIn: parent
                        text: qsTr("Start match")
                        font.pixelSize: 14
                        font.weight: Font.DemiBold
                        color: pal.onAccent
                    }

                    MouseArea {
                        id: startBtnArea
                        anchors.fill: parent
                        hoverEnabled: true
                        cursorShape: Qt.PointingHandCursor
                        onClicked: dlg.launchCurrentSelection()
                    }
                }
            }

            // 4C. CONTEXTUAL CONFIGURATOR: PUZZLES & STUDIES
            ColumnLayout {
                visible: dlg.section === "puzzles"
                Layout.fillWidth: true
                spacing: 10

                Rectangle {
                    Layout.fillWidth: true
                    Layout.preferredHeight: 42
                    radius: 11
                    color: nextPuzArea.containsMouse ? pal.accentBright : pal.accent

                    Label {
                        anchors.centerIn: parent
                        text: backend.solvedPuzzleCount === 0 ? qsTr("Start first puzzle") : qsTr("Play next puzzle")
                        font.pixelSize: 14
                        font.weight: Font.DemiBold
                        color: pal.onAccent
                    }

                    MouseArea {
                        id: nextPuzArea
                        anchors.fill: parent
                        hoverEnabled: true
                        cursorShape: Qt.PointingHandCursor
                        onClicked: {
                            backend.startNextPuzzle(dlg.puzzleTier)
                            dlg.close()
                        }
                    }
                }

                // Tier filter pills
                RowLayout {
                    Layout.fillWidth: true
                    spacing: 6
                    Repeater {
                        model: [
                            { id: "", label: qsTr("All") },
                            { id: "warmup", label: qsTr("Warm-up") },
                            { id: "club", label: qsTr("Club") },
                            { id: "sharp", label: qsTr("Sharp") },
                            { id: "master", label: qsTr("Master") }
                        ]
                        delegate: Rectangle {
                            id: tierPill
                            required property var modelData
                            readonly property bool sel: dlg.puzzleTier === modelData.id
                            Layout.fillWidth: true
                            Layout.preferredHeight: 30
                            radius: 8
                            color: tierPill.sel ? pal.accent : (tierArea.containsMouse ? pal.surfacePressed : pal.surface)
                            border.width: 1
                            border.color: tierPill.sel ? pal.accent : pal.hairline

                            Label {
                                anchors.centerIn: parent
                                text: tierPill.modelData.label
                                font.pixelSize: 11
                                font.weight: tierPill.sel ? Font.DemiBold : Font.Normal
                                color: tierPill.sel ? pal.onAccent : pal.ink
                            }
                            MouseArea {
                                id: tierArea
                                anchors.fill: parent
                                hoverEnabled: true
                                cursorShape: Qt.PointingHandCursor
                                onClicked: dlg.puzzleTier = tierPill.modelData.id
                            }
                        }
                    }
                }

                // Puzzle catalog list
                ColumnLayout {
                    Layout.fillWidth: true
                    spacing: 6

                    Repeater {
                        model: backend.puzzleList
                        delegate: Rectangle {
                            id: puzRow
                            required property var modelData
                            visible: dlg.puzzleTier === "" || modelData.tier === dlg.puzzleTier
                            Layout.fillWidth: true
                            Layout.preferredHeight: visible ? 42 : 0
                            radius: 10
                            color: modelData.active ? pal.accentWash : (puzRowArea.containsMouse ? pal.surfacePressed : pal.surface)
                            border.width: 1
                            border.color: modelData.active ? pal.accent : pal.hairline

                            RowLayout {
                                anchors.fill: parent
                                anchors.leftMargin: 12
                                anchors.rightMargin: 12
                                spacing: 10

                                Rectangle {
                                    Layout.preferredWidth: 20
                                    Layout.preferredHeight: 20
                                    radius: 10
                                    color: puzRow.modelData.solved ? pal.accent : "transparent"
                                    border.width: 1.2
                                    border.color: puzRow.modelData.solved ? pal.accent : pal.hairline

                                    RetiIconItem {
                                        visible: puzRow.modelData.solved
                                        anchors.centerIn: parent
                                        width: 12; height: 12
                                        iconName: "check"
                                        color: pal.onAccent
                                        strokeWidth: 2.2
                                    }
                                }

                                Label {
                                    Layout.fillWidth: true
                                    text: puzRow.modelData.title
                                    font.pixelSize: 13
                                    font.weight: puzRow.modelData.active ? Font.DemiBold : Font.Medium
                                    color: puzRow.modelData.active ? pal.accent : pal.ink
                                    elide: Text.ElideRight
                                }

                                Label {
                                    text: puzRow.modelData.theme + " · " + puzRow.modelData.tierLabel
                                    font.family: "JetBrains Mono"
                                    font.pixelSize: 10
                                    color: pal.muted
                                }
                            }

                            MouseArea {
                                id: puzRowArea
                                anchors.fill: parent
                                hoverEnabled: true
                                cursorShape: Qt.PointingHandCursor
                                onClicked: {
                                    backend.startPuzzle(puzRow.modelData.id)
                                    dlg.close()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
