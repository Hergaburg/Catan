package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.SoundSynthesizer
import com.example.ui.screens.GameScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.theme.HexIslandFrontierTheme
import com.example.viewmodel.GameViewModel
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            HexIslandFrontierTheme {
                HexIslandFrontierApp()
            }
        }
    }
}

@Composable
fun HexIslandFrontierApp(
    viewModel: GameViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(context) {
        viewModel.attachSaveStore(File(context.filesDir, "catan_saves"))
        viewModel.attachLanContext(context)
    }

    // Automatically save active match and sleep audio hardware whenever backgrounded
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    SoundSynthesizer.onAppBackgrounded()
                    viewModel.autoSaveNow()
                }
                Lifecycle.Event.ON_RESUME -> {
                    SoundSynthesizer.onAppForegrounded()
                    viewModel.onAppForegrounded()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Crossfade(
        targetState = state.isInGame,
        modifier = Modifier.fillMaxSize(),
        label = "screen_crossfade"
    ) { inGame ->
        if (inGame) {
            GameScreen(state = state, viewModel = viewModel)
        } else {
            SetupScreen(state = state, viewModel = viewModel)
        }
    }
}
