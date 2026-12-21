/*
 * Copyright (C) 2026 sileshn
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import co.aospa.dolby.xiaomi.R

@Composable
fun AdvancedPage(
    state: DolbyUiState,
    profileName: String?,
    stereoWideningSupported: Boolean,
    vm: DolbyViewModel,
) {
    val enabled = state.settingsEnabled
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        PageHeading(
            title = stringResource(R.string.dolby_page_advanced),
            subtitle = if (profileName != null) {
                stringResource(R.string.dolby_advanced_summary_profile, profileName)
            } else {
                stringResource(R.string.dolby_advanced_summary)
            },
            modifier = Modifier.padding(top = 56.dp),
        )

        SectionCard(
            title = stringResource(R.string.dolby_category_sound),
            icon = R.drawable.ic_ui_tune,
        ) {
            Column {
                SwitchRow(
                    icon = R.drawable.ic_dolby_bass,
                    title = stringResource(R.string.dolby_bass_enhancer),
                    summary = stringResource(R.string.dolby_bass_enhancer_summary),
                    checked = state.bass,
                    enabled = enabled,
                    onCheckedChange = vm::setBass,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SwitchRow(
                    icon = R.drawable.ic_dolby_volume,
                    title = stringResource(R.string.dolby_volume_leveler),
                    summary = stringResource(R.string.dolby_volume_leveler_summary),
                    checked = state.volumeLeveler,
                    enabled = enabled,
                    onCheckedChange = vm::setVolumeLeveler,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LabeledRow(
                    icon = R.drawable.ic_dolby_dialogue,
                    title = stringResource(R.string.dolby_dialogue_enhancer),
                    summary = stringResource(R.string.dolby_dialogue_enhancer_summary),
                    enabled = enabled,
                )
                ValueChoices(
                    entries = R.array.dolby_dialogue_entries,
                    values = R.array.dolby_dialogue_values,
                    value = state.dialogue,
                    enabled = enabled,
                    onChange = vm::setDialogue,
                )
            }
        }

        SectionCard(
            title = stringResource(R.string.dolby_category_spatial),
            icon = R.drawable.ic_ui_surround,
            trailing = { OutputBadge(state.isOnSpeaker) },
        ) {
            Column {
                if (state.isOnSpeaker) {
                    SwitchRow(
                        icon = R.drawable.ic_dolby_speaker,
                        title = stringResource(R.string.dolby_spk_virtualizer),
                        summary = stringResource(R.string.dolby_spk_virtualizer_summary),
                        checked = state.speakerVirt,
                        enabled = enabled,
                        onCheckedChange = vm::setSpeakerVirt,
                    )
                    Note(stringResource(R.string.dolby_spatial_headphones_note))
                } else {
                    SwitchRow(
                        icon = R.drawable.ic_dolby_headphones,
                        title = stringResource(R.string.dolby_hp_virtualizer),
                        summary = stringResource(R.string.dolby_hp_virtualizer_summary),
                        checked = state.headphoneVirt,
                        enabled = enabled,
                        onCheckedChange = vm::setHeadphoneVirt,
                    )
                    if (stereoWideningSupported) {
                        val stereoEnabled = enabled && state.headphoneVirt
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        LabeledRow(
                            icon = R.drawable.ic_dolby_stereo,
                            title = stringResource(R.string.dolby_stereo_widening),
                            summary = stringResource(R.string.dolby_stereo_widening_summary),
                            enabled = stereoEnabled,
                        )
                        ValueChoices(
                            entries = R.array.dolby_stereo_entries,
                            values = R.array.dolby_stereo_values,
                            value = state.stereoWidening,
                            enabled = stereoEnabled,
                            onChange = vm::setStereoWidening,
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(
                    painterResource(R.drawable.ic_ui_info),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.dolby_advanced_footer),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LabeledRow(icon: Int, title: String, summary: String, enabled: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp)
            .enabledAlpha(enabled),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RowIcon(icon)
        Column {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ValueChoices(
    entries: Int,
    values: Int,
    value: Int,
    enabled: Boolean,
    onChange: (Int) -> Unit,
) {
    val names = stringArrayResource(entries)
    val ints = stringArrayResource(values).map { it.toInt() }
    ChoiceRow(
        choices = names.map { Choice(it) },
        selected = ints.indexOf(value),
        enabled = enabled,
        onSelect = { onChange(ints[it]) },
        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
    )
}

@Composable
private fun OutputBadge(onSpeaker: Boolean) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                painterResource(
                    if (onSpeaker) R.drawable.ic_dolby_speaker else R.drawable.ic_dolby_headphones
                ),
                contentDescription = null,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = stringResource(
                    if (onSpeaker) R.string.dolby_output_speaker else R.string.dolby_output_headphones
                ),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun Note(text: String) {
    Row(
        modifier = Modifier.padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painterResource(R.drawable.ic_dolby_headphones),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(14.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}
