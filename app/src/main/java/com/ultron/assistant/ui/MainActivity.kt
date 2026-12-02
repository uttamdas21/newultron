package com.ultron.assistant.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.ultron.assistant.UltronApplication
import com.ultron.assistant.model.LocalizedStrings
import com.ultron.assistant.model.NavTab
import com.ultron.assistant.ui.components.ActionConfirmationDialog
import com.ultron.assistant.ui.components.UltronBottomBar
import com.ultron.assistant.ui.screens.ChatScreen
import com.ultron.assistant.ui.screens.HomeHudScreen
import com.ultron.assistant.ui.screens.LiveScreen
import com.ultron.assistant.ui.screens.MemoryScreen
import com.ultron.assistant.ui.screens.MoreScreen
import com.ultron.assistant.ui.screens.SkillsScreen
import com.ultron.assistant.ui.screens.UltronModalSheets
import com.ultron.assistant.ui.theme.HudBgBottom
import com.ultron.assistant.ui.theme.HudBgMid
import com.ultron.assistant.ui.theme.HudBgTop
import com.ultron.assistant.ui.theme.UltronTheme

class MainActivity : ComponentActivity() {

    private val viewModel: UltronViewModel by viewModels {
        val app = application as UltronApplication
        UltronViewModel.provideFactory(app.container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)

        setContent {
            UltronTheme {
                UltronAppRoot(
                    viewModel = viewModel,
                    onOpenNotificationAccess = { openNotificationListenerSettings() },
                    onOpenOverlaySettings = { openOverlaySettings() },
                    onOpenAppSettings = { openAppDetailsSettings() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissionsAndTelemetry()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val cmd = intent?.getStringExtra("extra_command")?.trim()
        if (!cmd.isNullOrBlank()) {
            viewModel.sendCommand(cmd)
        }
    }

    private fun openNotificationListenerSettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }

    private fun openOverlaySettings() {
        runCatching {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        }
    }

    private fun openAppDetailsSettings() {
        runCatching {
            startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:$packageName")
                )
            )
        }
    }
}

@Composable
private fun UltronAppRoot(
    viewModel: UltronViewModel,
    onOpenNotificationAccess: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val apiSettings by viewModel.apiSettings.collectAsState()
    val strings = LocalizedStrings.forLanguage(state.selectedLanguage)

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissionsAndTelemetry()
    }

    fun requestAllRuntimePermissions() {
        val perms = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.SEND_SMS,
            Manifest.permission.READ_SMS,
            Manifest.permission.CAMERA
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms += Manifest.permission.POST_NOTIFICATIONS
        }
        permissionsLauncher.launch(perms.toTypedArray())
    }

    LaunchedEffect(Unit) {
        if (!state.permissions.recordAudio) {
            requestAllRuntimePermissions()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(HudBgTop, HudBgMid, HudBgBottom)
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                UltronBottomBar(
                    activeTab = state.activeTab,
                    phase = state.phase,
                    strings = strings,
                    onSelectTab = { viewModel.selectTab(it) },
                    onMicClick = {
                        if (!state.permissions.recordAudio) {
                            requestAllRuntimePermissions()
                        } else {
                            viewModel.onMicPressed()
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (state.activeTab) {
                    NavTab.HOME -> HomeHudScreen(
                        state = state,
                        strings = strings,
                        greetingText = viewModel.contextualGreeting(),
                        networkDisplay = viewModel.localizedNetworkLabel(),
                        onCycleLanguage = { viewModel.cycleLanguage() },
                        onCoreClick = {
                            if (!state.permissions.recordAudio) {
                                requestAllRuntimePermissions()
                            } else {
                                viewModel.onMicPressed()
                            }
                        },
                        onToggleLiveMode = {
                            if (!state.permissions.recordAudio) {
                                requestAllRuntimePermissions()
                            } else {
                                viewModel.toggleLiveMode()
                            }
                        },
                        onToggleHandsFree = { viewModel.toggleHandsFreeMode() },
                        onSelectSheet = { viewModel.openSheet(it) },
                        onOpenTab = { viewModel.selectTab(it) }
                    )

                    NavTab.CHAT -> ChatScreen(
                        state = state,
                        strings = strings,
                        onSendText = { viewModel.sendCommand(it) },
                        onVoiceTap = {
                            if (!state.permissions.recordAudio) {
                                requestAllRuntimePermissions()
                            } else {
                                viewModel.onMicPressed()
                            }
                        },
                        onClearChat = { viewModel.clearChatHistory() }
                    )

                    NavTab.MEMORY -> MemoryScreen(
                        state = state,
                        strings = strings,
                        onAddFact = { k, v -> viewModel.addMemoryFact(k, v) },
                        onDeleteFact = { id -> viewModel.deleteMemoryFact(id) }
                    )

                    NavTab.LIVE -> LiveScreen(
                        state = state,
                        strings = strings,
                        onToggleLiveMode = {
                            if (!state.permissions.recordAudio) {
                                requestAllRuntimePermissions()
                            } else {
                                viewModel.toggleLiveMode()
                            }
                        },
                        onToggleHandsFree = { viewModel.toggleHandsFreeMode() },
                        onCoreTap = {
                            if (!state.permissions.recordAudio) {
                                requestAllRuntimePermissions()
                            } else {
                                viewModel.onMicPressed()
                            }
                        }
                    )

                    NavTab.SKILLS -> SkillsScreen(
                        state = state,
                        strings = strings,
                        onTryExample = { example ->
                            viewModel.selectTab(NavTab.CHAT)
                            viewModel.sendCommand(example)
                        }
                    )

                    NavTab.MORE -> MoreScreen(
                        state = state,
                        apiSettings = apiSettings,
                        strings = strings,
                        onSelectLanguage = { viewModel.setLanguage(it) },
                        onSelectProvider = { viewModel.setProvider(it) },
                        onSelectTtsMode = { viewModel.setTtsMode(it) },
                        onSaveApiSettings = { viewModel.saveApiSettings(it) },
                        onToggleConfirmCallSms = { viewModel.setConfirmBeforeCallSms(it) },
                        onToggleMacroDroidHook = { viewModel.setMacroDroidHookEnabled(it) },
                        onRequestRuntimePermissions = { requestAllRuntimePermissions() },
                        onOpenNotificationAccess = onOpenNotificationAccess,
                        onOpenOverlaySettings = onOpenOverlaySettings,
                        onOpenAppSettings = onOpenAppSettings
                    )
                }
            }
        }

        UltronModalSheets(
            state = state,
            strings = strings,
            networkDisplay = viewModel.localizedNetworkLabel(),
            onDismiss = { viewModel.closeSheet() },
            onExecuteQuickCommand = { cmd -> viewModel.sendCommand(cmd) },
            onRunRoutine = { routine -> viewModel.runRoutine(routine) },
            onAddRoutine = { name, trigger, steps -> viewModel.addRoutine(name, trigger, steps) },
            onDeleteRoutine = { id -> viewModel.deleteRoutine(id) },
            onRefreshSituation = { viewModel.refreshSituationAnalysis() }
        )

        state.pendingConfirmation?.let { pending ->
            ActionConfirmationDialog(
                confirmation = pending,
                strings = strings,
                onConfirm = { viewModel.confirmPendingAction() },
                onDismiss = { viewModel.dismissPendingConfirmation() }
            )
        }
    }
}
