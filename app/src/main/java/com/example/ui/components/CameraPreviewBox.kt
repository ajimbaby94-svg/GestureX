package com.example.ui.components

import androidx.camera.core.Preview
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
fun CameraPreviewBox(
    cameraGranted: Boolean,
    onAttachPreview: (Preview.SurfaceProvider, LifecycleOwner) -> Unit,
    onDetachPreview: (LifecycleOwner) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FIT_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(cameraGranted, lifecycleOwner) {
        if (cameraGranted) {
            onAttachPreview(previewView.surfaceProvider, lifecycleOwner)
        }
        onDispose {
            onDetachPreview(lifecycleOwner)
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}
