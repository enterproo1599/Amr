package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppLanguage
import com.example.domain.AppThemeMode
import com.example.domain.DigitDisplayMode
import com.example.domain.ProjectConstants
import com.example.domain.UxMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "al_rif_settings")

data class AppPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DAY,
    val uxMode: UxMode = UxMode.EASY,
    val language: AppLanguage = AppLanguage.AR,
    val digitMode: DigitDisplayMode = DigitDisplayMode.WESTERN,
    val splashEnabled: Boolean = true,
    val splashDurationSec: Float = 1.6f,
    val aiCopilotEnabled: Boolean = false, // Feature-flagged OFF by default per spec
    val enforceLayerPrerequisite: Boolean = true,
    val activeProjectId: String = "P1_154KM",
    val constants: ProjectConstants = ProjectConstants(),
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val UX_MODE = stringPreferencesKey("ux_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val DIGIT_MODE = stringPreferencesKey("digit_mode")
        val SPLASH_ENABLED = booleanPreferencesKey("splash_enabled")
        val SPLASH_DURATION = floatPreferencesKey("splash_duration_sec")
        val AI_COPILOT = booleanPreferencesKey("ai_copilot_enabled")
        val ENFORCE_PREREQ = booleanPreferencesKey("enforce_prereq")
        val ACTIVE_PROJECT = stringPreferencesKey("active_project_id")
        val REQ_COMP_SUBGRADE = doublePreferencesKey("req_comp_subgrade")
        val REQ_COMP_SUBBASE = doublePreferencesKey("req_comp_subbase")
        val ELEV_TOL_MM = doublePreferencesKey("elev_tol_mm")
        val CHAINAGE_TOL_PCT = doublePreferencesKey("chainage_tol_pct")
    }

    val preferences: Flow<AppPreferences> = context.settingsDataStore.data.map { p ->
        AppPreferences(
            themeMode = AppThemeMode.fromCode(p[Keys.THEME]),
            uxMode = UxMode.fromCode(p[Keys.UX_MODE]),
            language = AppLanguage.fromCode(p[Keys.LANGUAGE]),
            digitMode = DigitDisplayMode.fromCode(p[Keys.DIGIT_MODE]),
            splashEnabled = p[Keys.SPLASH_ENABLED] ?: true,
            splashDurationSec = (p[Keys.SPLASH_DURATION] ?: 1.6f).coerceIn(0.5f, 5.0f),
            aiCopilotEnabled = p[Keys.AI_COPILOT] ?: false,
            enforceLayerPrerequisite = p[Keys.ENFORCE_PREREQ] ?: true,
            activeProjectId = p[Keys.ACTIVE_PROJECT] ?: "P1_154KM",
            constants = ProjectConstants(
                requiredCompactionSubgradePct = p[Keys.REQ_COMP_SUBGRADE] ?: 95.0,
                requiredCompactionSubbasePct = p[Keys.REQ_COMP_SUBBASE] ?: 95.0,
                elevationToleranceMm = p[Keys.ELEV_TOL_MM] ?: 20.0,
                chainageReconciliationTolerancePct = p[Keys.CHAINAGE_TOL_PCT] ?: 0.5,
            ),
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME] = mode.code }
    }

    suspend fun setUxMode(mode: UxMode) {
        context.settingsDataStore.edit { it[Keys.UX_MODE] = mode.code }
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.settingsDataStore.edit { it[Keys.LANGUAGE] = lang.code }
    }

    suspend fun setDigitMode(mode: DigitDisplayMode) {
        context.settingsDataStore.edit { it[Keys.DIGIT_MODE] = mode.code }
    }

    suspend fun setSplashConfig(enabled: Boolean, durationSec: Float) {
        context.settingsDataStore.edit {
            it[Keys.SPLASH_ENABLED] = enabled
            it[Keys.SPLASH_DURATION] = durationSec.coerceIn(0.5f, 5.0f)
        }
    }

    suspend fun setAiCopilotEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AI_COPILOT] = enabled }
    }

    suspend fun setEnforcePrerequisite(enforce: Boolean) {
        context.settingsDataStore.edit { it[Keys.ENFORCE_PREREQ] = enforce }
    }

    suspend fun setActiveProject(projectId: String) {
        context.settingsDataStore.edit { it[Keys.ACTIVE_PROJECT] = projectId }
    }

    suspend fun updateConstants(constants: ProjectConstants) {
        context.settingsDataStore.edit {
            it[Keys.REQ_COMP_SUBGRADE] = constants.requiredCompactionSubgradePct
            it[Keys.REQ_COMP_SUBBASE] = constants.requiredCompactionSubbasePct
            it[Keys.ELEV_TOL_MM] = constants.elevationToleranceMm
            it[Keys.CHAINAGE_TOL_PCT] = constants.chainageReconciliationTolerancePct
        }
    }
}
