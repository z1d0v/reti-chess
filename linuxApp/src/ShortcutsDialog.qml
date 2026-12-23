import QtQuick
import QtQuick.Controls
import QtQuick.Controls.Material
import QtQuick.Layouts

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

    contentItem: ColumnLayout {
        implicitWidth: 400
        spacing: 12

        RowLayout {
            Layout.fillWidth: true
            Label { text: qsTr("Keyboard shortcuts"); font.pixelSize: 18; font.weight: Font.DemiBold; color: pal.ink }
            Item { Layout.fillWidth: true }
            Button { flat: true; text: "✕"; onClicked: dlg.close() }
        }

        GridLayout {
            Layout.fillWidth: true
            columns: 2
            columnSpacing: 20
            rowSpacing: 6

            Repeater {
                model: [
                    { k: "Arrow keys", d: qsTr("Move board cursor") },
                    { k: "Space / Enter", d: qsTr("Select, move, or skip fight animation") },
                    { k: "1 – 6", d: qsTr("Switch table (Ronin → Omarchy)") },
                    { k: "N / Ctrl+N", d: qsTr("Play Hub / Quick restart") },
                    { k: "H", d: qsTr("Coaching or puzzle hint") },
                    { k: "Ctrl+Z", d: qsTr("Undo move") },
                    { k: "[ / ]", d: qsTr("Previous / Latest commentary") },
                    { k: "F", d: qsTr("Flip board") },
                    { k: "B", d: qsTr("Toggle move history") },
                    { k: "Tab", d: qsTr("Zen mode") },
                    { k: ",", d: qsTr("Settings") },
                    { k: "? / F1", d: qsTr("Show shortcuts") },
                    { k: "Q", d: qsTr("Quit") }
                ]
                delegate: RowLayout {
                    required property var modelData
                    Layout.columnSpan: 2
                    Layout.fillWidth: true
                    spacing: 12
                    Label {
                        Layout.preferredWidth: 112
                        text: modelData.k
                        font.family: "JetBrains Mono"
                        font.pixelSize: 12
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
