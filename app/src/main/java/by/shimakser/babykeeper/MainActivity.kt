package by.shimakser.babykeeper

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import by.shimakser.babykeeper.alarm.ensureExactAlarmAccess
import by.shimakser.babykeeper.alarm.ensureFullScreenIntentAccess
import by.shimakser.babykeeper.navigation.BabyKeeperNavHost
import by.shimakser.babykeeper.ui.theme.BabyKeeperTheme
import by.shimakser.babykeeper.ui.theme.NightBackground

class MainActivity : AppCompatActivity() {
    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        ensureFullScreenIntentAccess()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestAlarmPermissions()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(NightBackground.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(NightBackground.toArgb()),
        )
        setContent {
            BabyKeeperTheme {
                BabyKeeperNavHost(
                    onCloseApp = { moveTaskToBack(true) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    private fun requestAlarmPermissions() {
        ensureExactAlarmAccess()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            ensureFullScreenIntentAccess()
        }
    }
}
