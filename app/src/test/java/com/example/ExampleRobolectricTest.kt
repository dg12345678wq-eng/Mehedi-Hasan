package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.engine.BdPaymentMethod
import com.example.core.engine.LevelEngine
import com.example.core.engine.PaymentGatewayValidator
import com.example.core.network.GatewayAndAdClients
import com.example.data.local.EarnVerseDatabase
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

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, EarnVerseDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `app metadata firestore config and gateway readiness behave cleanly`() = runBlocking {
        assertEquals("EarnVerse BD", context.getString(R.string.app_name))
        assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
        assertTrue(PaymentGatewayValidator.validateAccount(BdPaymentMethod.BKASH, "01712345678").valid)
        assertEquals(1, LevelEngine.levelFromTotalXp(0L))
        // Default .env.example placeholders must not register as live secrets
        assertFalse(GatewayAndAdClients.isBkashConfigured())
    }
}
