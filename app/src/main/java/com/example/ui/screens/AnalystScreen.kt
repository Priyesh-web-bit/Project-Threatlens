package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.ui.components.FirebaseAiNoticeBanner
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassCircleButton
import com.example.ui.components.LiquidGlassSecondaryButton
import com.example.ui.components.StatusTag
import com.example.ui.components.VoiceAssistantHelper
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CriticalRed
import com.example.ui.theme.DeepBlueContainer
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LowEmerald
import com.example.ui.theme.MediumAmber
import com.example.ui.theme.SurfaceElevated
import com.example.ui.viewmodel.ThreatLensUiState

private val QUICK_PROMPTS = listOf(
    "Explain attack vector",
    "Patch checklist",
    "MITRE ATT&CK mapping",
    "Detection rules"
)

@Composable
fun AnalystScreen(
    uiState: ThreatLensUiState,
    messages: List<ChatMessageEntity>,
    onSendPrompt: (String) -> Unit,
    onClearContext: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var inputText by rememberSaveable { mutableStateOf("") }
    var showReportDialog by remember { mutableStateOf(false) }
    var reportDraft by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    val voiceHelper = remember(context) { VoiceAssistantHelper(context) }
    val isListening by voiceHelper.isListening.collectAsStateWithLifecycle()
    val partialTranscript by voiceHelper.partialTranscript.collectAsStateWithLifecycle()
    val voiceError by voiceHelper.voiceError.collectAsStateWithLifecycle()
    val speakingMessageId by voiceHelper.speakingMessageId.collectAsStateWithLifecycle()

    DisposableEffect(voiceHelper) {
        onDispose { voiceHelper.release() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceHelper.startListening { spokenText ->
                inputText = spokenText
                onSendPrompt(spokenText)
            }
        }
    }

    fun triggerVoiceInput() {
        if (isListening) {
            voiceHelper.stopListening()
            return
        }
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            voiceHelper.startListening { spokenText ->
                inputText = spokenText
                onSendPrompt(spokenText)
            }
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val orbPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_analyst_orb)
    } else null

    LaunchedEffect(messages.size, messages.lastOrNull()?.content?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "micPulse")
    val micPulse by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "micPulseAlpha"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = R.drawable.img_analyst_orb,
                contentDescription = stringResource(R.string.cd_analyst_orb),
                placeholder = orbPreview,
                error = orbPreview,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "ThreatLens AI",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (uiState.isLiveGeminiEnabled) {
                        StatusTag(text = "GEMINI LIVE", accent = LowEmerald)
                    }
                }
                Text(
                    text = "Voice-enabled analyst · Explains reports & CVEs",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (messages.isNotEmpty()) {
                IconButton(
                    onClick = {
                        voiceHelper.stopSpeaking()
                        onClearChat()
                    },
                    modifier = Modifier.testTag("analyst_clear_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.analyst_clear_chat),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!uiState.isLiveGeminiEnabled) {
            FirebaseAiNoticeBanner(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // Voice error banner
        AnimatedVisibility(visible = voiceError != null, enter = fadeIn(), exit = fadeOut()) {
            voiceError?.let { err ->
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    borderAccent = MediumAmber,
                    tint = MediumAmber.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MediumAmber,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = voiceHelper::clearError) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.action_clear),
                                tint = MediumAmber,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Attached CVE / News context pill
        uiState.analystContext?.label?.let { ctxLabel ->
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                borderAccent = ElectricBlue,
                tint = DeepBlueContainer
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = ElectricBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${stringResource(R.string.analyst_analyzing_context)}: $ctxLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onClearContext,
                        modifier = Modifier.testTag("analyst_clear_context")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_clear),
                            tint = ElectricBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Active Voice Listening Pill
        AnimatedVisibility(visible = isListening) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                borderAccent = CriticalRed,
                tint = CriticalRed.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .alpha(micPulse)
                            .background(CriticalRed, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = partialTranscript.ifBlank { "Listening… ask a cybersecurity question" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Messages or Welcome Screen
        Box(modifier = Modifier.weight(1f)) {
            if (messages.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AsyncImage(
                        model = R.drawable.img_analyst_orb,
                        contentDescription = stringResource(R.string.cd_analyst_orb),
                        placeholder = orbPreview,
                        error = orbPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Ask the ThreatLens AI",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Speak with the mic, ask security questions, or paste a complex security report for an instant plain-English breakdown.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassButton(
                            onClick = { triggerVoiceInput() },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("analyst_welcome_voice_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Ask by Voice",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        LiquidGlassSecondaryButton(
                            onClick = { showReportDialog = true },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("analyst_explain_report_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = ElectricBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Explain Report",
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricBlue
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("analyst_chat_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = messages, key = { it.id }) { msg ->
                        ChatBubble(
                            message = msg,
                            isSpeaking = speakingMessageId == msg.id,
                            onToggleSpeak = { voiceHelper.toggleSpeak(msg.id, msg.content) }
                        )
                    }
                }
            }
        }

        // Quick-prompt chips + Explain Report pill
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)
        ) {
            item(key = "explain_report_chip") {
                AssistChip(
                    onClick = { showReportDialog = true },
                    enabled = !uiState.isGeneratingAnalysis,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "Explain report",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = DeepBlueContainer.copy(alpha = 0.7f),
                        labelColor = ElectricBlue
                    ),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("quick_prompt_explain_report")
                )
            }
            items(QUICK_PROMPTS) { prompt ->
                AssistChip(
                    onClick = { onSendPrompt(prompt) },
                    enabled = !uiState.isGeneratingAnalysis,
                    label = {
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = SurfaceElevated.copy(alpha = 0.65f),
                        labelColor = ElectricBlue
                    ),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier.testTag("quick_prompt_${prompt.lowercase().replace(" ", "_")}")
                )
            }
        }

        // Liquid Glass Message Composer + Voice Mic + Send
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassCircleButton(
                onClick = { triggerVoiceInput() },
                enabled = !uiState.isGeneratingAnalysis,
                containerTint = if (isListening) CriticalRed else ElectricBlue,
                size = 48.dp,
                modifier = Modifier.testTag("analyst_voice_mic_button")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = if (isListening) "Stop listening" else "Ask by voice",
                    tint = Color.White,
                    modifier = Modifier
                        .size(21.dp)
                        .alpha(if (isListening) micPulse else 1f)
                )
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Ask or speak a question…") },
                maxLines = 3,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceElevated.copy(alpha = 0.78f),
                    unfocusedContainerColor = SurfaceElevated.copy(alpha = 0.6f),
                    focusedBorderColor = ElectricBlue.copy(alpha = 0.8f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("analyst_message_input")
            )

            LiquidGlassCircleButton(
                onClick = {
                    if (inputText.isNotBlank()) {
                        onSendPrompt(inputText)
                        inputText = ""
                    }
                },
                enabled = inputText.isNotBlank() && !uiState.isGeneratingAnalysis,
                containerTint = CobaltPrimary,
                size = 48.dp,
                modifier = Modifier.testTag("analyst_send_button")
            ) {
                if (uiState.isGeneratingAnalysis) {
                    CircularProgressIndicator(
                        color = ElectricBlue,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.action_send),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Room for floating glass dock
        Spacer(modifier = Modifier.height(78.dp))
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Explain Security Report",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Paste an advisory, log snippet, or technical report and ThreatLens AI will explain it in plain English.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = reportDraft,
                        onValueChange = { reportDraft = it },
                        placeholder = { Text("Paste report or advisory text…") },
                        minLines = 4,
                        maxLines = 8,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_paste_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (reportDraft.isNotBlank()) {
                            onSendPrompt(
                                "Explain this security report in plain English, highlight the real-world risk, and list prioritized defensive actions:\n\n$reportDraft"
                            )
                            reportDraft = ""
                            showReportDialog = false
                        }
                    },
                    enabled = reportDraft.isNotBlank(),
                    modifier = Modifier.testTag("report_submit_button")
                ) {
                    Text("Explain", color = ElectricBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessageEntity,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit
) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp
            ),
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = if (isUser) {
                        listOf(Color.White.copy(alpha = 0.4f), ElectricBlue.copy(alpha = 0.5f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.22f), ElectricBlue.copy(alpha = 0.16f))
                    }
                )
            ),
            modifier = Modifier.widthIn(max = 330.dp)
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            colors = if (isUser) {
                                listOf(ElectricBlue.copy(alpha = 0.35f), CobaltPrimary.copy(alpha = 0.85f))
                            } else {
                                listOf(Color.White.copy(alpha = 0.08f), SurfaceElevated.copy(alpha = 0.78f))
                            }
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isUser && message.isSamplePreview) {
                    StatusTag(
                        text = stringResource(R.string.analyst_sample_badge),
                        accent = MediumAmber
                    )
                }
                if (isUser && !message.contextLabel.isNullOrBlank()) {
                    Text(
                        text = message.contextLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                if (message.content.isEmpty() && !isUser) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(ElectricBlue, CircleShape)
                        )
                        Text(
                            text = "ThreatLens AI is thinking…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    FormattedAnalystText(
                        text = message.content,
                        isUser = isUser
                    )
                }
                if (!isUser && message.content.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = onToggleSpeak,
                            modifier = Modifier.testTag("speak_message_${message.id}")
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = if (isSpeaking) "Stop reading" else "Read aloud",
                                tint = if (isSpeaking) CriticalRed else ElectricBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormattedAnalystText(
    text: String,
    isUser: Boolean
) {
    val lines = text.split("\n")
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        lines.forEach { line ->
            when {
                line.isBlank() -> Spacer(modifier = Modifier.height(3.dp))
                !isUser && line.startsWith("## ") -> {
                    Text(
                        text = line.removePrefix("## ").trim(),
                        style = MaterialTheme.typography.titleSmall,
                        color = ElectricBlue,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                else -> {
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
