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

    readonly property var pal: backend.palette

    background: Rectangle {
        color: pal.surfaceElev
        border.width: 1
        border.color: pal.hairline
        radius: Math.max(8, Math.min(14, theme.radius + 6))
    }

    contentItem: Flickable {
        id: setFlick
        implicitWidth: 532
        implicitHeight: Math.min(620, setCol.implicitHeight)
        contentWidth: width
        contentHeight: setCol.implicitHeight
        clip: true
        ScrollBar.vertical: ScrollBar { policy: ScrollBar.AsNeeded }

        ColumnLayout {
            id: setCol
            width: setFlick.width - 10
            spacing: 14

            RowLayout {
                Layout.fillWidth: true
                Label { text: qsTr("Settings"); font.pixelSize: 22; font.weight: Font.DemiBold; color: pal.ink }
                Item { Layout.fillWidth: true }
                Button { flat: true; text: "✕"; onClicked: dlg.close() }
            }

            // Tables & Sets (exact order: Ronin -> Washi -> Fable -> Modern -> Walnut -> Omarchy)
            Label { text: qsTr("TABLES & SETS"); font.pixelSize: 11; font.weight: Font.DemiBold; font.letterSpacing: 0.8; color: pal.accent }

            GridLayout {
                Layout.fillWidth: true
                columns: 3
                columnSpacing: 8
                rowSpacing: 8

                Repeater {
                    model: backend.tables
                    delegate: Rectangle {
                        required property var modelData
                        required property int index
                        readonly property bool sel: backend.activeTable === modelData.key
                        Layout.fillWidth: true
                        Layout.preferredHeight: 110
                        radius: Math.max(8, theme.radius + 2)
                        color: sel ? pal.accentWash : pal.surface
                        border.width: sel ? 2 : 1
                        border.color: sel ? pal.accent : pal.hairline

                        ColumnLayout {
                            anchors.fill: parent
                            anchors.margins: 8
                            spacing: 6

                            // Mini 2x2 board swatch with live vector pieces
                            Rectangle {
                                Layout.fillWidth: true
                                Layout.preferredHeight: 52
                                radius: 5
                                clip: true
                                border.width: 1
                                border.color: modelData.boardBorder

                                GridLayout {
                                    anchors.fill: parent
                                    columns: 2
                                    columnSpacing: 0; rowSpacing: 0
                                    Rectangle { Layout.fillWidth: true; Layout.fillHeight: true; color: modelData.lightSquare }
                                    Rectangle { Layout.fillWidth: true; Layout.fillHeight: true; color: modelData.darkSquare }
                                    Rectangle { Layout.fillWidth: true; Layout.fillHeight: true; color: modelData.darkSquare }
                                    Rectangle { Layout.fillWidth: true; Layout.fillHeight: true; color: modelData.lightSquare }
                                }
                                RowLayout {
                                    anchors.centerIn: parent
                                    spacing: 10
                                    PieceGlyphItem {
                                        Layout.preferredWidth: 34; Layout.preferredHeight: 34
                                        pieceType: "knight"; isWhite: true
                                        tableKey: modelData.key; themeSource: theme
                                    }
                                    PieceGlyphItem {
                                        Layout.preferredWidth: 34; Layout.preferredHeight: 34
                                        pieceType: "queen"; isWhite: false
                                        tableKey: modelData.key; themeSource: theme
                                    }
                                }
                            }

                            RowLayout {
                                Layout.fillWidth: true
                                Label {
                                    text: modelData.displayName
                                    font.pixelSize: 13
                                    font.weight: sel ? Font.DemiBold : Font.Medium
                                    color: sel ? pal.accent : pal.ink
                                    Layout.fillWidth: true
                                }
                                Label {
                                    text: String(index + 1)
                                    font.family: "JetBrains Mono"
                                    font.pixelSize: 10
                                    color: pal.muted
                                }
                            }
                            Label {
                                text: modelData.pieceStyleName
                                font.pixelSize: 10
                                color: pal.muted
                                elide: Text.ElideRight
                                Layout.fillWidth: true
                            }
                        }

                        MouseArea {
                            anchors.fill: parent
                            cursorShape: Qt.PointingHandCursor
                            onClicked: {
                                backend.selectTable(modelData.key)
                                dlg.close()
                            }
                        }
                    }
                }
            }

            // Computer Engine
            Label { text: qsTr("COMPUTER ENGINE"); font.pixelSize: 11; font.weight: Font.DemiBold; font.letterSpacing: 0.8; color: pal.accent }

            ColumnLayout {
                Layout.fillWidth: true
                spacing: 6

                Rectangle {
                    id: nativeCard
                    Layout.fillWidth: true
                    implicitHeight: 50
                    radius: Math.max(6, theme.radius + 2)
                    readonly property bool sel: backend.engineKind === "native"
                    color: sel ? pal.accentWash : pal.surface
                    border.width: sel ? 1.5 : 1
                    border.color: sel ? pal.accent : pal.hairline

                    RowLayout {
                        anchors.fill: parent; anchors.leftMargin: 12; anchors.rightMargin: 12
                        ColumnLayout {
                            Layout.fillWidth: true; spacing: 1
                            Label { text: qsTr("Built-in Native C++"); font.pixelSize: 13; font.weight: Font.Medium; color: pal.ink }
                            Label { text: qsTr("Default · fast tactical search & sharp endgames"); font.pixelSize: 11; color: pal.muted }
                        }
                        Label { visible: nativeCard.sel; text: "✓"; font.pixelSize: 14; color: pal.accent }
                    }
                    MouseArea { anchors.fill: parent; cursorShape: Qt.PointingHandCursor; onClicked: backend.selectEngineKind("native") }
                }

                Rectangle {
                    id: maiaCard
                    Layout.fillWidth: true
                    implicitHeight: 54
                    radius: Math.max(6, theme.radius + 2)
                    readonly property bool sel: backend.engineKind === "maia3"
                    color: sel ? pal.accentWash : pal.surface
                    border.width: sel ? 1.5 : 1
                    border.color: sel ? pal.accent : pal.hairline

                    RowLayout {
                        anchors.fill: parent; anchors.leftMargin: 12; anchors.rightMargin: 12
                        ColumnLayout {
                            Layout.fillWidth: true; spacing: 1
                            Label { text: qsTr("Maia-3 (5M Neural)"); font.pixelSize: 13; font.weight: Font.Medium; color: pal.ink }
                            Label {
                                text: backend.maia3Available
                                          ? qsTr("Human-like moves trained on real games (600–2400)")
                                          : backend.maia3Status
                                font.pixelSize: 11
                                color: pal.muted
                                elide: Text.ElideRight
                                Layout.fillWidth: true
                            }
                        }
                        Label { visible: maiaCard.sel; text: "✓"; font.pixelSize: 14; color: pal.accent }
                    }
                    MouseArea { anchors.fill: parent; cursorShape: Qt.PointingHandCursor; onClicked: backend.selectEngineKind("maia3") }
                }
            }

            // Board & Feel toggles
            Label { text: qsTr("BOARD & FEEL"); font.pixelSize: 11; font.weight: Font.DemiBold; font.letterSpacing: 0.8; color: pal.accent }

            ColumnLayout {
                Layout.fillWidth: true
                spacing: 6

                RowLayout {
                    Layout.fillWidth: true
                    spacing: 12
                    ColumnLayout {
                        Layout.fillWidth: true; spacing: 1
                        Label { Layout.fillWidth: true; text: qsTr("Sound effects"); font.pixelSize: 13; color: pal.ink }
                        Label { Layout.fillWidth: true; text: qsTr("Per-table synthesized acoustics & duel sounds"); font.pixelSize: 11; color: pal.muted; elide: Text.ElideRight }
                    }
                    Switch { checked: backend.soundEnabled; onToggled: backend.setSoundEnabled(checked) }
                }

                RowLayout {
                    Layout.fillWidth: true
                    spacing: 12
                    ColumnLayout {
                        Layout.fillWidth: true; spacing: 1
                        Label { Layout.fillWidth: true; text: qsTr("Table animations"); font.pixelSize: 13; color: pal.ink }
                        Label { Layout.fillWidth: true; text: qsTr("Signature glides, Zen ink & capture duels (off for simple mode)"); font.pixelSize: 11; color: pal.muted; elide: Text.ElideRight }
                    }
                    Switch { checked: backend.tableAnimations; onToggled: backend.setTableAnimations(checked) }
                }

                RowLayout {
                    Layout.fillWidth: true
                    spacing: 12
                    ColumnLayout {
                        Layout.fillWidth: true; spacing: 1
                        Label { Layout.fillWidth: true; text: qsTr("Board coordinates"); font.pixelSize: 13; color: pal.ink }
                        Label { Layout.fillWidth: true; text: qsTr("Files a–h and ranks 1–8 tucked inside edge squares"); font.pixelSize: 11; color: pal.muted; elide: Text.ElideRight }
                    }
                    Switch { checked: backend.showCoordinates; onToggled: backend.setShowCoordinates(checked) }
                }

                RowLayout {
                    Layout.fillWidth: true
                    spacing: 12
                    ColumnLayout {
                        Layout.fillWidth: true; spacing: 1
                        Label { Layout.fillWidth: true; text: qsTr("Legal move hints"); font.pixelSize: 13; color: pal.ink }
                        Label { Layout.fillWidth: true; text: qsTr("Quiet dots showing reachable empty squares"); font.pixelSize: 11; color: pal.muted; elide: Text.ElideRight }
                    }
                    Switch { checked: backend.showLegalHints; onToggled: backend.setShowLegalHints(checked) }
                }

                RowLayout {
                    Layout.fillWidth: true
                    spacing: 12
                    ColumnLayout {
                        Layout.fillWidth: true; spacing: 1
                        Label { Layout.fillWidth: true; text: qsTr("Move commentary"); font.pixelSize: 13; color: pal.ink }
                        Label { Layout.fillWidth: true; text: qsTr("Natural 1–2 sentence tactical & opening insights"); font.pixelSize: 11; color: pal.muted; elide: Text.ElideRight }
                    }
                    Switch { checked: backend.moveCommentary; onToggled: backend.setMoveCommentary(checked) }
                }

                RowLayout {
                    Layout.fillWidth: true
                    spacing: 12
                    ColumnLayout {
                        Layout.fillWidth: true; spacing: 1
                        Label { Layout.fillWidth: true; text: qsTr("Coaching hints"); font.pixelSize: 13; color: pal.ink }
                        Label { Layout.fillWidth: true; text: qsTr("Suggested move + explanation in casual vs-Computer play"); font.pixelSize: 11; color: pal.muted; elide: Text.ElideRight }
                    }
                    Switch { checked: backend.coachingHints; onToggled: backend.setCoachingHints(checked) }
                }
            }

            // About Reti
            Rectangle {
                Layout.fillWidth: true
                implicitHeight: aboutRow.implicitHeight + 24
                radius: Math.max(8, theme.radius + 2)
                color: pal.surface
                border.width: 1
                border.color: pal.hairline

                RowLayout {
                    id: aboutRow
                    anchors.fill: parent
                    anchors.margins: 12
                    spacing: 12

                    Rectangle {
                        Layout.preferredWidth: 46; Layout.preferredHeight: 46; radius: 10
                        color: pal.surfaceElev; border.width: 1; border.color: pal.hairline
                        PieceGlyphItem {
                            anchors.centerIn: parent; width: 40; height: 40
                            pieceType: "knight"; isWhite: true
                            tableKey: backend.activeTable; themeSource: theme
                        }
                    }

                    ColumnLayout {
                        Layout.fillWidth: true; spacing: 2
                        Label { text: "Reti Chess · v1.2.3"; font.pixelSize: 13; font.weight: Font.DemiBold; color: pal.ink }
                        Label { text: qsTr("Developed by z1d0v · Offline, zero cloud, native Qt 6"); font.pixelSize: 11; color: pal.muted }
                    }

                    Button {
                        flat: true
                        text: qsTr("1921 Study")
                        onClicked: { backend.startReti1921Study(); dlg.close() }
                    }
                }
            }
        }
    }
}
