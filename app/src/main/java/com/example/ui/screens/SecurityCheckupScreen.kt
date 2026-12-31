package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.CheckupBadgeEntity
import com.example.data.local.CheckupCategory
import com.example.data.local.CheckupChecklistEntity
import com.example.data.local.CheckupHistoryEntity
import com.example.data.local.CheckupOption
import com.example.data.local.SecurityCheckupCatalog
import com.example.ui.components.AchievementBadgeCard
import com.example.ui.components.CategoryScoreRow
import com.example.ui.components.ChecklistItemCard
import com.example.ui.components.CheckupProgressChart
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassSecondaryButton
import com.example.ui.components.StatusTag
import com.example.ui.components.ThreatIndexGauge
import com.example.ui.components.checkupScoreColor
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CriticalRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LowEmerald
import com.example.ui.theme.MediumAmber
import com.example.ui.viewmodel.ThreatLensUiState

private enum class CheckupMode {
    OVERVIEW, QUIZ, RESULTS
}

@Composable
fun SecurityCheckupScreen(
    uiState: ThreatLensUiState,
    history: List<CheckupHistoryEntity>,
    checklist: List<CheckupChecklistEntity>,
    unlockedBadges: List<CheckupBadgeEntity>,
    onBack: () -> Unit,
    onSubmitCheckup: (Int, Map<CheckupCategory, Int>, (Long, List<String>) -> Unit) -> Unit,
    onGenerateAiRecommendations: (CheckupHistoryEntity) -> Unit,
    onClearAiError: () -> Unit,
    onToggleChecklistItem: (CheckupChecklistEntity) -> Unit,
    onDeleteChecklistItem: (CheckupChecklistEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableStateOf(CheckupMode.OVERVIEW) }
    var currentQuestionIdx by remember { mutableIntStateOf(0) }
    val selectedAnswers = remember { mutableStateMapOf<String, CheckupOption>() }
    var lastOverallScore by remember { mutableIntStateOf(0) }
    var lastCategoryScores by remember { mutableStateOf<Map<CheckupCategory, Int>>(emptyMap()) }
    val newlyUnlocked = remember { mutableStateListOf<String>() }

    val questions = SecurityCheckupCatalog.questions
    val unlockedSet = remember(unlockedBadges) { unlockedBadges.map { it.badgeId }.toSet() }

    fun startQuiz() {
        selectedAnswers.clear()
        currentQuestionIdx = 0
        mode = CheckupMode.QUIZ
    }

    fun finishQuiz() {
        val grouped = questions.groupBy { it.category }
        val categoryScores = CheckupCategory.entries.associateWith { cat ->
            val catQuestions = grouped[cat].orEmpty()
            if (catQuestions.isEmpty()) 0
            else catQuestions.map { selectedAnswers[it.id]?.points ?: 0 }.average().toInt()
        }
        val overall = categoryScores.values.average().toInt().coerceIn(0, 100)
        lastOverallScore = overall
        lastCategoryScores = categoryScores
        newlyUnlocked.clear()

        onSubmitCheckup(overall, categoryScores) { _, badgeIds ->
            newlyUnlocked.addAll(badgeIds.filter { it !in unlockedSet })
        }
        mode = CheckupMode.RESULTS
    }

    BackHandler {
        if (mode == CheckupMode.OVERVIEW) onBack() else mode = CheckupMode.OVERVIEW
    }

    AnimatedContent(
        targetState = mode,
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
        label = "checkupMode",
        modifier = modifier.fillMaxSize()
    ) { activeMode ->
        when (activeMode) {
            CheckupMode.OVERVIEW -> CheckupOverviewView(
                uiState = uiState,
                history = history,
                checklist = checklist,
                unlockedSet = unlockedSet,
                onBack = onBack,
                onStartQuiz = ::startQuiz,
                onGenerateAi = { entry -> onGenerateAiRecommendations(entry) },
                onClearAiError = onClearAiError,
                onToggleChecklist = onToggleChecklistItem,
                onDeleteChecklist = onDeleteChecklistItem
            )

            CheckupMode.QUIZ -> CheckupQuizView(
                questionIndex = currentQuestionIdx,
                totalQuestions = questions.size,
                selectedOption = selectedAnswers[questions[currentQuestionIdx].id],
                onBack = {
                    if (currentQuestionIdx > 0) currentQuestionIdx-- else mode = CheckupMode.OVERVIEW
                },
                onSelectOption = { opt ->
                    selectedAnswers[questions[currentQuestionIdx].id] = opt
                },
                onNext = {
                    if (currentQuestionIdx < questions.lastIndex) {
                        currentQuestionIdx++
                    } else {
                        finishQuiz()
                    }
                }
            )

            CheckupMode.RESULTS -> CheckupResultsView(
                overallScore = lastOverallScore,
                categoryScores = lastCategoryScores,
                newlyUnlockedIds = newlyUnlocked.toList(),
                onDone = { mode = CheckupMode.OVERVIEW },
                onGenerateAiNow = {
                    mode = CheckupMode.OVERVIEW
                    history.firstOrNull()?.let { onGenerateAiRecommendations(it) }
                }
            )
        }
    }
}

@Composable
private fun CheckupOverviewView(
    uiState: ThreatLensUiState,
    history: List<CheckupHistoryEntity>,
    checklist: List<CheckupChecklistEntity>,
    unlockedSet: Set<String>,
    onBack: () -> Unit,
    onStartQuiz: () -> Unit,
    onGenerateAi: (CheckupHistoryEntity) -> Unit,
    onClearAiError: () -> Unit,
    onToggleChecklist: (CheckupChecklistEntity) -> Unit,
    onDeleteChecklist: (CheckupChecklistEntity) -> Unit
) {
    val latest = history.firstOrNull()
    val completedCount = checklist.count { it.isCompleted }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("checkup_overview_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "top_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("checkup_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Personal Security Checkup",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Score your cyber hygiene & harden weak spots",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Hero Score Card
        item(key = "hero_score") {
            val postureLabel = when {
                latest == null -> "UNRATED"
                latest.overallScore >= 85 -> "STRONG"
                latest.overallScore >= 60 -> "FAIR"
                else -> "AT RISK"
            }
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderAccent = if (latest != null) checkupScoreColor(latest.overallScore) else ElectricBlue,
                borderAlphaTop = 0.48f,
                tint = CobaltPrimary.copy(alpha = 0.2f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusTag(
                                text = "${unlockedSet.size}/${SecurityCheckupCatalog.badges.size} BADGES",
                                accent = MediumAmber
                            )
                            Text(
                                text = if (latest == null) {
                                    "Ready for your\nfirst checkup?"
                                } else {
                                    "Your personal\nsecurity posture"
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (latest == null) {
                                    "12 quick questions · ~2 min"
                                } else {
                                    "$completedCount/${checklist.size} improvements done"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        ThreatIndexGauge(
                            score = latest?.overallScore ?: 0,
                            postureLabel = postureLabel,
                            size = 110.dp
                        )
                    }

                    LiquidGlassButton(
                        onClick = onStartQuiz,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_checkup_button")
                    ) {
                        Icon(
                            imageVector = if (latest == null) Icons.Outlined.HealthAndSafety else Icons.Outlined.Refresh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (latest == null) "Start Security Checkup" else "Retake Checkup",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Category-wise breakdown (when at least one checkup completed)
        if (latest != null) {
            item(key = "category_breakdown") {
                val map = latest.scoreMap()
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Category-Wise Results",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        CheckupCategory.entries.forEach { cat ->
                            CategoryScoreRow(category = cat, score = map[cat] ?: 0)
                        }
                    }
                }
            }

            // Progress tracking trend chart
            item(key = "progress_chart") {
                CheckupProgressChart(historyDescending = history)
            }

            // Gemini-Powered Personalized Recommendations
            item(key = "gemini_recs") {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderAccent = ElectricBlue,
                    borderAlphaTop = 0.45f,
                    tint = CobaltPrimary.copy(alpha = 0.16f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = ElectricBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Gemini Recommendations",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f)
                            )
                            StatusTag(text = "GEMINI AI", accent = ElectricBlue)
                        }

                        if (!latest.aiSummary.isNullOrBlank()) {
                            Text(
                                text = latest.aiSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Text(
                                text = "Generate a tailored action plan targeting your weakest categories and add those steps directly to your improvement checklist.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(visible = uiState.checkupAiError != null) {
                            uiState.checkupAiError?.let { err ->
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CriticalRed
                                )
                            }
                        }

                        LiquidGlassSecondaryButton(
                            onClick = {
                                onClearAiError()
                                onGenerateAi(latest)
                            },
                            enabled = !uiState.isGeneratingCheckupAi,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("generate_checkup_ai_button")
                        ) {
                            if (uiState.isGeneratingCheckupAi) {
                                CircularProgressIndicator(
                                    color = ElectricBlue,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Analyzing with Gemini…",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ElectricBlue
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (latest.aiSummary.isNullOrBlank()) "Generate AI Action Plan" else "Refresh AI Action Plan",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ElectricBlue
                                )
                            }
                        }
                    }
                }
            }
        }

        // Improvement Checklist
        item(key = "checklist_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Improvement Checklist",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (checklist.isNotEmpty()) {
                    StatusTag(
                        text = "$completedCount/${checklist.size} DONE",
                        accent = if (completedCount == checklist.size) LowEmerald else ElectricBlue
                    )
                }
            }
        }

        if (checklist.isEmpty()) {
            item(key = "checklist_empty") {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Complete your first checkup to build a personalized improvement checklist.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(items = checklist, key = { it.id }) { task ->
                ChecklistItemCard(
                    item = task,
                    onToggle = { onToggleChecklist(task) },
                    onDelete = { onDeleteChecklist(task) }
                )
            }
        }

        // Achievement Badges
        item(key = "badges_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EmojiEvents,
                        contentDescription = null,
                        tint = MediumAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Achievement Badges",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                StatusTag(
                    text = "${unlockedSet.size}/${SecurityCheckupCatalog.badges.size}",
                    accent = MediumAmber
                )
            }
        }

        item(key = "badges_row") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(items = SecurityCheckupCatalog.badges, key = { it.id }) { badge ->
                    AchievementBadgeCard(
                        badge = badge,
                        isUnlocked = badge.id in unlockedSet
                    )
                }
            }
        }

        item(key = "overview_bottom_pad") {
            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun CheckupQuizView(
    questionIndex: Int,
    totalQuestions: Int,
    selectedOption: CheckupOption?,
    onBack: () -> Unit,
    onSelectOption: (CheckupOption) -> Unit,
    onNext: () -> Unit
) {
    val question = SecurityCheckupCatalog.questions[questionIndex]
    val progress = (questionIndex + 1).toFloat() / totalQuestions.toFloat()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("checkup_quiz_view"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "quiz_top_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("quiz_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Previous question",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = "Question ${questionIndex + 1} of $totalQuestions",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                StatusTag(text = question.category.label.uppercase(), accent = ElectricBlue)
            }
        }

        item(key = "quiz_progress") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(BorderSubtle)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(CobaltPrimary, ElectricBlue)
                            )
                        )
                )
            }
        }

        item(key = "quiz_prompt") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = question.question,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    borderAccent = ElectricBlue,
                    borderAlphaTop = 0.25f,
                    tint = CobaltPrimary.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lightbulb,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = question.tip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        items(items = question.options, key = { it.id }) { opt ->
            val isSelected = selectedOption?.id == opt.id
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkup_option_${opt.id}"),
                borderAccent = if (isSelected) ElectricBlue else androidx.compose.ui.graphics.Color.White,
                borderAlphaTop = if (isSelected) 0.7f else 0.2f,
                tint = if (isSelected) CobaltPrimary.copy(alpha = 0.34f) else MaterialTheme.colorScheme.surfaceVariant,
                onClick = { onSelectOption(opt) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = opt.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    if (isSelected) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = "Selected",
                            tint = ElectricBlue,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        item(key = "quiz_next") {
            Spacer(modifier = Modifier.height(6.dp))
            LiquidGlassButton(
                onClick = onNext,
                enabled = selectedOption != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quiz_next_button")
            ) {
                Text(
                    text = if (questionIndex < totalQuestions - 1) "Next Question" else "See My Security Score",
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

@Composable
private fun CheckupResultsView(
    overallScore: Int,
    categoryScores: Map<CheckupCategory, Int>,
    newlyUnlockedIds: List<String>,
    onDone: () -> Unit,
    onGenerateAiNow: () -> Unit
) {
    val accent = checkupScoreColor(overallScore)
    val posture = when {
        overallScore >= 85 -> "STRONG"
        overallScore >= 60 -> "FAIR"
        else -> "AT RISK"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("checkup_results_view"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "result_hero") {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderAccent = accent,
                borderAlphaTop = 0.65f,
                tint = accent.copy(alpha = 0.14f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatusTag(text = "CHECKUP COMPLETE", accent = accent)
                    ThreatIndexGauge(
                        score = overallScore,
                        postureLabel = posture,
                        size = 132.dp
                    )
                    Text(
                        text = when {
                            overallScore >= 85 -> "Strong personal cyber posture! Keep those habits sharp."
                            overallScore >= 60 -> "Solid foundation, with a few quick upgrades worth completing."
                            else -> "Important protection gaps detected. Start with your top checklist actions."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (newlyUnlockedIds.isNotEmpty()) {
            item(key = "new_badges") {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderAccent = MediumAmber,
                    borderAlphaTop = 0.55f,
                    tint = MediumAmber.copy(alpha = 0.12f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(MediumAmber.copy(alpha = 0.2f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EmojiEvents,
                                    contentDescription = null,
                                    tint = MediumAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "New Badge(s) Unlocked!",
                                style = MaterialTheme.typography.titleMedium,
                                color = MediumAmber
                            )
                        }
                        newlyUnlockedIds.forEach { badgeId ->
                            val badge = SecurityCheckupCatalog.badges.firstOrNull { it.id == badgeId }
                            if (badge != null) {
                                Text(
                                    text = "• ${badge.title} — ${badge.description}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "result_categories") {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Category Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    CheckupCategory.entries.forEach { cat ->
                        CategoryScoreRow(category = cat, score = categoryScores[cat] ?: 0)
                    }
                }
            }
        }

        item(key = "result_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LiquidGlassButton(
                    onClick = onGenerateAiNow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("results_generate_ai_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Get Gemini Recommendations",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                }
                LiquidGlassSecondaryButton(
                    onClick = onDone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("results_view_dashboard_button")
                ) {
                    Text(
                        text = "View Checklist & Badges",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricBlue
                    )
                }
            }
        }
    }
}
