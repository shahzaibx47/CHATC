package com.chatc.app.core.common

import android.content.Context
import com.google.firebase.FirebaseApp

/**
 * Initialises Firebase (used solely for Firebase Auth).
 */
object FirebaseBootstrap {
    @Volatile
    var isConfigured: Boolean = false
        private set

    fun initialize(context: Context) {
        isConfigured = try {
            FirebaseApp.initializeApp(context) != null
        } catch (t: Throwable) {
            false
        }
    }
}
