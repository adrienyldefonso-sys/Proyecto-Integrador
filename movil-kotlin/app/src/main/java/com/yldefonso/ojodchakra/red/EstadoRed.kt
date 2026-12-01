package com.yldefonso.ojodchakra.red

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Indica si el celular tiene internet. Se actualiza en tiempo real con el sistema. */
object EstadoRed {
    private val _conectado = MutableStateFlow(true)
    val conectado: StateFlow<Boolean> = _conectado.asStateFlow()
    private var registrado = false

    fun iniciar(context: Context) {
        if (registrado) return
        registrado = true
        val cm = context.applicationContext
            .getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        _conectado.value = hayInternet(cm)
        val peticion = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        cm.registerNetworkCallback(peticion, object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { _conectado.value = true }
            override fun onLost(network: Network) { _conectado.value = hayInternet(cm) }
        })
    }

    private fun hayInternet(cm: ConnectivityManager): Boolean {
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
