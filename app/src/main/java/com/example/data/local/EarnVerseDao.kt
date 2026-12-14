package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EarnVerseDao {

    // Users & Auth
    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun observeUser(userId: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getUserByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users WHERE referralCode = :code LIMIT 1")
    suspend fun getUserByReferralCode(code: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun getUserCount(): Int

    @Query("SELECT * FROM users ORDER BY createdAt ASC LIMIT 1")
    suspend fun getFirstUser(): UserEntity?

    @Query("SELECT * FROM users ORDER BY totalXp DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUserById(userId: String)

    // Sessions
    @Query("SELECT * FROM user_sessions WHERE userId = :userId ORDER BY loginAt DESC")
    fun observeSessions(userId: String): Flow<List<UserSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: UserSessionEntity)

    @Query("UPDATE user_sessions SET isActive = 0 WHERE sessionId = :sessionId")
    suspend fun revokeSession(sessionId: String)

    @Query("UPDATE user_sessions SET isActive = 0 WHERE userId = :userId")
    suspend fun revokeAllUserSessions(userId: String)

    // Quiz Questions
    @Query("SELECT COUNT(*) FROM quiz_questions")
    suspend fun getQuestionCount(): Int

    @Query("SELECT * FROM quiz_questions ORDER BY id ASC")
    fun observeAllQuestions(): Flow<List<QuizQuestionEntity>>

    @Query("SELECT * FROM quiz_questions WHERE isBookmarked = 1 ORDER BY id DESC")
    fun observeBookmarkedQuestions(): Flow<List<QuizQuestionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<QuizQuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestion(question: QuizQuestionEntity): Long

    @Query("UPDATE quiz_questions SET isBookmarked = :bookmarked WHERE id = :questionId")
    suspend fun setQuestionBookmarked(questionId: Int, bookmarked: Boolean)

    // Quiz Attempts
    @Query("SELECT * FROM quiz_attempts WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeQuizAttempts(userId: String): Flow<List<QuizAttemptEntity>>

    @Query("SELECT COUNT(*) FROM quiz_attempts")
    fun observeTotalQuizAttemptCount(): Flow<Int>

    @Insert
    suspend fun insertQuizAttempt(attempt: QuizAttemptEntity)

    // Exams
    @Query("SELECT * FROM exam_results WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeExamResults(userId: String): Flow<List<ExamResultEntity>>

    @Query("SELECT * FROM exam_results WHERE userId = :userId AND examKey = :examKey LIMIT 1")
    suspend fun getExamResultByKey(userId: String, examKey: String): ExamResultEntity?

    @Query("SELECT COUNT(*) FROM exam_results")
    fun observeTotalExamCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertExamResult(result: ExamResultEntity)

    // Games
    @Query("SELECT * FROM game_scores WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeUserGameScores(userId: String): Flow<List<GameScoreEntity>>

    @Query("SELECT * FROM game_scores ORDER BY score DESC LIMIT 50")
    fun observeTopGameScores(): Flow<List<GameScoreEntity>>

    @Query("SELECT COUNT(*) FROM game_scores")
    fun observeTotalGameSessionCount(): Flow<Int>

    @Insert
    suspend fun insertGameScore(score: GameScoreEntity)

    // Wallet & Transactions
    @Query("SELECT * FROM wallet_transactions WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeWalletTransactions(userId: String): Flow<List<WalletTransactionEntity>>

    @Insert
    suspend fun insertWalletTransaction(tx: WalletTransactionEntity)

    // Referrals
    @Query("SELECT * FROM referrals WHERE referrerUserId = :userId ORDER BY createdAt DESC")
    fun observeReferralsByReferrer(userId: String): Flow<List<ReferralRecordEntity>>

    @Query("SELECT * FROM referrals ORDER BY createdAt DESC")
    fun observeAllReferrals(): Flow<List<ReferralRecordEntity>>

    @Insert
    suspend fun insertReferral(referral: ReferralRecordEntity)

    @Update
    suspend fun updateReferral(referral: ReferralRecordEntity)

    // Withdrawals
    @Query("SELECT * FROM withdrawals WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeUserWithdrawals(userId: String): Flow<List<WithdrawalRequestEntity>>

    @Query("SELECT * FROM withdrawals ORDER BY createdAt DESC")
    fun observeAllWithdrawals(): Flow<List<WithdrawalRequestEntity>>

    @Insert
    suspend fun insertWithdrawal(withdrawal: WithdrawalRequestEntity)

    @Update
    suspend fun updateWithdrawal(withdrawal: WithdrawalRequestEntity)

    // Achievements
    @Query("SELECT * FROM user_achievements WHERE userId = :userId")
    fun observeAchievements(userId: String): Flow<List<AchievementProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievements(items: List<AchievementProgressEntity>)

    // Notifications
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeNotifications(userId: String): Flow<List<NotificationEntity>>

    @Insert
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: Long)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllNotificationsRead(userId: String)

    // Support Tickets
    @Query("SELECT * FROM support_tickets WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeUserTickets(userId: String): Flow<List<SupportTicketEntity>>

    @Query("SELECT * FROM support_tickets ORDER BY createdAt DESC")
    fun observeAllTickets(): Flow<List<SupportTicketEntity>>

    @Insert
    suspend fun insertTicket(ticket: SupportTicketEntity)

    @Update
    suspend fun updateTicket(ticket: SupportTicketEntity)

    // Audit Logs
    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC LIMIT 100")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert
    suspend fun insertAuditLog(log: AuditLogEntity)

    // Sponsor Funding Pool
    @Query("SELECT * FROM sponsor_funding WHERE id = 1")
    fun observeSponsorPool(): Flow<SponsorFundingPoolEntity?>

    @Query("SELECT * FROM sponsor_funding WHERE id = 1")
    suspend fun getSponsorPool(): SponsorFundingPoolEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSponsorPool(pool: SponsorFundingPoolEntity)

    // Ad Networks
    @Query("SELECT * FROM ad_networks ORDER BY networkId ASC")
    fun observeAdNetworks(): Flow<List<AdNetworkConfigEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdNetworks(networks: List<AdNetworkConfigEntity>)

    @Update
    suspend fun updateAdNetwork(network: AdNetworkConfigEntity)
}
