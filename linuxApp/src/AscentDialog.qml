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
    padding: 20
    Material.roundedScale: theme.radius

    signal requestEndAscent()

    readonly property var pal: backend.palette
    property int chosenStartElo: 600
    property string chosenClock: "untimed"

    background: Rectangle {
        color: pal.surfaceElev
        border.width: 1
        border.color: pal.hairline
        radius: Math.max(8, Math.min(14, theme.radius + 6))
    }

    contentItem: ColumnLayout {
        implicitWidth: 460
        spacing: 14

        RowLayout {
            Layout.fillWidth: true
            ColumnLayout {
                spacing: 2
                Label { text: qsTr("Ascent"); font.pixelSize: 22; font.weight: Font.DemiBold; color: pal.ink }
                Label { text: qsTr("Climb against stronger bots until one loss ends the run."); font.pixelSize: 12; color: pal.muted }
            }
            Item { Layout.fillWidth: true }
            Button { flat: true; text: "✕"; onClicked: dlg.close() }
        }

        // Personal Best Badge Card
        Rectangle {
            visible: Boolean(backend.ascentRecordMap.hasRecord)
            Layout.fillWidth: true
            implicitHeight: 72
            radius: Math.max(8, theme.radius + 4)
            color: pal.accentWash
            border.width: 1
            border.color: pal.accentHairline

            RowLayout {
                anchors.fill: parent
                anchors.margins: 12
                spacing: 12
                PieceGlyphItem {
                    Layout.preferredWidth: 42; Layout.preferredHeight: 42
                    pieceType: backend.ascentRecordMap.rankPiece || "pawn"
                    isWhite: true; tableKey: backend.activeTable; themeSource: theme
                }
                ColumnLayout {
                    Layout.fillWidth: true
                    spacing: 2
                    Label {
                        text: qsTr("Personal Best") + " · " + (backend.ascentRecordMap.rankLabel || "")
                        font.pixelSize: 13; font.weight: Font.DemiBold; color: pal.accent
                    }
                    Label {
                        text: (backend.ascentRecordMap.bestRunElo || 0) + " Run Elo · " +
                              (backend.ascentRecordMap.bestPlayElo || 0) + " Play Elo · " +
                              (backend.ascentRecordMap.bestAccuracy || 0) + "% Acc"
                        font.family: "JetBrains Mono"
                        font.pixelSize: 12
                        color: pal.ink
                    }
                }
            }
        }

        // Active / Finished Run View
        ColumnLayout {
            visible: backend.hasAscentRun
            Layout.fillWidth: true
            spacing: 10

            RowLayout {
                Layout.fillWidth: true
                spacing: 8
                Rectangle {
                    Layout.fillWidth: true; implicitHeight: 60; radius: 8; color: pal.surface
                    ColumnLayout {
                        anchors.centerIn: parent; spacing: 2
                        Label {
                            Layout.alignment: Qt.AlignHCenter
                            text: backend.ascentFinished ? String(backend.ascentRunMap.finalRunElo || 0) : String(backend.ascentCurrentRungElo)
                            font.family: "JetBrains Mono"; font.pixelSize: 18; font.weight: Font.DemiBold; color: pal.accent
                        }
                        Label {
                            Layout.alignment: Qt.AlignHCenter
                            text: backend.ascentFinished ? qsTr("Run Elo") : qsTr("Current Rung")
                            font.pixelSize: 11; color: pal.muted
                        }
                    }
                }
                Rectangle {
                    Layout.fillWidth: true; implicitHeight: 60; radius: 8; color: pal.surface
                    ColumnLayout {
                        anchors.centerIn: parent; spacing: 2
                        Label {
                            Layout.alignment: Qt.AlignHCenter
                            text: backend.ascentFinished ? String(backend.ascentRunMap.finalPlayQualityElo || 0) : (String(backend.ascentRunMap.wins || 0) + "W · " + String(backend.ascentRunMap.draws || 0) + "D")
                            font.family: "JetBrains Mono"; font.pixelSize: 18; font.weight: Font.DemiBold; color: pal.ink
                        }
                        Label {
                            Layout.alignment: Qt.AlignHCenter
                            text: backend.ascentFinished ? qsTr("Play Quality") : qsTr("Streak")
                            font.pixelSize: 11; color: pal.muted
                        }
                    }
                }
                Rectangle {
                    Layout.fillWidth: true; implicitHeight: 60; radius: 8; color: pal.surface
                    ColumnLayout {
                        anchors.centerIn: parent; spacing: 2
                        Label {
                            Layout.alignment: Qt.AlignHCenter
                            text: String(backend.ascentFinished ? (backend.ascentRunMap.finalAccuracyPercent || 0) : (backend.ascentRunMap.aggregateAccuracy || 0)) + "%"
                            font.family: "JetBrains Mono"; font.pixelSize: 18; font.weight: Font.DemiBold; color: pal.ink
                        }
                        Label { Layout.alignment: Qt.AlignHCenter; text: qsTr("Accuracy"); font.pixelSize: 11; color: pal.muted }
                    }
                }
            }

            ListView {
                Layout.fillWidth: true
                Layout.preferredHeight: Math.min(180, count * 34)
                clip: true
                spacing: 4
                model: backend.ascentRunMap.entries || []
                delegate: Rectangle {
                    required property var modelData
                    width: ListView.view.width
                    height: 30
                    radius: 6
                    color: pal.surface
                    RowLayout {
                        anchors.fill: parent
                        anchors.leftMargin: 10; anchors.rightMargin: 10
                        Label { text: "#" + modelData.rung + " · " + modelData.elo; font.family: "JetBrains Mono"; font.pixelSize: 12; color: pal.ink }
                        Label { text: modelData.summary; font.pixelSize: 12; color: pal.muted; Layout.fillWidth: true; elide: Text.ElideRight }
                        Label {
                            text: modelData.result === "win" ? "W" : (modelData.result === "draw" ? "D" : "L")
                            font.family: "JetBrains Mono"; font.pixelSize: 12; font.weight: Font.DemiBold
                            color: modelData.result === "win" ? pal.accent : (modelData.result === "loss" ? pal.danger : pal.muted)
                        }
                    }
                }
            }

            RowLayout {
                Layout.fillWidth: true
                spacing: 8
                Button {
                    Layout.fillWidth: true
                    highlighted: true
                    Material.roundedScale: theme.radius
                    onClicked: {
                        if (backend.ascentFinished) backend.replayAscentSameSetup()
                        else backend.launchNextAscentRung()
                        dlg.close()
                    }
                    contentItem: Label {
                        text: backend.ascentFinished ? qsTr("Climb again") : (qsTr("Play rung") + " · " + backend.ascentCurrentRungElo)
                        color: pal.onAccent; font.pixelSize: 13; font.weight: Font.DemiBold
                        horizontalAlignment: Text.AlignHCenter; verticalAlignment: Text.AlignVCenter
                    }
                }
                Button {
                    visible: backend.ascentFinished
                    flat: true
                    text: qsTr("Finale")
                    onClicked: { dlg.close(); backend.replayAscentCeremony() }
                }
                Button {
                    flat: true
                    onClicked: { dlg.close(); dlg.requestEndAscent() }
                    contentItem: Label { text: qsTr("End run"); color: pal.danger; font.pixelSize: 12 }
                }
            }
        }

        // Fresh Run Launcher
        ColumnLayout {
            visible: !backend.hasAscentRun
            Layout.fillWidth: true
            spacing: 10

            Label { text: qsTr("STARTING RUNG"); font.pixelSize: 11; font.weight: Font.DemiBold; color: pal.muted }
            RowLayout {
                Layout.fillWidth: true
                spacing: 8
                Rectangle {
                    id: start600Btn
                    Layout.fillWidth: true; Layout.preferredHeight: 36; radius: 6
                    readonly property bool sel: dlg.chosenStartElo === 600
                    color: sel ? pal.accent : pal.surface
                    Label { anchors.centerIn: parent; text: "600 Elo"; font.family: "JetBrains Mono"; font.pixelSize: 12; color: start600Btn.sel ? pal.onAccent : pal.ink }
                    MouseArea { anchors.fill: parent; cursorShape: Qt.PointingHandCursor; onClicked: dlg.chosenStartElo = 600 }
                }
                Rectangle {
                    id: warmStartBtn
                    visible: backend.ascentWarmStartElo > 0
                    Layout.fillWidth: true; Layout.preferredHeight: 36; radius: 6
                    readonly property bool sel: dlg.chosenStartElo === backend.ascentWarmStartElo
                    color: sel ? pal.accent : pal.surface
                    Label { anchors.centerIn: parent; text: qsTr("Warm start") + " · " + backend.ascentWarmStartElo; font.family: "JetBrains Mono"; font.pixelSize: 12; color: warmStartBtn.sel ? pal.onAccent : pal.ink }
                    MouseArea { anchors.fill: parent; cursorShape: Qt.PointingHandCursor; onClicked: dlg.chosenStartElo = backend.ascentWarmStartElo }
                }
            }

            Label { text: qsTr("CLOCK"); font.pixelSize: 11; font.weight: Font.DemiBold; color: pal.muted }
            RowLayout {
                Layout.fillWidth: true
                spacing: 6
                Repeater {
                    model: ["untimed", "3+2", "5+0", "10+0", "15+10"]
                    delegate: Rectangle {
                        required property string modelData
                        readonly property bool sel: dlg.chosenClock === modelData
                        Layout.fillWidth: true; Layout.preferredHeight: 32; radius: 6
                        color: sel ? pal.accent : pal.surface
                        Label {
                            anchors.centerIn: parent
                            text: modelData === "untimed" ? qsTr("Untimed") : modelData
                            font.family: "JetBrains Mono"; font.pixelSize: 12
                            color: sel ? pal.onAccent : pal.ink
                        }
                        MouseArea { anchors.fill: parent; cursorShape: Qt.PointingHandCursor; onClicked: dlg.chosenClock = modelData }
                    }
                }
            }

            Button {
                Layout.fillWidth: true
                highlighted: true
                Material.roundedScale: theme.radius
                onClicked: {
                    backend.startAscent(dlg.chosenStartElo, dlg.chosenClock)
                    dlg.close()
                }
                contentItem: Label {
                    text: qsTr("Begin Ascent") + " · " + dlg.chosenStartElo
                    color: pal.onAccent; font.pixelSize: 14; font.weight: Font.DemiBold
                    horizontalAlignment: Text.AlignHCenter; verticalAlignment: Text.AlignVCenter
                }
            }
        }
    }
}
