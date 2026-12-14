package com.example.core.engine

import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sqrt

data class LevelSnapshot(
    val level: Int,
    val totalXp: Long,
    val currentLevelFloorXp: Long,
    val nextLevelXp: Long,
    val xpIntoLevel: Long,
    val xpNeededForNext: Long,
    val progressFraction: Float,
    val titleBn: String,
    val titleEn: String,
    val tierColorHex: Long
)

data class AchievementMeta(
    val key: String,
    val titleBn: String,
    val titleEn: String,
    val descBn: String,
    val descEn: String,
    val target: Int,
    val rewardCoins: Int,
    val rewardXp: Int
)

object LevelEngine {
    const val MIN_LEVEL = 1
    const val MAX_LEVEL = 1000

    /**
     * Scalable 1..1000 cumulative XP curve:
     * Level 1 starts at 0 XP.
     * XP required for level L -> L+1 scales smoothly: 100 + 25 * (L - 1) + (L * L) / 10
     */
    fun xpToReachLevel(level: Int): Long {
        val clamped = level.coerceIn(MIN_LEVEL, MAX_LEVEL)
        if (clamped <= 1) return 0L
        var sum = 0L
        for (l in 1 until clamped) {
            sum += xpIncrementForLevel(l)
        }
        return sum
    }

    fun xpIncrementForLevel(level: Int): Long {
        val l = level.coerceIn(MIN_LEVEL, MAX_LEVEL)
        return 100L + 25L * (l - 1) + (l.toLong() * l.toLong()) / 10L
    }

    fun levelFromTotalXp(totalXp: Long): Int {
        if (totalXp <= 0L) return 1
        var low = MIN_LEVEL
        var high = MAX_LEVEL
        var ans = 1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (xpToReachLevel(mid) <= totalXp) {
                ans = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return ans
    }

    fun snapshot(totalXp: Long): LevelSnapshot {
        val safeXp = totalXp.coerceAtLeast(0L)
        val level = levelFromTotalXp(safeXp)
        val floorXp = xpToReachLevel(level)
        val nextXp = if (level >= MAX_LEVEL) floorXp else xpToReachLevel(level + 1)
        val span = (nextXp - floorXp).coerceAtLeast(1L)
        val into = (safeXp - floorXp).coerceAtLeast(0L)
        val progress = if (level >= MAX_LEVEL) 1f else (into.toFloat() / span.toFloat()).coerceIn(0f, 1f)
        val (titleBn, titleEn, color) = tierInfo(level)
        return LevelSnapshot(
            level = level,
            totalXp = safeXp,
            currentLevelFloorXp = floorXp,
            nextLevelXp = nextXp,
            xpIntoLevel = into,
            xpNeededForNext = (nextXp - safeXp).coerceAtLeast(0L),
            progressFraction = progress,
            titleBn = titleBn,
            titleEn = titleEn,
            tierColorHex = color
        )
    }

    fun tierInfo(level: Int): Triple<String, String, Long> {
        return when {
            level < 10 -> Triple("নবীন অভিযাত্রী", "Novice Explorer", 0xFF38BDF8)
            level < 25 -> Triple("জ্ঞান সন্ধানী", "Knowledge Seeker", 0xFF10B981)
            level < 50 -> Triple("দক্ষ প্রতিযোগী", "Skilled Challenger", 0xFF8B5CF6)
            level < 100 -> Triple("রৌপ্য যোদ্ধা", "Silver Strategist", 0xFFC084FC)
            level < 250 -> Triple("স্বর্ণ চ্যাম্পিয়ন", "Golden Champion", 0xFFF59E0B)
            level < 500 -> Triple("প্লাটিনাম মাস্টার", "Platinum Master", 0xFF06B6D4)
            level < 750 -> Triple("হীরক মহাগুরু", "Diamond Grandmaster", 0xFFF43F5E)
            else -> Triple("আর্নভার্স লিজেন্ড", "EarnVerse Legend", 0xFFFBBF24)
        }
    }

    fun milestoneBonusCoins(level: Int): Int {
        return when {
            level % 100 == 0 -> 1000
            level % 50 == 0 -> 400
            level % 10 == 0 -> 100
            else -> 25
        }
    }

    val allAchievements: List<AchievementMeta> = listOf(
        AchievementMeta(
            key = "FIRST_GAME",
            titleBn = "প্রথম গেম যাত্রা",
            titleEn = "First Game",
            descBn = "যেকোনো ১টি গেম সম্পূর্ণ খেলুন",
            descEn = "Complete any 1 game session",
            target = 1,
            rewardCoins = 50,
            rewardXp = 60
        ),
        AchievementMeta(
            key = "FIRST_QUIZ",
            titleBn = "প্রথম কুইজ জয়",
            titleEn = "First Quiz",
            descBn = "যেকোনো ১টি বাংলা কুইজ সম্পন্ন করুন",
            descEn = "Complete any 1 Bangla quiz",
            target = 1,
            rewardCoins = 50,
            rewardXp = 60
        ),
        AchievementMeta(
            key = "FIRST_EXAM",
            titleBn = "প্রথম পরীক্ষা সম্পন্ন",
            titleEn = "First Exam",
            descBn = "অনলাইন পরীক্ষায় অংশগ্রহণ করুন",
            descEn = "Complete your first online exam",
            target = 1,
            rewardCoins = 100,
            rewardXp = 120
        ),
        AchievementMeta(
            key = "LEVEL_MASTER",
            titleBn = "লেভেল মাস্টার",
            titleEn = "Level Master",
            descBn = "লেভেল ১০-এ উন্নীত হোন",
            descEn = "Reach Level 10",
            target = 10,
            rewardCoins = 250,
            rewardXp = 200
        ),
        AchievementMeta(
            key = "QUIZ_CHAMPION",
            titleBn = "কুইজ চ্যাম্পিয়ন",
            titleEn = "Quiz Champion",
            descBn = "মোট ১০টি কুইজ সম্পন্ন করুন",
            descEn = "Complete 10 quizzes",
            target = 10,
            rewardCoins = 200,
            rewardXp = 250
        ),
        AchievementMeta(
            key = "GAME_CHAMPION",
            titleBn = "গেম চ্যাম্পিয়ন",
            titleEn = "Game Champion",
            descBn = "মোট ১০টি গেম সেশন খেলুন",
            descEn = "Play 10 game sessions",
            target = 10,
            rewardCoins = 200,
            rewardXp = 250
        ),
        AchievementMeta(
            key = "LEARNING_STREAK",
            titleBn = "ধারাবাহিক শিক্ষার্থী",
            titleEn = "Learning Streak",
            descBn = "টানা ৭ দিন ডেইলি চেক-ইন করুন",
            descEn = "Maintain a 7-day check-in streak",
            target = 7,
            rewardCoins = 300,
            rewardXp = 300
        ),
        AchievementMeta(
            key = "EXAM_HONORS",
            titleBn = "সার্টিফিকেট অর্জন",
            titleEn = "Exam Honors",
            descBn = "যেকোনো পরীক্ষায় ৮০% বা তার বেশি নম্বর পান",
            descEn = "Score 80% or above in an exam",
            target = 1,
            rewardCoins = 250,
            rewardXp = 300
        ),
        AchievementMeta(
            key = "REFERRAL_MILESTONE",
            titleBn = "রেফারেল মাইলফলক",
            titleEn = "Referral Milestone",
            descBn = "সফলভাবে ৩ জন বন্ধুকে আমন্ত্রণ জানান",
            descEn = "Invite 3 eligible friends",
            target = 3,
            rewardCoins = 300,
            rewardXp = 350
        ),
        AchievementMeta(
            key = "WEEKLY_WARRIOR",
            titleBn = "সাপ্তাহিক বিজয়ী",
            titleEn = "Weekly Contender",
            descBn = "১,০০০+ মোট XP অর্জন করুন",
            descEn = "Earn 1,000+ total XP",
            target = 1000,
            rewardCoins = 350,
            rewardXp = 200
        )
    )
}
