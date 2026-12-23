#pragma once

#include <QColor>
#include <QQuickPaintedItem>
#include <QString>

// Crisp 24x24 hairline geometric icon set (exact port of RetiIcons.kt).
class RetiIconItem : public QQuickPaintedItem {
    Q_OBJECT
    Q_PROPERTY(QString iconName READ iconName WRITE setIconName NOTIFY changed)
    Q_PROPERTY(QColor color READ color WRITE setColor NOTIFY changed)
    Q_PROPERTY(qreal strokeWidth READ strokeWidth WRITE setStrokeWidth NOTIFY changed)

public:
    explicit RetiIconItem(QQuickItem *parent = nullptr);

    QString iconName() const { return iconName_; }
    void setIconName(const QString &n);

    QColor color() const { return color_; }
    void setColor(const QColor &c);

    qreal strokeWidth() const { return strokeWidth_; }
    void setStrokeWidth(qreal w);

    void paint(QPainter *painter) override;

signals:
    void changed();

private:
    QString iconName_;
    QColor color_ = Qt::white;
    qreal strokeWidth_ = 1.85;
};

// Contrast-aware live Reti Knight mark (matches RetiMarkIcon in RetiSheetChrome.kt).
class RetiMarkItem : public QQuickPaintedItem {
    Q_OBJECT
    Q_PROPERTY(QString tableKey READ tableKey WRITE setTableKey NOTIFY changed)
    Q_PROPERTY(QObject *themeSource READ themeSource WRITE setThemeSource NOTIFY changed)

public:
    explicit RetiMarkItem(QQuickItem *parent = nullptr);

    QString tableKey() const { return tableKey_; }
    void setTableKey(const QString &k);

    QObject *themeSource() const { return themeSource_; }
    void setThemeSource(QObject *t);

    void paint(QPainter *painter) override;

signals:
    void changed();

private:
    QString tableKey_ = QStringLiteral("ronin");
    QObject *themeSource_ = nullptr;
};

// Live theme-rendered miniature boards, Play Hub vignettes, staircase backdrop,
// Yin-Yang random side emblem, and circular Ascent rank medal.
class MiniBoardPreviewItem : public QQuickPaintedItem {
    Q_OBJECT
    Q_PROPERTY(QString tableKey READ tableKey WRITE setTableKey NOTIFY changed)
    Q_PROPERTY(QString layoutKind READ layoutKind WRITE setLayoutKind NOTIFY changed)
    Q_PROPERTY(QString pieceType READ pieceType WRITE setPieceType NOTIFY changed)
    Q_PROPERTY(bool selected READ selected WRITE setSelected NOTIFY changed)
    Q_PROPERTY(QObject *themeSource READ themeSource WRITE setThemeSource NOTIFY changed)

public:
    explicit MiniBoardPreviewItem(QQuickItem *parent = nullptr);

    QString tableKey() const { return tableKey_; }
    void setTableKey(const QString &k);

    QString layoutKind() const { return layoutKind_; }
    void setLayoutKind(const QString &l);

    QString pieceType() const { return pieceType_; }
    void setPieceType(const QString &p);

    bool selected() const { return selected_; }
    void setSelected(bool s);

    QObject *themeSource() const { return themeSource_; }
    void setThemeSource(QObject *t);

    void paint(QPainter *painter) override;

signals:
    void changed();

private:
    QString tableKey_ = QStringLiteral("ronin");
    QString layoutKind_ = QStringLiteral("setPreview");
    QString pieceType_ = QStringLiteral("king");
    bool selected_ = false;
    QObject *themeSource_ = nullptr;
};
