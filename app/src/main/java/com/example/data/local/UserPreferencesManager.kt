package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "earnverse_prefs")

data class AppPreferencesState(
    val activeUserId: String? = null,
    val hasCompletedOnboarding: Boolean = false,
    val isBangla: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val soundEnabled: Boolean = true,
    val consentPreferences: Boolean = true,
    val consentAnalytics: Boolean = false,
    val consentAdvertising: Boolean = false,
    val consentConfigured: Boolean = false,
    val notifQuizReminders: Boolean = true,
    val notifExamResults: Boolean = true,
    val notifLevelUps: Boolean = true,
    val notifRewards: Boolean = true,
    val notifSecurity: Boolean = true,
    val referralRewardBdt: Double = 5.0,
    val minWithdrawalBdt: Double = 100.0
)

class UserPreferencesManager(private val context: Context) {

    private object Keys {
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val IS_BANGLA = booleanPreferencesKey("is_bangla")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val CONSENT_PREF = booleanPreferencesKey("consent_pref")
        val CONSENT_ANALYTICS = booleanPreferencesKey("consent_analytics")
        val CONSENT_ADS = booleanPreferencesKey("consent_ads")
        val CONSENT_CONFIGURED = booleanPreferencesKey("consent_configured")
        val NOTIF_QUIZ = booleanPreferencesKey("notif_quiz")
        val NOTIF_EXAM = booleanPreferencesKey("notif_exam")
        val NOTIF_LEVEL = booleanPreferencesKey("notif_level")
        val NOTIF_REWARDS = booleanPreferencesKey("notif_rewards")
        val NOTIF_SECURITY = booleanPreferencesKey("notif_security")
        val REFERRAL_REWARD_BDT = doublePreferencesKey("referral_reward_bdt")
        val MIN_WITHDRAWAL_BDT = doublePreferencesKey("min_withdrawal_bdt")
    }

    val preferencesFlow: Flow<AppPreferencesState> = context.dataStore.data.map { prefs ->
        val mode = when (prefs[Keys.THEME_MODE]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.SYSTEM.name -> ThemeMode.SYSTEM
            else -> ThemeMode.DARK
        }
        AppPreferencesState(
            activeUserId = prefs[Keys.ACTIVE_USER_ID],
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            isBangla = prefs[Keys.IS_BANGLA] ?: true,
            themeMode = mode,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            consentPreferences = prefs[Keys.CONSENT_PREF] ?: true,
            consentAnalytics = prefs[Keys.CONSENT_ANALYTICS] ?: false,
            consentAdvertising = prefs[Keys.CONSENT_ADS] ?: false,
            consentConfigured = prefs[Keys.CONSENT_CONFIGURED] ?: false,
            notifQuizReminders = prefs[Keys.NOTIF_QUIZ] ?: true,
            notifExamResults = prefs[Keys.NOTIF_EXAM] ?: true,
            notifLevelUps = prefs[Keys.NOTIF_LEVEL] ?: true,
            notifRewards = prefs[Keys.NOTIF_REWARDS] ?: true,
            notifSecurity = prefs[Keys.NOTIF_SECURITY] ?: true,
            referralRewardBdt = prefs[Keys.REFERRAL_REWARD_BDT] ?: 5.0,
            minWithdrawalBdt = prefs[Keys.MIN_WITHDRAWAL_BDT] ?: 100.0
        )
    }

    suspend fun setActiveUserId(userId: String?) {
        context.dataStore.edit { prefs ->
            if (userId == null) prefs.remove(Keys.ACTIVE_USER_ID)
            else prefs[Keys.ACTIVE_USER_ID] = userId
        }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setBanglaLanguage(isBangla: Boolean) {
        context.dataStore.edit { it[Keys.IS_BANGLA] = isBangla }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun updateConsents(preferences: Boolean, analytics: Boolean, advertising: Boolean) {
        context.dataStore.edit {
            it[Keys.CONSENT_PREF] = preferences
            it[Keys.CONSENT_ANALYTICS] = analytics
            it[Keys.CONSENT_ADS] = advertising
            it[Keys.CONSENT_CONFIGURED] = true
        }
    }

    suspend fun updateNotificationPrefs(
        quiz: Boolean,
        exam: Boolean,
        level: Boolean,
        rewards: Boolean,
        security: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.NOTIF_QUIZ] = quiz
            it[Keys.NOTIF_EXAM] = exam
            it[Keys.NOTIF_LEVEL] = level
            it[Keys.NOTIF_REWARDS] = rewards
            it[Keys.NOTIF_SECURITY] = security
        }
    }

    suspend fun updateAdminRewardConfig(referralRewardBdt: Double, minWithdrawalBdt: Double) {
        context.dataStore.edit {
            it[Keys.REFERRAL_REWARD_BDT] = referralRewardBdt
            it[Keys.MIN_WITHDRAWAL_BDT] = minWithdrawalBdt
        }
    }
}
