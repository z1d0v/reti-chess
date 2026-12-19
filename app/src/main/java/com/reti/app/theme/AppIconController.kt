package com.reti.app.theme

/**
 * Pure-Kotlin launcher icon alias mapping shared across tests and platform controllers.
 * Android switches `<activity-alias>` components; iOS can map to `CFBundleAlternateIcons`.
 */
object AppIconAliases {

    val aliasForSet: Map<ChessSetId, String> = mapOf(
        ChessSetId.MODERN to "com.reti.app.LauncherModern",
        ChessSetId.WASHI to "com.reti.app.LauncherWashi",
        ChessSetId.WALNUT to "com.reti.app.LauncherWalnut",
        ChessSetId.RONIN to "com.reti.app.LauncherRonin",
        ChessSetId.FABLE to "com.reti.app.LauncherFable",
    )

    fun aliasName(setId: ChessSetId, matchTableIcon: Boolean): String =
        if (matchTableIcon) aliasForSet.getValue(setId) else aliasForSet.getValue(ChessSetId.MODERN)
}

/** Platform launcher-icon switcher matching the active chess table. */
interface AppIconController {
    fun syncLauncherIcon(setId: ChessSetId, matchTableIcon: Boolean)
}
