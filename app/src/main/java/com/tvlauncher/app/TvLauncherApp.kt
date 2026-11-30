package com.tvlauncher.app

import android.app.Application
import android.content.ComponentCallbacks2
import com.tvlauncher.app.data.AppRepository
import com.tvlauncher.app.data.IconLoader
import com.tvlauncher.app.data.LauncherStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.tvlauncher.app.service.MappingsFile

class TvLauncherApp : Application() {
    // Perezoso: el proceso ":keys" del servicio de accesibilidad también crea la Application, y
    // ahí no hace falta (ni conviene) cargar la lista de apps, iconos ni DataStore.
    private val containerDelegate = lazy { AppContainer(this) }
    val container: AppContainer by containerDelegate

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (containerDelegate.isInitialized()) {
            container.iconLoader.trimMemory(level)
        }
    }
}

/** Grafo de dependencias manual: sin Hilt/Dagger (arranque más rápido, APK más chico). */
class AppContainer(app: Application) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val store = LauncherStore(app)
    val repository = AppRepository(app, appScope)
    val iconLoader = IconLoader(app, app.packageManager, appScope)

    init {
        repository.start() // todo el trabajo va a hilos de fondo; onCreate no se bloquea
        appScope.launch { repository.changedPackages.collect { iconLoader.evict(it) } }
        // Espejo de los mapeos para el proceso del servicio (DataStore es de un solo proceso).
        appScope.launch(Dispatchers.IO) {
            store.snapshot.map { it.keyMappings }.distinctUntilChanged().collect {
                runCatching { MappingsFile.write(app, it) }
            }
        }
    }
}
