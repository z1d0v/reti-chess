#pragma once

#include <QElapsedTimer>
#include <QQuickPaintedItem>
#include <QString>
#include <QTimer>

// Full-window 60+ FPS kinetic end-of-game (Checkmate / Victory / Defeat / Draw)
// and Ascent Finale ceremony canvas (exact port of GameEndOverlay.kt & AscentCeremonyOverlay.kt).
class CeremonyOverlayItem : public QQuickPaintedItem {
    Q_OBJECT
    Q_PROPERTY(QString overlayKind READ overlayKind WRITE setOverlayKind NOTIFY changed) // "gameEnd" | "ascent"
    Q_PROPERTY(QString tableKey READ tableKey WRITE setTableKey NOTIFY changed)
    Q_PROPERTY(QString outcomeKind READ outcomeKind WRITE setOutcomeKind NOTIFY changed) // "victory"|"defeat"|"draw" | "new_record"|"milestone"|"early_fall"
    Q_PROPERTY(bool isCheckmate READ isCheckmate WRITE setIsCheckmate NOTIFY changed)
    Q_PROPERTY(bool winnerIsWhite READ winnerIsWhite WRITE setWinnerIsWhite NOTIFY changed)
    Q_PROPERTY(int nonce READ nonce WRITE setNonce NOTIFY changed)
    Q_PROPERTY(bool active READ active WRITE setActive NOTIFY changed)
    Q_PROPERTY(QObject *themeSource READ themeSource WRITE setThemeSource NOTIFY changed)
    Q_PROPERTY(qreal progress READ progress NOTIFY progressChanged)
    Q_PROPERTY(qreal envelope READ envelope NOTIFY progressChanged)
    Q_PROPERTY(qreal bannerAlpha READ bannerAlpha NOTIFY progressChanged)
    Q_PROPERTY(qreal bannerLift READ bannerLift NOTIFY progressChanged)

public:
    explicit CeremonyOverlayItem(QQuickItem *parent = nullptr);

    QString overlayKind() const { return overlayKind_; }
    void setOverlayKind(const QString &k);

    QString tableKey() const { return tableKey_; }
    void setTableKey(const QString &k);

    QString outcomeKind() const { return outcomeKind_; }
    void setOutcomeKind(const QString &k);

    bool isCheckmate() const { return isCheckmate_; }
    void setIsCheckmate(bool c);

    bool winnerIsWhite() const { return winnerIsWhite_; }
    void setWinnerIsWhite(bool w);

    int nonce() const { return nonce_; }
    void setNonce(int n);

    bool active() const { return active_; }
    void setActive(bool a);

    QObject *themeSource() const { return themeSource_; }
    void setThemeSource(QObject *t);

    qreal progress() const { return progress_; }
    qreal envelope() const;
    qreal bannerAlpha() const;
    qreal bannerLift() const;

    void paint(QPainter *painter) override;

signals:
    void changed();
    void progressChanged();
    void finished();

private:
    void restart();
    void tick();

    QString overlayKind_ = QStringLiteral("gameEnd");
    QString tableKey_ = QStringLiteral("ronin");
    QString outcomeKind_ = QStringLiteral("victory");
    bool isCheckmate_ = false;
    bool winnerIsWhite_ = true;
    int nonce_ = 0;
    bool active_ = false;
    QObject *themeSource_ = nullptr;

    qreal progress_ = 0.0;
    int durationMs_ = 2800;
    QElapsedTimer clock_;
    QTimer timer_;
};
