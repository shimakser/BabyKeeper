package by.shimakser.babykeeper.alarm

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import by.shimakser.babykeeper.R
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.data.REMINDER_ANSWER_WINDOW_MS
import by.shimakser.babykeeper.data.ReminderKind
import by.shimakser.babykeeper.data.babyKeeperDataStore
import by.shimakser.babykeeper.ui.theme.BabyKeeperTheme
import by.shimakser.babykeeper.ui.theme.ConfirmGreen
import by.shimakser.babykeeper.ui.theme.NightOnBackground

private val SkipRed = Color(0xFFB33A3A)

class AlarmActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val repository = BabyKeeperRepository(applicationContext.babyKeeperDataStore)
        setContent {
            BabyKeeperTheme {
                AlarmContent(
                    repository = repository,
                    onFinished = { finish() },
                    onSkip = { answerReminderAsync(this@AlarmActivity, confirm = false) },
                    onConfirm = { answerReminderAsync(this@AlarmActivity, confirm = true) },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        FeedingAlarmRinger.activityVisible = true
    }

    override fun onStop() {
        FeedingAlarmRinger.activityVisible = false
        super.onStop()
    }
}

@Composable
private fun AlarmContent(
    repository: BabyKeeperRepository,
    onFinished: () -> Unit,
    onSkip: () -> Unit,
    onConfirm: () -> Unit,
) {
    val current by repository.state.collectAsStateWithLifecycle(initialValue = null)
    LaunchedEffect(current) {
        val state = current ?: return@LaunchedEffect
        val triggerAt = state.triggerAtEpochMillis
        val restarted = triggerAt == null || triggerAt > System.currentTimeMillis() + REMINDER_ANSWER_WINDOW_MS
        if (restarted) onFinished()
    }
    var shownKind by remember { mutableStateOf<ReminderKind?>(null) }
    val live = current
    val triggerAt = live?.triggerAtEpochMillis
    val capturedKind = live?.dueKind
    if (
        shownKind == null &&
        capturedKind != null &&
        triggerAt != null &&
        triggerAt <= System.currentTimeMillis() + REMINDER_ANSWER_WINDOW_MS
    ) {
        shownKind = capturedKind
    }
    AlarmScreen(
        kind = shownKind ?: live?.dueKind ?: ReminderKind.FEEDING,
        onSkip = onSkip,
        onConfirm = onConfirm,
    )
}

@Composable
private fun AlarmScreen(
    kind: ReminderKind,
    onSkip: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var answering by remember { mutableStateOf(false) }
    BackHandler { }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(reminderTitleRes(kind)),
            color = NightOnBackground,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.displaySmall,
        )
        Spacer(modifier = Modifier.height(32.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = {
                    if (answering) return@Button
                    answering = true
                    onSkip()
                },
                enabled = !answering,
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SkipRed,
                    contentColor = NightOnBackground,
                ),
            ) {
                Text(
                    text = stringResource(R.string.alarm_skip),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Button(
                onClick = {
                    if (answering) return@Button
                    answering = true
                    onConfirm()
                },
                enabled = !answering,
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ConfirmGreen,
                    contentColor = NightOnBackground,
                ),
            ) {
                Text(
                    text = stringResource(reminderConfirmRes(kind)),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E3B3A)
@Composable
private fun AlarmScreenPreview() {
    BabyKeeperTheme {
        AlarmScreen(
            kind = ReminderKind.FEEDING,
            onSkip = {},
            onConfirm = {},
        )
    }
}
