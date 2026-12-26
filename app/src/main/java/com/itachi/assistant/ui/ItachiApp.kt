package com.itachi.assistant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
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

private enum class ItachiTab(val label: String, val icon: ImageVector) {
    CHAT("Chat", Icons.Default.ChatBubble),
    MEMORY("Memory", Icons.Default.Memory),
    TASKS("Tasks", Icons.Default.TaskAlt),
    SETTINGS("Settings", Icons.Default.Settings),
    AUDIT("Audit", Icons.Default.Security)
}

@Composable
fun ItachiApp(viewModel: ItachiViewModel) {
    var selectedTab by remember { mutableStateOf(ItachiTab.CHAT) }
    val visualState by viewModel.visualState.collectAsState()
    val emergencyStopped by viewModel.emergencyStopped.collectAsState()
    val activeProvider by viewModel.activeProviderLabel.collectAsState()

    Scaffold(
        containerColor = ItachiColors.Background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ItachiColors.Surface)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SharinganOrb(state = visualState, size = 44.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ITACHI",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ItachiColors.TextPrimary
                    )
                    Text(
                        text = if (emergencyStopped) "STOPPED · Emergency Halt" else "${visualState.name} · $activeProvider",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (emergencyStopped) ItachiColors.Warning else ItachiColors.TextSecondary,
                        maxLines = 1
                    )
                }
                Button(
                    onClick = {
                        if (emergencyStopped) viewModel.resetEmergencyStop()
                        else viewModel.triggerEmergencyStop()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (emergencyStopped) ItachiColors.Success else ItachiColors.Crimson
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = if (emergencyStopped) Icons.Default.PlayArrow else Icons.Default.Stop,
                        contentDescription = if (emergencyStopped) "Resume" else "Emergency Stop"
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (emergencyStopped) "Resume" else "Stop")
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = ItachiColors.Surface) {
                ItachiTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                ItachiTab.CHAT -> ChatScreen(viewModel)
                ItachiTab.MEMORY -> MemoryScreen(viewModel)
                ItachiTab.TASKS -> TasksScreen(viewModel)
                ItachiTab.SETTINGS -> SettingsScreen(viewModel)
                ItachiTab.AUDIT -> AuditScreen(viewModel)
            }
        }
    }
}

@Composable
private fun ChatScreen(viewModel: ItachiViewModel) {
    val messages by viewModel.messages.collectAsState()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                MessageBubble(msg)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ItachiColors.Surface)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask ITACHI or type `remember ...`") },
                modifier = Modifier.weight(1f),
                singleLine = false,
                maxLines = 4
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    val toSend = input
                    input = ""
                    viewModel.sendMessage(toSend)
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = ItachiColors.CrimsonGlow
                )
            }
        }
    }
}

@Composable
private fun MessageBubble(msg: ChatMessageEntity) {
    val isUser = msg.role == "user"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) ItachiColors.Crimson.copy(alpha = 0.25f) else ItachiColors.SurfaceVariant
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = msg.content,
                    color = ItachiColors.TextPrimary,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = msg.provider,
                    color = ItachiColors.TextSecondary,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun MemoryScreen(viewModel: ItachiViewModel) {
    val memories by viewModel.memories.collectAsState()
    var newNote by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newNote,
                onValueChange = { newNote = it },
                label = { Text("Add persistent memory") },
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = {
                viewModel.addMemory(newNote, MemoryCategory.NOTE)
                newNote = ""
            }) {
                Icon(Icons.Default.Add, contentDescription = "Save memory", tint = ItachiColors.CrimsonGlow)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(memories, key = { it.id }) { mem ->
                MemoryCard(mem, onDelete = { viewModel.deleteMemory(mem.id) })
            }
        }
    }
}

@Composable
private fun MemoryCard(mem: MemoryEntity, onDelete: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ItachiColors.SurfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(mem.category, style = MaterialTheme.typography.labelSmall, color = ItachiColors.CrimsonGlow)
                Text(mem.text, style = MaterialTheme.typography.bodyMedium, color = ItachiColors.TextPrimary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ItachiColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun TasksScreen(viewModel: ItachiViewModel) {
    val tasks by viewModel.tasks.collectAsState()
    var newTask by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newTask,
                onValueChange = { newTask = it },
                label = { Text("Add task") },
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = {
                viewModel.addTask(newTask)
                newTask = ""
            }) {
                Icon(Icons.Default.Add, contentDescription = "Add task", tint = ItachiColors.CrimsonGlow)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tasks, key = { it.id }) { task ->
                TaskCard(
                    task = task,
                    onToggle = { viewModel.toggleTaskDone(task) },
                    onDelete = { viewModel.deleteTask(task.id) }
                )
            }
        }
    }
}

@Composable
private fun TaskCard(task: TaskEntity, onToggle: () -> Unit, onDelete: () -> Unit) {
    val done = task.state == TaskState.SUCCEEDED.name
    Card(
        colors = CardDefaults.cardColors(containerColor = ItachiColors.SurfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = "Toggle task",
                    tint = if (done) ItachiColors.Success else ItachiColors.TextSecondary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(task.title, color = ItachiColors.TextPrimary, style = MaterialTheme.typography.bodyMedium)
                Text("${task.state} · ${task.priority}", color = ItachiColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ItachiColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun SettingsScreen(viewModel: ItachiViewModel) {
    val configs by viewModel.providerConfigs.collectAsState()
    val autonomyMode by viewModel.autonomyMode.collectAsState()
    val language by viewModel.voiceLanguage.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Language", style = MaterialTheme.typography.titleSmall, color = ItachiColors.TextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VoiceLanguage.entries.forEach { lang ->
                FilterChip(
                    selected = language == lang,
                    onClick = { viewModel.setVoiceLanguage(lang) },
                    label = { Text(lang.name) }
                )
            }
        }

        Text("Autonomy Mode", style = MaterialTheme.typography.titleSmall, color = ItachiColors.TextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AutonomyMode.entries.forEach { mode ->
                FilterChip(
                    selected = autonomyMode == mode,
                    onClick = { viewModel.setAutonomyMode(mode) },
                    label = { Text(mode.name) }
                )
            }
        }

        Text(
            "AI Providers (INR 0 Free Tier Only)",
            style = MaterialTheme.typography.titleSmall,
            color = ItachiColors.TextPrimary
        )
        listOf(ProviderId.GEMINI, ProviderId.GROQ, ProviderId.OPENROUTER).forEach { id ->
            val current = configs[id] ?: return@forEach
            ProviderConfigCard(current, onSave = { viewModel.saveProviderConfig(it) })
        }
    }
}

@Composable
private fun ProviderConfigCard(
    config: ProviderConfig,
    onSave: (ProviderConfig) -> Unit
) {
    var apiKey by remember(config.providerId) { mutableStateOf(config.apiKey) }
    var model by remember(config.providerId) { mutableStateOf(config.model) }
    var enabled by remember(config.providerId) { mutableStateOf(config.enabled) }
    var freeConfirmed by remember(config.providerId) { mutableStateOf(config.freeTierConfirmed) }

    Card(
        colors = CardDefaults.cardColors(containerColor = ItachiColors.SurfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    config.providerId.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = ItachiColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("API Key (stored encrypted on device)") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = model,
                onValueChange = {},
                label = { Text("Verified free-tier model (locked)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                readOnly = true
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = freeConfirmed, onCheckedChange = { freeConfirmed = it })
                Text(
                    "I confirm this key and project use only no-cost API access (INR 0)",
                    style = MaterialTheme.typography.bodySmall,
                    color = ItachiColors.TextSecondary
                )
            }
            Button(
                onClick = {
                    onSave(
                        config.copy(
                            apiKey = apiKey,
                            model = model,
                            enabled = enabled,
                            freeTierConfirmed = freeConfirmed
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ItachiColors.Crimson)
            ) {
                Text("Save ${config.providerId.name}")
            }
        }
    }
}

@Composable
private fun AuditScreen(viewModel: ItachiViewModel) {
    val events by viewModel.auditEvents.collectAsState()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(events, key = { it.id }) { ev ->
            AuditCard(ev)
        }
    }
}

@Composable
private fun AuditCard(ev: AuditEventEntity) {
    val badgeColor: Color = when (ev.result) {
        "SUCCESS" -> ItachiColors.Success
        "BLOCKED", "DENIED" -> ItachiColors.Warning
        "FAILED" -> ItachiColors.CrimsonGlow
        else -> ItachiColors.TextSecondary
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = ItachiColors.SurfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(ev.action, color = ItachiColors.TextPrimary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Text(ev.result, color = badgeColor, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            Text(ev.evidence, color = ItachiColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
            Text("${ev.createdAtIso} · ${ev.target}", color = ItachiColors.TextSecondary.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
        }
    }
}
