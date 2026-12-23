#include "tables.h"
#include "theme.h"

#include <algorithm>

namespace reti {

namespace {

QColor blend(const QColor &a, const QColor &b, qreal t) {
    t = std::clamp<qreal>(t, 0.0, 1.0);
    return QColor::fromRgbF(
        a.redF() * (1.0 - t) + b.redF() * t,
        a.greenF() * (1.0 - t) + b.greenF() * t,
        a.blueF() * (1.0 - t) + b.blueF() * t,
        a.alphaF() * (1.0 - t) + b.alphaF() * t);
}

QColor withAlpha(QColor c, int a) {
    c.setAlpha(std::clamp(a, 0, 255));
    return c;
}

TablePalette makeRonin() {
    TablePalette p;
    p.id = TableId::Ronin;
    p.key = "ronin";
    p.displayName = "Ronin";
    p.tagline = "Sunlit emerald courtyard & Imperial gilded chessmen";
    p.pieceStyleName = "Imperial Filigree";
    p.pickerSubtitle = "Teens · Duel";
    p.badgeText = "Martial arts & katana duels";
    p.isDark = false;
    p.hasFightAnimation = true;
    p.captureStyle = CaptureAnimStyle::RoninDuel;
    p.soundProfile = SoundProfile::Ronin;
    p.slideDurationMs = 170;

    p.bg = QColor("#F6F2E8");
    p.surface = QColor("#ECE5D6");
    p.surfaceElev = QColor("#FFFDF7");
    p.surfacePressed = QColor("#E0D7C5");
    p.hairline = QColor(0x23, 0x2B, 0x24, 0x24);
    p.accentHairline = QColor(0x2E, 0x6B, 0x4E, 0x6E);
    p.ink = QColor("#1F2621");
    p.inkSoft = QColor(0x24, 0x2C, 0x26, 0xD8);
    p.muted = QColor("#626E64");
    p.mutedDim = QColor(0x62, 0x6E, 0x64, 0x88);
    p.accent = QColor("#2E6B4E");
    p.accentBright = QColor("#1F543B");
    p.accentWash = QColor(0x2E, 0x6B, 0x4E, 0x22);
    p.onAccent = QColor("#FFFDF7");
    p.danger = QColor("#B9382C");
    p.dangerWash = QColor(0xB9, 0x38, 0x2C, 0x24);
    p.scrim = QColor(0x16, 0x1D, 0x18, 0x7A);

    p.lightSquare = QColor("#FAF6EB");
    p.darkSquare = QColor("#6B9B71");
    p.boardBorder = QColor("#4D7853");
    p.lastMoveLight = QColor(0xD4, 0xA5, 0x48, 0x4A);
    p.lastMoveDark = QColor(0xDF, 0xB5, 0x5B, 0x58);
    p.selectedSquare = QColor(0x2E, 0x6B, 0x4E, 0x5E);
    p.legalDot = QColor(0x1D, 0x3A, 0x2A, 0x78);
    p.captureRing = QColor(0xB9, 0x38, 0x2C, 0xCC);
    p.checkHalo = QColor(0xB9, 0x38, 0x2C, 0xDC);
    p.coordOnLight = QColor(0x4D, 0x75, 0x53, 0xAA);
    p.coordOnDark = QColor(0xFA, 0xF6, 0xEB, 0xCC);

    p.whiteFill = QColor("#FFFDF8");
    p.whiteShade = QColor("#DDE2E8");
    p.whiteStroke = QColor("#232B33");
    p.whiteDetail = QColor("#C59339");
    p.blackFill = QColor("#252B36");
    p.blackShade = QColor("#13171F");
    p.blackStroke = QColor("#141821");
    p.blackDetail = QColor("#DAA84B");
    return p;
}

TablePalette makeWashi() {
    TablePalette p;
    p.id = TableId::Washi;
    p.key = "washi";
    p.displayName = "Washi";
    p.tagline = "Warm paper, sumi ink & slow-motion Zen";
    p.pieceStyleName = "Zen · Slow-mo";
    p.pickerSubtitle = "Zen · Slow-mo";
    p.isDark = false;
    p.hasFightAnimation = false;
    p.captureStyle = CaptureAnimStyle::WashiZen;
    p.soundProfile = SoundProfile::Woodblock;
    p.slideDurationMs = 420;

    p.bg = QColor("#F4EFE6");
    p.surface = QColor("#EBE4D7");
    p.surfaceElev = QColor("#F9F6F0");
    p.surfacePressed = QColor("#E0D7C6");
    p.hairline = QColor(0x24, 0x21, 0x1E, 0x20);
    p.accentHairline = QColor(0xB3, 0x30, 0x2A, 0x66);
    p.ink = QColor("#24211E");
    p.inkSoft = QColor(0x24, 0x21, 0x1E, 0xD8);
    p.muted = QColor("#6E675E");
    p.mutedDim = QColor(0x6E, 0x67, 0x5E, 0x88);
    p.accent = QColor("#B3302A");
    p.accentBright = QColor("#962520");
    p.accentWash = QColor(0xB3, 0x30, 0x2A, 0x20);
    p.onAccent = QColor("#F9F6F0");
    p.danger = QColor("#B3302A");
    p.dangerWash = QColor(0xB3, 0x30, 0x2A, 0x22);
    p.scrim = QColor(0x16, 0x13, 0x10, 0x7A);

    p.lightSquare = QColor("#FAF6EE");
    p.darkSquare = QColor("#DDD4C3");
    p.boardBorder = QColor("#C5B9A3");
    p.lastMoveLight = QColor(0x9C, 0x76, 0x38, 0x32);
    p.lastMoveDark = QColor(0x9C, 0x76, 0x38, 0x3E);
    p.selectedSquare = QColor(0xB3, 0x30, 0x2A, 0x42);
    p.legalDot = QColor(0x24, 0x21, 0x1E, 0x66);
    p.captureRing = QColor(0xB3, 0x30, 0x2A, 0xA6);
    p.checkHalo = QColor(0xB3, 0x30, 0x2A, 0xCC);
    p.coordOnLight = QColor(0x6E, 0x67, 0x5E, 0x99);
    p.coordOnDark = QColor(0x4A, 0x44, 0x3C, 0xAA);

    p.whiteFill = QColor("#FFFDF8");
    p.whiteShade = QColor("#E7DDCA");
    p.whiteStroke = QColor("#2B2722");
    p.whiteDetail = QColor("#9C7638");
    p.blackFill = QColor("#221F1B");
    p.blackShade = QColor("#100E0C");
    p.blackStroke = QColor("#110F0D");
    p.blackDetail = QColor("#D8CBB6");
    return p;
}

TablePalette makeFable() {
    TablePalette p;
    p.id = TableId::Fable;
    p.key = "fable";
    p.displayName = "Fable";
    p.tagline = "Sunlit meadow & friendly wooden characters";
    p.pieceStyleName = "Storybook";
    p.pickerSubtitle = "Kids · Fight";
    p.badgeText = "Comic capture scuffle";
    p.isDark = false;
    p.hasFightAnimation = true;
    p.captureStyle = CaptureAnimStyle::FableScuffle;
    p.soundProfile = SoundProfile::Storybook;
    p.slideDurationMs = 195;

    p.bg = QColor("#FBF6EA");
    p.surface = QColor("#F2E8D2");
    p.surfaceElev = QColor("#FFFDF7");
    p.surfacePressed = QColor("#E7DAC0");
    p.hairline = QColor(0x3E, 0x32, 0x24, 0x22);
    p.accentHairline = QColor(0xD9, 0x7B, 0x38, 0x70);
    p.ink = QColor("#2E2822");
    p.inkSoft = QColor(0x2E, 0x28, 0x22, 0xD8);
    p.muted = QColor("#766959");
    p.mutedDim = QColor(0x76, 0x69, 0x59, 0x88);
    p.accent = QColor("#D97B38");
    p.accentBright = QColor("#C26624");
    p.accentWash = QColor(0xD9, 0x7B, 0x38, 0x26);
    p.onAccent = QColor("#FFFDF7");
    p.danger = QColor("#D94E48");
    p.dangerWash = QColor(0xD9, 0x4E, 0x48, 0x26);
    p.scrim = QColor(0x24, 0x1C, 0x14, 0x7A);

    p.lightSquare = QColor("#FFFAEE");
    p.darkSquare = QColor("#83B27A");
    p.boardBorder = QColor("#66915E");
    p.lastMoveLight = QColor(0xF3, 0xC9, 0x69, 0x55);
    p.lastMoveDark = QColor(0xF3, 0xC9, 0x69, 0x60);
    p.selectedSquare = QColor(0xE8, 0x96, 0x43, 0x66);
    p.legalDot = QColor(0x3C, 0x59, 0x36, 0x80);
    p.captureRing = QColor(0xD9, 0x4E, 0x48, 0xCC);
    p.checkHalo = QColor(0xD9, 0x4E, 0x48, 0xDD);
    p.coordOnLight = QColor(0x6A, 0x8F, 0x62, 0xAA);
    p.coordOnDark = QColor(0xFF, 0xF9, 0xEC, 0xCC);

    p.whiteFill = QColor("#FFFDF5");
    p.whiteShade = QColor("#F4DEAE");
    p.whiteStroke = QColor("#4A3826");
    p.whiteDetail = QColor("#E59B38");
    p.blackFill = QColor("#3E4B68");
    p.blackShade = QColor("#273046");
    p.blackStroke = QColor("#1D2333");
    p.blackDetail = QColor("#F4CA69");
    return p;
}

TablePalette makeModern() {
    TablePalette p;
    p.id = TableId::Modern;
    p.key = "modern";
    p.displayName = "Modern";
    p.tagline = "Obsidian, alabaster & champagne gold";
    p.pieceStyleName = "Architectural";
    p.pickerSubtitle = "Architectural";
    p.isDark = true;
    p.hasFightAnimation = false;
    p.captureStyle = CaptureAnimStyle::ModernArchitectural;
    p.soundProfile = SoundProfile::Slate;
    p.slideDurationMs = 220;

    p.bg = QColor("#08080A");
    p.surface = QColor("#0E0E13");
    p.surfaceElev = QColor("#16161D");
    p.surfacePressed = QColor("#202029");
    p.hairline = QColor(0xFF, 0xFF, 0xFF, 0x1A);
    p.accentHairline = QColor(0xC5, 0xA1, 0x64, 0x58);
    p.ink = QColor("#F4F1EA");
    p.inkSoft = QColor(0xFA, 0xF7, 0xF0, 0xCC);
    p.muted = QColor("#8C887F");
    p.mutedDim = QColor(0x8C, 0x88, 0x7F, 0x88);
    p.accent = QColor("#C5A164");
    p.accentBright = QColor("#DFC28C");
    p.accentWash = QColor(0xC5, 0xA1, 0x64, 0x22);
    p.onAccent = QColor("#08080A");
    p.danger = QColor("#D9534F");
    p.dangerWash = QColor(0xD9, 0x53, 0x4F, 0x26);
    p.scrim = QColor(0x00, 0x00, 0x00, 0xBB);

    p.lightSquare = QColor("#25252C");
    p.darkSquare = QColor("#121217");
    p.boardBorder = QColor("#2E2E36");
    p.lastMoveLight = QColor(0xC5, 0xA1, 0x64, 0x4A);
    p.lastMoveDark = QColor(0xC5, 0xA1, 0x64, 0x3D);
    p.selectedSquare = QColor(0xC5, 0xA1, 0x64, 0x5C);
    p.legalDot = QColor(0xDF, 0xC2, 0x8C, 0x88);
    p.captureRing = QColor(0xC5, 0xA1, 0x64, 0xBB);
    p.checkHalo = QColor(0xD9, 0x53, 0x4F, 0xCC);
    p.coordOnLight = QColor(0x8C, 0x88, 0x7F, 0x88);
    p.coordOnDark = QColor(0xA0, 0x9B, 0x90, 0x88);

    p.whiteFill = QColor("#F4F1EA");
    p.whiteShade = QColor("#D6CEBE");
    p.whiteStroke = QColor("#24221E");
    p.whiteDetail = QColor("#B38F50");
    p.blackFill = QColor("#18181F");
    p.blackShade = QColor("#0B0B10");
    p.blackStroke = QColor("#C5A164");
    p.blackDetail = QColor("#DFC28C");
    return p;
}

TablePalette makeWalnut() {
    TablePalette p;
    p.id = TableId::Walnut;
    p.key = "walnut";
    p.displayName = "Walnut";
    p.tagline = "Satin maple & roasted walnut · 1849 Collector Staunton";
    p.pieceStyleName = "Collector Staunton";
    p.pickerSubtitle = "1849 Staunton";
    p.isDark = true;
    p.hasFightAnimation = false;
    p.captureStyle = CaptureAnimStyle::WalnutHeirloom;
    p.soundProfile = SoundProfile::Hardwood;
    p.slideDurationMs = 280;

    p.bg = QColor("#1A1410");
    p.surface = QColor("#231B15");
    p.surfaceElev = QColor("#2C221B");
    p.surfacePressed = QColor("#382C23");
    p.hairline = QColor(0xF5, 0xE6, 0xD0, 0x22);
    p.accentHairline = QColor(0xD6, 0xA4, 0x67, 0x66);
    p.ink = QColor("#F6ECDD");
    p.inkSoft = QColor(0xEF, 0xE0, 0xCA, 0xD6);
    p.muted = QColor("#A99782");
    p.mutedDim = QColor(0xA9, 0x97, 0x82, 0x88);
    p.accent = QColor("#D6A467");
    p.accentBright = QColor("#E6BE8A");
    p.accentWash = QColor(0xD6, 0xA4, 0x67, 0x24);
    p.onAccent = QColor("#1A1410");
    p.danger = QColor("#D95A4E");
    p.dangerWash = QColor(0xD9, 0x5A, 0x4E, 0x28);
    p.scrim = QColor(0x0D, 0x09, 0x07, 0xBB);

    p.lightSquare = QColor("#EBD8B9");
    p.darkSquare = QColor("#9D6D46");
    p.boardBorder = QColor("#6B472B");
    p.lastMoveLight = QColor(0xC9, 0x9A, 0x4E, 0x52);
    p.lastMoveDark = QColor(0xD9, 0xAF, 0x62, 0x5C);
    p.selectedSquare = QColor(0xD6, 0xA4, 0x67, 0x62);
    p.legalDot = QColor(0x3B, 0x23, 0x14, 0x6E);
    p.captureRing = QColor(0x3B, 0x23, 0x14, 0xB8);
    p.checkHalo = QColor(0xD9, 0x4C, 0x3F, 0xD4);
    p.coordOnLight = QColor(0x7F, 0x54, 0x32, 0xAA);
    p.coordOnDark = QColor(0xF5, 0xE6, 0xCE, 0xCC);

    p.whiteFill = QColor("#FFF8EC");
    p.whiteShade = QColor("#E5CFA9");
    p.whiteStroke = QColor("#422917");
    p.whiteDetail = QColor("#C29660");
    p.blackFill = QColor("#3B2214");
    p.blackShade = QColor("#24130A");
    p.blackStroke = QColor("#1A0D06");
    p.blackDetail = QColor("#D8B07F");
    return p;
}

TablePalette makeOmarchy(const Theme *theme) {
    const QColor bg = theme ? theme->background() : QColor("#1A1B26");
    const QColor fg = theme ? theme->foreground() : QColor("#C0CAF5");
    const QColor acc = theme ? theme->accent() : QColor("#7AA2F7");
    const QColor onAcc = theme ? theme->accentForeground() : QColor("#1A1B26");
    const bool light = theme ? theme->light() : false;
    QColor red = QColor("#D9534F");
    if (theme) {
        const QVariantMap c = theme->colors();
        if (c.contains("red") && c.value("red").value<QColor>().isValid())
            red = c.value("red").value<QColor>();
    }

    TablePalette p;
    p.id = TableId::Omarchy;
    p.key = "omarchy";
    p.displayName = "Omarchy";
    p.tagline = "Follows your live desktop theme & accent";
    p.pieceStyleName = "Live Desktop";
    p.pickerSubtitle = "Live Desktop";
    p.badgeText = "Follows colors.toml live";
    p.isDark = !light;
    p.hasFightAnimation = false;
    p.captureStyle = CaptureAnimStyle::ModernArchitectural;
    p.soundProfile = SoundProfile::Slate;
    p.slideDurationMs = 210;

    p.bg = bg;
    p.surface = blend(bg, fg, light ? 0.05 : 0.055);
    p.surfaceElev = blend(bg, fg, light ? 0.025 : 0.095);
    p.surfacePressed = blend(bg, fg, light ? 0.10 : 0.15);
    p.hairline = withAlpha(fg, light ? 0x22 : 0x1E);
    p.accentHairline = withAlpha(acc, 0x66);
    p.ink = fg;
    p.inkSoft = withAlpha(fg, 0xD6);
    p.muted = blend(fg, bg, 0.42);
    p.mutedDim = withAlpha(p.muted, 0x88);
    p.accent = acc;
    p.accentBright = blend(acc, light ? QColor("#000000") : QColor("#FFFFFF"), 0.16);
    p.accentWash = withAlpha(acc, 0x24);
    p.onAccent = onAcc;
    p.danger = red;
    p.dangerWash = withAlpha(red, 0x26);
    p.scrim = withAlpha(light ? QColor("#101014") : QColor("#000000"), light ? 0x7A : 0xB8);

    if (light) {
        p.lightSquare = blend(bg, QColor("#FFFFFF"), 0.45);
        p.darkSquare = blend(bg, acc, 0.24);
        p.boardBorder = blend(bg, fg, 0.24);
    } else {
        p.lightSquare = blend(bg, fg, 0.16);
        p.darkSquare = blend(bg, QColor("#000000"), 0.28);
        p.boardBorder = blend(bg, fg, 0.22);
    }
    p.lastMoveLight = withAlpha(acc, 0x4A);
    p.lastMoveDark = withAlpha(acc, 0x3D);
    p.selectedSquare = withAlpha(acc, 0x5E);
    p.legalDot = withAlpha(acc, 0x8C);
    p.captureRing = withAlpha(acc, 0xBB);
    p.checkHalo = withAlpha(red, 0xCC);
    p.coordOnLight = withAlpha(p.muted, 0xAA);
    p.coordOnDark = withAlpha(light ? fg : p.muted, 0xAA);

    p.whiteFill = light ? QColor("#FFFDF9") : blend(fg, QColor("#FFFFFF"), 0.45);
    p.whiteShade = blend(p.whiteFill, QColor("#000000"), 0.14);
    p.whiteStroke = light ? blend(fg, QColor("#000000"), 0.25) : blend(bg, QColor("#000000"), 0.35);
    p.whiteDetail = acc;
    p.blackFill = light ? blend(fg, QColor("#000000"), 0.18) : blend(bg, QColor("#000000"), 0.22);
    p.blackShade = blend(p.blackFill, QColor("#000000"), 0.35);
    p.blackStroke = light ? QColor("#111114") : acc;
    p.blackDetail = light ? acc : p.accentBright;
    return p;
}

} // namespace

TableId tableIdFromKey(const QString &key) {
    if (key == "ronin" || key == "citadel") return TableId::Ronin;
    if (key == "washi")   return TableId::Washi;
    if (key == "fable")   return TableId::Fable;
    if (key == "modern")  return TableId::Modern;
    if (key == "walnut")  return TableId::Walnut;
    if (key == "omarchy") return TableId::Omarchy;
    return TableId::Ronin;
}

QString tableKey(TableId id) {
    switch (id) {
    case TableId::Ronin:   return "ronin";
    case TableId::Washi:   return "washi";
    case TableId::Fable:   return "fable";
    case TableId::Modern:  return "modern";
    case TableId::Walnut:  return "walnut";
    case TableId::Omarchy: return "omarchy";
    }
    return "ronin";
}

std::vector<TableId> allTableIds() {
    return {TableId::Ronin, TableId::Washi, TableId::Fable, TableId::Modern, TableId::Walnut, TableId::Omarchy};
}

TablePalette buildTablePalette(TableId id, const Theme *omarchyTheme) {
    switch (id) {
    case TableId::Ronin:   return makeRonin();
    case TableId::Washi:   return makeWashi();
    case TableId::Fable:   return makeFable();
    case TableId::Modern:  return makeModern();
    case TableId::Walnut:  return makeWalnut();
    case TableId::Omarchy: return makeOmarchy(omarchyTheme);
    }
    return makeRonin();
}

QVariantMap TablePalette::toVariantMap() const {
    return {
        {"key", key},
        {"displayName", displayName},
        {"tagline", tagline},
        {"pieceStyleName", pieceStyleName},
        {"pickerSubtitle", pickerSubtitle},
        {"badgeText", badgeText},
        {"isDark", isDark},
        {"hasFightAnimation", hasFightAnimation},
        {"bg", bg},
        {"surface", surface},
        {"surfaceElev", surfaceElev},
        {"surfacePressed", surfacePressed},
        {"hairline", hairline},
        {"accentHairline", accentHairline},
        {"ink", ink},
        {"inkSoft", inkSoft},
        {"muted", muted},
        {"mutedDim", mutedDim},
        {"accent", accent},
        {"accentBright", accentBright},
        {"accentWash", accentWash},
        {"onAccent", onAccent},
        {"danger", danger},
        {"dangerWash", dangerWash},
        {"scrim", scrim},
        {"lightSquare", lightSquare},
        {"darkSquare", darkSquare},
        {"boardBorder", boardBorder},
    };
}

} // namespace reti
