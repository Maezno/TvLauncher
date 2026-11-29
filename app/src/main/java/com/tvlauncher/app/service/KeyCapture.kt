package com.tvlauncher.app.service

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Puente en memoria entre el diálogo de mapeo y [TvKeyMappingService] (mismo proceso).
 *
 * Los botones especiales del control (Netflix, Prime Video, Apps…) los atiende el sistema antes
 * de que lleguen a la ventana, así que el diálogo no puede verlos. El servicio de accesibilidad
 * sí los recibe primero: mientras [listening] es true, entrega el próximo botón aquí y lo consume.
 */
object KeyCapture {
    @Volatile
    var listening: Boolean = false

    /** true mientras el servicio está conectado: el diálogo sabe si puede capturar botones del sistema. */
    @Volatile
    var serviceConnected: Boolean = false

    private val _captured = MutableSharedFlow<Int>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val captured: SharedFlow<Int> = _captured.asSharedFlow()

    internal fun offer(keyCode: Int) {
        _captured.tryEmit(keyCode)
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
