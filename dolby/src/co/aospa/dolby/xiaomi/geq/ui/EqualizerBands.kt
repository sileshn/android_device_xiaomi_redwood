/*
 * Copyright (C) 2024 Paranoid Android
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi.geq.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun EqualizerBands(viewModel: EqualizerViewModel) {
    val preset by viewModel.preset.collectAsState()
    val bandGains = preset.bandGains

    // Live slider positions in the -1..1 range, so the response curve follows
    // the sliders while they are dragged. Reset whenever the gains change,
    // e.g. when switching presets.
    val positions = remember(bandGains) {
        mutableStateListOf<Float>().apply {
            addAll(bandGains.map { it.gain / 100f })
        }
    }

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            ResponseCurve(
                positions = positions,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            )
            LazyRow(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    BandGainSliderLabels()
                }
                items(bandGains.size) { index ->
                    BandGainSlider(
                        band = bandGains[index].band,
                        position = positions[index],
                        onValueChange = { positions[index] = it },
                        onValueChangeFinished = {
                            viewModel.setGain(index, (positions[index] * 100f).toInt())
                        }
                    )
                }
            }
        }
    }
}
