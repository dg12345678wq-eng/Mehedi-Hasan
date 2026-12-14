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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.i18n.LocalIsBangla
import com.example.core.i18n.txt
import com.example.ui.components.FloatingStatusBanner
import com.example.ui.screens.*
import com.example.ui.theme.EarnVerseTheme
import com.example.ui.viewmodel.EarnVerseViewModel
import kotlinx.coroutines.delay

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val REGISTER = "register"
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
            val viewModel: EarnVerseViewModel = viewModel()
            EarnVerseApp(viewModel)
        }
    }
}

@Composable
fun EarnVerseApp(viewModel: EarnVerseViewModel) {
    val isReady by viewModel.isReady.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val questions by viewModel.questions.collectAsStateWithLifecycle()
    val sessions by viewModel.userSessions.collectAsStateWithLifecycle()
    val quizAttempts by viewModel.quizAttempts.collectAsStateWithLifecycle()
    val examResults by viewModel.examResults.collectAsStateWithLifecycle()
    val userGameScores by viewModel.userGameScores.collectAsStateWithLifecycle()
    val topGameScores by viewModel.topGameScores.collectAsStateWithLifecycle()
    val transactions by viewModel.walletTransactions.collectAsStateWithLifecycle()
    val referrals by viewModel.referrals.collectAsStateWithLifecycle()
    val withdrawals by viewModel.userWithdrawals.collectAsStateWithLifecycle()
    val achievements by viewModel.achievements.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val userTickets by viewModel.userTickets.collectAsStateWithLifecycle()
    val sponsorPool by viewModel.sponsorPool.collectAsStateWithLifecycle()
    val adNetworks by viewModel.adNetworks.collectAsStateWithLifecycle()
    val allWithdrawals by viewModel.allWithdrawals.collectAsStateWithLifecycle()
    val allReferrals by viewModel.allReferrals.collectAsStateWithLifecycle()
    val allTickets by viewModel.allTickets.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val totalQuizCount by viewModel.totalQuizCount.collectAsStateWithLifecycle()
    val totalExamCount by viewModel.totalExamCount.collectAsStateWithLifecycle()
    val totalGameCount by viewModel.totalGameCount.collectAsStateWithLifecycle()
    val banner by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val exportedJson by viewModel.exportedJson.collectAsStateWithLifecycle()

    LaunchedEffect(banner) {
        if (banner != null) {
            delay(3500L)
            viewModel.clearBanner()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.SPLASH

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

    CompositionLocalProvider(LocalIsBangla provides prefs.isBangla) {
        EarnVerseTheme(themeMode = prefs.themeMode) {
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
                            NavHost(
                                navController = navController,
                                startDestination = Routes.SPLASH,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable(Routes.SPLASH) {
                                    SplashScreen(
                                        isReady = isReady,
                                        hasCompletedOnboarding = prefs.hasCompletedOnboarding,
                                        isLoggedIn = activeUser != null,
                                        onNavigateNext = { target ->
                                            navController.navigate(target) {
                                                popUpTo(Routes.SPLASH) { inclusive = true }
                                            }
                                        }
                                    )
                                }

                                composable(Routes.ONBOARDING) {
                                    OnboardingScreen(
                                        isBangla = prefs.isBangla,
                                        onToggleLanguage = { viewModel.setLanguageBangla(it) },
                                        onFinish = {
                                            viewModel.completeOnboarding()
                                            navController.navigate(if (activeUser != null) Routes.HOME else Routes.LOGIN) {
                                                popUpTo(Routes.ONBOARDING) { inclusive = true }
                                            }
                                        }
                                    )
                                }

                                composable(Routes.LOGIN) {
                                    LoginScreen(
                                        isBangla = prefs.isBangla,
                                        onToggleLanguage = { viewModel.setLanguageBangla(it) },
                                        onLogin = { id, pass ->
                                            viewModel.login(id, pass) {
                                                navController.navigate(Routes.HOME) {
                                                    popUpTo(Routes.LOGIN) { inclusive = true }
                                                }
                                            }
                                        },
                                        onResetPassword = { email, newPass ->
                                            viewModel.resetPassword(email, newPass) {}
                                        },
                                        onNavigateRegister = { navController.navigate(Routes.REGISTER) }
                                    )
                                }

                                composable(Routes.REGISTER) {
                                    RegisterScreen(
                                        onRegister = { u, e, p, ref ->
                                            viewModel.register(u, e, p, ref) {
                                                navController.navigate(Routes.HOME) {
                                                    popUpTo(Routes.LOGIN) { inclusive = true }
                                                }
                                            }
                                        },
                                        onNavigateLogin = { navController.popBackStack() }
                                    )
                                }

                                composable(Routes.HOME) {
                                    val user = activeUser
                                    if (user == null) {
                                        LaunchedEffect(Unit) {
                                            navController.navigate(Routes.LOGIN) {
                                                popUpTo(Routes.HOME) { inclusive = true }
                                            }
                                        }
                                    } else {
                                        HomeDashboardScreen(
                                            user = user,
                                            unreadNotifications = notifications.count { !it.isRead },
                                            onClaimDailyCheckIn = { viewModel.claimDailyCheckIn() },
                                            onNavigate = { route -> navController.navigate(route) }
                                        )
                                    }
                                }

                                composable(Routes.GAMES) {
                                    activeUser?.let { user ->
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
                                    activeUser?.let { user ->
                                        RewardWalletScreen(
                                            user = user,
                                            transactions = transactions,
                                            sponsorPool = sponsorPool,
                                            onNavigateWithdrawal = { navController.navigate(Routes.WITHDRAWAL) }
                                        )
                                    }
                                }

                                composable(Routes.LEVELS) {
                                    activeUser?.let { user ->
                                        LevelCenterScreen(user = user, onBack = { navController.popBackStack() })
                                    }
                                }

                                composable(Routes.LEADERBOARD) {
                                    activeUser?.let { user ->
                                        LeaderboardScreen(
                                            currentUser = user,
                                            allUsers = allUsers,
                                            topGameScores = topGameScores,
                                            allReferrals = allReferrals,
                                            onUpdatePublicAlias = { alias, av -> viewModel.updateProfile(alias, av) },
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                }

                                composable(Routes.REFERRAL) {
                                    activeUser?.let { user ->
                                        ReferralCenterScreen(
                                            user = user,
                                            referrals = referrals,
                                            referralRewardBdt = prefs.referralRewardBdt,
                                            onCopyNotice = { viewModel.showBanner(it) },
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                }

                                composable(Routes.WITHDRAWAL) {
                                    activeUser?.let { user ->
                                        WithdrawalCenterScreen(
                                            user = user,
                                            minWithdrawalBdt = prefs.minWithdrawalBdt,
                                            withdrawals = withdrawals,
                                            onSubmitWithdrawal = { m, acc, amt -> viewModel.requestWithdrawal(m, acc, amt) },
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                }

                                composable(Routes.PROFILE) {
                                    activeUser?.let { user ->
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
                                            onLogout = {
                                                viewModel.logout {
                                                    navController.navigate(Routes.LOGIN) {
                                                        popUpTo(0) { inclusive = true }
                                                    }
                                                }
                                            },
                                            onDeleteAccount = {
                                                viewModel.deleteAccount {
                                                    navController.navigate(Routes.REGISTER) {
                                                        popUpTo(0) { inclusive = true }
                                                    }
                                                }
                                            },
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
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
                                        onUpdateNotifPrefs = { q, e, l, r, s -> viewModel.updateNotificationPrefs(q, e, l, r, s) },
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
                                    activeUser?.let { user ->
                                        AdminDashboardScreen(
                                            currentUser = user,
                                            allUsers = allUsers,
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
                                            onSwitchRole = { viewModel.switchRole(it) },
                                            onDepositSponsor = { s, g, e -> viewModel.adminDepositSponsorFunds(s, g, e) },
                                            onCreditVerifiedSelf = { viewModel.adminCreditSelfFromVerifiedPool(it) },
                                            onProcessWithdrawal = { w, app -> viewModel.adminProcessWithdrawal(w, app) },
                                            onApproveReferral = { viewModel.adminApproveReferral(it) },
                                            onUpdateRewardConfig = { r, m -> viewModel.adminUpdateReferralAndMinWithdrawal(r, m) },
                                            onAddQuestion = { viewModel.adminAddQuestion(it) },
                                            onToggleUserStatus = { viewModel.adminToggleUserStatus(it) },
                                            onUpdateAdNetwork = { viewModel.adminUpdateAdNetwork(it) },
                                            onReplyTicket = { t, r -> viewModel.adminReplyTicket(t, r) },
                                            onBack = { navController.popBackStack() }
                                        )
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
    }
}
