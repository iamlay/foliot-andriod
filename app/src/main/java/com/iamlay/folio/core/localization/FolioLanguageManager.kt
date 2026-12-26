package com.iamlay.folio.core.localization

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

enum class AppLanguage(val rawValue: String) {
    SYSTEM("system"),
    ZH_HANS("zh-Hans"),
    EN("en");

    val displayName: String
        get() = when (this) {
            SYSTEM -> L10n.tr("跟随系统")
            ZH_HANS -> "简体中文"
            EN -> "English"
        }

    companion object {
        fun fromRaw(raw: String?): AppLanguage =
            entries.firstOrNull { it.rawValue == raw } ?: SYSTEM
    }
}

object FolioLanguageManager {
    private const val PREF_NAME = "folio_preferences"
    private const val STORAGE_KEY = "folio.appLanguage.v1"

    private var prefs: SharedPreferences? = null

    var selectedLanguage by mutableStateOf(AppLanguage.SYSTEM)
        private set

    fun init(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs = sp
        selectedLanguage = AppLanguage.fromRaw(sp.getString(STORAGE_KEY, AppLanguage.SYSTEM.rawValue))
    }

    fun updateLanguage(language: AppLanguage) {
        selectedLanguage = language
        prefs?.edit()?.putString(STORAGE_KEY, language.rawValue)?.apply()
    }

    val effectiveLocale: Locale
        get() = when (selectedLanguage) {
            AppLanguage.SYSTEM -> Locale.getDefault()
            AppLanguage.ZH_HANS -> Locale.SIMPLIFIED_CHINESE
            AppLanguage.EN -> Locale.US
        }
}

object L10n {
    val isEnglish: Boolean
        get() = when (FolioLanguageManager.selectedLanguage) {
            AppLanguage.EN -> true
            AppLanguage.ZH_HANS -> false
            AppLanguage.SYSTEM -> !Locale.getDefault().language.lowercase(Locale.ROOT).startsWith("zh")
        }

    fun tr(key: String): String {
        if (!isEnglish) return key
        return EnglishTranslations.map[key] ?: key
    }

    fun fmt(key: String, vararg args: Any?): String {
        val pattern = tr(key)
        val locale = if (isEnglish) Locale.US else Locale.SIMPLIFIED_CHINESE
        return try {
            String.format(locale, pattern, *args)
        } catch (_: Exception) {
            pattern
        }
    }
}
