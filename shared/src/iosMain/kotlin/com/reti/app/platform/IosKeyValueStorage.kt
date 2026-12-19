package com.reti.app.platform

import com.reti.app.data.KeyValueEditor
import com.reti.app.data.KeyValueStorage
import platform.Foundation.NSUserDefaults

/** iOS NSUserDefaults implementation of [KeyValueStorage]. */
class IosKeyValueStorage(
    private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
) : KeyValueStorage {

    override fun getString(key: String, default: String?): String? =
        defaults.stringForKey(key) ?: default

    override fun getBoolean(key: String, default: Boolean): Boolean =
        if (defaults.objectForKey(key) != null) defaults.boolForKey(key) else default

    override fun getStringSet(key: String): Set<String> =
        defaults.stringArrayForKey(key)
            ?.filterIsInstance<String>()
            ?.toSet()
            ?: emptySet()

    override fun putString(key: String, value: String) {
        defaults.setObject(value, forKey = key)
    }

    override fun putStringSet(key: String, value: Set<String>) {
        defaults.setObject(value.toList(), forKey = key)
    }

    override fun remove(key: String) {
        defaults.removeObjectForKey(key)
    }

    override fun edit(block: KeyValueEditor.() -> Unit) {
        object : KeyValueEditor {
            override fun putString(key: String, value: String) {
                defaults.setObject(value, forKey = key)
            }

            override fun putBoolean(key: String, value: Boolean) {
                defaults.setBool(value, forKey = key)
            }

            override fun putStringSet(key: String, value: Set<String>) {
                defaults.setObject(value.toList(), forKey = key)
            }

            override fun remove(key: String) {
                defaults.removeObjectForKey(key)
            }
        }.block()
    }
}
