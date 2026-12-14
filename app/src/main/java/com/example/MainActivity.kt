package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.auth.authStateFlow
import com.example.core.auth.signOutWithCredentialManager
import com.example.core.i18n.LocalIsBangla
import com.example.core.i18n.txt
import com.example.data.local.AppPreferencesState
import com.example.data.local.EarnVerseDatabase
import com.example.data.local.UserPreferencesManager
import com.example.data.remote.EarnVerseFirestoreRepository
import com.example.data.remote.UiState
import com.example.ui.components.FloatingStatusBanner
import com.example.ui.components.GlassStatCard
import com.example.ui.screens.*
import com.example.ui.theme.EarnVerseTheme
import com.example.ui.theme.RoseAlert
import com.example.ui.viewmodel.EarnVerseViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val GAMES = "games"
    const val QUIZ = "quiz"
    const val EXAM = "exam"
    const val WALLET = "wallet"
    const val LEVELS = "levels"
    const val LEADERBOARD = "leaderboard"
    const val REFERRAL = "referral"
    const val WITHDRAWAL = "withdrawal"
    const val PROFILE = "profile"
    const val ACHIEVEMENTS = "achievements"
    const val NOTIFICATIONS = "notifications"
    const val SUPPORT = "support"
    const val SETTINGS = "settings"
    const val PRIVACY = "privacy"
    const val ADMIN = "admin"
}

private data class NavTab(
    val route: String,
    val labelBn: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EarnVerseRoot()
        }
    }
}

@Composable
fun EarnVerseRoot() {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val prefsManager = remember(appContext) { UserPreferencesManager(appContext) }
    val prefs by prefsManager.preferencesFlow.collectAsStateWithLifecycle(initialValue = AppPreferencesState())
    val scope = rememberCoroutineScope()

    var splashDone by remember { mutableStateOf(false) }
    val firebaseUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    // Pre-seed bundled Room question bank in the background immediately so Quiz & Exam tabs open instantly.
    LaunchedEffect(appContext) {
        val db = EarnVerseDatabase.getInstance(appContext)
        val repo = EarnVerseFirestoreRepository(
            context = appContext,
            db = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id)),
            auth = Firebase.auth,
            localDao = db.dao(),
            prefs = prefsManager
        )
        repo.ensureBundledQuizBankSeeded()
    }

    CompositionLocalProvider(LocalIsBangla provides prefs.isBangla) {
        EarnVerseTheme(themeMode = prefs.themeMode) {
            when {
                !splashDone -> {
                    SplashScreen(
                        onSplashFinished = { splashDone = true }
                    )
                }
                !prefs.hasCompletedOnboarding -> {
                    OnboardingScreen(
                        isBangla = prefs.isBangla,
                        onToggleLanguage = { isBn -> scope.launch { prefsManager.setBanglaLanguage(isBn) } },
                        onFinish = { scope.launch { prefsManager.setOnboardingDone(true) } }
                    )
                }
                firebaseUser == null -> {
                    GoogleAuthScreen(
                        isBangla = prefs.isBangla,
                        onToggleLanguage = { isBn -> scope.launch { prefsManager.setBanglaLanguage(isBn) } },
                        onAuthSuccess = { /* authStateFlow advances immediately */ }
                    )
                }
                else -> {
                    val user = firebaseUser!!
                    val isOwnerVerified = user.email.equals(EarnVerseFirestoreRepository.OWNER_EMAIL, ignoreCase = true) &&
                        user.isEmailVerified
                    key(user.uid) {
                        AuthenticatedEarnVerseShell(
                            currentUserId = user.uid,
                            isOwnerVerified = isOwnerVerified,
                            prefsManager = prefsManager
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedEarnVerseShell(
    currentUserId: String,
    isOwnerVerified: Boolean,
    prefsManager: UserPreferencesManager
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val viewModel: EarnVerseViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(dbId)
                val localDb = EarnVerseDatabase.getInstance(app)
                val repo = EarnVerseFirestoreRepository(
                    context = app,
                    db = firestore,
                    auth = Firebase.auth,
                    localDao = localDb.dao(),
                    prefs = prefsManager
                )
                EarnVerseViewModel(repo, currentUserId, isOwnerVerified)
            }
        }
    )

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val activeUserState by viewModel.activeUserState.collectAsStateWithLifecycle()
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val leaderboardUsers by viewModel.leaderboardUsers.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val questions by viewModel.questions.collectAsStateWithLifecycle()
    val sessions by viewModel.userSessions.collectAsStateWithLifecycle()
    val quizAttempts by viewModel.quizAttempts.collectAsStateWithLifecycle()
    val examResults by viewModel.examResults.collectAsStateWithLifecycle()
    val userGameScores by viewModel.userGameScores.collectAsStateWithLifecycle()
    val transactions by viewModel.walletTransactions.collectAsStateWithLifecycle()
    val referrals by viewModel.referrals.collectAsStateWithLifecycle()
    val withdrawals by viewModel.userWithdrawals.collectAsStateWithLifecycle()
    val achievements by viewModel.achievements.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val userTickets by viewModel.userTickets.collectAsStateWithLifecycle()
    val sponsorPool by viewModel.sponsorPool.collectAsStateWithLifecycle()
    val rewardSettings by viewModel.rewardSettings.collectAsStateWithLifecycle()
    val adNetworks by viewModel.adNetworks.collectAsStateWithLifecycle()
    val allWithdrawals by viewModel.allWithdrawals.collectAsStateWithLifecycle()
    val allReferrals by viewModel.allReferrals.collectAsStateWithLifecycle()
    val allTickets by viewModel.allTickets.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val banner by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val exportedJson by viewModel.exportedJson.collectAsStateWithLifecycle()
    val adStatsSummary by viewModel.adStatsSummary.collectAsStateWithLifecycle()

    LaunchedEffect(banner) {
        if (banner != null) {
            delay(3500L)
            viewModel.clearBanner()
        }
    }

    val effectiveReferralBdt = rewardSettings?.referralRewardBdt ?: prefs.referralRewardBdt
    val effectiveMinWithdrawalBdt = rewardSettings?.minWithdrawalBdt ?: prefs.minWithdrawalBdt
    val statsPool = adminUsers.ifEmpty { leaderboardUsers }
    val totalGameCount = remember(statsPool) { statsPool.sumOf { it.totalGamesPlayed } }
    val totalQuizCount = remember(statsPool) { statsPool.sumOf { it.totalQuizzesTaken } }
    val totalExamCount = remember(statsPool) { statsPool.sumOf { it.totalExamsTaken } }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME

    val topLevelTabs = remember {
        listOf(
            NavTab(Routes.HOME, "হোম", "Home", Icons.Filled.Home, Icons.Outlined.Home),
            NavTab(Routes.GAMES, "গেমস", "Games", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
            NavTab(Routes.QUIZ, "কুইজ", "Quiz", Icons.Filled.Quiz, Icons.Outlined.Quiz),
            NavTab(Routes.EXAM, "পরীক্ষা", "Exam", Icons.Filled.School, Icons.Outlined.School),
            NavTab(Routes.WALLET, "ওয়ালেট", "Wallet", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet)
        )
    }
    val showMainNav = currentRoute in topLevelTabs.map { it.route } && activeUser != null

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showMainNav && !useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topLevelTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = txt(tab.labelBn, tab.labelEn)
                                    )
                                },
                                label = { Text(txt(tab.labelBn, tab.labelEn)) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showMainNav && useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        Spacer(modifier = Modifier.height(12.dp))
                        topLevelTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = txt(tab.labelBn, tab.labelEn)
                                    )
                                },
                                label = { Text(txt(tab.labelBn, tab.labelEn)) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val user = activeUser
                    when {
                        activeUserState is UiState.Error -> {
                            val err = (activeUserState as UiState.Error).message
                            Box(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                GlassStatCard(
                                    modifier = Modifier.widthIn(max = 460.dp),
                                    borderColor = RoseAlert
                                ) {
                                    Text(
                                        txt("ক্লাউড সিঙ্ক সমস্যা হয়েছে", "Cloud Sync Error"),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = RoseAlert
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(err, style = MaterialTheme.typography.bodySmall)
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = { viewModel.retryInitialization() },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(txt("পুনরায় চেষ্টা করুন", "Retry"))
                                        }
                                        OutlinedButton(
                                            onClick = { signOutWithCredentialManager(context, scope) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(txt("সাইন-আউট", "Sign Out"))
                                        }
                                    }
                                }
                            }
                        }

                        user == null -> {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator()
                                    Text(
                                        txt("আপনার ক্লাউড অ্যাকাউন্ট লোড হচ্ছে...", "Syncing your cloud profile..."),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    TextButton(
                                        onClick = { signOutWithCredentialManager(context, scope) }
                                    ) {
                                        Text(txt("অন্য অ্যাকাউন্ট ব্যবহার করুন", "Switch Google Account"))
                                    }
                                }
                            }
                        }

                        else -> {
                            NavHost(
                                navController = navController,
                                startDestination = Routes.HOME,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable(Routes.HOME) {
                                    HomeDashboardScreen(
                                        user = user,
                                        unreadNotifications = notifications.count { !it.isRead },
                                        onClaimDailyCheckIn = { viewModel.claimDailyCheckIn() },
                                        onNavigate = { route -> navController.navigate(route) }
                                    )
                                }

                                composable(Routes.GAMES) {
                                    GameCenterScreen(
                                        user = user,
                                        recentScores = userGameScores,
                                        onRecordGame = { gt, map, sc, coins, st, sec ->
                                            viewModel.recordGameResult(gt, map, sc, coins, st, sec)
                                        },
                                        onBuyUpgrade = { cost, lBn, lEn, ok ->
                                            viewModel.buyGameUpgrade(cost, lBn, lEn, ok)
                                        }
                                    )
                                }

                                composable(Routes.QUIZ) {
                                    QuizCenterScreen(
                                        allQuestions = questions,
                                        attempts = quizAttempts,
                                        onToggleBookmark = { viewModel.toggleBookmark(it) },
                                        onQuizCompleted = { mode, cat, diff, total, correct, sec, cb ->
                                            viewModel.recordQuizAttempt(mode, cat, diff, total, correct, sec, cb)
                                        }
                                    )
                                }

                                composable(Routes.EXAM) {
                                    ExamCenterScreen(
                                        allQuestions = questions,
                                        examResults = examResults,
                                        onSubmitExam = { key, type, tBn, tEn, tot, cor, sec, cb ->
                                            viewModel.submitExam(key, type, tBn, tEn, tot, cor, sec, cb)
                                        }
                                    )
                                }

                                composable(Routes.WALLET) {
                                    RewardWalletScreen(
                                        user = user,
                                        transactions = transactions,
                                        sponsorPool = sponsorPool,
                                        onNavigateWithdrawal = { navController.navigate(Routes.WITHDRAWAL) }
                                    )
                                }

                                composable(Routes.LEVELS) {
                                    LevelCenterScreen(user = user, onBack = { navController.popBackStack() })
                                }

                                composable(Routes.LEADERBOARD) {
                                    LeaderboardScreen(
                                        currentUser = user,
                                        allUsers = leaderboardUsers,
                                        topGameScores = userGameScores,
                                        allReferrals = referrals,
                                        onUpdatePublicAlias = { alias, av -> viewModel.updateProfile(alias, av) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(Routes.REFERRAL) {
                                    ReferralCenterScreen(
                                        user = user,
                                        referrals = referrals,
                                        referralRewardBdt = effectiveReferralBdt,
                                        onApplyReferralCode = { code -> viewModel.applyReferralCode(code) },
                                        onCopyNotice = { viewModel.showBanner(it) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(Routes.WITHDRAWAL) {
                                    WithdrawalCenterScreen(
                                        user = user,
                                        minWithdrawalBdt = effectiveMinWithdrawalBdt,
                                        withdrawals = withdrawals,
                                        onSubmitWithdrawal = { m, acc, amt -> viewModel.requestWithdrawal(m, acc, amt) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(Routes.PROFILE) {
                                    UserProfileScreen(
                                        user = user,
                                        sessions = sessions,
                                        achievements = achievements,
                                        referralCount = referrals.size,
                                        exportedJson = exportedJson,
                                        onSelectAvatar = { av -> viewModel.updateProfile(user.publicAlias, av) },
                                        onRevokeSession = { sid -> viewModel.revokeSession(sid) },
                                        onExportData = { viewModel.exportMyData() },
                                        onClearExport = { viewModel.clearExportedJson() },
                                        onLogout = { signOutWithCredentialManager(context, scope) },
                                        onDeleteAccount = {
                                            viewModel.deleteAccount {
                                                signOutWithCredentialManager(context, scope)
                                            }
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(Routes.ACHIEVEMENTS) {
                                    AchievementCenterScreen(
                                        achievements = achievements,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(Routes.NOTIFICATIONS) {
                                    NotificationCenterScreen(
                                        notifications = notifications,
                                        prefs = prefs,
                                        onMarkRead = { viewModel.markNotificationRead(it) },
                                        onMarkAllRead = { viewModel.markAllNotificationsRead() },
                                        onUpdateNotifPrefs = { q, e, l, r, s ->
                                            viewModel.updateNotificationPrefs(q, e, l, r, s)
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(Routes.SUPPORT) {
                                    HelpSupportScreen(
                                        tickets = userTickets,
                                        onSubmitTicket = { cat, sub, msg -> viewModel.submitSupportTicket(cat, sub, msg) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(Routes.SETTINGS) {
                                    SettingsScreen(
                                        prefs = prefs,
                                        onSetLanguageBangla = { viewModel.setLanguageBangla(it) },
                                        onSetThemeMode = { viewModel.setThemeMode(it) },
                                        onSetSound = { viewModel.setSoundEnabled(it) },
                                        onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                                        onOpenAdmin = { navController.navigate(Routes.ADMIN) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(Routes.PRIVACY) {
                                    PrivacyConsentScreen(
                                        prefs = prefs,
                                        onSaveConsents = { p, a, ads -> viewModel.updateConsents(p, a, ads) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(Routes.ADMIN) {
                                    AdminDashboardScreen(
                                        currentUser = user,
                                        allUsers = adminUsers,
                                        totalGames = totalGameCount,
                                        totalQuizzes = totalQuizCount,
                                        totalExams = totalExamCount,
                                        sponsorPool = sponsorPool,
                                        adNetworks = adNetworks,
                                        allWithdrawals = allWithdrawals,
                                        allReferrals = allReferrals,
                                        allTickets = allTickets,
                                        auditLogs = auditLogs,
                                        prefs = prefs,
                                        adStatsSummary = adStatsSummary,
                                        onSwitchRole = { viewModel.switchRole(it) },
                                        onDepositSponsor = { s, g, e -> viewModel.adminDepositSponsorFunds(s, g, e) },
                                        onCreditVerifiedSelf = { viewModel.adminCreditSelfFromVerifiedPool(it) },
                                        onProcessWithdrawal = { w, app -> viewModel.adminProcessWithdrawal(w, app) },
                                        onApproveReferral = { viewModel.adminApproveReferral(it) },
                                        onUpdateRewardConfig = { r, m -> viewModel.adminUpdateReferralAndMinWithdrawal(r, m) },
                                        onAddQuestion = { viewModel.adminAddQuestion(it) },
                                        onToggleUserStatus = { viewModel.adminToggleUserStatus(it) },
                                        onUpdateAdNetwork = { viewModel.adminUpdateAdNetwork(it) },
                                        onSyncAdsterraStats = { viewModel.syncAdsterraStats() },
                                        onReplyTicket = { t, r -> viewModel.adminReplyTicket(t, r) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }

                    FloatingStatusBanner(
                        message = banner?.text,
                        isError = banner?.isError ?: false,
                        onDismiss = { viewModel.clearBanner() },
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
            }
        }
    }
}
