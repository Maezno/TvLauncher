package com.tvlauncher.app.service

import android.accessibilityservice.AccessibilityService
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Intent
import android.os.FileObserver
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.tvlauncher.app.MainActivity

/**
 * Servicio de accesibilidad para interceptar y remapear botones físicos del control remoto
 * (botón de Apps Xiaomi KEYCODE_ALL_APPS=284 / scancode 580, botones de acceso directo, etc.).
 *
 * Corre en su propio proceso (":keys"): el sistema retiene cada tecla hasta que el servicio
 * responde, y en el proceso de la home ese hilo también dibuja, así que las teclas esperaban a
 * que terminara cada frame (tirones al subir y bajar). Acá el hilo está libre y responde al instante.
 *
 * Solo recibe eventos de teclas: no lee contenido de pantalla ni eventos de accesibilidad,
 * no registra nada en logcat y no guarda las teclas pulsadas.
 */
class TvKeyMappingService : AccessibilityService() {

    // Copia en memoria de los mapeos (leída del espejo que escribe la app): onKeyEvent corre por
    // cada tecla del sistema, así que nunca toca disco.
    @Volatile
    private var keyMappings: Map<Int, String> = emptyMap()

    // Botones cuya pulsación se capturó y cuyo "soltar" todavía no llegó (solo hilo principal).
    private val swallowUp = HashSet<Int>()

    private var listenReceiver: BroadcastReceiver? = null
    private var mappingsObserver: FileObserver? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        keyMappings = MappingsFile.read(this)
        @Suppress("DEPRECATION")
        mappingsObserver = object : FileObserver(filesDir.path, MOVED_TO or CLOSE_WRITE) {
            override fun onEvent(event: Int, path: String?) {
                if (path == MappingsFile.NAME) keyMappings = MappingsFile.read(this@TvKeyMappingService)
            }
        }.also { it.startWatching() }
        listenReceiver = KeyCapture.serviceReceiver().also {
            ContextCompat.registerReceiver(this, it, KeyCapture.listenFilter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val keyCode = event.keyCode
        // Soltar de un botón capturado: algunos (Netflix) abren su app al soltarse, así que el
        // ACTION_UP también se consume aunque el diálogo ya haya dejado de escuchar.
        if (event.action == KeyEvent.ACTION_UP && swallowUp.remove(keyCode)) return true
        // Diálogo de mapeo esperando un botón: se entrega ese botón (también los que el sistema
        // atiende antes que las apps, como Netflix o Prime Video) y no llega a nadie más.
        if (KeyCapture.listening && !KeyCapture.isNavigationKey(keyCode)) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                swallowUp.add(keyCode)
                if (event.repeatCount == 0) {
                    KeyCapture.stopListening()
                    KeyCapture.sendCaptured(this, keyCode)
                }
            }
            return true
        }
        val isAppsKey = keyCode == KeyEvent.KEYCODE_ALL_APPS || event.scanCode == XIAOMI_APPS_SCANCODE
        val action = keyMappings[keyCode]
        if (!isAppsKey && action == null) return false

        // Consumimos también el ACTION_UP para que la app en primer plano no reciba media pulsación.
        if (event.action != KeyEvent.ACTION_DOWN) return true
        if (event.repeatCount > 0) return true

        val handled = when {
            isAppsKey || action == "HOME" || action == "APPS" -> launchHome()
            action != null && action.startsWith("APP:") -> launchPackage(action.removePrefix("APP:"))
            else -> false
        }
        return handled
    }

    private fun launchHome(): Boolean = start(
        Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        },
    )

    private fun launchPackage(packageName: String): Boolean {
        val intent = packageManager.getLeanbackLaunchIntentForPackage(packageName)
            ?: packageManager.getLaunchIntentForPackage(packageName)
            ?: return false // app desinstalada: dejamos pasar la tecla
        return start(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun start(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        KeyCapture.stopListening()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        mappingsObserver?.stopWatching()
        listenReceiver?.let { runCatching { unregisterReceiver(it) } }
        KeyCapture.stopListening()
        super.onDestroy()
    }

    private companion object {
        const val XIAOMI_APPS_SCANCODE = 580
    }
}
