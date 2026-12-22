/*
 * Copyright (C) 2026 sileshn
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import co.aospa.dolby.xiaomi.R

enum class Page(@param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    HOME(R.string.dolby_page_home, R.drawable.ic_ui_home),
    EQUALIZER(R.string.dolby_page_equalizer, R.drawable.ic_dolby_eq),
    ADVANCED(R.string.dolby_page_advanced, R.drawable.ic_ui_tune),
}

@Composable
fun FloatingNav(
    selected: Page,
    onSelect: (Page) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(34.dp),
        color = colors.surfaceContainerHigh,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
        shadowElevation = 6.dp,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .padding(6.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Page.entries.forEach { page ->
                val isSelected = page == selected
                val container by animateColorAsState(
                    if (isSelected) colors.primaryContainer else colors.surfaceContainerHigh,
                    label = "nav_container",
                )
                val content by animateColorAsState(
                    if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    label = "nav_content",
                )
                val label = stringResource(page.label)
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = container,
                    contentColor = content,
                    modifier = Modifier
                        .height(52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = { onSelect(page) },
                        ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = if (isSelected) 18.dp else 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painterResource(page.icon),
                            contentDescription = if (isSelected) null else label,
                        )
                        AnimatedVisibility(
                            visible = isSelected,
                            enter = fadeIn() + expandHorizontally(),
                            exit = fadeOut() + shrinkHorizontally(),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
