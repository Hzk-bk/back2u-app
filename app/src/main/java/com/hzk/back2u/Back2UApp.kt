package com.hzk.back2u

import android.app.Application
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Debug builds talk to the local Firebase Emulator Suite, release builds to the cloud project.
 * The switch is BuildConfig.USE_EMULATORS (see app/build.gradle.kts), not code.
 */
class Back2UApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.USE_EMULATORS) {
            // Must run before any other Firebase call.
            // 10.0.2.2 is the PC as seen from the Android emulator.
            FirebaseAuth.getInstance().useEmulator(BuildConfig.EMULATOR_HOST, 9099)
            FirebaseFirestore.getInstance().useEmulator(BuildConfig.EMULATOR_HOST, 8080)
        }
    }
}
