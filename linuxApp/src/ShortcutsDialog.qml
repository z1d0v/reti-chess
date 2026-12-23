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
    width: Math.min(430, parent ? parent.width - 32 : 430)
    Material.roundedScale: theme.radius

    readonly property var pal: backend.palette

    background: Rectangle {
        color: pal.surfaceElev
        border.width: 1
        border.color: pal.hairline
        radius: Math.max(12, Math.min(16, theme.radius + 8))
    }

    contentItem: ColumnLayout {
        implicitWidth: 390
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

        ColumnLayout {
            Layout.fillWidth: true
            spacing: 7

            Repeater {
                model: [
                    { k: "Arrow keys", d: qsTr("Move board cursor") },
                    { k: "Space / Enter", d: qsTr("Select, move, or skip fight animation") },
                    { k: "1 – 6", d: qsTr("Switch table (Ronin → Omarchy)") },
                    { k: "N / Ctrl+N", d: qsTr("Play Hub / Quick restart") },
                    { k: "A", d: qsTr("Open Ascent ladder") },
                    { k: "H", d: qsTr("Coaching or puzzle hint") },
                    { k: "Ctrl+Z", d: qsTr("Undo move") },
                    { k: "[ / ]", d: qsTr("Previous / Latest commentary") },
                    { k: "F", d: qsTr("Flip board") },
                    { k: "Tab", d: qsTr("Zen mode") },
                    { k: ",", d: qsTr("Settings") },
                    { k: "? / F1", d: qsTr("Show shortcuts") },
                    { k: "Q", d: qsTr("Quit") }
                ]
                delegate: RowLayout {
                    required property var modelData
                    Layout.fillWidth: true
                    spacing: 12
                    Label {
                        Layout.preferredWidth: 112
                        text: modelData.k
                        font.family: "JetBrains Mono"
                        font.pixelSize: 12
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
