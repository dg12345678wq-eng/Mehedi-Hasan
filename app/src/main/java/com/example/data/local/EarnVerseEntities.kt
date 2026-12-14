package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["email"], unique = true),
        Index(value = ["username"], unique = true),
        Index(value = ["referralCode"], unique = true)
    ]
)
data class UserEntity(
    @PrimaryKey val id: String,
    val username: String,
    val publicAlias: String,
    val email: String,
    val passwordHash: String,
    val salt: String,
    val referralCode: String,
    val referredByCode: String? = null,
    val avatarId: Int = 0,
    val role: String = "USER", // USER, SUPER_ADMIN, FINANCE_ADMIN, CONTENT_ADMIN, SUPPORT_ADMIN
    val status: String = "ACTIVE", // ACTIVE, SUSPENDED, PENDING_VERIFICATION
    val isVerified: Boolean = true,
    val totalXp: Long = 0L,
    val level: Int = 1,
    val virtualCoins: Long = 100L,
    val pendingSponsorBdt: Double = 0.0,
    val withdrawableBdt: Double = 0.0,
    val streakDays: Int = 0,
    val lastCheckInEpochDay: Long = 0L,
    val totalGamesPlayed: Int = 0,
    val totalQuizzesTaken: Int = 0,
    val totalExamsTaken: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "user_sessions",
    indices = [Index(value = ["userId"])]
)
data class UserSessionEntity(
    @PrimaryKey val sessionId: String,
    val userId: String,
    val deviceName: String,
    val osVersion: String,
    val regionLabel: String,
    val isActive: Boolean = true,
    val loginAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "quiz_questions",
    indices = [Index(value = ["categoryBn", "difficulty"])]
)
data class QuizQuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val categoryBn: String,
    val categoryEn: String,
    val difficulty: String, // EASY, MEDIUM, HARD, EXPERT
    val questionBn: String,
    val questionEn: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctIndex: Int,
    val explanationBn: String,
    val explanationEn: String,
    val isBookmarked: Boolean = false,
    val isCustom: Boolean = false
)

@Entity(
    tableName = "quiz_attempts",
    indices = [Index(value = ["userId", "createdAt"])]
)
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val mode: String, // PRACTICE, DAILY, WEEKLY
    val categoryBn: String,
    val difficulty: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val xpEarned: Int,
    val coinsEarned: Int,
    val durationSec: Int,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "exam_results",
    indices = [Index(value = ["userId", "examKey"], unique = true)]
)
data class ExamResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val examKey: String, // e.g., DAILY_2026_12_13, WEEKLY_2026_50, SUBJECT_BANGLA_1
    val examType: String, // DAILY, WEEKLY, MONTHLY, SUBJECT
    val titleBn: String,
    val titleEn: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val percentage: Double,
    val passed: Boolean,
    val xpEarned: Int,
    val durationSec: Int,
    val certificateCode: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "game_scores",
    indices = [Index(value = ["userId", "gameType"])]
)
data class GameScoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val gameType: String, // RUNNER_3D, PARKOUR_3D, MERGE_PUZZLE
    val mapOrMode: String,
    val score: Int,
    val coinsCollected: Int,
    val xpEarned: Int,
    val stageReached: Int,
    val durationSec: Int,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "wallet_transactions",
    indices = [Index(value = ["userId", "createdAt"])]
)
data class WalletTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val txCode: String,
    val walletType: String, // XP, VIRTUAL_COIN, PENDING_SPONSOR_BDT, WITHDRAWABLE_BDT
    val amount: Double,
    val direction: String, // CREDIT, DEBIT
    val status: String, // COMPLETED, PENDING, VERIFIED, REJECTED
    val descriptionBn: String,
    val descriptionEn: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "referrals",
    indices = [Index(value = ["referrerUserId"])]
)
data class ReferralRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val referrerUserId: String,
    val referredUserId: String,
    val referredUsername: String,
    val status: String, // PENDING, APPROVED, REJECTED
    val rewardBdt: Double,
    val eligibilityNoteBn: String,
    val eligibilityNoteEn: String,
    val deviceSignature: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "withdrawals",
    indices = [Index(value = ["userId", "createdAt"])]
)
data class WithdrawalRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val referenceCode: String,
    val method: String, // BKASH, NAGAD, BANK
    val accountMasked: String,
    val amountBdt: Double,
    val status: String, // PENDING_REVIEW, GATEWAY_CONFIRMED, REJECTED
    val fraudStatus: String, // PASSED, FLAGGED
    val note: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "user_achievements",
    indices = [Index(value = ["userId", "achievementKey"], unique = true)]
)
data class AchievementProgressEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val achievementKey: String,
    val unlocked: Boolean,
    val progress: Int,
    val target: Int,
    val unlockedAt: Long? = null
)

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["userId", "createdAt"])]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val category: String, // QUIZ, EXAM, LEVEL, ACHIEVEMENT, REFERRAL, REWARD, SECURITY
    val titleBn: String,
    val titleEn: String,
    val bodyBn: String,
    val bodyEn: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "support_tickets",
    indices = [Index(value = ["userId", "createdAt"])]
)
data class SupportTicketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val ticketCode: String,
    val category: String,
    val subject: String,
    val message: String,
    val status: String, // OPEN, IN_REVIEW, RESOLVED
    val adminReply: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val actorUserId: String,
    val actorRole: String,
    val action: String,
    val target: String,
    val details: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sponsor_funding")
data class SponsorFundingPoolEntity(
    @PrimaryKey val id: Int = 1,
    val verifiedRevenueBdt: Double = 0.0,
    val operatingExpenseBdt: Double = 0.0,
    val availableBudgetBdt: Double = 0.0,
    val pendingLiabilitiesBdt: Double = 0.0,
    val paidOutBdt: Double = 0.0,
    val lastSourceNote: String = "No verified sponsor deposit recorded yet",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ad_networks")
data class AdNetworkConfigEntity(
    @PrimaryKey val networkId: String, // START_IO, ADSTERRA, ADVERTICA
    val displayName: String,
    val enabled: Boolean = false,
    val testMode: Boolean = true,
    val publisherAppId: String = "",
    val placementBannerId: String = "",
    val placementRewardedId: String = "",
    val consentRequired: Boolean = true,
    val approvalStatus: String = "PENDING_PUBLISHER_APPROVAL",
    val notes: String = ""
)
