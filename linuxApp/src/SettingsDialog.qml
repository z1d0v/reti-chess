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
    width: Math.min(548, parent ? parent.width - 32 : 548)
    Material.roundedScale: theme.radius

    readonly property var pal: backend.palette
    property int focusRow: -1
    readonly property int activeTableIndex: {
        var list = backend.tables
        for (var i = 0; i < list.length; ++i) {
            if (list[i].key === backend.activeTable) return i
        }
        return 0
    }
    readonly property var activeTableMeta: {
        var list = backend.tables
        return list.length > dlg.activeTableIndex ? list[dlg.activeTableIndex] : null
    }

    function stepTable(delta) {
        var list = backend.tables
        if (list.length === 0) return
        var next = (dlg.activeTableIndex + delta + list.length) % list.length
        backend.selectTable(list[next].key)
        tableCarousel.positionViewAtIndex(next, ListView.Contain)
    }

    function ensureFocusRowVisible() {
        var approxY = [0, 210, 270, 355, 410, 465, 520, 575, 630, 685, 860, 960]
        if (dlg.focusRow < 0 || dlg.focusRow >= approxY.length) return
        var y = approxY[dlg.focusRow]
        var maxY = Math.max(0, setFlick.contentHeight - setFlick.height)
        if (y < setFlick.contentY + 24) setFlick.contentY = Math.max(0, y - 24)
        else if (y + 80 > setFlick.contentY + setFlick.height) setFlick.contentY = Math.min(maxY, y + 80 - setFlick.height)
    }

    function activateFocusRow() {
        switch (dlg.focusRow) {
        case 0: dlg.close(); break
        case 1: backend.selectEngineKind("native"); break
        case 2: backend.selectEngineKind("maia3"); break
        case 3: backend.setSoundEnabled(!backend.soundEnabled); break
        case 4: backend.setTableAnimations(!backend.tableAnimations); break
        case 5: backend.setShowCoordinates(!backend.showCoordinates); break
        case 6: backend.setShowLegalHints(!backend.showLegalHints); break
        case 7: backend.setMoveCommentary(!backend.moveCommentary); break
        case 8: backend.setCoachingHints(!backend.coachingHints); break
        case 9: backend.toggleZenMode(); break
        case 10: Qt.openUrlExternally("https://github.com/z1d0v"); break
        case 11: backend.startReti1921Study(); dlg.close(); break
        }
    }

    onOpened: {
        dlg.focusRow = -1
        tableCarousel.positionViewAtIndex(Math.max(0, dlg.activeTableIndex - 1), ListView.Beginning)
        setFlick.forceActiveFocus()
    }

    background: Rectangle {
        color: pal.surfaceElev
        border.width: 1
        border.color: pal.hairline
        radius: Math.max(12, Math.min(16, theme.radius + 8))
    }

    // Sleek custom pill toggle row (exact mobile RetiToggleRow rhythm + subtle keyboard focus ring)
    component RetiToggleRow: Rectangle {
        id: trow
        property string title: ""
        property string subtitle: ""
        property bool checked: false
        property bool keyFocused: false
        signal toggled(bool value)

        Layout.fillWidth: true
        implicitHeight: 50
        radius: 9
        color: trow.keyFocused ? pal.accentWash : "transparent"
        border.width: trow.keyFocused ? 1 : 0
        border.color: pal.accentHairline

        RowLayout {
            anchors.fill: parent
            anchors.leftMargin: trow.keyFocused ? 8 : 0
            anchors.rightMargin: trow.keyFocused ? 8 : 0
            spacing: 14

            ColumnLayout {
                Layout.fillWidth: true
                spacing: 2
                Label {
                    Layout.fillWidth: true
                    text: trow.title
                    font.pixelSize: 13
                    font.weight: Font.Medium
                    color: pal.ink
                    elide: Text.ElideRight
                }
                Label {
                    Layout.fillWidth: true
                    text: trow.subtitle
                    font.pixelSize: 11
                    color: pal.muted
                    elide: Text.ElideRight
                }
            }

            Rectangle {
                id: pillTrack
                Layout.preferredWidth: 42
                Layout.preferredHeight: 24
                radius: 12
                color: trow.checked ? pal.accent : pal.surface
                border.width: 1
                border.color: trow.checked ? pal.accent : pal.hairline

                Behavior on color { ColorAnimation { duration: 150 } }

                Rectangle {
                    width: 18
                    height: 18
                    radius: 9
                    y: 3
                    x: trow.checked ? 21 : 3
                    color: trow.checked ? pal.onAccent : pal.muted

                    Behavior on x { NumberAnimation { duration: 150; easing.type: Easing.OutCubic } }
                }
            }
        }

        MouseArea {
            anchors.fill: parent
            cursorShape: Qt.PointingHandCursor
            onClicked: trow.toggled(!trow.checked)
        }
    }

    // Hairline-divided About metadata row (exact mobile AboutMetaRow)
    component AboutMetaRow: Rectangle {
        id: mrow
        property string label: ""
        property string value: ""
        property bool accentValue: false
        property bool clickable: false
        property bool keyFocused: false
        signal clicked()

        Layout.fillWidth: true
        Layout.preferredHeight: 38
        color: mrow.keyFocused
                   ? pal.accentWash
                   : (mrow.clickable && mrowArea.containsMouse ? pal.surfacePressed : "transparent")

        RowLayout {
            anchors.fill: parent
            anchors.leftMargin: 16
            anchors.rightMargin: 16
            spacing: 12

            Label {
                text: mrow.label
                font.pixelSize: 12
                color: pal.muted
            }
            Item { Layout.fillWidth: true }
            RowLayout {
                spacing: 5
                Label {
                    text: mrow.value
                    font.family: mrow.accentValue ? "" : "JetBrains Mono"
                    font.pixelSize: 12
                    font.weight: mrow.accentValue ? Font.DemiBold : Font.Normal
                    color: mrow.accentValue ? pal.accent : pal.inkSoft
                    elide: Text.ElideRight
                }
                RetiIconItem {
                    visible: mrow.clickable
                    Layout.preferredWidth: 13
                    Layout.preferredHeight: 13
                    iconName: "externalLink"
                    color: mrow.accentValue ? pal.accent : pal.muted
                    strokeWidth: 1.85
                }
            }
        }

        MouseArea {
            id: mrowArea
            anchors.fill: parent
            enabled: mrow.clickable
            hoverEnabled: true
            cursorShape: mrow.clickable ? Qt.PointingHandCursor : Qt.ArrowCursor
            onClicked: mrow.clicked()
        }
    }

    contentItem: Flickable {
        id: setFlick
        focus: true
        implicitWidth: 544
        implicitHeight: Math.min((Overlay.overlay ? Overlay.overlay.height - 84 : 640), setCol.implicitHeight + 40)
        contentWidth: width
        contentHeight: setCol.implicitHeight + 40
        clip: true
        boundsBehavior: Flickable.StopAtBounds
        ScrollBar.vertical: ScrollBar { policy: ScrollBar.AsNeeded }

        Keys.onDownPressed: function(event) {
            dlg.focusRow = (dlg.focusRow < 0) ? 0 : Math.min(11, dlg.focusRow + 1)
            dlg.ensureFocusRowVisible()
            event.accepted = true
        }
        Keys.onUpPressed: function(event) {
            dlg.focusRow = (dlg.focusRow <= 0) ? 0 : (dlg.focusRow - 1)
            dlg.ensureFocusRowVisible()
            event.accepted = true
        }
        Keys.onLeftPressed: function(event) {
            if (dlg.focusRow <= 0) { dlg.focusRow = 0; dlg.stepTable(-1) }
            event.accepted = true
        }
        Keys.onRightPressed: function(event) {
            if (dlg.focusRow <= 0) { dlg.focusRow = 0; dlg.stepTable(1) }
            event.accepted = true
        }
        Keys.onSpacePressed: function(event) {
            if (dlg.focusRow >= 0) dlg.activateFocusRow()
            event.accepted = true
        }
        Keys.onReturnPressed: function(event) {
            if (dlg.focusRow >= 0) dlg.activateFocusRow()
            event.accepted = true
        }
        Keys.onEscapePressed: function(event) { dlg.close(); event.accepted = true }

        ColumnLayout {
            id: setCol
            x: 22
            y: 20
            width: setFlick.width - 44
            spacing: 16

            // Header
            RowLayout {
                Layout.fillWidth: true
                Label {
                    text: qsTr("Settings")
                    font.pixelSize: 21
                    font.weight: Font.DemiBold
                    color: pal.ink
                }
                Item { Layout.fillWidth: true }
                Rectangle {
                    Layout.preferredWidth: 32
                    Layout.preferredHeight: 32
                    radius: 16
                    color: setCloseArea.containsMouse ? pal.surfacePressed : pal.surface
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
                        id: setCloseArea
                        anchors.fill: parent
                        hoverEnabled: true
                        cursorShape: Qt.PointingHandCursor
                        onClicked: dlg.close()
                    }
                }
            }

            // =================================================================
            // 1. TABLES & SETS — Un-stretched Horizontal Square-Board Carousel
            // =================================================================
            ColumnLayout {
                Layout.fillWidth: true
                spacing: 10

                RowLayout {
                    Layout.fillWidth: true
                    Label {
                        text: qsTr("TABLES & SETS")
                        font.pixelSize: 11
                        font.weight: Font.DemiBold
                        font.letterSpacing: 1.0
                        color: pal.muted
                    }
                    Item { Layout.fillWidth: true }
                    Label {
                        text: (dlg.activeTableMeta ? dlg.activeTableMeta.displayName : "")
                                  + " · " + (dlg.activeTableIndex + 1) + " / " + backend.tables.length
                        font.family: "JetBrains Mono"
                        font.pixelSize: 11
                        font.weight: Font.Medium
                        color: pal.accent
                    }
                }

                // Horizontal carousel + edge fades + clickable ‹ / › chevrons
                Item {
                    Layout.fillWidth: true
                    Layout.preferredHeight: 136

                    ListView {
                        id: tableCarousel
                        anchors.fill: parent
                        orientation: ListView.Horizontal
                        spacing: 10
                        clip: true
                        rightMargin: 28
                        boundsBehavior: Flickable.StopAtBounds
                        model: backend.tables

                        readonly property bool canScrollBack: contentX > 4
                        readonly property bool canScrollFwd: (contentWidth - width - contentX) > 4

                        WheelHandler {
                            onWheel: function(event) {
                                var delta = (Math.abs(event.angleDelta.x) > Math.abs(event.angleDelta.y))
                                                ? -event.angleDelta.x : -event.angleDelta.y
                                var maxX = Math.max(0, tableCarousel.contentWidth - tableCarousel.width)
                                tableCarousel.contentX = Math.max(0, Math.min(maxX, tableCarousel.contentX + delta * 0.55))
                            }
                        }

                        delegate: Rectangle {
                            id: tableCard
                            required property var modelData
                            required property int index
                            readonly property bool sel: backend.activeTable === modelData.key
                            width: 114
                            height: 134
                            radius: 12
                            color: tableCard.sel ? pal.accentWash : (cardMouse.containsMouse ? pal.surfacePressed : pal.surface)
                            border.width: tableCard.sel ? 1.5 : 1
                            border.color: tableCard.sel ? pal.accent : pal.hairline

                            ColumnLayout {
                                anchors.fill: parent
                                anchors.margins: 9
                                spacing: 6

                                // True 1:1 square 74×74 miniature board with live pieces
                                MiniBoardPreviewItem {
                                    Layout.alignment: Qt.AlignHCenter
                                    Layout.preferredWidth: 74
                                    Layout.preferredHeight: 74
                                    tableKey: tableCard.modelData.key
                                    layoutKind: "setPreview"
                                    themeSource: theme
                                }

                                Label {
                                    Layout.alignment: Qt.AlignHCenter
                                    Layout.fillWidth: true
                                    horizontalAlignment: Text.AlignHCenter
                                    text: tableCard.modelData.displayName
                                    font.pixelSize: 13
                                    font.weight: tableCard.sel ? Font.DemiBold : Font.Medium
                                    color: tableCard.sel ? pal.accent : pal.ink
                                    elide: Text.ElideRight
                                }

                                Label {
                                    Layout.alignment: Qt.AlignHCenter
                                    Layout.fillWidth: true
                                    horizontalAlignment: Text.AlignHCenter
                                    text: tableCard.modelData.pickerSubtitle || tableCard.modelData.pieceStyleName
                                    font.family: "JetBrains Mono"
                                    font.pixelSize: 10
                                    color: tableCard.modelData.hasFightAnimation ? tableCard.modelData.accent : pal.muted
                                    elide: Text.ElideRight
                                }
                            }

                            MouseArea {
                                id: cardMouse
                                anchors.fill: parent
                                hoverEnabled: true
                                cursorShape: Qt.PointingHandCursor
                                onClicked: {
                                    backend.selectTable(tableCard.modelData.key)
                                    dlg.close()
                                }
                            }
                        }
                    }

                    // Left edge fade + clickable ‹ chevron
                    Rectangle {
                        visible: tableCarousel.canScrollBack
                        anchors.left: parent.left
                        anchors.top: parent.top
                        anchors.bottom: parent.bottom
                        width: 40
                        gradient: Gradient {
                            orientation: Gradient.Horizontal
                            GradientStop { position: 0.0; color: pal.surfaceElev }
                            GradientStop { position: 1.0; color: "transparent" }
                        }

                        Rectangle {
                            anchors.left: parent.left
                            anchors.verticalCenter: parent.verticalCenter
                            width: 26; height: 26; radius: 13
                            color: leftChevArea.containsMouse ? pal.accentWash : pal.surfaceElev
                            border.width: 1
                            border.color: pal.accentHairline

                            RetiIconItem {
                                anchors.centerIn: parent
                                width: 13; height: 13
                                iconName: "chevronLeft"
                                color: pal.accent
                                strokeWidth: 2.0
                            }
                            MouseArea {
                                id: leftChevArea
                                anchors.fill: parent
                                hoverEnabled: true
                                cursorShape: Qt.PointingHandCursor
                                onClicked: tableCarousel.contentX = Math.max(0, tableCarousel.contentX - 248)
                            }
                        }
                    }

                    // Right edge fade + clickable › chevron
                    Rectangle {
                        visible: tableCarousel.canScrollFwd
                        anchors.right: parent.right
                        anchors.top: parent.top
                        anchors.bottom: parent.bottom
                        width: 44
                        gradient: Gradient {
                            orientation: Gradient.Horizontal
                            GradientStop { position: 0.0; color: "transparent" }
                            GradientStop { position: 1.0; color: pal.surfaceElev }
                        }

                        Rectangle {
                            anchors.right: parent.right
                            anchors.verticalCenter: parent.verticalCenter
                            width: 26; height: 26; radius: 13
                            color: rightChevArea.containsMouse ? pal.accentWash : pal.surfaceElev
                            border.width: 1
                            border.color: pal.accentHairline

                            RetiIconItem {
                                anchors.centerIn: parent
                                width: 13; height: 13
                                iconName: "chevronRight"
                                color: pal.accent
                                strokeWidth: 2.0
                            }
                            MouseArea {
                                id: rightChevArea
                                anchors.fill: parent
                                hoverEnabled: true
                                cursorShape: Qt.PointingHandCursor
                                onClicked: {
                                    var maxX = Math.max(0, tableCarousel.contentWidth - tableCarousel.width)
                                    tableCarousel.contentX = Math.min(maxX, tableCarousel.contentX + 248)
                                }
                            }
                        }
                    }
                }

                // Animated Pill-Dot Progress Track
                Row {
                    Layout.alignment: Qt.AlignHCenter
                    spacing: 6
                    Repeater {
                        model: backend.tables
                        delegate: Rectangle {
                            required property var modelData
                            required property int index
                            readonly property bool isSel: backend.activeTable === modelData.key
                            height: 4
                            width: isSel ? 18 : 5
                            radius: 2
                            color: isSel ? pal.accent : pal.mutedDim

                            Behavior on width { NumberAnimation { duration: 200; easing.type: Easing.OutCubic } }

                            MouseArea {
                                anchors.fill: parent
                                anchors.margins: -4
                                cursorShape: Qt.PointingHandCursor
                                onClicked: {
                                    backend.selectTable(modelData.key)
                                    tableCarousel.positionViewAtIndex(index, ListView.Contain)
                                }
                            }
                        }
                    }
                }

                // Active table tagline + badge
                Label {
                    Layout.fillWidth: true
                    text: dlg.activeTableMeta
                              ? (dlg.activeTableMeta.tagline
                                 + (dlg.activeTableMeta.badgeText && dlg.activeTableMeta.badgeText.length > 0
                                        ? (" · " + dlg.activeTableMeta.badgeText) : ""))
                              : ""
                    font.pixelSize: 12
                    color: pal.muted
                    wrapMode: Text.Wrap
                }
            }

            Rectangle { Layout.fillWidth: true; Layout.preferredHeight: 1; color: pal.hairline }

            // =================================================================
            // 2. COMPUTER ENGINE
            // =================================================================
            ColumnLayout {
                Layout.fillWidth: true
                spacing: 8

                Label {
                    text: qsTr("COMPUTER ENGINE")
                    font.pixelSize: 11
                    font.weight: Font.DemiBold
                    font.letterSpacing: 1.0
                    color: pal.muted
                }

                Rectangle {
                    id: nativeCard
                    readonly property bool sel: backend.engineKind === "native"
                    Layout.fillWidth: true
                    implicitHeight: 54
                    radius: 10
                    color: nativeCard.sel ? pal.accentWash : (nativeArea.containsMouse ? pal.surfacePressed : pal.surface)
                    border.width: dlg.focusRow === 1 ? 1.5 : 1
                    border.color: (nativeCard.sel || dlg.focusRow === 1) ? pal.accent : pal.hairline

                    RowLayout {
                        anchors.fill: parent
                        anchors.leftMargin: 14
                        anchors.rightMargin: 14
                        spacing: 10
                        ColumnLayout {
                            Layout.fillWidth: true
                            spacing: 2
                            Label {
                                text: qsTr("Built-in Native C++")
                                font.pixelSize: 13
                                font.weight: Font.Medium
                                color: nativeCard.sel ? pal.accent : pal.ink
                            }
                            Label {
                                text: qsTr("Default · fast tactical search & sharp endgames")
                                font.pixelSize: 11
                                color: pal.muted
                            }
                        }
                        RetiIconItem {
                            visible: nativeCard.sel
                            Layout.preferredWidth: 18
                            Layout.preferredHeight: 18
                            iconName: "check"
                            color: pal.accent
                            strokeWidth: 2.0
                        }
                    }
                    MouseArea {
                        id: nativeArea
                        anchors.fill: parent
                        hoverEnabled: true
                        cursorShape: Qt.PointingHandCursor
                        onClicked: backend.selectEngineKind("native")
                    }
                }

                Rectangle {
                    id: maiaCard
                    readonly property bool sel: backend.engineKind === "maia3"
                    Layout.fillWidth: true
                    implicitHeight: 54
                    radius: 10
                    color: maiaCard.sel ? pal.accentWash : (maiaArea.containsMouse ? pal.surfacePressed : pal.surface)
                    border.width: dlg.focusRow === 2 ? 1.5 : 1
                    border.color: (maiaCard.sel || dlg.focusRow === 2) ? pal.accent : pal.hairline

                    RowLayout {
                        anchors.fill: parent
                        anchors.leftMargin: 14
                        anchors.rightMargin: 14
                        spacing: 10
                        ColumnLayout {
                            Layout.fillWidth: true
                            spacing: 2
                            Label {
                                text: qsTr("Maia-3 (5M Neural)")
                                font.pixelSize: 13
                                font.weight: Font.Medium
                                color: maiaCard.sel ? pal.accent : pal.ink
                            }
                            Label {
                                Layout.fillWidth: true
                                text: backend.maia3Available
                                          ? qsTr("Human-like moves trained on real games (600–2400)")
                                          : backend.maia3Status
                                font.pixelSize: 11
                                color: pal.muted
                                elide: Text.ElideRight
                            }
                        }
                        RetiIconItem {
                            visible: maiaCard.sel
                            Layout.preferredWidth: 18
                            Layout.preferredHeight: 18
                            iconName: "check"
                            color: pal.accent
                            strokeWidth: 2.0
                        }
                    }
                    MouseArea {
                        id: maiaArea
                        anchors.fill: parent
                        hoverEnabled: true
                        cursorShape: Qt.PointingHandCursor
                        onClicked: backend.selectEngineKind("maia3")
                    }
                }
            }

            Rectangle { Layout.fillWidth: true; Layout.preferredHeight: 1; color: pal.hairline }

            // =================================================================
            // 3. BOARD & FEEL
            // =================================================================
            ColumnLayout {
                Layout.fillWidth: true
                spacing: 4

                Label {
                    Layout.bottomMargin: 4
                    text: qsTr("BOARD & FEEL")
                    font.pixelSize: 11
                    font.weight: Font.DemiBold
                    font.letterSpacing: 1.0
                    color: pal.muted
                }

                RetiToggleRow {
                    title: qsTr("Sound effects")
                    subtitle: qsTr("Per-table synthesized acoustics & duel sounds")
                    checked: backend.soundEnabled
                    keyFocused: dlg.focusRow === 3
                    onToggled: function(v) { backend.setSoundEnabled(v) }
                }
                RetiToggleRow {
                    title: qsTr("Table animations")
                    subtitle: qsTr("Signature glides, Zen ink & capture duels (off for simple mode)")
                    checked: backend.tableAnimations
                    keyFocused: dlg.focusRow === 4
                    onToggled: function(v) { backend.setTableAnimations(v) }
                }
                RetiToggleRow {
                    title: qsTr("Board coordinates")
                    subtitle: qsTr("Files a–h and ranks 1–8 tucked inside edge squares")
                    checked: backend.showCoordinates
                    keyFocused: dlg.focusRow === 5
                    onToggled: function(v) { backend.setShowCoordinates(v) }
                }
                RetiToggleRow {
                    title: qsTr("Legal move hints")
                    subtitle: qsTr("Subtle dots on empty legal destination squares when a piece is selected")
                    checked: backend.showLegalHints
                    keyFocused: dlg.focusRow === 6
                    onToggled: function(v) { backend.setShowLegalHints(v) }
                }
                RetiToggleRow {
                    title: qsTr("Move commentary")
                    subtitle: qsTr("Balanced chess insights — scroll or press [ to peek at the previous move")
                    checked: backend.moveCommentary
                    keyFocused: dlg.focusRow === 7
                    onToggled: function(v) { backend.setMoveCommentary(v) }
                }
                RetiToggleRow {
                    title: qsTr("Coaching hints")
                    subtitle: qsTr("Suggests a move with a strategic & tactical explanation (casual AI only)")
                    checked: backend.coachingHints
                    keyFocused: dlg.focusRow === 8
                    onToggled: function(v) { backend.setCoachingHints(v) }
                }
                RetiToggleRow {
                    title: qsTr("Zen mode")
                    subtitle: qsTr("Hide header, companion cards, and footer for pure focus")
                    checked: backend.zenMode
                    keyFocused: dlg.focusRow === 9
                    onToggled: function() { backend.toggleZenMode() }
                }
            }

            Rectangle { Layout.fillWidth: true; Layout.preferredHeight: 1; color: pal.hairline }

            // =================================================================
            // 4. ABOUT — Refined Studio Card (exact port of mobile SettingsSheet)
            // =================================================================
            ColumnLayout {
                Layout.fillWidth: true
                spacing: 10

                Label {
                    text: qsTr("ABOUT")
                    font.pixelSize: 11
                    font.weight: Font.DemiBold
                    font.letterSpacing: 1.0
                    color: pal.muted
                }

                Rectangle {
                    Layout.fillWidth: true
                    implicitHeight: aboutCardCol.implicitHeight
                    radius: 14
                    clip: true
                    color: pal.surface
                    border.width: 1
                    border.color: pal.hairline

                    ColumnLayout {
                        id: aboutCardCol
                        anchors.left: parent.left
                        anchors.right: parent.right
                        spacing: 0

                        // Top Identity & 1921 Réti Story
                        ColumnLayout {
                            Layout.fillWidth: true
                            Layout.margins: 16
                            spacing: 12

                            RowLayout {
                                Layout.fillWidth: true
                                spacing: 12

                                Rectangle {
                                    Layout.preferredWidth: 48
                                    Layout.preferredHeight: 48
                                    radius: 12
                                    color: pal.surfaceElev
                                    border.width: 1
                                    border.color: pal.accentHairline

                                    RetiMarkItem {
                                        anchors.centerIn: parent
                                        width: 42
                                        height: 42
                                        tableKey: backend.activeTable
                                        themeSource: theme
                                    }
                                }

                                ColumnLayout {
                                    Layout.fillWidth: true
                                    spacing: 3

                                    RowLayout {
                                        spacing: 8
                                        Label {
                                            text: "Reti"
                                            font.pixelSize: 19
                                            font.weight: Font.DemiBold
                                            color: pal.ink
                                        }
                                        Rectangle {
                                            Layout.preferredHeight: 20
                                            implicitWidth: verLbl.implicitWidth + 14
                                            radius: 6
                                            color: pal.accentWash
                                            border.width: 1
                                            border.color: pal.accentHairline
                                            Label {
                                                id: verLbl
                                                anchors.centerIn: parent
                                                text: "v1.2.3"
                                                font.family: "JetBrains Mono"
                                                font.pixelSize: 11
                                                font.weight: Font.Medium
                                                color: pal.accent
                                            }
                                        }
                                    }

                                    Label {
                                        text: qsTr("Chess, distilled")
                                        font.pixelSize: 12
                                        color: pal.muted
                                    }
                                }
                            }

                            Label {
                                Layout.fillWidth: true
                                text: qsTr("Named for Richard Réti's 1921 four-piece endgame study — one quiet diagonal king walk solving two impossible goals at once.")
                                font.pixelSize: 13
                                lineHeight: 1.42
                                color: pal.inkSoft
                                wrapMode: Text.Wrap
                            }
                        }

                        // Hairline-divided metadata rows
                        Rectangle {
                            visible: Boolean(backend.ascentRecordMap.hasRecord)
                            Layout.fillWidth: true; Layout.preferredHeight: 1; color: pal.hairline
                        }
                        AboutMetaRow {
                            visible: Boolean(backend.ascentRecordMap.hasRecord)
                            label: qsTr("Ascent record")
                            value: (backend.ascentRecordMap.bestRunElo || 0) + " · " + (backend.ascentRecordMap.rankLabel || "")
                            accentValue: true
                        }

                        Rectangle { Layout.fillWidth: true; Layout.preferredHeight: 1; color: pal.hairline }
                        AboutMetaRow {
                            label: qsTr("Developed by")
                            value: "z1d0v"
                            accentValue: true
                            clickable: true
                            keyFocused: dlg.focusRow === 10
                            onClicked: Qt.openUrlExternally("https://github.com/z1d0v")
                        }

                        Rectangle { Layout.fillWidth: true; Layout.preferredHeight: 1; color: pal.hairline }
                        AboutMetaRow {
                            label: qsTr("Privacy")
                            value: qsTr("100% offline · Zero ads or tracking")
                        }

                        Rectangle { Layout.fillWidth: true; Layout.preferredHeight: 1; color: pal.hairline }
                        AboutMetaRow {
                            label: qsTr("AI engines")
                            value: qsTr("Native C++ · Maia-3 5M (CSSLab)")
                        }

                        Rectangle { Layout.fillWidth: true; Layout.preferredHeight: 1; color: pal.hairline }
                        AboutMetaRow {
                            label: qsTr("License")
                            value: "GNU AGPL-3.0"
                        }

                        Rectangle { Layout.fillWidth: true; Layout.preferredHeight: 1; color: pal.hairline }

                        // Interactive Accent-Washed 1921 Réti Study Footer Row
                        Rectangle {
                            Layout.fillWidth: true
                            implicitHeight: studyRow.implicitHeight + 26
                            color: (studyRowArea.containsMouse || dlg.focusRow === 11)
                                       ? pal.accentWash
                                       : Qt.rgba(pal.accentWash.r, pal.accentWash.g, pal.accentWash.b, pal.accentWash.a * 0.65)

                            RowLayout {
                                id: studyRow
                                anchors.left: parent.left
                                anchors.right: parent.right
                                anchors.verticalCenter: parent.verticalCenter
                                anchors.leftMargin: 16
                                anchors.rightMargin: 16
                                spacing: 10

                                ColumnLayout {
                                    Layout.fillWidth: true
                                    spacing: 2
                                    Label {
                                        text: qsTr("Play the 1921 Réti Study")
                                        font.pixelSize: 13
                                        font.weight: Font.DemiBold
                                        color: pal.accent
                                    }
                                    Label {
                                        text: qsTr("White to move and draw · Classic 4-piece composition")
                                        font.pixelSize: 11
                                        color: pal.muted
                                    }
                                }

                                RetiIconItem {
                                    Layout.preferredWidth: 16
                                    Layout.preferredHeight: 16
                                    iconName: "chevronRight"
                                    color: pal.accent
                                    strokeWidth: 1.9
                                }
                            }

                            MouseArea {
                                id: studyRowArea
                                anchors.fill: parent
                                hoverEnabled: true
                                cursorShape: Qt.PointingHandCursor
                                onClicked: {
                                    backend.startReti1921Study()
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
