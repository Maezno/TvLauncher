package com.tvlauncher.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.SystemClock
import androidx.core.content.ContextCompat

/**
 * Puente entre el diálogo de mapeo (proceso principal) y [TvKeyMappingService], que corre en su
 * propio proceso (":keys") para responder a cada tecla sin esperar al hilo que dibuja la home.
 *
 * Los botones especiales del control (Netflix, Prime Video, Apps…) los atiende el sistema antes
 * de que lleguen a la ventana, así que el diálogo no puede verlos; el servicio sí los recibe
 * primero. Mientras el diálogo escucha, el servicio entrega el próximo botón con un broadcast
 * interno (solo esta app puede enviarlos o recibirlos) y lo consume.
 */
object KeyCapture {
    private const val ACTION_LISTEN = "com.maez.aerolaunch.action.KEY_CAPTURE_LISTEN"
    private const val ACTION_CAPTURED = "com.maez.aerolaunch.action.KEY_CAPTURED"
    private const val EXTRA_ON = "on"
    private const val EXTRA_KEY = "key"

    /** Si el diálogo no renueva la escucha (p. ej. la app murió), el servicio deja de capturar. */
    const val LISTEN_TTL_MS = 30_000L
    const val LISTEN_RENEW_MS = 20_000L

    // ---- Lado del diálogo (proceso principal) ----

    fun setListening(context: Context, on: Boolean) {
        context.sendBroadcast(Intent(ACTION_LISTEN).setPackage(context.packageName).putExtra(EXTRA_ON, on))
    }

    /** Registra un receptor de botones capturados; devuelve la función para darlo de baja. */
    fun observeCaptured(context: Context, onKey: (Int) -> Unit): () -> Unit {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                val code = intent.getIntExtra(EXTRA_KEY, 0)
                if (code != 0) onKey(code)
            }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(ACTION_CAPTURED), ContextCompat.RECEIVER_NOT_EXPORTED)
        return { runCatching { context.unregisterReceiver(receiver) } }
    }

    // ---- Lado del servicio (proceso ":keys") ----

    @Volatile
    private var listeningUntil = 0L

    val listening: Boolean get() = SystemClock.uptimeMillis() < listeningUntil

    internal fun serviceReceiver(): BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            listeningUntil = if (intent.getBooleanExtra(EXTRA_ON, false)) SystemClock.uptimeMillis() + LISTEN_TTL_MS else 0L
        }
    }

    internal val listenFilter get() = IntentFilter(ACTION_LISTEN)

    internal fun stopListening() {
        listeningUntil = 0L
    }

    internal fun sendCaptured(context: Context, keyCode: Int) {
        context.sendBroadcast(Intent(ACTION_CAPTURED).setPackage(context.packageName).putExtra(EXTRA_KEY, keyCode))
    }

    /** Teclas que nunca se capturan: hacen falta para usar el propio diálogo. */
    fun isNavigationKey(keyCode: Int): Boolean = keyCode in NAVIGATION_KEYS

    private val NAVIGATION_KEYS = setOf(
        android.view.KeyEvent.KEYCODE_BACK,
        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
        android.view.KeyEvent.KEYCODE_ENTER,
        android.view.KeyEvent.KEYCODE_DPAD_UP,
        android.view.KeyEvent.KEYCODE_DPAD_DOWN,
        android.view.KeyEvent.KEYCODE_DPAD_LEFT,
        android.view.KeyEvent.KEYCODE_DPAD_RIGHT,
        android.view.KeyEvent.KEYCODE_HOME,
        android.view.KeyEvent.KEYCODE_POWER,
        android.view.KeyEvent.KEYCODE_WAKEUP,
        android.view.KeyEvent.KEYCODE_SLEEP,
    )
}
