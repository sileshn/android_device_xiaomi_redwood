/*
 * Copyright (C) 2026 sileshn
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import co.aospa.dolby.xiaomi.R

@DrawableRes
fun profileIcon(profile: Int): Int = when (profile) {
    0 -> R.drawable.ic_ui_sparkle
    1 -> R.drawable.ic_ui_movie
    2 -> R.drawable.ic_ui_music
    8 -> R.drawable.ic_ui_voice
    else -> R.drawable.ic_ui_edit
}

@Composable
fun profileNames(): Map<Int, String> {
    val names = stringArrayResource(R.array.dolby_profile_entries)
    val values = stringArrayResource(R.array.dolby_profile_values)
    return values.mapIndexedNotNull { i, v -> v.toIntOrNull()?.let { it to names[i] } }.toMap()
}

@Composable
fun HomePage(
    state: DolbyUiState,
    onDsOnChange: (Boolean) -> Unit,
    onProfileChange: (Int) -> Unit,
    onIeqChange: (Int) -> Unit,
    onReset: () -> Unit,
    onOpenAppProfiles: () -> Unit,
) {
    val profiles = profileNames()
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
            FilledTonalIconButton(onClick = onReset, enabled = state.settingsEnabled) {
                Icon(
                    painterResource(R.drawable.reset_settings_24px),
                    contentDescription = stringResource(R.string.dolby_reset_profile),
                )
            }
        }
        PageHeading(
            title = stringResource(R.string.dolby_title),
            subtitle = stringResource(R.string.dolby_home_summary),
        )
        HeroCard(
            state = state,
            profileName = profiles[state.profile],
            onDsOnChange = onDsOnChange,
        )
        ProfileCard(
            profiles = profiles,
            selected = state.profile,
            enabled = state.dsOn,
            onSelect = onProfileChange,
        )
        IeqCard(
            value = state.ieq,
            enabled = state.settingsEnabled,
            onChange = onIeqChange,
        )
        AppProfilesEntry(state = state, onClick = onOpenAppProfiles)
    }
}

@Composable
private fun HeroCard(
    state: DolbyUiState,
    profileName: String?,
    onDsOnChange: (Boolean) -> Unit,
) {
    val on = state.dsOn
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        if (on) colors.primaryContainer else colors.surfaceContainerLow, label = "hero_container"
    )
    val content by animateColorAsState(
        if (on) colors.onPrimaryContainer else colors.onSurface, label = "hero_content"
    )
    val logoContainer by animateColorAsState(
        if (on) colors.primary else colors.surfaceContainerHigh, label = "hero_logo"
    )
    val logoTint by animateColorAsState(
        if (on) colors.onPrimary else colors.onSurfaceVariant, label = "hero_logo_tint"
    )
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = container,
        contentColor = content,
        border = if (on) null else BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .toggleable(value = on, role = Role.Switch, onValueChange = onDsOnChange),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = if (on) CookieShape() else RoundedCornerShape(18.dp),
                    color = logoContainer,
                    contentColor = logoTint,
                    modifier = Modifier.size(52.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painterResource(R.drawable.ic_dolby),
                            contentDescription = null,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                Waveform(
                    active = on,
                    barColor = if (on) colors.primary else colors.outline.copy(alpha = 0.6f),
                    accentColor = if (on) colors.tertiary else colors.outline.copy(alpha = 0.45f),
                    height = 44.dp,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.dolby_enable),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (!on) {
                                stringResource(R.string.dolby_off)
                            } else if (profileName != null) {
                                stringResource(R.string.dolby_on_dot_profile, profileName)
                            } else {
                                stringResource(R.string.dolby_on)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (on) content else colors.onSurfaceVariant,
                        )
                        OutputChip(state.isOnSpeaker, on)
                    }
                }
                Switch(checked = on, onCheckedChange = null)
            }
        }
    }
}

@Composable
private fun OutputChip(onSpeaker: Boolean, on: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (on) colors.onPrimaryContainer.copy(alpha = 0.12f) else colors.surfaceContainerHigh,
        contentColor = if (on) colors.onPrimaryContainer else colors.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                painterResource(
                    if (onSpeaker) R.drawable.ic_dolby_speaker else R.drawable.ic_dolby_headphones
                ),
                contentDescription = null,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = stringResource(
                    if (onSpeaker) R.string.dolby_output_speaker else R.string.dolby_output_headphones
                ),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun ProfileCard(
    profiles: Map<Int, String>,
    selected: Int,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
) {
    SectionCard(
        title = stringResource(R.string.dolby_category_profile),
        icon = R.drawable.ic_dolby_headphones,
        modifier = Modifier.enabledAlpha(enabled),
    ) {
        profiles[0]?.let { name ->
            ProfileTile(
                profile = 0,
                name = name,
                subtitle = stringResource(R.string.dolby_profile_dynamic_summary),
                selected = selected == 0,
                enabled = enabled,
                onSelect = onSelect,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        profiles.filterKeys { it != 0 }.toList().chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (profile, name) ->
                    ProfileTile(
                        profile = profile,
                        name = name,
                        subtitle = null,
                        selected = selected == profile,
                        enabled = enabled,
                        onSelect = onSelect,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ProfileTile(
    profile: Int,
    name: String,
    subtitle: String?,
    selected: Boolean,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        if (selected) colors.primaryContainer else colors.surfaceContainerHighest, label = "tile"
    )
    val content by animateColorAsState(
        if (selected) colors.onPrimaryContainer else colors.onSurface, label = "tile_content"
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = container,
        contentColor = content,
        border = if (selected) BorderStroke(2.dp, colors.primary) else null,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .selectable(
            selected = selected,
            enabled = enabled,
            role = Role.RadioButton,
            onClick = { onSelect(profile) },
        ),
    ) {
        Box {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(if (selected) 16.dp else 11.dp),
                    color = if (selected) colors.primary else colors.surfaceContainer,
                    contentColor = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                    modifier = Modifier.size(32.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painterResource(profileIcon(profile)),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = content.copy(alpha = 0.8f),
                        )
                    }
                }
                // Keep the name clear of the check mark
                if (selected) Spacer(Modifier.size(18.dp))
            }
            if (selected) {
                Surface(
                    shape = CircleShape,
                    color = colors.primary,
                    contentColor = colors.onPrimary,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .size(18.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painterResource(R.drawable.ic_ui_check),
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IeqCard(value: Int, enabled: Boolean, onChange: (Int) -> Unit) {
    val names = stringArrayResource(R.array.dolby_ieq_entries)
    val values = stringArrayResource(R.array.dolby_ieq_values).map { it.toInt() }
    val icons = listOf(
        R.drawable.ic_ieq_off,
        R.drawable.ic_ieq_balanced,
        R.drawable.ic_ieq_warm,
        R.drawable.ic_ieq_detailed,
    )
    SectionCard(
        title = stringResource(R.string.dolby_ieq),
        icon = R.drawable.ic_dolby_ieq,
        modifier = Modifier.enabledAlpha(enabled),
    ) {
        ChoiceRow(
            choices = names.mapIndexed { i, name -> Choice(name, icons.getOrNull(i)) },
            selected = values.indexOf(value),
            enabled = enabled,
            onSelect = { onChange(values[it]) },
        )
    }
}

@Composable
private fun AppProfilesEntry(state: DolbyUiState, onClick: () -> Unit) {
    val count = state.appProfiles.size
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconBadge(R.drawable.ic_ui_apps)
            Column(modifier = Modifier.weight(1f)) {
                BoldText(stringResource(R.string.dolby_app_profiles))
                Text(
                    text = when {
                        !state.appProfilesEnabled -> stringResource(R.string.dolby_off)
                        count == 0 -> stringResource(R.string.dolby_app_profiles_none)
                        else -> LocalContext.current.resources.getQuantityString(
                            R.plurals.dolby_app_profiles_count, count, count
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                painterResource(R.drawable.ic_ui_chevron),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
