package io.github.dhans62.netra.data

import android.content.Context

class LabelStore(context: Context) {

    private val prefs = context.getSharedPreferences("labels", Context.MODE_PRIVATE)

    fun all(): Map<String, String> =
        prefs.all.mapNotNull { (k, v) -> (v as? String)?.let { k to it } }.toMap()

    /** Hapus label lama di semua kunci perangkat ini, lalu simpan di kunci utama. */
    fun set(keys: List<String>, label: String) {
        val edit = prefs.edit()
        keys.forEach { edit.remove(it) }
        if (label.isNotBlank()) edit.putString(keys.first(), label.trim())
        edit.apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}
