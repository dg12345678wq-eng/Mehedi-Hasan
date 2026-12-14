package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLabels
import com.example.core.i18n.txt
import com.example.core.network.GatewayAndAdClients
import com.example.data.local.*
import com.example.ui.components.EarnVerseSubTopBar
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassStatCard
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

// =====================================================================
// SECTION 16: NOTIFICATION CENTER
// =====================================================================
@Composable
fun NotificationCenterScreen(
    notifications: List<NotificationEntity>,
    prefs: AppPreferencesState,
    onMarkRead: (Long) -> Unit,
    onMarkAllRead: () -> Unit,
    onUpdateNotifPrefs: (Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onBack: () -> Unit
) {
    var quizR by remember(prefs) { mutableStateOf(prefs.notifQuizReminders) }
    var examR by remember(prefs) { mutableStateOf(prefs.notifExamResults) }
    var levelR by remember(prefs) { mutableStateOf(prefs.notifLevelUps) }
    var rewardR by remember(prefs) { mutableStateOf(prefs.notifRewards) }
    var secR by remember(prefs) { mutableStateOf(prefs.notifSecurity) }

    Scaffold(
        topBar = {
            EarnVerseSubTopBar(
                title = txt("নোটিফিকেশন", "Notification Center"),
                onBack = onBack,
                actions = {
                    TextButton(onClick = onMarkAllRead) {
                        Text(txt("সব পঠিত", "Mark All"))
                    }
                }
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
                    Text(txt("নোটিফিকেশন পছন্দ", "Notification Preferences"), style = MaterialTheme.typography.titleMedium)
                    NotifSwitchRow(txt("কুইজ রিমাইন্ডার", "Quiz Reminders"), quizR) { quizR = it }
                    NotifSwitchRow(txt("পরীক্ষার ফলাফল", "Exam Results"), examR) { examR = it }
                    NotifSwitchRow(txt("লেভেল আপ ও ব্যাজ", "Level Ups & Badges"), levelR) { levelR = it }
                    NotifSwitchRow(txt("রেফারেল ও পুরস্কার", "Rewards & Referrals"), rewardR) { rewardR = it }
                    NotifSwitchRow(txt("নিরাপত্তা সতর্কতা", "Security Alerts"), secR) { secR = it }
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = { onUpdateNotifPrefs(quizR, examR, levelR, rewardR, secR) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(txt("পছন্দ সংরক্ষণ করুন", "Save Preferences"))
                    }
                }
            }

            if (notifications.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Default.NotificationsNone,
                        title = txt("কোনো নতুন বার্তা নেই", "No Notifications"),
                        subtitle = txt("লেভেল আপ, পরীক্ষার ফল বা নিরাপত্তা তথ্য এখানে আসবে।", "Updates appear here.")
                    )
                }
            } else {
                items(notifications) { n ->
                    GlassStatCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onMarkRead(n.id) },
                        borderColor = if (!n.isRead) CyanBright else MaterialTheme.colorScheme.outlineVariant
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(txt(n.titleBn, n.titleEn), style = MaterialTheme.typography.titleSmall)
                            if (!n.isRead) Text("NEW", style = MaterialTheme.typography.labelSmall, color = CyanBright)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(txt(n.bodyBn, n.bodyEn), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotifSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

// =====================================================================
// SECTION 17: HELP & SUPPORT + TICKET SYSTEM + FAQ
// =====================================================================
@Composable
fun HelpSupportScreen(
    tickets: List<SupportTicketEntity>,
    onSubmitTicket: (category: String, subject: String, message: String) -> Unit,
    onBack: () -> Unit
) {
    var category by remember { mutableStateOf("General") }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    val faqs = listOf(
        txt("XP ও ভার্চুয়াল কয়েন কি টাকায় রূপান্তর হয়?", "Are XP & Virtual Coins converted to cash?") to
            txt("না। XP ও ভার্চুয়াল কয়েন কেবল লেভেল ও গেম আপগ্রেডের জন্য। রিয়েল ক্যাশ কেবল যাচাইকৃত স্পন্সর ফান্ড থেকে আসে।", "No. XP and Virtual Coins are strictly for progression. Cash payouts require verified sponsor funding."),
        txt("উত্তোলন কত সময়ে সম্পন্ন হয়?", "How long do withdrawals take?") to
            txt("bKash, Nagad বা ব্যাংক উত্তোলন ফাইন্যান্স যাচাই ও পেমেন্ট গেটওয়ে কনফার্মেশনের পর সম্পন্ন হয়।", "bKash, Nagad, or Bank payouts complete after Finance verification & gateway confirmation."),
        txt("রেফারেল পুরস্কার কখন যোগ হয়?", "When is a referral approved?") to
            txt("আমন্ত্রিত বন্ধু লেভেল ৩ এবং ৩টি কুইজ সম্পন্ন করার পর জালিয়াতি যাচাই শেষে অনুমোদিত হয়।", "After the invited friend reaches Level 3, completes 3 quizzes, and passes fraud screening.")
    )

    Scaffold(
        topBar = {
            EarnVerseSubTopBar(
                title = txt("হেল্প ও সাপোর্ট", "Help & Support"),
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
                Text(txt("সাধারণ জিজ্ঞাসা (FAQ)", "Frequently Asked Questions"), style = MaterialTheme.typography.titleMedium)
            }
            items(faqs) { (q, a) ->
                GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                    Text(q, style = MaterialTheme.typography.titleSmall, color = CyanBright)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(a, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            item {
                GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                    Text(txt("সাপোর্ট টিকিট খুলুন", "Submit Support Ticket"), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("General", "Reward Inquiry", "Account Recovery", "Bug Report").forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text(txt("বিষয়", "Subject")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("ticket_subject_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text(txt("বিস্তারিত সমস্যা লিখুন", "Describe your issue")) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("ticket_message_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (subject.isNotBlank() && message.isNotBlank()) {
                                onSubmitTicket(category, subject, message)
                                subject = ""
                                message = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_ticket_btn")
                    ) {
                        Text(txt("টিকিট জমা দিন", "Submit Ticket"))
                    }
                }
            }

            item {
                Text(txt("আপনার টিকিটসমূহ", "Your Support Tickets"), style = MaterialTheme.typography.titleMedium)
            }
            items(tickets) { t ->
                GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${t.ticketCode} • ${t.subject}", style = MaterialTheme.typography.titleSmall)
                        Text(t.status, style = MaterialTheme.typography.labelSmall, color = if (t.status == "RESOLVED") EmeraldReward else GoldCoin)
                    }
                    Text(t.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    t.adminReply?.let { reply ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Admin: $reply", style = MaterialTheme.typography.bodySmall, color = EmeraldReward)
                    }
                }
            }
        }
    }
}

// =====================================================================
// SECTION 18: SETTINGS SCREEN
// =====================================================================
@Composable
fun SettingsScreen(
    prefs: AppPreferencesState,
    onSetLanguageBangla: (Boolean) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetSound: (Boolean) -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAdmin: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            EarnVerseSubTopBar(
                title = txt("সেটিংস", "Settings"),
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
                    Text(txt("ভাষা নির্বাচন (ডিফল্ট: বাংলা)", "Language (Default: Bangla)"), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = prefs.isBangla,
                            onClick = { onSetLanguageBangla(true) },
                            label = { Text("বাংলা (Bangla)") },
                            modifier = Modifier.testTag("lang_bn_chip")
                        )
                        FilterChip(
                            selected = !prefs.isBangla,
                            onClick = { onSetLanguageBangla(false) },
                            label = { Text("English") },
                            modifier = Modifier.testTag("lang_en_chip")
                        )
                    }
                }
            }

            item {
                GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                    Text(txt("থিম মোড", "Theme Mode"), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.name) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    NotifSwitchRow(txt("গেম ও কুইজ সাউন্ড এফেক্ট", "Sound & Haptic Feedback"), prefs.soundEnabled, onSetSound)
                }
            }

            item {
                GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenPrivacy)
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(txt("প্রাইভেসি ও কুকি সেটিংস", "Privacy & Cookie Settings"), style = MaterialTheme.typography.titleSmall)
                        Icon(Icons.Default.ChevronRight, contentDescription = null)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAdmin)
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(txt("অ্যাডমিন ড্যাশবোর্ড খুলুন", "Open Admin Dashboard"), style = MaterialTheme.typography.titleSmall)
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = VioletBright)
                    }
                }
            }
        }
    }
}

// =====================================================================
// SECTION 19: PRIVACY, COOKIE & CONSENT SETTINGS
// =====================================================================
@Composable
fun PrivacyConsentScreen(
    prefs: AppPreferencesState,
    onSaveConsents: (preferences: Boolean, analytics: Boolean, advertising: Boolean) -> Unit,
    onBack: () -> Unit
) {
    var prefStorage by remember(prefs) { mutableStateOf(prefs.consentPreferences) }
    var analyticsConsent by remember(prefs) { mutableStateOf(prefs.consentAnalytics) }
    var adsConsent by remember(prefs) { mutableStateOf(prefs.consentAdvertising) }

    Scaffold(
        topBar = {
            EarnVerseSubTopBar(
                title = txt("প্রাইভেসি ও কুকি সেটিংস", "Privacy & Consent"),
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
                    Text(txt("কনসেন্ট ও নিরাপদ স্টোরেজ", "Android Consent & Secure Token Management"), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        txt(
                            "প্রয়োজনীয় সেশন স্টোরেজ সর্বদা সক্রিয় থাকে। আমরা কখনোই ভুয়া অ্যাক্টিভিটি বা ভুয়া আয় তৈরিতে কুকি ব্যবহার করি না।",
                            "Necessary session storage is always active. Consents are never used to generate fake user activity or income."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    NotifSwitchRow(txt("প্রয়োজনীয় সেশন স্টোরেজ (আবশ্যিক)", "Necessary Session Storage (Required)"), true) {}
                    NotifSwitchRow(txt("প্রেফারেন্স স্টোরেজ", "Preference Storage"), prefStorage) { prefStorage = it }
                    NotifSwitchRow(txt("অ্যানালিটিক্স কনসেন্ট", "Analytics Consent"), analyticsConsent) { analyticsConsent = it }
                    NotifSwitchRow(txt("বিজ্ঞাপন কনসেন্ট (Start.io / Adsterra)", "Advertising Consent"), adsConsent) { adsConsent = it }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            prefStorage = false; analyticsConsent = false; adsConsent = false
                            onSaveConsents(false, false, false)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(txt("ঐচ্ছিক বাতিল", "Reject Optional"))
                    }
                    Button(
                        onClick = {
                            prefStorage = true; analyticsConsent = true; adsConsent = true
                            onSaveConsents(true, true, true)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(txt("সব গ্রহণ করুন", "Accept All"))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = { onSaveConsents(prefStorage, analyticsConsent, adsConsent) },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(txt("কাস্টম সেটিংস সংরক্ষণ করুন", "Save Custom Settings"))
                }
            }
        }
    }
}

// =====================================================================
// SECTION 20: ROLE-BASED ADMIN DASHBOARD & AUTOMATION CONTROLS
// =====================================================================
@Composable
fun AdminDashboardScreen(
    currentUser: UserEntity,
    allUsers: List<UserEntity>,
    totalGames: Int,
    totalQuizzes: Int,
    totalExams: Int,
    sponsorPool: SponsorFundingPoolEntity?,
    adNetworks: List<AdNetworkConfigEntity>,
    allWithdrawals: List<WithdrawalRequestEntity>,
    allReferrals: List<ReferralRecordEntity>,
    allTickets: List<SupportTicketEntity>,
    auditLogs: List<AuditLogEntity>,
    prefs: AppPreferencesState,
    adStatsSummary: String? = null,
    onSwitchRole: (String) -> Unit,
    onDepositSponsor: (source: String, gross: Double, expense: Double) -> Unit,
    onCreditVerifiedSelf: (Double) -> Unit,
    onProcessWithdrawal: (WithdrawalRequestEntity, Boolean) -> Unit,
    onApproveReferral: (ReferralRecordEntity) -> Unit,
    onUpdateRewardConfig: (Double, Double) -> Unit,
    onAddQuestion: (QuizQuestionEntity) -> Unit,
    onToggleUserStatus: (UserEntity) -> Unit,
    onUpdateAdNetwork: (AdNetworkConfigEntity) -> Unit,
    onSyncAdsterraStats: () -> Unit = {},
    onReplyTicket: (SupportTicketEntity, String) -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableStateOf("Overview") }
    val tabs = listOf("Overview", "Finance", "Ads", "Content", "Users", "Support", "Audit")
    val roles = listOf("USER", "SUPER_ADMIN", "FINANCE_ADMIN", "CONTENT_ADMIN", "SUPPORT_ADMIN")

    Scaffold(
        topBar = {
            EarnVerseSubTopBar(
                title = txt("অ্যাডমিন ড্যাশবোর্ড", "Admin Dashboard"),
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
            val isOwnerOrSuper = currentUser.role == "SUPER_ADMIN" ||
                currentUser.email.equals("dg12345678wq@gmail.com", ignoreCase = true)

            if (currentUser.role == "USER" && !isOwnerOrSuper) {
                item {
                    GlassStatCard(modifier = Modifier.fillMaxWidth(), borderColor = RoseAlert) {
                        Text(
                            txt("অ্যাডমিন অ্যাক্সেস সীমাবদ্ধ", "Admin Access Restricted"),
                            style = MaterialTheme.typography.titleMedium,
                            color = RoseAlert
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            txt(
                                "এই ড্যাশবোর্ডটি কেবল অনুমোদিত অ্যাডমিন (যেমন: dg12345678wq@gmail.com) অ্যাকাউন্টের জন্য সংরক্ষিত।",
                                "This panel is restricted to authorized Admin accounts (such as owner dg12345678wq@gmail.com)."
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                return@LazyColumn
            }

            // RBAC Role Switcher for Owner / Super Admin testing across Finance, Content, Support roles
            item {
                GlassStatCard(modifier = Modifier.fillMaxWidth(), borderColor = VioletBright.copy(alpha = 0.5f)) {
                    Text(txt("সক্রিয় অ্যাডমিন ভূমিকা (RBAC Access Control)", "Active Admin Role (RBAC Permission Gate)"), style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        roles.forEach { role ->
                            FilterChip(
                                selected = currentUser.role == role,
                                onClick = { if (isOwnerOrSuper) onSwitchRole(role) },
                                label = { Text(role) },
                                modifier = Modifier.testTag("role_chip_$role")
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEach { tab ->
                        FilterChip(selected = selectedTab == tab, onClick = { selectedTab = tab }, label = { Text(tab) })
                    }
                }
            }

            when (selectedTab) {
                "Overview" -> {
                    item {
                        val pool = sponsorPool ?: SponsorFundingPoolEntity()
                        GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                            Text(txt("প্ল্যাটফর্ম ওভারভিউ ও অটোমেশন", "Platform Overview & Automation"), style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            FundingRow(txt("মোট ব্যবহারকারী", "Total Users"), "${allUsers.size}")
                            FundingRow(txt("গেম সেশন", "Game Sessions"), "$totalGames")
                            FundingRow(txt("কুইজ অংশগ্রহণ", "Quiz Attempts"), "$totalQuizzes")
                            FundingRow(txt("পরীক্ষা অংশগ্রহণ", "Exam Submissions"), "$totalExams")
                            FundingRow(txt("যাচাইকৃত ফান্ড", "Verified Revenue"), AppLabels.formatBdt(pool.verifiedRevenueBdt))
                            FundingRow(txt("অপেক্ষমান উত্তোলন", "Pending Withdrawals"), "${allWithdrawals.count { it.status == "PENDING_REVIEW" }}")
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                txt(
                                    "অটোমেশন ইঞ্জিন সক্রিয়: XP, লেভেল আপগ্রেড, কুইজ/পরীক্ষা মূল্যায়ন ও ব্যাজ আনলক স্বয়ংক্রিয়ভাবে চলে।",
                                    "Automation Active: XP, Level Ups, Quiz/Exam grading & Achievement unlocks run automatically."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldReward
                            )
                        }
                    }
                }

                "Finance" -> {
                    item {
                        var source by remember { mutableStateOf("Sponsor Agreement #BD-01") }
                        var gross by remember { mutableStateOf("500") }
                        var expense by remember { mutableStateOf("50") }
                        var refRate by remember { mutableStateOf(prefs.referralRewardBdt.toString()) }
                        var minWd by remember { mutableStateOf(prefs.minWithdrawalBdt.toString()) }

                        GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                            Text(txt("স্পন্সর ফান্ডিং পুল ডিপোজিট", "Record Verified Sponsor Funding"), style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(value = source, onValueChange = { source = it }, label = { Text("Source / Agreement") }, modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = gross, onValueChange = { gross = it }, label = { Text("Gross ৳") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = expense, onValueChange = { expense = it }, label = { Text("Expense ৳") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { onDepositSponsor(source, gross.toDoubleOrNull() ?: 0.0, expense.toDoubleOrNull() ?: 0.0) },
                                modifier = Modifier.fillMaxWidth().testTag("admin_deposit_sponsor_btn")
                            ) {
                                Text(txt("যাচাইকৃত স্পন্সর ফান্ড যোগ করুন", "Deposit Verified Sponsor Funds"))
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { onCreditVerifiedSelf(120.0) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(txt("ফান্ড থেকে ৳120 স্পন্সর পুরস্কার ক্রেডিট টেস্ট", "Credit ৳120 Verified Sponsor Reward"))
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                            Text(txt("রেফারেল (৳5/৳6) ও উত্তোলন সীমা", "Referral Rate & Min Withdrawal"), style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = refRate, onValueChange = { refRate = it }, label = { Text("Referral ৳") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = minWd, onValueChange = { minWd = it }, label = { Text("Min WD ৳") }, modifier = Modifier.weight(1f))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { onUpdateRewardConfig(refRate.toDoubleOrNull() ?: 5.0, minWd.toDoubleOrNull() ?: 100.0) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(txt("কনফিগ সংরক্ষণ", "Save Config"))
                            }
                        }
                    }

                    item {
                        val bkashOk = GatewayAndAdClients.isBkashConfigured()
                        val nagadOk = GatewayAndAdClients.isNagadConfigured()
                        GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                            Text(txt("পেমেন্ট গেটওয়ে API স্ট্যাটাস (Secrets)", "Payment Gateway API Status (Secrets)"), style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(6.dp))
                            FundingRow(
                                "bKash Tokenized API",
                                if (bkashOk) txt("সক্রিয়", "Configured") else txt("Secrets-এ যুক্ত নেই", "Missing in Secrets")
                            )
                            FundingRow(
                                "Nagad Merchant API",
                                if (nagadOk) txt("সক্রিয়", "Configured") else txt("Secrets-এ যুক্ত নেই", "Missing in Secrets")
                            )
                        }
                    }

                    items(allWithdrawals.filter { it.status == "PENDING_REVIEW" }) { w ->
                        GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${w.referenceCode} • ${w.method} (${w.accountMasked}) • ${AppLabels.formatBdt(w.amountBdt)}", style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onProcessWithdrawal(w, true) }, modifier = Modifier.weight(1f)) {
                                    Text(txt("কনফার্ম", "Confirm"))
                                }
                                OutlinedButton(onClick = { onProcessWithdrawal(w, false) }, modifier = Modifier.weight(1f)) {
                                    Text(txt("বাতিল", "Reject"), color = RoseAlert)
                                }
                            }
                        }
                    }

                    items(allReferrals.filter { it.status == "PENDING" }) { r ->
                        GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Referral: ${r.referredUsername} -> ${r.referrerUserId}", style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(onClick = { onApproveReferral(r) }) {
                                Text(txt("রেফারেল অনুমোদন করুন", "Approve Referral"))
                            }
                        }
                    }
                }

                "Ads" -> {
                    item {
                        val startIoOk = GatewayAndAdClients.isStartIoSecretConfigured()
                        val adsterraOk = GatewayAndAdClients.isAdsterraSecretConfigured()
                        GlassStatCard(modifier = Modifier.fillMaxWidth(), borderColor = GoldCoin.copy(alpha = 0.5f)) {
                            Text(
                                txt(
                                    "বিজ্ঞাপন নীতি: কখনোই ভুয়া ক্লিক বা ইম্প্রেশন তৈরি করবেন না। অ্যাড নেটওয়ার্কের অনুমোদনের আগে প্রোডাকশন মোড চালু করবেন না।",
                                    "Ad Compliance: Never incentivize clicks or generate artificial impressions. Obtain publisher approval before production."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldLight
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FundingRow(
                                "Start.io App ID (Secret)",
                                if (startIoOk) txt("যুক্ত আছে", "Configured") else txt("Secrets-এ নেই", "Missing in Secrets")
                            )
                            FundingRow(
                                "Adsterra API Token (Secret)",
                                if (adsterraOk) txt("যুক্ত আছে", "Configured") else txt("Secrets-এ নেই", "Missing in Secrets")
                            )
                            adStatsSummary?.let { summary ->
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(summary, style = MaterialTheme.typography.bodySmall, color = CyanBright)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = onSyncAdsterraStats,
                                modifier = Modifier.fillMaxWidth().testTag("admin_sync_adsterra_btn")
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(txt("Adsterra লাইভ স্ট্যাটাস সিঙ্ক করুন", "Sync Adsterra Live Stats"))
                            }
                        }
                    }
                    items(adNetworks) { net ->
                        var pubId by remember(net.networkId, net.publisherAppId) { mutableStateOf(net.publisherAppId) }
                        var enabled by remember(net.networkId, net.enabled) { mutableStateOf(net.enabled) }
                        var testMode by remember(net.networkId, net.testMode) { mutableStateOf(net.testMode) }

                        GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                            Text(net.displayName, style = MaterialTheme.typography.titleMedium)
                            Text("Status: ${net.approvalStatus} • ${net.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = pubId,
                                onValueChange = { pubId = it },
                                label = { Text("Publisher App / Placement ID") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            NotifSwitchRow(txt("অ্যাডাপ্টার সক্রিয়", "Adapter Enabled"), enabled) { enabled = it }
                            NotifSwitchRow(txt("টেস্ট মোড", "Test Mode"), testMode) { testMode = it }
                            Button(
                                onClick = { onUpdateAdNetwork(net.copy(publisherAppId = pubId, enabled = enabled, testMode = testMode)) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(txt("অ্যাড কনফিগ সেভ", "Save Adapter Config"))
                            }
                        }
                    }
                }

                "Content" -> {
                    item {
                        var catBn by remember { mutableStateOf("বাংলাদেশ বিষয়াবলি") }
                        var qBn by remember { mutableStateOf("") }
                        var optA by remember { mutableStateOf("") }
                        var optB by remember { mutableStateOf("") }
                        var optC by remember { mutableStateOf("") }
                        var optD by remember { mutableStateOf("") }
                        var correctIdx by remember { mutableIntStateOf(0) }
                        var expBn by remember { mutableStateOf("") }

                        GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                            Text(txt("নতুন বাংলা কুইজ প্রশ্ন যোগ করুন", "Add New Bangla Question"), style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(value = catBn, onValueChange = { catBn = it }, label = { Text("Category (Bangla)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = qBn, onValueChange = { qBn = it }, label = { Text("Question (Bangla)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D") }, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                (0..3).forEach { i ->
                                    FilterChip(selected = correctIdx == i, onClick = { correctIdx = i }, label = { Text("Ans ${'A' + i}") })
                                }
                            }
                            OutlinedTextField(value = expBn, onValueChange = { expBn = it }, label = { Text("Explanation") }, modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    if (qBn.isNotBlank() && optA.isNotBlank() && optB.isNotBlank()) {
                                        onAddQuestion(
                                            QuizQuestionEntity(
                                                categoryBn = catBn,
                                                categoryEn = catBn,
                                                difficulty = "MEDIUM",
                                                questionBn = qBn,
                                                questionEn = qBn,
                                                optionA = optA,
                                                optionB = optB,
                                                optionC = optC.ifBlank { "-" },
                                                optionD = optD.ifBlank { "-" },
                                                correctIndex = correctIdx,
                                                explanationBn = expBn.ifBlank { "Verified by Content Admin" },
                                                explanationEn = expBn.ifBlank { "Verified by Content Admin" }
                                            )
                                        )
                                        qBn = ""; optA = ""; optB = ""; optC = ""; optD = ""; expBn = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(txt("প্রশ্নব্যাংকে যুক্ত করুন", "Add to Question Bank"))
                            }
                        }
                    }
                }

                "Users" -> {
                    items(allUsers) { u ->
                        GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${u.username} (${u.role})", style = MaterialTheme.typography.titleSmall)
                                    Text("${u.email} • Status: ${u.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(onClick = { onToggleUserStatus(u) }) {
                                    Text(if (u.status == "ACTIVE") txt("সাসপেন্ড", "Suspend") else txt("সক্রিয়", "Activate"))
                                }
                            }
                        }
                    }
                }

                "Support" -> {
                    items(allTickets) { t ->
                        var replyText by remember(t.id) { mutableStateOf("") }
                        GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${t.ticketCode} • ${t.subject} (${t.status})", style = MaterialTheme.typography.titleSmall)
                            Text(t.message, style = MaterialTheme.typography.bodySmall)
                            if (t.status != "RESOLVED") {
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(value = replyText, onValueChange = { replyText = it }, label = { Text("Admin Reply") }, modifier = Modifier.fillMaxWidth())
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(onClick = { if (replyText.isNotBlank()) onReplyTicket(t, replyText) }) {
                                    Text(txt("সমাধান করুন", "Resolve Ticket"))
                                }
                            }
                        }
                    }
                }

                "Audit" -> {
                    val fmt = SimpleDateFormat("dd MMM HH:mm:ss", Locale.US)
                    items(auditLogs) { log ->
                        GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${log.action} • ${log.actorRole}", style = MaterialTheme.typography.titleSmall, color = CyanBright)
                            Text("${log.target}: ${log.details}", style = MaterialTheme.typography.bodySmall)
                            Text(fmt.format(Date(log.createdAt)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
