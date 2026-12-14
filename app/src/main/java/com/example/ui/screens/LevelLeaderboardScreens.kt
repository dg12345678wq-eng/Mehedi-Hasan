package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.engine.LevelEngine
import com.example.core.i18n.txt
import com.example.data.local.GameScoreEntity
import com.example.data.local.ReferralRecordEntity
import com.example.data.local.UserEntity
import com.example.ui.components.EarnVerseSubTopBar
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassStatCard
import com.example.ui.theme.*

// =====================================================================
// SECTION 9: SCALABLE 1-1000 LEVEL CENTER
// =====================================================================
@Composable
fun LevelCenterScreen(
    user: UserEntity,
    onBack: () -> Unit
) {
    val snap = LevelEngine.snapshot(user.totalXp)
    val milestoneLevels = remember {
        listOf(1, 5, 10, 25, 50, 100, 250, 500, 750, 1000)
    }

    Scaffold(
        topBar = {
            EarnVerseSubTopBar(
                title = txt("লেভেল সেন্টার (১-১০০০)", "Level Center (1-1000)"),
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassStatCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = Color(snap.tierColorHex)
                ) {
                    Text(txt("বর্তমান র‍্যাংক ও লেভেল", "Current Rank & Level"), style = MaterialTheme.typography.labelMedium, color = Color(snap.tierColorHex))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Level ${snap.level} / 1000",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color(snap.tierColorHex)
                    )
                    Text(txt(snap.titleBn, snap.titleEn), style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { snap.progressFraction },
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
                        color = Color(snap.tierColorHex)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        txt(
                            "মোট XP: ${snap.totalXp} • পরবর্তী লেভেলে যেতে প্রয়োজন: ${snap.xpNeededForNext} XP",
                            "Total XP: ${snap.totalXp} • Need ${snap.xpNeededForNext} XP for Level ${snap.level + 1}"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        txt(
                            "নীতিমালা: XP গেম, কুইজ ও পরীক্ষা থেকে অর্জিত হয়। XP স্বয়ংক্রিয়ভাবে নগদ টাকায় রূপান্তরিত হয় না।",
                            "Policy: XP is earned from legitimate games, quizzes & exams and is never automatically cash."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = GoldLight
                    )
                }
            }

            item {
                Text(txt("মাইলফলক রোডম্যাপ (১ থেকে ১০০০)", "Level Milestones (1 to 1000)"), style = MaterialTheme.typography.titleMedium)
            }

            items(milestoneLevels) { lv ->
                val reqXp = LevelEngine.xpToReachLevel(lv)
                val unlocked = snap.level >= lv
                val (bn, en, colorHex) = LevelEngine.tierInfo(lv)
                val coins = LevelEngine.milestoneBonusCoins(lv)
                GlassStatCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (unlocked) Color(colorHex).copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                if (unlocked) Icons.Default.Verified else Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (unlocked) Color(colorHex) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column {
                                Text("Level $lv • ${txt(bn, en)}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    txt("প্রয়োজনীয় XP: $reqXp • বোনাস: +$coins কয়েন", "Required XP: $reqXp • Bonus: +$coins Coins"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (unlocked) {
                            Text(txt("অর্জিত", "Unlocked"), style = MaterialTheme.typography.labelMedium, color = EmeraldReward)
                        }
                    }
                }
            }
        }
    }
}

// =====================================================================
// SECTION 10: MULTI-CATEGORY LEADERBOARD
// =====================================================================
@Composable
fun LeaderboardScreen(
    currentUser: UserEntity,
    allUsers: List<UserEntity>,
    topGameScores: List<GameScoreEntity>,
    allReferrals: List<ReferralRecordEntity>,
    onUpdatePublicAlias: (String, Int) -> Unit,
    onBack: () -> Unit
) {
    val tabs = listOf("Global", "Weekly", "Monthly", "Game", "Quiz", "Exam", "Level", "Referral")
    var selectedTab by remember { mutableStateOf("Global") }
    var aliasInput by remember(currentUser.publicAlias) { mutableStateOf(currentUser.publicAlias) }

    Scaffold(
        topBar = {
            EarnVerseSubTopBar(
                title = txt("লিডারবোর্ড", "Leaderboard"),
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                    Text(txt("পাবলিক ডিসপ্লে নাম (গোপনীয়তা সুরক্ষা)", "Public Display Alias (Privacy)"), style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = aliasInput,
                            onValueChange = { aliasInput = it },
                            singleLine = true,
                            label = { Text(txt("ডিসপ্লে নাম", "Display Alias")) },
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = { onUpdatePublicAlias(aliasInput, currentUser.avatarId) }) {
                            Text(txt("সেভ", "Save"))
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEach { t ->
                        FilterChip(
                            selected = selectedTab == t,
                            onClick = { selectedTab = t },
                            label = { Text(t) }
                        )
                    }
                }
            }

            if (selectedTab == "Game") {
                if (topGameScores.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Default.SportsEsports,
                            title = txt("কোনো গেম স্কোর নেই", "No Game Scores Yet"),
                            subtitle = txt("গেম সেন্টার থেকে খেললে আপনার স্কোর এখানে দেখাবে।", "Play any game to appear on the Game Leaderboard.")
                        )
                    }
                } else {
                    itemsIndexed(topGameScores.take(25)) { idx, gs ->
                        val ownerName = allUsers.find { it.id == gs.userId }?.publicAlias ?: gs.userId
                        LeaderboardRowCard(
                            rank = idx + 1,
                            name = ownerName,
                            detail = "${gs.gameType} • ${gs.mapOrMode}",
                            metric = "${gs.score} pts",
                            isMe = gs.userId == currentUser.id
                        )
                    }
                }
            } else {
                val sortedUsers = when (selectedTab) {
                    "Quiz" -> allUsers.sortedByDescending { it.totalQuizzesTaken }
                    "Exam" -> allUsers.sortedByDescending { it.totalExamsTaken }
                    "Level" -> allUsers.sortedByDescending { it.level }
                    "Referral" -> allUsers.sortedByDescending { u ->
                        allReferrals.count { it.referrerUserId == u.id && it.status == "APPROVED" }
                    }
                    else -> allUsers.sortedByDescending { it.totalXp }
                }
                if (sortedUsers.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Default.Leaderboard,
                            title = txt("লিডারবোর্ড খালি", "No Ranked Users Yet"),
                            subtitle = txt("সক্রিয় ব্যবহারকারীদের যাচাইকৃত স্কোর এখানে প্রদর্শিত হবে।", "Verified user scores appear here.")
                        )
                    }
                } else {
                    itemsIndexed(sortedUsers) { idx, u ->
                        val metric = when (selectedTab) {
                            "Quiz" -> "${u.totalQuizzesTaken} quizzes"
                            "Exam" -> "${u.totalExamsTaken} exams"
                            "Level" -> "Lv ${u.level}"
                            "Referral" -> "${allReferrals.count { it.referrerUserId == u.id && it.status == "APPROVED" }} refs"
                            else -> "${u.totalXp} XP"
                        }
                        LeaderboardRowCard(
                            rank = idx + 1,
                            name = u.publicAlias,
                            detail = "Level ${u.level} • ${u.id}",
                            metric = metric,
                            isMe = u.id == currentUser.id
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRowCard(
    rank: Int,
    name: String,
    detail: String,
    metric: String,
    isMe: Boolean
) {
    val accent = when (rank) {
        1 -> GoldCoin
        2 -> Color(0xFFCBD5E1)
        3 -> Color(0xFFCD7F32)
        else -> MaterialTheme.colorScheme.primary
    }
    GlassStatCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (isMe) CyanBright else MaterialTheme.colorScheme.outlineVariant
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, accent),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("#$rank", style = MaterialTheme.typography.labelLarge, color = accent)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isMe) "$name (You)" else name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(metric, style = MaterialTheme.typography.titleMedium, color = accent)
        }
    }
}
