package com.fourinarow.game

import android.app.Application
import com.google.android.gms.games.PlayGamesSdk

/**
 * Initializes Google Play Games Services v2 on cold start per Google Play guidance.
 */
class FourInARowApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            PlayGamesSdk.initialize(this)
        } catch (_: Throwable) {
            // Gracefully continue offline if Play Services is unavailable (e.g., JVM unit tests)
        }
    }
}
