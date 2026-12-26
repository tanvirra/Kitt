package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.configureAppCheck
import com.example.core.signOutPilot
import com.example.data.KittCloudRepository
import com.example.ui.KittViewModel
import com.example.ui.components.KittAuthScreen
import com.example.ui.components.KittHudScreen
import com.example.ui.theme.KittVoiceboxTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI, ViewModels, or AI calls
        configureAppCheck(this, intent)

        // STEP 2: Full-bleed edge-to-edge pitch-black cockpit bars
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            KittVoiceboxTheme {
                KittAppRoot()
            }
        }
    }
}

@Composable
private fun KittAppRoot() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        KittAuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            AuthenticatedKittCockpit(user = user)
        }
    }
}

@Composable
private fun AuthenticatedKittCockpit(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: KittViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                KittViewModel(
                    appContext = appCtx,
                    userId = user.uid,
                    userDisplayName = user.displayName,
                    userEmail = user.email,
                    cloudRepository = KittCloudRepository(appCtx)
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onMicPermissionChanged(granted)
        if (granted) {
            viewModel.onTalkPressed()
        }
    }

    LaunchedEffect(Unit) {
        val alreadyGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onMicPermissionChanged(alreadyGranted)
    }

    KittHudScreen(
        uiState = uiState,
        onIgnitionClick = viewModel::onIgnitionToggle,
        onSwitchTap = viewModel::onDashboardSwitchTap,
        onTalkClick = {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.onTalkPressed()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        onHandsFreeToggle = {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (!uiState.settings.isHandsFree && !granted) {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
            viewModel.toggleHandsFree()
        },
        onMuteToggle = viewModel::toggleMute,
        onOpenConfig = { viewModel.setConfigSheetVisible(true) },
        onOpenLog = { viewModel.setLogSheetVisible(true) },
        onSignOut = {
            viewModel.setConfigSheetVisible(false)
            viewModel.detachCloudListenersBeforeSignOut()
            signOutPilot(credentialManager = credentialManager, scope = scope)
        },
        onCommandDraftChange = viewModel::onCommandDraftChange,
        onSendCommand = viewModel::submitDraftCommand,
        onDismissConfig = { viewModel.setConfigSheetVisible(false) },
        onDismissLog = { viewModel.setLogSheetVisible(false) },
        onCallsignChange = viewModel::setCallsign,
        onPersonalityChange = viewModel::setPersonalityMode,
        onProviderChange = viewModel::setProvider,
        onSystemPromptChange = viewModel::setSystemPrompt,
        onRestorePrompt = viewModel::restoreDefaultPrompt,
        onSensitivityChange = viewModel::setSensitivity,
        onNoiseGateChange = viewModel::setNoiseGate,
        onTtsPitchChange = viewModel::setTtsPitch,
        onTtsRateChange = viewModel::setTtsRate,
        onVoiceChange = viewModel::setSelectedVoice,
        onScanlinesChange = viewModel::setScanlinesEnabled,
        onSoundFxChange = viewModel::setSoundFxEnabled,
        onClearTranscript = viewModel::clearTranscript
    )
}
