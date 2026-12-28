package com.itachi.assistant.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.itachi.assistant.core.model.AssistantStatus
import com.itachi.assistant.core.model.AssistantVisualState
import com.itachi.assistant.core.model.AutonomyMode
import com.itachi.assistant.core.model.MemoryCategory
import com.itachi.assistant.core.model.ProviderConfig
import com.itachi.assistant.core.model.ProviderId
import com.itachi.assistant.core.model.TaskState
import com.itachi.assistant.core.model.VoiceLanguage
import com.itachi.assistant.data.db.AuditEventEntity
import com.itachi.assistant.data.db.ChatMessageEntity
import com.itachi.assistant.data.db.MemoryEntity
import com.itachi.assistant.data.db.TaskEntity
import com.itachi.assistant.ui.components.SharinganOrb
import com.itachi.assistant.ui.theme.ItachiColors
import com.itachi.assistant.voice.RecognitionErrorMessages
import com.itachi.assistant.voice.RecognitionFailure
import com.itachi.assistant.voice.SpeechInputManager
import com.itachi.assistant.voice.SpeechOutputManager
import com.itachi.assistant.voice.VoiceOutputEvent
import com.itachi.assistant.voice.VoicePhase
import com.itachi.assistant.voice.VoiceSignal
import com.itachi.assistant.voice.VoiceStateMachine
import com.itachi.assistant.voice.VoiceUiState

private enum class ItachiTab(val label: String, val icon: ImageVector) {
    CHAT("Chat", Icons.Default.ChatBubble),
    MEMORY("Memory", Icons.Default.Memory),
    TASKS("Tasks", Icons.Default.TaskAlt),
    SETTINGS("Settings", Icons.Default.Settings),
    AUDIT("Audit", Icons.Default.Security)
}

@Composable
fun ItachiApp(viewModel: ItachiViewModel) {
    var selectedTabName by rememberSaveable { mutableStateOf(ItachiTab.CHAT.name) }
    val selectedTab = remember(selectedTabName) { ItachiTab.valueOf(selectedTabName) }
    val focusManager = LocalFocusManager.current
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    val visualState by viewModel.visualState.collectAsState()
    val assistantStatus by viewModel.assistantStatus.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val emergencyStopped by viewModel.emergencyStopped.collectAsState()
    val activeProvider by viewModel.activeProviderLabel.collectAsState()

    // Clear input focus on tab change so returning to Chat never auto-opens the keyboard.
    LaunchedEffect(selectedTabName) {
        focusManager.clearFocus(force = true)
    }
    BackHandler(enabled = keyboardVisible) {
        focusManager.clearFocus(force = true)
    }

    val effectiveVisualState = when {
        emergencyStopped -> AssistantVisualState.STOPPED
        visualState == AssistantVisualState.THINKING -> AssistantVisualState.THINKING
        assistantStatus == AssistantStatus.PROCESSING -> AssistantVisualState.PROCESSING
        assistantStatus == AssistantStatus.ERROR -> AssistantVisualState.ERROR
        assistantStatus == AssistantStatus.ONLINE -> AssistantVisualState.ONLINE
        assistantStatus == AssistantStatus.OFFLINE -> AssistantVisualState.OFFLINE
        else -> AssistantVisualState.IDLE
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = ItachiColors.Background,
        topBar = {
            AssistantStatusHeader(
                visualState = effectiveVisualState,
                status = assistantStatus,
                statusMessage = statusMessage,
                activeProvider = activeProvider,
                emergencyStopped = emergencyStopped,
                onToggleEmergencyStop = {
                    if (emergencyStopped) viewModel.resetEmergencyStop()
                    else viewModel.triggerEmergencyStop()
                }
            )
        },
        bottomBar = {
            if (!keyboardVisible) {
                NavigationBar(
                    containerColor = ItachiColors.Surface,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    ItachiTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                focusManager.clearFocus(force = true)
                                selectedTabName = tab.name
                            },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ItachiColors.PurpleSoft,
                                selectedTextColor = ItachiColors.PurpleSoft,
                                indicatorColor = ItachiColors.PurpleAccent.copy(alpha = 0.22f),
                                unselectedIconColor = ItachiColors.TextMuted,
                                unselectedTextColor = ItachiColors.TextMuted
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
        ) {
            Crossfade(
                targetState = selectedTab,
                animationSpec = tween(durationMillis = 180),
                label = "tab_crossfade"
            ) { tab ->
                when (tab) {
                    ItachiTab.CHAT -> ChatScreen(
                        viewModel = viewModel,
                        visualState = effectiveVisualState,
                        status = assistantStatus,
                        statusMessage = statusMessage,
                        emergencyStopped = emergencyStopped,
                        keyboardVisible = keyboardVisible
                    )
                    ItachiTab.MEMORY -> MemoryScreen(viewModel)
                    ItachiTab.TASKS -> TasksScreen(viewModel)
                    ItachiTab.SETTINGS -> SettingsScreen(viewModel)
                    ItachiTab.AUDIT -> AuditScreen(viewModel)
                }
            }
        }
    }
}

@Composable
private fun AssistantStatusHeader(
    visualState: AssistantVisualState,
    status: AssistantStatus,
    statusMessage: String,
    activeProvider: String,
    emergencyStopped: Boolean,
    onToggleEmergencyStop: () -> Unit
) {
    val dotColor = when {
        emergencyStopped -> ItachiColors.Warning
        status == AssistantStatus.ONLINE -> ItachiColors.Success
        status == AssistantStatus.THINKING || status == AssistantStatus.PROCESSING -> ItachiColors.CrimsonGlow
        status == AssistantStatus.ERROR -> ItachiColors.Error
        status == AssistantStatus.OFFLINE -> ItachiColors.Offline
        else -> ItachiColors.PurpleSoft
    }

    Surface(
        color = ItachiColors.Surface,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SharinganOrb(state = visualState, size = 50.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "ITACHI",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ItachiColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (emergencyStopped) "STOPPED" else status.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = dotColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = if (emergencyStopped) "Emergency halt active · requests stopped" else "$activeProvider · $statusMessage",
                        style = MaterialTheme.typography.labelSmall,
                        color = ItachiColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onToggleEmergencyStop,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (emergencyStopped) ItachiColors.Success else ItachiColors.Crimson
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.semantics {
                        contentDescription = if (emergencyStopped) "Resume ITACHI" else "Emergency Stop ITACHI"
                    }
                ) {
                    Icon(
                        imageVector = if (emergencyStopped) Icons.Default.PlayArrow else Icons.Default.Stop,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (emergencyStopped) "Resume" else "Stop",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            HorizontalDivider(color = ItachiColors.Outline.copy(alpha = 0.7f), thickness = 1.dp)
        }
    }
}

@Composable
private fun ChatScreen(
    viewModel: ItachiViewModel,
    visualState: AssistantVisualState,
    status: AssistantStatus,
    statusMessage: String,
    emergencyStopped: Boolean,
    keyboardVisible: Boolean
) {
    val messages by viewModel.messages.collectAsState()
    val language by viewModel.voiceLanguage.collectAsState()
    var input by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val voiceState = remember { mutableStateOf(VoiceUiState()) }
    val currentLanguage by rememberUpdatedState(language)
    var showMicPermissionInfo by remember { mutableStateOf(false) }
    val isBusy = status == AssistantStatus.THINKING || status == AssistantStatus.PROCESSING

    val speechOutput = remember(context, viewModel) {
        SpeechOutputManager(context) { signal ->
            voiceState.value = VoiceStateMachine.reduce(voiceState.value, signal)
        }
    }
    val speechInput = remember(context, viewModel) {
        SpeechInputManager(
            context = context,
            onSignal = { signal -> voiceState.value = VoiceStateMachine.reduce(voiceState.value, signal) },
            onResult = { transcript ->
                voiceState.value = VoiceStateMachine.reduce(voiceState.value, VoiceSignal.Processing)
                viewModel.sendMessage(transcript, speakResponse = true)
            }
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            speechInput.start(currentLanguage)
        } else {
            voiceState.value = VoiceStateMachine.reduce(
                voiceState.value,
                VoiceSignal.Error(RecognitionErrorMessages.messageFor(RecognitionFailure.PERMISSION))
            )
        }
    }

    DisposableEffect(lifecycleOwner, speechInput, speechOutput) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                speechInput.cancel()
                speechOutput.stop()
                voiceState.value = VoiceStateMachine.reduce(voiceState.value, VoiceSignal.Stopped)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            speechInput.release()
            speechOutput.shutdown()
        }
    }

    LaunchedEffect(viewModel, speechOutput, lifecycleOwner) {
        var responseWillSpeak = false
        viewModel.voiceOutputEvents.collect { event ->
            when (event) {
                is VoiceOutputEvent.Speak -> {
                    responseWillSpeak = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) &&
                        speechOutput.speak(event.text, currentLanguage)
                    if (!responseWillSpeak && voiceState.value.phase != VoicePhase.ERROR) {
                        voiceState.value = VoiceStateMachine.reduce(voiceState.value, VoiceSignal.Completed)
                    }
                }
                VoiceOutputEvent.RequestFinished -> {
                    if (!responseWillSpeak && voiceState.value.phase != VoicePhase.ERROR) {
                        voiceState.value = VoiceStateMachine.reduce(voiceState.value, VoiceSignal.Completed)
                    }
                    responseWillSpeak = false
                }
            }
        }
    }

    LaunchedEffect(emergencyStopped) {
        if (emergencyStopped) {
            speechInput.cancel()
            speechOutput.stop()
            voiceState.value = VoiceStateMachine.reduce(voiceState.value, VoiceSignal.Stopped)
        }
    }

    // Keep the latest message visible when messages arrive or the keyboard resizes the view.
    LaunchedEffect(messages.size, keyboardVisible, isBusy) {
        val headerItemCount = 1
        val latestItemIndex = when {
            isBusy -> headerItemCount + messages.size
            messages.isNotEmpty() -> headerItemCount + messages.lastIndex
            else -> 0
        }
        val totalItemCount = headerItemCount + messages.size + if (isBusy) 1 else 0
        listState.animateScrollToItem(latestItemIndex.coerceIn(0, (totalItemCount - 1).coerceAtLeast(0)))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "hero_orb_header") {
                SharinganHeroCard(
                    visualState = visualState,
                    status = status,
                    statusMessage = statusMessage,
                    emergencyStopped = emergencyStopped,
                    compact = keyboardVisible
                )
            }
            items(messages, key = { it.id }) { msg ->
                MessageBubble(msg)
            }
            if (isBusy) {
                item(key = "thinking_indicator") {
                    ThinkingIndicator(status)
                }
            }
        }

        Surface(color = ItachiColors.Graphite) {
            Column {
                HorizontalDivider(color = ItachiColors.Crimson.copy(alpha = 0.22f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = {
                            Text(
                                text = if (emergencyStopped) "Emergency stop active — tap Resume"
                                else "Ask ITACHI or type `remember ...`",
                                color = ItachiColors.TextMuted
                            )
                        },
                        modifier = Modifier.weight(1f),
                        singleLine = false,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        colors = itachiTextFieldColors()
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    val canStartVoice = !isBusy && !emergencyStopped && voiceState.value.phase != VoicePhase.PROCESSING
                    IconButton(
                        onClick = {
                            when (voiceState.value.phase) {
                                VoicePhase.LISTENING -> speechInput.cancel()
                                VoicePhase.SPEAKING -> speechOutput.stop()
                                else -> {
                                    if (!canStartVoice) return@IconButton
                                    focusManager.clearFocus(force = true)
                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                        speechInput.start(currentLanguage)
                                    } else {
                                        showMicPermissionInfo = true
                                    }
                                }
                            }
                        },
                        enabled = voiceState.value.phase == VoicePhase.LISTENING ||
                            voiceState.value.phase == VoicePhase.SPEAKING || canStartVoice,
                        modifier = Modifier
                            .size(46.dp)
                            .semantics {
                                contentDescription = when (voiceState.value.phase) {
                                    VoicePhase.LISTENING -> "Stop listening"
                                    VoicePhase.SPEAKING -> "Stop speaking"
                                    VoicePhase.PROCESSING -> "Processing voice message"
                                    else -> "Start voice input"
                                }
                            }
                    ) {
                        Icon(
                            imageVector = if (voiceState.value.phase == VoicePhase.LISTENING) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = null,
                            tint = if (voiceState.value.phase == VoicePhase.LISTENING) ItachiColors.CrimsonGlow else ItachiColors.PurpleSoft
                        )
                    }
                    val canSend = input.isNotBlank() && !isBusy && !emergencyStopped
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                if (canSend) {
                                    Brush.linearGradient(
                                        listOf(ItachiColors.Crimson, ItachiColors.CrimsonDark)
                                    )
                                } else {
                                    Brush.linearGradient(
                                        listOf(ItachiColors.SurfaceVariant, ItachiColors.SurfaceVariant)
                                    )
                                }
                            )
                            .semantics { contentDescription = "Send message" }
                    ) {
                        IconButton(
                            onClick = {
                                val toSend = input.trim()
                                if (toSend.isNotEmpty()) {
                                    input = ""
                                    focusManager.clearFocus(force = true)
                                    viewModel.sendMessage(toSend)
                                }
                            },
                            enabled = canSend
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                tint = if (canSend) Color.White else ItachiColors.TextMuted,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
                if (voiceState.value.phase != VoicePhase.IDLE) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                            .semantics { contentDescription = voiceStatusLabel(voiceState.value) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (voiceState.value.phase == VoicePhase.LISTENING || voiceState.value.phase == VoicePhase.PROCESSING) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                color = if (voiceState.value.phase == VoicePhase.LISTENING) ItachiColors.CrimsonGlow else ItachiColors.PurpleSoft,
                                strokeWidth = 2.dp
                            )
                        }
                        Text(
                            text = voiceStatusLabel(voiceState.value),
                            color = if (voiceState.value.phase == VoicePhase.ERROR) ItachiColors.Error else ItachiColors.TextMuted,
                            style = MaterialTheme.typography.labelMedium
                        )
                        if (voiceState.value.phase == VoicePhase.SPEAKING) {
                            IconButton(
                                onClick = { speechOutput.stop() },
                                modifier = Modifier
                                    .size(32.dp)
                                    .semantics { contentDescription = "Stop speaking" }
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = null, tint = ItachiColors.CrimsonGlow)
                            }
                        }
                    }
                }
                Text(
                    text = "Tap the mic to speak. Android speech services may process audio using their network service.",
                    color = ItachiColors.TextMuted,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 7.dp)
                )
            }
        }
    }

    if (showMicPermissionInfo) {
        AlertDialog(
            onDismissRequest = { showMicPermissionInfo = false },
            title = { Text("Allow voice input?") },
            text = {
                Text("ITACHI uses the microphone only after you tap the mic. Audio is handled by Android's installed speech service, which may use its network service. ITACHI does not save microphone recordings. Text chat works without this permission.")
            },
            confirmButton = {
                Button(onClick = {
                    showMicPermissionInfo = false
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { showMicPermissionInfo = false }) { Text("Not now") }
            },
            containerColor = ItachiColors.Surface,
            titleContentColor = ItachiColors.TextPrimary,
            textContentColor = ItachiColors.TextSecondary
        )
    }
}

private fun voiceStatusLabel(state: VoiceUiState): String = when (state.phase) {
    VoicePhase.IDLE -> "Voice idle"
    VoicePhase.LISTENING -> "Listening · tap the microphone to stop"
    VoicePhase.PROCESSING -> "Processing voice message"
    VoicePhase.SPEAKING -> "ITACHI is speaking · tap stop to interrupt"
    VoicePhase.ERROR -> state.message ?: "Voice unavailable · text chat is still available"
}

@Composable
private fun SharinganHeroCard(
    visualState: AssistantVisualState,
    status: AssistantStatus,
    statusMessage: String,
    emergencyStopped: Boolean,
    compact: Boolean = false
) {
    val statusTint = when {
        emergencyStopped -> ItachiColors.Warning
        status == AssistantStatus.ONLINE -> ItachiColors.Success
        status == AssistantStatus.ERROR -> ItachiColors.Error
        status == AssistantStatus.THINKING || status == AssistantStatus.PROCESSING -> ItachiColors.CrimsonGlow
        else -> ItachiColors.PurpleSoft
    }
    val orbSize = if (compact) 72.dp else 132.dp

    Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, statusTint.copy(alpha = 0.35f)),
        colors = CardDefaults.cardColors(containerColor = ItachiColors.Surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            statusTint.copy(alpha = if (compact) 0.08f else 0.16f),
                            ItachiColors.Crimson.copy(alpha = 0.05f),
                            ItachiColors.Surface
                        )
                    )
                )
                .padding(vertical = if (compact) 10.dp else 20.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.Center) {
                    // Outer thin orbital rings for depth — static, zero extra recomposition cost.
                    Box(
                        modifier = Modifier
                            .size(orbSize + 22.dp)
                            .clip(CircleShape)
                            .border(BorderStroke(1.dp, ItachiColors.PurpleAccent.copy(alpha = 0.30f)), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(orbSize + 10.dp)
                            .clip(CircleShape)
                            .border(BorderStroke(1.dp, ItachiColors.Crimson.copy(alpha = 0.30f)), CircleShape)
                    )
                    SharinganOrb(state = visualState, size = orbSize)
                }
                Spacer(modifier = Modifier.height(if (compact) 6.dp else 12.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(statusTint.copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (emergencyStopped) "SYSTEM HALTED" else status.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = statusTint,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (!compact) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = ItachiColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "SHARINGAN · OFFLINE READY · REMOTE OPT-IN",
                        style = MaterialTheme.typography.labelSmall,
                        color = ItachiColors.TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(msg: ChatMessageEntity) {
    val isUser = msg.role == "user"
    val accent = if (isUser) ItachiColors.CrimsonGlow else ItachiColors.PurpleSoft
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(0.92f),
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isUser) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(ItachiColors.Crimson.copy(alpha = 0.20f))
                        .border(1.dp, ItachiColors.Crimson.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ItachiColors.CrimsonGlow))
                }
                Spacer(modifier = Modifier.width(8.dp))
            }
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isUser) ItachiColors.CrimsonDark.copy(alpha = 0.42f) else ItachiColors.CardElevated
                ),
                border = BorderStroke(
                    1.dp,
                    if (isUser) ItachiColors.Crimson.copy(alpha = 0.60f) else ItachiColors.Outline
                ),
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (isUser) 16.dp else 4.dp,
                    bottomEnd = if (isUser) 4.dp else 16.dp
                ),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                    Text(
                        text = msg.content,
                        color = ItachiColors.TextPrimary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(7.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(accent))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${msg.provider} · ${formatShortTime(msg.createdAtIso)}",
                            color = ItachiColors.TextMuted,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

private fun formatShortTime(iso: String): String = runCatching {
    val dt = java.time.Instant.parse(iso).atZone(java.time.ZoneId.systemDefault())
    "%02d:%02d".format(dt.hour, dt.minute)
}.getOrDefault(iso.take(16))

@Composable
private fun ThinkingIndicator(status: AssistantStatus) {
    val pulse = rememberInfiniteTransition(label = "thinking_pulse")
    val alpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "thinking_alpha"
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = ItachiColors.CardElevated),
        border = BorderStroke(1.dp, ItachiColors.Crimson.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = ItachiColors.CrimsonGlow
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "${status.name.lowercase().replaceFirstChar { it.uppercase() }}…",
                style = MaterialTheme.typography.bodySmall,
                color = ItachiColors.TextSecondary.copy(alpha = alpha)
            )
        }
    }
}

@Composable
private fun MemoryScreen(viewModel: ItachiViewModel) {
    val memories by viewModel.memories.collectAsState()
    var newNote by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Personal Memory", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            StatusPill("${memories.size} SAVED", ItachiColors.PurpleSoft)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Stored locally in Room database. Persists across app restarts.",
            style = MaterialTheme.typography.bodySmall,
            color = ItachiColors.TextSecondary
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newNote,
                onValueChange = { newNote = it },
                label = { Text("Save a new memory") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = itachiTextFieldColors()
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    val trimmed = newNote.trim()
                    if (trimmed.isNotEmpty()) {
                        viewModel.addMemory(trimmed, MemoryCategory.NOTE)
                        newNote = ""
                    }
                },
                enabled = newNote.isNotBlank(),
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (newNote.isNotBlank()) ItachiColors.Crimson else ItachiColors.SurfaceVariant)
                    .semantics { contentDescription = "Save memory" }
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        if (memories.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.Memory,
                title = "No memories saved yet",
                description = "Add a note above or type `remember <fact>` in Chat. Memories remain available after restarting ITACHI."
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(memories, key = { it.id }) { mem ->
                    MemoryCard(mem, onDelete = { viewModel.deleteMemory(mem.id) })
                }
            }
        }
    }
}

@Composable
private fun MemoryCard(mem: MemoryEntity, onDelete: () -> Unit) {
    val categoryColor = when (mem.category) {
        MemoryCategory.PREFERENCE.name -> ItachiColors.PurpleSoft
        MemoryCategory.DECISION.name -> ItachiColors.CrimsonGlow
        MemoryCategory.COMMITMENT.name -> ItachiColors.Success
        else -> ItachiColors.TextSecondary
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = ItachiColors.CardElevated),
        border = BorderStroke(1.dp, itachiCardBorder()),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(categoryColor)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                StatusPill(mem.category, categoryColor)
                Spacer(modifier = Modifier.height(6.dp))
                Text(mem.text, style = MaterialTheme.typography.bodyMedium, color = ItachiColors.TextPrimary)
                Spacer(modifier = Modifier.height(5.dp))
                Text(formatShortTime(mem.updatedAtIso), style = MaterialTheme.typography.labelSmall, color = ItachiColors.TextMuted)
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.semantics { contentDescription = "Delete memory" }
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = ItachiColors.TextMuted)
            }
        }
    }
}

private fun itachiCardBorder() = ItachiColors.Outline.copy(alpha = 0.9f)

@Composable
private fun TasksScreen(viewModel: ItachiViewModel) {
    val tasks by viewModel.tasks.collectAsState()
    var newTask by rememberSaveable { mutableStateOf("") }

    val pendingTasks = remember(tasks) { tasks.filter { it.state != TaskState.SUCCEEDED.name } }
    val completedTasks = remember(tasks) { tasks.filter { it.state == TaskState.SUCCEEDED.name } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Tasks", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            StatusPill("${pendingTasks.size} PENDING", ItachiColors.CrimsonGlow)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Saved locally in Room database. Pending and completed tasks persist across restarts.",
            style = MaterialTheme.typography.bodySmall,
            color = ItachiColors.TextSecondary
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newTask,
                onValueChange = { newTask = it },
                label = { Text("Add a new task") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = itachiTextFieldColors()
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    val trimmed = newTask.trim()
                    if (trimmed.isNotEmpty()) {
                        viewModel.addTask(trimmed)
                        newTask = ""
                    }
                },
                enabled = newTask.isNotBlank(),
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (newTask.isNotBlank()) ItachiColors.Crimson else ItachiColors.SurfaceVariant)
                    .semantics { contentDescription = "Add task" }
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        if (tasks.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.TaskAlt,
                title = "No tasks yet",
                description = "Add a task above or type `add task <title>` in Chat to start tracking your work."
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (pendingTasks.isNotEmpty()) {
                    item(key = "header_pending") {
                        Text(
                            text = "PENDING (${pendingTasks.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = ItachiColors.PurpleSoft,
                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                        )
                    }
                    items(pendingTasks, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            onToggle = { viewModel.toggleTaskDone(task) },
                            onDelete = { viewModel.deleteTask(task.id) }
                        )
                    }
                }
                if (completedTasks.isNotEmpty()) {
                    item(key = "header_completed") {
                        Text(
                            text = "COMPLETED (${completedTasks.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = ItachiColors.Success,
                            modifier = Modifier.padding(top = 12.dp, bottom = 2.dp)
                        )
                    }
                    items(completedTasks, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            onToggle = { viewModel.toggleTaskDone(task) },
                            onDelete = { viewModel.deleteTask(task.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskCard(task: TaskEntity, onToggle: () -> Unit, onDelete: () -> Unit) {
    val done = task.state == TaskState.SUCCEEDED.name
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (done) ItachiColors.Surface else ItachiColors.CardElevated
        ),
        border = BorderStroke(
            1.dp,
            if (done) ItachiColors.Success.copy(alpha = 0.35f) else ItachiColors.Crimson.copy(alpha = 0.30f)
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier.semantics {
                    contentDescription = if (done) "Mark task pending" else "Mark task completed"
                }
            ) {
                Icon(
                    imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (done) ItachiColors.Success else ItachiColors.CrimsonGlow
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    color = if (done) ItachiColors.TextMuted else ItachiColors.TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    textDecoration = if (done) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                )
                Spacer(modifier = Modifier.height(4.dp))
                StatusPill(
                    label = if (done) "COMPLETED" else "PENDING · ${task.priority}",
                    color = if (done) ItachiColors.Success else ItachiColors.PurpleSoft
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.semantics { contentDescription = "Delete task" }
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = ItachiColors.TextMuted)
            }
        }
    }
}

@Composable
private fun SettingsScreen(viewModel: ItachiViewModel) {
    val configs by viewModel.providerConfigs.collectAsState()
    val autonomyMode by viewModel.autonomyMode.collectAsState()
    val language by viewModel.voiceLanguage.collectAsState()
    val auditEvents by viewModel.auditEvents.collectAsState()

    val latestProviderErrors = remember(auditEvents) {
        auditEvents
            .filter { it.action == "provider.fallback" && it.result == "FAILED" }
            .associate { it.target to it.evidence }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Settings & Security", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            StatusPill("REMOTE OFF BY DEFAULT", ItachiColors.Warning)
        }
        Text(
            "Keys are stored with Android Keystore-backed encryption. ITACHI restricts model IDs and has no paid-model fallback, but it cannot inspect or control provider account billing. Keep remote providers disabled unless you have verified a no-cost account setup.",
            style = MaterialTheme.typography.bodySmall,
            color = ItachiColors.TextSecondary
        )

        Text("Language", style = MaterialTheme.typography.titleSmall, color = ItachiColors.TextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VoiceLanguage.entries.forEach { lang ->
                FilterChip(
                    selected = language == lang,
                    onClick = { viewModel.setVoiceLanguage(lang) },
                    label = { Text(lang.name) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ItachiColors.PurpleAccent.copy(alpha = 0.25f),
                        selectedLabelColor = ItachiColors.PurpleSoft
                    )
                )
            }
        }

        Text("Autonomy Mode", style = MaterialTheme.typography.titleSmall, color = ItachiColors.TextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AutonomyMode.entries.forEach { mode ->
                FilterChip(
                    selected = autonomyMode == mode,
                    onClick = { viewModel.setAutonomyMode(mode) },
                    label = { Text(mode.name) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ItachiColors.PurpleAccent.copy(alpha = 0.25f),
                        selectedLabelColor = ItachiColors.PurpleSoft
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "AI Providers · explicit remote opt-in",
            style = MaterialTheme.typography.titleSmall,
            color = ItachiColors.TextPrimary
        )
        listOf(ProviderId.GEMINI, ProviderId.GROQ, ProviderId.OPENROUTER).forEach { id ->
            val current = configs[id] ?: return@forEach
            ProviderConfigCard(
                config = current,
                lastError = latestProviderErrors[id.name],
                onSave = { viewModel.saveProviderConfig(it) }
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun ProviderConfigCard(
    config: ProviderConfig,
    lastError: String?,
    onSave: (ProviderConfig) -> Unit
) {
    var apiKey by remember(config.providerId) { mutableStateOf(config.apiKey) }
    var enabled by remember(config.providerId) { mutableStateOf(config.enabled) }
    var freeConfirmed by remember(config.providerId) { mutableStateOf(config.freeTierConfirmed) }

    val (statusLabel, statusColor) = when {
        !config.enabled -> "Disabled" to ItachiColors.Offline
        config.apiKey.isBlank() || !config.freeTierConfirmed -> "Not configured" to ItachiColors.Warning
        lastError != null -> "Error" to ItachiColors.Error
        else -> "Configured · not checked" to ItachiColors.Success
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = ItachiColors.CardElevated),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.42f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        config.providerId.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = ItachiColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    StatusPill(statusLabel.uppercase(), statusColor)
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = ItachiColors.Crimson,
                        checkedThumbColor = Color.White
                    ),
                    modifier = Modifier.semantics {
                        contentDescription = "Enable ${config.providerId.displayName}"
                    }
                )
            }
            if (lastError != null && config.enabled && config.apiKey.isNotBlank()) {
                Text(
                    text = "Last error: ${lastError.take(140)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ItachiColors.Error
                )
            }
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("API Key (encrypted on device)") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = itachiTextFieldColors()
            )
            Text(
                text = "Approved model · ${config.model}",
                style = MaterialTheme.typography.bodySmall,
                color = ItachiColors.TextSecondary
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = freeConfirmed,
                    onCheckedChange = { freeConfirmed = it },
                    colors = CheckboxDefaults.colors(checkedColor = ItachiColors.Crimson)
                )
                Text(
                    "I attest this account is using the provider's free tier",
                    style = MaterialTheme.typography.bodySmall,
                    color = ItachiColors.TextSecondary
                )
            }
            Text(
                "This is your explicit attestation, not a billing lock. ITACHI cannot verify account tier, credits, pricing changes, or charges. Leave this unchecked if you are unsure.",
                style = MaterialTheme.typography.labelSmall,
                color = ItachiColors.Warning
            )
            Button(
                onClick = {
                    onSave(
                        config.copy(
                            apiKey = apiKey,
                            model = config.model,
                            enabled = enabled,
                            freeTierConfirmed = freeConfirmed
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ItachiColors.Crimson),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Save ${config.providerId.name}")
            }
        }
    }
}

@Composable
private fun AuditScreen(viewModel: ItachiViewModel) {
    val events by viewModel.auditEvents.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Safety Audit Log", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            StatusPill("${events.size} EVENTS", ItachiColors.PurpleSoft)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Records provider routing, fallbacks, Guardian blocks, and local actions.",
            style = MaterialTheme.typography.bodySmall,
            color = ItachiColors.TextSecondary
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (events.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.Security,
                title = "No audit events yet",
                description = "Safety decisions, provider fallbacks, and memory/task actions will appear here automatically."
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(events, key = { it.id }) { ev ->
                    AuditCard(ev)
                }
            }
        }
    }
}

@Composable
private fun AuditCard(ev: AuditEventEntity) {
    val badgeColor: Color = when (ev.result) {
        "SUCCESS" -> ItachiColors.Success
        "BLOCKED" -> ItachiColors.Warning
        "DENIED" -> ItachiColors.CrimsonGlow
        "FAILED" -> ItachiColors.Error
        "APPROVAL_REQUESTED" -> ItachiColors.PurpleSoft
        else -> ItachiColors.TextSecondary
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = ItachiColors.CardElevated),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.42f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    ev.action,
                    color = ItachiColors.TextPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(ev.result, badgeColor)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(ev.evidence, color = ItachiColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "${formatAuditTimestamp(ev.createdAtIso)} · ${ev.target}",
                color = ItachiColors.TextMuted,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ItachiColors.Surface),
        border = BorderStroke(1.dp, ItachiColors.Outline),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ItachiColors.PurpleSoft,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = ItachiColors.TextPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(description, style = MaterialTheme.typography.bodySmall, color = ItachiColors.TextSecondary)
        }
    }
}

private fun formatAuditTimestamp(iso: String): String = runCatching {
    val dt = java.time.Instant.parse(iso).atZone(java.time.ZoneId.systemDefault())
    "%02d %b %02d:%02d".format(dt.dayOfMonth, dt.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }, dt.hour, dt.minute)
}.getOrDefault(iso.take(19))

@Composable
private fun StatusPill(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun itachiTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ItachiColors.CrimsonGlow,
    unfocusedBorderColor = ItachiColors.Outline,
    focusedLabelColor = ItachiColors.CrimsonGlow,
    unfocusedLabelColor = ItachiColors.TextMuted,
    cursorColor = ItachiColors.CrimsonGlow,
    focusedTextColor = ItachiColors.TextPrimary,
    unfocusedTextColor = ItachiColors.TextPrimary
)
