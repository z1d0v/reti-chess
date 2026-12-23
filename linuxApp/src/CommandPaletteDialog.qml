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
    width: Math.min(490, parent ? parent.width - 32 : 490)
    Material.roundedScale: theme.radius

    signal openPlayHub()
    signal openAscent()
    signal openSettings()
    signal openShortcuts()
    signal openAlgebraicMove()
    signal requestResign()

    readonly property var pal: backend.palette
    property string query: ""
    property int selectedIndex: 0
    property int stateTick: 0

    readonly property var allCommands: {
        // Touch reactive properties so toggle badges & contextual items stay live
        var _t = dlg.stateTick
        var _tbl = backend.activeTable
        var _snd = backend.soundEnabled
        var _ani = backend.tableAnimations
        var _crd = backend.showCoordinates
        var _leg = backend.showLegalHints
        var _com = backend.moveCommentary
        var _coa = backend.coachingHints
        var _zen = backend.zenMode
        var _hs = backend.coachHintSan
        var _cu = backend.canUndo
        var _cr = backend.canResign
        var _ht = backend.isHumanTurn
        var _ah = backend.allowsCoachingHint
        var _pm = backend.isPuzzleMode
        var items = []

        // Game actions
        if (_hs.length > 0) {
            items.push({
                id: "play_hint", group: qsTr("Game"),
                title: qsTr("Play suggested move") + " · " + _hs,
                shortcut: "", badge: "", swatch: "",
                run: function() { backend.playCoachingHintMove() }
            })
        }
        if (_ht) {
            items.push({
                id: "type_move", group: qsTr("Game"),
                title: qsTr("Type algebraic move (e4, Nf3, O-O)"),
                shortcut: "/", badge: "", swatch: "",
                run: function() { dlg.openAlgebraicMove() }
            })
        }
        if (_ah || _pm) {
            items.push({
                id: "hint", group: qsTr("Game"),
                title: _pm ? qsTr("Puzzle hint") : qsTr("Coaching hint"),
                shortcut: "H", badge: "", swatch: "",
                run: function() { backend.requestCoachingHint() }
            })
        }
        if (_cu) {
            items.push({
                id: "undo", group: qsTr("Game"),
                title: qsTr("Undo move"),
                shortcut: "Ctrl+Z", badge: "", swatch: "",
                run: function() { backend.undoMove() }
            })
        }
        items.push({
            id: "flip", group: qsTr("Game"),
            title: qsTr("Flip board"),
            shortcut: "F", badge: "", swatch: "",
            run: function() { backend.toggleFlipBoard() }
        })
        items.push({
            id: "rematch", group: qsTr("Game"),
            title: qsTr("Quick rematch"),
            shortcut: "Ctrl+N", badge: "", swatch: "",
            run: function() { backend.quickRestartLastMode() }
        })
        if (_cr) {
            items.push({
                id: "resign", group: qsTr("Game"),
                title: qsTr("Resign current game"),
                shortcut: "Ctrl+Shift+R", badge: "", swatch: "",
                run: function() { dlg.requestResign() }
            })
        }
        items.push({
            id: "copy_pgn", group: qsTr("Game"),
            title: qsTr("Copy PGN to clipboard"),
            shortcut: "", badge: "", swatch: "",
            run: function() { backend.copyPgnToClipboard() }
        })
        items.push({
            id: "copy_fen", group: qsTr("Game"),
            title: qsTr("Copy FEN to clipboard"),
            shortcut: "", badge: "", swatch: "",
            run: function() { backend.copyFenToClipboard() }
        })

        // Modes
        items.push({
            id: "play_hub", group: qsTr("Modes"),
            title: qsTr("Open Play Hub"),
            shortcut: "N", badge: "", swatch: "",
            run: function() { dlg.openPlayHub() }
        })
        items.push({
            id: "ascent", group: qsTr("Modes"),
            title: qsTr("Open Ascent Elo ladder"),
            shortcut: "A", badge: "", swatch: "",
            run: function() { dlg.openAscent() }
        })
        items.push({
            id: "next_puzzle", group: qsTr("Modes"),
            title: qsTr("Play next puzzle"),
            shortcut: "", badge: "", swatch: "",
            run: function() { backend.startNextPuzzle() }
        })
        items.push({
            id: "reti_study", group: qsTr("Modes"),
            title: qsTr("Play the 1921 Réti Study"),
            shortcut: "", badge: "", swatch: "",
            run: function() { backend.startReti1921Study() }
        })

        // Tables (1..6)
        var tbls = backend.tables
        for (var i = 0; i < tbls.length; ++i) {
            (function(t, idx) {
                items.push({
                    id: "table_" + t.key, group: qsTr("Tables"),
                    title: qsTr("Table") + " · " + t.displayName + " (" + t.pickerSubtitle + ")",
                    shortcut: String(idx + 1),
                    badge: (_tbl === t.key) ? qsTr("Active") : "",
                    swatch: t.darkSquare,
                    run: function() { backend.selectTable(t.key) }
                })
            })(tbls[i], i)
        }

        // Settings toggles
        items.push({
            id: "tog_zen", group: qsTr("Settings"),
            title: qsTr("Zen mode"),
            shortcut: "Z", badge: _zen ? qsTr("On") : qsTr("Off"), swatch: "",
            run: function() { backend.toggleZenMode() }
        })
        items.push({
            id: "tog_sound", group: qsTr("Settings"),
            title: qsTr("Sound effects"),
            shortcut: "", badge: _snd ? qsTr("On") : qsTr("Off"), swatch: "",
            run: function() { backend.setSoundEnabled(!backend.soundEnabled) }
        })
        items.push({
            id: "tog_anim", group: qsTr("Settings"),
            title: qsTr("Table animations"),
            shortcut: "", badge: _ani ? qsTr("On") : qsTr("Off"), swatch: "",
            run: function() { backend.setTableAnimations(!backend.tableAnimations) }
        })
        items.push({
            id: "tog_coords", group: qsTr("Settings"),
            title: qsTr("Board coordinates"),
            shortcut: "", badge: _crd ? qsTr("On") : qsTr("Off"), swatch: "",
            run: function() { backend.setShowCoordinates(!backend.showCoordinates) }
        })
        items.push({
            id: "tog_legal", group: qsTr("Settings"),
            title: qsTr("Legal move hints"),
            shortcut: "", badge: _leg ? qsTr("On") : qsTr("Off"), swatch: "",
            run: function() { backend.setShowLegalHints(!backend.showLegalHints) }
        })
        items.push({
            id: "tog_comm", group: qsTr("Settings"),
            title: qsTr("Move commentary"),
            shortcut: "", badge: _com ? qsTr("On") : qsTr("Off"), swatch: "",
            run: function() { backend.setMoveCommentary(!backend.moveCommentary) }
        })
        items.push({
            id: "tog_coach", group: qsTr("Settings"),
            title: qsTr("Coaching hints"),
            shortcut: "", badge: _coa ? qsTr("On") : qsTr("Off"), swatch: "",
            run: function() { backend.setCoachingHints(!backend.coachingHints) }
        })

        // App
        items.push({
            id: "settings", group: qsTr("App"),
            title: qsTr("Open Settings"),
            shortcut: ",", badge: "", swatch: "",
            run: function() { dlg.openSettings() }
        })
        items.push({
            id: "shortcuts", group: qsTr("App"),
            title: qsTr("Keyboard shortcuts"),
            shortcut: "?", badge: "", swatch: "",
            run: function() { dlg.openShortcuts() }
        })
        items.push({
            id: "quit", group: qsTr("App"),
            title: qsTr("Quit"),
            shortcut: "Q", badge: "", swatch: "",
            run: function() { Qt.quit() }
        })
        return items
    }

    readonly property var filteredCommands: {
        var q = dlg.query.trim().toLowerCase()
        var src = dlg.allCommands
        if (q.length === 0) return src
        var terms = q.split(/\s+/)
        var out = []
        for (var i = 0; i < src.length; ++i) {
            var hay = (src[i].group + " " + src[i].title + " " + src[i].shortcut).toLowerCase()
            var ok = true
            for (var j = 0; j < terms.length; ++j) {
                if (hay.indexOf(terms[j]) < 0) { ok = false; break }
            }
            if (ok) out.push(src[i])
        }
        return out
    }

    function executeSelected() {
        var list = dlg.filteredCommands
        if (list.length === 0) return
        var idx = Math.max(0, Math.min(dlg.selectedIndex, list.length - 1))
        var item = list[idx]
        dlg.close()
        item.run()
    }

    onAboutToShow: {
        dlg.query = ""
        dlg.selectedIndex = 0
        dlg.stateTick += 1
        filterInput.text = ""
    }
    onOpened: filterInput.forceActiveFocus()

    background: Rectangle {
        color: pal.surfaceElev
        border.width: 1.25
        border.color: pal.accentHairline
        radius: Math.max(12, Math.min(16, theme.radius + 8))
    }

    contentItem: ColumnLayout {
        implicitWidth: 486
        spacing: 0

        // Search header bar
        RowLayout {
            Layout.fillWidth: true
            Layout.leftMargin: 16
            Layout.rightMargin: 14
            Layout.topMargin: 12
            Layout.bottomMargin: 10
            spacing: 10

            Label {
                text: "›"
                font.family: "JetBrains Mono"
                font.pixelSize: 18
                font.weight: Font.DemiBold
                color: pal.accent
            }

            Item {
                Layout.fillWidth: true
                Layout.preferredHeight: 28

                Label {
                    anchors.left: parent.left
                    anchors.right: parent.right
                    anchors.verticalCenter: parent.verticalCenter
                    visible: filterInput.text.length === 0
                    text: qsTr("Type a command, table, or setting…")
                    color: pal.muted
                    font.pixelSize: 14
                    elide: Text.ElideRight
                }

                TextInput {
                    id: filterInput
                    anchors.left: parent.left
                    anchors.right: parent.right
                    anchors.verticalCenter: parent.verticalCenter
                    color: pal.ink
                    selectionColor: pal.accentWash
                    selectedTextColor: pal.ink
                    font.pixelSize: 14
                    clip: true
                    onTextChanged: {
                        dlg.query = text
                        dlg.selectedIndex = 0
                    }
                    Keys.onDownPressed: function(event) {
                        var n = dlg.filteredCommands.length
                        if (n > 0) {
                            dlg.selectedIndex = (dlg.selectedIndex + 1) % n
                            cmdList.positionViewAtIndex(dlg.selectedIndex, ListView.Contain)
                        }
                        event.accepted = true
                    }
                    Keys.onUpPressed: function(event) {
                        var n = dlg.filteredCommands.length
                        if (n > 0) {
                            dlg.selectedIndex = (dlg.selectedIndex - 1 + n) % n
                            cmdList.positionViewAtIndex(dlg.selectedIndex, ListView.Contain)
                        }
                        event.accepted = true
                    }
                    Keys.onReturnPressed: function(event) { dlg.executeSelected(); event.accepted = true }
                    Keys.onEnterPressed: function(event) { dlg.executeSelected(); event.accepted = true }
                    Keys.onEscapePressed: function(event) { dlg.close(); event.accepted = true }
                }
            }

            Rectangle {
                Layout.preferredHeight: 22
                implicitWidth: escLbl.implicitWidth + 12
                radius: 5
                color: pal.surface
                border.width: 1
                border.color: pal.hairline
                Label {
                    id: escLbl
                    anchors.centerIn: parent
                    text: "Esc"
                    font.family: "JetBrains Mono"
                    font.pixelSize: 10
                    color: pal.muted
                }
            }
        }

        Rectangle {
            Layout.fillWidth: true
            Layout.preferredHeight: 1
            color: pal.hairline
        }

        // Scrollable filtered command list
        ListView {
            id: cmdList
            Layout.fillWidth: true
            Layout.preferredHeight: Math.min(396, Math.max(56, count * 40 + 14))
            clip: true
            topMargin: 6
            bottomMargin: 8
            leftMargin: 8
            rightMargin: 8
            spacing: 2
            boundsBehavior: Flickable.StopAtBounds
            model: dlg.filteredCommands
            ScrollBar.vertical: ScrollBar { policy: ScrollBar.AsNeeded }

            delegate: Rectangle {
                id: cmdRow
                required property var modelData
                required property int index
                readonly property bool active: index === dlg.selectedIndex
                width: ListView.view.width - 16
                height: 38
                radius: 8
                color: cmdRow.active ? pal.accentWash : "transparent"
                border.width: cmdRow.active ? 1 : 0
                border.color: pal.accentHairline

                RowLayout {
                    anchors.fill: parent
                    anchors.leftMargin: 10
                    anchors.rightMargin: 10
                    spacing: 10

                    Rectangle {
                        visible: cmdRow.modelData.swatch !== ""
                        Layout.preferredWidth: 10
                        Layout.preferredHeight: 10
                        radius: 5
                        color: cmdRow.modelData.swatch !== "" ? cmdRow.modelData.swatch : "transparent"
                        border.width: 1
                        border.color: pal.hairline
                    }

                    Label {
                        Layout.preferredWidth: 66
                        text: cmdRow.modelData.group
                        font.family: "JetBrains Mono"
                        font.pixelSize: 10
                        color: cmdRow.active ? pal.accent : pal.mutedDim
                        elide: Text.ElideRight
                    }

                    Label {
                        Layout.fillWidth: true
                        text: cmdRow.modelData.title
                        font.pixelSize: 13
                        font.weight: cmdRow.active ? Font.Medium : Font.Normal
                        color: cmdRow.active ? pal.ink : pal.inkSoft
                        elide: Text.ElideRight
                    }

                    Rectangle {
                        visible: cmdRow.modelData.badge !== ""
                        Layout.preferredHeight: 20
                        implicitWidth: badgeLbl.implicitWidth + 12
                        radius: 5
                        color: (cmdRow.modelData.badge === qsTr("On") || cmdRow.modelData.badge === qsTr("Active"))
                                   ? pal.accentWash : pal.surface
                        border.width: 1
                        border.color: (cmdRow.modelData.badge === qsTr("On") || cmdRow.modelData.badge === qsTr("Active"))
                                          ? pal.accentHairline : pal.hairline
                        Label {
                            id: badgeLbl
                            anchors.centerIn: parent
                            text: cmdRow.modelData.badge
                            font.family: "JetBrains Mono"
                            font.pixelSize: 10
                            color: (cmdRow.modelData.badge === qsTr("On") || cmdRow.modelData.badge === qsTr("Active"))
                                       ? pal.accent : pal.muted
                        }
                    }

                    Rectangle {
                        visible: cmdRow.modelData.shortcut !== ""
                        Layout.preferredHeight: 20
                        implicitWidth: scLbl.implicitWidth + 12
                        radius: 5
                        color: pal.surface
                        border.width: 1
                        border.color: pal.hairline
                        Label {
                            id: scLbl
                            anchors.centerIn: parent
                            text: cmdRow.modelData.shortcut
                            font.family: "JetBrains Mono"
                            font.pixelSize: 10
                            color: cmdRow.active ? pal.accent : pal.muted
                        }
                    }
                }

                MouseArea {
                    anchors.fill: parent
                    hoverEnabled: true
                    cursorShape: Qt.PointingHandCursor
                    onEntered: dlg.selectedIndex = cmdRow.index
                    onClicked: {
                        dlg.selectedIndex = cmdRow.index
                        dlg.executeSelected()
                    }
                }
            }

            Label {
                anchors.centerIn: parent
                visible: cmdList.count === 0
                text: qsTr("No matching commands")
                font.pixelSize: 13
                color: pal.muted
            }
        }
    }
}
