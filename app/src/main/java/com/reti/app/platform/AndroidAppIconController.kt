package com.reti.app.platform

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.reti.app.theme.AppIconAliases
import com.reti.app.theme.AppIconController
import com.reti.app.theme.ChessSetId

/**
 * Switches Android's launcher icon via `<activity-alias>` to match the user's active table.
 * Invoked from `MainActivity.onStop()` so switching tables mid-game never flickers or restarts the board.
 */
class AndroidAppIconController(
    private val context: Context,
) : AppIconController {

    override fun syncLauncherIcon(setId: ChessSetId, matchTableIcon: Boolean) {
        val pm = context.packageManager
        val pkg = context.packageName
        val desiredAlias = AppIconAliases.aliasName(setId, matchTableIcon)
        val defaultAlias = AppIconAliases.aliasForSet.getValue(ChessSetId.MODERN)

        val desiredComp = ComponentName(pkg, desiredAlias)
        val alreadyDesired = isAliasEnabled(pm, desiredComp, isDefault = desiredAlias == defaultAlias)
        val othersDisabled = AppIconAliases.aliasForSet.values.all { alias ->
            if (alias == desiredAlias) {
                true
            } else {
                !isAliasEnabled(pm, ComponentName(pkg, alias), isDefault = alias == defaultAlias)
            }
        }
        if (alreadyDesired && othersDisabled) return

        // Enable target first so the launcher always sees at least one active entry point
        runCatching {
            pm.setComponentEnabledSetting(
                desiredComp,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
            for (alias in AppIconAliases.aliasForSet.values) {
                if (alias != desiredAlias) {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, alias),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP,
                    )
                }
            }
        }
    }

    private fun isAliasEnabled(pm: PackageManager, comp: ComponentName, isDefault: Boolean): Boolean =
        when (pm.getComponentEnabledSetting(comp)) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
            else -> isDefault
        }
}
