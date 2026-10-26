package by.shimakser.babykeeper.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import by.shimakser.babykeeper.timer.formatIntervalLabel
import by.shimakser.babykeeper.timer.intervalLanguage
import by.shimakser.babykeeper.timer.sentenceCase
import kotlin.time.Duration

@Composable
internal fun intervalTitle(interval: Duration): String {
    val locales = LocalConfiguration.current.locales
    val languageCode = if (locales.isEmpty) "ru" else locales[0].language
    return sentenceCase(formatIntervalLabel(interval, intervalLanguage(languageCode)))
}
