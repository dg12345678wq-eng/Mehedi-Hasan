package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.engine.LevelEngine
import com.example.core.i18n.txt
import com.example.data.local.*
import com.example.ui.components.EarnVerseSubTopBar
import com.example.ui.components.GlassStatCard
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

// =====================================================================
// SECTION 14: USER PROFILE, SESSIONS, DEVICE MANAGEMENT, EXPORT, DELETE
// =====================================================================
@Composable
fun UserProfileScreen(
    user: UserEntity,
    sessions: List<UserSessionEntity>,
    achievements: List<AchievementProgressEntity>,
    referralCount: Int,
    exportedJson: String?,
    onSelectAvatar: (Int) -> Unit,
    onRevokeSession: (String) -> Unit,
    onExportData: () -> Unit,
    onClearExport: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
    onBack: () -> Unit
) {
    val fmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val avatarIcons = listOf(
        Icons.Default.Face,
        Icons.Default.RocketLaunch,
        Icons.Default.Psychology,
        Icons.Default.SportsEsports,
        Icons.Default.AutoAwesome
    )

    exportedJson?.let { json ->
        AlertDialog(
            onDismissRequest = onClearExport,
            title = { Text(txt("এক্সপোর্টকৃত JSON ডেটা", "Exported Account JSON")) },
            text = {
                Text(json, style = MaterialTheme.typography.bodySmall)
            },
            confirmButton = {
                Button(onClick = onClearExport) { Text(txt("বন্ধ করুন", "Close")) }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(txt("অ্যাকাউন্ট মুছে ফেলবেন?", "Delete Account Permanently?")) },
            text = {
                Text(
                    txt(
                        "এটি আপনার Cloud Firestore প্রোফাইল, সেশন এবং ওয়ালেট রেকর্ড স্থায়ীভাবে মুছে ফেলবে।",
                        "This permanently deletes your Cloud Firestore profile, sessions, and wallet records."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseAlert)
                ) {
                    Text(txt("মুছে ফেলুন", "Delete"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(txt("বাতিল", "Cancel")) }
            }
        )
    }

    Scaffold(
        topBar = {
            EarnVerseSubTopBar(
                title = txt("ব্যবহারকারীর প্রোফাইল", "User Profile"),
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
                GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(VioletPrimary.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                avatarIcons[user.avatarId.coerceIn(avatarIcons.indices)],
                                contentDescription = "Avatar",
                                tint = VioletBright,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.username, style = MaterialTheme.typography.titleLarge)
                            Text("${user.id} • ${user.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                txt(
                                    "স্ট্যাটাস: ${user.status} • রেজিস্ট্রেশন: ${fmt.format(Date(user.createdAt))}",
                                    "Status: ${user.status} • Joined: ${fmt.format(Date(user.createdAt))}"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldReward
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(txt("অ্যাভাটার পরিবর্তন করুন:", "Choose Avatar:"), style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        avatarIcons.forEachIndexed { idx, ic ->
                            val selected = user.avatarId == idx
                            Surface(
                                shape = CircleShape,
                                color = if (selected) VioletPrimary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable { onSelectAvatar(idx) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(ic, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Stats Card
            item {
                val unlockedBadges = achievements.count { it.unlocked }
                GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                    Text(txt("পারফরম্যান্স পরিসংখ্যান", "Activity Statistics"), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatMini(txt("লেভেল", "Level"), "${user.level}")
                        StatMini(txt("মোট XP", "Total XP"), "${user.totalXp}")
                        StatMini(txt("গেম", "Games"), "${user.totalGamesPlayed}")
                        StatMini(txt("কুইজ", "Quizzes"), "${user.totalQuizzesTaken}")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatMini(txt("পরীক্ষা", "Exams"), "${user.totalExamsTaken}")
                        StatMini(txt("ব্যাজ", "Badges"), "$unlockedBadges/${achievements.size}")
                        StatMini(txt("রেফারেল", "Referrals"), "$referralCount")
                        StatMini(txt("স্ট্রিক", "Streak"), "${user.streakDays}d")
                    }
                }
            }

            // Login History & Device Sessions
            item {
                Text(txt("লগইন ইতিহাস ও সক্রিয় ডিভাইস", "Login History & Device Management"), style = MaterialTheme.typography.titleMedium)
            }
            items(sessions.take(5)) { ses ->
                GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${ses.deviceName} (${ses.osVersion})", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${ses.regionLabel} • ${fmt.format(Date(ses.loginAt))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (ses.isActive) {
                            TextButton(onClick = { onRevokeSession(ses.sessionId) }) {
                                Text(txt("রিভোক", "Revoke"), color = RoseAlert)
                            }
                        } else {
                            Text(txt("বন্ধ", "Revoked"), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Data Export, Logout, Delete
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onExportData,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_data_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(txt("আমার ডেটা এক্সপোর্ট করুন (JSON)", "Request Data Export (JSON)"))
                    }
                    FilledTonalButton(
                        onClick = onLogout,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("logout_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(txt("লগআউট করুন", "Sign Out"))
                    }
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        border = BorderStroke(1.dp, RoseAlert),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_account_btn")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, tint = RoseAlert)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(txt("অ্যাকাউন্ট ডিলিট করুন", "Delete Account"), color = RoseAlert)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMini(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = CyanBright)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// =====================================================================
// SECTION 15: ACHIEVEMENT CENTER
// =====================================================================
@Composable
fun AchievementCenterScreen(
    achievements: List<AchievementProgressEntity>,
    onBack: () -> Unit
) {
    val progressMap = remember(achievements) { achievements.associateBy { it.achievementKey } }

    Scaffold(
        topBar = {
            EarnVerseSubTopBar(
                title = txt("অ্যাচিভমেন্ট সেন্টার", "Achievement Center"),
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
            items(LevelEngine.allAchievements) { meta ->
                val state = progressMap[meta.key]
                val prog = state?.progress ?: 0
                val unlocked = state?.unlocked ?: false
                val frac = (prog.toFloat() / meta.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                GlassStatCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (unlocked) GoldCoin.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (unlocked) GoldCoin.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (unlocked) Icons.Default.EmojiEvents else Icons.Default.MilitaryTech,
                                contentDescription = null,
                                tint = if (unlocked) GoldCoin else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(txt(meta.titleBn, meta.titleEn), style = MaterialTheme.typography.titleMedium)
                            Text(txt(meta.descBn, meta.descEn), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                                color = if (unlocked) GoldCoin else VioletBright
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                txt(
                                    "অগ্রগতি: $prog/${meta.target} • পুরস্কার: +${meta.rewardXp} XP, +${meta.rewardCoins} কয়েন",
                                    "Progress: $prog/${meta.target} • Bonus: +${meta.rewardXp} XP, +${meta.rewardCoins} Coins"
                                ),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}
