package by.shimakser.babykeeper.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import by.shimakser.babykeeper.R
import by.shimakser.babykeeper.data.AlertStyle
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.locale.AppLanguage
import by.shimakser.babykeeper.locale.applyAppLanguage
import by.shimakser.babykeeper.locale.currentAppLanguage
import by.shimakser.babykeeper.ui.RoundIconButton
import by.shimakser.babykeeper.ui.theme.BabyKeeperTheme
import by.shimakser.babykeeper.ui.theme.BottleMint
import by.shimakser.babykeeper.ui.theme.BottleOnMint
import by.shimakser.babykeeper.ui.theme.NightBackground
import by.shimakser.babykeeper.ui.theme.NightControl
import by.shimakser.babykeeper.ui.theme.NightOnBackground
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Composable
fun SettingsRoute(
    repository: BabyKeeperRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val alertStyle by repository.state
        .map { state -> state.alertStyle }
        .collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    SettingsScreen(
        alertStyle = alertStyle,
        onAlertStyle = { style ->
            scope.launch { repository.setAlertStyle(style) }
        },
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
internal fun SettingsScreen(
    alertStyle: AlertStyle?,
    onAlertStyle: (AlertStyle) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = NightBackground,
        contentColor = NightOnBackground,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onBack,
                )
                Text(
                    text = stringResource(R.string.screen_settings),
                    modifier = Modifier.padding(start = 16.dp),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            Spacer(modifier = Modifier.height(28.dp))
            AlertSection(selected = alertStyle, onSelect = onAlertStyle)
            Spacer(modifier = Modifier.height(28.dp))
            LanguageSection()
        }
    }
}

@Composable
private fun AlertSection(
    selected: AlertStyle?,
    onSelect: (AlertStyle) -> Unit,
) {
    Text(
        text = stringResource(R.string.settings_alerts),
        style = MaterialTheme.typography.titleMedium,
        color = NightOnBackground.copy(alpha = 0.72f),
    )
    Spacer(modifier = Modifier.height(12.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(NightControl)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SettingsOption(
            label = stringResource(R.string.settings_alert_alarm),
            selected = selected == AlertStyle.ALARM,
            onClick = { onSelect(AlertStyle.ALARM) },
        )
        SettingsOption(
            label = stringResource(R.string.settings_alert_notification),
            selected = selected == AlertStyle.NOTIFICATION,
            onClick = { onSelect(AlertStyle.NOTIFICATION) },
        )
    }
}

@Composable
private fun LanguageSection() {
    val selected = currentAppLanguage()
    Text(
        text = stringResource(R.string.settings_language),
        style = MaterialTheme.typography.titleMedium,
        color = NightOnBackground.copy(alpha = 0.72f),
    )
    Spacer(modifier = Modifier.height(12.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(NightControl)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SettingsOption(
            label = stringResource(R.string.settings_language_system),
            selected = selected == AppLanguage.System,
            onClick = { applyAppLanguage(AppLanguage.System) },
        )
        SettingsOption(
            label = stringResource(R.string.settings_language_russian),
            selected = selected == AppLanguage.Russian,
            onClick = { applyAppLanguage(AppLanguage.Russian) },
        )
        SettingsOption(
            label = stringResource(R.string.settings_language_english),
            selected = selected == AppLanguage.English,
            onClick = { applyAppLanguage(AppLanguage.English) },
        )
    }
}

@Composable
private fun SettingsOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) BottleMint else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        color = if (selected) BottleOnMint else NightOnBackground,
        style = MaterialTheme.typography.titleMedium,
    )
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    BabyKeeperTheme {
        SettingsScreen(
            alertStyle = AlertStyle.ALARM,
            onAlertStyle = {},
            onBack = {},
        )
    }
}
