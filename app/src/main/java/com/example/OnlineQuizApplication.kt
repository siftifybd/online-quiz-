package com.example

import android.app.Application
import android.content.Context
import androidx.annotation.Keep
import com.example.core.notifications.OnlineQuizMessagingService

@Keep
class OnlineQuizApplication : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        // Runs before ContentProviders (FirebaseInitProvider) so FirebaseMessaging sees auto_init=false synchronously.
        OnlineQuizMessagingService.ensureAutoInitDisabledOnStartup(this)
    }
}
