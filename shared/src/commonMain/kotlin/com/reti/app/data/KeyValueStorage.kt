package com.reti.app.data

/** Minimal platform key-value persistence bridge (SharedPreferences on Android, NSUserDefaults on iOS). */
interface KeyValueStorage {
    fun getString(key: String, default: String? = null): String?
    fun getBoolean(key: String, default: Boolean): Boolean
    fun getStringSet(key: String): Set<String>
    fun putString(key: String, value: String)
    fun putStringSet(key: String, value: Set<String>)
    fun remove(key: String)
    fun edit(block: KeyValueEditor.() -> Unit)
}

interface KeyValueEditor {
    fun putString(key: String, value: String)
    fun putBoolean(key: String, value: Boolean)
    fun putStringSet(key: String, value: Set<String>)
    fun remove(key: String)
}
