/*
 * Copyright (C) 2026 sileshn
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import co.aospa.dolby.xiaomi.R
import co.aospa.dolby.xiaomi.autoeq.AutoEqEntry
import co.aospa.dolby.xiaomi.autoeq.AutoEqRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoEqSheet(
    onApply: (AutoEqEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val entries by produceState<List<AutoEqEntry>?>(initialValue = null) {
        value = AutoEqRepository.load(context)
    }
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<AutoEqEntry?>(null) }
    val results = remember(entries, query) {
        entries?.let { AutoEqRepository.search(it, query) } ?: emptyList()
    }
    val colors = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconBadge(R.drawable.ic_dolby_headphones)
                Column {
                    Text(
                        text = stringResource(R.string.dolby_autoeq),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    SmallLabel(stringResource(R.string.dolby_autoeq_summary))
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.dolby_autoeq_search)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_ui_search), null) },
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
            ) {
                when {
                    entries == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    results.isEmpty() -> Text(
                        text = stringResource(R.string.dolby_autoeq_no_results),
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center),
                    )
                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        items(results, key = { it.name + it.source }) { entry ->
                            AutoEqRow(entry, entry == picked) { picked = entry }
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(R.drawable.ic_ui_info),
                    contentDescription = null,
                    tint = colors.outline,
                    modifier = Modifier.size(14.dp),
                )
                SmallLabel(
                    text = stringResource(R.string.dolby_autoeq_credit),
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .weight(1f),
                )
            }
            Row(modifier = Modifier.padding(bottom = 16.dp)) {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text(stringResource(android.R.string.cancel))
                }
                Button(
                    enabled = picked != null,
                    onClick = {
                        picked?.let(onApply)
                        onDismiss()
                    },
                    modifier = Modifier.padding(start = 8.dp),
                ) {
                    Text(stringResource(R.string.dolby_autoeq_apply))
                }
            }
        }
    }
}

@Composable
private fun AutoEqRow(entry: AutoEqEntry, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceContainer,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) colors.primary else colors.surfaceContainerHighest,
                contentColor = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(R.drawable.ic_dolby_headphones),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    text = "${entry.source} · ${entry.type}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                )
            }
            if (selected) {
                Icon(painterResource(R.drawable.ic_ui_check), null, tint = colors.primary)
            }
        }
    }
}
