package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.engine.BdPaymentMethod
import com.example.data.local.*
import com.example.data.repository.EarnVerseRepository
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class UiBannerMessage(
    val text: String,
    val isError: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class EarnVerseViewModel(application: Application) : AndroidViewModel(application) {

    private val db = EarnVerseDatabase.getInstance(application)
    private val prefsManager = UserPreferencesManager(application)
    val repo = EarnVerseRepository(application, db.dao(), prefsManager)

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _bannerMessage = MutableStateFlow<UiBannerMessage?>(null)
    val bannerMessage: StateFlow<UiBannerMessage?> = _bannerMessage.asStateFlow()

    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    val preferences: StateFlow<AppPreferencesState> = repo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferencesState())

    val activeUser: StateFlow<UserEntity?> = preferences
        .map { it.activeUserId }
        .distinctUntilChanged()
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) flowOf(null) else repo.observeUser(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allUsers: StateFlow<List<UserEntity>> = repo.allUsersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val questions: StateFlow<List<QuizQuestionEntity>> = repo.allQuestionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarkedQuestions: StateFlow<List<QuizQuestionEntity>> = repo.bookmarkedQuestionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userSessions: StateFlow<List<UserSessionEntity>> = activeUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observeSessions(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quizAttempts: StateFlow<List<QuizAttemptEntity>> = activeUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observeQuizAttempts(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val examResults: StateFlow<List<ExamResultEntity>> = activeUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observeExamResults(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userGameScores: StateFlow<List<GameScoreEntity>> = activeUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observeUserGameScores(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topGameScores: StateFlow<List<GameScoreEntity>> = repo.topGameScoresFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val walletTransactions: StateFlow<List<WalletTransactionEntity>> = activeUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observeWalletTransactions(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val referrals: StateFlow<List<ReferralRecordEntity>> = activeUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observeReferrals(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userWithdrawals: StateFlow<List<WithdrawalRequestEntity>> = activeUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observeUserWithdrawals(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val achievements: StateFlow<List<AchievementProgressEntity>> = activeUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observeAchievements(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = activeUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observeNotifications(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userTickets: StateFlow<List<SupportTicketEntity>> = activeUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observeUserTickets(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sponsorPool: StateFlow<SponsorFundingPoolEntity?> = repo.sponsorPoolFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val adNetworks: StateFlow<List<AdNetworkConfigEntity>> = repo.adNetworksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWithdrawals: StateFlow<List<WithdrawalRequestEntity>> = repo.allWithdrawalsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReferrals: StateFlow<List<ReferralRecordEntity>> = repo.allReferralsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTickets: StateFlow<List<SupportTicketEntity>> = repo.allTicketsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = repo.auditLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalQuizCount: StateFlow<Int> = repo.totalQuizCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalExamCount: StateFlow<Int> = repo.totalExamCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalGameCount: StateFlow<Int> = repo.totalGameCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
            _isReady.value = true
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(text: String, isError: Boolean = false) {
        _bannerMessage.value = UiBannerMessage(text, isError)
    }

    fun completeOnboarding() {
        viewModelScope.launch { prefsManager.setOnboardingDone(true) }
    }

    fun setLanguageBangla(isBangla: Boolean) {
        viewModelScope.launch { prefsManager.setBanglaLanguage(isBangla) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsManager.setThemeMode(mode) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setSoundEnabled(enabled) }
    }

    fun updateConsents(pref: Boolean, analytics: Boolean, ads: Boolean) {
        viewModelScope.launch {
            prefsManager.updateConsents(pref, analytics, ads)
            val isBn = preferences.value.isBangla
            showBanner(if (isBn) "প্রাইভেসি ও কুকি সেটিংস সংরক্ষিত হয়েছে" else "Privacy & cookie preferences saved")
        }
    }

    fun updateNotificationPrefs(quiz: Boolean, exam: Boolean, level: Boolean, rewards: Boolean, security: Boolean) {
        viewModelScope.launch {
            prefsManager.updateNotificationPrefs(quiz, exam, level, rewards, security)
            val isBn = preferences.value.isBangla
            showBanner(if (isBn) "নোটিফিকেশন পছন্দ সংরক্ষিত হয়েছে" else "Notification preferences saved")
        }
    }

    fun register(username: String, email: String, password: String, referralCode: String?, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val res = repo.registerUser(username, email, password, referralCode)
            if (res.isSuccess) {
                val isBn = preferences.value.isBangla
                showBanner(if (isBn) "অ্যাকাউন্ট সফলভাবে তৈরি হয়েছে!" else "Account created successfully!")
                onSuccess()
            } else {
                showBanner(res.exceptionOrNull()?.message ?: "Registration failed", isError = true)
            }
        }
    }

    fun login(emailOrUsername: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val res = repo.loginUser(emailOrUsername, password)
            if (res.isSuccess) {
                val isBn = preferences.value.isBangla
                showBanner(if (isBn) "সফলভাবে লগইন হয়েছে!" else "Signed in successfully!")
                onSuccess()
            } else {
                showBanner(res.exceptionOrNull()?.message ?: "Login failed", isError = true)
            }
        }
    }

    fun resetPassword(email: String, newPassword: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val res = repo.resetPassword(email, newPassword)
            if (res.isSuccess) {
                val isBn = preferences.value.isBangla
                showBanner(if (isBn) "পাসওয়ার্ড আপডেট হয়েছে" else "Password updated")
                onSuccess()
            } else {
                showBanner(res.exceptionOrNull()?.message ?: "Reset failed", isError = true)
            }
        }
    }

    fun logout(onDone: () -> Unit) {
        val uid = activeUser.value?.id ?: return
        viewModelScope.launch {
            repo.logout(uid)
            onDone()
        }
    }

    fun revokeSession(sessionId: String) {
        viewModelScope.launch { repo.revokeSession(sessionId) }
    }

    fun exportMyData() {
        val uid = activeUser.value?.id ?: return
        viewModelScope.launch {
            _exportedJson.value = repo.exportUserDataJson(uid)
        }
    }

    fun clearExportedJson() {
        _exportedJson.value = null
    }

    fun deleteAccount(onDone: () -> Unit) {
        val uid = activeUser.value?.id ?: return
        viewModelScope.launch {
            repo.deleteAccount(uid)
            onDone()
        }
    }

    fun updateProfile(publicAlias: String, avatarId: Int) {
        val uid = activeUser.value?.id ?: return
        viewModelScope.launch {
            repo.updateProfilePreferences(uid, publicAlias, avatarId)
            val isBn = preferences.value.isBangla
            showBanner(if (isBn) "প্রোফাইল আপডেট হয়েছে" else "Profile updated")
        }
    }

    fun claimDailyCheckIn() {
        val uid = activeUser.value?.id ?: return
        viewModelScope.launch {
            val res = repo.claimDailyCheckIn(uid)
            val isBn = preferences.value.isBangla
            if (res.isSuccess) {
                val (xp, coins) = res.getOrThrow()
                showBanner(
                    if (isBn) "ডেইলি বোনাস প্রাপ্ত: +$xp XP ও +$coins কয়েন!"
                    else "Daily bonus claimed: +$xp XP & +$coins Coins!"
                )
            } else {
                showBanner(
                    if (isBn) "আজকের ডেইলি বোনাস ইতিমধ্যে সংগ্রহ করা হয়েছে"
                    else "Today's daily bonus is already claimed",
                    isError = true
                )
            }
        }
    }

    fun toggleBookmark(question: QuizQuestionEntity) {
        viewModelScope.launch { repo.toggleBookmark(question.id, question.isBookmarked) }
    }

    fun recordQuizAttempt(
        mode: String,
        categoryBn: String,
        difficulty: String,
        totalQuestions: Int,
        correctCount: Int,
        durationSec: Int,
        onAwarded: (Int, Int) -> Unit
    ) {
        val uid = activeUser.value?.id ?: return
        viewModelScope.launch {
            val (xp, coins) = repo.recordQuizAttempt(uid, mode, categoryBn, difficulty, totalQuestions, correctCount, durationSec)
            onAwarded(xp, coins)
        }
    }

    fun submitExam(
        examKey: String,
        examType: String,
        titleBn: String,
        titleEn: String,
        totalQuestions: Int,
        correctCount: Int,
        durationSec: Int,
        onResult: (ExamResultEntity?) -> Unit
    ) {
        val uid = activeUser.value?.id ?: return
        viewModelScope.launch {
            val res = repo.submitExamResult(uid, examKey, examType, titleBn, titleEn, totalQuestions, correctCount, durationSec)
            if (res.isSuccess) {
                onResult(res.getOrNull())
            } else {
                showBanner(res.exceptionOrNull()?.message ?: "Exam submission error", isError = true)
                onResult(null)
            }
        }
    }

    fun recordGameResult(
        gameType: String,
        mapOrMode: String,
        score: Int,
        coinsCollected: Int,
        stageReached: Int,
        durationSec: Int
    ) {
        val uid = activeUser.value?.id ?: return
        viewModelScope.launch {
            val xp = repo.recordGameSession(uid, gameType, mapOrMode, score, coinsCollected, stageReached, durationSec)
            val isBn = preferences.value.isBangla
            showBanner(
                if (isBn) "গেম সম্পন্ন! +$xp XP ও +$coinsCollected ভার্চুয়াল কয়েন"
                else "Game completed! +$xp XP & +$coinsCollected Virtual Coins"
            )
        }
    }

    fun buyGameUpgrade(cost: Long, labelBn: String, labelEn: String, onSuccess: () -> Unit) {
        val uid = activeUser.value?.id ?: return
        viewModelScope.launch {
            val res = repo.spendVirtualCoins(uid, cost, labelBn, labelEn)
            if (res.isSuccess) {
                onSuccess()
                val isBn = preferences.value.isBangla
                showBanner(if (isBn) "আপগ্রেড সক্রিয় হয়েছে!" else "Upgrade unlocked!")
            } else {
                showBanner(res.exceptionOrNull()?.message ?: "Insufficient coins", isError = true)
            }
        }
    }

    fun requestWithdrawal(method: BdPaymentMethod, account: String, amountBdt: Double) {
        val uid = activeUser.value?.id ?: return
        val minBdt = preferences.value.minWithdrawalBdt
        viewModelScope.launch {
            val res = repo.submitWithdrawalRequest(uid, method, account, amountBdt, minBdt)
            val isBn = preferences.value.isBangla
            if (res.isSuccess) {
                showBanner(
                    if (isBn) "উত্তোলন অনুরোধ গৃহীত হয়েছে (${res.getOrThrow().referenceCode})"
                    else "Withdrawal request queued (${res.getOrThrow().referenceCode})"
                )
            } else {
                showBanner(res.exceptionOrNull()?.message ?: "Withdrawal error", isError = true)
            }
        }
    }

    fun submitSupportTicket(category: String, subject: String, message: String) {
        val uid = activeUser.value?.id ?: return
        viewModelScope.launch {
            repo.submitSupportTicket(uid, category, subject, message)
            val isBn = preferences.value.isBangla
            showBanner(if (isBn) "সাপোর্ট টিকিট জমা হয়েছে" else "Support ticket submitted")
        }
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch { repo.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        val uid = activeUser.value?.id ?: return
        viewModelScope.launch { repo.markAllNotificationsRead(uid) }
    }

    // --- Admin Controls ---

    fun switchRole(role: String) {
        val uid = activeUser.value?.id ?: return
        viewModelScope.launch {
            repo.switchCurrentUserRole(uid, role)
            showBanner("Active Role -> $role")
        }
    }

    fun adminDepositSponsorFunds(source: String, gross: Double, expense: Double) {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            val res = repo.adminDepositSponsorFunds(user.id, user.role, source, gross, expense)
            if (res.isSuccess) showBanner("Sponsor pool updated")
            else showBanner(res.exceptionOrNull()?.message ?: "Denied", isError = true)
        }
    }

    fun adminCreditSelfFromVerifiedPool(amountBdt: Double) {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            val res = repo.adminApprovePendingSponsorCredit(user.id, user.role, user.id, amountBdt)
            if (res.isSuccess) showBanner("Credited ৳$amountBdt from verified pool")
            else showBanner(res.exceptionOrNull()?.message ?: "Denied", isError = true)
        }
    }

    fun adminProcessWithdrawal(w: WithdrawalRequestEntity, approve: Boolean) {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            val res = repo.adminProcessWithdrawal(user.id, user.role, w, approve)
            if (res.isSuccess) showBanner(if (approve) "Withdrawal confirmed" else "Withdrawal rejected")
            else showBanner(res.exceptionOrNull()?.message ?: "Denied", isError = true)
        }
    }

    fun adminApproveReferral(r: ReferralRecordEntity) {
        val user = activeUser.value ?: return
        val rewardRate = preferences.value.referralRewardBdt
        viewModelScope.launch {
            val res = repo.adminApproveReferral(user.id, user.role, r, rewardRate)
            if (res.isSuccess) showBanner("Referral approved (+৳$rewardRate)")
            else showBanner(res.exceptionOrNull()?.message ?: "Denied", isError = true)
        }
    }

    fun adminUpdateReferralAndMinWithdrawal(refBdt: Double, minWdBdt: Double) {
        val user = activeUser.value ?: return
        if (user.role != "SUPER_ADMIN" && user.role != "FINANCE_ADMIN") {
            showBanner("Finance or Super Admin role required", isError = true)
            return
        }
        viewModelScope.launch {
            prefsManager.updateAdminRewardConfig(refBdt, minWdBdt)
            showBanner("Reward config updated: Referral ৳$refBdt, Min WD ৳$minWdBdt")
        }
    }

    fun adminAddQuestion(q: QuizQuestionEntity) {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            val res = repo.adminAddQuizQuestion(user.id, user.role, q)
            if (res.isSuccess) showBanner("Question added to bank")
            else showBanner(res.exceptionOrNull()?.message ?: "Denied", isError = true)
        }
    }

    fun adminToggleUserStatus(target: UserEntity) {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            val res = repo.adminToggleUserStatus(user.id, user.role, target)
            if (res.isSuccess) showBanner("User status updated")
            else showBanner(res.exceptionOrNull()?.message ?: "Denied", isError = true)
        }
    }

    fun adminUpdateAdNetwork(net: AdNetworkConfigEntity) {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            val res = repo.adminUpdateAdNetwork(user.id, user.role, net)
            if (res.isSuccess) showBanner("Ad adapter updated: ${net.networkId}")
            else showBanner(res.exceptionOrNull()?.message ?: "Denied", isError = true)
        }
    }

    fun adminReplyTicket(ticket: SupportTicketEntity, reply: String) {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            val res = repo.adminReplyTicket(user.id, user.role, ticket, reply)
            if (res.isSuccess) showBanner("Ticket resolved")
            else showBanner(res.exceptionOrNull()?.message ?: "Denied", isError = true)
        }
    }
}
