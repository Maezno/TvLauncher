package com.tvlauncher.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.roundToInt
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.tvlauncher.app.data.AppEntry

private val BaseColor = Color(0xFF0A0D14)
private val DefaultTint = Color(0xFF2B3654)

/**
 * Fondo ambiental compartido: el color de la app enfocada pintado en un bitmap chico.
 *
 * Rendimiento (GPU Mali-450 del Mi Box 4): dos degradados radiales a 1920x1080 en cada frame
 * saturaban la GPU. Se pintan en un bitmap de 160x90 (en CPU, solo cuando cambia el color)
 * y se dibujan escalados con filtrado bilineal: un único quad texturizado por frame.
 * La grilla reutiliza el mismo bitmap para fundir sus bordes ([fadingEdges]).
 */
@Stable
class Ambient internal constructor(internal val tint: State<Color>, internal val accent: State<Color>) {
    internal val bitmap = ImageBitmap(AMBIENT_W, AMBIENT_H)
    internal val canvasScope = CanvasDrawScope()
    /** Tamaño en pantalla del fondo (raíz); lo escribe [AmbientBackground] al dibujar. */
    internal var screenSize = Size.Zero
}

/**
 * El color se actualiza cuando el foco se queda quieto [AMBIENT_SETTLE_MS]: con pulsaciones
 * seguidas no se recalcula en cada una, justo cuando el scroll necesita la GPU. El foco se lee en
 * un snapshotFlow para que moverlo no recomponga a quien llama.
 */
@Composable
fun rememberAmbient(focused: State<AppEntry?>): Ambient {
    val loader = LocalIconLoader.current
    val target = remember { mutableStateOf(DefaultTint) }
    LaunchedEffect(focused, loader) {
        snapshotFlow { focused.value?.key }.collectLatest { key ->
            delay(AMBIENT_SETTLE_MS)
            target.value = key?.let { loader.peek(it)?.tint }?.let { Color(it) } ?: DefaultTint
        }
    }
    // La luz nunca se apaga: solo cambia de color, con un fundido largo. animateColorAsState
    // interpola en Oklab, así que entre dos colores no pasa por un tono apagado ni parpadea.
    val tint = animateColorAsState(target.value, tween(800, easing = FastOutSlowInEasing), label = "ambientTint")
    // La luz de abajo se anima por su cuenta hacia el análogo del color FINAL. Derivarla del color
    // intermedio de la animación hacía saltar el tono al cruzar grises (p. ej. HBO Max → Play Store):
    // en un gris el tono HSV es inestable y la luz parpadeaba entre colores.
    val accentTarget = remember(target.value) { analogous(target.value) }
    val accent = animateColorAsState(accentTarget, tween(800, easing = FastOutSlowInEasing), label = "ambientAccent")
    return remember { Ambient(tint, accent) }
}

@Composable
fun AmbientBackground(ambient: Ambient, modifier: Modifier = Modifier, plain: Boolean = false) {
    Box(
        modifier
            .fillMaxSize()
            .drawWithCache {
                // Leer tint aquí hace que el caché se reconstruya solo cuando cambia el color.
                // Con fondo liso no se lee: el color de la app enfocada no redibuja nada.
                val t = if (plain) Color.Transparent else ambient.tint.value
                val small = Size(AMBIENT_W.toFloat(), AMBIENT_H.toFloat())
                ambient.canvasScope.draw(this, layoutDirection, Canvas(ambient.bitmap), small) {
                    drawRect(BaseColor)
                    if (!plain) {
                        // Luz, no un color plano: núcleo más claro (hacia blanco), luego el color de
                        // la app, y una caída larga hasta desaparecer. Cuelga arriba a la derecha.
                        val core = lerp(t, Color.White, 0.35f)
                        drawRect(
                            Brush.radialGradient(
                                0f to core.copy(alpha = 0.50f),
                                0.25f to t.copy(alpha = 0.34f),
                                0.6f to t.copy(alpha = 0.12f),
                                1f to Color.Transparent,
                                center = Offset(small.width * 0.78f, -small.height * 0.15f),
                                radius = small.width * 1.05f,
                            ),
                        )
                        // Segunda luz, abajo a la izquierda: un tono análogo (vecino, más frío), más tenue.
                        val comp = ambient.accent.value
                        drawRect(
                            Brush.radialGradient(
                                0f to lerp(comp, Color.White, 0.2f).copy(alpha = 0.26f),
                                0.3f to comp.copy(alpha = 0.15f),
                                0.65f to comp.copy(alpha = 0.05f),
                                1f to Color.Transparent,
                                center = Offset(small.width * 0.04f, small.height * 1.12f),
                                radius = small.width * 0.78f,
                            ),
                        )
                    }
                }
                ambient.screenSize = size
                val dst = IntSize(size.width.toInt(), size.height.toInt())
                onDrawBehind {
                    drawImage(ambient.bitmap, dstSize = dst, filterQuality = FilterQuality.Low)
                }
            },
    )
}

/**
 * Funde las filas que entran o salen por arriba y abajo de la grilla, sin capa offscreen:
 * encima de cada borde se dibuja el mismo fondo ambiental en [FADE_STEPS] franjas con opacidad
 * decreciente. Una capa offscreen del tamaño de la grilla duplicaba el trabajo de la GPU
 * (de ~17 a ~34 ms por frame en el Mi Box 4). Cada borde solo se funde si hay más contenido
 * de ese lado: el inicio y el final de la lista quedan limpios.
 */
fun Modifier.fadingEdges(ambient: Ambient, grid: LazyGridState, fade: Dp): Modifier = composed {
    val origin = remember { FloatArray(2) }
    this
        .onGloballyPositioned { c ->
            val p = c.positionInRoot()
            origin[0] = p.x
            origin[1] = p.y
        }
        .drawWithContent {
            drawContent()
            ambient.tint.value // redibuja los bordes cuando cambia el color del fondo
            val screen = ambient.screenSize
            if (screen.width <= 0f) return@drawWithContent
            val sx = AMBIENT_W / screen.width
            val sy = AMBIENT_H / screen.height
            val fadePx = fade.toPx().coerceAtMost(size.height / 2f)
            val h = size.height.toInt()
            val fadeTop = grid.canScrollBackward
            val fadeBottom = grid.canScrollForward
            for (i in 0 until FADE_STEPS) {
                // Franjas en píxeles enteros y contiguas: sin huecos ni solapes (evita líneas).
                val y0 = (fadePx * i / FADE_STEPS).roundToInt()
                val y1 = (fadePx * (i + 1) / FADE_STEPS).roundToInt()
                if (y1 <= y0) continue
                // Opacidad 1 en el borde, 0 hacia adentro (curva suave).
                val a = 1f - (i + 0.5f) / FADE_STEPS
                val alpha = a * a * (3f - 2f * a)
                if (fadeTop) drawStrip(ambient, origin, sx, sy, top = y0, height = y1 - y0, alpha = alpha)
                if (fadeBottom) drawStrip(ambient, origin, sx, sy, top = h - y1, height = y1 - y0, alpha = alpha)
            }
        }
}

private fun DrawScope.drawStrip(
    ambient: Ambient,
    origin: FloatArray,
    sx: Float,
    sy: Float,
    top: Int,
    height: Int,
    alpha: Float,
) {
    val srcX = (origin[0] * sx).toInt().coerceIn(0, AMBIENT_W - 1)
    val srcY = ((origin[1] + top) * sy).toInt().coerceIn(0, AMBIENT_H - 1)
    val srcW = (size.width * sx).toInt().coerceIn(1, AMBIENT_W - srcX)
    val srcH = (height * sy).toInt().coerceIn(1, AMBIENT_H - srcY)
    drawImage(
        image = ambient.bitmap,
        srcOffset = IntOffset(srcX, srcY),
        srcSize = IntSize(srcW, srcH),
        dstOffset = IntOffset(0, top),
        dstSize = IntSize(size.width.toInt(), height),
        alpha = alpha,
        filterQuality = FilterQuality.Low,
    )
}

private const val AMBIENT_W = 160
private const val AMBIENT_H = 90
private const val FADE_STEPS = 24
private const val AMBIENT_SETTLE_MS = 180L

/**
 * Tono análogo: se corre hasta [ANALOG_SHIFT]° hacia el azul (lado frío de la rueda), con la
 * saturación y el brillo del original. Rojo → magenta, naranja → rojo, verde → turquesa.
 */
private fun analogous(c: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(c.toArgb(), hsv)
    var d = COOL_HUE - hsv[0]
    if (d > 180f) d -= 360f
    if (d < -180f) d += 360f
    hsv[0] = (hsv[0] + d.coerceIn(-ANALOG_SHIFT, ANALOG_SHIFT) + 360f) % 360f
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private const val COOL_HUE = 225f
private const val ANALOG_SHIFT = 35f

@Composable
fun FocusedInfo(focused: State<AppEntry?>, modifier: Modifier = Modifier) {
    val app = focused.value
    Column(modifier.fillMaxWidth().padding(start = 4.dp), verticalArrangement = Arrangement.Bottom) {
        if (app != null) {
            Text(app.label, style = MaterialTheme.typography.headlineLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
