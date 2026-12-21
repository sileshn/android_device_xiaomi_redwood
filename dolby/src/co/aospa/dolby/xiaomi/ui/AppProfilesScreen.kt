/*
 * Copyright (C) 2026 sileshn
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import co.aospa.dolby.xiaomi.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AppProfilesScreen(
    state: DolbyUiState,
    vm: DolbyViewModel,
    onBack: () -> Unit,
) {
    val profiles = profileNames()
    var showPicker by remember { mutableStateOf(false) }
    var pendingApp by remember { mutableStateOf<LaunchableApp?>(null) }
    val colors = MaterialTheme.colorScheme
    val labels = remember(state.appProfiles) {
        state.appProfiles.keys.associateWith { vm.appLabel(it) }
    }

    Box {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        painterResource(R.drawable.ic_ui_back),
                        contentDescription = stringResource(R.string.dolby_back),
                    )
                }
                Text(
                    text = stringResource(R.string.dolby_app_profiles),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }

            Surface(
                shape = RoundedCornerShape(32.dp),
                color = if (state.appProfilesEnabled) colors.primaryContainer
                else colors.surfaceContainerLow,
                contentColor = if (state.appProfilesEnabled) colors.onPrimaryContainer
                else colors.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(32.dp))
                    .toggleable(
                        value = state.appProfilesEnabled,
                        role = Role.Switch,
                        onValueChange = vm::setAppProfilesEnabled,
                    ),
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.dolby_app_profiles_switch),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = stringResource(
                                R.string.dolby_app_profiles_switch_summary,
                                profiles[vm.userProfile] ?: stringResource(R.string.dolby_unknown),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Switch(checked = state.appProfilesEnabled, onCheckedChange = null)
                }
            }

            if (!state.dsOn) {
                Text(
                    text = stringResource(R.string.dolby_app_profiles_dolby_off),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }

            SectionCard(
                title = stringResource(R.string.dolby_app_profiles_apps),
                icon = R.drawable.ic_ui_apps,
            ) {
                if (state.appProfiles.isEmpty()) {
                    Text(
                        text = stringResource(R.string.dolby_app_profiles_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                Column {
                    state.appProfiles.entries
                        .sortedBy { (labels[it.key] ?: it.key).lowercase() }
                        .forEachIndexed { i, (pkg, profile) ->
                            if (i > 0) HorizontalDivider(color = colors.outlineVariant)
                            AppRow(
                                packageName = pkg,
                                label = labels[pkg] ?: pkg,
                                profile = profile,
                                profiles = profiles,
                                onProfileChange = { vm.setAppProfile(pkg, it) },
                                onRemove = { vm.removeAppProfile(pkg) },
                            )
                        }
                }
            }
            // Room for the add button
            Spacer(Modifier.height(72.dp))
        }

        ExtendedFloatingActionButton(
            onClick = { showPicker = true },
            icon = { Icon(painterResource(R.drawable.ic_ui_add), null) },
            text = { Text(stringResource(R.string.dolby_app_profiles_add)) },
            modifier = Modifier.align(Alignment.BottomEnd),
        )
    }

    if (showPicker) {
        AppPickerDialog(
            vm = vm,
            exclude = state.appProfiles.keys,
            onPick = {
                showPicker = false
                pendingApp = it
            },
            onDismiss = { showPicker = false },
        )
    }
    pendingApp?.let { app ->
        ProfilePickerDialog(
            title = app.label,
            profiles = profiles,
            initial = 2, // Music
            onPick = { vm.setAppProfile(app.packageName, it) },
            onDismiss = { pendingApp = null },
        )
    }
}

@Composable
private fun AppRow(
    packageName: String,
    label: String,
    profile: Int,
    profiles: Map<Int, String>,
    onProfileChange: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AppIcon(packageName)
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Text(
                text = stringResource(R.string.dolby_app_profiles_switches_to),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                onClick = { menu = true },
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = profiles[profile] ?: stringResource(R.string.dolby_unknown),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Icon(
                        painterResource(R.drawable.ic_ui_expand),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                profiles.forEach { (value, name) ->
                    DropdownMenuItem(
                        text = { Text(name) },
                        leadingIcon = { Icon(painterResource(profileIcon(value)), null) },
                        onClick = {
                            menu = false
                            onProfileChange(value)
                        },
                    )
                }
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.dolby_app_profiles_remove)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_ui_delete), null) },
                    onClick = {
                        menu = false
                        onRemove()
                    },
                )
            }
        }
    }
}

@Composable
private fun AppIcon(packageName: String) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(initialValue = null, packageName) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                val size = 96
                val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                drawable.setBounds(0, 0, size, size)
                drawable.draw(Canvas(bitmap))
                bitmap.asImageBitmap()
            }.getOrNull()
        }
    }
    val bitmap = icon
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.size(40.dp))
    } else {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.size(40.dp),
        ) {}
    }
}

@Composable
private fun AppPickerDialog(
    vm: DolbyViewModel,
    exclude: Set<String>,
    onPick: (LaunchableApp) -> Unit,
    onDismiss: () -> Unit,
) {
    val apps by produceState<List<LaunchableApp>?>(initialValue = null) {
        value = vm.loadLaunchableApps()
    }
    var query by remember { mutableStateOf("") }
    val shown = remember(apps, query, exclude) {
        apps.orEmpty()
            .filter { it.packageName !in exclude }
            .filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dolby_app_profiles_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.dolby_app_profiles_search)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_ui_search), null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 400.dp),
                ) {
                    if (apps == null) {
                        CircularProgressIndicator(Modifier.align(Alignment.Center))
                    } else {
                        LazyColumn {
                            items(shown, key = { it.packageName }) { app ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .selectable(selected = false, onClick = { onPick(app) })
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    AppIcon(app.packageName)
                                    Text(app.label, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}

@Composable
private fun ProfilePickerDialog(
    title: String,
    profiles: Map<Int, String>,
    initial: Int,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember { mutableIntStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                profiles.forEach { (value, name) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .selectable(
                                selected = selected == value,
                                role = Role.RadioButton,
                                onClick = { selected = value },
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected == value, onClick = null)
                        Icon(
                            painterResource(profileIcon(value)),
                            contentDescription = null,
                            modifier = Modifier.padding(start = 12.dp, end = 12.dp),
                        )
                        Text(name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onPick(selected)
                onDismiss()
            }) {
                Text(stringResource(R.string.dolby_app_profiles_add_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}
