package com.reti.app.theme

/**
 * Pure-Kotlin launcher icon alias mapping shared across tests and platform controllers.
 * Android switches `<activity-alias>` components; iOS can map to `CFBundleAlternateIcons`.
 */
object AppIconAliases {

    val defaultSet: ChessSetId = ChessSetId.RONIN

    val aliasForSet: Map<ChessSetId, String> = mapOf(
        ChessSetId.MODERN to "com.reti.app.LauncherModern",
        ChessSetId.WASHI to "com.reti.app.LauncherWashi",
        ChessSetId.WALNUT to "com.reti.app.LauncherWalnut",
        ChessSetId.RONIN to "com.reti.app.LauncherRonin",
        ChessSetId.FABLE to "com.reti.app.LauncherFable",
    )

    val defaultAlias: String
        get() = aliasForSet.getValue(defaultSet)

    fun aliasName(setId: ChessSetId, matchTableIcon: Boolean): String =
        if (matchTableIcon) aliasForSet.getValue(setId) else defaultAlias
}

/** Platform launcher-icon switcher matching the active chess table. */
interface AppIconController {
    fun syncLauncherIcon(setId: ChessSetId, matchTableIcon: Boolean)
}
