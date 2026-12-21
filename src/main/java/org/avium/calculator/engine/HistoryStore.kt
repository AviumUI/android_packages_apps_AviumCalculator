/*
 * Copyright (C) 2026 The AviumUI Project
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.calculator.engine

import android.content.Context

data class HistoryEntry(
    val id: Long,
    val expression: String,
    val result: String,
    val timestampMillis: Long,
)

enum class ThemePreference(val storageKey: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    fun next(): ThemePreference = when (this) {
        SYSTEM -> LIGHT
        LIGHT -> DARK
        DARK -> SYSTEM
    }

    companion object {
        fun fromKey(key: String?): ThemePreference =
            entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

/**
 * Lightweight SharedPreferences persistence for calculation history and calculator settings.
 * Uses unambiguous unit-separator record encoding with zero external serialization dependencies.
 */
class HistoryStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadHistory(): List<HistoryEntry> {
        val raw = prefs.getString(KEY_HISTORY, null).orEmpty()
        if (raw.isEmpty()) return emptyList()

        return raw.split(RECORD_SEP).mapNotNull { record ->
            val parts = record.split(FIELD_SEP)
            if (parts.size < 4) return@mapNotNull null
            val id = parts[0].toLongOrNull() ?: return@mapNotNull null
            val timestamp = parts[1].toLongOrNull() ?: return@mapNotNull null
            val expr = unescape(parts[2])
            val res = unescape(parts[3])
            if (expr.isBlank() || res.isBlank()) return@mapNotNull null
            HistoryEntry(
                id = id,
                expression = expr,
                result = res,
                timestampMillis = timestamp,
            )
        }
    }

    fun saveHistory(entries: List<HistoryEntry>) {
        if (entries.isEmpty()) {
            clearHistory()
            return
        }
        val trimmed = entries.take(MAX_HISTORY_ITEMS)
        val encoded = trimmed.joinToString(RECORD_SEP) { entry ->
            listOf(
                entry.id.toString(),
                entry.timestampMillis.toString(),
                escape(entry.expression),
                escape(entry.result),
            ).joinToString(FIELD_SEP)
        }
        prefs.edit().putString(KEY_HISTORY, encoded).apply()
    }

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    fun loadAngleMode(): AngleMode =
        AngleMode.fromKey(prefs.getString(KEY_ANGLE_MODE, AngleMode.DEG.storageKey))

    fun saveAngleMode(mode: AngleMode) {
        prefs.edit().putString(KEY_ANGLE_MODE, mode.storageKey).apply()
    }

    fun loadThemePreference(): ThemePreference =
        ThemePreference.fromKey(prefs.getString(KEY_THEME_MODE, null))

    fun saveThemePreference(theme: ThemePreference) {
        prefs.edit().putString(KEY_THEME_MODE, theme.storageKey).apply()
    }

    fun loadMemoryValue(): String? =
        prefs.getString(KEY_MEMORY_VALUE, null)?.takeIf { it.isNotBlank() }

    fun saveMemoryValue(value: String?) {
        if (value.isNullOrBlank()) {
            prefs.edit().remove(KEY_MEMORY_VALUE).apply()
        } else {
            prefs.edit().putString(KEY_MEMORY_VALUE, value).apply()
        }
    }

    fun loadLastAnswer(): String =
        prefs.getString(KEY_LAST_ANSWER, null).orEmpty()

    fun saveLastAnswer(answer: String) {
        if (answer.isBlank()) {
            prefs.edit().remove(KEY_LAST_ANSWER).apply()
        } else {
            prefs.edit().putString(KEY_LAST_ANSWER, answer).apply()
        }
    }

    private fun escape(text: String): String =
        text.replace("%", "%25")
            .replace(FIELD_SEP, "%1F")
            .replace(RECORD_SEP, "%1E")

    private fun unescape(text: String): String =
        text.replace("%1E", RECORD_SEP)
            .replace("%1F", FIELD_SEP)
            .replace("%25", "%")

    companion object {
        private const val PREFS_NAME = "avium_calculator_store"
        private const val KEY_HISTORY = "history_v1"
        private const val KEY_ANGLE_MODE = "angle_mode"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_MEMORY_VALUE = "memory_value"
        private const val KEY_LAST_ANSWER = "last_answer"
        internal const val MAX_HISTORY_ITEMS = 100
        private const val RECORD_SEP = "\u001E"
        private const val FIELD_SEP = "\u001F"
    }
}
