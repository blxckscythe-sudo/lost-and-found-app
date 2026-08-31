/**
 * Header: Exposes the device's current internet connectivity as a StateFlow<Boolean> abstraction plus its ConnectivityManager-backed implementation.
 * Registers a single process-lifetime NetworkCallback and recomputes online/offline state on every capability/availability change.
 * Consumed app-wide to show the offline banner and to decide whether writes should be queued locally instead of awaited.
 */

package com.example.lostandfound.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.lostandfound.LostAndFoundApplication
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

interface NetworkStatusRepository {
    /** Whether the device currently has a network with internet capability. */
    val isOnline: StateFlow<Boolean>
}

/** [ConnectivityManager]-backed [NetworkStatusRepository]. Registers a single callback for the
 *  process lifetime, mirroring [FirestoreItemRepository]'s always-on snapshot listener. */
class ConnectivityNetworkStatusRepository(context: Context) : NetworkStatusRepository {

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _isOnline = MutableStateFlow(currentlyOnline())
    override val isOnline: StateFlow<Boolean> = _isOnline

    init {
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivityManager.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _isOnline.value = currentlyOnline()
            }

            override fun onLost(network: Network) {
                _isOnline.value = currentlyOnline()
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                _isOnline.value = currentlyOnline()
            }
        })
    }

    private fun currentlyOnline(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}

object NetworkStatusRepositoryProvider {
    val repository: NetworkStatusRepository by lazy {
        ConnectivityNetworkStatusRepository(LostAndFoundApplication.instance)
    }
}
