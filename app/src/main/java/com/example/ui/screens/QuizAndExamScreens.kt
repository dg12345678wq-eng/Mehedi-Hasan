package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalIsBangla
import com.example.core.i18n.pickText
import com.example.core.i18n.txt
import com.example.data.local.ExamResultEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.QuizQuestionEntity
import com.example.ui.components.EarnVerseLogoMark
import com.example.ui.components.EarnVerseSubTopBar
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassStatCard
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

// =====================================================================
// SECTION 7: BANGLA QUIZ CENTER
// =====================================================================
@Composable
fun QuizCenterScreen(
    allQuestions: List<QuizQuestionEntity>,
    attempts: List<QuizAttemptEntity>,
    onToggleBookmark: (QuizQuestionEntity) -> Unit,
    onQuizCompleted: (mode: String, categoryBn: String, difficulty: String, total: Int, correct: Int, durationSec: Int, onAwarded: (Int, Int) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val isBn = LocalIsBangla.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var selectedDifficulty by remember { mutableStateOf("ALL") }
    var showBookmarksOnly by remember { mutableStateOf(false) }
    var activeQuizSession by remember { mutableStateOf<Triple<String, String, List<QuizQuestionEntity>>?>(null) }

    if (activeQuizSession != null) {
        BackHandler { activeQuizSession = null }
        val (mode, catLabel, sessionQuestions) = activeQuizSession!!
        QuizPlayerScreen(
            mode = mode,
            categoryLabel = catLabel,
            questions = sessionQuestions,
            onToggleBookmark = onToggleBookmark,
            onFinish = { correct, durationSec, onAwarded ->
                onQuizCompleted(mode, catLabel, selectedDifficulty, sessionQuestions.size, correct, durationSec, onAwarded)
            },
            onClose = { activeQuizSession = null }
        )
        return
    }

    val categories = remember(allQuestions) {
        allQuestions.map { it.categoryBn to it.categoryEn }.distinct()
    }

    val filtered = remember(allQuestions, searchQuery, selectedCategory, selectedDifficulty, showBookmarksOnly) {
        allQuestions.filter { q ->
            val matchCat = selectedCategory == "ALL" || q.categoryBn == selectedCategory
            val matchDiff = selectedDifficulty == "ALL" || q.difficulty == selectedDifficulty
            val matchBookmark = !showBookmarksOnly || q.isBookmarked
            val matchQuery = searchQuery.isBlank() ||
                q.questionBn.contains(searchQuery, ignoreCase = true) ||
                q.questionEn.contains(searchQuery, ignoreCase = true) ||
                q.categoryBn.contains(searchQuery, ignoreCase = true)
            matchCat && matchDiff && matchBookmark && matchQuery
        }
    }

    val totalCorrect = attempts.sumOf { it.correctCount }
    val totalAnswered = attempts.sumOf { it.totalQuestions }
    val accuracy = if (totalAnswered > 0) (totalCorrect * 100 / totalAnswered) else 0

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(txt("বাংলা কুইজ সেন্টার", "Bangla Quiz Center"), style = MaterialTheme.typography.headlineMedium)
            Text(
                txt("১৪টি বিষয়, ৪টি কঠিনতা স্তর ও তাৎক্ষণিক ব্যাখ্যা", "14 Bangla categories, 4 difficulty levels & instant explanations"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Performance Report Strip
        item {
            GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(txt("মোট প্রশ্ন ব্যাংক", "Question Bank"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${allQuestions.size}+", style = MaterialTheme.typography.titleLarge, color = CyanBright)
                    }
                    Column {
                        Text(txt("অংশগ্রহণ", "Attempts"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${attempts.size}", style = MaterialTheme.typography.titleLarge, color = VioletBright)
                    }
                    Column {
                        Text(txt("সঠিকতার হার", "Accuracy"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$accuracy%", style = MaterialTheme.typography.titleLarge, color = EmeraldReward)
                    }
                }
            }
        }

        // Quick Launch Modes (Daily, Weekly, Practice)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val set = filtered.shuffled().take(5).ifEmpty { allQuestions.shuffled().take(5) }
                        if (set.isNotEmpty()) activeQuizSession = Triple("DAILY", pickText(isBn, "ডেইলি কুইজ", "Daily Quiz"), set)
                    },
                    modifier = Modifier.weight(1f).testTag("start_daily_quiz")
                ) {
                    Text(txt("ডেইলি কুইজ", "Daily"), maxLines = 1)
                }
                FilledTonalButton(
                    onClick = {
                        val set = filtered.shuffled().take(8).ifEmpty { allQuestions.shuffled().take(8) }
                        if (set.isNotEmpty()) activeQuizSession = Triple("WEEKLY", pickText(isBn, "সাপ্তাহিক কুইজ", "Weekly Quiz"), set)
                    },
                    modifier = Modifier.weight(1f).testTag("start_weekly_quiz")
                ) {
                    Text(txt("সাপ্তাহিক", "Weekly"), maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val set = filtered.take(6).ifEmpty { allQuestions.take(6) }
                        if (set.isNotEmpty()) activeQuizSession = Triple("PRACTICE", selectedCategory, set)
                    },
                    modifier = Modifier.weight(1f).testTag("start_practice_quiz")
                ) {
                    Text(txt("প্র্যাকটিস", "Practice"), maxLines = 1)
                }
            }
        }

        // Search + Bookmarks Filter
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text(txt("প্রশ্ন বা বিষয় খুঁজুন...", "Search questions or topics...")) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { showBookmarksOnly = !showBookmarksOnly }) {
                        Icon(
                            if (showBookmarksOnly) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = txt("বুকমার্ক ফিল্টার", "Toggle bookmarks"),
                            tint = if (showBookmarksOnly) GoldCoin else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("quiz_search_input")
            )
        }

        // Difficulty Chips
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL" to txt("সব স্তর", "All Levels"), "EASY" to txt("সহজ", "Easy"), "MEDIUM" to txt("মধ্যম", "Medium"), "HARD" to txt("কঠিন", "Hard"), "EXPERT" to txt("এক্সপার্ট", "Expert")).forEach { (key, label) ->
                    FilterChip(
                        selected = selectedDifficulty == key,
                        onClick = { selectedDifficulty = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        // 14 Categories Horizontal Selector
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == "ALL",
                    onClick = { selectedCategory = "ALL" },
                    label = { Text(txt("সব বিষয় (${categories.size})", "All (${categories.size})")) }
                )
                categories.forEach { (catBn, catEn) ->
                    FilterChip(
                        selected = selectedCategory == catBn,
                        onClick = { selectedCategory = catBn },
                        label = { Text(if (isBn) catBn else catEn) }
                    )
                }
            }
        }

        // Filtered Question Preview List
        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.SearchOff,
                    title = txt("কোনো প্রশ্ন পাওয়া যায়নি", "No Questions Found"),
                    subtitle = txt("ফিল্টার বা সার্চ পরিবর্তন করে আবার দেখুন।", "Try adjusting your search or category filter.")
                )
            }
        } else {
            items(filtered.take(20), key = { it.id }) { q ->
                GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${if (isBn) q.categoryBn else q.categoryEn} • ${q.difficulty}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanBright
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(if (isBn) q.questionBn else q.questionEn, style = MaterialTheme.typography.titleSmall)
                        }
                        IconButton(onClick = { onToggleBookmark(q) }) {
                            Icon(
                                if (q.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = txt("বুকমার্ক", "Bookmark"),
                                tint = if (q.isBookmarked) GoldCoin else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (attempts.isNotEmpty()) {
            item {
                Text(txt("সাম্প্রতিক কুইজ ইতিহাস", "Recent Quiz History"), style = MaterialTheme.typography.titleMedium)
            }
            items(attempts.take(5)) { a ->
                GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("${a.mode} • ${a.categoryBn}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                txt("সঠিক: ${a.correctCount}/${a.totalQuestions} • সময়: ${a.durationSec}s", "Score: ${a.correctCount}/${a.totalQuestions} • ${a.durationSec}s"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text("+${a.xpEarned} XP", color = EmeraldReward, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizPlayerScreen(
    mode: String,
    categoryLabel: String,
    questions: List<QuizQuestionEntity>,
    onToggleBookmark: (QuizQuestionEntity) -> Unit,
    onFinish: (correct: Int, durationSec: Int, onAwarded: (Int, Int) -> Unit) -> Unit,
    onClose: () -> Unit
) {
    val isBn = LocalIsBangla.current
    var idx by remember { mutableIntStateOf(0) }
    var selectedOpt by remember { mutableStateOf<Int?>(null) }
    var checked by remember { mutableStateOf(false) }
    var correctCount by remember { mutableIntStateOf(0) }
    var timeLeft by remember(idx) { mutableIntStateOf(20) }
    var totalElapsedSec by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var awardedRewards by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    LaunchedEffect(idx, checked, finished) {
        if (!checked && !finished) {
            while (timeLeft > 0 && !checked && !finished) {
                delay(1000L)
                timeLeft--
                totalElapsedSec++
            }
            if (timeLeft == 0 && !checked) {
                checked = true
            }
        }
    }

    Scaffold(
        topBar = {
            EarnVerseSubTopBar(
                title = "$mode • ${idx + 1}/${questions.size}",
                onBack = onClose
            )
        }
    ) { padding ->
        if (finished) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                GlassStatCard(modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(54.dp))
                        Text(txt("কুইজ সম্পন্ন হয়েছে!", "Quiz Completed!"), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            txt("সঠিক উত্তর: $correctCount / ${questions.size}", "Correct: $correctCount / ${questions.size}"),
                            style = MaterialTheme.typography.titleLarge,
                            color = EmeraldReward
                        )
                        awardedRewards?.let { (xp, coins) ->
                            Text(
                                txt("অর্জিত: +$xp XP ও +$coins ভার্চুয়াল কয়েন", "Earned: +$xp XP & +$coins Virtual Coins"),
                                style = MaterialTheme.typography.bodyLarge,
                                color = CyanBright
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = onClose, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text(txt("কুইজ সেন্টারে ফিরে যান", "Back to Quiz Center"))
                        }
                    }
                }
            }
            return@Scaffold
        }

        val q = questions[idx]
        val options = listOf(q.optionA, q.optionB, q.optionC, q.optionD)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${if (isBn) q.categoryBn else q.categoryEn} (${q.difficulty})", style = MaterialTheme.typography.labelLarge, color = CyanBright)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = CircleShape, color = if (timeLeft <= 5) RoseContainer else NavyElevated) {
                        Text(
                            "${timeLeft}s",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (timeLeft <= 5) RoseAlert else Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(onClick = { onToggleBookmark(q) }) {
                        Icon(
                            if (q.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = GoldCoin
                        )
                    }
                }
            }

            GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                Text(if (isBn) q.questionBn else q.questionEn, style = MaterialTheme.typography.titleLarge)
            }

            options.forEachIndexed { optIdx, text ->
                val isSelected = selectedOpt == optIdx
                val isCorrectOpt = optIdx == q.correctIndex
                val borderColor = when {
                    !checked && isSelected -> MaterialTheme.colorScheme.primary
                    checked && isCorrectOpt -> EmeraldReward
                    checked && isSelected && !isCorrectOpt -> RoseAlert
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                val bgColor = when {
                    checked && isCorrectOpt -> EmeraldContainer.copy(alpha = 0.45f)
                    checked && isSelected && !isCorrectOpt -> RoseContainer.copy(alpha = 0.45f)
                    isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !checked) {
                            selectedOpt = optIdx
                            checked = true
                            if (optIdx == q.correctIndex) correctCount++
                        }
                        .testTag("quiz_option_$optIdx"),
                    shape = RoundedCornerShape(14.dp),
                    color = bgColor,
                    border = BorderStroke(1.5.dp, borderColor)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            listOf("ক", "খ", "গ", "ঘ")[optIdx] + ".",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    }
                }
            }

            if (checked) {
                GlassStatCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = EmeraldReward.copy(alpha = 0.5f)
                ) {
                    Text(txt("ব্যাখ্যা:", "Explanation:"), style = MaterialTheme.typography.labelLarge, color = EmeraldReward)
                    Text(if (isBn) q.explanationBn else q.explanationEn, style = MaterialTheme.typography.bodyMedium)
                }
                Button(
                    onClick = {
                        if (idx < questions.lastIndex) {
                            idx++
                            selectedOpt = null
                            checked = false
                        } else {
                            finished = true
                            onFinish(correctCount, totalElapsedSec.coerceAtLeast(5)) { xp, coins ->
                                awardedRewards = xp to coins
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("quiz_next_btn")
                ) {
                    Text(if (idx < questions.lastIndex) txt("পরবর্তী প্রশ্ন", "Next Question") else txt("ফলাফল দেখুন", "Finish Quiz"))
                }
            }
        }
    }
}

// =====================================================================
// SECTION 8: ONLINE EXAMINATION CENTER
// =====================================================================
@Composable
fun ExamCenterScreen(
    allQuestions: List<QuizQuestionEntity>,
    examResults: List<ExamResultEntity>,
    onSubmitExam: (
        examKey: String,
        examType: String,
        titleBn: String,
        titleEn: String,
        totalQuestions: Int,
        correctCount: Int,
        durationSec: Int,
        onResult: (ExamResultEntity?) -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val dateKey = remember { SimpleDateFormat("yyyy_MM_dd", Locale.US).format(Date()) }
    val weekKey = remember { SimpleDateFormat("yyyy_ww", Locale.US).format(Date()) }
    val monthKey = remember { SimpleDateFormat("yyyy_MM", Locale.US).format(Date()) }

    val availableExams = remember(dateKey, weekKey, monthKey) {
        listOf(
            ExamBlueprint("DAILY_$dateKey", "DAILY", "দৈনিক জাতীয় মেধা পরীক্ষা", "Daily National Merit Exam", 6, 90),
            ExamBlueprint("WEEKLY_$weekKey", "WEEKLY", "সাপ্তাহিক চ্যাম্পিয়নশিপ পরীক্ষা", "Weekly Championship Exam", 10, 180),
            ExamBlueprint("MONTHLY_$monthKey", "MONTHLY", "মাসিক গ্র্যান্ড স্কলারশিপ পরীক্ষা", "Monthly Grand Exam", 12, 240),
            ExamBlueprint("SUBJECT_BD_$dateKey", "SUBJECT", "বিষয়ভিত্তিক: বাংলাদেশ ও মুক্তিযুদ্ধ", "Subject Exam: BD & Liberation War", 6, 120)
        )
    }

    var activeExam by remember { mutableStateOf<Pair<ExamBlueprint, List<QuizQuestionEntity>>?>(null) }
    var certificateToView by remember { mutableStateOf<ExamResultEntity?>(null) }

    if (activeExam != null) {
        BackHandler { activeExam = null }
        val (blueprint, paper) = activeExam!!
        ExamRunnerScreen(
            blueprint = blueprint,
            paper = paper,
            onSubmit = { correct, sec, cb ->
                onSubmitExam(blueprint.key, blueprint.type, blueprint.titleBn, blueprint.titleEn, paper.size, correct, sec, cb)
            },
            onExit = { activeExam = null }
        )
        return
    }

    certificateToView?.let { cert ->
        AlertDialog(
            onDismissRequest = { certificateToView = null },
            title = { Text(txt("অর্জন সনদপত্র (Certificate)", "Certificate of Achievement")) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EarnVerseLogoMark(size = 52.dp)
                    Text("EarnVerse BD Academic Board", style = MaterialTheme.typography.titleMedium, color = GoldCoin)
                    Text(txt(cert.titleBn, cert.titleEn), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                    Text(
                        txt("স্কোর: ${cert.correctCount}/${cert.totalQuestions} (${cert.percentage.toInt()}%)", "Score: ${cert.correctCount}/${cert.totalQuestions} (${cert.percentage.toInt()}%)"),
                        color = EmeraldReward,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Cert ID: ${cert.certificateCode}", style = MaterialTheme.typography.labelMedium)
                }
            },
            confirmButton = {
                Button(onClick = { certificateToView = null }) { Text(txt("বন্ধ করুন", "Close")) }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(txt("অনলাইন পরীক্ষা কেন্দ্র", "Examination Center"), style = MaterialTheme.typography.headlineMedium)
            Text(
                txt("ডুপ্লিকেট সাবমিশন সুরক্ষা, স্বয়ংক্রিয় মূল্যায়ন ও ৮০%+ স্কোরে সনদপত্র", "Anti-duplicate lock, timed papers, auto-grading & certificates for >=80%"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(availableExams) { bp ->
            val alreadyDone = examResults.any { it.examKey == bp.key }
            GlassStatCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (alreadyDone) EmeraldReward.copy(alpha = 0.5f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(bp.type, style = MaterialTheme.typography.labelSmall, color = CyanBright)
                        Text(txt(bp.titleBn, bp.titleEn), style = MaterialTheme.typography.titleMedium)
                        Text(
                            txt("${bp.questionCount}টি প্রশ্ন • ${bp.durationSec} সেকেন্ড", "${bp.questionCount} questions • ${bp.durationSec}s"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            val pool = if (bp.type == "SUBJECT") {
                                allQuestions.filter { it.categoryBn.contains("বাংলাদেশ") || it.categoryBn.contains("মুক্তিযুদ্ধ") }
                            } else allQuestions
                            val paper = pool.shuffled().take(bp.questionCount).ifEmpty { allQuestions.take(bp.questionCount) }
                            if (paper.isNotEmpty()) activeExam = bp to paper
                        },
                        enabled = !alreadyDone && allQuestions.isNotEmpty(),
                        modifier = Modifier.testTag("start_exam_${bp.type}")
                    ) {
                        Text(if (alreadyDone) txt("সম্পন্ন", "Submitted") else txt("শুরু করুন", "Start"))
                    }
                }
            }
        }

        item {
            Text(txt("পরীক্ষার ফলাফল ও সনদপত্র", "Exam History & Certificates"), style = MaterialTheme.typography.titleMedium)
        }

        if (examResults.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.School,
                    title = txt("এখনো কোনো পরীক্ষা দেননি", "No Exams Attempted Yet"),
                    subtitle = txt("যেকোনো সময়ভিত্তিক পরীক্ষায় অংশ নিয়ে ফলাফল ও সনদ অর্জন করুন।", "Start a timed exam above to earn XP and certificates.")
                )
            }
        } else {
            items(examResults) { res ->
                GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(txt(res.titleBn, res.titleEn), style = MaterialTheme.typography.titleSmall)
                            Text(
                                txt(
                                    "স্কোর: ${res.correctCount}/${res.totalQuestions} (${res.percentage.toInt()}%) • +${res.xpEarned} XP",
                                    "Score: ${res.correctCount}/${res.totalQuestions} (${res.percentage.toInt()}%) • +${res.xpEarned} XP"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (res.passed) EmeraldReward else RoseAlert
                            )
                        }
                        if (res.certificateCode != null) {
                            FilledTonalButton(onClick = { certificateToView = res }) {
                                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(txt("সনদ", "Cert"))
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class ExamBlueprint(
    val key: String,
    val type: String,
    val titleBn: String,
    val titleEn: String,
    val questionCount: Int,
    val durationSec: Int
)

@Composable
private fun ExamRunnerScreen(
    blueprint: ExamBlueprint,
    paper: List<QuizQuestionEntity>,
    onSubmit: (correctCount: Int, durationSec: Int, onResult: (ExamResultEntity?) -> Unit) -> Unit,
    onExit: () -> Unit
) {
    val isBn = LocalIsBangla.current
    var currentIdx by remember { mutableIntStateOf(0) }
    val answers = remember { mutableStateMapOf<Int, Int>() }
    var timeLeft by remember { mutableIntStateOf(blueprint.durationSec) }
    var submittedResult by remember { mutableStateOf<ExamResultEntity?>(null) }
    var submitting by remember { mutableStateOf(false) }

    fun submitNow() {
        if (submitting || submittedResult != null) return
        submitting = true
        val correct = paper.indices.count { i -> answers[i] == paper[i].correctIndex }
        val taken = (blueprint.durationSec - timeLeft).coerceAtLeast(1)
        onSubmit(correct, taken) { res ->
            submittedResult = res
            submitting = false
        }
    }

    LaunchedEffect(Unit) {
        while (timeLeft > 0 && submittedResult == null) {
            delay(1000L)
            timeLeft--
        }
        if (timeLeft == 0 && submittedResult == null) {
            submitNow()
        }
    }

    Scaffold(
        topBar = {
            EarnVerseSubTopBar(
                title = "${txt(blueprint.titleBn, blueprint.titleEn)} (${timeLeft}s)",
                onBack = onExit
            )
        }
    ) { padding ->
        submittedResult?.let { res ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                GlassStatCard(modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            if (res.passed) Icons.Default.Verified else Icons.Default.AssignmentTurnedIn,
                            contentDescription = null,
                            tint = if (res.passed) EmeraldReward else GoldCoin,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(txt("রেজাল্ট কার্ড", "Exam Result Card"), style = MaterialTheme.typography.headlineMedium)
                        Text("${res.percentage.toInt()}%", style = MaterialTheme.typography.displayLarge, color = if (res.passed) EmeraldReward else RoseAlert)
                        Text(txt("সঠিক: ${res.correctCount}/${res.totalQuestions} • +${res.xpEarned} XP", "Correct: ${res.correctCount}/${res.totalQuestions} • +${res.xpEarned} XP"))
                        if (res.certificateCode != null) {
                            Surface(shape = RoundedCornerShape(10.dp), color = GoldCoin.copy(alpha = 0.16f)) {
                                Text(
                                    txt("সার্টিফিকেট কোড: ${res.certificateCode}", "Certificate ID: ${res.certificateCode}"),
                                    color = GoldCoin,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        Button(onClick = onExit, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text(txt("পরীক্ষা কেন্দ্রে ফিরুন", "Done"))
                        }
                    }
                }
            }
            return@Scaffold
        }

        val q = paper[currentIdx]
        val opts = listOf(q.optionA, q.optionB, q.optionC, q.optionD)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Question Palette Strip
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                paper.indices.forEach { i ->
                    val answered = answers.containsKey(i)
                    FilterChip(
                        selected = currentIdx == i,
                        onClick = { currentIdx = i },
                        label = { Text("${i + 1}${if (answered) "✓" else ""}") }
                    )
                }
            }

            GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                Text(txt("প্রশ্ন ${currentIdx + 1} / ${paper.size}", "Question ${currentIdx + 1} / ${paper.size}"), style = MaterialTheme.typography.labelMedium, color = CyanBright)
                Spacer(modifier = Modifier.height(6.dp))
                Text(if (isBn) q.questionBn else q.questionEn, style = MaterialTheme.typography.titleLarge)
            }

            opts.forEachIndexed { oIdx, optText ->
                val chosen = answers[currentIdx] == oIdx
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { answers[currentIdx] = oIdx },
                    shape = RoundedCornerShape(14.dp),
                    color = if (chosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(optText, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyLarge)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { if (currentIdx > 0) currentIdx-- },
                    enabled = currentIdx > 0,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(txt("পূর্ববর্তী", "Prev"))
                }
                if (currentIdx < paper.lastIndex) {
                    Button(
                        onClick = { currentIdx++ },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(txt("পরবর্তী", "Next"))
                    }
                } else {
                    Button(
                        onClick = { submitNow() },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldReward),
                        modifier = Modifier.weight(1.2f).height(48.dp).testTag("submit_exam_button")
                    ) {
                        Text(txt("পরীক্ষা জমা দিন", "Submit Exam"))
                    }
                }
            }
        }
    }
}
