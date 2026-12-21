/*
 * Copyright (C) 2026 sileshn
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import co.aospa.dolby.xiaomi.DolbyConstants
import androidx.preference.PreferenceManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import co.aospa.dolby.xiaomi.R
import co.aospa.dolby.xiaomi.geq.data.Preset
import co.aospa.dolby.xiaomi.geq.ui.PresetNameValidationError
import java.util.Locale
import kotlin.math.roundToInt

// Gains are in 0.1 dB, from -10 to +10 dB
private const val MAX_GAIN = 100
private const val GAIN_STEP = 5

private fun formatGain(gain: Int): String =
    if (gain == 0) "0.0 dB" else String.format(Locale.getDefault(), "%+.1f dB", gain / 10f)

private fun formatBand(band: Int): String =
    if (band >= 1000) "${band / 1000}k" else "$band"

data class EqualizerActions(
    val selectPreset: (Preset) -> Unit,
    val setGain: (Int, Int) -> Unit,
    val reset: () -> Unit,
    val createPreset: (String) -> PresetNameValidationError?,
    val renamePreset: (Preset, String) -> PresetNameValidationError?,
    val deletePreset: (Preset) -> Unit,
    val openAutoEq: () -> Unit,
    val importPresets: () -> Unit,
    val exportPresets: () -> Unit,
)

@Composable
fun EqualizerPage(
    enabled: Boolean,
    profileName: String?,
    preset: Preset,
    presets: List<Preset>,
    actions: EqualizerActions,
) {
    val context = LocalContext.current
    val committed = preset.bandGains.map { it.gain }
    val bands = preset.bandGains.map { it.band }
    // Gains while dragging; written to the effect when the drag ends
    var live by remember(committed) { mutableStateOf(committed) }
    var selected by rememberSaveable { mutableIntStateOf(5) }
    // Remember curve or sliders across pages and app restarts
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    var curveView by remember {
        mutableStateOf(prefs.getBoolean(DolbyConstants.PREF_EQ_CURVE_VIEW, true))
    }

    val onSelect: (Int) -> Unit = { selected = it }
    val onLive: (Int, Int) -> Unit = { i, g ->
        live = live.toMutableList().also { it[i] = g.coerceIn(-MAX_GAIN, MAX_GAIN) }
    }
    val onCommit: (Int) -> Unit = { i ->
        if (live[i] != committed[i]) actions.setGain(i, live[i])
    }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        PageHeading(
            title = stringResource(R.string.dolby_page_equalizer),
            subtitle = if (profileName != null) {
                stringResource(R.string.dolby_equalizer_summary_profile, profileName)
            } else {
                stringResource(R.string.dolby_equalizer_summary)
            },
            modifier = Modifier.padding(top = 56.dp),
        )
        Column(
            modifier = Modifier.enabledAlpha(enabled),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            PresetCard(enabled, preset, presets, actions)
            ViewModeSwitch(curveView, enabled) {
                curveView = it
                prefs.edit().putBoolean(DolbyConstants.PREF_EQ_CURVE_VIEW, it).apply()
            }
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Crossfade(targetState = curveView, label = "eq_view") { curve ->
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row {
                            SmallLabel("+10 dB")
                            SmallLabel(
                                text = stringResource(
                                    if (curve) R.string.dolby_eq_curve_hint
                                    else R.string.dolby_eq_sliders_hint
                                ),
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (curve) {
                            ResponseCurve(live, selected, enabled, onSelect, onLive, onCommit)
                            Row {
                                bands.forEach {
                                    SmallLabel(
                                        text = formatBand(it),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        } else {
                            BandSliders(bands, live, selected, enabled, onSelect, onLive, onCommit)
                        }
                    }
                }
            }
            BandTuner(bands, live, selected, enabled, onSelect) { i, g ->
                actions.setGain(i, g.coerceIn(-MAX_GAIN, MAX_GAIN))
            }
        }
    }
}

@Composable
private fun PresetCard(
    enabled: Boolean,
    preset: Preset,
    presets: List<Preset>,
    actions: EqualizerActions,
) {
    var showPresets by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var showShare by remember { mutableStateOf(false) }
    var nameDialog by remember { mutableStateOf<NameDialogMode?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    SectionCard(
        title = stringResource(R.string.dolby_geq_preset),
        icon = R.drawable.ic_ui_music,
        trailing = {
            Box {
                IconButton(onClick = { showMore = true }, enabled = enabled) {
                    Icon(
                        painterResource(R.drawable.ic_ui_more),
                        contentDescription = stringResource(R.string.dolby_more_options),
                    )
                }
                DropdownMenu(expanded = showMore, onDismissRequest = { showMore = false }) {
                    if (preset.isUserDefined) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.dolby_geq_rename_preset)) },
                            leadingIcon = { Icon(painterResource(R.drawable.ic_ui_edit), null) },
                            onClick = {
                                showMore = false
                                nameDialog = NameDialogMode.RENAME
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.dolby_geq_delete_preset)) },
                            leadingIcon = { Icon(painterResource(R.drawable.ic_ui_delete), null) },
                            onClick = {
                                showMore = false
                                confirmDelete = true
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.dolby_geq_reset_gains)) },
                        leadingIcon = {
                            Icon(painterResource(R.drawable.reset_settings_24px), null)
                        },
                        onClick = {
                            showMore = false
                            confirmReset = true
                        },
                    )
                }
            }
        },
    ) {
        Box {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                enabled = enabled,
                onClick = { showPresets = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .height(52.dp)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        painterResource(R.drawable.ic_ui_expand),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            DropdownMenu(
                expanded = showPresets,
                onDismissRequest = { showPresets = false },
                modifier = Modifier.heightIn(max = 420.dp),
            ) {
                presets.forEach { p ->
                    DropdownMenuItem(
                        text = { Text(p.name, maxLines = 1) },
                        trailingIcon = {
                            if (p.name == preset.name) {
                                Icon(painterResource(R.drawable.ic_ui_check), null)
                            }
                        },
                        onClick = {
                            showPresets = false
                            actions.selectPreset(p)
                        },
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PresetButton(R.drawable.save_as_24px, R.string.dolby_eq_save, enabled) {
                nameDialog = NameDialogMode.NEW
            }
            PresetButton(R.drawable.ic_dolby_headphones, R.string.dolby_autoeq, enabled) {
                actions.openAutoEq()
            }
            Box(modifier = Modifier.weight(1f)) {
                PresetButtonContent(
                    R.drawable.ic_ui_share, R.string.dolby_eq_share, enabled,
                    onClick = { showShare = true },
                    modifier = Modifier.fillMaxWidth(),
                )
                DropdownMenu(expanded = showShare, onDismissRequest = { showShare = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.dolby_eq_import)) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_ui_download), null) },
                        onClick = {
                            showShare = false
                            actions.importPresets()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.dolby_eq_export)) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_ui_upload), null) },
                        onClick = {
                            showShare = false
                            actions.exportPresets()
                        },
                    )
                }
            }
        }
    }

    nameDialog?.let { mode ->
        PresetNameDialog(
            title = stringResource(
                if (mode == NameDialogMode.NEW) R.string.dolby_geq_new_preset
                else R.string.dolby_geq_rename_preset
            ),
            initialName = if (mode == NameDialogMode.RENAME) preset.name else "",
            onConfirm = { name ->
                if (mode == NameDialogMode.NEW) actions.createPreset(name)
                else actions.renamePreset(preset, name)
            },
            onDismiss = { nameDialog = null },
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.dolby_geq_delete_preset),
            text = stringResource(R.string.dolby_geq_delete_preset_prompt),
            onConfirm = { actions.deletePreset(preset) },
            onDismiss = { confirmDelete = false },
        )
    }
    if (confirmReset) {
        ConfirmDialog(
            title = stringResource(R.string.dolby_geq_reset_gains),
            text = stringResource(R.string.dolby_geq_reset_gains_prompt),
            onConfirm = actions.reset,
            onDismiss = { confirmReset = false },
        )
    }
}

private enum class NameDialogMode { NEW, RENAME }

@Composable
private fun RowScope.PresetButton(
    icon: Int,
    label: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    PresetButtonContent(icon, label, enabled, onClick, Modifier.weight(1f))
}

@Composable
private fun PresetButtonContent(
    icon: Int,
    label: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 8.dp),
        modifier = modifier.height(44.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(18.dp))
        Text(
            text = stringResource(label),
            maxLines = 1,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

@Composable
private fun ViewModeSwitch(curve: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .padding(4.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(true to R.string.dolby_eq_view_curve, false to R.string.dolby_eq_view_sliders)
                .forEach { (isCurve, label) ->
                    val isSelected = curve == isCurve
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) colors.secondaryContainer else colors.surfaceContainer,
                        contentColor = if (isSelected) colors.onSecondaryContainer
                        else colors.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .selectable(
                                selected = isSelected,
                                enabled = enabled,
                                role = Role.Tab,
                                onClick = { onChange(isCurve) },
                            ),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
        }
    }
}

// Nearest band for a horizontal position, bands spread evenly across the width
private fun nearestBand(x: Float, width: Float, count: Int): Int =
    ((x / width) * (count - 1)).roundToInt().coerceIn(0, count - 1)

@Composable
private fun ResponseCurve(
    gains: List<Int>,
    selected: Int,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
    onLive: (Int, Int) -> Unit,
    onCommit: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val currentGains by rememberUpdatedState(gains)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnLive by rememberUpdatedState(onLive)
    val currentOnCommit by rememberUpdatedState(onCommit)
    val pad = 10.dp

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                val padPx = pad.toPx()
                detectTapGestures {
                    currentOnSelect(
                        nearestBand(it.x - padPx, size.width - 2 * padPx, currentGains.size)
                    )
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                val padPx = pad.toPx()
                var band = 0
                fun gainAt(y: Float): Int {
                    val h = size.height - 2 * padPx
                    return ((h / 2 - (y - padPx)) / (h / 2) * MAX_GAIN).roundToInt()
                }
                detectDragGestures(
                    onDragStart = { start ->
                        band = nearestBand(start.x - padPx, size.width - 2 * padPx, currentGains.size)
                        currentOnSelect(band)
                    },
                    onDragEnd = { currentOnCommit(band) },
                    onDragCancel = { currentOnCommit(band) },
                ) { change, _ ->
                    change.consume()
                    currentOnLive(band, gainAt(change.position.y))
                }
            },
    ) {
        val padPx = pad.toPx()
        val w = size.width - 2 * padPx
        val h = size.height - 2 * padPx
        fun x(i: Int) = padPx + w * i / (gains.size - 1)
        fun y(g: Int) = padPx + h / 2 - (g.toFloat() / MAX_GAIN) * (h / 2)

        // Grid at -10, -5, 0, +5, +10 dB
        listOf(-100, -50, 0, 50, 100).forEach { g ->
            drawLine(
                color = colors.outlineVariant,
                start = Offset(0f, y(g)),
                end = Offset(size.width, y(g)),
                strokeWidth = 1.dp.toPx(),
                pathEffect = if (g == 0) null else PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
            )
        }

        // Smooth curve through the points (Catmull-Rom as cubic Béziers)
        val pts = gains.indices.map { Offset(x(it), y(gains[it])) }
        val line = Path().apply {
            moveTo(pts[0].x, pts[0].y)
            for (i in 0 until pts.size - 1) {
                val p0 = pts[maxOf(i - 1, 0)]
                val p1 = pts[i]
                val p2 = pts[i + 1]
                val p3 = pts[minOf(i + 2, pts.size - 1)]
                cubicTo(
                    p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f,
                    p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f,
                    p2.x, p2.y,
                )
            }
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(pts.last().x, size.height)
            lineTo(pts.first().x, size.height)
            close()
        }
        drawPath(fill, color = colors.primary.copy(alpha = 0.12f))
        drawPath(
            line,
            color = colors.primary,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
        pts.forEachIndexed { i, p ->
            if (i == selected) {
                drawCircle(colors.surface, radius = 7.dp.toPx(), center = p)
                drawCircle(
                    colors.primary,
                    radius = 7.dp.toPx(),
                    center = p,
                    style = Stroke(width = 3.dp.toPx()),
                )
            } else {
                drawCircle(colors.primary, radius = 5.dp.toPx(), center = p)
            }
        }
    }
}

@Composable
private fun BandSliders(
    bands: List<Int>,
    gains: List<Int>,
    selected: Int,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
    onLive: (Int, Int) -> Unit,
    onCommit: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth()) {
        bands.forEachIndexed { i, band ->
            val currentOnLive by rememberUpdatedState(onLive)
            val currentOnCommit by rememberUpdatedState(onCommit)
            val currentOnSelect by rememberUpdatedState(onSelect)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val pad = 10.dp
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .pointerInput(enabled) {
                            if (!enabled) return@pointerInput
                            val padPx = pad.toPx()
                            fun gainAt(y: Float): Int {
                                val h = size.height - 2 * padPx
                                return ((h / 2 - (y - padPx)) / (h / 2) * MAX_GAIN).roundToInt()
                            }
                            detectVerticalDragGestures(
                                onDragStart = { currentOnSelect(i) },
                                onDragEnd = { currentOnCommit(i) },
                                onDragCancel = { currentOnCommit(i) },
                            ) { change, _ ->
                                change.consume()
                                currentOnLive(i, gainAt(change.position.y))
                            }
                        }
                        .pointerInput(enabled) {
                            if (!enabled) return@pointerInput
                            detectTapGestures { currentOnSelect(i) }
                        },
                ) {
                    val padPx = pad.toPx()
                    val h = size.height - 2 * padPx
                    val cx = size.width / 2
                    val track = 6.dp.toPx()
                    val zero = padPx + h / 2
                    val thumbY = zero - (gains[i].toFloat() / MAX_GAIN) * (h / 2)
                    drawLine(
                        colors.surfaceContainerHighest,
                        Offset(cx, padPx),
                        Offset(cx, size.height - padPx),
                        strokeWidth = track,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        colors.primary,
                        Offset(cx, zero),
                        Offset(cx, thumbY),
                        strokeWidth = track,
                        cap = StrokeCap.Round,
                    )
                    val r = if (i == selected) 9.dp.toPx() else 7.dp.toPx()
                    drawCircle(colors.primary, radius = r, center = Offset(cx, thumbY))
                    if (i == selected) {
                        drawCircle(colors.onPrimary, radius = 3.dp.toPx(), center = Offset(cx, thumbY))
                    }
                }
                SmallLabel(text = formatBand(band))
            }
        }
    }
}

@Composable
private fun BandTuner(
    bands: List<Int>,
    gains: List<Int>,
    selected: Int,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
    onSetGain: (Int, Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    LaunchedEffect(selected) {
        listState.animateScrollToItem(maxOf(0, selected - 2))
    }
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = colors.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    SmallLabel(stringResource(R.string.dolby_eq_selected_band))
                    Text(
                        text = if (bands[selected] >= 1000) "${bands[selected] / 1000} kHz"
                        else "${bands[selected]} Hz",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                Text(
                    text = formatGain(gains[selected]),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.primary,
                )
            }
            LazyRow(
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.selectableGroup(),
            ) {
                itemsIndexed(bands) { i, band ->
                    val isSelected = i == selected
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) colors.primary else colors.surfaceContainerHighest,
                        contentColor = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .selectable(
                                selected = isSelected,
                                enabled = enabled,
                                role = Role.Tab,
                                onClick = { onSelect(i) },
                            ),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = formatBand(band),
                                style = MaterialTheme.typography.labelLarge,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = { onSetGain(selected, gains[selected] - GAIN_STEP) },
                    enabled = enabled && gains[selected] > -MAX_GAIN,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_ui_minus), null, Modifier.size(18.dp))
                    Text("0.5 dB", modifier = Modifier.padding(start = 6.dp))
                }
                FilledTonalButton(
                    onClick = { onSetGain(selected, gains[selected] + GAIN_STEP) },
                    enabled = enabled && gains[selected] < MAX_GAIN,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_ui_plus), null, Modifier.size(18.dp))
                    Text("0.5 dB", modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}
