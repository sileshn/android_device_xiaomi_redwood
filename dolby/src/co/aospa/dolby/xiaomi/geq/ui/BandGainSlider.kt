/*
 * Copyright (C) 2024 Paranoid Android
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi.geq.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun BandGainSlider(
    band: Int,
    position: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    // Gain range is of -1->1 in UI, -100->100 in backend, but actually is -10->10 dB.
    val isFlat = position == 0f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 2.dp)
    ) {
        // Current gain, highlighted when the band is boosted or cut
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isFlat) {
                Color.Transparent
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
            contentColor = if (isFlat) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            }
        ) {
            SliderText(
                text = "%+.1f".format(position * 10f).replace("+0.0", "0"),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        Slider(
            value = position,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = -1f..1f,
            modifier = Modifier
                .graphicsLayer {
                    rotationZ = 270f
                    transformOrigin = TransformOrigin(0f, 0f)
                }
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(
                        Constraints(
                            minWidth = constraints.minHeight,
                            maxWidth = constraints.maxHeight,
                            minHeight = constraints.minWidth,
                            maxHeight = constraints.maxHeight,
                        )
                    )
                    layout(placeable.height, placeable.width) {
                        placeable.place(-placeable.width, 0)
                    }
                }
                // horizontal and vertical dimensions are inverted due to rotation
                .width(200.dp)
                .height(40.dp)
                .padding(8.dp)
        )
        SliderText(
            text = if (band >= 1000) "${band / 1000}k" else "$band",
            modifier = Modifier.padding(top = 2.dp),
            bold = true
        )
    }
}

@Composable
fun SliderText(
    text: String,
    modifier: Modifier = Modifier,
    bold: Boolean = false
) {
    Text(
        text = text,
        modifier = modifier,
        fontSize = 12.sp,
        fontWeight = if (bold) FontWeight.Medium else FontWeight.Normal
    )
}
