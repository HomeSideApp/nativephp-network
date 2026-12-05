package com.nativephp.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.fragment.app.FragmentActivity
import com.nativephp.mobile.bridge.BridgeFunction
import com.nativephp.mobile.utils.NativeActionCoordinator
import org.json.JSONObject

/**
 * Estado de conectividad para `homeside/nativephp-network`.
 *
 * La forma de las clases la fija el toolkit: cada función del manifiesto es una
 * `BridgeFunction` con `execute(parameters)`, y recibe la `FragmentActivity`
 * porque el despacho de eventos la necesita (el mismo motivo por el que cámara
 * vive en un fragment).
 *
 * Se usa `registerDefaultNetworkCallback`: el sistema avisa los cambios sin
 * sondeo. Consultar cada N segundos gastaría batería y llegaría tarde, que es
 * justo lo que hace inútil un aviso de reconexión.
 */
object NetworkFunctions {
    private const val EVENT = "HomeSide\\Network\\Events\\NetworkStatusChanged"

    private var registered: ConnectivityManager.NetworkCallback? = null

    /** `Network.Status` → estado actual, sin escuchar. */
    class Status(private val activity: FragmentActivity) : BridgeFunction {
        override fun execute(parameters: Map<String, Any>): Map<String, Any> =
            readStatus(manager(activity))
    }

    /**
     * `Network.Listen` → arranca la escucha. Idempotente: llamarlo dos veces no
     * registra dos callbacks, que sería un evento por cada uno.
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
     * `online` exige `VALIDATED` además de `INTERNET`: con un portal cautivo el
     * dispositivo tiene red pero no alcanza nada, y decir "online" ahí haría
     * fallar los reintentos sin explicación.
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
