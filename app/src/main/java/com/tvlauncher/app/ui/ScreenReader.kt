package com.tvlauncher.app.ui

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics

/**
 * true mientras hay un lector de pantalla (TalkBack) activo. Se actualiza en vivo.
 */
@Composable
fun rememberScreenReaderOn(): Boolean {
    val context = LocalContext.current
    val am = remember(context) { context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager }
    var on by remember { mutableStateOf(am?.isTouchExplorationEnabled == true) }
    DisposableEffect(am) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { on = it }
        am?.addTouchExplorationStateChangeListener(listener)
        onDispose { am?.removeTouchExplorationStateChangeListener(listener) }
    }
    return on
}

/**
 * Compose activa su soporte de accesibilidad con CUALQUIER servicio de accesibilidad encendido,
 * incluido el nuestro de mapeo de botones, que no lee la pantalla. Desde ahí, cada frame de scroll
 * recalcula y envía el árbol semántico de todas las tarjetas en el hilo principal (en el Mi Box:
 * de ~3% a ~15% de frames con tirones). Sin lector de pantalla, ese árbol no lo usa nadie, así que
 * se publica vacío. Con TalkBack activo la home expone todo normalmente.
 */
fun Modifier.semanticsOnlyForScreenReader(screenReaderOn: Boolean): Modifier =
    if (screenReaderOn) this else this.clearAndSetSemantics { }
