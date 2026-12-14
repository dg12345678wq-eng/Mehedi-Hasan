package com.example.data.remote

import android.content.Context
import android.os.Build
import com.example.R
import com.example.core.engine.BdPaymentMethod
import com.example.core.engine.LevelEngine
import com.example.core.engine.PaymentGatewayValidator
import com.example.core.network.GatewayAndAdClients
import com.example.core.network.GatewayPayoutResult
import com.example.data.local.*
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class EarnVerseFirestoreRepository(
    private val context: Context,
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val localDao: EarnVerseDao,
    val prefs: UserPreferencesManager
) {
    constructor(
        context: Context,
        localDao: EarnVerseDao,
        prefs: UserPreferencesManager
    ) : this(
        context = context.applicationContext,
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = FirebaseAuth.getInstance(),
        localDao = localDao,
        prefs = prefs
    )

    companion object {
        const val OWNER_EMAIL = "dg12345678wq@gmail.com"
    }

    private val notificationDocIdByHash = ConcurrentHashMap<Long, String>()

    val preferencesFlow: Flow<AppPreferencesState> = prefs.preferencesFlow

    val allQuestionsFlow: Flow<List<QuizQuestionEntity>> = combine(
        localDao.observeAllQuestions(),
        observeCustomQuestions()
    ) { local, remoteCustom ->
        local + remoteCustom
    }

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    private fun isOwnerEmailVerified(): Boolean {
        val u = auth.currentUser ?: return false
        return u.email?.equals(OWNER_EMAIL, ignoreCase = true) == true && u.isEmailVerified
    }

    private fun <T> Flow<T>.logAndRethrow(uid: String, op: OperationType, path: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    // --- Real-Time Snapshot Streams (User-Scoped) ---

    fun observeUser(userId: String): Flow<UserEntity?> {
        if (userId.isBlank()) return flowOf(null)
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                snap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
            }
            .logAndRethrow(userId, OperationType.GET, path)
    }

    fun observeSessions(userId: String): Flow<List<UserSessionEntity>> {
        if (userId.isBlank()) return flowOf(emptyList())
        val path = "users/$userId/sessions"
        return db.collection("users").document(userId).collection("sessions")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsUserSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
                    .sortedByDescending { it.loginAt }
            }
            .logAndRethrow(userId, OperationType.LIST, path)
    }

    fun observeQuizAttempts(userId: String): Flow<List<QuizAttemptEntity>> {
        if (userId.isBlank()) return flowOf(emptyList())
        val path = "users/$userId/quiz_attempts"
        return db.collection("users").document(userId).collection("quiz_attempts")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsQuizAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
                    .sortedByDescending { it.createdAt }
            }
            .logAndRethrow(userId, OperationType.LIST, path)
    }

    fun observeExamResults(userId: String): Flow<List<ExamResultEntity>> {
        if (userId.isBlank()) return flowOf(emptyList())
        val path = "users/$userId/exam_results"
        return db.collection("users").document(userId).collection("exam_results")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsExamResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
                    .sortedByDescending { it.createdAt }
            }
            .logAndRethrow(userId, OperationType.LIST, path)
    }

    fun observeUserGameScores(userId: String): Flow<List<GameScoreEntity>> {
        if (userId.isBlank()) return flowOf(emptyList())
        val path = "users/$userId/game_scores"
        return db.collection("users").document(userId).collection("game_scores")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsGameScore::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
                    .sortedByDescending { it.createdAt }
            }
            .logAndRethrow(userId, OperationType.LIST, path)
    }

    fun observeWalletTransactions(userId: String): Flow<List<WalletTransactionEntity>> {
        if (userId.isBlank()) return flowOf(emptyList())
        val path = "users/$userId/wallet_transactions"
        return db.collection("users").document(userId).collection("wallet_transactions")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsWalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
                    .sortedByDescending { it.createdAt }
            }
            .logAndRethrow(userId, OperationType.LIST, path)
    }

    fun observeAchievements(userId: String): Flow<List<AchievementProgressEntity>> {
        if (userId.isBlank()) return flowOf(emptyList())
        val path = "users/$userId/achievements"
        return db.collection("users").document(userId).collection("achievements")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsAchievementProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
            }
            .logAndRethrow(userId, OperationType.LIST, path)
    }

    fun observeNotifications(userId: String): Flow<List<NotificationEntity>> {
        if (userId.isBlank()) return flowOf(emptyList())
        val path = "users/$userId/notifications"
        return db.collection("users").document(userId).collection("notifications")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    val model = doc.toObject(FsNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: return@mapNotNull null
                    val entity = model.toEntity()
                    notificationDocIdByHash[entity.id] = doc.id
                    entity
                }.sortedByDescending { it.createdAt }
            }
            .logAndRethrow(userId, OperationType.LIST, path)
    }

    fun observeUserWithdrawals(userId: String): Flow<List<WithdrawalRequestEntity>> {
        if (userId.isBlank()) return flowOf(emptyList())
        val path = "withdrawals"
        return db.collection(path)
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsWithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
                    .sortedByDescending { it.createdAt }
            }
            .logAndRethrow(userId, OperationType.LIST, path)
    }

    fun observeReferrals(userId: String): Flow<List<ReferralRecordEntity>> {
        if (userId.isBlank()) return flowOf(emptyList())
        val path = "referrals"
        return db.collection(path)
            .whereEqualTo("referrerUserId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
                    .sortedByDescending { it.createdAt }
            }
            .logAndRethrow(userId, OperationType.LIST, path)
    }

    fun observeUserTickets(userId: String): Flow<List<SupportTicketEntity>> {
        if (userId.isBlank()) return flowOf(emptyList())
        val path = "support_tickets"
        return db.collection(path)
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsSupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
                    .sortedByDescending { it.createdAt }
            }
            .logAndRethrow(userId, OperationType.LIST, path)
    }

    // --- Shared Non-PII Streams (Authenticated) ---

    fun observeLeaderboardUsers(uid: String): Flow<List<UserEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "leaderboard_entries"
        return db.collection(path)
            .orderBy("totalXp", Query.Direction.DESCENDING)
            .limit(100)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsLeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toPublicUserEntity() }
            }
            .logAndRethrow(uid, OperationType.LIST, path)
    }

    fun observeSponsorPool(uid: String): Flow<SponsorFundingPoolEntity?> {
        if (uid.isBlank()) return flowOf(null)
        val path = "platform_config/sponsor_pool"
        return db.document(path)
            .snapshots()
            .map { snap ->
                snap.toObject(FsSponsorPool::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toEntity()
            }
            .logAndRethrow(uid, OperationType.GET, path)
    }

    fun observeRewardSettings(uid: String): Flow<FsRewardSettings?> {
        if (uid.isBlank()) return flowOf(null)
        val path = "platform_config/reward_settings"
        return db.document(path)
            .snapshots()
            .map { snap ->
                snap.toObject(FsRewardSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logAndRethrow(uid, OperationType.GET, path)
    }

    fun observeAdNetworks(uid: String): Flow<List<AdNetworkConfigEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "ad_networks"
        return db.collection(path)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsAdNetworkConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
            }
            .logAndRethrow(uid, OperationType.LIST, path)
    }

    private fun observeCustomQuestions(): Flow<List<QuizQuestionEntity>> {
        return flow {
            val uid = auth.currentUser?.uid
            if (uid.isNullOrBlank()) {
                emit(emptyList())
                return@flow
            }
            val path = "custom_questions"
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsCustomQuizQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toEntity() }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
                .collect { emit(it) }
        }
    }

    // --- Admin Streams (Caller MUST verify admin privilege before collecting) ---

    fun observeAdminUsers(uid: String): Flow<List<UserEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "users"
        return db.collection(path)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
                    .sortedByDescending { it.totalXp }
            }
            .logAndRethrow(uid, OperationType.LIST, path)
    }

    fun observeAllWithdrawals(uid: String): Flow<List<WithdrawalRequestEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "withdrawals"
        return db.collection(path)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsWithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
                    .sortedByDescending { it.createdAt }
            }
            .logAndRethrow(uid, OperationType.LIST, path)
    }

    fun observeAllReferrals(uid: String): Flow<List<ReferralRecordEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "referrals"
        return db.collection(path)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
                    .sortedByDescending { it.createdAt }
            }
            .logAndRethrow(uid, OperationType.LIST, path)
    }

    fun observeAllTickets(uid: String): Flow<List<SupportTicketEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "support_tickets"
        return db.collection(path)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsSupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
                    .sortedByDescending { it.createdAt }
            }
            .logAndRethrow(uid, OperationType.LIST, path)
    }

    fun observeAuditLogs(uid: String): Flow<List<AuditLogEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "audit_logs"
        return db.collection(path)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
                    .sortedByDescending { it.createdAt }
            }
            .logAndRethrow(uid, OperationType.LIST, path)
    }

    // --- Local Quiz Bank Seeding (Instant on-device asset) ---

    suspend fun ensureBundledQuizBankSeeded() = withContext(Dispatchers.IO) {
        if (localDao.getQuestionCount() == 0) {
            val jsonStr = context.assets.open("quiz_bank_bd.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(jsonStr)
            val list = mutableListOf<QuizQuestionEntity>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list += QuizQuestionEntity(
                    categoryBn = obj.getString("categoryBn"),
                    categoryEn = obj.getString("categoryEn"),
                    difficulty = obj.getString("difficulty"),
                    questionBn = obj.getString("questionBn"),
                    questionEn = obj.getString("questionEn"),
                    optionA = obj.getString("optionA"),
                    optionB = obj.getString("optionB"),
                    optionC = obj.getString("optionC"),
                    optionD = obj.getString("optionD"),
                    correctIndex = obj.getInt("correctIndex"),
                    explanationBn = obj.getString("explanationBn"),
                    explanationEn = obj.getString("explanationEn")
                )
            }
            localDao.insertQuestions(list)
        }
    }

    suspend fun toggleBookmark(questionId: Int, current: Boolean) = withContext(Dispatchers.IO) {
        if (questionId > 0) {
            localDao.setQuestionBookmarked(questionId, !current)
        }
    }

    // --- User Bootstrap on Google Sign-In ---

    suspend fun ensureAuthenticatedUserInitialized(): Result<UserEntity> {
        val currentUser = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = currentUser.uid
        val userRef = db.collection("users").document(uid)
        return try {
            val snap = userRef.get().await()
            val emailClean = (currentUser.email ?: "$uid@google.user").trim().lowercase()
            val isOwner = emailClean == OWNER_EMAIL && currentUser.isEmailVerified

            if (!snap.exists()) {
                val baseName = (currentUser.displayName?.takeIf { it.isNotBlank() }
                    ?: emailClean.substringBefore("@"))
                    .take(36)
                val refCode = "EVBD${baseName.filter { it.isLetterOrDigit() }.take(4).ifEmpty { "USER" }.uppercase()}${(100..999).random()}"
                val assignedRole = if (isOwner) "SUPER_ADMIN" else "USER"

                val payload = mapOf(
                    "userId" to uid,
                    "username" to baseName,
                    "publicAlias" to baseName,
                    "email" to emailClean,
                    "referralCode" to refCode,
                    "avatarId" to 0,
                    "role" to assignedRole,
                    "status" to "ACTIVE",
                    "verified" to currentUser.isEmailVerified,
                    "totalXp" to 0L,
                    "level" to 1,
                    "virtualCoins" to 150L,
                    "pendingSponsorBdt" to 0.0,
                    "withdrawableBdt" to 0.0,
                    "streakDays" to 0,
                    "lastCheckInEpochDay" to 0L,
                    "totalGamesPlayed" to 0,
                    "totalQuizzesTaken" to 0,
                    "totalExamsTaken" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()

                // Public leaderboard projection (no PII)
                db.collection("leaderboard_entries").document(uid).set(
                    mapOf(
                        "userId" to uid,
                        "publicAlias" to baseName,
                        "avatarId" to 0,
                        "level" to 1,
                        "totalXp" to 0L,
                        "totalGamesPlayed" to 0,
                        "totalQuizzesTaken" to 0,
                        "totalExamsTaken" to 0,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                // Referral code index
                db.collection("referral_codes").document(refCode).set(
                    mapOf(
                        "code" to refCode,
                        "userId" to uid,
                        "username" to baseName,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                // Seed welcome ledger & notification & initial achievements
                addWalletTransaction(
                    uid = uid,
                    txCode = nextTxCode("VC"),
                    walletType = "VIRTUAL_COIN",
                    amount = 150.0,
                    direction = "CREDIT",
                    status = "COMPLETED",
                    descBn = "স্বাগতম ভার্চুয়াল কয়েন বোনাস",
                    descEn = "Welcome Virtual Coin Bonus"
                )
                addNotification(
                    uid = uid,
                    category = "SECURITY",
                    titleBn = "EarnVerse BD-তে স্বাগতম!",
                    titleEn = "Welcome to EarnVerse BD!",
                    bodyBn = "আপনার ক্লাউড অ্যাকাউন্ট তৈরি হয়েছে। কুইজ, পরীক্ষা ও গেম খেলে XP অর্জন করুন।",
                    bodyEn = "Your cloud account is ready. Play games, quizzes, and exams to earn XP."
                )
                seedInitialAchievements(uid)
            } else if (isOwner) {
                val existingRole = snap.getString("role") ?: "USER"
                if (existingRole == "USER") {
                    userRef.update(
                        mapOf(
                            "role" to "SUPER_ADMIN",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            if (isOwner) {
                ensureOwnerAdminDocs(uid, emailClean)
            }

            recordLoginSession(uid)
            val latest = userRef.get().await()
                .toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toEntity()
                ?: return Result.failure(IllegalStateException("Failed to load profile"))
            Result.success(latest)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userRef.path)
            Result.failure(e)
        }
    }

    private suspend fun ensureOwnerAdminDocs(uid: String, email: String) {
        val adminRef = db.collection("admins").document(uid)
        if (!adminRef.get().await().exists()) {
            adminRef.set(
                mapOf(
                    "uid" to uid,
                    "email" to email,
                    "role" to "SUPER_ADMIN",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        val poolRef = db.document("platform_config/sponsor_pool")
        if (!poolRef.get().await().exists()) {
            poolRef.set(
                mapOf(
                    "verifiedRevenueBdt" to 0.0,
                    "operatingExpenseBdt" to 0.0,
                    "availableBudgetBdt" to 0.0,
                    "pendingLiabilitiesBdt" to 0.0,
                    "paidOutBdt" to 0.0,
                    "lastSourceNote" to "Awaiting verified sponsor or direct commercial deposit",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        val settingsRef = db.document("platform_config/reward_settings")
        if (!settingsRef.get().await().exists()) {
            settingsRef.set(
                mapOf(
                    "referralRewardBdt" to 5.0,
                    "minWithdrawalBdt" to 100.0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        val startIoSecretId = GatewayAndAdClients.configuredStartIoAppIdOrEmpty()
        val defaults = listOf(
            mapOf(
                "networkId" to "START_IO",
                "displayName" to "Start.io SDK Adapter",
                "enabled" to false,
                "testMode" to true,
                "publisherAppId" to startIoSecretId,
                "placementBannerId" to "",
                "placementRewardedId" to "",
                "consentRequired" to true,
                "approvalStatus" to if (startIoSecretId.isNotEmpty()) "SECRET_CONFIGURED_TEST_MODE" else "PENDING_PUBLISHER_APPROVAL",
                "notes" to "Do not incentivize clicks. Requires Start.io publisher approval.",
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            mapOf(
                "networkId" to "ADSTERRA",
                "displayName" to "Adsterra Web/Mobile Adapter",
                "enabled" to false,
                "testMode" to true,
                "publisherAppId" to "",
                "placementBannerId" to "",
                "placementRewardedId" to "",
                "consentRequired" to true,
                "approvalStatus" to if (GatewayAndAdClients.isAdsterraSecretConfigured()) "API_TOKEN_CONFIGURED" else "TEST_MODE_ONLY",
                "notes" to "Supports non-incentivized placements only.",
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            mapOf(
                "networkId" to "ADVERTICA",
                "displayName" to "Advertica Adapter",
                "enabled" to false,
                "testMode" to true,
                "publisherAppId" to "",
                "placementBannerId" to "",
                "placementRewardedId" to "",
                "consentRequired" to true,
                "approvalStatus" to "VERIFY_OFFICIAL_DOCS_FIRST",
                "notes" to "Verify exact provider documentation and SDK rules before enabling.",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        for (net in defaults) {
            val id = net["networkId"] as String
            val ref = db.collection("ad_networks").document(id)
            if (!ref.get().await().exists()) {
                ref.set(net).await()
            }
        }
    }

    suspend fun applyReferralCode(rawCode: String): Result<Unit> {
        val path = "referrals"
        return try {
            val uid = requireUserId()
            val code = rawCode.trim().uppercase()
            require(code.length in 4..32 && Regex("^[a-zA-Z0-9_\\-]+$").matches(code)) {
                "Invalid referral code format"
            }
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val existingApplied = userSnap.getString("referredByCode")
            val ownCode = userSnap.getString("referralCode").orEmpty()
            val username = userSnap.getString("username").orEmpty()
            if (!existingApplied.isNullOrBlank()) {
                return Result.failure(IllegalStateException("Referral code already applied"))
            }
            if (code == ownCode) {
                return Result.failure(IllegalArgumentException("Self-referral is not allowed"))
            }

            val codeSnap = db.collection("referral_codes").document(code).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("Referral code not found"))
            }
            val referrerUid = codeSnap.getString("userId").orEmpty()
            if (referrerUid.isBlank() || referrerUid == uid) {
                return Result.failure(IllegalArgumentException("Invalid referrer"))
            }

            userRef.update(
                mapOf(
                    "referredByCode" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val deviceSig = "${Build.MODEL}-${Build.MANUFACTURER}".take(32)
            db.collection("referrals").document(uid).set(
                mapOf(
                    "referrerUserId" to referrerUid,
                    "referredUserId" to uid,
                    "referredUsername" to username,
                    "status" to "PENDING",
                    "rewardBdt" to 5.0,
                    "eligibilityNoteBn" to "নতুন ব্যবহারকারীকে লেভেল ৩ ও ৩টি কুইজ সম্পন্ন করতে হবে",
                    "eligibilityNoteEn" to "Invited user must reach Level 3 & complete 3 quizzes",
                    "deviceSignature" to deviceSig,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- User Profile, Sessions, Data Export & Deletion ---

    suspend fun updateProfilePreferences(publicAlias: String, avatarId: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleanAlias = publicAlias.trim().take(60)
            require(cleanAlias.length >= 2) { "Display alias must be at least 2 characters" }
            val safeAvatar = avatarId.coerceIn(0, 20)
            db.collection("users").document(uid).update(
                mapOf(
                    "publicAlias" to cleanAlias,
                    "avatarId" to safeAvatar,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("leaderboard_entries").document(uid).update(
                mapOf(
                    "publicAlias" to cleanAlias,
                    "avatarId" to safeAvatar,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeSession(sessionId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/sessions/$sessionId"
        return try {
            db.document(path).update(
                mapOf(
                    "active" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun exportUserDataJson(): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val snap = db.document(path).get().await()
            val u = snap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("User not found"))
            val root = JSONObject().apply {
                put("id", u.userId)
                put("username", u.username)
                put("email", u.email)
                put("role", u.role)
                put("level", u.level)
                put("totalXp", u.totalXp)
                put("virtualCoins", u.virtualCoins)
                put("pendingSponsorBdt", u.pendingSponsorBdt)
                put("withdrawableBdt", u.withdrawableBdt)
                put("referralCode", u.referralCode)
                put("exportedAt", System.currentTimeMillis())
            }
            Result.success(root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccount(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val userSnap = db.document(path).get().await()
            val refCode = userSnap.getString("referralCode")
            if (!refCode.isNullOrBlank()) {
                runCatching { db.collection("referral_codes").document(refCode).delete().await() }
            }
            runCatching { db.collection("leaderboard_entries").document(uid).delete().await() }
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Progression & Gameplay Mutations ---

    suspend fun claimDailyCheckIn(): Result<Pair<Int, Int>> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val snap = db.document(path).get().await()
            val user = snap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("User missing"))
            val today = System.currentTimeMillis() / 86_400_000L
            if (user.lastCheckInEpochDay == today) {
                return Result.failure(IllegalStateException("Already claimed today"))
            }
            val newStreak = if (user.lastCheckInEpochDay == today - 1L) user.streakDays + 1 else 1
            val xpBonus = 40 + (newStreak.coerceAtMost(7) * 10)
            val coinBonus = 25 + (newStreak.coerceAtMost(7) * 5)

            db.document(path).update(
                mapOf(
                    "streakDays" to newStreak,
                    "lastCheckInEpochDay" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            awardProgress(
                uid = uid,
                xpDelta = xpBonus,
                coinDelta = coinBonus,
                reasonBn = "ডেইলি চেক-ইন বোনাস (স্ট্রিক $newStreak দিন)",
                reasonEn = "Daily Check-In Bonus ($newStreak day streak)"
            )
            Result.success(xpBonus to coinBonus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordQuizAttempt(
        mode: String,
        categoryBn: String,
        difficulty: String,
        totalQuestions: Int,
        correctCount: Int,
        durationSec: Int
    ): Result<Pair<Int, Int>> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/quiz_attempts"
        return try {
            val safeTotal = totalQuestions.coerceIn(1, 200)
            val safeCorrect = correctCount.coerceIn(0, safeTotal)
            val safeDuration = durationSec.coerceIn(0, 7200)
            val multiplier = when (difficulty) {
                "EXPERT" -> 2.0
                "HARD" -> 1.5
                "MEDIUM" -> 1.2
                else -> 1.0
            }
            val xpEarned = ((safeCorrect * 20 + 10) * multiplier).toInt().coerceIn(0, 5000)
            val coinsEarned = (safeCorrect * 6 + if (safeCorrect == safeTotal) 20 else 5).coerceIn(0, 5000)

            val docId = "QA-${UUID.randomUUID().toString().take(8).uppercase()}"
            db.collection("users").document(uid).collection("quiz_attempts").document(docId).set(
                mapOf(
                    "userId" to uid,
                    "mode" to mode.take(32),
                    "categoryBn" to categoryBn.take(100),
                    "difficulty" to difficulty.take(24),
                    "totalQuestions" to safeTotal,
                    "correctCount" to safeCorrect,
                    "xpEarned" to xpEarned,
                    "coinsEarned" to coinsEarned,
                    "durationSec" to safeDuration,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            awardProgress(
                uid = uid,
                xpDelta = xpEarned,
                coinDelta = coinsEarned,
                reasonBn = "কুইজ সম্পন্ন ($categoryBn)",
                reasonEn = "Quiz Completed ($categoryBn)",
                quizDelta = 1
            )
            Result.success(xpEarned to coinsEarned)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitExamResult(
        examKey: String,
        examType: String,
        titleBn: String,
        titleEn: String,
        totalQuestions: Int,
        correctCount: Int,
        durationSec: Int
    ): Result<ExamResultEntity> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeKey = examKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80)
        val path = "users/$uid/exam_results/$safeKey"
        return try {
            val examRef = db.document(path)
            if (examRef.get().await().exists()) {
                return Result.failure(IllegalStateException("Duplicate exam submission blocked"))
            }
            val safeTotal = totalQuestions.coerceIn(1, 200)
            val safeCorrect = correctCount.coerceIn(0, safeTotal)
            val pct = (safeCorrect.toDouble() / safeTotal) * 100.0
            val passed = pct >= 50.0
            val certCode = if (pct >= 80.0) "EV-CERT-${UUID.randomUUID().toString().take(8).uppercase()}" else null
            val xpEarned = (safeCorrect * 35 + if (passed) 60 else 15).coerceIn(0, 10000)
            val coinBonus = if (pct >= 80.0) 80 else if (passed) 35 else 10

            val payload = mapOf(
                "userId" to uid,
                "examKey" to safeKey,
                "examType" to examType.take(32),
                "titleBn" to titleBn.take(160),
                "titleEn" to titleEn.take(160),
                "totalQuestions" to safeTotal,
                "correctCount" to safeCorrect,
                "percentage" to pct,
                "passed" to passed,
                "xpEarned" to xpEarned,
                "durationSec" to durationSec.coerceIn(0, 14400),
                "certificateCode" to certCode,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            examRef.set(payload).await()

            awardProgress(
                uid = uid,
                xpDelta = xpEarned,
                coinDelta = coinBonus,
                reasonBn = "পরীক্ষা মূল্যায়ন: $titleBn (${pct.toInt()}%)",
                reasonEn = "Exam Evaluated: $titleEn (${pct.toInt()}%)",
                examDelta = 1
            )
            addNotification(
                uid = uid,
                category = "EXAM",
                titleBn = "পরীক্ষার ফলাফল প্রকাশিত",
                titleEn = "Exam Result Published",
                bodyBn = "$titleBn-এ আপনার স্কোর ${pct.toInt()}%। +$xpEarned XP অর্জিত।",
                bodyEn = "You scored ${pct.toInt()}% in $titleEn. +$xpEarned XP earned."
            )
            val result = ExamResultEntity(
                id = safeKey.hashCode().toLong(),
                userId = uid,
                examKey = safeKey,
                examType = examType,
                titleBn = titleBn,
                titleEn = titleEn,
                totalQuestions = safeTotal,
                correctCount = safeCorrect,
                percentage = pct,
                passed = passed,
                xpEarned = xpEarned,
                durationSec = durationSec,
                certificateCode = certCode
            )
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordGameSession(
        gameType: String,
        mapOrMode: String,
        score: Int,
        coinsCollected: Int,
        stageReached: Int,
        durationSec: Int
    ): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/game_scores"
        return try {
            val xpEarned = (score / 12).coerceIn(15, 250)
            val finalCoins = coinsCollected.coerceIn(5, 300)
            val docId = "GM-${UUID.randomUUID().toString().take(8).uppercase()}"
            db.collection("users").document(uid).collection("game_scores").document(docId).set(
                mapOf(
                    "userId" to uid,
                    "gameType" to gameType,
                    "mapOrMode" to mapOrMode.take(80),
                    "score" to score.coerceIn(0, 10_000_000),
                    "coinsCollected" to finalCoins,
                    "xpEarned" to xpEarned,
                    "stageReached" to stageReached.coerceIn(0, 10000),
                    "durationSec" to durationSec.coerceIn(0, 7200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            awardProgress(
                uid = uid,
                xpDelta = xpEarned,
                coinDelta = finalCoins,
                reasonBn = "গেম সেশন ($mapOrMode)",
                reasonEn = "Game Session ($mapOrMode)",
                gameDelta = 1
            )
            Result.success(xpEarned)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun spendVirtualCoins(cost: Long, itemLabelBn: String, itemLabelEn: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val snap = db.document(path).get().await()
            val user = snap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("User not found"))
            if (user.virtualCoins < cost) {
                return Result.failure(IllegalStateException("Insufficient Virtual Coins"))
            }
            db.document(path).update(
                mapOf(
                    "virtualCoins" to user.virtualCoins - cost,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            addWalletTransaction(
                uid = uid,
                txCode = nextTxCode("VC"),
                walletType = "VIRTUAL_COIN",
                amount = cost.toDouble(),
                direction = "DEBIT",
                status = "COMPLETED",
                descBn = "গেম আপগ্রেড: $itemLabelBn",
                descEn = "Game Upgrade: $itemLabelEn"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Withdrawals & Tickets ---

    suspend fun submitWithdrawalRequest(
        method: BdPaymentMethod,
        accountInput: String,
        amountBdt: Double,
        minWithdrawalBdt: Double
    ): Result<WithdrawalRequestEntity> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "withdrawals"
        return try {
            val validation = PaymentGatewayValidator.validateAccount(method, accountInput)
            if (!validation.valid) {
                return Result.failure(IllegalArgumentException(validation.errorEn ?: "Invalid payment account"))
            }
            if (amountBdt < minWithdrawalBdt) {
                return Result.failure(IllegalArgumentException("Minimum withdrawal is ৳$minWithdrawalBdt"))
            }
            val userSnap = db.collection("users").document(uid).get().await()
            val user = userSnap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("User not found"))
            if (user.withdrawableBdt < amountBdt) {
                return Result.failure(IllegalStateException("Insufficient withdrawable BDT balance"))
            }
            val poolSnap = db.document("platform_config/sponsor_pool").get().await()
            val pool = poolSnap.toObject(FsSponsorPool::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: FsSponsorPool()
            if (pool.availableBudgetBdt < amountBdt) {
                return Result.failure(IllegalStateException("Reward pool budget awaiting sponsor confirmation"))
            }

            val ref = "WD-${UUID.randomUUID().toString().take(8).uppercase()}"
            val batch = db.batch()
            val wdRef = db.collection("withdrawals").document(ref)
            batch.set(
                wdRef,
                mapOf(
                    "userId" to uid,
                    "referenceCode" to ref,
                    "method" to method.name,
                    "accountMasked" to validation.maskedAccount,
                    "amountBdt" to amountBdt,
                    "status" to "PENDING_REVIEW",
                    "fraudStatus" to "PASSED",
                    "note" to "Awaiting Finance Admin & ${method.labelEn} merchant gateway confirmation",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "withdrawableBdt" to (user.withdrawableBdt - amountBdt).coerceAtLeast(0.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            addWalletTransaction(
                uid = uid,
                txCode = ref,
                walletType = "WITHDRAWABLE_BDT",
                amount = amountBdt,
                direction = "DEBIT",
                status = "PENDING",
                descBn = "${method.labelBn} উত্তোলন অনুরোধ (${validation.maskedAccount})",
                descEn = "${method.labelEn} withdrawal request (${validation.maskedAccount})"
            )

            Result.success(
                WithdrawalRequestEntity(
                    userId = uid,
                    referenceCode = ref,
                    method = method.name,
                    accountMasked = validation.maskedAccount,
                    amountBdt = amountBdt,
                    status = "PENDING_REVIEW",
                    fraudStatus = "PASSED",
                    note = "Awaiting Finance Admin & ${method.labelEn} merchant gateway confirmation"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitSupportTicket(category: String, subject: String, message: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val code = "TKT-${UUID.randomUUID().toString().take(6).uppercase()}"
        val path = "support_tickets/$code"
        return try {
            require(subject.isNotBlank() && message.isNotBlank()) { "Subject and message required" }
            db.document(path).set(
                mapOf(
                    "userId" to uid,
                    "ticketCode" to code,
                    "category" to category.take(60),
                    "subject" to subject.trim().take(160),
                    "message" to message.trim().take(1000),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(id: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = notificationDocIdByHash[id] ?: return Result.success(Unit)
        val path = "users/$uid/notifications/$docId"
        return try {
            db.document(path).update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/notifications"
        return try {
            val unread = db.collection(path).whereEqualTo("read", false).get().await()
            if (unread.isEmpty) return Result.success(Unit)
            val batch = db.batch()
            unread.documents.forEach { doc ->
                batch.update(doc.reference, mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Admin Cloud Governance ---

    suspend fun adminDepositSponsorFunds(
        actorRole: String,
        sourceName: String,
        grossRevenueBdt: Double,
        operatingExpenseBdt: Double
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "platform_config/sponsor_pool"
        return try {
            if (actorRole != "SUPER_ADMIN" && actorRole != "FINANCE_ADMIN") {
                return Result.failure(SecurityException("Finance or Super Admin permission required"))
            }
            if (grossRevenueBdt <= 0 || operatingExpenseBdt < 0 || operatingExpenseBdt > grossRevenueBdt) {
                return Result.failure(IllegalArgumentException("Invalid funding amounts"))
            }
            val netBudget = grossRevenueBdt - operatingExpenseBdt
            val snap = db.document(path).get().await()
            val pool = snap.toObject(FsSponsorPool::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: FsSponsorPool()
            db.document(path).set(
                mapOf(
                    "verifiedRevenueBdt" to pool.verifiedRevenueBdt + grossRevenueBdt,
                    "operatingExpenseBdt" to pool.operatingExpenseBdt + operatingExpenseBdt,
                    "availableBudgetBdt" to pool.availableBudgetBdt + netBudget,
                    "pendingLiabilitiesBdt" to pool.pendingLiabilitiesBdt,
                    "paidOutBdt" to pool.paidOutBdt,
                    "lastSourceNote" to sourceName.take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(uid, actorRole, "SPONSOR_FUND_RECORDED", "SPONSOR_POOL", "Source=$sourceName, Gross=৳$grossRevenueBdt, Net=৳$netBudget")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminCreditVerifiedSponsorReward(
        actorRole: String,
        targetUserId: String,
        amountBdt: Double
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$targetUserId"
        return try {
            if (actorRole != "SUPER_ADMIN" && actorRole != "FINANCE_ADMIN") {
                return Result.failure(SecurityException("Finance or Super Admin permission required"))
            }
            val poolSnap = db.document("platform_config/sponsor_pool").get().await()
            val pool = poolSnap.toObject(FsSponsorPool::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: FsSponsorPool()
            if (pool.availableBudgetBdt < amountBdt) {
                return Result.failure(IllegalStateException("Insufficient verified sponsor pool budget"))
            }
            val targetSnap = db.document(path).get().await()
            val targetUser = targetSnap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Target user missing"))
            db.document(path).update(
                mapOf(
                    "withdrawableBdt" to targetUser.withdrawableBdt + amountBdt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            addWalletTransaction(
                uid = targetUserId,
                txCode = nextTxCode("SP"),
                walletType = "WITHDRAWABLE_BDT",
                amount = amountBdt,
                direction = "CREDIT",
                status = "VERIFIED",
                descBn = "যাচাইকৃত স্পন্সর পুরস্কার ক্রেডিট",
                descEn = "Verified Sponsor Reward Credit"
            )
            writeAuditLog(uid, actorRole, "CREDIT_VERIFIED_SPONSOR_REWARD", targetUserId, "Credited ৳$amountBdt from verified pool")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminProcessWithdrawal(
        actorRole: String,
        withdrawal: WithdrawalRequestEntity,
        approve: Boolean
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val wdRef = db.collection("withdrawals").document(withdrawal.referenceCode)
        return try {
            if (actorRole != "SUPER_ADMIN" && actorRole != "FINANCE_ADMIN") {
                return Result.failure(SecurityException("Finance or Super Admin permission required"))
            }
            val poolRef = db.document("platform_config/sponsor_pool")
            val pool = poolRef.get().await()
                .toObject(FsSponsorPool::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: FsSponsorPool()

            if (approve) {
                val gwResult = GatewayAndAdClients.verifyAndInitiatePayout(
                    method = withdrawal.method,
                    accountMasked = withdrawal.accountMasked,
                    amountBdt = withdrawal.amountBdt,
                    referenceCode = withdrawal.referenceCode
                )
                val (statusNote, gatewayTxId) = when (gwResult) {
                    is GatewayPayoutResult.GatewayConfirmed -> gwResult.message to gwResult.gatewayTxId
                    is GatewayPayoutResult.NotConfigured ->
                        "Admin settled manually (${gwResult.message.take(90)})" to null
                    is GatewayPayoutResult.Failed ->
                        return Result.failure(IllegalStateException(gwResult.error))
                }
                val updateMap = mapOf(
                    "status" to "GATEWAY_CONFIRMED",
                    "note" to statusNote.take(240),
                    "gatewayTxId" to gatewayTxId,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                wdRef.update(updateMap).await()

                poolRef.update(
                    mapOf(
                        "availableBudgetBdt" to (pool.availableBudgetBdt - withdrawal.amountBdt).coerceAtLeast(0.0),
                        "paidOutBdt" to pool.paidOutBdt + withdrawal.amountBdt,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                addNotification(
                    uid = withdrawal.userId,
                    category = "REWARD",
                    titleBn = "উত্তোলন নিশ্চিত হয়েছে",
                    titleEn = "Withdrawal Confirmed",
                    bodyBn = "৳${withdrawal.amountBdt} (${withdrawal.referenceCode}) পেমেন্ট সম্পন্ন হয়েছে।",
                    bodyEn = "৳${withdrawal.amountBdt} (${withdrawal.referenceCode}) payout confirmed."
                )
                writeAuditLog(uid, actorRole, "WITHDRAWAL_APPROVED", withdrawal.referenceCode, "Amount=৳${withdrawal.amountBdt} ($statusNote)")
                Result.success(statusNote)
            } else {
                val targetRef = db.collection("users").document(withdrawal.userId)
                val targetSnap = targetRef.get().await()
                val targetUser = targetSnap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (targetUser != null) {
                    targetRef.update(
                        mapOf(
                            "withdrawableBdt" to targetUser.withdrawableBdt + withdrawal.amountBdt,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                wdRef.update(
                    mapOf(
                        "status" to "REJECTED",
                        "note" to "Returned to user withdrawable balance",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                writeAuditLog(uid, actorRole, "WITHDRAWAL_REJECTED", withdrawal.referenceCode, "Returned ৳${withdrawal.amountBdt}")
                Result.success("Withdrawal rejected and refunded")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, wdRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminApproveReferral(
        actorRole: String,
        referral: ReferralRecordEntity,
        rewardBdt: Double
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val refPath = "referrals/${referral.referredUserId}"
        return try {
            if (actorRole != "SUPER_ADMIN" && actorRole != "FINANCE_ADMIN") {
                return Result.failure(SecurityException("Finance or Super Admin permission required"))
            }
            val pool = db.document("platform_config/sponsor_pool").get().await()
                .toObject(FsSponsorPool::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: FsSponsorPool()
            if (pool.availableBudgetBdt < rewardBdt) {
                return Result.failure(IllegalStateException("Insufficient verified marketing/sponsor budget"))
            }
            val referrerRef = db.collection("users").document(referral.referrerUserId)
            val referrer = referrerRef.get().await()
                .toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Referrer not found"))

            db.document(refPath).update(
                mapOf(
                    "status" to "APPROVED",
                    "rewardBdt" to rewardBdt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            referrerRef.update(
                mapOf(
                    "withdrawableBdt" to referrer.withdrawableBdt + rewardBdt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            addWalletTransaction(
                uid = referrer.userId,
                txCode = nextTxCode("RF"),
                walletType = "WITHDRAWABLE_BDT",
                amount = rewardBdt,
                direction = "CREDIT",
                status = "VERIFIED",
                descBn = "রেফারেল পুরস্কার অনুমোদিত (${referral.referredUsername})",
                descEn = "Referral Reward Approved (${referral.referredUsername})"
            )
            writeAuditLog(uid, actorRole, "REFERRAL_APPROVED", referral.referredUsername, "Reward ৳$rewardBdt credited")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, refPath)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateRewardConfig(actorRole: String, referralRewardBdt: Double, minWithdrawalBdt: Double): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "platform_config/reward_settings"
        return try {
            if (actorRole != "SUPER_ADMIN" && actorRole != "FINANCE_ADMIN") {
                return Result.failure(SecurityException("Finance or Super Admin permission required"))
            }
            db.document(path).set(
                mapOf(
                    "referralRewardBdt" to referralRewardBdt.coerceIn(0.0, 500.0),
                    "minWithdrawalBdt" to minWithdrawalBdt.coerceIn(10.0, 10000.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            prefs.updateAdminRewardConfig(referralRewardBdt, minWithdrawalBdt)
            writeAuditLog(uid, actorRole, "UPDATE_REWARD_CONFIG", "PLATFORM_CONFIG", "Ref=৳$referralRewardBdt, MinWD=৳$minWithdrawalBdt")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminAddQuizQuestion(actorRole: String, q: QuizQuestionEntity): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = "QQ-${UUID.randomUUID().toString().take(8).uppercase()}"
        val path = "custom_questions/$docId"
        return try {
            if (actorRole != "SUPER_ADMIN" && actorRole != "CONTENT_ADMIN") {
                return Result.failure(SecurityException("Content or Super Admin permission required"))
            }
            db.document(path).set(
                mapOf(
                    "categoryBn" to q.categoryBn.take(100),
                    "categoryEn" to q.categoryEn.take(100),
                    "difficulty" to q.difficulty,
                    "questionBn" to q.questionBn.take(400),
                    "questionEn" to q.questionEn.take(400),
                    "optionA" to q.optionA.take(200),
                    "optionB" to q.optionB.take(200),
                    "optionC" to q.optionC.take(200),
                    "optionD" to q.optionD.take(200),
                    "correctIndex" to q.correctIndex.coerceIn(0, 3),
                    "explanationBn" to q.explanationBn.take(500),
                    "explanationEn" to q.explanationEn.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(uid, actorRole, "ADD_QUIZ_QUESTION", q.categoryBn, q.questionBn.take(60))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleUserStatus(actorRole: String, targetUser: UserEntity): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/${targetUser.id}"
        return try {
            if (actorRole != "SUPER_ADMIN" && actorRole != "SUPPORT_ADMIN") {
                return Result.failure(SecurityException("Admin permission required"))
            }
            val nextStatus = if (targetUser.status == "ACTIVE") "SUSPENDED" else "ACTIVE"
            db.document(path).update(
                mapOf(
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(uid, actorRole, "TOGGLE_USER_STATUS", targetUser.username, "Status -> $nextStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateAdNetwork(actorRole: String, network: AdNetworkConfigEntity): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "ad_networks/${network.networkId}"
        return try {
            if (actorRole != "SUPER_ADMIN") {
                return Result.failure(SecurityException("Super Admin permission required"))
            }
            db.document(path).set(
                mapOf(
                    "networkId" to network.networkId,
                    "displayName" to network.displayName.take(100),
                    "enabled" to network.enabled,
                    "testMode" to network.testMode,
                    "publisherAppId" to network.publisherAppId.take(128),
                    "placementBannerId" to network.placementBannerId.take(128),
                    "placementRewardedId" to network.placementRewardedId.take(128),
                    "consentRequired" to network.consentRequired,
                    "approvalStatus" to network.approvalStatus.take(80),
                    "notes" to network.notes.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(uid, actorRole, "UPDATE_AD_NETWORK", network.networkId, "Enabled=${network.enabled}, TestMode=${network.testMode}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReplyTicket(actorRole: String, ticket: SupportTicketEntity, reply: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "support_tickets/${ticket.ticketCode}"
        return try {
            if (actorRole != "SUPER_ADMIN" && actorRole != "SUPPORT_ADMIN") {
                return Result.failure(SecurityException("Support or Super Admin permission required"))
            }
            db.document(path).update(
                mapOf(
                    "status" to "RESOLVED",
                    "adminReply" to reply.take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            addNotification(
                uid = ticket.userId,
                category = "SECURITY",
                titleBn = "সাপোর্ট টিকিটের উত্তর (${ticket.ticketCode})",
                titleEn = "Support Reply (${ticket.ticketCode})",
                bodyBn = reply,
                bodyEn = reply
            )
            writeAuditLog(uid, actorRole, "RESOLVE_SUPPORT_TICKET", ticket.ticketCode, reply.take(60))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun switchCurrentUserRole(newRole: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!isOwnerEmailVerified()) {
            return Result.failure(SecurityException("Only verified owner account can switch RBAC simulation roles"))
        }
        val path = "users/$uid"
        return try {
            db.document(path).update(
                mapOf(
                    "role" to newRole,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(uid, newRole, "ROLE_SWITCH", uid, "Active RBAC role set to $newRole")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Internal Automation Helpers ---

    private suspend fun awardProgress(
        uid: String,
        xpDelta: Int,
        coinDelta: Int,
        reasonBn: String,
        reasonEn: String,
        gameDelta: Int = 0,
        quizDelta: Int = 0,
        examDelta: Int = 0
    ) {
        val userRef = db.collection("users").document(uid)
        val snap = userRef.get().await()
        val user = snap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return
        val newXp = user.totalXp + xpDelta
        val oldLevel = user.level
        val newLevel = LevelEngine.levelFromTotalXp(newXp)
        var extraLevelCoins = 0
        if (newLevel > oldLevel) {
            extraLevelCoins = LevelEngine.milestoneBonusCoins(newLevel)
            addNotification(
                uid = uid,
                category = "LEVEL",
                titleBn = "লেভেল আপ! লেভেল $newLevel",
                titleEn = "Level Up! Level $newLevel",
                bodyBn = "অভিনন্দন! আপনি লেভেল $newLevel-এ পৌঁছেছেন এবং +$extraLevelCoins ভার্চুয়াল কয়েন পেয়েছেন।",
                bodyEn = "Congrats! You reached Level $newLevel and received +$extraLevelCoins virtual coins."
            )
        }
        val finalCoins = user.virtualCoins + coinDelta + extraLevelCoins
        val nextGames = user.totalGamesPlayed + gameDelta
        val nextQuizzes = user.totalQuizzesTaken + quizDelta
        val nextExams = user.totalExamsTaken + examDelta

        userRef.update(
            mapOf(
                "totalXp" to newXp,
                "level" to newLevel,
                "virtualCoins" to finalCoins,
                "totalGamesPlayed" to nextGames,
                "totalQuizzesTaken" to nextQuizzes,
                "totalExamsTaken" to nextExams,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        db.collection("leaderboard_entries").document(uid).update(
            mapOf(
                "level" to newLevel,
                "totalXp" to newXp,
                "totalGamesPlayed" to nextGames,
                "totalQuizzesTaken" to nextQuizzes,
                "totalExamsTaken" to nextExams,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (xpDelta > 0) {
            addWalletTransaction(uid, nextTxCode("XP"), "XP", xpDelta.toDouble(), "CREDIT", "COMPLETED", reasonBn, reasonEn)
        }
        if (coinDelta + extraLevelCoins > 0) {
            addWalletTransaction(uid, nextTxCode("VC"), "VIRTUAL_COIN", (coinDelta + extraLevelCoins).toDouble(), "CREDIT", "COMPLETED", reasonBn, reasonEn)
        }
        evaluateAchievements(uid, newXp, newLevel, nextGames, nextQuizzes, nextExams, user.streakDays)
    }

    private suspend fun evaluateAchievements(
        uid: String,
        totalXp: Long,
        level: Int,
        games: Int,
        quizzes: Int,
        exams: Int,
        streakDays: Int
    ) {
        val batch = db.batch()
        LevelEngine.allAchievements.forEach { meta ->
            val progress = when (meta.key) {
                "FIRST_GAME" -> games.coerceAtMost(1)
                "FIRST_QUIZ" -> quizzes.coerceAtMost(1)
                "FIRST_EXAM" -> exams.coerceAtMost(1)
                "LEVEL_MASTER" -> level.coerceAtMost(10)
                "QUIZ_CHAMPION" -> quizzes.coerceAtMost(10)
                "GAME_CHAMPION" -> games.coerceAtMost(10)
                "LEARNING_STREAK" -> streakDays.coerceAtMost(7)
                "EXAM_HONORS" -> if (exams > 0) 1 else 0
                "REFERRAL_MILESTONE" -> 0
                "WEEKLY_WARRIOR" -> totalXp.toInt().coerceAtMost(1000)
                else -> 0
            }
            val unlocked = progress >= meta.target
            val ref = db.collection("users").document(uid).collection("achievements").document(meta.key)
            batch.update(
                ref,
                mapOf(
                    "unlocked" to unlocked,
                    "progress" to progress,
                    "unlockedAt" to if (unlocked) System.currentTimeMillis() else null,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            )
        }
        runCatching { batch.commit().await() }
    }

    private suspend fun seedInitialAchievements(uid: String) {
        val batch = db.batch()
        LevelEngine.allAchievements.forEach { meta ->
            val ref = db.collection("users").document(uid).collection("achievements").document(meta.key)
            batch.set(
                ref,
                mapOf(
                    "userId" to uid,
                    "achievementKey" to meta.key,
                    "unlocked" to false,
                    "progress" to 0,
                    "target" to meta.target,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    private suspend fun recordLoginSession(uid: String) {
        val sessionId = "SES-${UUID.randomUUID().toString().take(8).uppercase()}"
        db.collection("users").document(uid).collection("sessions").document(sessionId).set(
            mapOf(
                "userId" to uid,
                "sessionId" to sessionId,
                "deviceName" to "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(120),
                "osVersion" to "Android ${Build.VERSION.RELEASE}".take(64),
                "regionLabel" to "Dhaka, Bangladesh",
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private suspend fun addWalletTransaction(
        uid: String,
        txCode: String,
        walletType: String,
        amount: Double,
        direction: String,
        status: String,
        descBn: String,
        descEn: String
    ) {
        val id = "TX-${UUID.randomUUID().toString().take(8).uppercase()}"
        db.collection("users").document(uid).collection("wallet_transactions").document(id).set(
            mapOf(
                "userId" to uid,
                "txCode" to txCode,
                "walletType" to walletType,
                "amount" to amount,
                "direction" to direction,
                "status" to status,
                "descriptionBn" to descBn.take(200),
                "descriptionEn" to descEn.take(200),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private suspend fun addNotification(
        uid: String,
        category: String,
        titleBn: String,
        titleEn: String,
        bodyBn: String,
        bodyEn: String
    ) {
        val id = "NTF-${UUID.randomUUID().toString().take(8).uppercase()}"
        db.collection("users").document(uid).collection("notifications").document(id).set(
            mapOf(
                "userId" to uid,
                "category" to category,
                "titleBn" to titleBn.take(160),
                "titleEn" to titleEn.take(160),
                "bodyBn" to bodyBn.take(400),
                "bodyEn" to bodyEn.take(400),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private suspend fun writeAuditLog(
        actorUserId: String,
        actorRole: String,
        action: String,
        target: String,
        details: String
    ) {
        val id = "LOG-${UUID.randomUUID().toString().take(8).uppercase()}"
        db.collection("audit_logs").document(id).set(
            mapOf(
                "actorUserId" to actorUserId,
                "actorRole" to actorRole,
                "action" to action.take(80),
                "target" to target.take(128),
                "details" to details.take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private fun nextTxCode(prefix: String): String =
        "$prefix-${UUID.randomUUID().toString().take(6).uppercase()}"
}
