package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.engine.BdPaymentMethod
import com.example.data.local.EarnVerseDatabase
import com.example.data.local.UserPreferencesManager
import com.example.data.repository.EarnVerseRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: EarnVerseDatabase
    private lateinit var repo: EarnVerseRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, EarnVerseDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = EarnVerseRepository(context, db.dao(), UserPreferencesManager(context))
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `app name and 14 bangla quiz categories seed properly`() = runBlocking {
        assertEquals("EarnVerse BD", context.getString(R.string.app_name))
        repo.ensureSeeded()
        val questions = repo.allQuestionsFlow.first()
        val categories = questions.map { it.categoryBn }.distinct()
        assertEquals(14, categories.size)
        assertTrue(questions.size >= 42)
    }

    @Test
    fun `registration login anti-duplicate exam and transparent funding workflow`() = runBlocking {
        repo.ensureSeeded()
        val regRes = repo.registerUser("tasnim_bd", "tasnim@example.com", "secret123", null)
        assertTrue(regRes.isSuccess)
        val user = regRes.getOrThrow()

        // Duplicate email blocked
        assertTrue(repo.registerUser("other_user", "tasnim@example.com", "secret123", null).isFailure)

        // Login succeeds
        assertTrue(repo.loginUser("tasnim@example.com", "secret123").isSuccess)

        // Exam submission + duplicate prevention
        val firstExam = repo.submitExamResult(
            userId = user.id,
            examKey = "DAILY_TEST_KEY",
            examType = "DAILY",
            titleBn = "দৈনিক পরীক্ষা",
            titleEn = "Daily Exam",
            totalQuestions = 10,
            correctCount = 9,
            durationSec = 45
        )
        assertTrue(firstExam.isSuccess)
        assertNotNull(firstExam.getOrThrow().certificateCode)

        val duplicateExam = repo.submitExamResult(
            userId = user.id,
            examKey = "DAILY_TEST_KEY",
            examType = "DAILY",
            titleBn = "দৈনিক পরীক্ষা",
            titleEn = "Daily Exam",
            totalQuestions = 10,
            correctCount = 10,
            durationSec = 30
        )
        assertTrue(duplicateExam.isFailure)

        // Non-admin cannot deposit sponsor funds
        val deniedDeposit = repo.adminDepositSponsorFunds(user.id, "USER", "Sponsor A", 500.0, 50.0)
        assertTrue(deniedDeposit.isFailure)

        // Finance admin can deposit verified sponsor funds and credit user
        repo.switchCurrentUserRole(user.id, "FINANCE_ADMIN")
        assertTrue(repo.adminDepositSponsorFunds(user.id, "FINANCE_ADMIN", "Sponsor A", 500.0, 50.0).isSuccess)
        assertTrue(repo.adminApprovePendingSponsorCredit(user.id, "FINANCE_ADMIN", user.id, 150.0).isSuccess)

        // Withdrawal enters PENDING_REVIEW rather than instant completed
        val wdRes = repo.submitWithdrawalRequest(user.id, BdPaymentMethod.BKASH, "01712345678", 120.0, 100.0)
        assertTrue(wdRes.isSuccess)
        assertEquals("PENDING_REVIEW", wdRes.getOrThrow().status)
    }
}
