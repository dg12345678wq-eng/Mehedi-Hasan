package com.example.data.remote

import android.util.Log
import androidx.annotation.Keep
import com.example.data.local.*
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class FsUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val publicAlias: String = "",
    val email: String = "",
    val referralCode: String = "",
    val referredByCode: String? = null,
    val avatarId: Int = 0,
    val role: String = "USER",
    val status: String = "ACTIVE",
    val verified: Boolean = true,
    val totalXp: Long = 0L,
    val level: Int = 1,
    val virtualCoins: Long = 150L,
    val pendingSponsorBdt: Double = 0.0,
    val withdrawableBdt: Double = 0.0,
    val streakDays: Int = 0,
    val lastCheckInEpochDay: Long = 0L,
    val totalGamesPlayed: Int = 0,
    val totalQuizzesTaken: Int = 0,
    val totalExamsTaken: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): UserEntity = UserEntity(
        id = userId.ifBlank { id },
        username = username,
        publicAlias = publicAlias.ifBlank { username },
        email = email,
        passwordHash = "",
        salt = "",
        referralCode = referralCode,
        referredByCode = referredByCode,
        avatarId = avatarId,
        role = role,
        status = status,
        isVerified = verified,
        totalXp = totalXp,
        level = level.coerceIn(1, 1000),
        virtualCoins = virtualCoins,
        pendingSponsorBdt = pendingSponsorBdt,
        withdrawableBdt = withdrawableBdt,
        streakDays = streakDays,
        lastCheckInEpochDay = lastCheckInEpochDay,
        totalGamesPlayed = totalGamesPlayed,
        totalQuizzesTaken = totalQuizzesTaken,
        totalExamsTaken = totalExamsTaken,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FsLeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val publicAlias: String = "",
    val avatarId: Int = 0,
    val level: Int = 1,
    val totalXp: Long = 0L,
    val totalGamesPlayed: Int = 0,
    val totalQuizzesTaken: Int = 0,
    val totalExamsTaken: Int = 0,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toPublicUserEntity(): UserEntity = UserEntity(
        id = userId.ifBlank { id },
        username = publicAlias,
        publicAlias = publicAlias,
        email = "",
        passwordHash = "",
        salt = "",
        referralCode = "",
        avatarId = avatarId,
        role = "USER",
        status = "ACTIVE",
        isVerified = true,
        totalXp = totalXp,
        level = level.coerceIn(1, 1000),
        virtualCoins = 0L,
        totalGamesPlayed = totalGamesPlayed,
        totalQuizzesTaken = totalQuizzesTaken,
        totalExamsTaken = totalExamsTaken
    )
}

@Keep
@IgnoreExtraProperties
data class FsUserSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sessionId: String = "",
    val deviceName: String = "",
    val osVersion: String = "",
    val regionLabel: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): UserSessionEntity = UserSessionEntity(
        sessionId = sessionId.ifBlank { id },
        userId = userId,
        deviceName = deviceName,
        osVersion = osVersion,
        regionLabel = regionLabel,
        isActive = active,
        loginAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FsQuizAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = "",
    val categoryBn: String = "",
    val difficulty: String = "",
    val totalQuestions: Int = 0,
    val correctCount: Int = 0,
    val xpEarned: Int = 0,
    val coinsEarned: Int = 0,
    val durationSec: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toEntity(): QuizAttemptEntity = QuizAttemptEntity(
        id = id.hashCode().toLong(),
        userId = userId,
        mode = mode,
        categoryBn = categoryBn,
        difficulty = difficulty,
        totalQuestions = totalQuestions,
        correctCount = correctCount,
        xpEarned = xpEarned,
        coinsEarned = coinsEarned,
        durationSec = durationSec,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FsExamResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val examKey: String = "",
    val examType: String = "",
    val titleBn: String = "",
    val titleEn: String = "",
    val totalQuestions: Int = 0,
    val correctCount: Int = 0,
    val percentage: Double = 0.0,
    val passed: Boolean = false,
    val xpEarned: Int = 0,
    val durationSec: Int = 0,
    val certificateCode: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toEntity(): ExamResultEntity = ExamResultEntity(
        id = examKey.hashCode().toLong(),
        userId = userId,
        examKey = examKey.ifBlank { id },
        examType = examType,
        titleBn = titleBn,
        titleEn = titleEn,
        totalQuestions = totalQuestions,
        correctCount = correctCount,
        percentage = percentage,
        passed = passed,
        xpEarned = xpEarned,
        durationSec = durationSec,
        certificateCode = certificateCode,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FsGameScore(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameType: String = "",
    val mapOrMode: String = "",
    val score: Int = 0,
    val coinsCollected: Int = 0,
    val xpEarned: Int = 0,
    val stageReached: Int = 0,
    val durationSec: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toEntity(): GameScoreEntity = GameScoreEntity(
        id = id.hashCode().toLong(),
        userId = userId,
        gameType = gameType,
        mapOrMode = mapOrMode,
        score = score,
        coinsCollected = coinsCollected,
        xpEarned = xpEarned,
        stageReached = stageReached,
        durationSec = durationSec,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FsWalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txCode: String = "",
    val walletType: String = "",
    val amount: Double = 0.0,
    val direction: String = "",
    val status: String = "",
    val descriptionBn: String = "",
    val descriptionEn: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toEntity(): WalletTransactionEntity = WalletTransactionEntity(
        id = id.hashCode().toLong(),
        userId = userId,
        txCode = txCode,
        walletType = walletType,
        amount = amount,
        direction = direction,
        status = status,
        descriptionBn = descriptionBn,
        descriptionEn = descriptionEn,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FsAchievementProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val achievementKey: String = "",
    val unlocked: Boolean = false,
    val progress: Int = 0,
    val target: Int = 1,
    val unlockedAt: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): AchievementProgressEntity = AchievementProgressEntity(
        id = achievementKey.hashCode().toLong(),
        userId = userId,
        achievementKey = achievementKey.ifBlank { id },
        unlocked = unlocked,
        progress = progress,
        target = target,
        unlockedAt = unlockedAt
    )
}

@Keep
@IgnoreExtraProperties
data class FsNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "",
    val titleBn: String = "",
    val titleEn: String = "",
    val bodyBn: String = "",
    val bodyEn: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): NotificationEntity = NotificationEntity(
        id = id.hashCode().toLong(),
        userId = userId,
        category = category,
        titleBn = titleBn,
        titleEn = titleEn,
        bodyBn = bodyBn,
        bodyEn = bodyEn,
        isRead = read,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FsWithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val referenceCode: String = "",
    val method: String = "",
    val accountMasked: String = "",
    val amountBdt: Double = 0.0,
    val status: String = "",
    val fraudStatus: String = "",
    val note: String = "",
    val gatewayTxId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): WithdrawalRequestEntity = WithdrawalRequestEntity(
        id = id.hashCode().toLong(),
        userId = userId,
        referenceCode = referenceCode.ifBlank { id },
        method = method,
        accountMasked = accountMasked,
        amountBdt = amountBdt,
        status = status,
        fraudStatus = fraudStatus,
        note = if (gatewayTxId.isNullOrBlank()) note else "$note • GatewayRef: $gatewayTxId",
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FsReferralRecord(
    @DocumentId val id: String = "",
    val referrerUserId: String = "",
    val referredUserId: String = "",
    val referredUsername: String = "",
    val status: String = "",
    val rewardBdt: Double = 0.0,
    val eligibilityNoteBn: String = "",
    val eligibilityNoteEn: String = "",
    val deviceSignature: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): ReferralRecordEntity = ReferralRecordEntity(
        id = id.hashCode().toLong(),
        referrerUserId = referrerUserId,
        referredUserId = referredUserId,
        referredUsername = referredUsername,
        status = status,
        rewardBdt = rewardBdt,
        eligibilityNoteBn = eligibilityNoteBn,
        eligibilityNoteEn = eligibilityNoteEn,
        deviceSignature = deviceSignature,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FsSupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ticketCode: String = "",
    val category: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = "",
    val adminReply: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): SupportTicketEntity = SupportTicketEntity(
        id = id.hashCode().toLong(),
        userId = userId,
        ticketCode = ticketCode.ifBlank { id },
        category = category,
        subject = subject,
        message = message,
        status = status,
        adminReply = adminReply,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FsSponsorPool(
    @DocumentId val id: String = "",
    val verifiedRevenueBdt: Double = 0.0,
    val operatingExpenseBdt: Double = 0.0,
    val availableBudgetBdt: Double = 0.0,
    val pendingLiabilitiesBdt: Double = 0.0,
    val paidOutBdt: Double = 0.0,
    val lastSourceNote: String = "Awaiting verified sponsor or direct commercial deposit",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): SponsorFundingPoolEntity = SponsorFundingPoolEntity(
        id = 1,
        verifiedRevenueBdt = verifiedRevenueBdt,
        operatingExpenseBdt = operatingExpenseBdt,
        availableBudgetBdt = availableBudgetBdt,
        pendingLiabilitiesBdt = pendingLiabilitiesBdt,
        paidOutBdt = paidOutBdt,
        lastSourceNote = lastSourceNote,
        updatedAt = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FsRewardSettings(
    @DocumentId val id: String = "",
    val referralRewardBdt: Double = 5.0,
    val minWithdrawalBdt: Double = 100.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsAdNetworkConfig(
    @DocumentId val id: String = "",
    val networkId: String = "",
    val displayName: String = "",
    val enabled: Boolean = false,
    val testMode: Boolean = true,
    val publisherAppId: String = "",
    val placementBannerId: String = "",
    val placementRewardedId: String = "",
    val consentRequired: Boolean = true,
    val approvalStatus: String = "TEST_MODE_ONLY",
    val notes: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): AdNetworkConfigEntity = AdNetworkConfigEntity(
        networkId = networkId.ifBlank { id },
        displayName = displayName,
        enabled = enabled,
        testMode = testMode,
        publisherAppId = publisherAppId,
        placementBannerId = placementBannerId,
        placementRewardedId = placementRewardedId,
        consentRequired = consentRequired,
        approvalStatus = approvalStatus,
        notes = notes
    )
}

@Keep
@IgnoreExtraProperties
data class FsCustomQuizQuestion(
    @DocumentId val id: String = "",
    val categoryBn: String = "",
    val categoryEn: String = "",
    val difficulty: String = "MEDIUM",
    val questionBn: String = "",
    val questionEn: String = "",
    val optionA: String = "",
    val optionB: String = "",
    val optionC: String = "",
    val optionD: String = "",
    val correctIndex: Int = 0,
    val explanationBn: String = "",
    val explanationEn: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toEntity(): QuizQuestionEntity = QuizQuestionEntity(
        id = -(id.hashCode().let { if (it == 0) 1 else kotlin.math.abs(it) }),
        categoryBn = categoryBn,
        categoryEn = categoryEn,
        difficulty = difficulty,
        questionBn = questionBn,
        questionEn = questionEn,
        optionA = optionA,
        optionB = optionB,
        optionC = optionC,
        optionD = optionD,
        correctIndex = correctIndex.coerceIn(0, 3),
        explanationBn = explanationBn,
        explanationEn = explanationEn,
        isBookmarked = false,
        isCustom = true
    )
}

@Keep
@IgnoreExtraProperties
data class FsAuditLog(
    @DocumentId val id: String = "",
    val actorUserId: String = "",
    val actorRole: String = "",
    val action: String = "",
    val target: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toEntity(): AuditLogEntity = AuditLogEntity(
        id = id.hashCode().toLong(),
        actorUserId = actorUserId,
        actorRole = actorRole,
        action = action,
        target = target,
        details = details,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}
