package com.tvlauncher.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.KeyEvent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import android.widget.Toast
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.tvlauncher.app.R
import com.tvlauncher.app.data.AppEntry
import com.tvlauncher.app.data.SortMode
import com.tvlauncher.app.data.UiPref
import com.tvlauncher.app.data.UiPrefs
import com.tvlauncher.app.data.TipJar
import com.tvlauncher.app.service.KeyCapture

@Composable
private fun PanelDialog(onDismiss: () -> Unit, width: Int, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(LauncherColors.Scrim),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .width(width.dp)
                    .background(LauncherColors.Panel, RoundedCornerShape(16.dp))
                    .padding(24.dp),
            ) { content() }
        }
    }
}

@Composable
private fun RequestFocusOnce(requester: FocusRequester) {
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { requester.requestFocus() }
    }
}

@Composable
fun AppMenuDialog(
    app: AppEntry,
    isPinned: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onStartMove: () -> Unit,
    onHide: () -> Unit,
    onInfo: () -> Unit,
) {
    val first = remember { FocusRequester() }
    PanelDialog(onDismiss, width = 440) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 16.dp, bottom = 8.dp),
            )
            PanelRow(stringResource(R.string.menu_open), onOpen, Modifier.focusRequester(first), icon = R.drawable.bi_play_fill)
            PanelRow(
                stringResource(if (isPinned) R.string.menu_unpin else R.string.menu_pin),
                onTogglePin,
                icon = if (isPinned) R.drawable.bi_star_fill else R.drawable.bi_star,
            )
            if (isPinned) {
                PanelRow(stringResource(R.string.menu_move), onStartMove, icon = R.drawable.bi_arrow_left_right)
            }
            PanelRow(stringResource(R.string.menu_hide), onHide, icon = R.drawable.bi_eye_slash)
            PanelRow(stringResource(R.string.menu_app_info), onInfo, icon = R.drawable.bi_info_circle)
        }
    }
    RequestFocusOnce(first)
}

@Composable
fun SettingsDialog(
    sortMode: SortMode,
    hiddenApps: List<AppEntry>,
    isDefaultLauncher: Boolean,
    onDismiss: () -> Unit,
    onSort: (SortMode) -> Unit,
    onUnhide: (AppEntry) -> Unit,
    onClearUsage: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onOpenKeyMapping: () -> Unit,
    onSystem: () -> Unit,
    onNetwork: () -> Unit,
    prefs: UiPrefs,
    onPref: (UiPref, Boolean) -> Unit,
) {
    val first = remember { FocusRequester() }
    val context = LocalContext.current
    // Propinas: Billing se conecta solo mientras el panel está abierto.
    val tipJar = remember(context) { TipJar(context) }
    DisposableEffect(tipJar) {
        tipJar.connect()
        onDispose { tipJar.disconnect() }
    }
    val tipPrices by tipJar.prices.collectAsState()
    val tipEvent by tipJar.events.collectAsState()
    val thanks = stringResource(R.string.tip_thanks)
    val unavailable = stringResource(R.string.tip_unavailable)
    LaunchedEffect(tipEvent) {
        when (tipEvent) {
            TipJar.Event.Thanks -> Toast.makeText(context, thanks, Toast.LENGTH_LONG).show()
            TipJar.Event.Unavailable -> Toast.makeText(context, unavailable, Toast.LENGTH_SHORT).show()
            null -> return@LaunchedEffect
        }
        tipJar.consumeEvent()
    }
    PanelDialog(onDismiss, width = 640) {
        LazyColumn(
            modifier = Modifier.heightIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Apoyo opcional arriba, como en QubitExplorer. El foco inicial sigue en "Ordenar".
            item { PanelTitle(stringResource(R.string.tip_title)) }
            item {
                Text(
                    stringResource(R.string.tip_text),
                    style = MaterialTheme.typography.bodySmall,
                    color = LauncherColors.TextDim,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
                )
            }
            items(TipJar.Tier.entries.toList(), key = { "tip:" + it.name }) { tier ->
                val label = when (tier) {
                    TipJar.Tier.SMALL -> R.string.tip_small
                    TipJar.Tier.MEDIUM -> R.string.tip_medium
                    TipJar.Tier.LARGE -> R.string.tip_large
                }
                PanelRow(
                    text = stringResource(label) + "  ·  " + (tipPrices[tier] ?: tier.fallbackPrice),
                    onClick = { context.findActivity()?.let { tipJar.launch(it, tier) } },
                    icon = when (tier) {
                        TipJar.Tier.SMALL -> R.drawable.bi_cup_hot
                        TipJar.Tier.MEDIUM -> R.drawable.bi_heart
                        TipJar.Tier.LARGE -> R.drawable.bi_gift
                    },
                )
            }

            item { PanelTitle(stringResource(R.string.settings_sort)) }
            items(SortMode.entries.toList(), key = { it.name }) { mode ->
                val selected = mode == sortMode
                val label = stringResource(mode.labelRes())
                PanelRow(
                    text = label,
                    onClick = { onSort(mode) },
                    modifier = if (mode == SortMode.entries.first()) Modifier.focusRequester(first) else Modifier,
                    icon = if (selected) R.drawable.bi_record_circle_fill else R.drawable.bi_circle,
                )
            }

            item { PanelTitle(stringResource(R.string.settings_hidden)) }
            if (hiddenApps.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.settings_no_hidden),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LauncherColors.TextDim,
                        modifier = Modifier.padding(start = 16.dp, bottom = 4.dp),
                    )
                }
            } else {
                items(hiddenApps, key = { "h:" + it.key }) { app ->
                    PanelRow(stringResource(R.string.settings_show, app.label), { onUnhide(app) }, icon = R.drawable.bi_eye)
                }
            }

            item { PanelTitle(stringResource(R.string.settings_appearance)) }
            item { ToggleRow(R.string.pref_last_app_first, prefs.lastAppFirst) { onPref(UiPref.LAST_APP_FIRST, it) } }
            item { ToggleRow(R.string.pref_show_sort, prefs.showSortButton) { onPref(UiPref.SHOW_SORT_BUTTON, it) } }
            item { ToggleRow(R.string.pref_plain_background, prefs.plainBackground) { onPref(UiPref.PLAIN_BACKGROUND, it) } }
            item { ToggleRow(R.string.pref_nav_sound, prefs.navSound) { onPref(UiPref.NAV_SOUND, it) } }

            item { PanelTitle("") }
            item {
                PanelRow(
                    text = stringResource(
                        if (isDefaultLauncher) R.string.settings_default_launcher_yes
                        else R.string.settings_default_launcher_no
                    ),
                    onClick = onSetDefaultLauncher,
                    icon = if (isDefaultLauncher) R.drawable.bi_house_check_fill else R.drawable.bi_house,
                )
            }
            item { PanelRow(stringResource(R.string.settings_key_mapping), onOpenKeyMapping, icon = R.drawable.bi_controller) }
            item { PanelRow(stringResource(R.string.settings_clear_usage), onClearUsage, icon = R.drawable.bi_trash3) }
            item { PanelRow(stringResource(R.string.settings_network), onNetwork, icon = R.drawable.bi_wifi) }
            item { PanelRow(stringResource(R.string.settings_system), onSystem, icon = R.drawable.bi_gear) }

            item { PanelTitle(stringResource(R.string.settings_privacy_title)) }
            item {
                Text(
                    stringResource(R.string.settings_privacy_text),
                    style = MaterialTheme.typography.bodySmall,
                    color = LauncherColors.TextDim,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }
    }
    RequestFocusOnce(first)
}

@Composable
fun KeyMappingDialog(
    allApps: List<AppEntry>,
    currentMappings: Map<Int, String>,
    onDismiss: () -> Unit,
    onSaveMapping: (Int, String) -> Unit,
    onRemoveMapping: (Int) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
) {
    val first = remember { FocusRequester() }
    var capturedKeyCode by remember { mutableIntStateOf(0) }
    var capturedKeyName by remember { mutableStateOf("") }
    var showDisclosure by remember { mutableStateOf(false) }

    // Con el servicio activo, él captura el botón (incluidos los que atiende el sistema). Se
    // escucha solo mientras no hay un botón detectado y el aviso no está abierto.
    val listening = capturedKeyCode == 0 && !showDisclosure
    val ctx = LocalContext.current
    // El servicio corre en otro proceso: se le avisa por broadcast interno y la escucha se renueva
    // mientras el diálogo espera (si la app muere, el servicio deja de capturar solo).
    LaunchedEffect(listening) {
        if (!listening) return@LaunchedEffect
        while (true) {
            KeyCapture.setListening(ctx, true)
            delay(KeyCapture.LISTEN_RENEW_MS)
        }
    }
    DisposableEffect(listening) {
        onDispose { if (listening) KeyCapture.setListening(ctx, false) }
    }
    DisposableEffect(Unit) {
        val stop = KeyCapture.observeCaptured(ctx) { code ->
            if (capturedKeyCode == 0) {
                capturedKeyCode = code
                capturedKeyName = KeyEvent.keyCodeToString(code).removePrefix("KEYCODE_")
            }
        }
        onDispose { stop() }
    }

    PanelDialog(onDismiss, width = 640) {
        Column(
            modifier = Modifier
                .heightIn(max = 520.dp)
                .onKeyEvent { keyEvent ->
                    if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                        val code = keyEvent.nativeKeyEvent.keyCode
                        // Respaldo sin servicio: solo ve los botones comunes. No captura navegación.
                        if (capturedKeyCode == 0 && !KeyCapture.isNavigationKey(code)) {
                            capturedKeyCode = code
                            capturedKeyName = KeyEvent.keyCodeToString(code).removePrefix("KEYCODE_")
                            return@onKeyEvent true
                        }
                    }
                    false
                },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.key_mapping_title),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier.padding(start = 16.dp, bottom = 4.dp),
            )

            if (capturedKeyCode == 0) {
                Text(
                    text = stringResource(R.string.key_mapping_listening),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    modifier = Modifier.padding(start = 16.dp, bottom = 8.dp),
                )
            } else {
                Text(
                    text = stringResource(R.string.key_mapping_btn_detected, capturedKeyName, capturedKeyCode),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier.padding(start = 16.dp, bottom = 4.dp),
                )
                Text(
                    text = stringResource(R.string.key_mapping_assign_action),
                    style = MaterialTheme.typography.bodySmall,
                    color = LauncherColors.TextDim,
                    modifier = Modifier.padding(start = 16.dp, bottom = 4.dp),
                )

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    item {
                        PanelRow(
                            text = stringResource(R.string.key_mapping_action_home),
                            icon = R.drawable.bi_house,
                            onClick = {
                                onSaveMapping(capturedKeyCode, "HOME")
                                capturedKeyCode = 0
                            },
                            modifier = Modifier.focusRequester(first),
                        )
                    }
                    items(allApps, key = { "map_app_" + it.key }) { app ->
                        PanelRow(
                            text = stringResource(R.string.key_mapping_action_app, app.label),
                            icon = R.drawable.bi_play_fill,
                            onClick = {
                                onSaveMapping(capturedKeyCode, "APP:" + app.packageName)
                                capturedKeyCode = 0
                            },
                        )
                    }
                    item {
                        PanelRow(
                            text = stringResource(R.string.key_mapping_delete),
                            icon = R.drawable.bi_x_circle,
                            onClick = {
                                onRemoveMapping(capturedKeyCode)
                                capturedKeyCode = 0
                            },
                        )
                    }
                }
            }

            PanelTitle(stringResource(R.string.key_mapping_current))
            if (currentMappings.isEmpty()) {
                Text(
                    text = stringResource(R.string.key_mapping_no_mappings),
                    style = MaterialTheme.typography.bodySmall,
                    color = LauncherColors.TextDim,
                    modifier = Modifier.padding(start = 16.dp, bottom = 4.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(currentMappings.entries.toList(), key = { it.key }) { entry ->
                        val keyName = KeyEvent.keyCodeToString(entry.key).removePrefix("KEYCODE_")
                        val actionDesc = when {
                            entry.value == "HOME" -> stringResource(R.string.key_mapping_action_home)
                            entry.value.startsWith("APP:") -> {
                                val pkg = entry.value.removePrefix("APP:")
                                allApps.find { it.packageName == pkg }?.label ?: pkg
                            }
                            else -> entry.value
                        }
                        PanelRow(
                            text = stringResource(R.string.key_mapping_row, keyName, entry.key, actionDesc),
                            onClick = { onRemoveMapping(entry.key) },
                            icon = R.drawable.bi_controller,
                        )
                    }
                }
            }

            PanelRow(
                text = stringResource(R.string.key_mapping_service_enable),
                icon = R.drawable.bi_universal_access,
                // Política de Play: aviso destacado + consentimiento explícito ANTES de ir a Ajustes.
                onClick = { showDisclosure = true },
            )
        }
    }
    RequestFocusOnce(first)

    if (showDisclosure) {
        AccessibilityDisclosureDialog(
            onAccept = {
                showDisclosure = false
                onOpenAccessibilitySettings()
            },
            onDecline = { showDisclosure = false },
        )
    }
}

/**
 * Aviso destacado (prominent disclosure) exigido por Google Play para usar la API de
 * AccessibilityService con fines que no son de accesibilidad. Debe mostrarse dentro de la app,
 * explicar qué hace el servicio y qué datos toca, y requerir una acción afirmativa del usuario.
 */
@Composable
private fun AccessibilityDisclosureDialog(onAccept: () -> Unit, onDecline: () -> Unit) {
    val first = remember { FocusRequester() }
    PanelDialog(onDecline, width = 640) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.a11y_disclosure_title),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier.padding(start = 16.dp, bottom = 4.dp),
            )
            Text(
                text = stringResource(R.string.a11y_disclosure_text),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            PanelRow(
                text = stringResource(R.string.a11y_disclosure_decline),
                onClick = onDecline,
                modifier = Modifier.focusRequester(first),
                icon = R.drawable.bi_x_circle,
            )
            PanelRow(stringResource(R.string.a11y_disclosure_accept), onAccept, icon = R.drawable.bi_check_circle_fill)
        }
    }
    RequestFocusOnce(first)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun ToggleRow(label: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    PanelRow(
        text = stringResource(label),
        onClick = { onChange(!checked) },
        icon = if (checked) R.drawable.bi_toggle_on else R.drawable.bi_toggle_off,
    )
}

/**
 * Primera apertura: cómo dejar AeroLaunch como inicio y cómo fijar favoritas. Se muestra una sola
 * vez; "Ahora no" también la da por vista (se puede elegir después en Ajustes).
 */
@Composable
fun WelcomeDialog(isDefaultLauncher: Boolean, onSetDefault: () -> Unit, onDone: () -> Unit) {
    val first = remember { FocusRequester() }
    PanelDialog(onDone, width = 680) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.welcome_title),
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                modifier = Modifier.padding(start = 16.dp, bottom = 4.dp),
            )
            Text(
                text = stringResource(R.string.welcome_text),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            if (!isDefaultLauncher) {
                PanelRow(
                    text = stringResource(R.string.welcome_set_default),
                    onClick = { onDone(); onSetDefault() },
                    modifier = Modifier.focusRequester(first),
                    icon = R.drawable.bi_house_check_fill,
                )
                PanelRow(stringResource(R.string.welcome_later), onDone)
            } else {
                PanelRow(stringResource(R.string.welcome_start), onDone, Modifier.focusRequester(first), icon = R.drawable.bi_hand_thumbs_up)
            }
        }
    }
    RequestFocusOnce(first)
}

@Composable
private fun PanelTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = Color.White,
        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
    )
}

@Composable
private fun PanelRow(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
) {
    var isFocused by remember { mutableStateOf(false) }
    var keyPressedDownWhileFocused by remember { mutableStateOf(false) }
    val openTime = remember { System.currentTimeMillis() }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged {
                isFocused = it.isFocused
                if (!it.isFocused) keyPressedDownWhileFocused = false
            }
            // Preview: clickable consume la tecla antes que un onKeyEvent externo. Se descartan aquí
            // las repeticiones y el soltar de una pulsación larga que empezó antes de abrir el panel.
            .onPreviewKeyEvent { keyEvent ->
                val code = keyEvent.nativeKeyEvent.keyCode
                if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_NUMPAD_ENTER) {
                    if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                        if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                            keyPressedDownWhileFocused = true
                        }
                    }
                    return@onPreviewKeyEvent !keyPressedDownWhileFocused
                }
                false
            }
            .clip(RoundedCornerShape(10.dp))
            .background(if (isFocused) Color.White else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (System.currentTimeMillis() - openTime >= 350) {
                        onClick()
                    }
                },
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        val fg = if (isFocused) Color.Black else Color.White
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Íconos de Bootstrap Icons (MIT), en el mismo color que el texto.
            if (icon != null) {
                Image(
                    painter = painterResource(icon),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(fg),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(14.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
