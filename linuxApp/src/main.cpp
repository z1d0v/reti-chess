// Reti — offline chess with six bespoke tables, signature duels, Ascent Elo ladder & Maia-3 AI.

#include <QCoreApplication>
#include <QDir>
#include <QFile>
#include <QGuiApplication>
#include <QIcon>
#include <QJsonArray>
#include <QJsonDocument>
#include <QJsonObject>
#include <QKeySequence>
#include <QQmlApplicationEngine>
#include <QQmlContext>
#include <QQuickStyle>
#include <QQuickWindow>
#include <QTimer>
#include <QUrl>
#include <cstdio>
#include <cstring>

#include "backend.h"
#include "board_item.h"
#include "ceremony_overlay.h"
#include "chess.h"
#include "piece_painter.h"
#include "theme.h"
#include "translator.h"
#include "ui_canvas_items.h"

namespace {

constexpr const char *kAppVersion = "1.2.3";

void printHelp() {
    std::printf(
        "Reti %s — Offline chess for Omarchy Linux\n\n"
        "Usage:\n"
        "  reti [open]                  Launch the graphical board\n"
        "  reti inspect [--json]        Print saved game state (FEN, moves, Ascent record)\n"
        "  reti export                  Print the current game's PGN\n"
        "  reti legal [FEN] [--json]    List legal moves for a FEN (or starting position)\n"
        "  reti --version | -v          Print version\n"
        "  reti --help | -h             Show this help\n",
        kAppVersion);
}

bool isCliSubcommand(int argc, char *argv[]) {
    if (argc < 2)
        return false;
    const char *a = argv[1];
    return std::strcmp(a, "--help") == 0 || std::strcmp(a, "-h") == 0
        || std::strcmp(a, "--version") == 0 || std::strcmp(a, "-v") == 0
        || std::strcmp(a, "inspect") == 0 || std::strcmp(a, "export") == 0
        || std::strcmp(a, "legal") == 0;
}

int runCli(int argc, char *argv[]) {
    const QString cmd = QString::fromUtf8(argv[1]);
    if (cmd == "--help" || cmd == "-h") {
        printHelp();
        return 0;
    }
    if (cmd == "--version" || cmd == "-v") {
        std::printf("Reti %s\n", kAppVersion);
        return 0;
    }

    QCoreApplication app(argc, argv);
    app.setApplicationName("reti");
    app.setApplicationVersion(kAppVersion);

    bool wantJson = false;
    QStringList posArgs;
    for (int i = 2; i < argc; ++i) {
        const QString a = QString::fromUtf8(argv[i]);
        if (a == "--json")
            wantJson = true;
        else
            posArgs << a;
    }

    if (cmd == "legal") {
        const QString fen = posArgs.isEmpty() ? QString() : posArgs.join(' ');
        reti::BoardState state = reti::BoardState::initial();
        if (!fen.isEmpty()) {
            const auto parsed = reti::BoardState::fromFen(fen.toStdString());
            if (!parsed.has_value()) {
                std::fprintf(stderr, "Invalid FEN: %s\n", fen.toUtf8().constData());
                return 2;
            }
            state = *parsed;
        }
        const auto moves = reti::MoveGen::legalMoves(state);
        if (wantJson) {
            QJsonObject root;
            root["fen"] = QString::fromStdString(state.toFen());
            root["sideToMove"] = state.turn == reti::Side::White ? "white" : "black";
            root["count"] = static_cast<int>(moves.size());
            QJsonArray arr;
            for (const auto &m : moves) {
                QJsonObject mo;
                mo["uci"] = QString::fromStdString(m.uci());
                mo["san"] = QString::fromStdString(reti::MoveGen::toSan(state, m, &moves));
                arr.append(mo);
            }
            root["moves"] = arr;
            const QByteArray bytes = QJsonDocument(root).toJson(QJsonDocument::Indented);
            std::fwrite(bytes.constData(), 1, static_cast<size_t>(bytes.size()), stdout);
        } else {
            std::printf("FEN: %s\nLegal moves (%zu):\n", state.toFen().c_str(), moves.size());
            for (const auto &m : moves) {
                std::printf("  %-6s %s\n",
                            m.uci().c_str(),
                            reti::MoveGen::toSan(state, m, &moves).c_str());
            }
        }
        return 0;
    }

    Backend backend;
    if (cmd == "export") {
        const QByteArray pgn = backend.exportPgn().toUtf8();
        std::fwrite(pgn.constData(), 1, static_cast<size_t>(pgn.size()), stdout);
        std::putchar('\n');
        return 0;
    }

    if (cmd == "inspect") {
        const QJsonObject snap = QJsonObject::fromVariantMap(backend.inspectSnapshot());
        if (wantJson) {
            const QByteArray bytes = QJsonDocument(snap).toJson(QJsonDocument::Indented);
            std::fwrite(bytes.constData(), 1, static_cast<size_t>(bytes.size()), stdout);
        } else {
            std::printf("Reti %s\n", kAppVersion);
            std::printf("  Mode:       %s\n", snap.value("mode").toString().toUtf8().constData());
            std::printf("  Difficulty: %s\n", snap.value("difficulty").toString().toUtf8().constData());
            std::printf("  Table:      %s\n", snap.value("table").toString().toUtf8().constData());
            std::printf("  Turn:       %s\n", snap.value("turn").toString().toUtf8().constData());
            std::printf("  Moves:      %d\n", snap.value("moveCount").toInt());
            std::printf("  FEN:        %s\n", snap.value("fen").toString().toUtf8().constData());
        }
        return 0;
    }

    return 0;
}

} // namespace

int main(int argc, char *argv[]) {
    if (isCliSubcommand(argc, argv))
        return runCli(argc, argv);

    QGuiApplication app(argc, argv);
    app.setApplicationName("reti");
    app.setApplicationVersion(kAppVersion);

    // Matches the window to reti.desktop, so the compositor (Wayland app_id)
    // and the launcher pick up the installed icon.
    app.setDesktopFileName("reti");
    app.setWindowIcon(QIcon::fromTheme("reti", QIcon(":/reti.svg")));

    QQuickStyle::setStyle("Material");

    qmlRegisterType<ChessBoardItem>("Reti", 1, 0, "ChessBoardItem");
    qmlRegisterType<PieceGlyphItem>("Reti", 1, 0, "PieceGlyphItem");
    qmlRegisterType<RetiIconItem>("Reti", 1, 0, "RetiIconItem");
    qmlRegisterType<RetiMarkItem>("Reti", 1, 0, "RetiMarkItem");
    qmlRegisterType<MiniBoardPreviewItem>("Reti", 1, 0, "MiniBoardPreviewItem");
    qmlRegisterType<CeremonyOverlayItem>("Reti", 1, 0, "CeremonyOverlayItem");

    Translator translator;
    app.installTranslator(&translator);

    Theme theme;
    QString stateOverride;
    if (qEnvironmentVariableIsSet("OMARCHY_LOOK_SCREENSHOT")) {
        stateOverride = QDir::tempPath() + QString("/reti-look-%1.json").arg(QCoreApplication::applicationPid());
        QFile::remove(stateOverride);
    }
    Backend backend(&theme, stateOverride);

    QQmlApplicationEngine engine;
    QObject::connect(&translator, &Translator::changed, &engine, &QQmlEngine::retranslate);
    engine.rootContext()->setContextProperty("translator", &translator);
    engine.rootContext()->setContextProperty("theme", &theme);
    engine.rootContext()->setContextProperty("backend", &backend);
    engine.load(QUrl("qrc:/Main.qml"));
    if (engine.rootObjects().isEmpty())
        return 1;

    // `omarchy agent look app` runs the app offscreen with these set, to see
    // the window without a display: size it to OMARCHY_LOOK_SIZE when given,
    // press the keys in OMARCHY_LOOK_KEYS through the window's Shortcuts,
    // save it once it has settled, and quit.
    if (const QString shot = qEnvironmentVariable("OMARCHY_LOOK_SCREENSHOT"); !shot.isEmpty()) {
        const QStringList size = qEnvironmentVariable("OMARCHY_LOOK_SIZE").split('x');
        if (auto *window = qobject_cast<QQuickWindow *>(engine.rootObjects().constFirst()); window && size.size() == 2)
            window->resize(size[0].toInt(), size[1].toInt());
        const QStringList keys = qEnvironmentVariable("OMARCHY_LOOK_KEYS").split(' ', Qt::SkipEmptyParts);
        for (int i = 0; i < keys.size(); ++i) {
            QTimer::singleShot(800 + i * 300, &app, [&engine, key = QKeySequence(keys[i])] {
                for (QObject *shortcut : engine.rootObjects().constFirst()->findChildren<QObject *>()) {
                    if (qstrcmp(shortcut->metaObject()->className(), "QQuickShortcut") == 0
                        && shortcut->property("enabled").toBool()
                        && QKeySequence(shortcut->property("sequence").toString()) == key) {
                        QMetaObject::invokeMethod(shortcut, "activated");
                        break;
                    }
                }
            });
        }
        const int delay = qEnvironmentVariableIsSet("OMARCHY_LOOK_DELAY_MS") ? qEnvironmentVariableIntValue("OMARCHY_LOOK_DELAY_MS") : 1500;
        QTimer::singleShot(800 + keys.size() * 300 + delay, &app, [&engine, shot] {
            if (auto *window = qobject_cast<QQuickWindow *>(engine.rootObjects().constFirst()))
                window->grabWindow().save(shot);
            QCoreApplication::quit();
        });
    }

    return app.exec();
}
