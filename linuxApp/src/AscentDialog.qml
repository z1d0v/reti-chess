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
    width: Math.min(500, parent ? parent.width - 32 : 500)
    Material.roundedScale: theme.radius

    signal requestEndAscent()

    readonly property var pal: backend.palette
    property int chosenStartElo: backend.ascentWarmStartElo > 0 ? backend.ascentWarmStartElo : 600
    property string chosenClock: "untimed"
    property int focusRow: -1

    onAboutToShow: {
        dlg.focusRow = -1
        dlg.chosenStartElo = backend.ascentWarmStartElo > 0 ? backend.ascentWarmStartElo : 600
    }
    onOpened: ascFlick.forceActiveFocus()

    background: Rectangle {
        color: pal.surfaceElev
        border.width: 1
        border.color: pal.hairline
        radius: Math.max(12, Math.min(16, theme.radius + 8))
    }

    contentItem: Flickable {
        id: ascFlick
        focus: true
        implicitWidth: 496
        implicitHeight: Math.min((Overlay.overlay ? Overlay.overlay.height - 84 : 620), ascCol.implicitHeight + 40)
        contentWidth: width
        contentHeight: ascCol.implicitHeight + 40
        clip: true
        boundsBehavior: Flickable.StopAtBounds
        ScrollBar.vertical: ScrollBar { policy: ScrollBar.AsNeeded }

        Keys.onPressed: function(event) {
            var clocks = ["untimed", "3+2", "5+0", "10+0", "15+10"]
            if (event.key === Qt.Key_Escape) { dlg.close(); event.accepted = true; return }
            if (!backend.hasAscentRun) {
                var hasWarm = backend.ascentWarmStartElo > 0
                if (event.key === Qt.Key_Up) {
                    dlg.focusRow = hasWarm ? 0 : 1; event.accepted = true
                } else if (event.key === Qt.Key_Down) {
                    dlg.focusRow = 1; event.accepted = true
                } else if (event.key === Qt.Key_Left || event.key === Qt.Key_Right) {
                    var d = (event.key === Qt.Key_Right) ? 1 : -1
                    if (hasWarm && dlg.focusRow === 0) {
                        dlg.chosenStartElo = (dlg.chosenStartElo === 600) ? backend.ascentWarmStartElo : 600
                    } else {
                        dlg.focusRow = 1
                        var ci = clocks.indexOf(dlg.chosenClock)
                        if (ci < 0) ci = 0
                        dlg.chosenClock = clocks[(ci + d + clocks.length) % clocks.length]
                    }
                    event.accepted = true
                } else if (event.key === Qt.Key_Return || event.key === Qt.Key_Enter) {
                    backend.startAscent(dlg.chosenStartElo, dlg.chosenClock)
                    dlg.close()
                    event.accepted = true
                }
            } else if (event.key === Qt.Key_Return || event.key === Qt.Key_Enter) {
                if (backend.ascentFinished) backend.replayAscentSameSetup()
                else if (!(backend.isAscentGame && !backend.isGameOver)) backend.launchNextAscentRung()
                dlg.close()
                event.accepted = true
            }
        }

        ColumnLayout {
            id: ascCol
            x: 22
            y: 20
            width: ascFlick.width - 44
            spacing: 14

            // Header (dynamic matching mobile AscentSheet)
            RowLayout {
                Layout.fillWidth: true
                spacing: 10
                ColumnLayout {
                    Layout.fillWidth: true
                    spacing: 2
                    Label {
                        text: !backend.hasAscentRun
                                  ? qsTr("Ascent")
                                  : (backend.ascentFinished
                                         ? qsTr("Ascent complete")
                                         : (qsTr("Ascent") + " · " + backend.ascentCurrentRungElo))
                        font.pixelSize: 21
                        font.weight: Font.DemiBold
                        color: pal.ink
                    }
                    Label {
                        Layout.fillWidth: true
                        text: !backend.hasAscentRun
                                  ? qsTr("Climb against stronger bots until one loss ends the run.")
                                  : (backend.ascentFinished
                                         ? qsTr("Final ladder rating & offline move-quality estimate.")
                                         : ((backend.ascentRunMap.wins || 0) + "W · "
                                            + (backend.ascentRunMap.draws || 0) + "D · "
                                            + backend.activeEngineLabel))
                        font.pixelSize: 12
                        color: pal.muted
                        wrapMode: Text.Wrap
                    }
                }
                Rectangle {
                    Layout.preferredWidth: 32
                    Layout.preferredHeight: 32
                    radius: 16
                    color: ascCloseArea.containsMouse ? pal.surfacePressed : pal.surface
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
                        id: ascCloseArea
                        anchors.fill: parent
                        hoverEnabled: true
                        cursorShape: Qt.PointingHandCursor
                        onClicked: dlg.close()
                    }
                }
            }

            // Personal Best Card (matches mobile PersonalBestCard)
            Rectangle {
                visible: Boolean(backend.ascentRecordMap.hasRecord)
                Layout.fillWidth: true
                implicitHeight: pbCol.implicitHeight + 28
                radius: 14
                color: pal.surface
                border.width: 1
                border.color: pal.accentHairline

                ColumnLayout {
                    id: pbCol
                    anchors.fill: parent
                    anchors.margins: 14
                    spacing: 10

                    RowLayout {
                        Layout.fillWidth: true
                        spacing: 12

                        MiniBoardPreviewItem {
                            Layout.preferredWidth: 44
                            Layout.preferredHeight: 44
                            tableKey: backend.activeTable
                            layoutKind: "ascentBadge"
                            pieceType: backend.ascentRecordMap.rankPiece || "pawn"
                            themeSource: theme
                        }
                        ColumnLayout {
                            Layout.fillWidth: true
                            spacing: 2
                            Label {
                                text: qsTr("PERSONAL BEST")
                                font.family: "JetBrains Mono"
                                font.pixelSize: 10
                                font.weight: Font.DemiBold
                                color: pal.accent
                            }
                            Label {
                                text: backend.ascentRecordMap.rankLabel || ""
                                font.pixelSize: 15
                                font.weight: Font.DemiBold
                                color: pal.ink
                            }
                        }
                        Rectangle {
                            Layout.preferredHeight: 34
                            implicitWidth: pbEloLbl.implicitWidth + 22
                            radius: 10
                            color: pal.accentWash
                            border.width: 1
                            border.color: pal.accentHairline
                            Label {
                                id: pbEloLbl
                                anchors.centerIn: parent
                                text: String(backend.ascentRecordMap.bestRunElo || 0)
                                font.family: "JetBrains Mono"
                                font.pixelSize: 18
                                font.weight: Font.DemiBold
                                color: pal.accent
                            }
                        }
                    }

                    Rectangle {
                        Layout.fillWidth: true
                        Layout.preferredHeight: 1
                        color: pal.hairline
                    }

                    RowLayout {
                        Layout.fillWidth: true
                        spacing: 8
                        ColumnLayout {
                            Layout.fillWidth: true; spacing: 2
                            Label { text: qsTr("PLAY QUALITY"); font.family: "JetBrains Mono"; font.pixelSize: 9; color: pal.muted }
                            Label { text: "~" + (backend.ascentRecordMap.bestPlayElo || 0); font.family: "JetBrains Mono"; font.pixelSize: 14; font.weight: Font.DemiBold; color: pal.ink }
                        }
                        ColumnLayout {
                            Layout.fillWidth: true; spacing: 2
                            Label { text: qsTr("BEST STREAK"); font.family: "JetBrains Mono"; font.pixelSize: 9; color: pal.muted }
                            Label { text: String(backend.ascentRecordMap.bestStreak || 0); font.family: "JetBrains Mono"; font.pixelSize: 14; font.weight: Font.DemiBold; color: pal.ink }
                        }
                        ColumnLayout {
                            Layout.fillWidth: true; spacing: 2
                            Label { text: qsTr("BEST ACC."); font.family: "JetBrains Mono"; font.pixelSize: 9; color: pal.muted }
                            Label { text: (backend.ascentRecordMap.bestAccuracy || 0) + "%"; font.family: "JetBrains Mono"; font.pixelSize: 14; font.weight: Font.DemiBold; color: pal.ink }
                        }
                        ColumnLayout {
                            Layout.fillWidth: true; spacing: 2
                            Label { text: qsTr("RUNS"); font.family: "JetBrains Mono"; font.pixelSize: 9; color: pal.muted }
                            Label { text: String(backend.ascentRecordMap.totalRuns || 0); font.family: "JetBrains Mono"; font.pixelSize: 14; font.weight: Font.DemiBold; color: pal.ink }
                        }
                    }
                }
            }

            // STATE A: IDLE SETUP
            ColumnLayout {
                visible: !backend.hasAscentRun
                Layout.fillWidth: true
                spacing: 12

                Label {
                    Layout.fillWidth: true
                    text: qsTr("Wins climb +100 Elo (+200 for dominant wins), draws survive +50 Elo, and one loss ends your run — no undo or coaching hints.")
                    font.pixelSize: 13
                    lineHeight: 1.4
                    color: pal.inkSoft
                    wrapMode: Text.Wrap
                }

                Label {
                    text: qsTr("STARTING RUNG")
                    font.pixelSize: 11
                    font.weight: Font.DemiBold
                    font.letterSpacing: 1.0
                    color: dlg.focusRow === 0 ? pal.accent : pal.muted
                }

                RowLayout {
                    visible: backend.ascentWarmStartElo > 0
                    Layout.fillWidth: true
                    spacing: 8

                    Rectangle {
                        id: fullClimbChip
                        readonly property bool sel: dlg.chosenStartElo === 600
                        Layout.fillWidth: true
                        Layout.preferredHeight: 38
                        radius: 10
                        color: fullClimbChip.sel ? pal.accentWash : pal.surface
                        border.width: fullClimbChip.sel ? 1.5 : 1
                        border.color: fullClimbChip.sel ? pal.accent : pal.hairline
                        Label {
                            anchors.centerIn: parent
                            text: "600 · " + qsTr("Full climb")
                            font.family: "JetBrains Mono"
                            font.pixelSize: 12
                            font.weight: fullClimbChip.sel ? Font.DemiBold : Font.Normal
                            color: fullClimbChip.sel ? pal.accent : pal.ink
                        }
                        MouseArea { anchors.fill: parent; cursorShape: Qt.PointingHandCursor; onClicked: dlg.chosenStartElo = 600 }
                    }

                    Rectangle {
                        id: warmStartChip
                        readonly property bool sel: dlg.chosenStartElo === backend.ascentWarmStartElo
                        Layout.fillWidth: true
                        Layout.preferredHeight: 38
                        radius: 10
                        color: warmStartChip.sel ? pal.accentWash : pal.surface
                        border.width: warmStartChip.sel ? 1.5 : 1
                        border.color: warmStartChip.sel ? pal.accent : pal.hairline
                        Label {
                            anchors.centerIn: parent
                            text: backend.ascentWarmStartElo + " · " + qsTr("Warm start")
                            font.family: "JetBrains Mono"
                            font.pixelSize: 12
                            font.weight: warmStartChip.sel ? Font.DemiBold : Font.Normal
                            color: warmStartChip.sel ? pal.accent : pal.ink
                        }
                        MouseArea { anchors.fill: parent; cursorShape: Qt.PointingHandCursor; onClicked: dlg.chosenStartElo = backend.ascentWarmStartElo }
                    }
                }

                Rectangle {
                    visible: backend.ascentWarmStartElo === 0
                    Layout.fillWidth: true
                    implicitHeight: warmNoteLbl.implicitHeight + 20
                    radius: 10
                    color: pal.surface
                    border.width: 1
                    border.color: pal.hairline
                    Label {
                        id: warmNoteLbl
                        anchors.fill: parent
                        anchors.margins: 10
                        text: qsTr("Starts at 600 Elo · alternating White & Black (reach 1100 to unlock warm starts)")
                        font.pixelSize: 12
                        color: pal.muted
                        wrapMode: Text.Wrap
                    }
                }

                RowLayout {
                    Layout.fillWidth: true
                    Label {
                        text: qsTr("CLOCK")
                        font.pixelSize: 11
                        font.weight: Font.DemiBold
                        font.letterSpacing: 1.0
                        color: dlg.focusRow === 1 ? pal.accent : pal.muted
                    }
                    Item { Layout.fillWidth: true }
                    Label {
                        text: backend.activeEngineLabel
                        font.family: "JetBrains Mono"
                        font.pixelSize: 11
                        color: pal.muted
                    }
                }

                RowLayout {
                    Layout.fillWidth: true
                    spacing: 6
                    Repeater {
                        model: ["untimed", "3+2", "5+0", "10+0", "15+10"]
                        delegate: Rectangle {
                            id: ascClkChip
                            required property string modelData
                            readonly property bool sel: dlg.chosenClock === modelData
                            Layout.fillWidth: true
                            Layout.preferredHeight: 34
                            radius: 8
                            color: ascClkChip.sel ? pal.accent : pal.surface
                            border.width: 1
                            border.color: ascClkChip.sel ? pal.accent : pal.hairline
                            Label {
                                anchors.centerIn: parent
                                text: ascClkChip.modelData === "untimed" ? qsTr("Untimed") : ascClkChip.modelData
                                font.family: "JetBrains Mono"
                                font.pixelSize: 12
                                font.weight: ascClkChip.sel ? Font.DemiBold : Font.Normal
                                color: ascClkChip.sel ? pal.onAccent : pal.ink
                            }
                            MouseArea { anchors.fill: parent; cursorShape: Qt.PointingHandCursor; onClicked: dlg.chosenClock = ascClkChip.modelData }
                        }
                    }
                }

                Rectangle {
                    Layout.fillWidth: true
                    Layout.topMargin: 4
                    Layout.preferredHeight: 44
                    radius: 11
                    color: beginAscArea.containsMouse ? pal.accentBright : pal.accent

                    Label {
                        anchors.centerIn: parent
                        text: qsTr("Begin Ascent") + " · " + dlg.chosenStartElo
                        font.pixelSize: 14
                        font.weight: Font.DemiBold
                        color: pal.onAccent
                    }
                    MouseArea {
                        id: beginAscArea
                        anchors.fill: parent
                        hoverEnabled: true
                        cursorShape: Qt.PointingHandCursor
                        onClicked: {
                            backend.startAscent(dlg.chosenStartElo, dlg.chosenClock)
                            dlg.close()
                        }
                    }
                }
            }

            // STATE B: ACTIVE LIVE RUN
            ColumnLayout {
                visible: backend.hasAscentRun && !backend.ascentFinished
                Layout.fillWidth: true
                spacing: 12

                Rectangle {
                    Layout.fillWidth: true
                    implicitHeight: activeRungCol.implicitHeight + 30
                    radius: 14
                    color: pal.accentWash
                    border.width: 1
                    border.color: pal.accentHairline

                    ColumnLayout {
                        id: activeRungCol
                        anchors.fill: parent
                        anchors.margins: 15
                        spacing: 12

                        RowLayout {
                            Layout.fillWidth: true
                            ColumnLayout {
                                spacing: 2
                                Label {
                                    text: qsTr("CURRENT RUNG")
                                    font.family: "JetBrains Mono"
                                    font.pixelSize: 10
                                    font.weight: Font.DemiBold
                                    color: pal.accent
                                }
                                Label {
                                    text: backend.ascentCurrentRungElo + " Elo"
                                    font.pixelSize: 22
                                    font.weight: Font.DemiBold
                                    color: pal.ink
                                }
                            }
                            Item { Layout.fillWidth: true }
                            ColumnLayout {
                                spacing: 2
                                Label {
                                    Layout.alignment: Qt.AlignRight
                                    text: qsTr("PLAYING") + " " + ((backend.ascentRunMap.nextSide || "White").toUpperCase())
                                    font.family: "JetBrains Mono"
                                    font.pixelSize: 11
                                    color: pal.muted
                                }
                                Label {
                                    visible: (backend.ascentRunMap.totalMeasuredMoves || 0) > 0
                                    Layout.alignment: Qt.AlignRight
                                    text: (backend.ascentRunMap.aggregateAccuracy || 0) + "% " + qsTr("avg accuracy")
                                    font.family: "JetBrains Mono"
                                    font.pixelSize: 11
                                    color: pal.accent
                                }
                            }
                        }

                        Rectangle {
                            readonly property bool liveOnBoard: backend.isAscentGame && !backend.isGameOver
                            Layout.fillWidth: true
                            Layout.preferredHeight: 42
                            radius: 10
                            color: playRungArea.containsMouse ? pal.accentBright : pal.accent

                            Label {
                                anchors.centerIn: parent
                                text: parent.liveOnBoard
                                          ? qsTr("Return to board")
                                          : (qsTr("Play") + " " + backend.ascentCurrentRungElo + " Elo")
                                font.pixelSize: 14
                                font.weight: Font.DemiBold
                                color: pal.onAccent
                            }
                            MouseArea {
                                id: playRungArea
                                anchors.fill: parent
                                hoverEnabled: true
                                cursorShape: Qt.PointingHandCursor
                                onClicked: {
                                    if (!(backend.isAscentGame && !backend.isGameOver))
                                        backend.launchNextAscentRung()
                                    dlg.close()
                                }
                            }
                        }
                    }
                }
            }

            // STATE C: FINISHED RUN SUMMARY (Dual Run Elo + Play Quality Elo)
            ColumnLayout {
                visible: backend.hasAscentRun && backend.ascentFinished
                Layout.fillWidth: true
                spacing: 12

                Rectangle {
                    Layout.fillWidth: true
                    implicitHeight: finCol.implicitHeight + 32
                    radius: 14
                    color: pal.surface
                    border.width: Boolean(backend.ascentRunMap.isNewRecord) ? 1.5 : 1
                    border.color: Boolean(backend.ascentRunMap.isNewRecord) ? pal.accent : pal.hairline

                    ColumnLayout {
                        id: finCol
                        anchors.fill: parent
                        anchors.margins: 16
                        spacing: 12

                        Rectangle {
                            visible: Boolean(backend.ascentRunMap.isNewRecord)
                            Layout.alignment: Qt.AlignHCenter
                            Layout.preferredHeight: 24
                            implicitWidth: nrLbl.implicitWidth + 20
                            radius: 8
                            color: pal.accentWash
                            border.width: 1
                            border.color: pal.accentHairline
                            Label {
                                id: nrLbl
                                anchors.centerIn: parent
                                text: qsTr("NEW PERSONAL BEST")
                                font.family: "JetBrains Mono"
                                font.pixelSize: 10
                                font.weight: Font.DemiBold
                                color: pal.accent
                            }
                        }

                        RowLayout {
                            Layout.fillWidth: true
                            spacing: 10

                            Rectangle {
                                Layout.fillWidth: true
                                implicitHeight: 88
                                radius: 12
                                color: pal.surfaceElev
                                border.width: 1
                                border.color: pal.accentHairline
                                ColumnLayout {
                                    anchors.centerIn: parent
                                    spacing: 3
                                    Label {
                                        Layout.alignment: Qt.AlignHCenter
                                        text: qsTr("RUN ELO")
                                        font.family: "JetBrains Mono"
                                        font.pixelSize: 10
                                        color: pal.accent
                                    }
                                    Label {
                                        Layout.alignment: Qt.AlignHCenter
                                        text: String(backend.ascentRunMap.finalRunElo || 0)
                                        font.family: "JetBrains Mono"
                                        font.pixelSize: 24
                                        font.weight: Font.DemiBold
                                        color: pal.accent
                                    }
                                    Label {
                                        Layout.alignment: Qt.AlignHCenter
                                        text: backend.ascentRunMap.rankLabel || ""
                                        font.pixelSize: 11
                                        color: pal.muted
                                    }
                                }
                            }

                            Rectangle {
                                Layout.fillWidth: true
                                implicitHeight: 88
                                radius: 12
                                color: pal.surfaceElev
                                border.width: 1
                                border.color: pal.hairline
                                ColumnLayout {
                                    anchors.centerIn: parent
                                    spacing: 3
                                    Label {
                                        Layout.alignment: Qt.AlignHCenter
                                        text: qsTr("PLAY QUALITY")
                                        font.family: "JetBrains Mono"
                                        font.pixelSize: 10
                                        color: pal.muted
                                    }
                                    Label {
                                        Layout.alignment: Qt.AlignHCenter
                                        text: "~" + (backend.ascentRunMap.finalPlayQualityElo || 0)
                                        font.family: "JetBrains Mono"
                                        font.pixelSize: 24
                                        font.weight: Font.DemiBold
                                        color: pal.ink
                                    }
                                    Label {
                                        Layout.alignment: Qt.AlignHCenter
                                        text: (backend.ascentRunMap.finalAccuracyPercent || 0) + "% " + qsTr("accuracy")
                                        font.pixelSize: 11
                                        color: pal.muted
                                    }
                                }
                            }
                        }

                        RowLayout {
                            Layout.fillWidth: true
                            spacing: 8

                            Rectangle {
                                Layout.fillWidth: true
                                Layout.preferredHeight: 40
                                radius: 10
                                color: climbAgainArea.containsMouse ? pal.accentBright : pal.accent
                                Label {
                                    anchors.centerIn: parent
                                    text: qsTr("Climb again")
                                    font.pixelSize: 13
                                    font.weight: Font.DemiBold
                                    color: pal.onAccent
                                }
                                MouseArea {
                                    id: climbAgainArea
                                    anchors.fill: parent
                                    hoverEnabled: true
                                    cursorShape: Qt.PointingHandCursor
                                    onClicked: {
                                        backend.replayAscentSameSetup()
                                        dlg.close()
                                    }
                                }
                            }

                            Rectangle {
                                visible: backend.tableAnimations
                                Layout.preferredHeight: 40
                                implicitWidth: watchFinLbl.implicitWidth + 24
                                radius: 10
                                color: watchFinArea.containsMouse ? pal.surfacePressed : pal.surfaceElev
                                border.width: 1
                                border.color: pal.accentHairline
                                Label {
                                    id: watchFinLbl
                                    anchors.centerIn: parent
                                    text: qsTr("Watch finale")
                                    font.pixelSize: 12
                                    font.weight: Font.Medium
                                    color: pal.accent
                                }
                                MouseArea {
                                    id: watchFinArea
                                    anchors.fill: parent
                                    hoverEnabled: true
                                    cursorShape: Qt.PointingHandCursor
                                    onClicked: {
                                        dlg.close()
                                        backend.replayAscentCeremony()
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // SHARED CLIMB LOG (when entries exist)
            ColumnLayout {
                visible: backend.hasAscentRun && (backend.ascentRunMap.entries || []).length > 0
                Layout.fillWidth: true
                spacing: 8

                Label {
                    text: qsTr("CLIMB LOG")
                    font.pixelSize: 11
                    font.weight: Font.DemiBold
                    font.letterSpacing: 1.0
                    color: pal.muted
                }

                ColumnLayout {
                    Layout.fillWidth: true
                    spacing: 5
                    Repeater {
                        model: backend.ascentRunMap.entries || []
                        delegate: Rectangle {
                            required property var modelData
                            Layout.fillWidth: true
                            Layout.preferredHeight: 36
                            radius: 8
                            color: pal.surface
                            border.width: 1
                            border.color: pal.hairline

                            RowLayout {
                                anchors.fill: parent
                                anchors.leftMargin: 12
                                anchors.rightMargin: 12
                                spacing: 10

                                Label {
                                    text: "#" + modelData.rung + " · " + modelData.elo
                                    font.family: "JetBrains Mono"
                                    font.pixelSize: 12
                                    font.weight: Font.Medium
                                    color: pal.ink
                                }
                                Label {
                                    Layout.fillWidth: true
                                    text: modelData.summary
                                    font.pixelSize: 12
                                    color: pal.muted
                                    elide: Text.ElideRight
                                }
                                Rectangle {
                                    Layout.preferredWidth: 24
                                    Layout.preferredHeight: 22
                                    radius: 6
                                    color: modelData.result === "win"
                                               ? pal.accentWash
                                               : (modelData.result === "loss" ? pal.dangerWash : pal.surfaceElev)
                                    Label {
                                        anchors.centerIn: parent
                                        text: modelData.result === "win" ? "W" : (modelData.result === "draw" ? "D" : "L")
                                        font.family: "JetBrains Mono"
                                        font.pixelSize: 11
                                        font.weight: Font.DemiBold
                                        color: modelData.result === "win"
                                                   ? pal.accent
                                                   : (modelData.result === "loss" ? pal.danger : pal.muted)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom End Run / New Setup Action
            Rectangle {
                visible: backend.hasAscentRun
                Layout.fillWidth: true
                Layout.preferredHeight: 38
                radius: 10
                color: endRunArea.containsMouse ? pal.surfacePressed : "transparent"
                border.width: 1
                border.color: pal.hairline

                Label {
                    anchors.centerIn: parent
                    text: backend.ascentFinished ? qsTr("New setup") : qsTr("End current run")
                    font.pixelSize: 12
                    font.weight: Font.Medium
                    color: backend.ascentFinished ? pal.ink : pal.muted
                }
                MouseArea {
                    id: endRunArea
                    anchors.fill: parent
                    hoverEnabled: true
                    cursorShape: Qt.PointingHandCursor
                    onClicked: {
                        if (backend.ascentFinished) {
                            backend.endAscentRun()
                        } else {
                            dlg.close()
                            dlg.requestEndAscent()
                        }
                    }
                }
            }
        }
    }
}
