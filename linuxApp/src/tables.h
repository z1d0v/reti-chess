#pragma once

#include <QColor>
#include <QString>
#include <QVariantMap>

#include <vector>

class Theme;

namespace reti {

enum class TableId : uint8_t {
    Ronin = 0,
    Washi,
    Fable,
    Modern,
    Walnut,
    Omarchy,
};

enum class CaptureAnimStyle : uint8_t {
    CalmFade = 0,
    RoninDuel,
    WashiZen,
    FableScuffle,
    ModernArchitectural,
    WalnutHeirloom,
};

enum class SoundProfile : uint8_t {
    Ronin = 0,
    Woodblock,
    Storybook,
    Slate,
    Hardwood,
};

struct TablePalette {
    TableId id = TableId::Ronin;
    QString key;
    QString displayName;
    QString tagline;
    QString pieceStyleName;
    QString pickerSubtitle;
    QString badgeText;
    bool isDark = false;
    bool hasFightAnimation = false;
    CaptureAnimStyle captureStyle = CaptureAnimStyle::RoninDuel;
    SoundProfile soundProfile = SoundProfile::Ronin;
    int slideDurationMs = 170;

    // Chrome colors
    QColor bg;
    QColor surface;
    QColor surfaceElev;
    QColor surfacePressed;
    QColor hairline;
    QColor accentHairline;
    QColor ink;
    QColor inkSoft;
    QColor muted;
    QColor mutedDim;
    QColor accent;
    QColor accentBright;
    QColor accentWash;
    QColor onAccent;
    QColor danger;
    QColor dangerWash;
    QColor scrim;

    // Board colors
    QColor lightSquare;
    QColor darkSquare;
    QColor boardBorder;
    QColor lastMoveLight;
    QColor lastMoveDark;
    QColor selectedSquare;
    QColor legalDot;
    QColor captureRing;
    QColor checkHalo;
    QColor coordOnLight;
    QColor coordOnDark;

    // Piece materials
    QColor whiteFill;
    QColor whiteShade;
    QColor whiteStroke;
    QColor whiteDetail;
    QColor blackFill;
    QColor blackShade;
    QColor blackStroke;
    QColor blackDetail;

    QVariantMap toVariantMap() const;
};

TableId tableIdFromKey(const QString &key);
QString tableKey(TableId id);
std::vector<TableId> allTableIds();
TablePalette buildTablePalette(TableId id, const Theme *omarchyTheme = nullptr);

} // namespace reti
