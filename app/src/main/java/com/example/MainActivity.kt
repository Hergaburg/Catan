package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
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
import com.example.network.GoogleAuthHelper
import com.example.network.configureAppCheck
import com.example.ui.screens.GameScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.theme.HexIslandFrontierTheme
import com.example.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()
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
        viewModel.attachLanContext(context.applicationContext)
        viewModel.attachOnlineContext(context.applicationContext)
        if (Firebase.auth.currentUser == null) {
            GoogleAuthHelper.attemptAutoSignIn(
                context = context,
                scope = this,
                onAuthSuccess = { user ->
                    viewModel.onOnlineAuthStateChanged(user.uid, user.displayName)
                },
                onUnauthenticated = {
                    viewModel.onOnlineAuthStateChanged(null, null)
                }
            )
        }
    }

    // Reactive Firebase Auth state observer — Online Firestore queries only run while signed in
    DisposableEffect(viewModel) {
        val auth = Firebase.auth
        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            viewModel.onOnlineAuthStateChanged(user?.uid, user?.displayName)
        }
        auth.addAuthStateListener(authListener)
        onDispose {
            auth.removeAuthStateListener(authListener)
        }
    }

    // Automatically save active match and sleep audio hardware whenever backgrounded
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    SoundSynthesizer.onAppBackgrounded()
                }
                Lifecycle.Event.ON_STOP -> {
                    viewModel.autoSaveNow()
                }
                Lifecycle.Event.ON_RESUME -> {
                    SoundSynthesizer.onAppForegrounded()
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
