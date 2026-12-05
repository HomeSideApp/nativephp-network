package com.nativephp.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities

/**
 * Estado de conectividad para el plugin `homeside/nativephp-network`.
 *
 * Se usa `registerDefaultNetworkCallback`, que entrega los cambios del sistema
 * sin sondeo: la alternativa (consultar cada N segundos) gasta batería y llega
 * tarde.
 *
 * TODO(N3): el despacho del evento al runtime PHP se copia de
 * `vendor/nativephp/mobile-camera/resources/android/CameraCoordinator.kt`
 * (`NativeActionCoordinator`), que ya resuelve el transporte y el nombre de la
 * clase del evento. No se inventa acá.
 */
object NetworkFunctions {
    private var callback: ConnectivityManager.NetworkCallback? = null

    /** @return Map<String, Any> con online, type y metered */
    fun Status(context: Context): Map<String, Any> =
        readStatus(context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager)

    /** Arranca la escucha; idempotente. */
    fun Listen(context: Context): Map<String, Any> {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        if (callback == null) {
            val registered = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = emit(context, manager)
                override fun onLost(network: Network) = emit(context, manager)
                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) =
                    emit(context, manager)
            }

            callback = registered
            manager.registerDefaultNetworkCallback(registered)
        }

        return readStatus(manager)
    }

    private fun emit(context: Context, manager: ConnectivityManager) {
        // TODO(N3): despachar NetworkStatusChanged con readStatus(manager).
    }

    private fun readStatus(manager: ConnectivityManager): Map<String, Any> {
        val capabilities = manager.activeNetwork?.let { manager.getNetworkCapabilities(it) }

        val online = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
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
