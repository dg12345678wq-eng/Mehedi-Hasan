package com.example.data.repository

import android.content.Context
import android.os.Build
import com.example.core.engine.LevelEngine
import com.example.core.engine.PaymentGatewayValidator
import com.example.core.engine.BdPaymentMethod
import com.example.data.local.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

class EarnVerseRepository(
    private val context: Context,
    private val dao: EarnVerseDao,
    val prefs: UserPreferencesManager
) {

    val preferencesFlow: Flow<AppPreferencesState> = prefs.preferencesFlow
    val allUsersFlow: Flow<List<UserEntity>> = dao.observeAllUsers()
    val allQuestionsFlow: Flow<List<QuizQuestionEntity>> = dao.observeAllQuestions()
    val bookmarkedQuestionsFlow: Flow<List<QuizQuestionEntity>> = dao.observeBookmarkedQuestions()
    val topGameScoresFlow: Flow<List<GameScoreEntity>> = dao.observeTopGameScores()
    val sponsorPoolFlow: Flow<SponsorFundingPoolEntity?> = dao.observeSponsorPool()
    val adNetworksFlow: Flow<List<AdNetworkConfigEntity>> = dao.observeAdNetworks()
    val allWithdrawalsFlow: Flow<List<WithdrawalRequestEntity>> = dao.observeAllWithdrawals()
    val allReferralsFlow: Flow<List<ReferralRecordEntity>> = dao.observeAllReferrals()
    val allTicketsFlow: Flow<List<SupportTicketEntity>> = dao.observeAllTickets()
    val auditLogsFlow: Flow<List<AuditLogEntity>> = dao.observeAuditLogs()
    val totalQuizCountFlow: Flow<Int> = dao.observeTotalQuizAttemptCount()
    val totalExamCountFlow: Flow<Int> = dao.observeTotalExamCount()
    val totalGameCountFlow: Flow<Int> = dao.observeTotalGameSessionCount()

    fun observeUser(userId: String): Flow<UserEntity?> = dao.observeUser(userId)
    fun observeSessions(userId: String): Flow<List<UserSessionEntity>> = dao.observeSessions(userId)
    fun observeQuizAttempts(userId: String): Flow<List<QuizAttemptEntity>> = dao.observeQuizAttempts(userId)
    fun observeExamResults(userId: String): Flow<List<ExamResultEntity>> = dao.observeExamResults(userId)
    fun observeUserGameScores(userId: String): Flow<List<GameScoreEntity>> = dao.observeUserGameScores(userId)
    fun observeWalletTransactions(userId: String): Flow<List<WalletTransactionEntity>> = dao.observeWalletTransactions(userId)
    fun observeReferrals(userId: String): Flow<List<ReferralRecordEntity>> = dao.observeReferralsByReferrer(userId)
    fun observeUserWithdrawals(userId: String): Flow<List<WithdrawalRequestEntity>> = dao.observeUserWithdrawals(userId)
    fun observeAchievements(userId: String): Flow<List<AchievementProgressEntity>> = dao.observeAchievements(userId)
    fun observeNotifications(userId: String): Flow<List<NotificationEntity>> = dao.observeNotifications(userId)
    fun observeUserTickets(userId: String): Flow<List<SupportTicketEntity>> = dao.observeUserTickets(userId)

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.getQuestionCount() == 0) {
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
            dao.insertQuestions(list)
        }

        if (dao.getSponsorPool() == null) {
            dao.upsertSponsorPool(
                SponsorFundingPoolEntity(
                    id = 1,
                    verifiedRevenueBdt = 0.0,
                    operatingExpenseBdt = 0.0,
                    availableBudgetBdt = 0.0,
                    pendingLiabilitiesBdt = 0.0,
                    paidOutBdt = 0.0,
                    lastSourceNote = "Awaiting verified sponsor or direct commercial deposit"
                )
            )
        }

        val defaultAds = listOf(
            AdNetworkConfigEntity(
                networkId = "START_IO",
                displayName = "Start.io SDK Adapter",
                enabled = false,
                testMode = true,
                approvalStatus = "TEST_MODE_ONLY",
                notes = "Do not incentivize clicks. Requires Start.io publisher approval."
            ),
            AdNetworkConfigEntity(
                networkId = "ADSTERRA",
                displayName = "Adsterra Web/Mobile Adapter",
                enabled = false,
                testMode = true,
                approvalStatus = "TEST_MODE_ONLY",
                notes = "Supports non-incentivized placements only."
            ),
            AdNetworkConfigEntity(
                networkId = "ADVERTICA",
                displayName = "Advertica Adapter",
                enabled = false,
                testMode = true,
                approvalStatus = "VERIFY_OFFICIAL_DOCS_FIRST",
                notes = "Verify exact provider documentation and SDK rules before enabling."
            )
        )
        dao.upsertAdNetworks(defaultAds)

        // Ensure owner account (dg12345678wq@gmail.com or first account) holds SUPER_ADMIN
        val ownerByEmail = dao.getUserByEmail(OWNER_EMAIL)
        if (ownerByEmail != null && ownerByEmail.role != "SUPER_ADMIN") {
            dao.updateUser(ownerByEmail.copy(role = "SUPER_ADMIN"))
        } else if (ownerByEmail == null) {
            val firstUser = dao.getFirstUser()
            if (firstUser != null && firstUser.role == "USER") {
                dao.updateUser(firstUser.copy(role = "SUPER_ADMIN"))
            }
        }
    }

    companion object {
        const val OWNER_EMAIL = "dg12345678wq@gmail.com"
    }

    suspend fun registerUser(
        username: String,
        email: String,
        password: String,
        referralInputCode: String?,
        role: String = "USER"
    ): Result<UserEntity> = withContext(Dispatchers.IO) {
        val cleanUser = username.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanUser.length < 3) return@withContext Result.failure(IllegalArgumentException("Username must be at least 3 characters"))
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) return@withContext Result.failure(IllegalArgumentException("Invalid email address"))
        if (password.length < 6) return@withContext Result.failure(IllegalArgumentException("Password must be at least 6 characters"))

        if (dao.getUserByEmail(cleanEmail) != null) {
            return@withContext Result.failure(IllegalStateException("Email already registered"))
        }
        if (dao.getUserByUsername(cleanUser) != null) {
            return@withContext Result.failure(IllegalStateException("Username already taken"))
        }

        val salt = generateSalt()
        val hash = sha256(password + salt)
        val userId = "EV-BD-${UUID.randomUUID().toString().take(6).uppercase()}"
        val ownRefCode = "EVBD${cleanUser.filter { it.isLetterOrDigit() }.take(4).uppercase()}${(100..999).random()}"

        var appliedRefCode: String? = null
        var referrerUser: UserEntity? = null
        val refTrimmed = referralInputCode?.trim()?.uppercase().orEmpty()
        if (refTrimmed.isNotEmpty()) {
            referrerUser = dao.getUserByReferralCode(refTrimmed)
            if (referrerUser != null) {
                appliedRefCode = refTrimmed
            }
        }

        val isOwner = cleanEmail == OWNER_EMAIL || dao.getUserCount() == 0
        val assignedRole = if (role == "USER" && isOwner) "SUPER_ADMIN" else role

        val user = UserEntity(
            id = userId,
            username = cleanUser,
            publicAlias = cleanUser,
            email = cleanEmail,
            passwordHash = hash,
            salt = salt,
            referralCode = ownRefCode,
            referredByCode = appliedRefCode,
            role = assignedRole,
            virtualCoins = 150L
        )
        dao.insertUser(user)
        recordLoginSession(userId)
        seedInitialAchievements(userId)

        dao.insertWalletTransaction(
            WalletTransactionEntity(
                userId = userId,
                txCode = nextTxCode("VC"),
                walletType = "VIRTUAL_COIN",
                amount = 150.0,
                direction = "CREDIT",
                status = "COMPLETED",
                descriptionBn = "স্বাগতম ভার্চুয়াল কয়েন বোনাস",
                descriptionEn = "Welcome Virtual Coin Bonus"
            )
        )

        dao.insertNotification(
            NotificationEntity(
                userId = userId,
                category = "SECURITY",
                titleBn = "EarnVerse BD-তে স্বাগতম!",
                titleEn = "Welcome to EarnVerse BD!",
                bodyBn = "আপনার অ্যাকাউন্ট তৈরি হয়েছে। কুইজ, পরীক্ষা ও গেম খেলে XP ও ভার্চুয়াল কয়েন অর্জন করুন।",
                bodyEn = "Your account is ready. Play games, quizzes, and exams to earn XP and virtual coins."
            )
        )

        if (referrerUser != null) {
            val deviceSig = "${Build.MODEL}-${Build.MANUFACTURER}".take(32)
            dao.insertReferral(
                ReferralRecordEntity(
                    referrerUserId = referrerUser.id,
                    referredUserId = userId,
                    referredUsername = cleanUser,
                    status = "PENDING",
                    rewardBdt = 5.0,
                    eligibilityNoteBn = "নতুন ব্যবহারকারীকে লেভেল ৩ ও ৩টি কুইজ সম্পন্ন করতে হবে",
                    eligibilityNoteEn = "Invited user must reach Level 3 & complete 3 quizzes",
                    deviceSignature = deviceSig
                )
            )
            dao.insertNotification(
                NotificationEntity(
                    userId = referrerUser.id,
                    category = "REFERRAL",
                    titleBn = "নতুন রেফারেল যুক্ত হয়েছে",
                    titleEn = "New Referral Joined",
                    bodyBn = "$cleanUser আপনার কোড ব্যবহার করে যোগ দিয়েছেন (যোগ্যতা যাচাই চলছে)।",
                    bodyEn = "$cleanUser joined with your code (eligibility pending)."
                )
            )
        }

        prefs.setActiveUserId(userId)
        Result.success(user)
    }

    suspend fun loginUser(emailOrUsername: String, password: String): Result<UserEntity> = withContext(Dispatchers.IO) {
        val input = emailOrUsername.trim()
        val user = dao.getUserByEmail(input) ?: dao.getUserByUsername(input)
            ?: return@withContext Result.failure(IllegalArgumentException("Account not found"))

        if (user.status == "SUSPENDED") {
            return@withContext Result.failure(IllegalStateException("Account suspended by moderation policy"))
        }
        val expected = sha256(password + user.salt)
        if (expected != user.passwordHash) {
            return@withContext Result.failure(IllegalArgumentException("Incorrect password"))
        }
        recordLoginSession(user.id)
        prefs.setActiveUserId(user.id)
        Result.success(user)
    }

    suspend fun resetPassword(email: String, newPassword: String): Result<Unit> = withContext(Dispatchers.IO) {
        val user = dao.getUserByEmail(email.trim()) ?: return@withContext Result.failure(IllegalArgumentException("Email not found"))
        if (newPassword.length < 6) return@withContext Result.failure(IllegalArgumentException("Password too short"))
        val newSalt = generateSalt()
        val newHash = sha256(newPassword + newSalt)
        dao.updateUser(user.copy(passwordHash = newHash, salt = newSalt))
        dao.insertNotification(
            NotificationEntity(
                userId = user.id,
                category = "SECURITY",
                titleBn = "পাসওয়ার্ড পরিবর্তন হয়েছে",
                titleEn = "Password Updated",
                bodyBn = "আপনার অ্যাকাউন্টের পাসওয়ার্ড সফলভাবে রিসেট করা হয়েছে।",
                bodyEn = "Your account password has been successfully reset."
            )
        )
        Result.success(Unit)
    }

    suspend fun logout(userId: String) = withContext(Dispatchers.IO) {
        dao.revokeAllUserSessions(userId)
        prefs.setActiveUserId(null)
    }

    suspend fun revokeSession(sessionId: String) = withContext(Dispatchers.IO) {
        dao.revokeSession(sessionId)
    }

    suspend fun deleteAccount(userId: String) = withContext(Dispatchers.IO) {
        dao.revokeAllUserSessions(userId)
        dao.deleteUserById(userId)
        prefs.setActiveUserId(null)
    }

    suspend fun exportUserDataJson(userId: String): String = withContext(Dispatchers.IO) {
        val user = dao.getUserById(userId) ?: return@withContext "{}"
        val root = JSONObject()
        root.put("id", user.id)
        root.put("username", user.username)
        root.put("email", user.email)
        root.put("role", user.role)
        root.put("level", user.level)
        root.put("totalXp", user.totalXp)
        root.put("virtualCoins", user.virtualCoins)
        root.put("pendingSponsorBdt", user.pendingSponsorBdt)
        root.put("withdrawableBdt", user.withdrawableBdt)
        root.put("referralCode", user.referralCode)
        root.put("exportedAt", System.currentTimeMillis())
        root.toString(2)
    }

    suspend fun updateProfilePreferences(userId: String, publicAlias: String, avatarId: Int) = withContext(Dispatchers.IO) {
        val user = dao.getUserById(userId) ?: return@withContext
        dao.updateUser(user.copy(publicAlias = publicAlias.ifBlank { user.username }, avatarId = avatarId))
    }

    suspend fun toggleBookmark(questionId: Int, current: Boolean) = withContext(Dispatchers.IO) {
        dao.setQuestionBookmarked(questionId, !current)
    }

    suspend fun claimDailyCheckIn(userId: String): Result<Pair<Int, Int>> = withContext(Dispatchers.IO) {
        val user = dao.getUserById(userId) ?: return@withContext Result.failure(IllegalStateException("User missing"))
        val today = System.currentTimeMillis() / 86_400_000L
        if (user.lastCheckInEpochDay == today) {
            return@withContext Result.failure(IllegalStateException("Already claimed today"))
        }
        val newStreak = if (user.lastCheckInEpochDay == today - 1L) user.streakDays + 1 else 1
        val xpBonus = 40 + (newStreak.coerceAtMost(7) * 10)
        val coinBonus = 25 + (newStreak.coerceAtMost(7) * 5)

        val updated = user.copy(
            streakDays = newStreak,
            lastCheckInEpochDay = today
        )
        dao.updateUser(updated)
        awardProgress(
            userId = userId,
            xpDelta = xpBonus,
            coinDelta = coinBonus,
            reasonBn = "ডেইলি চেক-ইন বোনাস (স্ট্রিক $newStreak দিন)",
            reasonEn = "Daily Check-In Bonus ($newStreak day streak)"
        )
        Result.success(xpBonus to coinBonus)
    }

    suspend fun recordQuizAttempt(
        userId: String,
        mode: String,
        categoryBn: String,
        difficulty: String,
        totalQuestions: Int,
        correctCount: Int,
        durationSec: Int
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val multiplier = when (difficulty) {
            "EXPERT" -> 2.0
            "HARD" -> 1.5
            "MEDIUM" -> 1.2
            else -> 1.0
        }
        val xpEarned = ((correctCount * 20 + 10) * multiplier).toInt()
        val coinsEarned = (correctCount * 6 + if (correctCount == totalQuestions) 20 else 5)

        dao.insertQuizAttempt(
            QuizAttemptEntity(
                userId = userId,
                mode = mode,
                categoryBn = categoryBn,
                difficulty = difficulty,
                totalQuestions = totalQuestions,
                correctCount = correctCount,
                xpEarned = xpEarned,
                coinsEarned = coinsEarned,
                durationSec = durationSec
            )
        )
        val user = dao.getUserById(userId)
        if (user != null) {
            dao.updateUser(user.copy(totalQuizzesTaken = user.totalQuizzesTaken + 1))
        }
        awardProgress(
            userId = userId,
            xpDelta = xpEarned,
            coinDelta = coinsEarned,
            reasonBn = "কুইজ সম্পন্ন ($categoryBn)",
            reasonEn = "Quiz Completed ($categoryBn)"
        )
        xpEarned to coinsEarned
    }

    suspend fun submitExamResult(
        userId: String,
        examKey: String,
        examType: String,
        titleBn: String,
        titleEn: String,
        totalQuestions: Int,
        correctCount: Int,
        durationSec: Int
    ): Result<ExamResultEntity> = withContext(Dispatchers.IO) {
        if (dao.getExamResultByKey(userId, examKey) != null) {
            return@withContext Result.failure(IllegalStateException("Duplicate exam submission blocked"))
        }
        val pct = if (totalQuestions > 0) (correctCount.toDouble() / totalQuestions) * 100.0 else 0.0
        val passed = pct >= 50.0
        val certCode = if (pct >= 80.0) "EV-CERT-${UUID.randomUUID().toString().take(8).uppercase()}" else null
        val xpEarned = correctCount * 35 + if (passed) 60 else 15
        val coinBonus = if (pct >= 80.0) 80 else if (passed) 35 else 10

        val result = ExamResultEntity(
            userId = userId,
            examKey = examKey,
            examType = examType,
            titleBn = titleBn,
            titleEn = titleEn,
            totalQuestions = totalQuestions,
            correctCount = correctCount,
            percentage = pct,
            passed = passed,
            xpEarned = xpEarned,
            durationSec = durationSec,
            certificateCode = certCode
        )
        dao.insertExamResult(result)
        val user = dao.getUserById(userId)
        if (user != null) {
            dao.updateUser(user.copy(totalExamsTaken = user.totalExamsTaken + 1))
        }
        awardProgress(
            userId = userId,
            xpDelta = xpEarned,
            coinDelta = coinBonus,
            reasonBn = "পরীক্ষা মূল্যায়ন: $titleBn (${pct.toInt()}%)",
            reasonEn = "Exam Evaluated: $titleEn (${pct.toInt()}%)"
        )
        dao.insertNotification(
            NotificationEntity(
                userId = userId,
                category = "EXAM",
                titleBn = "পরীক্ষার ফলাফল প্রকাশিত",
                titleEn = "Exam Result Published",
                bodyBn = "$titleBn-এ আপনার স্কোর ${pct.toInt()}%। +$xpEarned XP অর্জিত।",
                bodyEn = "You scored ${pct.toInt()}% in $titleEn. +$xpEarned XP earned."
            )
        )
        Result.success(result)
    }

    suspend fun recordGameSession(
        userId: String,
        gameType: String,
        mapOrMode: String,
        score: Int,
        coinsCollected: Int,
        stageReached: Int,
        durationSec: Int
    ): Int = withContext(Dispatchers.IO) {
        val xpEarned = (score / 12).coerceIn(15, 250)
        val finalCoins = coinsCollected.coerceIn(5, 300)
        dao.insertGameScore(
            GameScoreEntity(
                userId = userId,
                gameType = gameType,
                mapOrMode = mapOrMode,
                score = score,
                coinsCollected = finalCoins,
                xpEarned = xpEarned,
                stageReached = stageReached,
                durationSec = durationSec
            )
        )
        val user = dao.getUserById(userId)
        if (user != null) {
            dao.updateUser(user.copy(totalGamesPlayed = user.totalGamesPlayed + 1))
        }
        awardProgress(
            userId = userId,
            xpDelta = xpEarned,
            coinDelta = finalCoins,
            reasonBn = "গেম সেশন ($mapOrMode)",
            reasonEn = "Game Session ($mapOrMode)"
        )
        xpEarned
    }

    suspend fun spendVirtualCoins(userId: String, cost: Long, itemLabelBn: String, itemLabelEn: String): Result<Unit> = withContext(Dispatchers.IO) {
        val user = dao.getUserById(userId) ?: return@withContext Result.failure(IllegalStateException("User not found"))
        if (user.virtualCoins < cost) {
            return@withContext Result.failure(IllegalStateException("Insufficient Virtual Coins"))
        }
        dao.updateUser(user.copy(virtualCoins = user.virtualCoins - cost))
        dao.insertWalletTransaction(
            WalletTransactionEntity(
                userId = userId,
                txCode = nextTxCode("VC"),
                walletType = "VIRTUAL_COIN",
                amount = cost.toDouble(),
                direction = "DEBIT",
                status = "COMPLETED",
                descriptionBn = "গেম আপগ্রেড: $itemLabelBn",
                descriptionEn = "Game Upgrade: $itemLabelEn"
            )
        )
        Result.success(Unit)
    }

    suspend fun submitWithdrawalRequest(
        userId: String,
        method: BdPaymentMethod,
        accountInput: String,
        amountBdt: Double,
        minWithdrawalBdt: Double
    ): Result<WithdrawalRequestEntity> = withContext(Dispatchers.IO) {
        val user = dao.getUserById(userId) ?: return@withContext Result.failure(IllegalStateException("User not found"))
        val validation = PaymentGatewayValidator.validateAccount(method, accountInput)
        if (!validation.valid) {
            return@withContext Result.failure(IllegalArgumentException(validation.errorEn ?: "Invalid payment account"))
        }
        if (amountBdt < minWithdrawalBdt) {
            return@withContext Result.failure(IllegalArgumentException("Minimum withdrawal is ৳$minWithdrawalBdt"))
        }
        if (user.withdrawableBdt < amountBdt) {
            return@withContext Result.failure(IllegalStateException("Insufficient withdrawable BDT balance"))
        }
        val pool = dao.getSponsorPool() ?: SponsorFundingPoolEntity()
        if (pool.availableBudgetBdt < amountBdt) {
            return@withContext Result.failure(IllegalStateException("Reward pool budget awaiting sponsor confirmation"))
        }

        val ref = "WD-${UUID.randomUUID().toString().take(8).uppercase()}"
        val request = WithdrawalRequestEntity(
            userId = userId,
            referenceCode = ref,
            method = method.name,
            accountMasked = validation.maskedAccount,
            amountBdt = amountBdt,
            status = "PENDING_REVIEW",
            fraudStatus = "PASSED",
            note = "Awaiting Finance Admin & ${method.labelEn} merchant gateway confirmation"
        )
        dao.insertWithdrawal(request)
        dao.updateUser(user.copy(withdrawableBdt = user.withdrawableBdt - amountBdt))
        dao.upsertSponsorPool(
            pool.copy(
                availableBudgetBdt = (pool.availableBudgetBdt - amountBdt).coerceAtLeast(0.0),
                pendingLiabilitiesBdt = pool.pendingLiabilitiesBdt + amountBdt,
                updatedAt = System.currentTimeMillis()
            )
        )
        dao.insertWalletTransaction(
            WalletTransactionEntity(
                userId = userId,
                txCode = ref,
                walletType = "WITHDRAWABLE_BDT",
                amount = amountBdt,
                direction = "DEBIT",
                status = "PENDING",
                descriptionBn = "${method.labelBn} উত্তোলন অনুরোধ (${validation.maskedAccount})",
                descriptionEn = "${method.labelEn} withdrawal request (${validation.maskedAccount})"
            )
        )
        Result.success(request)
    }

    // --- Admin & Automation Actions ---

    suspend fun adminDepositSponsorFunds(
        actorUserId: String,
        actorRole: String,
        sourceName: String,
        grossRevenueBdt: Double,
        operatingExpenseBdt: Double
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (actorRole != "SUPER_ADMIN" && actorRole != "FINANCE_ADMIN") {
            return@withContext Result.failure(SecurityException("Finance or Super Admin permission required"))
        }
        if (grossRevenueBdt <= 0 || operatingExpenseBdt < 0 || operatingExpenseBdt > grossRevenueBdt) {
            return@withContext Result.failure(IllegalArgumentException("Invalid funding amounts"))
        }
        val netBudget = grossRevenueBdt - operatingExpenseBdt
        val pool = dao.getSponsorPool() ?: SponsorFundingPoolEntity()
        dao.upsertSponsorPool(
            pool.copy(
                verifiedRevenueBdt = pool.verifiedRevenueBdt + grossRevenueBdt,
                operatingExpenseBdt = pool.operatingExpenseBdt + operatingExpenseBdt,
                availableBudgetBdt = pool.availableBudgetBdt + netBudget,
                lastSourceNote = sourceName,
                updatedAt = System.currentTimeMillis()
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                actorUserId = actorUserId,
                actorRole = actorRole,
                action = "SPONSOR_FUND_RECORDED",
                target = "SPONSOR_POOL",
                details = "Source=$sourceName, Gross=৳$grossRevenueBdt, Net=৳$netBudget"
            )
        )
        Result.success(Unit)
    }

    suspend fun adminApprovePendingSponsorCredit(
        actorUserId: String,
        actorRole: String,
        targetUserId: String,
        amountBdt: Double
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (actorRole != "SUPER_ADMIN" && actorRole != "FINANCE_ADMIN") {
            return@withContext Result.failure(SecurityException("Finance or Super Admin permission required"))
        }
        val pool = dao.getSponsorPool() ?: return@withContext Result.failure(IllegalStateException("Sponsor pool missing"))
        if (pool.availableBudgetBdt < amountBdt) {
            return@withContext Result.failure(IllegalStateException("Insufficient verified sponsor pool budget"))
        }
        val targetUser = dao.getUserById(targetUserId) ?: return@withContext Result.failure(IllegalStateException("Target user missing"))
        dao.updateUser(
            targetUser.copy(
                withdrawableBdt = targetUser.withdrawableBdt + amountBdt
            )
        )
        dao.insertWalletTransaction(
            WalletTransactionEntity(
                userId = targetUserId,
                txCode = nextTxCode("SP"),
                walletType = "WITHDRAWABLE_BDT",
                amount = amountBdt,
                direction = "CREDIT",
                status = "VERIFIED",
                descriptionBn = "যাচাইকৃত স্পন্সর পুরস্কার ক্রেডিট",
                descriptionEn = "Verified Sponsor Reward Credit"
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                actorUserId = actorUserId,
                actorRole = actorRole,
                action = "CREDIT_VERIFIED_SPONSOR_REWARD",
                target = targetUserId,
                details = "Credited ৳$amountBdt from verified pool"
            )
        )
        Result.success(Unit)
    }

    suspend fun adminProcessWithdrawal(
        actorUserId: String,
        actorRole: String,
        withdrawal: WithdrawalRequestEntity,
        approve: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (actorRole != "SUPER_ADMIN" && actorRole != "FINANCE_ADMIN") {
            return@withContext Result.failure(SecurityException("Finance or Super Admin permission required"))
        }
        val pool = dao.getSponsorPool() ?: SponsorFundingPoolEntity()
        if (approve) {
            dao.updateWithdrawal(
                withdrawal.copy(
                    status = "GATEWAY_CONFIRMED",
                    note = "Confirmed via Finance Admin ledger"
                )
            )
            dao.upsertSponsorPool(
                pool.copy(
                    pendingLiabilitiesBdt = (pool.pendingLiabilitiesBdt - withdrawal.amountBdt).coerceAtLeast(0.0),
                    paidOutBdt = pool.paidOutBdt + withdrawal.amountBdt,
                    updatedAt = System.currentTimeMillis()
                )
            )
            dao.insertNotification(
                NotificationEntity(
                    userId = withdrawal.userId,
                    category = "REWARD",
                    titleBn = "উত্তোলন নিশ্চিত হয়েছে",
                    titleEn = "Withdrawal Confirmed",
                    bodyBn = "৳${withdrawal.amountBdt} (${withdrawal.referenceCode}) পেমেন্ট সম্পন্ন হয়েছে।",
                    bodyEn = "৳${withdrawal.amountBdt} (${withdrawal.referenceCode}) payout confirmed."
                )
            )
        } else {
            val targetUser = dao.getUserById(withdrawal.userId)
            if (targetUser != null) {
                dao.updateUser(targetUser.copy(withdrawableBdt = targetUser.withdrawableBdt + withdrawal.amountBdt))
            }
            dao.updateWithdrawal(
                withdrawal.copy(
                    status = "REJECTED",
                    note = "Returned to user withdrawable balance"
                )
            )
            dao.upsertSponsorPool(
                pool.copy(
                    pendingLiabilitiesBdt = (pool.pendingLiabilitiesBdt - withdrawal.amountBdt).coerceAtLeast(0.0),
                    availableBudgetBdt = pool.availableBudgetBdt + withdrawal.amountBdt,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
        dao.insertAuditLog(
            AuditLogEntity(
                actorUserId = actorUserId,
                actorRole = actorRole,
                action = if (approve) "WITHDRAWAL_APPROVED" else "WITHDRAWAL_REJECTED",
                target = withdrawal.referenceCode,
                details = "Amount=৳${withdrawal.amountBdt}"
            )
        )
        Result.success(Unit)
    }

    suspend fun adminApproveReferral(
        actorUserId: String,
        actorRole: String,
        referral: ReferralRecordEntity,
        rewardBdt: Double
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (actorRole != "SUPER_ADMIN" && actorRole != "FINANCE_ADMIN") {
            return@withContext Result.failure(SecurityException("Finance or Super Admin permission required"))
        }
        val pool = dao.getSponsorPool() ?: SponsorFundingPoolEntity()
        if (pool.availableBudgetBdt < rewardBdt) {
            return@withContext Result.failure(IllegalStateException("Insufficient verified marketing/sponsor budget"))
        }
        val referrer = dao.getUserById(referral.referrerUserId) ?: return@withContext Result.failure(IllegalStateException("Referrer not found"))
        dao.updateReferral(referral.copy(status = "APPROVED", rewardBdt = rewardBdt))
        dao.updateUser(referrer.copy(withdrawableBdt = referrer.withdrawableBdt + rewardBdt))
        dao.insertWalletTransaction(
            WalletTransactionEntity(
                userId = referrer.id,
                txCode = nextTxCode("RF"),
                walletType = "WITHDRAWABLE_BDT",
                amount = rewardBdt,
                direction = "CREDIT",
                status = "VERIFIED",
                descriptionBn = "রেফারেল পুরস্কার অনুমোদিত (${referral.referredUsername})",
                descriptionEn = "Referral Reward Approved (${referral.referredUsername})"
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                actorUserId = actorUserId,
                actorRole = actorRole,
                action = "REFERRAL_APPROVED",
                target = referral.referredUsername,
                details = "Reward ৳$rewardBdt credited to ${referrer.username}"
            )
        )
        Result.success(Unit)
    }

    suspend fun adminAddQuizQuestion(
        actorUserId: String,
        actorRole: String,
        question: QuizQuestionEntity
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (actorRole != "SUPER_ADMIN" && actorRole != "CONTENT_ADMIN") {
            return@withContext Result.failure(SecurityException("Content or Super Admin permission required"))
        }
        dao.insertQuestion(question.copy(isCustom = true))
        dao.insertAuditLog(
            AuditLogEntity(
                actorUserId = actorUserId,
                actorRole = actorRole,
                action = "ADD_QUIZ_QUESTION",
                target = question.categoryBn,
                details = question.questionBn.take(60)
            )
        )
        Result.success(Unit)
    }

    suspend fun adminToggleUserStatus(actorUserId: String, actorRole: String, targetUser: UserEntity): Result<Unit> = withContext(Dispatchers.IO) {
        if (actorRole != "SUPER_ADMIN" && actorRole != "SUPPORT_ADMIN") {
            return@withContext Result.failure(SecurityException("Admin permission required"))
        }
        val nextStatus = if (targetUser.status == "ACTIVE") "SUSPENDED" else "ACTIVE"
        dao.updateUser(targetUser.copy(status = nextStatus))
        dao.insertAuditLog(
            AuditLogEntity(
                actorUserId = actorUserId,
                actorRole = actorRole,
                action = "TOGGLE_USER_STATUS",
                target = targetUser.username,
                details = "Status -> $nextStatus"
            )
        )
        Result.success(Unit)
    }

    suspend fun adminUpdateAdNetwork(
        actorUserId: String,
        actorRole: String,
        network: AdNetworkConfigEntity
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (actorRole != "SUPER_ADMIN") {
            return@withContext Result.failure(SecurityException("Super Admin permission required"))
        }
        dao.updateAdNetwork(network)
        dao.insertAuditLog(
            AuditLogEntity(
                actorUserId = actorUserId,
                actorRole = actorRole,
                action = "UPDATE_AD_NETWORK",
                target = network.networkId,
                details = "Enabled=${network.enabled}, TestMode=${network.testMode}"
            )
        )
        Result.success(Unit)
    }

    suspend fun submitSupportTicket(
        userId: String,
        category: String,
        subject: String,
        message: String
    ) = withContext(Dispatchers.IO) {
        val code = "TKT-${(1000..9999).random()}"
        dao.insertTicket(
            SupportTicketEntity(
                userId = userId,
                ticketCode = code,
                category = category,
                subject = subject,
                message = message,
                status = "OPEN"
            )
        )
    }

    suspend fun adminReplyTicket(
        actorUserId: String,
        actorRole: String,
        ticket: SupportTicketEntity,
        reply: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (actorRole != "SUPER_ADMIN" && actorRole != "SUPPORT_ADMIN") {
            return@withContext Result.failure(SecurityException("Support or Super Admin permission required"))
        }
        dao.updateTicket(ticket.copy(status = "RESOLVED", adminReply = reply))
        dao.insertNotification(
            NotificationEntity(
                userId = ticket.userId,
                category = "SECURITY",
                titleBn = "সাপোর্ট টিকিটের উত্তর (${ticket.ticketCode})",
                titleEn = "Support Reply (${ticket.ticketCode})",
                bodyBn = reply,
                bodyEn = reply
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                actorUserId = actorUserId,
                actorRole = actorRole,
                action = "RESOLVE_SUPPORT_TICKET",
                target = ticket.ticketCode,
                details = reply.take(60)
            )
        )
        Result.success(Unit)
    }

    suspend fun switchCurrentUserRole(userId: String, newRole: String) = withContext(Dispatchers.IO) {
        val user = dao.getUserById(userId) ?: return@withContext
        dao.updateUser(user.copy(role = newRole))
        dao.insertAuditLog(
            AuditLogEntity(
                actorUserId = userId,
                actorRole = newRole,
                action = "ROLE_SWITCH",
                target = user.username,
                details = "Active RBAC role set to $newRole"
            )
        )
    }

    suspend fun markNotificationRead(id: Long) = dao.markNotificationRead(id)
    suspend fun markAllNotificationsRead(userId: String) = dao.markAllNotificationsRead(userId)

    // --- Internal Automation Engine ---

    private suspend fun awardProgress(
        userId: String,
        xpDelta: Int,
        coinDelta: Int,
        reasonBn: String,
        reasonEn: String
    ) {
        val user = dao.getUserById(userId) ?: return
        val newXp = user.totalXp + xpDelta
        val oldLevel = user.level
        val newLevel = LevelEngine.levelFromTotalXp(newXp)
        var extraLevelCoins = 0
        if (newLevel > oldLevel) {
            extraLevelCoins = LevelEngine.milestoneBonusCoins(newLevel)
            dao.insertNotification(
                NotificationEntity(
                    userId = userId,
                    category = "LEVEL",
                    titleBn = "লেভেল আপ! লেভেল $newLevel",
                    titleEn = "Level Up! Level $newLevel",
                    bodyBn = "অভিনন্দন! আপনি লেভেল $newLevel-এ পৌঁছেছেন এবং +$extraLevelCoins ভার্চুয়াল কয়েন পেয়েছেন।",
                    bodyEn = "Congrats! You reached Level $newLevel and received +$extraLevelCoins virtual coins."
                )
            )
        }
        val finalCoins = user.virtualCoins + coinDelta + extraLevelCoins
        dao.updateUser(
            user.copy(
                totalXp = newXp,
                level = newLevel,
                virtualCoins = finalCoins
            )
        )

        if (xpDelta > 0) {
            dao.insertWalletTransaction(
                WalletTransactionEntity(
                    userId = userId,
                    txCode = nextTxCode("XP"),
                    walletType = "XP",
                    amount = xpDelta.toDouble(),
                    direction = "CREDIT",
                    status = "COMPLETED",
                    descriptionBn = reasonBn,
                    descriptionEn = reasonEn
                )
            )
        }
        if (coinDelta + extraLevelCoins > 0) {
            dao.insertWalletTransaction(
                WalletTransactionEntity(
                    userId = userId,
                    txCode = nextTxCode("VC"),
                    walletType = "VIRTUAL_COIN",
                    amount = (coinDelta + extraLevelCoins).toDouble(),
                    direction = "CREDIT",
                    status = "COMPLETED",
                    descriptionBn = reasonBn,
                    descriptionEn = reasonEn
                )
            )
        }

        evaluateAchievements(userId)
    }

    private suspend fun evaluateAchievements(userId: String) {
        val user = dao.getUserById(userId) ?: return
        val updatedList = LevelEngine.allAchievements.map { meta ->
            val progress = when (meta.key) {
                "FIRST_GAME" -> user.totalGamesPlayed.coerceAtMost(1)
                "FIRST_QUIZ" -> user.totalQuizzesTaken.coerceAtMost(1)
                "FIRST_EXAM" -> user.totalExamsTaken.coerceAtMost(1)
                "LEVEL_MASTER" -> user.level.coerceAtMost(10)
                "QUIZ_CHAMPION" -> user.totalQuizzesTaken.coerceAtMost(10)
                "GAME_CHAMPION" -> user.totalGamesPlayed.coerceAtMost(10)
                "LEARNING_STREAK" -> user.streakDays.coerceAtMost(7)
                "EXAM_HONORS" -> if (user.totalExamsTaken > 0) 1 else 0
                "REFERRAL_MILESTONE" -> 0
                "WEEKLY_WARRIOR" -> user.totalXp.toInt().coerceAtMost(1000)
                else -> 0
            }
            val unlocked = progress >= meta.target
            AchievementProgressEntity(
                userId = userId,
                achievementKey = meta.key,
                unlocked = unlocked,
                progress = progress,
                target = meta.target,
                unlockedAt = if (unlocked) System.currentTimeMillis() else null
            )
        }
        dao.upsertAchievements(updatedList)
    }

    private suspend fun seedInitialAchievements(userId: String) {
        val initial = LevelEngine.allAchievements.map {
            AchievementProgressEntity(
                userId = userId,
                achievementKey = it.key,
                unlocked = false,
                progress = 0,
                target = it.target
            )
        }
        dao.upsertAchievements(initial)
    }

    private suspend fun recordLoginSession(userId: String) {
        dao.insertSession(
            UserSessionEntity(
                sessionId = "SES-${UUID.randomUUID().toString().take(8).uppercase()}",
                userId = userId,
                deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
                osVersion = "Android ${Build.VERSION.RELEASE}",
                regionLabel = "Dhaka, Bangladesh",
                isActive = true
            )
        )
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun nextTxCode(prefix: String): String {
        return "$prefix-${UUID.randomUUID().toString().take(6).uppercase()}"
    }
}
