package com.tvlauncher.app.ui

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import com.tvlauncher.app.R
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

enum class NetKind { NONE, WIFI, ETHERNET, OTHER }

/** Estado de red reducido a lo que se muestra: solo cambia cuando cambia algo visible. */
@Immutable
data class NetStatus(val kind: NetKind, val level: Int, val internet: Boolean)

private val Disconnected = NetStatus(NetKind.NONE, 0, false)
private const val WIFI_LEVELS = 4

@SuppressLint("MissingPermission")
private fun statusOf(context: Context, caps: NetworkCapabilities?): NetStatus {
    if (caps == null) return Disconnected
    val internet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    return when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> {
            val rssi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                caps.signalStrength
            } else {
                @Suppress("DEPRECATION")
                (context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager)
                    ?.connectionInfo?.rssi ?: Int.MIN_VALUE
            }
            @Suppress("DEPRECATION")
            val level = if (rssi == Int.MIN_VALUE) WIFI_LEVELS - 1
            else WifiManager.calculateSignalLevel(rssi, WIFI_LEVELS + 1).coerceIn(1, WIFI_LEVELS)
            NetStatus(NetKind.WIFI, level, internet)
        }
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetStatus(NetKind.ETHERNET, WIFI_LEVELS, internet)
        else -> NetStatus(NetKind.OTHER, WIFI_LEVELS, internet)
    }
}

/**
 * Red por defecto vía callback del sistema (sin sondeo). Solo escucha mientras la app está
 * visible, y distinctUntilChanged evita recomponer por cambios de RSSI que no cambian de barra.
 */
@Composable
fun rememberNetStatus(): NetStatus {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val status by produceState(Disconnected, context, lifecycle) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return@produceState
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            callbackFlow {
                val cb = object : ConnectivityManager.NetworkCallback() {
                    override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                        trySend(statusOf(context, caps))
                    }
                    override fun onLost(network: Network) {
                        trySend(Disconnected)
                    }
                }
                trySend(statusOf(context, cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }))
                runCatching { cm.registerDefaultNetworkCallback(cb) }
                awaitClose { runCatching { cm.unregisterNetworkCallback(cb) } }
            }.distinctUntilChanged().collect { value = it }
        }
    }
    return status
}

/** Botón de red del encabezado: solo el icono de señal; abre los ajustes de wifi. */
@Composable
fun NetworkButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val net = rememberNetStatus()
    val label = stringResource(
        when {
            net.kind == NetKind.NONE -> R.string.net_disconnected
            !net.internet -> R.string.net_no_internet
            net.kind == NetKind.ETHERNET -> R.string.net_ethernet
            else -> R.string.net_wifi
        }
    )
    Surface(
        onClick = onClick,
        // Solo icono: el estado queda como descripción para lectores de pantalla.
        modifier = modifier.semantics { contentDescription = label },
        shape = ClickableSurfaceDefaults.shape(CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color(0x24FFFFFF),
            contentColor = Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
    ) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            SignalIcon(net, warn = net.kind == NetKind.NONE || !net.internet)
        }
    }
}

private val WarnColor = Color(0xFFFFB74D)

/** Abanico de wifi dibujado (sin dependencia de iconos): barras encendidas según el nivel. */
@Composable
private fun SignalIcon(net: NetStatus, warn: Boolean) {
    val content = androidx.tv.material3.LocalContentColor.current
    val lit = if (warn) WarnColor else content
    val dim = remember(content) { content.copy(alpha = 0.28f) }
    if (net.kind == NetKind.ETHERNET) {
        // Conector de cable (RJ45) visto de frente: cuerpo, pestaña y contactos.
        Canvas(Modifier.size(width = 22.dp, height = 18.dp)) {
            val s = size.height * 0.12f
            val w = size.width * 0.72f
            val h = size.height * 0.62f
            val left = (size.width - w) / 2f
            val top = size.height * 0.30f
            drawRoundRect(lit, Offset(left, top), Size(w, h), androidx.compose.ui.geometry.CornerRadius(s), style = Stroke(s))
            val tabW = w * 0.42f
            drawRect(lit, Offset((size.width - tabW) / 2f, top - size.height * 0.18f), Size(tabW, size.height * 0.18f + s / 2f))
            for (i in 0 until 4) {
                val x = left + w * (0.22f + 0.187f * i)
                drawLine(lit, Offset(x, top + h * 0.30f), Offset(x, top + h * 0.62f), s * 0.8f, StrokeCap.Round)
            }
        }
        return
    }
    Canvas(Modifier.size(width = 22.dp, height = 18.dp)) {
        val stroke = size.height * 0.13f
        val center = Offset(size.width / 2f, size.height - stroke * 0.6f)
        // Punto central = nivel 1; tres arcos = niveles 2..4.
        drawCircle(if (net.level >= 1 || net.kind != NetKind.NONE) lit else dim, stroke * 0.85f, center)
        for (i in 1..3) {
            val r = size.height * (0.30f + 0.24f * i) - stroke
            drawArc(
                color = if (net.kind != NetKind.NONE && net.level > i) lit else dim,
                startAngle = 225f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2, r * 2),
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
    }
}
