/*
 * Copyright (C) 2026 sileshn
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import co.aospa.dolby.xiaomi.R
import co.aospa.dolby.xiaomi.geq.ui.EqualizerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DolbyApp(vm: DolbyViewModel, eqVm: EqualizerViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by vm.state.collectAsState()
    val preset by eqVm.preset.collectAsState()
    val presets by eqVm.presets.collectAsState()
    val profiles = profileNames()
    val profileName = profiles[state.profile]

    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    var showAppProfiles by rememberSaveable { mutableStateOf(false) }
    var showAutoEq by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    // Each profile has its own equalizer settings
    LaunchedEffect(state.profile, state.dsOn) { eqVm.reload() }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = eqVm.exportPresets()
        if (uri == null || json == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri, "wt")!!.use {
                        it.write(json.toByteArray())
                    }
                }.isSuccess
            }
            toast(context.getString(if (ok) R.string.dolby_eq_exported else R.string.dolby_eq_export_failed))
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val json = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)!!.use {
                        it.readBytes().toString(Charsets.UTF_8)
                    }
                }.getOrNull()
            }
            val count = json?.let { eqVm.importPresets(it) } ?: -1
            toast(
                if (count < 0) context.getString(R.string.dolby_eq_import_failed)
                else context.resources.getQuantityString(R.plurals.dolby_eq_imported, count, count)
            )
        }
    }

    val eqActions = EqualizerActions(
        selectPreset = eqVm::setPreset,
        setGain = eqVm::setGain,
        reset = eqVm::reset,
        createPreset = eqVm::createNewPreset,
        renamePreset = eqVm::renamePreset,
        deletePreset = { eqVm.deletePreset(it) },
        openAutoEq = { showAutoEq = true },
        importPresets = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
        exportPresets = {
            if (eqVm.exportPresets() == null) {
                toast(context.getString(R.string.dolby_eq_export_empty))
            } else {
                exportLauncher.launch("dolby-presets.json")
            }
        },
    )

    BackHandler(enabled = showAppProfiles) { showAppProfiles = false }
    BackHandler(enabled = !showAppProfiles && page != Page.HOME) { page = Page.HOME }

    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = if (showAppProfiles) null else page,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "page",
            ) { target ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 112.dp),
                ) {
                    when (target) {
                        null -> AppProfilesScreen(
                            state = state,
                            vm = vm,
                            onBack = { showAppProfiles = false },
                        )
                        Page.HOME -> HomePage(
                            state = state,
                            onDsOnChange = vm::setDsOn,
                            onProfileChange = vm::setProfile,
                            onIeqChange = vm::setIeq,
                            onReset = { confirmReset = true },
                            onOpenAppProfiles = { showAppProfiles = true },
                        )
                        Page.EQUALIZER -> EqualizerPage(
                            enabled = state.settingsEnabled,
                            profileName = profileName,
                            preset = preset,
                            presets = presets,
                            actions = eqActions,
                        )
                        Page.ADVANCED -> AdvancedPage(
                            state = state,
                            profileName = profileName,
                            stereoWideningSupported = vm.stereoWideningSupported,
                            vm = vm,
                        )
                    }
                }
            }
            if (!showAppProfiles) {
                FloatingNav(
                    selected = page,
                    onSelect = { page = it },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp),
                )
            }
        }
    }

    if (showAutoEq) {
        AutoEqSheet(
            onApply = { eqVm.applyAutoEq(it.name, it.gains) },
            onDismiss = { showAutoEq = false },
        )
    }
    if (confirmReset) {
        ConfirmDialog(
            title = stringResource(R.string.dolby_reset_profile),
            text = stringResource(
                R.string.dolby_reset_profile_prompt,
                profileName ?: stringResource(R.string.dolby_unknown),
            ),
            onConfirm = {
                vm.resetProfile()
                eqVm.reload()
            },
            onDismiss = { confirmReset = false },
        )
    }
}
