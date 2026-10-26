package by.shimakser.babykeeper.locale

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

enum class AppLanguage {
    System,
    Russian,
    English,
}

fun currentAppLanguage(): AppLanguage {
    val tags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
    return when {
        tags.startsWith("ru") -> AppLanguage.Russian
        tags.startsWith("en") -> AppLanguage.English
        else -> AppLanguage.System
    }
}

fun applyAppLanguage(language: AppLanguage) {
    if (currentAppLanguage() == language) return
    val locales = when (language) {
        AppLanguage.System -> LocaleListCompat.getEmptyLocaleList()
        AppLanguage.Russian -> LocaleListCompat.forLanguageTags("ru")
        AppLanguage.English -> LocaleListCompat.forLanguageTags("en")
    }
    AppCompatDelegate.setApplicationLocales(locales)
}

internal fun Context.withAppLanguage(): Context {
    val locales = AppCompatDelegate.getApplicationLocales()
    if (locales.isEmpty) return this
    val configuration = Configuration(resources.configuration)
    configuration.setLocales(LocaleList.forLanguageTags(locales.toLanguageTags()))
    return createConfigurationContext(configuration)
}
