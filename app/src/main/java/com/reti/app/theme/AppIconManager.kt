package com.reti.app.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Switches Android's launcher icon via `<activity-alias>` to match the user's active table.
 * Called from `MainActivity.onStop()` so switching tables mid-game never flickers or restarts the board.
 */
object AppIconManager {

    private val aliasForSet: Map<ChessSetId, String> = mapOf(
        ChessSetId.MODERN to "com.reti.app.LauncherModern",
        ChessSetId.WASHI to "com.reti.app.LauncherWashi",
        ChessSetId.WALNUT to "com.reti.app.LauncherWalnut",
        ChessSetId.RONIN to "com.reti.app.LauncherRonin",
        ChessSetId.FABLE to "com.reti.app.LauncherFable",
    )

    fun aliasName(setId: ChessSetId, matchTableIcon: Boolean): String =
        if (matchTableIcon) aliasForSet.getValue(setId) else aliasForSet.getValue(ChessSetId.MODERN)

    fun syncLauncherIcon(context: Context, setId: ChessSetId, matchTableIcon: Boolean) {
        val pm = context.packageManager
        val pkg = context.packageName
        val desiredAlias = aliasName(setId, matchTableIcon)

        val desiredComp = ComponentName(pkg, desiredAlias)
        val alreadyDesired = isAliasEnabled(pm, desiredComp, isDefault = desiredAlias == aliasForSet.getValue(ChessSetId.MODERN))
        val othersDisabled = aliasForSet.values.all { alias ->
            if (alias == desiredAlias) {
                true
            } else {
                !isAliasEnabled(pm, ComponentName(pkg, alias), isDefault = alias == aliasForSet.getValue(ChessSetId.MODERN))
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
            for (alias in aliasForSet.values) {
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
