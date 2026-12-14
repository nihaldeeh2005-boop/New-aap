package com.example.i18n

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppLanguage(val code: String, val nativeLabel: String, val shortLabel: String) {
    HINDI("HI", "हिन्दी", "हिन्दी"),
    ENGLISH("EN", "English", "EN");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: HINDI
    }
}

private val Context.ceoPrefsDataStore by preferencesDataStore(name = "ai_digital_ceo_prefs")

class LanguagePreferences(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("app_language")

    // Hindi is the default language as requested
    val languageFlow: Flow<AppLanguage> = context.ceoPrefsDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[keyLanguage])
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.ceoPrefsDataStore.edit { prefs ->
            prefs[keyLanguage] = language.code
        }
    }
}

fun tr(lang: AppLanguage, hi: String, en: String): String =
    if (lang == AppLanguage.HINDI) hi else en
