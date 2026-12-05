package com.nativephp.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.nativephp.mobile.utils.NativeActionCoordinator
import org.json.JSONObject

/**
 * Estado de conectividad para `homeside/nativephp-network`.
 *
 * Se usa `registerDefaultNetworkCallback`: el sistema avisa los cambios sin
 * sondeo. Consultar cada N segundos gastaría batería y llegaría tarde, que es
 * justo lo que hace inútil un aviso de reconexión.
 *
 * El despacho del evento va por `NativeActionCoordinator`, el mismo transporte
 * que usa `mobile-camera` (`CameraCoordinator.dispatchEvent`): el bridge ya
 * resuelve cómo entregarle un evento a la pantalla que escucha.
 */
object NetworkFunctions {
    private const val EVENT = "HomeSide\\Network\\Events\\NetworkStatusChanged"

    private var registered: ConnectivityManager.NetworkCallback? = null

    /** @return Map con online, type y metered. */
    fun Status(context: Context): Map<String, Any> =
        readStatus(manager(context))

    /**
     * Arranca la escucha. Idempotente: llamarlo dos veces no registra dos
     * callbacks, que sería un evento por cada uno.
     */
    fun Listen(context: Context): Map<String, Any> {
        val manager = manager(context)

        if (registered == null) {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = emit(context)
                override fun onLost(network: Network) = emit(context)
                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) =
                    emit(context)
            }

            registered = callback
            manager.registerDefaultNetworkCallback(callback)
        }

        return readStatus(manager)
    }

    /** Deja de escuchar; lo usa la app cuando ya no le interesa el estado. */
    fun Stop(context: Context) {
        registered?.let { manager(context).unregisterNetworkCallback(it) }
        registered = null
    }

    private fun emit(context: Context) {
        val status = readStatus(manager(context))
        val payload = JSONObject(status).toString()

        NativeActionCoordinator.dispatchEvent(context, EVENT, payload)
    }

    private fun manager(context: Context): ConnectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    /**
     * `online` exige `NET_CAPABILITY_INTERNET` y `VALIDATED`: con un portal
     * cautivo el dispositivo tiene red pero no puede hablar con nadie, y decir
     * "online" ahí reintenta en vano.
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
