
package com.chatc.app.core.network

import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthInterceptor @Inject constructor() : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        val currentUser = FirebaseAuth.getInstance().currentUser

        // Allow requests without authentication.
        // Protected endpoints will be rejected by the backend.
        if (currentUser == null) {
            return chain.proceed(originalRequest)
        }

        val token = try {
            val result = Tasks.await(
                currentUser.getIdToken(false),
                10,
                TimeUnit.SECONDS
            )
            result.token
        } catch (exception: Exception) {
            throw IOException(
                "Unable to obtain Firebase authentication token.",
                exception
            )
        }

        if (token.isNullOrBlank()) {
            throw IOException("Firebase authentication token is empty.")
        }

        val authenticatedRequest = originalRequest.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()

        return chain.proceed(authenticatedRequest)
    }
}
