package by.shimakser.babykeeper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import by.shimakser.babykeeper.navigation.BabyKeeperNavHost
import by.shimakser.babykeeper.ui.theme.BabyKeeperTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BabyKeeperTheme {
                BabyKeeperNavHost(
                    onCloseApp = { moveTaskToBack(true) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
