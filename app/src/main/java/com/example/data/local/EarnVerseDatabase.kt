package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        UserSessionEntity::class,
        QuizQuestionEntity::class,
        QuizAttemptEntity::class,
        ExamResultEntity::class,
        GameScoreEntity::class,
        WalletTransactionEntity::class,
        ReferralRecordEntity::class,
        WithdrawalRequestEntity::class,
        AchievementProgressEntity::class,
        NotificationEntity::class,
        SupportTicketEntity::class,
        AuditLogEntity::class,
        SponsorFundingPoolEntity::class,
        AdNetworkConfigEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class EarnVerseDatabase : RoomDatabase() {
    abstract fun dao(): EarnVerseDao

    companion object {
        @Volatile
        private var INSTANCE: EarnVerseDatabase? = null

        fun getInstance(context: Context): EarnVerseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EarnVerseDatabase::class.java,
                    "earnverse_bd.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
