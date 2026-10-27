package by.shimakser.babykeeper.sound

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.data.babyKeeperDataStore
import kotlinx.coroutines.launch

class AmbientStopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_STOP_AMBIENT) return
        val pending = goAsync()
        soundScope.launch {
            try {
                BabyKeeperRepository(context.applicationContext.babyKeeperDataStore).setSound(null)
            } finally {
                pending.finish()
            }
        }
    }
}
