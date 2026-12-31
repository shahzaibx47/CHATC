
package com.chatc.app.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Stores device-level session information.
 * Firebase Authentication manages the actual login session.
 */
@Singleton
class SessionStore @Inject constructor(
    @ApplicationContext context: Context
) {

    private val dataStore = PreferenceDataStoreFactory.create(
        produceFile = {
            context.preferencesDataStoreFile("chatc_session")
        }
    )

    private val fcmTokenKey = stringPreferencesKey("fcm_token")

    suspend fun saveFcmToken(token: String) {
        dataStore.edit { preferences ->
            preferences[fcmTokenKey] = token
        }
    }

    suspend fun readFcmToken(): String? {
        return dataStore.data.first()[fcmTokenKey]
    }

    suspend fun clearFcmToken() {
        dataStore.edit { preferences ->
            preferences.remove(fcmTokenKey)
        }
    }
}
