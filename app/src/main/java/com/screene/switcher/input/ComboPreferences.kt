package com.screene.switcher.input

import android.content.Context
import org.json.JSONArray

object ComboPreferences {

    private const val PREFS_NAME = "button_combos"
    private const val KEY_COMBOS = "combos"
    private const val KEY_ENABLED = "shortcuts_enabled"

    fun isShortcutsEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_ENABLED, true)
    }

    fun setShortcutsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun getCombos(context: Context): List<Set<Int>> {
        val raw = prefs(context).getString(KEY_COMBOS, null)
        if (raw.isNullOrBlank()) {
            return listOf(ThorButtons.defaultCombo)
        }
        return parseCombos(raw).ifEmpty { listOf(ThorButtons.defaultCombo) }
    }

    fun saveCombos(context: Context, combos: List<Set<Int>>) {
        val outer = JSONArray()
        combos.filter { it.size >= 2 }.forEach { combo ->
            val inner = JSONArray()
            combo.sorted().forEach { inner.put(it) }
            outer.put(inner)
        }
        prefs(context).edit().putString(KEY_COMBOS, outer.toString()).apply()
    }

    fun addCombo(context: Context, combo: Set<Int>) {
        if (combo.size < 2) return
        val existing = getCombos(context).toMutableList()
        val normalized = combo.toSet()
        if (existing.any { it == normalized }) return
        existing.add(normalized)
        saveCombos(context, existing)
    }

    fun removeComboAt(context: Context, index: Int) {
        val existing = getCombos(context).toMutableList()
        if (index !in existing.indices) return
        existing.removeAt(index)
        if (existing.isEmpty()) {
            existing.add(ThorButtons.defaultCombo)
        }
        saveCombos(context, existing)
    }

    private fun parseCombos(raw: String): List<Set<Int>> {
        return try {
            val outer = JSONArray(raw)
            buildList {
                for (i in 0 until outer.length()) {
                    val inner = outer.getJSONArray(i)
                    val combo = buildSet {
                        for (j in 0 until inner.length()) {
                            add(inner.getInt(j))
                        }
                    }
                    if (combo.size >= 2) add(combo)
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
