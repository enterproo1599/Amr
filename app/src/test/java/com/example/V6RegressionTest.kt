package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleGuestData
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.SettingsRepository
import com.example.data.remote.FsUserProfile
import com.example.domain.AppLanguage
import com.example.domain.AppThemeMode
import com.example.domain.ChecklistSeverity
import com.example.domain.IngestionParsers
import com.example.domain.LatLon
import com.example.domain.ProjectCompletenessEngine
import com.example.domain.RoadAxis
import com.example.domain.RoadPart
import com.example.domain.RoadProgressSummary
import com.example.domain.RolePermissions
import com.example.domain.StationSheetRow
import com.example.domain.UserRole
import com.example.domain.WirRecord
import com.example.domain.WirStatus
import com.example.domain.AccessCodeDefaults
import com.example.domain.AccessCodeEntry
import com.example.domain.Affiliation
import com.example.ui.AuthUiState
import com.example.ui.AuthViewModel
import com.example.ui.components.AuthGateScreen
import com.example.ui.screens.GuestShell
import androidx.room.Room
import com.example.data.local.AppDatabase
import com.example.data.local.LocalCustomRoadEntity
import com.example.data.local.LocalTeamMessageEntity
import com.example.data.local.LocalMappers.toCustomEntity
import com.example.data.local.LocalMappers.toDomain
import com.example.data.local.LocalMappers.toEntity
import com.example.data.remote.FirestoreRepository
import com.example.ui.theme.AlRifAlMasryTheme
import com.example.ui.theme.AlRifVisualConfig
import com.example.ui.theme.ContrastMath
import com.example.ui.theme.DayBackground
import com.example.ui.theme.DayOnSurface
import com.example.ui.theme.DayPrimary
import com.example.ui.theme.DaySurface
import com.example.ui.theme.NightBackground
import com.example.ui.theme.NightOnSurface
import com.example.ui.theme.NightPrimary
import com.example.ui.theme.NightSurface
import com.example.ui.theme.SunBackground
import com.example.ui.theme.SunOnSurface
import com.example.ui.theme.SunPrimary
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V6RegressionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `theme palettes satisfy WCAG AA and Sunlight AAA contrast ratios`() {
        assertTrue(ContrastMath.contrastRatio(NightOnSurface, NightBackground) >= 4.5)
        assertTrue(ContrastMath.contrastRatio(NightPrimary, NightBackground) >= 4.5)
        assertTrue(ContrastMath.contrastRatio(DayOnSurface, DayBackground) >= 4.5)
        assertTrue(ContrastMath.contrastRatio(DayPrimary, DaySurface) >= 4.5)
        assertTrue(ContrastMath.contrastRatio(SunOnSurface, SunBackground) >= 7.0)
        assertTrue(ContrastMath.contrastRatio(SunPrimary, SunBackground) >= 7.0)
    }

    @Test
    fun `crash guard redacts PII and breaks startup crash loops`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        CrashGuard.clearCrashState(context)

        val ex = IllegalStateException("Auth failed for amerhussine9@gmail.com phone 01032258579 token Bearer secret12345")
        CrashGuard.persistSanitizedCrash(context, "main", ex, nowMs = 1_000_000L)
        CrashGuard.persistSanitizedCrash(context, "main", ex, nowMs = 1_005_000L)

        val report = CrashGuard.readPendingCrash(context)
        assertNotNull(report)
        assertTrue(report!!.isBootLoop)
        assertEquals(2, report.crashCount)
        assertFalse(report.summary.contains("amerhussine9"))
        assertFalse(report.summary.contains("01032258579"))
        assertFalse(report.summary.contains("secret12345"))

        CrashGuard.clearCrashState(context)
        assertNull(CrashGuard.readPendingCrash(context))
    }

    @Test
    fun `guest sample data is strictly isolated from real contractors and WIR records`() {
        val forbidden = listOf("الخليج", "الأندلس", "الفرماوي", "فادماك", "الفتح", "سيفن ستار", "العلا", "جمعة بدر")
        val blob = buildString {
            SampleGuestData.summaryMetrics.forEach {
                append(it.titleAr).append(' ').append(it.scopeAr).append(' ').append(it.sampleNoteAr).append(' ')
            }
            SampleGuestData.sampleMapShapes.forEach {
                append(it.code).append(' ').append(it.categoryAr).append(' ')
            }
        }
        forbidden.forEach { company ->
            assertFalse("Guest sample leaked company name $company", blob.contains(company))
        }
    }

    @Test
    fun `guest shell renders read only banner and sign in CTA without network or firestore`() {
        composeTestRule.setContent {
            AlRifAlMasryTheme(themeMode = AppThemeMode.SUNLIGHT, language = AppLanguage.AR, fontScale = 2.0f) {
                GuestShell(
                    preferences = AppPreferences(themeMode = AppThemeMode.SUNLIGHT, fontScale = 2.0f),
                    onRequestSignIn = {},
                    onSetTheme = {},
                    onSetLanguage = {},
                    onSetReduceMotion = {},
                    onSetFontScale = {},
                )
            }
        }
        composeTestRule.onNodeWithTag("guest_mode_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("guest_sign_in_banner_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("guest_sample_summary_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("guest_overview_list").performScrollToNode(hasTestTag("credit_footer_card"))
        composeTestRule.onNodeWithTag("credit_footer_card").assertIsDisplayed()
    }

    @Test
    fun `auth gate displays theme language toggles, access code input, guest entry, and works at 200 percent font scale`() {
        composeTestRule.setContent {
            AlRifAlMasryTheme(themeMode = AppThemeMode.NIGHT, language = AppLanguage.AR, fontScale = 2.0f) {
                AuthGateScreen(
                    authState = AuthUiState.SignedOut,
                    language = AppLanguage.AR,
                    themeMode = AppThemeMode.NIGHT,
                    onSignInWithCode = { _, _ -> },
                    onGuestEntryClick = {},
                )
            }
        }
        composeTestRule.onNodeWithTag("login_lang_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_theme_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("access_code_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("code_signin_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("guest_entry_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("credit_footer_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `user pin lock hash verifies only matching salted PIN`() {
        val salt = "test_salt_1234"
        val hash = SettingsRepository.hashPin("7391", salt)
        assertTrue(SettingsRepository.verifyPin("7391", salt, hash))
        assertFalse(SettingsRepository.verifyPin("0000", salt, hash))
        assertFalse(SettingsRepository.verifyPin("1234", salt, hash))
    }

    @Test
    fun `delivery dedupe id and KMZ round-trip preserve accuracy without duplicates`() {
        val id1 = IngestionParsers.computeDeliveryDedupeId("الخليج", "SR2", "g1", 40.0, 160.0, "2026-12-06")
        val id2 = IngestionParsers.computeDeliveryDedupeId("الخليج", "sr2", "G1", 40.0, 160.0, "2026-12-06")
        assertEquals(id1, id2)

        val road = RoadAxis(
            code = "SR9",
            lengthM = 200.0,
            startM = 0.0,
            endM = 200.0,
            parts = listOf(
                RoadPart(
                    0.0,
                    200.0,
                    listOf(
                        LatLon(29.9000, 28.2200, 0.0),
                        LatLon(29.9020, 28.2200, 200.0),
                    ),
                ),
            ),
        )
        val kmz = IngestionParsers.exportRoadsToKmzBytes(
            listOf(road),
            mapOf(
                "SR9" to RoadProgressSummary(
                    roadCode = "SR9",
                    designLengthM = 200.0,
                    formCoveredM = 100.0,
                    formPct = 50.0,
                    g1CoveredM = 40.0,
                    g1Pct = 20.0,
                    g2CoveredM = 0.0,
                    g2Pct = 0.0,
                    formIntervals = emptyList(),
                    formRemaining = emptyList(),
                    g1Intervals = emptyList(),
                    g1Remaining = emptyList(),
                    g2Intervals = emptyList(),
                    g2Remaining = emptyList(),
                ),
            ),
        )
        val parsedBack = IngestionParsers.parseKmzBytes(kmz)
        assertEquals(1, parsedBack.size)
        assertEquals("SR9", parsedBack.first().code)
        assertTrue(parsedBack.first().lengthM > 150.0)
    }

    @Test
    fun `rbac isolates contractor records and completeness engine flags missing surveys`() {
        val contractorProfile = FsUserProfile(
            userId = "u1",
            role = UserRole.CONTRACTOR.code,
            companyId = "الخليج",
            active = true,
        )
        val role = RolePermissions.effectiveRole(contractorProfile, isSuperAdminOverride = false)
        assertEquals(UserRole.CONTRACTOR, role)
        assertTrue(RolePermissions.canCreateOrSubmitWir(role))
        assertFalse(RolePermissions.canDecideWir(role))

        val wirs = listOf(
            WirRecord(
                id = "w1",
                userId = "u1",
                memberUids = listOf("u1"),
                reqNo = "WIR-1",
                projectId = "P1_154KM",
                companyId = "الخليج",
                roadCode = "MR1",
                fromStationM = 0.0,
                toStationM = 200.0,
                status = WirStatus.SUBMITTED,
            ),
            WirRecord(
                id = "w2",
                userId = "u2",
                memberUids = listOf("u2"),
                reqNo = "WIR-2",
                projectId = "P1_154KM",
                companyId = "الأندلس",
                roadCode = "MR2",
                fromStationM = 0.0,
                toStationM = 200.0,
                status = WirStatus.SUBMITTED,
            ),
        )
        val filtered = RolePermissions.filterWirsForRole(wirs, role, contractorProfile.companyId)
        assertEquals(1, filtered.size)
        assertEquals("w1", filtered.first().id)

        val checklist = ProjectCompletenessEngine.evaluate(
            activeProjectId = "P1_154KM",
            roads = emptyList(),
            stationRows = listOf(
                StationSheetRow("s1", "MR1", 0.0, 0.0, 0.0, 10.0, 10.05, 50.0, false),
            ),
            labTests = emptyList(),
            soilTests = emptyList(),
            wirs = filtered,
            outboxCount = 1,
        )
        assertTrue(checklist.any { it.id == "station_levels" && it.severity == ChecklistSeverity.WARNING })
        assertTrue(checklist.any { it.id == "lab_proctor" && it.severity == ChecklistSeverity.WARNING })
        assertTrue(checklist.any { it.id == "sync_outbox" && it.severity == ChecklistSeverity.WARNING })
    }

    @Test
    fun `night semantic status colors and defaults meet readability and visual specs`() {
        val nightSemantic = AlRifVisualConfig(themeMode = AppThemeMode.NIGHT).semanticColors
        assertTrue(ContrastMath.contrastRatio(nightSemantic.approvedFg, nightSemantic.approvedBg) >= 4.5)
        assertTrue(ContrastMath.contrastRatio(nightSemantic.rejectedFg, nightSemantic.rejectedBg) >= 4.5)
        assertTrue(ContrastMath.contrastRatio(nightSemantic.partialFg, nightSemantic.partialBg) >= 4.5)
        assertTrue(ContrastMath.contrastRatio(nightSemantic.layerForm, NightSurface) >= 4.5)
        assertTrue(ContrastMath.contrastRatio(nightSemantic.layerG1, NightSurface) >= 4.5)
        assertTrue(ContrastMath.contrastRatio(nightSemantic.layerG2, NightSurface) >= 4.5)

        val defaultPrefs = AppPreferences()
        assertEquals(AppThemeMode.NIGHT, defaultPrefs.themeMode)
        assertTrue(defaultPrefs.splashDurationSec >= 2.5f)
    }

    @Test
    fun `dxf export round-trip and room v3 entities with photo URIs work cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val road = RoadAxis(
            code = "SR_CAD1",
            lengthM = 120.0,
            startM = 0.0,
            endM = 120.0,
            parts = listOf(
                RoadPart(
                    0.0,
                    120.0,
                    listOf(
                        LatLon(29.901, 28.221, 0.0),
                        LatLon(29.902, 28.222, 120.0),
                    ),
                ),
            ),
            primaryCompany = "الخليج",
        )
        val dxf = IngestionParsers.exportRoadsToDxf(listOf(road))
        val parsed = IngestionParsers.parseDxfPolylines(dxf)
        assertEquals(1, parsed.size)
        assertEquals("SR_CAD1", parsed.first().code)

        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.appDao()
            val wir = WirRecord(
                id = "w_photo",
                userId = "u1",
                memberUids = listOf("u1"),
                reqNo = "WIR-99",
                projectId = "P1_154KM",
                companyId = "الخليج",
                roadCode = "SR_CAD1",
                fromStationM = 0.0,
                toStationM = 120.0,
                photoUris = listOf("file:///tmp/cam_1.jpg", "file:///tmp/gal_2.jpg"),
            )
            dao.upsertWir(wir.toEntity())
            val storedWir = dao.observeWirs().first().first().toDomain()
            assertEquals(2, storedWir.photoUris.size)

            dao.insertTeamMessage(
                LocalTeamMessageEntity(
                    id = "m1",
                    userId = "u1",
                    senderName = "م/ عمرو",
                    senderRole = "مدير النظام",
                    body = "استلام قطاع SR_CAD1 اليوم",
                    roadCode = "SR_CAD1",
                    createdAtMillis = 12345L,
                ),
            )
            assertEquals(1, dao.observeTeamMessages().first().size)

            dao.upsertCustomRoad(road.toCustomEntity())
            assertEquals(1, dao.observeCustomRoads().first().size)
        } finally {
            db.close()
        }

        // Guarded Firebase initialization never throws even when Google Services isn't bound
        val repo = FirestoreRepository(context, authOrNull = null)
        assertFalse(repo.isFirebaseReady)
    }

    @Test
    fun `access code authentication works completely offline without gmail`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settingsRepo = SettingsRepository(context)

        // Default codes support Admin, Consultant, Survey, Owner, and all Contractor companies
        val adminMatch = AccessCodeDefaults.findMatch("amr-٢٠٢٦", AccessCodeDefaults.defaultEntries)
        assertNotNull(adminMatch)
        assertEquals(UserRole.SUPER_ADMIN, adminMatch!!.role)

        val khMatch = AccessCodeDefaults.findMatch("kh-2026", AccessCodeDefaults.defaultEntries)
        assertNotNull(khMatch)
        assertEquals(UserRole.CONTRACTOR, khMatch!!.role)
        assertEquals("الخليج", khMatch.companyId)

        assertNull(AccessCodeDefaults.findMatch("INVALID-999", AccessCodeDefaults.defaultEntries))

        // Session encode/decode round-trip and custom access code persistence
        val custom = AccessCodeEntry(
            code = "ENG-77",
            displayName = "م/ اختبار",
            role = UserRole.CONSULTANT_ENGINEER,
            affiliation = Affiliation.CONSULTANT_OFFICE,
            entityName = "مكتب الاستشاري",
            companyId = "CONSULTANT",
        )
        val encodedCodes = SettingsRepository.encodeAccessCodes(AccessCodeDefaults.defaultEntries + custom)
        val decodedCodes = SettingsRepository.decodeAccessCodes(encodedCodes)
        assertNotNull(AccessCodeDefaults.findMatch("ENG-77", decodedCodes))

        val session = AccessCodeDefaults.toSession(adminMatch, "م/ عمرو حسين")
        val decodedSession = SettingsRepository.decodeSession(SettingsRepository.encodeSession(session))
        assertEquals("AMR-2026", decodedSession?.accessCode)
        assertEquals(UserRole.SUPER_ADMIN, decodedSession?.role)

        // AuthViewModel signs in cleanly without Google Play Services or Gmail
        val vm = AuthViewModel(settingsRepo)
        vm.signInWithAccessCode("WRONG-CODE")
        val errDeadline = System.currentTimeMillis() + 5000L
        while (vm.uiState.value !is AuthUiState.Error && System.currentTimeMillis() < errDeadline) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(20)
        }
        assertTrue(vm.uiState.value is AuthUiState.Error)

        vm.signInWithAccessCode("CONS-2026", "م/ استشاري")
        val okDeadline = System.currentTimeMillis() + 5000L
        while (vm.uiState.value !is AuthUiState.SignedIn && System.currentTimeMillis() < okDeadline) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(20)
        }
        assertTrue(vm.uiState.value is AuthUiState.SignedIn)
        val signedIn = vm.uiState.value as AuthUiState.SignedIn
        assertEquals(UserRole.CONSULTANT_ENGINEER, signedIn.session.role)
        assertEquals("CONS-2026", signedIn.session.accessCode)
    }
}
