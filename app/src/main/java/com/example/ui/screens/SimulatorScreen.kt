package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AttackScenario
import com.example.data.local.AttackScenariosCatalog
import com.example.data.local.DefenseOption
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassSecondaryButton
import com.example.ui.components.SeverityPill
import com.example.ui.components.StatusTag
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CriticalRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HighOrange
import com.example.ui.theme.LowEmerald
import com.example.ui.theme.ObsidianBg

private data class DecisionRecord(
    val phaseTitle: String,
    val chosenTitle: String,
    val feedback: String,
    val isOptimal: Boolean
)

@Composable
fun SimulatorScreen(
    onAskAiDebrief: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scenarios = AttackScenariosCatalog.scenarios
    var activeScenario by remember { mutableStateOf<AttackScenario?>(null) }
    var phaseIndex by remember { mutableIntStateOf(0) }
    var systemIntegrity by remember { mutableIntStateOf(78) }
    var defenseScore by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<DefenseOption?>(null) }
    var isComplete by remember { mutableStateOf(false) }
    val decisionHistory = remember { mutableStateListOf<DecisionRecord>() }

    fun launchScenario(scenario: AttackScenario) {
        activeScenario = scenario
        phaseIndex = 0
        systemIntegrity = 78
        defenseScore = 0
        selectedOption = null
        isComplete = false
        decisionHistory.clear()
    }

    fun exitScenario() {
        activeScenario = null
        selectedOption = null
        isComplete = false
    }

    if (activeScenario != null) {
        BackHandler(onBack = ::exitScenario)
    }

    AnimatedContent(
        targetState = Triple(activeScenario, phaseIndex, isComplete),
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
        label = "simulatorTransition",
        modifier = modifier.fillMaxSize()
    ) { (scenario, currentPhaseIdx, completed) ->
        if (scenario == null) {
            SimulatorLobby(
                scenarios = scenarios,
                onStartScenario = ::launchScenario
            )
        } else if (completed) {
            SimulatorDebriefView(
                scenario = scenario,
                score = defenseScore,
                integrity = systemIntegrity,
                decisions = decisionHistory.toList(),
                onReplay = { launchScenario(scenario) },
                onBackToLobby = ::exitScenario,
                onAskAiDebrief = {
                    val summaryPrompt = buildString {
                        appendLine("Debrief my completed Cyber Attack Simulation: \"${scenario.title}\".")
                        appendLine("Final defense score: $defenseScore/100. System integrity: $systemIntegrity%.")
                        decisionHistory.forEachIndexed { idx, rec ->
                            appendLine("Phase ${idx + 1} (${rec.phaseTitle}): chose \"${rec.chosenTitle}\" — optimal=${rec.isOptimal}.")
                        }
                        appendLine("Give concise strengths, missed risks, and 3 concrete defensive habits to practice next.")
                    }
                    onAskAiDebrief(summaryPrompt)
                }
            )
        } else {
            val phase = scenario.phases[currentPhaseIdx]
            SimulatorPhaseView(
                scenario = scenario,
                phaseIndex = currentPhaseIdx,
                totalPhases = scenario.phases.size,
                systemIntegrity = systemIntegrity,
                defenseScore = defenseScore,
                selectedOption = selectedOption,
                onExit = ::exitScenario,
                onSelectOption = { option ->
                    if (selectedOption == null) {
                        selectedOption = option
                        systemIntegrity = (systemIntegrity + option.integrityDelta).coerceIn(10, 100)
                        defenseScore = (defenseScore + option.scoreDelta).coerceIn(0, 100)
                        decisionHistory.add(
                            DecisionRecord(
                                phaseTitle = phase.title,
                                chosenTitle = option.title,
                                feedback = option.feedback,
                                isOptimal = option.isOptimal
                            )
                        )
                    }
                },
                onNextPhase = {
                    if (currentPhaseIdx < scenario.phases.lastIndex) {
                        phaseIndex = currentPhaseIdx + 1
                        selectedOption = null
                    } else {
                        isComplete = true
                    }
                }
            )
        }
    }
}

@Composable
private fun SimulatorLobby(
    scenarios: List<AttackScenario>,
    onStartScenario: (AttackScenario) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("simulator_lobby_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "sim_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Attack Simulator",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Practice stopping fictional cyber incidents step by step",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "sim_intro_card") {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                tint = CobaltPrimary.copy(alpha = 0.25f),
                borderAccent = ElectricBlue,
                borderAlphaTop = 0.42f
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .background(ElectricBlue.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Security,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Interactive SOC Drills",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Inspect simulated logs, weigh defensive trade-offs, protect system integrity, and get an AI debrief.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(items = scenarios, key = { it.id }) { scenario ->
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scenario_card_${scenario.id}"),
                onClick = { onStartScenario(scenario) }
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusTag(text = scenario.category.uppercase(), accent = ElectricBlue)
                        Spacer(modifier = Modifier.weight(1f))
                        SeverityPill(severity = scenario.severity)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = scenario.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = scenario.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${scenario.phases.size} phases · ~${scenario.estimatedMinutes} min",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LiquidGlassButton(
                            onClick = { onStartScenario(scenario) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("start_scenario_${scenario.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Launch",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        }

        item(key = "lobby_bottom_space") {
            Spacer(modifier = Modifier.height(92.dp))
        }
    }
}

@Composable
private fun SimulatorPhaseView(
    scenario: AttackScenario,
    phaseIndex: Int,
    totalPhases: Int,
    systemIntegrity: Int,
    defenseScore: Int,
    selectedOption: DefenseOption?,
    onExit: () -> Unit,
    onSelectOption: (DefenseOption) -> Unit,
    onNextPhase: () -> Unit
) {
    val phase = scenario.phases[phaseIndex]
    val integrityProgress by animateFloatAsState(
        targetValue = systemIntegrity / 100f,
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "integrityProgress"
    )
    val integrityColor = when {
        systemIntegrity >= 70 -> LowEmerald
        systemIntegrity >= 45 -> HighOrange
        else -> CriticalRed
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("simulator_phase_view"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "top_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onExit,
                    modifier = Modifier.testTag("sim_exit_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Exit simulation",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = scenario.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Phase ${phaseIndex + 1} of $totalPhases · ${phase.alertTime}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                }
                StatusTag(text = "SCORE $defenseScore", accent = ElectricBlue)
            }
        }

        // System Integrity Meter
        item(key = "integrity_bar") {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SYSTEM INTEGRITY",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$systemIntegrity%",
                            style = MaterialTheme.typography.labelLarge,
                            color = integrityColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(ObsidianBg)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(integrityProgress)
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(ElectricBlue, integrityColor)
                                    )
                                )
                        )
                    }
                }
            }
        }

        // Simulated Telemetry Terminal Card
        item(key = "telemetry_log") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianBg,
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Terminal,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "SIMULATED SOC TELEMETRY",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = phase.telemetryLog,
                        style = MaterialTheme.typography.labelMedium,
                        color = LowEmerald
                    )
                }
            }
        }

        item(key = "situation") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = phase.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = phase.situation,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(items = phase.options, key = { it.id }) { option ->
            val isPicked = selectedOption?.id == option.id
            val accent = when {
                selectedOption == null -> ElectricBlue
                isPicked && option.isOptimal -> LowEmerald
                isPicked && !option.isOptimal -> CriticalRed
                option.isOptimal -> LowEmerald.copy(alpha = 0.65f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }

            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sim_option_${option.id}"),
                borderAccent = accent,
                borderAlphaTop = if (isPicked) 0.7f else 0.24f,
                tint = if (isPicked) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                onClick = if (selectedOption == null) ({ onSelectOption(option) }) else null
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = option.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedOption != null && (isPicked || option.isOptimal)) {
                            Icon(
                                imageVector = if (option.isOptimal) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = if (option.isOptimal) LowEmerald else CriticalRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = option.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "feedback_block") {
            AnimatedVisibility(visible = selectedOption != null) {
                selectedOption?.let { chosen ->
                    val color = if (chosen.isOptimal) LowEmerald else HighOrange
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderAccent = color,
                        borderAlphaTop = 0.6f,
                        tint = color.copy(alpha = 0.12f)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (chosen.isOptimal) "CONTAINMENT IMPROVED" else "EXPOSURE INCREASED",
                                style = MaterialTheme.typography.labelMedium,
                                color = color,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = chosen.feedback,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            LiquidGlassButton(
                                onClick = onNextPhase,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sim_next_phase_button")
                            ) {
                                Text(
                                    text = if (phaseIndex < totalPhases - 1) "Next Incident Phase" else "View Debrief",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "phase_bottom_space") {
            Spacer(modifier = Modifier.height(92.dp))
        }
    }
}

@Composable
private fun SimulatorDebriefView(
    scenario: AttackScenario,
    score: Int,
    integrity: Int,
    decisions: List<DecisionRecord>,
    onReplay: () -> Unit,
    onBackToLobby: () -> Unit,
    onAskAiDebrief: () -> Unit
) {
    val grade = when {
        score >= 90 -> "S"
        score >= 70 -> "A"
        score >= 45 -> "B"
        else -> "C"
    }
    val gradeColor = when (grade) {
        "S", "A" -> LowEmerald
        "B" -> ElectricBlue
        else -> HighOrange
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("simulator_debrief_view"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "debrief_hero") {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderAccent = gradeColor,
                borderAlphaTop = 0.65f,
                tint = gradeColor.copy(alpha = 0.14f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "SIMULATION COMPLETE",
                        style = MaterialTheme.typography.labelMedium,
                        color = gradeColor
                    )
                    Text(
                        text = "Grade $grade",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = scenario.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatusTag(text = "SCORE $score/100", accent = ElectricBlue)
                        StatusTag(text = "INTEGRITY $integrity%", accent = gradeColor)
                    }
                }
            }
        }

        item(key = "debrief_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LiquidGlassButton(
                    onClick = onAskAiDebrief,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sim_ai_debrief_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Ask ThreatLens AI for Debrief",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassSecondaryButton(
                        onClick = onReplay,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sim_replay_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Replay,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Replay",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricBlue
                        )
                    }
                    LiquidGlassSecondaryButton(
                        onClick = onBackToLobby,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sim_all_scenarios_button")
                    ) {
                        Text(
                            text = "All Drills",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricBlue
                        )
                    }
                }
            }
        }

        items(items = decisions) { rec ->
            val accent = if (rec.isOptimal) LowEmerald else HighOrange
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderAccent = accent
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = rec.phaseTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            modifier = Modifier.weight(1f)
                        )
                        StatusTag(
                            text = if (rec.isOptimal) "OPTIMAL" else "SUBOPTIMAL",
                            accent = accent
                        )
                    }
                    Text(
                        text = rec.chosenTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = rec.feedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "debrief_bottom_space") {
            Spacer(modifier = Modifier.height(92.dp))
        }
    }
}
