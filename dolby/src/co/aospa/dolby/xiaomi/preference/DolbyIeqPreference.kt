/*
 * Copyright (C) 2024 Paranoid Android
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi.preference

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.ImageView
import androidx.appcompat.content.res.AppCompatResources
import androidx.preference.ListPreference
import androidx.preference.PreferenceViewHolder
import co.aospa.dolby.xiaomi.R

// Preference with icon on the right side
class DolbyIeqPreference(
    context: Context,
    attrs: AttributeSet?,
) : ListPreference(context, attrs) {

    init {
        widgetLayoutResource = R.layout.ieq_icon_layout
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val iconView = holder.findViewById(R.id.ieq_icon) as? ImageView ?: return
        // The DAP may report a preset we don't know about (or none at all),
        // in which case there is no icon to show.
        val iconResId = getIeqIconResId()
        iconView.setImageDrawable(
            iconResId?.let { AppCompatResources.getDrawable(context, it) }
        )
        iconView.visibility = if (iconResId != null) View.VISIBLE else View.GONE
    }

    private fun getIeqIconResId(): Int? =
        when (findIndexOfValue(value)) {
            0 -> R.drawable.ic_ieq_off
            1 -> R.drawable.ic_ieq_balanced
            2 -> R.drawable.ic_ieq_warm
            3 -> R.drawable.ic_ieq_detailed
            else -> null
        }
}
