package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.engine.BdPaymentMethod
import com.example.core.network.AdStatsSyncResult
import com.example.core.network.GatewayAndAdClients
import com.example.data.local.*
import com.example.data.remote.EarnVerseFirestoreRepository
import com.example.data.remote.FsRewardSettings
import com.example.data.remote.UiState
import com.example.ui.theme.ThemeMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class UiBannerMessage(
    val text: String,
    val isError: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class EarnVerseViewModel(
    val repo: EarnVerseFirestoreRepository,
    private val currentUserId: String,
    private val isOwnerVerified: Boolean
) : ViewModel() {

    private companion object {
        const val TAG = "EarnVerseVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _bannerMessage = MutableStateFlow<UiBannerMessage?>(null)
    val bannerMessage: StateFlow<UiBannerMessage?> = _bannerMessage.asStateFlow()

    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    private val _adStatsSummary = MutableStateFlow<String?>(null)
    val adStatsSummary: StateFlow<String?> = _adStatsSummary.asStateFlow()

    val preferences: StateFlow<AppPreferencesState> = repo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AppPreferencesState())

    private fun <T> Flow<T>.toSafeUiState(
        label: String,
        initial: UiState<T> = UiState.Loading
    ): StateFlow<UiState<T>> = this
        .map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing $label", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initial)

    val activeUserState: StateFlow<UiState<UserEntity?>> = repo.observeUser(currentUserId)
        .toSafeUiState("user profile")

    val activeUser: StateFlow<UserEntity?> = activeUserState
        .map { (it as? UiState.Success)?.data }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val leaderboardUsers: StateFlow<List<UserEntity>> = repo.observeLeaderboardUsers(currentUserId)
        .catch { e ->
            if (e is CancellationException) throw e
            Log.w(TAG, "Leaderboard stream error", e)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val questions: StateFlow<List<QuizQuestionEntity>> = repo.allQuestionsFlow
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val userSessions: StateFlow<List<UserSessionEntity>> = repo.observeSessions(currentUserId)
        .catch { e -> if (e is CancellationException) throw e else emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val quizAttempts: StateFlow<List<QuizAttemptEntity>> = repo.observeQuizAttempts(currentUserId)
        .catch { e -> if (e is CancellationException) throw e else emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val examResults: StateFlow<List<ExamResultEntity>> = repo.observeExamResults(currentUserId)
        .catch { e -> if (e is CancellationException) throw e else emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val userGameScores: StateFlow<List<GameScoreEntity>> = repo.observeUserGameScores(currentUserId)
        .catch { e -> if (e is CancellationException) throw e else emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val walletTransactions: StateFlow<List<WalletTransactionEntity>> = repo.observeWalletTransactions(currentUserId)
        .catch { e -> if (e is CancellationException) throw e else emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val referrals: StateFlow<List<ReferralRecordEntity>> = repo.observeReferrals(currentUserId)
        .catch { e -> if (e is CancellationException) throw e else emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val userWithdrawals: StateFlow<List<WithdrawalRequestEntity>> = repo.observeUserWithdrawals(currentUserId)
        .catch { e -> if (e is CancellationException) throw e else emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val achievements: StateFlow<List<AchievementProgressEntity>> = repo.observeAchievements(currentUserId)
        .catch { e -> if (e is CancellationException) throw e else emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = repo.observeNotifications(currentUserId)
        .catch { e -> if (e is CancellationException) throw e else emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val userTickets: StateFlow<List<SupportTicketEntity>> = repo.observeUserTickets(currentUserId)
        .catch { e -> if (e is CancellationException) throw e else emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val sponsorPool: StateFlow<SponsorFundingPoolEntity?> = repo.observeSponsorPool(currentUserId)
        .catch { e -> if (e is CancellationException) throw e else emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val rewardSettings: StateFlow<FsRewardSettings?> = repo.observeRewardSettings(currentUserId)
        .catch { e -> if (e is CancellationException) throw e else emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val adNetworks: StateFlow<List<AdNetworkConfigEntity>> = repo.observeAdNetworks(currentUserId)
        .catch { e -> if (e is CancellationException) throw e else emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // Admin-gated streams (only attach when user has admin privileges so regular users never hit PERMISSION_DENIED)
    private val isAdminStreamAllowed: Flow<Boolean> = activeUser
        .map { u -> isOwnerVerified || (u != null && u.role != "USER") }
        .distinctUntilChanged()

    val adminUsers: StateFlow<List<UserEntity>> = isAdminStreamAllowed
        .flatMapLatest { allowed ->
            if (!allowed) flowOf(emptyList()) else repo.observeAdminUsers(currentUserId)
        }
        .catch { e -> if (e is CancellationException) throw e else emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allWithdrawals: StateFlow<List<WithdrawalRequestEntity>> = isAdminStreamAllowed
        .flatMapLatest { allowed ->
            if (!allowed) flowOf(emptyList()) else repo.observeAllWithdrawals(currentUserId)
        }
        .catch { e -> if (e is CancellationException) throw e else emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allReferrals: StateFlow<List<ReferralRecordEntity>> = isAdminStreamAllowed
        .flatMapLatest { allowed ->
            if (!allowed) flowOf(emptyList()) else repo.observeAllReferrals(currentUserId)
        }
        .catch { e -> if (e is CancellationException) throw e else emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allTickets: StateFlow<List<SupportTicketEntity>> = isAdminStreamAllowed
        .flatMapLatest { allowed ->
            if (!allowed) flowOf(emptyList()) else repo.observeAllTickets(currentUserId)
        }
        .catch { e -> if (e is CancellationException) throw e else emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = isAdminStreamAllowed
        .flatMapLatest { allowed ->
            if (!allowed) flowOf(emptyList()) else repo.observeAuditLogs(currentUserId)
        }
        .catch { e -> if (e is CancellationException) throw e else emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    init {
        retryInitialization()
    }

    fun retryInitialization() {
        viewModelScope.launch {
            repo.ensureBundledQuizBankSeeded()
            val initResult = repo.ensureAuthenticatedUserInitialized()
            if (initResult.isFailure) {
                showBanner(initResult.exceptionOrNull()?.localizedMessage ?: "Cloud sync warning", isError = true)
            }
            _isReady.value = true
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(text: String, isError: Boolean = false) {
        _bannerMessage.value = UiBannerMessage(text, isError)
    }

    fun setLanguageBangla(isBangla: Boolean) {
        viewModelScope.launch { repo.prefs.setBanglaLanguage(isBangla) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repo.prefs.setThemeMode(mode) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.prefs.setSoundEnabled(enabled) }
    }

    fun updateConsents(pref: Boolean, analytics: Boolean, ads: Boolean) {
        viewModelScope.launch {
            repo.prefs.updateConsents(pref, analytics, ads)
            val isBn = preferences.value.isBangla
            showBanner(if (isBn) "প্রাইভেসি ও কুকি সেটিংস সংরক্ষিত হয়েছে" else "Privacy & cookie preferences saved")
        }
    }

    fun updateNotificationPrefs(quiz: Boolean, exam: Boolean, level: Boolean, rewards: Boolean, security: Boolean) {
        viewModelScope.launch {
            repo.prefs.updateNotificationPrefs(quiz, exam, level, rewards, security)
            val isBn = preferences.value.isBangla
            showBanner(if (isBn) "নোটিফিকেশন পছন্দ সংরক্ষিত হয়েছে" else "Notification preferences saved")
        }
    }

    fun applyReferralCode(code: String) {
        viewModelScope.launch {
            val res = repo.applyReferralCode(code)
            val isBn = preferences.value.isBangla
            if (res.isSuccess) {
                showBanner(if (isBn) "রেফারেল কোড যুক্ত হয়েছে!" else "Referral code applied!")
            } else {
                showBanner(res.exceptionOrNull()?.localizedMessage ?: "Referral error", isError = true)
            }
        }
    }

    fun revokeSession(sessionId: String) {
        viewModelScope.launch {
            val res = repo.revokeSession(sessionId)
            if (res.isFailure) {
                showBanner(res.exceptionOrNull()?.localizedMessage ?: "Session error", isError = true)
            }
        }
    }

    fun exportMyData() {
        viewModelScope.launch {
            val res = repo.exportUserDataJson()
            if (res.isSuccess) {
                _exportedJson.value = res.getOrNull()
            } else {
                showBanner(res.exceptionOrNull()?.localizedMessage ?: "Export error", isError = true)
            }
        }
    }

    fun clearExportedJson() {
        _exportedJson.value = null
    }

    fun deleteAccount(onDone: () -> Unit) {
        viewModelScope.launch {
            val res = repo.deleteAccount()
            if (res.isSuccess) onDone()
            else showBanner(res.exceptionOrNull()?.localizedMessage ?: "Delete error", isError = true)
        }
    }

    fun updateProfile(publicAlias: String, avatarId: Int) {
        viewModelScope.launch {
            val res = repo.updateProfilePreferences(publicAlias, avatarId)
            val isBn = preferences.value.isBangla
            if (res.isSuccess) {
                showBanner(if (isBn) "প্রোফাইল আপডেট হয়েছে" else "Profile updated")
            } else {
                showBanner(res.exceptionOrNull()?.localizedMessage ?: "Profile update error", isError = true)
            }
        }
    }

    fun claimDailyCheckIn() {
        viewModelScope.launch {
            val res = repo.claimDailyCheckIn()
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
        viewModelScope.launch {
            val res = repo.recordQuizAttempt(mode, categoryBn, difficulty, totalQuestions, correctCount, durationSec)
            if (res.isSuccess) {
                val (xp, coins) = res.getOrThrow()
                onAwarded(xp, coins)
            } else {
                showBanner(res.exceptionOrNull()?.localizedMessage ?: "Quiz sync error", isError = true)
                onAwarded(0, 0)
            }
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
        viewModelScope.launch {
            val res = repo.submitExamResult(examKey, examType, titleBn, titleEn, totalQuestions, correctCount, durationSec)
            if (res.isSuccess) {
                onResult(res.getOrNull())
            } else {
                showBanner(res.exceptionOrNull()?.localizedMessage ?: "Exam submission error", isError = true)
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
        viewModelScope.launch {
            val res = repo.recordGameSession(gameType, mapOrMode, score, coinsCollected, stageReached, durationSec)
            val isBn = preferences.value.isBangla
            if (res.isSuccess) {
                val xp = res.getOrThrow()
                showBanner(
                    if (isBn) "গেম সম্পন্ন! +$xp XP ও +$coinsCollected ভার্চুয়াল কয়েন"
                    else "Game completed! +$xp XP & +$coinsCollected Virtual Coins"
                )
            } else {
                showBanner(res.exceptionOrNull()?.localizedMessage ?: "Game sync error", isError = true)
            }
        }
    }

    fun buyGameUpgrade(cost: Long, labelBn: String, labelEn: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val res = repo.spendVirtualCoins(cost, labelBn, labelEn)
            if (res.isSuccess) {
                onSuccess()
                val isBn = preferences.value.isBangla
                showBanner(if (isBn) "আপগ্রেড সক্রিয় হয়েছে!" else "Upgrade unlocked!")
            } else {
                showBanner(res.exceptionOrNull()?.localizedMessage ?: "Insufficient coins", isError = true)
            }
        }
    }

    fun requestWithdrawal(method: BdPaymentMethod, account: String, amountBdt: Double) {
        val minBdt = rewardSettings.value?.minWithdrawalBdt ?: preferences.value.minWithdrawalBdt
        viewModelScope.launch {
            val res = repo.submitWithdrawalRequest(method, account, amountBdt, minBdt)
            val isBn = preferences.value.isBangla
            if (res.isSuccess) {
                showBanner(
                    if (isBn) "উত্তোলন অনুরোধ গৃহীত হয়েছে (${res.getOrThrow().referenceCode})"
                    else "Withdrawal request queued (${res.getOrThrow().referenceCode})"
                )
            } else {
                showBanner(res.exceptionOrNull()?.localizedMessage ?: "Withdrawal error", isError = true)
            }
        }
    }

    fun submitSupportTicket(category: String, subject: String, message: String) {
        viewModelScope.launch {
            val res = repo.submitSupportTicket(category, subject, message)
            val isBn = preferences.value.isBangla
            if (res.isSuccess) {
                showBanner(if (isBn) "সাপোর্ট টিকিট জমা হয়েছে" else "Support ticket submitted")
            } else {
                showBanner(res.exceptionOrNull()?.localizedMessage ?: "Ticket error", isError = true)
            }
        }
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch { repo.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repo.markAllNotificationsRead() }
    }

    // --- Admin Cloud Controls ---

    fun switchRole(role: String) {
        viewModelScope.launch {
            val res = repo.switchCurrentUserRole(role)
            if (res.isSuccess) showBanner("Active Role -> $role")
            else showBanner(res.exceptionOrNull()?.localizedMessage ?: "Denied", isError = true)
        }
    }

    fun adminDepositSponsorFunds(source: String, gross: Double, expense: Double) {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            val res = repo.adminDepositSponsorFunds(user.role, source, gross, expense)
            if (res.isSuccess) showBanner("Sponsor pool updated in Cloud Firestore")
            else showBanner(res.exceptionOrNull()?.localizedMessage ?: "Denied", isError = true)
        }
    }

    fun adminCreditSelfFromVerifiedPool(amountBdt: Double) {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            val res = repo.adminCreditVerifiedSponsorReward(user.role, user.id, amountBdt)
            if (res.isSuccess) showBanner("Credited ৳$amountBdt from verified pool")
            else showBanner(res.exceptionOrNull()?.localizedMessage ?: "Denied", isError = true)
        }
    }

    fun adminProcessWithdrawal(w: WithdrawalRequestEntity, approve: Boolean) {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            val res = repo.adminProcessWithdrawal(user.role, w, approve)
            if (res.isSuccess) showBanner(res.getOrThrow())
            else showBanner(res.exceptionOrNull()?.localizedMessage ?: "Denied", isError = true)
        }
    }

    fun adminApproveReferral(r: ReferralRecordEntity) {
        val user = activeUser.value ?: return
        val rewardRate = rewardSettings.value?.referralRewardBdt ?: preferences.value.referralRewardBdt
        viewModelScope.launch {
            val res = repo.adminApproveReferral(user.role, r, rewardRate)
            if (res.isSuccess) showBanner("Referral approved (+৳$rewardRate)")
            else showBanner(res.exceptionOrNull()?.localizedMessage ?: "Denied", isError = true)
        }
    }

    fun adminUpdateReferralAndMinWithdrawal(refBdt: Double, minWdBdt: Double) {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            val res = repo.adminUpdateRewardConfig(user.role, refBdt, minWdBdt)
            if (res.isSuccess) showBanner("Cloud config updated: Referral ৳$refBdt, Min WD ৳$minWdBdt")
            else showBanner(res.exceptionOrNull()?.localizedMessage ?: "Denied", isError = true)
        }
    }

    fun adminAddQuestion(q: QuizQuestionEntity) {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            val res = repo.adminAddQuizQuestion(user.role, q)
            if (res.isSuccess) showBanner("Question published to Cloud Question Bank")
            else showBanner(res.exceptionOrNull()?.localizedMessage ?: "Denied", isError = true)
        }
    }

    fun adminToggleUserStatus(target: UserEntity) {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            val res = repo.adminToggleUserStatus(user.role, target)
            if (res.isSuccess) showBanner("User status updated in Firestore")
            else showBanner(res.exceptionOrNull()?.localizedMessage ?: "Denied", isError = true)
        }
    }

    fun adminUpdateAdNetwork(net: AdNetworkConfigEntity) {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            val res = repo.adminUpdateAdNetwork(user.role, net)
            if (res.isSuccess) showBanner("Ad adapter saved to Firestore: ${net.networkId}")
            else showBanner(res.exceptionOrNull()?.localizedMessage ?: "Denied", isError = true)
        }
    }

    fun syncAdsterraStats() {
        viewModelScope.launch {
            when (val res = GatewayAndAdClients.fetchAdsterraPublisherStats()) {
                is AdStatsSyncResult.Success -> {
                    _adStatsSummary.value = res.summary
                    showBanner(res.summary)
                }
                is AdStatsSyncResult.NotConfigured -> {
                    _adStatsSummary.value = res.message
                    showBanner(res.message, isError = true)
                }
                is AdStatsSyncResult.Failed -> {
                    _adStatsSummary.value = res.error
                    showBanner(res.error, isError = true)
                }
            }
        }
    }

    fun adminReplyTicket(ticket: SupportTicketEntity, reply: String) {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            val res = repo.adminReplyTicket(user.role, ticket, reply)
            if (res.isSuccess) showBanner("Ticket resolved & notification sent")
            else showBanner(res.exceptionOrNull()?.localizedMessage ?: "Denied", isError = true)
        }
    }
}
