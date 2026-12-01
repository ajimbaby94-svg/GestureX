package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.navigation.GestureXRootScaffold
import com.example.ui.theme.GestureXTheme
import com.example.ui.viewmodel.GestureViewModel

class MainActivity : ComponentActivity() {

    private val gestureViewModel: GestureViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GestureXTheme {
                GestureXRootScaffold(viewModel = gestureViewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        gestureViewModel.refreshSystemStates()
    }
}
