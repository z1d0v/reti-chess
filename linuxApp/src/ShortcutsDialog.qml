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
    width: Math.min(460, parent ? parent.width - 32 : 460)
    Material.roundedScale: theme.radius

    readonly property var pal: backend.palette

    background: Rectangle {
        color: pal.surfaceElev
        border.width: 1
        border.color: pal.hairline
        radius: Math.max(12, Math.min(16, theme.radius + 8))
    }

    contentItem: ColumnLayout {
        implicitWidth: 420
        spacing: 12

        RowLayout {
            Layout.fillWidth: true
            Label {
                text: qsTr("Keyboard shortcuts")
                font.pixelSize: 19
                font.weight: Font.DemiBold
                color: pal.ink
            }
            Item { Layout.fillWidth: true }
            Rectangle {
                Layout.preferredWidth: 30
                Layout.preferredHeight: 30
                radius: 15
                color: scCloseArea.containsMouse ? pal.surfacePressed : pal.surface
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
                    id: scCloseArea
                    anchors.fill: parent
                    hoverEnabled: true
                    cursorShape: Qt.PointingHandCursor
                    onClicked: dlg.close()
                }
            }
        }

        Label {
            text: qsTr("BOARD & PLAY")
            font.pixelSize: 10
            font.weight: Font.DemiBold
            font.letterSpacing: 1.0
            color: pal.muted
        }

        ColumnLayout {
            Layout.fillWidth: true
            spacing: 6

            Repeater {
                model: [
                    { k: "Arrow keys", d: qsTr("Move board cursor") },
                    { k: "Tab / Shift+Tab", d: qsTr("Cycle movable pieces & legal targets") },
                    { k: "Space / Enter", d: qsTr("Select, move, or skip fight animation") },
                    { k: "/", d: qsTr("Type algebraic move (e4, Nf3, O-O)") },
                    { k: "Q / R / B / N", d: qsTr("Choose promotion piece") },
                    { k: "H", d: qsTr("Coaching or puzzle hint") },
                    { k: "Ctrl+Z", d: qsTr("Undo move") },
                    { k: "[ / ]", d: qsTr("Previous / Latest commentary") },
                    { k: "F", d: qsTr("Flip board") }
                ]
                delegate: RowLayout {
                    required property var modelData
                    Layout.fillWidth: true
                    spacing: 12
                    Label {
                        Layout.preferredWidth: 124
                        text: modelData.k
                        font.family: "JetBrains Mono"
                        font.pixelSize: 11
                        font.weight: Font.Medium
                        color: pal.accent
                    }
                    Label {
                        Layout.fillWidth: true
                        text: modelData.d
                        font.pixelSize: 13
                        color: pal.inkSoft
                    }
                }
            }
        }

        Rectangle { Layout.fillWidth: true; Layout.preferredHeight: 1; color: pal.hairline }

        Label {
            text: qsTr("APP & NAVIGATION")
            font.pixelSize: 10
            font.weight: Font.DemiBold
            font.letterSpacing: 1.0
            color: pal.muted
        }

        ColumnLayout {
            Layout.fillWidth: true
            spacing: 6

            Repeater {
                model: [
                    { k: "Ctrl+K / :", d: qsTr("Command palette") },
                    { k: "Hold Alt", d: qsTr("Peek keycap hints on controls") },
                    { k: "1 – 6", d: qsTr("Switch table (Ronin → Omarchy)") },
                    { k: "N / Ctrl+N", d: qsTr("Play Hub / Quick restart") },
                    { k: "A", d: qsTr("Open Ascent ladder") },
                    { k: "Z / F11", d: qsTr("Zen mode") },
                    { k: ",", d: qsTr("Settings") },
                    { k: "Ctrl+Shift+R", d: qsTr("Resign current game") },
                    { k: "? / F1", d: qsTr("Show shortcuts") },
                    { k: "Q", d: qsTr("Quit") }
                ]
                delegate: RowLayout {
                    required property var modelData
                    Layout.fillWidth: true
                    spacing: 12
                    Label {
                        Layout.preferredWidth: 124
                        text: modelData.k
                        font.family: "JetBrains Mono"
                        font.pixelSize: 11
                        font.weight: Font.Medium
                        color: pal.accent
                    }
                    Label {
                        Layout.fillWidth: true
                        text: modelData.d
                        font.pixelSize: 13
                        color: pal.inkSoft
                    }
                }
            }
        }
    }
}
