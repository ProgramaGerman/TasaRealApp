package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.domain.NetworkStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

class NetworkMonitor(context: Context) {
  private val connectivityManager =
    context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

  fun currentStatus(): NetworkStatus {
    val active = connectivityManager.activeNetwork ?: return NetworkStatus()
    val caps = connectivityManager.getNetworkCapabilities(active) ?: return NetworkStatus()
    val online = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
      caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    return NetworkStatus(isOnline = online, isWifi = isWifi)
  }

  val status: Flow<NetworkStatus> = callbackFlow {
    trySend(currentStatus())

    val callback = object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        trySend(currentStatus())
      }

      override fun onLost(network: Network) {
        trySend(currentStatus())
      }

      override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
        trySend(currentStatus())
      }
    }

    val request = NetworkRequest.Builder()
      .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
      .build()

    runCatching { connectivityManager.registerNetworkCallback(request, callback) }

    awaitClose {
      runCatching { connectivityManager.unregisterNetworkCallback(callback) }
    }
  }.distinctUntilChanged()
}
