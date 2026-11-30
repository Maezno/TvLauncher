package com.tvlauncher.app.service

import android.content.Context
import java.io.File

/**
 * Copia de los mapeos de botones en un archivo de texto plano para el proceso del servicio.
 * DataStore no se puede abrir desde dos procesos, así que la app (único dueño del DataStore)
 * escribe este espejo y el servicio solo lo lee. Formato: una línea "código:acción" por mapeo.
 */
object MappingsFile {
    const val NAME = "key_mappings.txt"

    fun file(context: Context) = File(context.filesDir, NAME)

    /** Escritura atómica: archivo temporal + rename, así el lector nunca ve un archivo a medias. */
    fun write(context: Context, mappings: Map<Int, String>) {
        val target = file(context)
        val text = mappings.entries.joinToString("\n") { "${it.key}:${it.value}" }
        if (target.exists() && runCatching { target.readText() }.getOrNull() == text) return
        val tmp = File(context.filesDir, "$NAME.tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(target)) {
            target.delete()
            tmp.renameTo(target)
        }
    }

    fun read(context: Context): Map<Int, String> {
        val f = file(context)
        if (!f.exists()) return emptyMap()
        return runCatching {
            f.readLines().mapNotNull { line ->
                val parts = line.split(":", limit = 2)
                parts.getOrNull(0)?.toIntOrNull()?.let { code -> parts.getOrNull(1)?.let { code to it } }
            }.toMap()
        }.getOrDefault(emptyMap())
    }
}
