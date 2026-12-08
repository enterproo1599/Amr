package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AccessCodeDefaults
import com.example.domain.AccessCodeEntry
import com.example.domain.Affiliation
import com.example.domain.AppLanguage
import com.example.domain.AppSession
import com.example.domain.AppThemeMode
import com.example.domain.DigitDisplayMode
import com.example.domain.ProjectConstants
import com.example.domain.UserRole
import com.example.domain.UxMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "al_rif_settings")

data class AppPreferences(
    val themeMode: AppThemeMode = AppThemeMode.NIGHT,
    val uxMode: UxMode = UxMode.EASY,
    val language: AppLanguage = AppLanguage.AR,
    val digitMode: DigitDisplayMode = DigitDisplayMode.WESTERN,
    val splashEnabled: Boolean = true,
    val splashDurationSec: Float = 2.8f,
    val reduceMotion: Boolean = false,
    val fontScale: Float = 1.0f,
    val onboardingCompleted: Boolean = false,
    val appTitleOverride: String = "",
    val customLogoUri: String = "",
    val telegramGroupUrl: String = "",
    val hiddenTabsCsv: String = "",
    val pinLockHash: String = "",
    val pinLockSalt: String = "",
    val activeSessionJson: String = "",
    val accessCodesJson: String = "",
    val aiCopilotEnabled: Boolean = false,
    val enforceLayerPrerequisite: Boolean = true,
    val activeProjectId: String = "P1_154KM",
    val constants: ProjectConstants = ProjectConstants(),
) {
    val isPinLockEnabled: Boolean get() = pinLockHash.isNotBlank() && pinLockSalt.isNotBlank()
    val hiddenTabsSet: Set<String>
        get() = hiddenTabsCsv.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
    val accessCodes: List<AccessCodeEntry>
        get() = SettingsRepository.decodeAccessCodes(accessCodesJson)
    val activeSession: AppSession?
        get() = SettingsRepository.decodeSession(activeSessionJson)
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val UX_MODE = stringPreferencesKey("ux_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val DIGIT_MODE = stringPreferencesKey("digit_mode")
        val SPLASH_ENABLED = booleanPreferencesKey("splash_enabled")
        val SPLASH_DURATION = floatPreferencesKey("splash_duration_sec")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
        val APP_TITLE_OVERRIDE = stringPreferencesKey("app_title_override")
        val CUSTOM_LOGO_URI = stringPreferencesKey("custom_logo_uri")
        val TELEGRAM_GROUP_URL = stringPreferencesKey("telegram_group_url")
        val HIDDEN_TABS_CSV = stringPreferencesKey("hidden_tabs_csv")
        val PIN_HASH = stringPreferencesKey("pin_lock_hash")
        val PIN_SALT = stringPreferencesKey("pin_lock_salt")
        val ACTIVE_SESSION_JSON = stringPreferencesKey("active_session_json")
        val ACCESS_CODES_JSON = stringPreferencesKey("access_codes_json")
        val AI_COPILOT = booleanPreferencesKey("ai_copilot_enabled")
        val ENFORCE_PREREQ = booleanPreferencesKey("enforce_prereq")
        val ACTIVE_PROJECT = stringPreferencesKey("active_project_id")
        val REQ_COMP_SUBGRADE = doublePreferencesKey("req_comp_subgrade")
        val REQ_COMP_SUBBASE = doublePreferencesKey("req_comp_subbase")
        val ELEV_TOL_MM = doublePreferencesKey("elev_tol_mm")
        val CHAINAGE_TOL_PCT = doublePreferencesKey("chainage_tol_pct")
    }

    val preferences: Flow<AppPreferences> = context.settingsDataStore.data
        .catch { exception ->
            if (exception is IOException || exception is Exception) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { p ->
            AppPreferences(
                themeMode = AppThemeMode.fromCode(p[Keys.THEME]),
                uxMode = UxMode.fromCode(p[Keys.UX_MODE]),
                language = AppLanguage.fromCode(p[Keys.LANGUAGE]),
                digitMode = DigitDisplayMode.fromCode(p[Keys.DIGIT_MODE]),
                splashEnabled = p[Keys.SPLASH_ENABLED] ?: true,
                splashDurationSec = (p[Keys.SPLASH_DURATION] ?: 2.8f).coerceIn(0.8f, 6.0f),
                reduceMotion = p[Keys.REDUCE_MOTION] ?: false,
                fontScale = (p[Keys.FONT_SCALE] ?: 1.0f).coerceIn(1.0f, 2.0f),
                onboardingCompleted = p[Keys.ONBOARDING_DONE] ?: false,
                appTitleOverride = p[Keys.APP_TITLE_OVERRIDE].orEmpty(),
                customLogoUri = p[Keys.CUSTOM_LOGO_URI].orEmpty(),
                telegramGroupUrl = p[Keys.TELEGRAM_GROUP_URL].orEmpty(),
                hiddenTabsCsv = p[Keys.HIDDEN_TABS_CSV].orEmpty(),
                pinLockHash = p[Keys.PIN_HASH].orEmpty(),
                pinLockSalt = p[Keys.PIN_SALT].orEmpty(),
                activeSessionJson = p[Keys.ACTIVE_SESSION_JSON].orEmpty(),
                accessCodesJson = p[Keys.ACCESS_CODES_JSON].orEmpty(),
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

    suspend fun currentPreferences(): AppPreferences = preferences.first()

    suspend fun saveActiveSession(session: AppSession?) = safeEdit {
        if (session == null) {
            it.remove(Keys.ACTIVE_SESSION_JSON)
        } else {
            it[Keys.ACTIVE_SESSION_JSON] = encodeSession(session)
        }
    }

    suspend fun saveAccessCodes(codes: List<AccessCodeEntry>) = safeEdit {
        it[Keys.ACCESS_CODES_JSON] = encodeAccessCodes(codes)
    }

    suspend fun setThemeMode(mode: AppThemeMode) = safeEdit { it[Keys.THEME] = mode.code }
    suspend fun setUxMode(mode: UxMode) = safeEdit { it[Keys.UX_MODE] = mode.code }
    suspend fun setLanguage(lang: AppLanguage) = safeEdit { it[Keys.LANGUAGE] = lang.code }
    suspend fun setDigitMode(mode: DigitDisplayMode) = safeEdit { it[Keys.DIGIT_MODE] = mode.code }

    suspend fun setSplashConfig(enabled: Boolean, durationSec: Float) = safeEdit {
        it[Keys.SPLASH_ENABLED] = enabled
        it[Keys.SPLASH_DURATION] = durationSec.coerceIn(0.8f, 6.0f)
    }

    suspend fun setReduceMotion(enabled: Boolean) = safeEdit { it[Keys.REDUCE_MOTION] = enabled }
    suspend fun setFontScale(scale: Float) = safeEdit { it[Keys.FONT_SCALE] = scale.coerceIn(1.0f, 2.0f) }
    suspend fun setOnboardingCompleted(done: Boolean) = safeEdit { it[Keys.ONBOARDING_DONE] = done }
    suspend fun setAppTitleOverride(title: String) = safeEdit { it[Keys.APP_TITLE_OVERRIDE] = title.take(30) }
    suspend fun setCustomLogoUri(uri: String) = safeEdit { it[Keys.CUSTOM_LOGO_URI] = uri.take(512) }
    suspend fun setTelegramGroupUrl(url: String) = safeEdit { it[Keys.TELEGRAM_GROUP_URL] = url.trim().take(256) }
    suspend fun setHiddenTabsCsv(csv: String) = safeEdit { it[Keys.HIDDEN_TABS_CSV] = csv.take(128) }

    suspend fun setUserPin(pin: String) {
        if (pin.length < 4) return
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val salt = Base64.getEncoder().encodeToString(saltBytes)
        val hash = hashPin(pin, salt)
        safeEdit {
            it[Keys.PIN_SALT] = salt
            it[Keys.PIN_HASH] = hash
        }
    }

    suspend fun clearUserPin() = safeEdit {
        it.remove(Keys.PIN_SALT)
        it.remove(Keys.PIN_HASH)
    }

    suspend fun setAiCopilotEnabled(enabled: Boolean) = safeEdit { it[Keys.AI_COPILOT] = enabled }
    suspend fun setEnforcePrerequisite(enforce: Boolean) = safeEdit { it[Keys.ENFORCE_PREREQ] = enforce }
    suspend fun setActiveProject(projectId: String) = safeEdit { it[Keys.ACTIVE_PROJECT] = projectId }

    suspend fun updateConstants(constants: ProjectConstants) = safeEdit {
        it[Keys.REQ_COMP_SUBGRADE] = constants.requiredCompactionSubgradePct
        it[Keys.REQ_COMP_SUBBASE] = constants.requiredCompactionSubbasePct
        it[Keys.ELEV_TOL_MM] = constants.elevationToleranceMm
        it[Keys.CHAINAGE_TOL_PCT] = constants.chainageReconciliationTolerancePct
    }

    private suspend fun safeEdit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        try {
            context.settingsDataStore.edit(block)
        } catch (_: Exception) {
            // Protect UI from storage write I/O failures
        }
    }

    companion object {
        fun hashPin(pin: String, salt: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest("$salt:$pin".toByteArray())
            return digest.joinToString("") { "%02x".format(it) }
        }

        fun verifyPin(pin: String, salt: String, expectedHash: String): Boolean {
            if (salt.isBlank() || expectedHash.isBlank() || pin.length < 4) return false
            return hashPin(pin, salt) == expectedHash
        }

        fun encodeSession(session: AppSession): String = JSONObject().apply {
            put("uid", session.uid)
            put("accessCode", session.accessCode)
            put("displayName", session.displayName)
            put("role", session.role.code)
            put("affiliation", session.affiliation.code)
            put("entityName", session.entityName)
            put("companyId", session.companyId)
        }.toString()

        fun decodeSession(json: String): AppSession? {
            if (json.isBlank()) return null
            return runCatching {
                val obj = JSONObject(json)
                val uid = obj.optString("uid")
                val code = obj.optString("accessCode")
                if (uid.isBlank() || code.isBlank()) return null
                AppSession(
                    uid = uid,
                    accessCode = code,
                    displayName = obj.optString("displayName", "مهندس المشروع"),
                    role = UserRole.fromCode(obj.optString("role")),
                    affiliation = Affiliation.fromCode(obj.optString("affiliation")),
                    entityName = obj.optString("entityName"),
                    companyId = obj.optString("companyId"),
                )
            }.getOrNull()
        }

        fun encodeAccessCodes(list: List<AccessCodeEntry>): String {
            val arr = JSONArray()
            list.forEach { entry ->
                arr.put(
                    JSONObject().apply {
                        put("code", AccessCodeDefaults.normalizeCode(entry.code))
                        put("displayName", entry.displayName)
                        put("role", entry.role.code)
                        put("affiliation", entry.affiliation.code)
                        put("entityName", entry.entityName)
                        put("companyId", entry.companyId)
                        put("active", entry.active)
                        put("builtIn", entry.builtIn)
                    },
                )
            }
            return arr.toString()
        }

        fun decodeAccessCodes(json: String): List<AccessCodeEntry> {
            if (json.isBlank()) return AccessCodeDefaults.defaultEntries
            return runCatching {
                val arr = JSONArray(json)
                val out = ArrayList<AccessCodeEntry>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val code = AccessCodeDefaults.normalizeCode(o.optString("code"))
                    if (code.isBlank()) continue
                    out.add(
                        AccessCodeEntry(
                            code = code,
                            displayName = o.optString("displayName", code),
                            role = UserRole.fromCode(o.optString("role")),
                            affiliation = Affiliation.fromCode(o.optString("affiliation")),
                            entityName = o.optString("entityName"),
                            companyId = o.optString("companyId"),
                            active = o.optBoolean("active", true),
                            builtIn = o.optBoolean("builtIn", false),
                        ),
                    )
                }
                out.ifEmpty { AccessCodeDefaults.defaultEntries }
            }.getOrDefault(AccessCodeDefaults.defaultEntries)
        }
    }
}
