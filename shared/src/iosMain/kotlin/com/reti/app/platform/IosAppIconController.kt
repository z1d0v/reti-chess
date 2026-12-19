package com.reti.app.platform

import com.reti.app.theme.AppIconController
import com.reti.app.theme.ChessSetId
import platform.UIKit.UIApplication

/**
 * iOS alternate-icon switcher backed by `UIApplication.setAlternateIconName`.
 * Safe no-op when alternate icons are not bundled in `Info.plist`.
 */
class IosAppIconController : AppIconController {

    private val iconNameForSet: Map<ChessSetId, String?> = mapOf(
        ChessSetId.MODERN to null,
        ChessSetId.WASHI to "AppIconWashi",
        ChessSetId.WALNUT to "AppIconWalnut",
        ChessSetId.RONIN to "AppIconRonin",
        ChessSetId.FABLE to "AppIconFable",
    )

    override fun syncLauncherIcon(setId: ChessSetId, matchTableIcon: Boolean) {
        val app = UIApplication.sharedApplication
        if (!app.supportsAlternateIcons) return
        val desired = if (matchTableIcon) iconNameForSet[setId] else null
        if (app.alternateIconName == desired) return
        app.setAlternateIconName(desired) { _ -> }
    }
}
