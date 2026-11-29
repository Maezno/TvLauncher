package com.tvlauncher.app.ui

import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Entrada física de la tele (HDMI, componente, etc.). */
@Immutable
data class TvInput(val id: String, val label: String)

/**
 * Entradas físicas que expone el sistema. En TV box sin sintonizador la lista está vacía y la
 * sección no aparece. No requiere permisos; se lee una vez, fuera del hilo principal.
 */
@Composable
fun rememberTvInputs(): List<TvInput> {
    val context = LocalContext.current
    val inputs by produceState(emptyList<TvInput>(), context) {
        value = withContext(Dispatchers.Default) { loadInputs(context) }
    }
    return inputs
}

private fun loadInputs(context: Context): List<TvInput> = runCatching {
    val tim = context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager ?: return emptyList()
    tim.tvInputList
        .filter { it.isPassthroughInput && !it.isHidden(context) && it.parentId == null }
        .map { info -> TvInput(info.id, info.loadLabel(context)?.toString()?.takeIf { it.isNotBlank() } ?: info.id) }
}.getOrDefault(emptyList())

fun openTvInput(context: Context, input: TvInput): Boolean = runCatching {
    context.startActivity(Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(input.id)))
    true
}.getOrDefault(false)

private val InputShape = RoundedCornerShape(16.dp)

@Composable
fun TvInputCard(input: TvInput, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().aspectRatio(16f / 9f),
        shape = ClickableSurfaceDefaults.shape(InputShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = LauncherColors.Card,
            contentColor = Color.White,
            focusedContainerColor = LauncherColors.CardFocused,
            focusedContentColor = Color.White,
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = androidx.tv.material3.Border(
                androidx.compose.foundation.BorderStroke(3.dp, Color(0xF2FFFFFF)),
                shape = InputShape,
            ),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.10f),
    ) {
        Box(Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
            Text(
                text = input.label,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
