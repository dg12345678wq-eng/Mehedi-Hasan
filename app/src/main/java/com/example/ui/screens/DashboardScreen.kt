package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.engine.LevelEngine
import com.example.core.i18n.txt
import com.example.data.local.UserEntity
import com.example.ui.components.EarnVerseLogoMark
import com.example.ui.components.FourWalletStrip
import com.example.ui.components.GlassStatCard
import com.example.ui.theme.*

@Composable
fun HomeDashboardScreen(
    user: UserEntity,
    unreadNotifications: Int,
    onClaimDailyCheckIn: () -> Unit,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val levelSnap = LevelEngine.snapshot(user.totalXp)
    val todayEpoch = System.currentTimeMillis() / 86_400_000L
    val canClaimDaily = user.lastCheckInEpochDay != todayEpoch

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EarnVerseLogoMark(size = 44.dp)
                    Column {
                        Text(
                            text = txt("স্বাগতম, ${user.username}", "Hello, ${user.username}"),
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "ID: ${user.id} • ${user.role}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    BadgedBox(
                        badge = {
                            if (unreadNotifications > 0) {
                                Badge { Text(unreadNotifications.toString()) }
                            }
                        }
                    ) {
                        IconButton(
                            onClick = { onNavigate("notifications") },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_notifications_btn")
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = txt("নোটিফিকেশন", "Notifications"))
                        }
                    }
                    IconButton(
                        onClick = { onNavigate("profile") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_profile_btn")
                    ) {
                        Icon(Icons.Default.AccountCircle, contentDescription = txt("প্রোফাইল", "Profile"))
                    }
                }
            }
        }

        if (user.role != "USER") {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onNavigate("admin") }
                        .testTag("home_admin_shortcut"),
                    shape = RoundedCornerShape(16.dp),
                    color = VioletContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, VioletBright)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = GoldCoin)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = txt("সুপার অ্যাডমিন অ্যাক্সেস সক্রিয় (${user.role})", "Admin Access Active (${user.role})"),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = txt("অ্যাডমিন ড্যাশবোর্ড, ফান্ডিং, অ্যাড ও ব্যবহারকারী নিয়ন্ত্রণ খুলুন", "Tap to manage users, sponsor pool, ads & payouts"),
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldLight
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.White)
                    }
                }
            }
        }

        // Hero Banner Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onNavigate("games") }
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner),
                    contentDescription = txt("EarnVerse BD ব্যানার", "EarnVerse BD Hero Banner"),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    NavyDeep.copy(alpha = 0.92f),
                                    NavyDeep.copy(alpha = 0.55f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = CircleShape,
                        color = VioletPrimary.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = txt("লাইভ ইকোসিস্টেম • ১-১০০০ লেভেল", "LIVE ECOSYSTEM • LV 1-1000"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Column {
                        Text(
                            text = txt("খেলুন, বাংলা কুইজ দিন ও এগিয়ে যান", "Play 3D Games, Master Bangla Quizzes"),
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = txt(
                                "দৈনিক চ্যালেঞ্জ, অনলাইন পরীক্ষা ও স্বচ্ছ স্পন্সর পুরস্কার",
                                "Daily challenges, online exams & verified sponsor rewards"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE2E8F0)
                        )
                    }
                }
            }
        }

        // Level Progress & Daily Check-In Strip
        item {
            GlassStatCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = Color(levelSnap.tierColorHex).copy(alpha = 0.5f),
                onClick = { onNavigate("levels") }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = txt("লেভেল ${levelSnap.level} / ১০০০", "Level ${levelSnap.level} / 1000"),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(levelSnap.tierColorHex)
                        )
                        Text(
                            text = txt(levelSnap.titleBn, levelSnap.titleEn),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onClaimDailyCheckIn,
                        enabled = canClaimDaily,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (canClaimDaily) GoldCoin else MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier.testTag("daily_checkin_button")
                    ) {
                        Icon(
                            if (canClaimDaily) Icons.Default.CardGiftcard else Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (canClaimDaily) txt("ডেইলি বোনাস", "Daily Bonus")
                            else txt("${user.streakDays} দিন স্ট্রিক", "${user.streakDays}d Streak")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { levelSnap.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape),
                    color = Color(levelSnap.tierColorHex),
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = txt("মোট XP: ${levelSnap.totalXp}", "Total XP: ${levelSnap.totalXp}"),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = txt("পরবর্তী লেভেল: ${levelSnap.xpNeededForNext} XP বাকি", "${levelSnap.xpNeededForNext} XP to next"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 4 Separate Wallet Balances
        item {
            Text(
                text = txt("৪-স্তরের স্বচ্ছ ওয়ালেট", "4-Balance Transparent Wallet"),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            FourWalletStrip(
                xp = user.totalXp,
                coins = user.virtualCoins,
                pendingBdt = user.pendingSponsorBdt,
                withdrawableBdt = user.withdrawableBdt,
                onWalletClick = { onNavigate("wallet") }
            )
        }

        // Quick Action Grid (Games, Quiz, Exam, Leaderboard, Referral, Achievements)
        item {
            Text(
                text = txt("দ্রুত অ্যাক্সেস", "Quick Actions"),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardActionTile(
                        title = txt("গেম সেন্টার", "Game Center"),
                        subtitle = txt("৩ডি রানার, পার্কুর ও মার্জ", "Runner, Parkour & Merge"),
                        icon = Icons.Default.SportsEsports,
                        accent = VioletBright,
                        onClick = { onNavigate("games") },
                        modifier = Modifier.weight(1f).testTag("tile_games")
                    )
                    DashboardActionTile(
                        title = txt("বাংলা কুইজ", "Bangla Quiz"),
                        subtitle = txt("১৪টি বিষয় ও বুকমার্ক", "14 Categories & Study"),
                        icon = Icons.Default.Quiz,
                        accent = CyanBright,
                        onClick = { onNavigate("quiz") },
                        modifier = Modifier.weight(1f).testTag("tile_quiz")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardActionTile(
                        title = txt("অনলাইন পরীক্ষা", "Exam Center"),
                        subtitle = txt("সার্টিফিকেট ও র‍্যাংকিং", "Timed Exams & Certs"),
                        icon = Icons.Default.School,
                        accent = EmeraldReward,
                        onClick = { onNavigate("exam") },
                        modifier = Modifier.weight(1f).testTag("tile_exam")
                    )
                    DashboardActionTile(
                        title = txt("লিডারবোর্ড", "Leaderboard"),
                        subtitle = txt("গ্লোবাল ও সাপ্তাহিক র‍্যাংক", "Global & Weekly Ranks"),
                        icon = Icons.Default.Leaderboard,
                        accent = GoldCoin,
                        onClick = { onNavigate("leaderboard") },
                        modifier = Modifier.weight(1f).testTag("tile_leaderboard")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardActionTile(
                        title = txt("রেফারেল", "Referral Center"),
                        subtitle = txt("কোড: ${user.referralCode}", "Code: ${user.referralCode}"),
                        icon = Icons.Default.Share,
                        accent = Color(0xFFEC4899),
                        onClick = { onNavigate("referral") },
                        modifier = Modifier.weight(1f).testTag("tile_referral")
                    )
                    DashboardActionTile(
                        title = txt("অ্যাচিভমেন্ট", "Achievements"),
                        subtitle = txt("ব্যাজ ও মাইলফলক", "Badges & Milestones"),
                        icon = Icons.Default.EmojiEvents,
                        accent = GoldLight,
                        onClick = { onNavigate("achievements") },
                        modifier = Modifier.weight(1f).testTag("tile_achievements")
                    )
                }
            }
        }

        // Ecosystem Tools: Withdrawal, Support, Settings, Admin Panel
        item {
            Text(
                text = txt("অ্যাকাউন্ট ও প্ল্যাটফর্ম টুলস", "Platform & Governance"),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                val links = listOf(
                    Triple(txt("উত্তোলন কেন্দ্র (bKash / Nagad / Bank)", "Withdrawal Center (bKash / Nagad / Bank)"), Icons.Default.Payments, "withdrawal"),
                    Triple(txt("অ্যাডমিন ড্যাশবোর্ড ও অটোমেশন", "Admin Dashboard & Automation"), Icons.Default.AdminPanelSettings, "admin"),
                    Triple(txt("প্রাইভেসি ও কুকি সেটিংস", "Privacy & Cookie Settings"), Icons.Default.PrivacyTip, "privacy"),
                    Triple(txt("হেল্প ও সাপোর্ট টিকিট", "Help & Support Tickets"), Icons.Default.SupportAgent, "support"),
                    Triple(txt("সেটিংস ও থিম", "Settings & Theme"), Icons.Default.Settings, "settings")
                )
                links.forEachIndexed { idx, (label, icon, route) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onNavigate(route) }
                            .padding(vertical = 12.dp, horizontal = 8.dp)
                            .testTag("home_link_$route"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
                        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (idx < links.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
