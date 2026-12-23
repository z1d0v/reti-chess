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
    signal requestResign()

    readonly property var pal: backend.palette
    property string section: "computer" // "computer" | "two_player" | "puzzles"
    property string twoPlayerMode: backend.mode === "tabletop" ? "tabletop" : "pass_and_play"
    property string chosenSide: "white"
    property string chosenDifficulty: backend.difficulty
    property string chosenClock: backend.clockPreset
    property string puzzleTier: ""
    property int focusGroup: -1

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
                dlg.chosenDifficulty = dlg.cycleArray(["sprout", "casual", "club", "strong", "master"], dlg.chosenDifficulty, delta)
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
        focus: true
        implicitWidth: 536
        implicitHeight: Math.min((Overlay.overlay ? Overlay.overlay.height - 84 : 620), contentCol.implicitHeight + 40)
        contentWidth: width
        contentHeight: contentCol.implicitHeight + 40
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
            y: 20
            width: hubFlick.width - 44
            spacing: 14

            // Sheet Header
            RowLayout {
                Layout.fillWidth: true
                spacing: 10
                ColumnLayout {
                    Layout.fillWidth: true
                    spacing: 2
                    Label {
                        Layout.fillWidth: true
                        text: qsTr("Play")
                        font.pixelSize: 21
                        font.weight: Font.DemiBold
                        color: pal.ink
                    }
                    Label {
                        Layout.fillWidth: true
                        text: qsTr("Choose a mode and set the table.")
                        font.pixelSize: 13
                        color: pal.muted
                    }
                }
                Rectangle {
                    Layout.preferredWidth: 32
                    Layout.preferredHeight: 32
                    radius: 16
                    color: closeArea.containsMouse ? pal.surfacePressed : pal.surface
                    border.width: 1
                    border.color: pal.hairline
                    RetiIconItem {
                        anchors.centerIn: parent
                        width: 14; height: 14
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
                implicitHeight: 108
                radius: 14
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
                    width: 210
                    opacity: 0.88
                    tableKey: backend.activeTable
                    layoutKind: "ascentStaircase"
                    themeSource: theme
                }

                RowLayout {
                    anchors.fill: parent
                    anchors.margins: 14
                    spacing: 12

                    ColumnLayout {
                        Layout.fillWidth: true
                        spacing: 3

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
                            font.pixelSize: 18
                            font.weight: Font.DemiBold
                            color: pal.ink
                        }
                        Label {
                            Layout.fillWidth: true
                            text: qsTr("Climb against stronger bots until one loss ends the run.")
                            font.pixelSize: 12
                            color: pal.muted
                            elide: Text.ElideRight
                        }
                    }

                    MiniBoardPreviewItem {
                        Layout.preferredWidth: 46
                        Layout.preferredHeight: 46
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
                        Layout.preferredHeight: 30
                        implicitWidth: climbBtnRow.implicitWidth + 18
                        radius: 15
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
                    implicitHeight: 104
                    radius: 12
                    color: compModeCard.sel ? pal.accentWash : (compModeArea.containsMouse ? pal.surfacePressed : pal.surface)
                    border.width: compModeCard.sel ? 1.5 : 1
                    border.color: compModeCard.sel ? pal.accent : pal.hairline

                    ColumnLayout {
                        anchors.fill: parent
                        anchors.margins: 12
                        spacing: 4

                        MiniBoardPreviewItem {
                            Layout.alignment: Qt.AlignHCenter
                            Layout.preferredWidth: 82
                            Layout.preferredHeight: 42
                            tableKey: backend.activeTable
                            layoutKind: "computerVignette"
                            themeSource: theme
                        }
                        Label {
                            Layout.alignment: Qt.AlignHCenter
                            text: qsTr("vs Computer")
                            font.pixelSize: 14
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
                    implicitHeight: 104
                    radius: 12
                    color: twoModeCard.sel ? pal.accentWash : (twoModeArea.containsMouse ? pal.surfacePressed : pal.surface)
                    border.width: twoModeCard.sel ? 1.5 : 1
                    border.color: twoModeCard.sel ? pal.accent : pal.hairline

                    ColumnLayout {
                        anchors.fill: parent
                        anchors.margins: 12
                        spacing: 4

                        MiniBoardPreviewItem {
                            Layout.alignment: Qt.AlignHCenter
                            Layout.preferredWidth: 82
                            Layout.preferredHeight: 42
                            tableKey: backend.activeTable
                            layoutKind: "humanVignette"
                            themeSource: theme
                        }
                        Label {
                            Layout.alignment: Qt.AlignHCenter
                            text: qsTr("2 Players")
                            font.pixelSize: 14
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
                implicitHeight: 54
                radius: 12
                color: puzModeCard.sel ? pal.accentWash : (puzModeArea.containsMouse ? pal.surfacePressed : pal.surface)
                border.width: puzModeCard.sel ? 1.25 : 1
                border.color: puzModeCard.sel ? pal.accent : pal.hairline

                RowLayout {
                    anchors.fill: parent
                    anchors.leftMargin: 13
                    anchors.rightMargin: 13
                    spacing: 10

                    Rectangle {
                        Layout.preferredWidth: 32
                        Layout.preferredHeight: 32
                        radius: 16
                        color: puzModeCard.sel ? pal.accent : pal.surfaceElev
                        border.width: 1
                        border.color: puzModeCard.sel ? pal.accent : pal.hairline

                        RetiIconItem {
                            anchors.centerIn: parent
                            width: 16; height: 16
                            iconName: "puzzle"
                            color: puzModeCard.sel ? pal.onAccent : pal.accent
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
                            color: puzModeCard.sel ? pal.accent : pal.ink
                        }
                        Label {
                            text: backend.solvedPuzzleCount + " / " + backend.totalPuzzleCount + " " + qsTr("classic tactics & endgames")
                            font.family: "JetBrains Mono"
                            font.pixelSize: 11
                            color: pal.muted
                        }
                    }

                    RetiIconItem {
                        Layout.preferredWidth: 16
                        Layout.preferredHeight: 16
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

            // 4A. CONTEXTUAL CONFIGURATOR: vs COMPUTER
            ColumnLayout {
                visible: dlg.section === "computer"
                Layout.fillWidth: true
                spacing: 12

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
                            Layout.preferredHeight: 54
                            radius: 10
                            color: sideChip.sel ? pal.accentWash : (sideArea.containsMouse ? pal.surfacePressed : pal.surface)
                            border.width: sideChip.sel ? 1.5 : 1
                            border.color: sideChip.sel ? pal.accent : pal.hairline

                            RowLayout {
                                anchors.centerIn: parent
                                spacing: 8

                                Item {
                                    Layout.preferredWidth: 28
                                    Layout.preferredHeight: 28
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

                RowLayout {
                    Layout.fillWidth: true
                    Label {
                        text: qsTr("STRENGTH")
                        font.pixelSize: 11
                        font.weight: Font.DemiBold
                        font.letterSpacing: 1.0
                        color: dlg.focusGroup === 1 ? pal.accent : pal.muted
                    }
                    Item { Layout.fillWidth: true }
                    Label {
                        text: backend.activeEngineLabel
                        font.family: "JetBrains Mono"
                        font.pixelSize: 11
                        color: pal.muted
                    }
                }

                // Vertical Strength Rows with 5 Rising Elo Bars
                ColumnLayout {
                    Layout.fillWidth: true
                    spacing: 6

                    Repeater {
                        model: [
                            { id: "sprout", label: qsTr("Sprout"), elo: "~600", level: 1 },
                            { id: "casual", label: qsTr("Casual"), elo: "~1000", level: 2 },
                            { id: "club", label: qsTr("Club"), elo: "~1400", level: 3 },
                            { id: "strong", label: qsTr("Strong"), elo: "~1800", level: 4 },
                            { id: "master", label: qsTr("Master"), elo: "~2200", level: 5 }
                        ]
                        delegate: Rectangle {
                            id: diffRow
                            required property var modelData
                            readonly property bool sel: dlg.chosenDifficulty === modelData.id
                            Layout.fillWidth: true
                            Layout.preferredHeight: 42
                            radius: 10
                            color: diffRow.sel ? pal.accentWash : (diffArea.containsMouse ? pal.surfacePressed : pal.surface)
                            border.width: diffRow.sel ? 1.25 : 1
                            border.color: diffRow.sel ? pal.accent : pal.hairline

                            RowLayout {
                                anchors.fill: parent
                                anchors.leftMargin: 13
                                anchors.rightMargin: 13
                                spacing: 10

                                Label {
                                    text: diffRow.modelData.label
                                    font.pixelSize: 13
                                    font.weight: diffRow.sel ? Font.DemiBold : Font.Medium
                                    color: diffRow.sel ? pal.accent : pal.ink
                                }
                                Item { Layout.fillWidth: true }
                                Label {
                                    text: diffRow.modelData.elo
                                    font.family: "JetBrains Mono"
                                    font.pixelSize: 11
                                    color: diffRow.sel ? pal.accent : pal.muted
                                }

                                // 5 Rising Strength Bars
                                Row {
                                    spacing: 3
                                    Layout.alignment: Qt.AlignVCenter
                                    Repeater {
                                        model: 5
                                        delegate: Item {
                                            required property int index
                                            width: 4
                                            height: 16
                                            Rectangle {
                                                anchors.bottom: parent.bottom
                                                width: 4
                                                height: 4 + index * 3
                                                radius: 2
                                                color: (index < diffRow.modelData.level)
                                                           ? (diffRow.sel ? pal.accent : pal.inkSoft)
                                                           : pal.hairline
                                            }
                                        }
                                    }
                                }
                            }

                            MouseArea {
                                id: diffArea
                                anchors.fill: parent
                                hoverEnabled: true
                                cursorShape: Qt.PointingHandCursor
                                onClicked: dlg.chosenDifficulty = diffRow.modelData.id
                            }
                        }
                    }
                }
            }

            // 4B. CONTEXTUAL CONFIGURATOR: 2 PLAYERS (Visual 4×4 Mini-Boards)
            ColumnLayout {
                visible: dlg.section === "two_player"
                Layout.fillWidth: true
                spacing: 10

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
                            implicitHeight: 152
                            radius: 12
                            color: layoutCard.sel ? pal.accentWash : (layoutArea.containsMouse ? pal.surfacePressed : pal.surface)
                            border.width: layoutCard.sel ? 1.5 : 1
                            border.color: layoutCard.sel ? pal.accent : pal.hairline

                            ColumnLayout {
                                anchors.fill: parent
                                anchors.margins: 12
                                spacing: 6

                                MiniBoardPreviewItem {
                                    Layout.alignment: Qt.AlignHCenter
                                    Layout.preferredWidth: 80
                                    Layout.preferredHeight: 80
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
                spacing: 10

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
                    Layout.preferredHeight: 44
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
                        onClicked: {
                            var modeToStart = (dlg.section === "computer") ? "vs_computer" : dlg.twoPlayerMode
                            backend.startNewGame(modeToStart, dlg.chosenSide, dlg.chosenDifficulty, dlg.chosenClock)
                            dlg.close()
                        }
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
                            Layout.preferredHeight: visible ? 44 : 0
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

            // Quiet Resign backup link when a live game has moves
            Rectangle {
                visible: backend.canResign && backend.sanHistory.length > 0
                Layout.fillWidth: true
                Layout.preferredHeight: 38
                radius: 10
                color: resignBtnArea.containsMouse ? pal.dangerWash : "transparent"
                border.width: 1
                border.color: pal.hairline

                Label {
                    anchors.centerIn: parent
                    text: qsTr("Resign current game")
                    font.pixelSize: 12
                    font.weight: Font.Medium
                    color: pal.danger
                }
                MouseArea {
                    id: resignBtnArea
                    anchors.fill: parent
                    hoverEnabled: true
                    cursorShape: Qt.PointingHandCursor
                    onClicked: {
                        dlg.close()
                        dlg.requestResign()
                    }
                }
            }
        }
    }
}
