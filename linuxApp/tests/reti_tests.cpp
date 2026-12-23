#include <QDir>
#include <QFile>
#include <QJsonDocument>
#include <QJsonObject>
#include <QLocalServer>
#include <QLocalSocket>
#include <QQmlApplicationEngine>
#include <QQmlContext>
#include <QQuickItem>
#include <QQuickStyle>
#include <QQuickWindow>
#include <QRegularExpression>
#include <QTemporaryDir>
#include <QtTest>

#include "ascent.h"
#include "backend.h"
#include "board_item.h"
#include "ceremony_overlay.h"
#include "chess.h"
#include "commentator.h"
#include "maia3.h"
#include "opening_book.h"
#include "piece_painter.h"
#include "puzzles.h"
#include "sound.h"
#include "tables.h"
#include "theme.h"
#include "translator.h"
#include "ui_canvas_items.h"

namespace {

bool write(const QString &path, const QByteArray &contents) {
    QFile file(path);
    return file.open(QIODevice::WriteOnly) && file.write(contents) == contents.size();
}

int lines(const QString &path) {
    QFile file(path);
    return file.open(QIODevice::ReadOnly) ? file.readAll().count('\n') : 0;
}

QQuickItem *item(QQuickItem *from, const QString &name) {
    for (auto *child : from->childItems()) {
        if (child->objectName() == name)
            return child;
        if (auto *found = item(child, name))
            return found;
    }
    return nullptr;
}

QString fakeHyprctl(const QString &directory) {
    const QString command = directory + "/hyprctl";
    write(command, "#!/bin/bash\necho >> '" + directory.toUtf8() + "/calls'\ncat '" + directory.toUtf8()
                       + "/response.json'\n");
    QFile::setPermissions(command, QFile::ReadOwner | QFile::WriteOwner | QFile::ExeOwner);
    return command;
}

QJsonObject readCatalog(const QString &path) {
    QFile file(path);
    return file.open(QIODevice::ReadOnly) ? QJsonDocument::fromJson(file.readAll()).object() : QJsonObject();
}

QStringList placeholders(const QString &text) {
    static const QRegularExpression placeholder("%L?(?:[1-9][0-9]?|n)");
    QStringList found;
    for (auto it = placeholder.globalMatch(text); it.hasNext();)
        found << it.next().captured();
    found.sort();
    return found;
}

QMap<QString, bool> translatables(const QString &folder, QStringList *problems) {
    QMap<QString, bool> found;
    for (const QFileInfo &info : QDir(folder).entryInfoList({"*.qml", "*.js", "*.cpp", "*.h"}, QDir::Files)) {
        QFile file(info.filePath());
        if (!file.open(QIODevice::ReadOnly))
            continue;
        const QString code = QString::fromUtf8(file.readAll());
        qsizetype i = 0;
        auto literal = [&](QString *text) {
            const QChar quote = code[i++];
            for (; i < code.size() && code[i] != quote; ++i) {
                if (code[i] == '\\' && i + 1 < code.size()) {
                    const QChar escaped = code[++i];
                    const int digits = escaped == 'u' ? 4 : escaped == 'x' ? 2 : 0;
                    bool hex = false;
                    const ushort unit = code.mid(i + 1, digits).toUShort(&hex, 16);
                    if (digits && hex) {
                        *text += QChar(unit);
                        i += digits;
                    } else {
                        *text += escaped == 'n' ? QChar('\n') : escaped == 't' ? QChar('\t') : escaped;
                    }
                } else {
                    *text += code[i];
                }
            }
            ++i;
        };
        auto skipSpace = [&] {
            while (i < code.size() && code[i].isSpace())
                ++i;
        };
        while (i < code.size()) {
            const QChar c = code[i];
            if (code.mid(i, 2) == "//") {
                i = code.indexOf('\n', i);
                if (i < 0)
                    break;
            } else if (code.mid(i, 2) == "/*") {
                i = code.indexOf("*/", i + 2);
                if (i < 0)
                    break;
                i += 2;
            } else if (c == '"' || c == '\'') {
                QString skipped;
                literal(&skipped);
            } else if (c.isLetter() || c == '_') {
                const qsizetype start = i;
                while (i < code.size() && (code[i].isLetterOrNumber() || code[i] == '_'))
                    ++i;
                const QString word = code.mid(start, i - start);
                skipSpace();
                if ((word != "qsTr" && word != "tr") || i >= code.size() || code[i] != '(')
                    continue;
                ++i;
                skipSpace();
                if (i >= code.size() || (code[i] != '"' && code[i] != '\'')) {
                    *problems << info.fileName() + ": not a literal: " + code.mid(start, 40);
                    continue;
                }
                QString text;
                do {
                    literal(&text);
                    skipSpace();
                } while (i < code.size() && code[i] == '"');
                int depth = 0, commas = 0;
                while (i < code.size()) {
                    const QChar d = code[i];
                    if (d == '"' || d == '\'') {
                        QString skipped;
                        literal(&skipped);
                        continue;
                    }
                    if (d == '(' || d == '[' || d == '{')
                        ++depth;
                    else if ((d == ')' || d == ']' || d == '}') && depth-- == 0)
                        break;
                    else if (d == ',' && depth == 0)
                        ++commas;
                    ++i;
                }
                found[text] = found.value(text) || commas >= 2;
            } else {
                ++i;
            }
        }
    }
    return found;
}

} // namespace

class RetiTests : public QObject {
    Q_OBJECT

private slots:
    void initTestCase() {
        QQuickStyle::setStyle("Material");
        qmlRegisterType<ChessBoardItem>("Reti", 1, 0, "ChessBoardItem");
        qmlRegisterType<PieceGlyphItem>("Reti", 1, 0, "PieceGlyphItem");
        qmlRegisterType<RetiIconItem>("Reti", 1, 0, "RetiIconItem");
        qmlRegisterType<RetiMarkItem>("Reti", 1, 0, "RetiMarkItem");
        qmlRegisterType<MiniBoardPreviewItem>("Reti", 1, 0, "MiniBoardPreviewItem");
        qmlRegisterType<CeremonyOverlayItem>("Reti", 1, 0, "CeremonyOverlayItem");
    }

    void chessRulesAndEngineWork() {
        using namespace reti;
        const BoardState start = BoardState::initial();
        const auto openingMoves = MoveGen::legalMoves(start);
        QCOMPARE(static_cast<int>(openingMoves.size()), 20);

        // Fool's mate detection.
        BoardState s = start;
        for (const char *uci : {"f2f3", "e7e5", "g2g4", "d8h4"}) {
            const auto parsed = MoveGen::parseUci(s, uci);
            QVERIFY2(parsed.has_value(), uci);
            s = MoveGen::applyMove(s, *parsed);
        }
        QCOMPARE(GameRules::evaluateOutcome(s), GameOutcome::BlackWinsCheckmate);

        // Native engine finds mate in 1.
        const auto m1 = BoardState::fromFen("6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1");
        QVERIFY(m1.has_value());
        NativeChessEngine engine;
        const auto best = engine.chooseMove(*m1, {}, m1->toFen(), Difficulty::Master);
        QVERIFY(best.has_value());
        QCOMPARE(best->uci(), std::string("d1d8"));

        // Opening book recognizes Reti Opening.
        const auto retiLine = OpeningBook::identify({"g1f3"}, BoardState::INITIAL_FEN);
        QVERIFY(retiLine.has_value());
        QVERIFY(retiLine->name.find("Réti") != std::string::npos);

        // Commentator explains 1921 Reti study opening move (Kg7!).
        const BoardState studyPos = BoardState::reti1921Study();
        const auto kg7 = MoveGen::parseUci(studyPos, "h8g7");
        QVERIFY(kg7.has_value());
        const BoardState after = MoveGen::applyMove(studyPos, *kg7);
        const std::string comment = MoveCommentator::commentOnMove(
            studyPos, *kg7, after, MoveGen::toSan(studyPos, *kg7), {"h8g7"},
            BoardState::RETI_1921_STUDY_FEN, GameOutcome::InProgress, "1921 Study");
        QVERIFY(!comment.empty());
    }

    void ascentAndPuzzlesWork() {
        using namespace reti;
        // Every puzzle in the catalog has legal solution UCIs.
        const auto &catalog = PuzzleCatalog::all();
        QCOMPARE(static_cast<int>(catalog.size()), 20);
        for (const auto &p : catalog) {
            const auto parsedState = BoardState::fromFen(p.fen);
            QVERIFY2(parsedState.has_value(), p.id.c_str());
            BoardState st = *parsedState;
            for (const auto &uci : p.solutionUcis) {
                const auto parsedMove = MoveGen::parseUci(st, uci);
                QVERIFY2(parsedMove.has_value(), (p.id + ":" + uci).c_str());
                st = MoveGen::applyMove(st, *parsedMove);
            }
            if (p.expectMate)
                QVERIFY2(isCheckmate(GameRules::evaluateOutcome(st)), p.id.c_str());
        }

        // Ascent ladder climb math & rank tiers.
        AscentRecord best;
        AscentRunState run = AscentEngine::createRun("test-run", 600, ClockPreset::Untimed);
        QCOMPARE(run.currentRungElo, 600);
        auto r1 = AscentEngine::recordRungOutcome(
            run, GameOutcome::WhiteWinsCheckmate, Side::White, 22, {8, 10, 14, 12}, best);
        run = r1.first;
        best = r1.second;
        QCOMPARE(run.wins(), 1);
        QVERIFY(run.currentRungElo > 600);
        QVERIFY(!run.isFinished);

        auto r2 = AscentEngine::recordRungOutcome(
            run, GameOutcome::DrawStalemate, Side::Black, 30, {22, 18, 25}, best);
        run = r2.first;
        best = r2.second;
        QCOMPARE(run.draws(), 1);
        QVERIFY(!run.isFinished);

        auto r3 = AscentEngine::recordRungOutcome(
            run, GameOutcome::BlackWinsCheckmate, Side::White, 26, {45, 80, 60}, best);
        run = r3.first;
        best = r3.second;
        QVERIFY(run.isFinished);
        QCOMPARE(best.totalRuns, 1);
        QVERIFY(best.bestRunElo > 0);
        QCOMPARE(ascentRankForElo(2150), AscentRank::Grandmaster);
    }

    void maia3CodecAndSoundSynthWork() {
        using namespace reti;
        const BoardState start = BoardState::initial();
        const auto tokens = Maia3Codec::tokenizeBoard(start);
        QCOMPARE(static_cast<int>(tokens.size()), 64 * 12);
        // White pawn on a2 (sq 8) sits at channel 0 -> index 8*12 + 0.
        QCOMPARE(tokens[8 * 12 + 0], 1.0f);
        // Policy index lookup for e2e4 must be valid.
        QVERIFY(Maia3Codec::moveToPolicyIndex(ChessMove{12, 28}, Side::White) >= 0);

        // Procedural audio synth produces non-empty PCM for every table.
        for (const TableId tid : allTableIds()) {
            const auto pal = buildTablePalette(tid);
            const auto tap = SoundEngine::synthMovePcm(pal.soundProfile);
            QVERIFY(tap.size() > 100);
            const auto duel = SoundEngine::synthCapturePcm(pal.soundProfile, PieceType::Queen);
            QVERIFY(duel.size() > 100);
        }
    }

    void sixTablesAndOmarchyLiveThemeWork() {
        const auto order = reti::allTableIds();
        QCOMPARE(static_cast<int>(order.size()), 6);
        QCOMPARE(order[0], reti::TableId::Ronin);
        QCOMPARE(order[1], reti::TableId::Washi);
        QCOMPARE(order[2], reti::TableId::Fable);
        QCOMPARE(order[3], reti::TableId::Modern);
        QCOMPARE(order[4], reti::TableId::Walnut);
        QCOMPARE(order[5], reti::TableId::Omarchy);

        QTemporaryDir dir;
        QVERIFY(QDir(dir.path()).mkpath("theme"));
        QVERIFY(write(dir.path() + "/theme/colors.toml",
                      "mode = \"light\"\naccent = \"#1e66f5\"\nbackground = \"#eff1f5\"\nforeground = \"#4c4f69\"\n"));
        Theme theme(dir.path());
        const auto pal = reti::buildTablePalette(reti::TableId::Omarchy, &theme);
        QVERIFY(!pal.isDark);
        QCOMPARE(pal.accent, QColor("#1e66f5"));
        QCOMPARE(pal.bg, QColor("#eff1f5"));
    }

    void backendGameplayHintSkipAndPersistenceWork() {
        QTemporaryDir dir;
        Theme theme(dir.path());
        const QString stateFile = dir.filePath("state.json");

        {
            Backend backend(&theme, stateFile);
            QCOMPARE(backend.activeTable(), QString("ronin"));
            backend.startNewGame("passAndPlay", "white", "casual", "untimed");
            backend.dragMoveAttempt(12, 28); // e2-e4
            QCOMPARE(backend.sanHistory().size(), 1);
            QCOMPARE(backend.sanHistory().first(), QString("e4"));
            QVERIFY(!backend.exportPgn().isEmpty());
            backend.selectTable("omarchy");
            QCOMPARE(backend.activeTable(), QString("omarchy"));
        }

        // Reload persisted state from disk.
        Backend reloaded(&theme, stateFile);
        QCOMPARE(reloaded.activeTable(), QString("omarchy"));
        QCOMPARE(reloaded.sanHistory().size(), 1);
        QCOMPARE(reloaded.inspectSnapshot().value("table").toString(), QString("omarchy"));
    }

    void algebraicMoveMatcherAndKeyboardControlsWork() {
        using namespace reti;
        // Exact SAN, case-insensitive SAN, UCI, and prefix candidates from initial board.
        const BoardState start = BoardState::initial();
        const auto mE4 = MoveGen::matchAlgebraic(start, "e4");
        QVERIFY(mE4.exact.has_value());
        QCOMPARE(mE4.exact->move.uci(), std::string("e2e4"));

        const auto mNf3 = MoveGen::matchAlgebraic(start, "nf3");
        QVERIFY(mNf3.exact.has_value());
        QCOMPARE(mNf3.exact->san, std::string("Nf3"));

        const auto mUci = MoveGen::matchAlgebraic(start, "g1f3");
        QVERIFY(mUci.exact.has_value());
        QCOMPARE(mUci.exact->san, std::string("Nf3"));

        const auto mPrefixN = MoveGen::matchAlgebraic(start, "N");
        QVERIFY(!mPrefixN.exact.has_value());
        QCOMPARE(static_cast<int>(mPrefixN.candidates.size()), 4);

        // Castling normalization (0-0 -> O-O).
        const auto castlePos = BoardState::fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1");
        QVERIFY(castlePos.has_value());
        const auto mOO = MoveGen::matchAlgebraic(*castlePos, "0-0");
        QVERIFY(mOO.exact.has_value());
        QVERIFY(mOO.exact->move.isCastleKingSide);

        // Promotion notation (e8=Q).
        const auto promoPos = BoardState::fromFen("7k/4P3/8/8/8/8/8/7K w - - 0 1");
        QVERIFY(promoPos.has_value());
        const auto mPromo = MoveGen::matchAlgebraic(*promoPos, "e8=Q");
        QVERIFY(mPromo.exact.has_value());
        QCOMPARE(mPromo.exact->move.promotion, PieceType::Queen);

        // Backend: Tab piece cycling, algebraic submit, and separated Coach Hint vs Commentary.
        QTemporaryDir dir;
        Theme theme(dir.path());
        Backend backend(&theme, dir.filePath("state.json"));
        backend.startNewGame("pass_and_play", "white", "casual", "untimed");

        QVERIFY(!backend.cursorVisible());
        backend.cycleBoardCursor(1);
        QVERIFY(backend.cursorVisible());
        const int firstSq = backend.cursorSquare();
        backend.cycleBoardCursor(1);
        QVERIFY(backend.cursorSquare() != firstSq);

        // Submit move via algebraic input.
        const auto prev = backend.previewAlgebraicInput("e4");
        QCOMPARE(prev.value("exact").toBool(), true);
        QCOMPARE(prev.value("topSan").toString(), QString("e4"));
        QVERIFY(backend.submitAlgebraicMove("e4"));
        QCOMPARE(backend.sanHistory().size(), 1);
        QCOMPARE(backend.sanHistory().first(), QString("e4"));

        // Separated Coach Hint preserves moveCommentText while populating coachHintCard.
        backend.startNewGame("vs_computer", "white", "casual", "untimed");
        backend.setCoachingHints(true);
        const QString commentBefore = backend.moveCommentText();
        backend.requestCoachingHint();
        QTRY_VERIFY_WITH_TIMEOUT(backend.hasCoachingHint(), 8000);
        QVERIFY(backend.coachHintVisible());
        QVERIFY(!backend.coachHintSan().isEmpty());
        QCOMPARE(backend.moveCommentText(), commentBefore);

        // Playing suggested move from Coach Hint card executes the move and hides the hint.
        backend.playCoachingHintMove();
        QCOMPARE(backend.sanHistory().size(), 1);
        QVERIFY(!backend.coachHintVisible());
    }

    void themeFallsBack() {
        QTemporaryDir dir;
        Theme theme(dir.path());
        QCOMPARE(theme.accent(), QColor("#FFD60A"));
        QCOMPARE(theme.accentForeground(), QColor("black"));
        QVERIFY(!theme.light());
        QCOMPARE(theme.radius(), 0);
    }

    void themeReadsThePalette() {
        QTemporaryDir dir;
        QVERIFY(QDir(dir.path()).mkpath("theme"));
        QVERIFY(write(dir.path() + "/theme/colors.toml", "mode = \"light\"\n"
                                                         "theme_type = \"dark\"\n"
                                                         "accent = \"#112233\"\n"
                                                         "bg = #fafafa # paper\n"
                                                         "foreground = '#202020'\n"
                                                         "color1 = \"#aa0000\"\n"));

        Theme theme(dir.path());
        QCOMPARE(theme.accent(), QColor("#112233"));
        QCOMPARE(theme.accentForeground(), QColor("white"));
        QCOMPARE(theme.background(), QColor("#fafafa"));
        QCOMPARE(theme.foreground(), QColor("#202020"));
        QCOMPARE(theme.colors().value("red").value<QColor>(), QColor("#aa0000"));
        QVERIFY(theme.light());
    }

    void themeAsksHyprlandAgainOnlyWhenItReloads() {
        QTemporaryDir dir, hypr;
        const QString command = fakeHyprctl(hypr.path());
        QVERIFY(write(hypr.filePath("response.json"), "{\"int\":4}"));
        QLocalServer events;
        QVERIFY(events.listen(hypr.filePath("events.sock")));

        Theme theme(dir.path(), nullptr, command, events.fullServerName());
        QTRY_VERIFY(events.hasPendingConnections());
        QLocalSocket *hyprland = events.nextPendingConnection();
        QTRY_COMPARE(lines(hypr.filePath("calls")), 2);
        QTRY_COMPARE(theme.radius(), 4);

        QVERIFY(write(hypr.filePath("response.json"), "{\"int\":10}"));
        QTest::qWait(300);
        QCOMPARE(lines(hypr.filePath("calls")), 2);
        hyprland->write("activewindow>>kitty,~\nconfigrel");
        hyprland->flush();
        QTest::qWait(100);
        QCOMPARE(lines(hypr.filePath("calls")), 2);
        hyprland->write("oaded>>\n");
        QTRY_COMPARE(theme.radius(), 10);
        QCOMPARE(lines(hypr.filePath("calls")), 3);
    }

    void themeReachesHyprlandOnceItListens() {
        QTemporaryDir dir, hypr;
        const QString command = fakeHyprctl(hypr.path());
        QVERIFY(write(hypr.filePath("response.json"), "{\"int\":4}"));
        Theme theme(dir.path(), nullptr, command, hypr.filePath("events.sock"));
        QTRY_COMPARE(theme.radius(), 4);

        QVERIFY(write(hypr.filePath("response.json"), "{\"int\":8}"));
        QLocalServer events;
        QVERIFY(events.listen(hypr.filePath("events.sock")));
        QTRY_VERIFY_WITH_TIMEOUT(events.hasPendingConnections(), 5000);
        QTRY_COMPARE(theme.radius(), 8);
    }

    void translatorFallsBackToEnglish() {
        QTemporaryDir dir;
        Translator translator(dir.path() + "/language", dir.path());
        QCOMPARE(translator.language(), QString("en"));
        QVERIFY(translator.translate("Main", "Save").isNull());
    }

    void translatorFollowsTheLanguageFile() {
        QTemporaryDir dir;
        QVERIFY(write(dir.path() + "/language", "pt-BR\n"));
        QVERIFY(write(dir.path() + "/pt.json", R"({"Save": "Guardar", "Open": "Abrir"})"));
        QVERIFY(write(dir.path() + "/pt-BR.json", R"({"Save": "Salvar"})"));

        Translator translator(dir.path() + "/language", dir.path());
        QCOMPARE(translator.language(), QString("pt-BR"));
        QCOMPARE(translator.translate("Main", "Save"), QString("Salvar"));
        QCOMPARE(translator.translate("Main", "Open"), QString("Abrir"));
        QVERIFY(translator.translate("Main", "Quit").isNull());
    }

    void translatorSeesAFirstPick() {
        QTemporaryDir dir;
        QVERIFY(write(dir.path() + "/da.json", R"({"Save": "Gem"})"));
        Translator translator(dir.path() + "/omarchy/language", dir.path());
        QVERIFY(QDir(dir.path()).mkpath("omarchy"));
        QVERIFY(write(dir.path() + "/omarchy/language", "da\n"));
        QTRY_COMPARE(translator.translate("Main", "Save"), QString("Gem"));
    }

    void translatorPicksPluralForms() {
        QTemporaryDir dir;
        QVERIFY(write(dir.path() + "/language", "ru\n"));
        QVERIFY(write(dir.path() + "/en.json", R"({"%n clips": {"one": "%n clip", "other": "%n clips"},
                                                   "%n files": {"one": "%n file", "other": "%n files"}})"));
        QVERIFY(write(dir.path() + "/ru.json", R"({"%n clips": {"one": "%n клип", "few": "%n клипа", "many": "%n клипов", "other": "%n клипа"}})"));

        Translator translator(dir.path() + "/language", dir.path());
        QCOMPARE(translator.translate("Main", "%n clips", nullptr, 21), QString("%n клип"));
        QCOMPARE(translator.translate("Main", "%n clips", nullptr, 22), QString("%n клипа"));
        QCOMPARE(translator.translate("Main", "%n clips", nullptr, 25), QString("%n клипов"));
        QCOMPARE(translator.translate("Main", "%n files", nullptr, 21), QString("%n files"));
    }

    void englishCatalogListsEveryString() {
        const QString sources = QFileInfo(QFINDTESTDATA("../src/Main.qml")).absolutePath();
        QStringList problems;
        const QMap<QString, bool> used = translatables(sources, &problems);
        const QJsonObject english = readCatalog(sources + "/i18n/en.json");
        for (auto it = used.begin(); it != used.end(); ++it) {
            const QJsonValue value = english.value(it.key());
            if (value.isUndefined())
                problems << "missing from en.json: " + it.key();
            else if (it.value() && (value.toObject().keys() != QStringList{"one", "other"}
                                    || value.toObject().value("other").toString() != it.key()))
                problems << "counted, so needs its one and other forms: " + it.key();
            else if (!it.value() && value.toString() != it.key())
                problems << "should be itself: " + it.key();
        }
        for (const QString &key : english.keys())
            if (!used.contains(key))
                problems << "in en.json but no source translates it: " + key;
        QVERIFY2(problems.isEmpty(), qPrintable(problems.join('\n')));
    }

    void catalogsMatchTheEnglishOne() {
        const QString folder = QFileInfo(QFINDTESTDATA("../src/i18n/en.json")).absolutePath();
        const QJsonObject english = readCatalog(folder + "/en.json");
        QStringList problems;
        for (const QFileInfo &file : QDir(folder).entryInfoList({"*.json"}, QDir::Files)) {
            const QString code = file.completeBaseName();
            const QJsonObject catalog = readCatalog(file.filePath());
            if (catalog.isEmpty())
                problems << code + ": not a JSON object, or empty";
            QSet<QString> categories{"other", Translator::pluralCategory(code, 1000000)};
            for (long long n = 0; n <= 1000; ++n)
                categories << Translator::pluralCategory(code, n);
            for (auto it = catalog.begin(); it != catalog.end(); ++it) {
                const QString where = code + ": " + it.key() + ": ";
                const QJsonValue source = english.value(it.key());
                if (source.isUndefined()) {
                    problems << where + "not in en.json";
                } else if (source.isString()) {
                    if (!it.value().isString() || it.value().toString().isEmpty())
                        problems << where + "needs a translation";
                    else if (placeholders(it.value().toString()) != placeholders(it.key()))
                        problems << where + "has other placeholders than the English";
                } else {
                    const QJsonObject forms = it.value().toObject();
                    const QStringList wanted = placeholders(source.toObject().value("other").toString());
                    for (const QString &category : categories)
                        if (forms.value(category).toString().isEmpty())
                            problems << where + "needs its " + category + " form";
                    for (auto form = forms.begin(); form != forms.end(); ++form) {
                        const QStringList has = placeholders(form.value().toString());
                        QStringList needed = wanted;
                        if (form.key() != "other")
                            needed.removeIf([&](const QString &p) { return p.endsWith('n') && !has.contains(p); });
                        if (has != needed)
                            problems << where + form.key() + " has other placeholders than the English";
                    }
                }
            }
        }
        QVERIFY2(problems.isEmpty(), qPrintable(problems.join('\n')));
    }

    void windowLoadsAndAnswersTheKeyboard() {
        QTemporaryDir dir;
        Translator translator(dir.path() + "/language");
        QCoreApplication::installTranslator(&translator);
        Theme theme(dir.path());
        Backend backend(&theme, dir.filePath("state.json"));

        QQmlApplicationEngine engine;
        QStringList warnings;
        connect(&engine, &QQmlEngine::warnings, this, [&](const QList<QQmlError> &errors) {
            for (const auto &error : errors)
                warnings << error.toString();
        });
        engine.rootContext()->setContextProperty("translator", &translator);
        engine.rootContext()->setContextProperty("theme", &theme);
        engine.rootContext()->setContextProperty("backend", &backend);
        engine.load(QUrl("qrc:/Main.qml"));
        QVERIFY(!engine.rootObjects().isEmpty());
        auto *window = qobject_cast<QQuickWindow *>(engine.rootObjects().first());
        QVERIFY(window);
        QVERIFY(QTest::qWaitForWindowExposed(window));
        window->requestActivate();
        QVERIFY(QTest::qWaitForWindowActive(window));

        // Board item is mounted.
        auto *board = item(window->contentItem(), "chessBoard");
        QVERIFY(board != nullptr);

        // Quick table switching keys 1..6.
        QTest::keyClick(window, Qt::Key_2);
        QCOMPARE(backend.activeTable(), QString("washi"));
        QTest::keyClick(window, Qt::Key_6);
        QCOMPARE(backend.activeTable(), QString("omarchy"));
        QTest::keyClick(window, Qt::Key_1);
        QCOMPARE(backend.activeTable(), QString("ronin"));

        // Zen toggle via 'Z'.
        QVERIFY(!backend.zenMode());
        QTest::keyClick(window, Qt::Key_Z);
        QVERIFY(backend.zenMode());
        QTest::keyClick(window, Qt::Key_Z);
        QVERIFY(!backend.zenMode());

        // Smart piece cycling via Tab.
        QVERIFY(!backend.cursorVisible());
        QTest::keyClick(window, Qt::Key_Tab);
        QVERIFY(backend.cursorVisible());
        QTest::keyClick(window, Qt::Key_Escape);
        QVERIFY(!backend.cursorVisible());

        // Command Palette via Ctrl+K.
        auto *cmdPalette = window->findChild<QObject *>("commandPaletteDialog");
        QVERIFY(cmdPalette != nullptr);
        QTest::keyClick(window, Qt::Key_K, Qt::ControlModifier);
        QTRY_VERIFY(cmdPalette->property("opened").toBool());
        QTest::keyClick(window, Qt::Key_Escape);
        QTRY_VERIFY(!cmdPalette->property("visible").toBool());

        // Algebraic Move Whisper Pill via '/'.
        auto *algPill = item(window->contentItem(), "algebraicMovePill");
        QVERIFY(algPill != nullptr);
        QTest::keyClick(window, '/');
        QTRY_VERIFY(algPill->isVisible());
        QTest::keyClick(window, Qt::Key_Escape);
        QTRY_VERIFY(!algPill->isVisible());

        // Separated Coach Hint card opens cleanly below Split Commentary without overwriting it.
        backend.setCoachingHints(true);
        backend.startNewGame("pass_and_play", "white", "casual", "untimed");
        auto *splitCard = item(window->contentItem(), "splitCommentaryCard");
        auto *postGame = item(window->contentItem(), "postGameLaunchers");
        QVERIFY(splitCard != nullptr);
        QVERIFY(postGame != nullptr);
        QVERIFY(splitCard->isVisible());
        QVERIFY(!postGame->isVisible());
        QCOMPARE(backend.showResignAction(), false);

        // Play White e4 and Black e5 to populate BOTH halves of the Split Commentary Card.
        QVERIFY(backend.submitAlgebraicMove("e4"));
        QCOMPARE(backend.showResignAction(), true);
        QVERIFY(backend.submitAlgebraicMove("e5"));
        // Flip back to White at bottom (pass_and_play flips turn-by-turn, turn is now White).
        QTRY_VERIFY_WITH_TIMEOUT(!backend.topCommentText().isEmpty() && !backend.bottomCommentText().isEmpty(), 5000);
        QVERIFY(backend.topCommentRecent());
        QVERIFY(!backend.bottomCommentRecent());

        // Switching to vs_computer with Coach Hint active shows both Split Commentary and Coach Hint.
        backend.startNewGame("vs_computer", "white", "casual", "untimed");
        QVERIFY(backend.submitAlgebraicMove("e4"));
        QTRY_VERIFY_WITH_TIMEOUT(backend.sanHistory().size() >= 2, 8000);
        QTRY_VERIFY_WITH_TIMEOUT(!backend.topCommentText().isEmpty() && !backend.bottomCommentText().isEmpty(), 5000);

        auto *coachCard = item(window->contentItem(), "coachHintCard");
        QVERIFY(coachCard != nullptr);
        QCOMPARE(backend.coachHintVisible(), false);
        QTest::keyClick(window, Qt::Key_H);
        QTRY_VERIFY_WITH_TIMEOUT(backend.hasCoachingHint(), 8000);
        QVERIFY(backend.coachHintVisible());
        QTRY_VERIFY(coachCard->height() > 50.0);
        if (const QString shot = qEnvironmentVariable("RETI_TEST_SPLIT_SHOT"); !shot.isEmpty()) {
            QTest::qWait(260);
            window->grabWindow().save(shot);
        }
        QTest::keyClick(window, Qt::Key_Escape);
        QVERIFY(!backend.coachHintVisible());

        // Resigning ends the game, hides Resign button, and reveals post-game mode launchers.
        backend.resignCurrentGame();
        backend.dismissGameEndOverlay();
        QCOMPARE(backend.showResignAction(), false);
        QTRY_VERIFY(postGame->isVisible());
        if (const QString shot = qEnvironmentVariable("RETI_TEST_GAMEOVER_SHOT"); !shot.isEmpty()) {
            QTest::qWait(200);
            window->grabWindow().save(shot);
        }

        // Shortcuts dialog via '?'.
        auto *help = window->findChild<QObject *>("help");
        QVERIFY(help != nullptr);
        QTest::keyClick(window, '?');
        QTRY_VERIFY(help->property("opened").toBool());
        QTest::keyClick(window, Qt::Key_Escape);
        QTRY_VERIFY(!help->property("visible").toBool());

        // Play Hub dialog via 'N' — must fit with ZERO scrolling at 1120x740!
        auto *playHub = window->findChild<QObject *>("playHubDialog");
        QVERIFY(playHub != nullptr);
        QTest::keyClick(window, Qt::Key_N);
        QTRY_VERIFY(playHub->property("opened").toBool());
        auto *hubFlick = playHub->findChild<QQuickItem *>("playHubFlickable");
        QVERIFY(hubFlick != nullptr);
        QTRY_VERIFY(hubFlick->height() > 100.0);
        const qreal hubContentH = hubFlick->property("contentHeight").toReal();
        QVERIFY2(hubContentH <= hubFlick->height() + 1.0,
                 qPrintable(QString("PlayHub overflows: contentHeight=%1 height=%2").arg(hubContentH).arg(hubFlick->height())));
        QTest::keyClick(window, Qt::Key_Escape);
        QTRY_VERIFY(!playHub->property("visible").toBool());

        // Ascent dialog via 'A'.
        auto *ascentDlg = window->findChild<QObject *>("ascentDialog");
        QVERIFY(ascentDlg != nullptr);
        QTest::keyClick(window, Qt::Key_A);
        QTRY_VERIFY(ascentDlg->property("opened").toBool());
        QTest::keyClick(window, Qt::Key_Escape);
        QTRY_VERIFY(!ascentDlg->property("visible").toBool());

        // Settings dialog via ','.
        auto *settings = window->findChild<QObject *>("settingsDialog");
        QVERIFY(settings != nullptr);
        QTest::keyClick(window, Qt::Key_Comma);
        QTRY_VERIFY(settings->property("opened").toBool());
        QTest::keyClick(window, Qt::Key_Escape);
        QTRY_VERIFY(!settings->property("visible").toBool());

        QVERIFY2(warnings.isEmpty(), qPrintable(warnings.join('\n')));
        QCoreApplication::removeTranslator(&translator);
    }
};

QTEST_MAIN(RetiTests)
#include "reti_tests.moc"
