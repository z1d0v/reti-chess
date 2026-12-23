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

    signal openAscentRequested()
    signal requestResign()

    readonly property var pal: backend.palette
    property string chosenMode: "vs_computer"
    property string chosenSide: "white"
    property string chosenDifficulty: backend.difficulty
    property string chosenClock: backend.clockPreset
    property bool puzzlesExpanded: false

    background: Rectangle {
        color: pal.surfaceElev
        border.width: 1
        border.color: pal.hairline
        radius: Math.max(8, Math.min(14, theme.radius + 6))
    }

    contentItem: Flickable {
        implicitWidth: 520
        implicitHeight: Math.min(580, contentCol.implicitHeight)
        contentWidth: width
        contentHeight: contentCol.implicitHeight
        clip: true

        ColumnLayout {
            id: contentCol
            width: parent.width
            spacing: 14

            RowLayout {
                Layout.fillWidth: true
                ColumnLayout {
                    spacing: 2
                    Label { text: qsTr("Play"); font.pixelSize: 22; font.weight: Font.DemiBold; color: pal.ink }
                    Label { text: qsTr("Choose a mode and set the table."); font.pixelSize: 13; color: pal.muted }
                }
                Item { Layout.fillWidth: true }
                Button {
                    flat: true
                    text: "✕"
                    onClicked: dlg.close()
                }
            }

            // Full-width Ascent Elo Ladder Hero Banner
            Rectangle {
                Layout.fillWidth: true
                implicitHeight: 96
                radius: Math.max(8, theme.radius + 4)
                color: pal.accentWash
                border.width: 1.5
                border.color: pal.accentHairline

                RowLayout {
                    anchors.fill: parent
                    anchors.margins: 14
                    spacing: 14

                    Rectangle {
                        Layout.preferredWidth: 56
                        Layout.preferredHeight: 56
                        radius: 12
                        color: pal.surfaceElev
                        border.width: 1
                        border.color: pal.accentHairline
                        PieceGlyphItem {
                            anchors.centerIn: parent
                            width: 44
                            height: 44
                            pieceType: backend.ascentRecordMap.hasRecord ? backend.ascentRecordMap.rankPiece : "king"
                            isWhite: true
                            tableKey: backend.activeTable
                            themeSource: theme
                        }
                    }

                    ColumnLayout {
                        Layout.fillWidth: true
                        spacing: 3
                        Label {
                            text: qsTr("ASCENT · ELO LADDER")
                            font.family: "JetBrains Mono"
                            font.pixelSize: 11
                            font.weight: Font.DemiBold
                            color: pal.accent
                        }
                        Label {
                            text: backend.hasAscentRun && !backend.ascentFinished
                                      ? (qsTr("Rung") + " " + backend.ascentCurrentRungElo + " Elo")
                                      : (backend.ascentRecordMap.hasRecord
                                             ? (qsTr("Best") + " " + backend.ascentRecordMap.bestRunElo + " Elo · " + backend.ascentRecordMap.rankLabel)
                                             : qsTr("Climb from 600 to 2400 Elo"))
                            font.pixelSize: 16
                            font.weight: Font.DemiBold
                            color: pal.ink
                        }
                        Label {
                            text: qsTr("Beat increasingly stronger bots until one loss ends the run.")
                            font.pixelSize: 12
                            color: pal.muted
                            elide: Text.ElideRight
                            Layout.fillWidth: true
                        }
                    }

                    Button {
                        highlighted: true
                        Material.roundedScale: theme.radius
                        onClicked: {
                            dlg.close()
                            dlg.openAscentRequested()
                        }
                        contentItem: Label {
                            text: (backend.hasAscentRun && !backend.ascentFinished ? qsTr("Continue") : qsTr("Climb")) + " ›"
                            color: pal.onAccent
                            font.pixelSize: 13
                            font.weight: Font.DemiBold
                        }
                    }
                }
            }

            // Visual 2-card mode selector: vs Computer | 2 Players
            RowLayout {
                Layout.fillWidth: true
                spacing: 10

                Rectangle {
                    Layout.fillWidth: true
                    implicitHeight: 74
                    radius: Math.max(8, theme.radius + 4)
                    readonly property bool active: dlg.chosenMode === "vs_computer"
                    color: active ? pal.accentWash : pal.surface
                    border.width: active ? 1.5 : 1
                    border.color: active ? pal.accent : pal.hairline

                    RowLayout {
                        anchors.fill: parent
                        anchors.margins: 12
                        spacing: 10
                        PieceGlyphItem {
                            Layout.preferredWidth: 36; Layout.preferredHeight: 36
                            pieceType: "knight"; isWhite: true
                            tableKey: backend.activeTable; themeSource: theme
                        }
                        ColumnLayout {
                            spacing: 2
                            Label { text: qsTr("vs Computer"); font.pixelSize: 14; font.weight: Font.DemiBold; color: pal.ink }
                            Label { text: qsTr("Single match"); font.pixelSize: 12; color: pal.muted }
                        }
                    }
                    MouseArea { anchors.fill: parent; cursorShape: Qt.PointingHandCursor; onClicked: dlg.chosenMode = "vs_computer" }
                }

                Rectangle {
                    Layout.fillWidth: true
                    implicitHeight: 74
                    radius: Math.max(8, theme.radius + 4)
                    readonly property bool active: dlg.chosenMode !== "vs_computer"
                    color: active ? pal.accentWash : pal.surface
                    border.width: active ? 1.5 : 1
                    border.color: active ? pal.accent : pal.hairline

                    RowLayout {
                        anchors.fill: parent
                        anchors.margins: 12
                        spacing: 10
                        PieceGlyphItem {
                            Layout.preferredWidth: 36; Layout.preferredHeight: 36
                            pieceType: "king"; isWhite: false
                            tableKey: backend.activeTable; themeSource: theme
                        }
                        ColumnLayout {
                            spacing: 2
                            Label { text: qsTr("2 Players"); font.pixelSize: 14; font.weight: Font.DemiBold; color: pal.ink }
                            Label { text: qsTr("Pass & play · Tabletop"); font.pixelSize: 12; color: pal.muted }
                        }
                    }
                    MouseArea {
                        anchors.fill: parent
                        cursorShape: Qt.PointingHandCursor
                        onClicked: if (dlg.chosenMode === "vs_computer") dlg.chosenMode = "pass_and_play"
                    }
                }
            }

            // Sub-options for vs Computer
            ColumnLayout {
                visible: dlg.chosenMode === "vs_computer"
                Layout.fillWidth: true
                spacing: 10

                Label { text: qsTr("PLAY AS"); font.pixelSize: 11; font.weight: Font.DemiBold; font.letterSpacing: 0.8; color: pal.muted }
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
                            required property var modelData
                            readonly property bool sel: dlg.chosenSide === modelData.id
                            Layout.fillWidth: true
                            Layout.preferredHeight: 34
                            radius: Math.max(6, theme.radius + 2)
                            color: sel ? pal.accent : pal.surface
                            border.width: 1
                            border.color: sel ? pal.accent : pal.hairline
                            Label {
                                anchors.centerIn: parent
                                text: modelData.label
                                font.pixelSize: 12
                                font.weight: Font.Medium
                                color: sel ? pal.onAccent : pal.ink
                            }
                            MouseArea { anchors.fill: parent; cursorShape: Qt.PointingHandCursor; onClicked: dlg.chosenSide = modelData.id }
                        }
                    }
                }

                Label { text: qsTr("STRENGTH"); font.pixelSize: 11; font.weight: Font.DemiBold; font.letterSpacing: 0.8; color: pal.muted }
                RowLayout {
                    Layout.fillWidth: true
                    spacing: 6
                    Repeater {
                        model: [
                            { id: "sprout", label: qsTr("Sprout"), elo: "~600" },
                            { id: "casual", label: qsTr("Casual"), elo: "~1000" },
                            { id: "club", label: qsTr("Club"), elo: "~1400" },
                            { id: "strong", label: qsTr("Strong"), elo: "~1800" },
                            { id: "master", label: qsTr("Master"), elo: "~2200" }
                        ]
                        delegate: Rectangle {
                            required property var modelData
                            readonly property bool sel: dlg.chosenDifficulty === modelData.id
                            Layout.fillWidth: true
                            Layout.preferredHeight: 46
                            radius: Math.max(6, theme.radius + 2)
                            color: sel ? pal.accentWash : pal.surface
                            border.width: sel ? 1.5 : 1
                            border.color: sel ? pal.accent : pal.hairline
                            ColumnLayout {
                                anchors.centerIn: parent
                                spacing: 1
                                Label { Layout.alignment: Qt.AlignHCenter; text: modelData.label; font.pixelSize: 12; font.weight: sel ? Font.DemiBold : Font.Normal; color: sel ? pal.accent : pal.ink }
                                Label { Layout.alignment: Qt.AlignHCenter; text: modelData.elo; font.family: "JetBrains Mono"; font.pixelSize: 10; color: pal.muted }
                            }
                            MouseArea { anchors.fill: parent; cursorShape: Qt.PointingHandCursor; onClicked: dlg.chosenDifficulty = modelData.id }
                        }
                    }
                }
            }

            // Sub-options for 2 Players
            RowLayout {
                visible: dlg.chosenMode !== "vs_computer"
                Layout.fillWidth: true
                spacing: 8
                Repeater {
                    model: [
                        { id: "pass_and_play", label: qsTr("Pass & play"), sub: qsTr("Auto-flips each turn") },
                        { id: "tabletop", label: qsTr("Tabletop"), sub: qsTr("Opposite pieces rotated 180°") }
                    ]
                    delegate: Rectangle {
                        required property var modelData
                        readonly property bool sel: dlg.chosenMode === modelData.id
                        Layout.fillWidth: true
                        Layout.preferredHeight: 54
                        radius: Math.max(6, theme.radius + 2)
                        color: sel ? pal.accentWash : pal.surface
                        border.width: sel ? 1.5 : 1
                        border.color: sel ? pal.accent : pal.hairline
                        ColumnLayout {
                            anchors.centerIn: parent
                            spacing: 2
                            Label { Layout.alignment: Qt.AlignHCenter; text: modelData.label; font.pixelSize: 13; font.weight: Font.Medium; color: sel ? pal.accent : pal.ink }
                            Label { Layout.alignment: Qt.AlignHCenter; text: modelData.sub; font.pixelSize: 11; color: pal.muted }
                        }
                        MouseArea { anchors.fill: parent; cursorShape: Qt.PointingHandCursor; onClicked: dlg.chosenMode = modelData.id }
                    }
                }
            }

            // Clock selector
            Label { text: qsTr("CLOCK"); font.pixelSize: 11; font.weight: Font.DemiBold; font.letterSpacing: 0.8; color: pal.muted }
            RowLayout {
                Layout.fillWidth: true
                spacing: 6
                Repeater {
                    model: ["untimed", "3+2", "5+0", "10+0", "15+10"]
                    delegate: Rectangle {
                        required property string modelData
                        readonly property bool sel: dlg.chosenClock === modelData
                        Layout.fillWidth: true
                        Layout.preferredHeight: 32
                        radius: Math.max(6, theme.radius + 2)
                        color: sel ? pal.accent : pal.surface
                        border.width: 1
                        border.color: sel ? pal.accent : pal.hairline
                        Label {
                            anchors.centerIn: parent
                            text: modelData === "untimed" ? qsTr("Untimed") : modelData
                            font.family: "JetBrains Mono"
                            font.pixelSize: 12
                            color: sel ? pal.onAccent : pal.ink
                        }
                        MouseArea { anchors.fill: parent; cursorShape: Qt.PointingHandCursor; onClicked: dlg.chosenClock = modelData }
                    }
                }
            }

            // Start match CTA
            Button {
                Layout.fillWidth: true
                highlighted: true
                Material.roundedScale: theme.radius
                onClicked: {
                    backend.startNewGame(dlg.chosenMode, dlg.chosenSide, dlg.chosenDifficulty, dlg.chosenClock)
                    dlg.close()
                }
                contentItem: Label {
                    text: qsTr("Start game")
                    color: pal.onAccent
                    font.pixelSize: 14
                    font.weight: Font.DemiBold
                    horizontalAlignment: Text.AlignHCenter
                    verticalAlignment: Text.AlignVCenter
                }
            }

            // Collapsible Puzzles & Studies strip
            Rectangle {
                Layout.fillWidth: true
                implicitHeight: puzCol.implicitHeight + 20
                radius: Math.max(8, theme.radius + 2)
                color: pal.surface
                border.width: 1
                border.color: pal.hairline

                ColumnLayout {
                    id: puzCol
                    anchors.fill: parent
                    anchors.margins: 10
                    spacing: 8

                    RowLayout {
                        Layout.fillWidth: true
                        Label {
                            text: qsTr("Puzzles & Studies") + " · " + backend.solvedPuzzleCount + "/" + backend.totalPuzzleCount
                            font.pixelSize: 13
                            font.weight: Font.Medium
                            color: pal.ink
                        }
                        Item { Layout.fillWidth: true }
                        Button {
                            flat: true
                            text: qsTr("Next unsolved")
                            onClicked: { backend.startNextPuzzle(); dlg.close() }
                        }
                        Button {
                            flat: true
                            text: dlg.puzzlesExpanded ? "▴" : "▾"
                            onClicked: dlg.puzzlesExpanded = !dlg.puzzlesExpanded
                        }
                    }

                    GridLayout {
                        visible: dlg.puzzlesExpanded
                        Layout.fillWidth: true
                        columns: 2
                        columnSpacing: 6
                        rowSpacing: 6
                        Repeater {
                            model: backend.puzzleList
                            delegate: Rectangle {
                                required property var modelData
                                Layout.fillWidth: true
                                Layout.preferredHeight: 36
                                radius: 6
                                color: modelData.active ? pal.accentWash : pal.surfaceElev
                                border.width: 1
                                border.color: modelData.active ? pal.accent : pal.hairline
                                RowLayout {
                                    anchors.fill: parent
                                    anchors.leftMargin: 8; anchors.rightMargin: 8
                                    Label {
                                        text: (modelData.solved ? "✓ " : "") + modelData.title
                                        font.pixelSize: 12
                                        color: modelData.solved ? pal.accent : pal.ink
                                        elide: Text.ElideRight
                                        Layout.fillWidth: true
                                    }
                                    Label {
                                        text: modelData.theme
                                        font.pixelSize: 10
                                        color: pal.muted
                                    }
                                }
                                MouseArea {
                                    anchors.fill: parent
                                    cursorShape: Qt.PointingHandCursor
                                    onClicked: { backend.startPuzzle(modelData.id); dlg.close() }
                                }
                            }
                        }
                    }
                }
            }

            // Quiet resign link when a live game has moves
            Button {
                visible: backend.canResign && backend.sanHistory.length > 0
                Layout.alignment: Qt.AlignHCenter
                flat: true
                onClicked: {
                    dlg.close()
                    dlg.requestResign()
                }
                contentItem: Label {
                    text: qsTr("Resign current game")
                    color: pal.danger
                    font.pixelSize: 12
                }
            }
        }
    }
}
