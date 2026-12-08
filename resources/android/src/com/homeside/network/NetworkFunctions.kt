package com.homeside.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.fragment.app.FragmentActivity
import com.nativephp.mobile.bridge.BridgeFunction
import com.nativephp.mobile.utils.NativeActionCoordinator
import org.json.JSONObject

/**
 * Connectivity state for `homeside/nativephp-network`.
 *
 * The shape of these classes is fixed by the toolkit: every function in the
 * manifest is a `BridgeFunction` with `execute(parameters)`, and it receives
 * the `FragmentActivity` because dispatching events needs it (the same reason
 * the camera plugin lives in a fragment).
 *
 * `registerDefaultNetworkCallback` is used: the system reports changes without
 * polling. Querying every N seconds would drain the battery and arrive late,
 * which is exactly what makes a reconnection notice useless.
 */
object NetworkFunctions {
    private const val EVENT = "HomeSide\\Network\\Events\\NetworkStatusChanged"

    private var registered: ConnectivityManager.NetworkCallback? = null

    /** `Network.Status` → current state, without listening. */
    class Status(private val activity: FragmentActivity) : BridgeFunction {
        override fun execute(parameters: Map<String, Any>): Map<String, Any> =
            readStatus(manager(activity))
    }

    /**
     * `Network.Listen` → starts listening. Idempotent: calling it twice does
     * not register two callbacks, which would mean one event per callback.
     */
    class Listen(private val activity: FragmentActivity) : BridgeFunction {
        override fun execute(parameters: Map<String, Any>): Map<String, Any> {
            val manager = manager(activity)

            if (registered == null) {
                val callback = object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) = emit(activity)
                    override fun onLost(network: Network) = emit(activity)
                    override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) =
                        emit(activity)
                }

                registered = callback
                manager.registerDefaultNetworkCallback(callback)
            }

            return readStatus(manager)
        }
    }

    private fun emit(activity: FragmentActivity) {
        val payload = JSONObject(readStatus(manager(activity))).toString()

        NativeActionCoordinator.dispatchEvent(activity, EVENT, payload)
    }

    private fun manager(context: Context): ConnectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    /**
     * `online` requires `VALIDATED` on top of `INTERNET`: behind a captive
     * portal the device has a network but cannot reach anything, and reporting
     * "online" there would make retries fail without explanation.
     */
    private fun readStatus(manager: ConnectivityManager): Map<String, Any> {
        val capabilities = manager.activeNetwork?.let { manager.getNetworkCapabilities(it) }

        val online = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val type = when {
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "wifi"
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "mobile"
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true -> "vpn"
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "ethernet"
            else -> "none"
        }
        val metered = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) != true

        return mapOf("online" to online, "type" to type, "metered" to metered)
    }
}
