package com.example

import com.example.core.engine.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class ExampleUnitTest {

    @Test
    fun `level engine scales cleanly from level 1 to level 1000`() {
        assertEquals(1, LevelEngine.levelFromTotalXp(0L))
        assertEquals(1, LevelEngine.levelFromTotalXp(50L))
        assertEquals(2, LevelEngine.levelFromTotalXp(100L))
        val xpFor10 = LevelEngine.xpToReachLevel(10)
        assertEquals(10, LevelEngine.levelFromTotalXp(xpFor10))
        val xpFor1000 = LevelEngine.xpToReachLevel(1000)
        assertEquals(1000, LevelEngine.levelFromTotalXp(xpFor1000))
        assertEquals(1000, LevelEngine.levelFromTotalXp(xpFor1000 + 99999L))
    }

    @Test
    fun `bangladesh payment gateway validator checks bkash nagad and bank`() {
        val validBkash = PaymentGatewayValidator.validateAccount(BdPaymentMethod.BKASH, "01712345678")
        assertTrue(validBkash.valid)
        assertEquals("017****5678", validBkash.maskedAccount)

        val invalidNagad = PaymentGatewayValidator.validateAccount(BdPaymentMethod.NAGAD, "12345")
        assertFalse(invalidNagad.valid)

        val validBank = PaymentGatewayValidator.validateAccount(BdPaymentMethod.BANK, "DBBL-1102203344")
        assertTrue(validBank.valid)
    }

    @Test
    fun `ad network adapters enforce user consent and valid publisher config`() {
        val startIo = StartIoAdAdapter()
        assertTrue(startIo.validateConfiguration("app_123", consentGiven = false) is AdLoadResult.Blocked)
        assertTrue(startIo.validateConfiguration("", consentGiven = true) is AdLoadResult.Blocked)
        assertTrue(startIo.validateConfiguration("app_123", consentGiven = true) is AdLoadResult.Ready)

        val advertica = AdverticaAdAdapter()
        assertTrue(advertica.validateConfiguration("", consentGiven = true) is AdLoadResult.Blocked)
    }

    @Test
    fun `bangla quiz bank json contains all 14 categories and valid answers`() {
        val assetFile = listOf(
            File("src/main/assets/quiz_bank_bd.json"),
            File("app/src/main/assets/quiz_bank_bd.json")
        ).first { it.exists() }

        val content = assetFile.readText()
        val categories = Regex(""""categoryBn"\s*:\s*"([^"]+)"""")
            .findAll(content)
            .map { it.groupValues[1] }
            .toSet()
        val answerIndices = Regex(""""correctIndex"\s*:\s*(\d+)""")
            .findAll(content)
            .map { it.groupValues[1].toInt() }
            .toList()

        assertEquals(14, categories.size)
        assertTrue(answerIndices.size >= 42)
        assertTrue(answerIndices.all { it in 0..3 })
    }

    @Test
    fun `secrets placeholder guard blocks unconfigured gateway and ad calls`() {
        assertFalse(com.example.core.network.GatewayAndAdClients.isBkashConfigured())
        assertFalse(com.example.core.network.GatewayAndAdClients.isNagadConfigured())
        assertFalse(com.example.core.network.GatewayAndAdClients.isStartIoSecretConfigured())
        assertFalse(com.example.core.network.GatewayAndAdClients.isAdsterraSecretConfigured())
        assertEquals("", com.example.core.network.GatewayAndAdClients.configuredStartIoAppIdOrEmpty())
    }
}
