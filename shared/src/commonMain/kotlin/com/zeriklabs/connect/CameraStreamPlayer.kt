package com.zeriklabs.connect

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
expect fun CameraStreamPlayer(
    streamUrl: String,
    modifier: Modifier = Modifier
)
