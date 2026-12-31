package com.chatc.app.core.common

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

interface ConnectivityMonitor {
    val isOnline: StateFlow<Boolean>
}

@Singleton
class NetworkMonitor @Inject constructor(
    @ApplicationContext context: Context
) : ConnectivityMonitor {

    private val cm = context.getSystemService(ConnectivityManager::class.java)
    private val _isOnline = MutableStateFlow(readOnline())
    override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    init {
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _isOnline.value = readOnline()
                }

                override fun onLost(network: Network) {
                    _isOnline.value = readOnline()
                }

                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    _isOnline.value = readOnline()
                }
            })
        }
    }

    private fun readOnline(): Boolean {
        return try {
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (t: Throwable) {
            true // fail open: treat unknown as online, real calls surface errors
        }
    }
}
