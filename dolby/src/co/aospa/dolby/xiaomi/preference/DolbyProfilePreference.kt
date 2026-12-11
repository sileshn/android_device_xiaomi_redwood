/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi.preference

import android.content.Context
import android.util.AttributeSet
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import co.aospa.dolby.xiaomi.R
import com.android.settingslib.spa.framework.theme.SettingsTheme

// A single row of chips to pick the Dolby profile, instead of one radio
// button row per profile.
class DolbyProfilePreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : Preference(context, attrs) {

    private val titles = context.resources.getStringArray(R.array.dolby_profile_entries)
    private val values = context.resources.getStringArray(R.array.dolby_profile_values)
            .map { it.toInt() }

    var onProfileSelected: ((Int) -> Unit)? = null

    var profile: Int = -1
        set(value) {
            if (field == value) return
            field = value
            notifyChanged()
        }

    init {
        layoutResource = R.layout.dolby_profile_preference
        isSelectable = false
        isPersistent = false
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        holder.isDividerAllowedAbove = false
        holder.isDividerAllowedBelow = false
        val selected = profile
        val enabled = isEnabled
        // The layout's root is the ComposeView itself.
        val composeView = holder.findViewById(R.id.profile_chips) as? ComposeView
                ?: holder.itemView as? ComposeView
        if (composeView == null) {
            Log.e(TAG, "No ComposeView to bind: itemView=${holder.itemView.javaClass.name} " +
                    "id=${holder.itemView.id} layout=$layoutResource " +
                    "expected=${R.layout.dolby_profile_preference}")
            return
        }
        composeView.setContent {
            SettingsTheme {
                ProfileChips(selected, enabled)
            }
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun ProfileChips(selected: Int, enabled: Boolean) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            titles.zip(values).forEach { (title, value) ->
                val isSelected = value == selected
                FilterChip(
                    selected = isSelected,
                    enabled = enabled,
                    onClick = { onProfileSelected?.invoke(value) },
                    label = { Text(title) },
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        }
    }

    companion object {
        private const val TAG = "DolbyProfilePreference"
    }
}
