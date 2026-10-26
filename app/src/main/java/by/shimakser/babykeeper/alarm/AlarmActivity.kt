package by.shimakser.babykeeper.alarm

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import by.shimakser.babykeeper.R
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.data.babyKeeperDataStore
import by.shimakser.babykeeper.ui.theme.BabyKeeperTheme
import by.shimakser.babykeeper.ui.theme.ConfirmGreen
import by.shimakser.babykeeper.ui.theme.NightOnBackground
import kotlinx.coroutines.launch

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
        lifecycleScope.launch {
            repository.state.collect { state ->
                val triggerAt = state.triggerAtEpochMillis
                val restarted = triggerAt == null || triggerAt > System.currentTimeMillis() + RESTARTED_INTERVAL_MS
                if (restarted) finish()
            }
        }
        setContent {
            BabyKeeperTheme {
                AlarmScreen(onConfirm = { acknowledgeFeedingAlarmAsync(this@AlarmActivity) })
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

    private companion object {
        const val RESTARTED_INTERVAL_MS = 5_000L
    }
}

@Composable
private fun AlarmScreen(
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirming by remember { mutableStateOf(false) }
    BackHandler { }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.alarm_title),
            color = NightOnBackground,
            style = MaterialTheme.typography.displaySmall,
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = {
                if (confirming) return@Button
                confirming = true
                onConfirm()
            },
            enabled = !confirming,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ConfirmGreen,
                contentColor = NightOnBackground,
            ),
        ) {
            Text(
                text = stringResource(R.string.alarm_confirm),
                style = MaterialTheme.typography.headlineSmall,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E3B3A)
@Composable
private fun AlarmScreenPreview() {
    BabyKeeperTheme {
        AlarmScreen(onConfirm = {})
    }
}
