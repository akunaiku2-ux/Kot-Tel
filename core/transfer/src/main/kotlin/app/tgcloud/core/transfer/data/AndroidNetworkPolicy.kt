package app.tgcloud.core.transfer.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import app.tgcloud.core.transfer.api.NetworkPolicy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
public class AndroidNetworkPolicy
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : NetworkPolicy {
        override fun isConnected(): Boolean =
            capabilities()?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

        override fun isWifi(): Boolean = capabilities()?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

        override fun observe(): Flow<Boolean> =
            callbackFlow {
                val manager =
                    context.getSystemService(ConnectivityManager::class.java)
                        ?: run {
                            close(IllegalStateException("Connectivity service unavailable"))
                            return@callbackFlow
                        }
                val callback =
                    object : ConnectivityManager.NetworkCallback() {
                        override fun onAvailable(network: Network) {
                            trySend(isConnected())
                        }

                        override fun onLost(network: Network) {
                            trySend(isConnected())
                        }

                        override fun onCapabilitiesChanged(
                            network: Network,
                            caps: NetworkCapabilities,
                        ) {
                            trySend(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
                        }
                    }
                manager.registerDefaultNetworkCallback(callback)
                trySend(isConnected())
                awaitClose { manager.unregisterNetworkCallback(callback) }
            }

        private fun capabilities(): NetworkCapabilities? =
            context.getSystemService(ConnectivityManager::class.java)?.let { manager ->
                manager.getNetworkCapabilities(manager.activeNetwork)
            }
    }
