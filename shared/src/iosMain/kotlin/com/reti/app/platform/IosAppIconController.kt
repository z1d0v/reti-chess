package com.reti.app.platform

import com.reti.app.theme.AppIconController
import com.reti.app.theme.ChessSetId
import platform.Foundation.NSError
import platform.UIKit.UIApplication
import platform.UIKit.alternateIconName
import platform.UIKit.setAlternateIconName
import platform.UIKit.supportsAlternateIcons

/**
 * iOS alternate-icon switcher backed by `UIApplication.setAlternateIconName`.
 * Safe no-op when alternate icons are not bundled in `Info.plist`.
 */
class IosAppIconController : AppIconController {

    private val iconNameForSet: Map<ChessSetId, String?> = mapOf(
        ChessSetId.MODERN to "AppIconModern",
        ChessSetId.WASHI to "AppIconWashi",
        ChessSetId.WALNUT to "AppIconWalnut",
        ChessSetId.RONIN to null,
        ChessSetId.FABLE to "AppIconFable",
    )

    override fun syncLauncherIcon(setId: ChessSetId, matchTableIcon: Boolean) {
        val app = UIApplication.sharedApplication
        if (!app.supportsAlternateIcons) return
        val desired = if (matchTableIcon) iconNameForSet[setId] else null
        if (app.alternateIconName == desired) return
        app.setAlternateIconName(desired) { _: NSError? -> }
    }
}
