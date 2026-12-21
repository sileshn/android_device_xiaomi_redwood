/*
 * Copyright (C) 2023-24 Paranoid Android
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import co.aospa.dolby.xiaomi.geq.ui.EqualizerViewModel
import co.aospa.dolby.xiaomi.ui.DolbyApp
import co.aospa.dolby.xiaomi.ui.DolbyTheme
import co.aospa.dolby.xiaomi.ui.DolbyViewModel

class DolbyActivity : ComponentActivity() {

    private val viewModel: DolbyViewModel by viewModels()
    private val eqViewModel: EqualizerViewModel by viewModels { EqualizerViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            DolbyTheme {
                DolbyApp(viewModel, eqViewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Settings may have changed while we were away
        viewModel.refresh()
        eqViewModel.reload()
    }
}
