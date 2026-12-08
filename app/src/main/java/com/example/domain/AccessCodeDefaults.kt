package com.example.domain

/**
 * Built-in offline-ready engineering access codes replacing Gmail/Google Sign-In.
 * Super Admin can also manage, copy, disable, or add new custom codes in Settings & Admin.
 */
object AccessCodeDefaults {

    val defaultEntries: List<AccessCodeEntry> = listOf(
        AccessCodeEntry(
            code = "AMR-2026",
            displayName = AppCredits.CREATOR_AR,
            role = UserRole.SUPER_ADMIN,
            affiliation = Affiliation.CONSULTANT_OFFICE,
            entityName = AppCredits.CONSULTANT_NAME_AR,
            companyId = "CONSULTANT",
            active = true,
            builtIn = true,
        ),
        AccessCodeEntry(
            code = "CONS-2026",
            displayName = "مهندس الاستشاري",
            role = UserRole.CONSULTANT_ENGINEER,
            affiliation = Affiliation.CONSULTANT_OFFICE,
            entityName = AppCredits.CONSULTANT_NAME_AR,
            companyId = "CONSULTANT",
            active = true,
            builtIn = true,
        ),
        AccessCodeEntry(
            code = "SURV-2026",
            displayName = "استشاري المساحة",
            role = UserRole.SURVEY_CONSULTANT,
            affiliation = Affiliation.CONSULTANT_OFFICE,
            entityName = "فريق المساحة — مكتب أ.د/ حسن مهدي",
            companyId = "SURVEY",
            active = true,
            builtIn = true,
        ),
        AccessCodeEntry(
            code = "OWNER-2026",
            displayName = "مهندس المالك",
            role = UserRole.OWNER_ENGINEER,
            affiliation = Affiliation.OWNER_ENTITY,
            entityName = AppCredits.CLIENT_NAME_AR,
            companyId = "OWNER",
            active = true,
            builtIn = true,
        ),
        AccessCodeEntry(
            code = "KH-2026",
            displayName = "مهندس شركة الخليج",
            role = UserRole.CONTRACTOR,
            affiliation = Affiliation.CONTRACTOR_COMPANY,
            entityName = "شركة الخليج",
            companyId = "الخليج",
            active = true,
            builtIn = true,
        ),
        AccessCodeEntry(
            code = "AN-2026",
            displayName = "مهندس شركة الأندلس",
            role = UserRole.CONTRACTOR,
            affiliation = Affiliation.CONTRACTOR_COMPANY,
            entityName = "شركة الأندلس",
            companyId = "الأندلس",
            active = true,
            builtIn = true,
        ),
        AccessCodeEntry(
            code = "FR-2026",
            displayName = "مهندس شركة الفرماوي",
            role = UserRole.CONTRACTOR,
            affiliation = Affiliation.CONTRACTOR_COMPANY,
            entityName = "شركة الفرماوي",
            companyId = "الفرماوي",
            active = true,
            builtIn = true,
        ),
        AccessCodeEntry(
            code = "FD-2026",
            displayName = "مهندس شركة فادماك",
            role = UserRole.CONTRACTOR,
            affiliation = Affiliation.CONTRACTOR_COMPANY,
            entityName = "شركة فادماك",
            companyId = "فادماك",
            active = true,
            builtIn = true,
        ),
        AccessCodeEntry(
            code = "FT-2026",
            displayName = "مهندس شركة الفتح",
            role = UserRole.CONTRACTOR,
            affiliation = Affiliation.CONTRACTOR_COMPANY,
            entityName = "شركة الفتح",
            companyId = "الفتح",
            active = true,
            builtIn = true,
        ),
        AccessCodeEntry(
            code = "SS-2026",
            displayName = "مهندس شركة سيفن ستار",
            role = UserRole.CONTRACTOR,
            affiliation = Affiliation.CONTRACTOR_COMPANY,
            entityName = "شركة سيفن ستار",
            companyId = "سيفن ستار",
            active = true,
            builtIn = true,
        ),
        AccessCodeEntry(
            code = "OL-2026",
            displayName = "مهندس شركة العلا",
            role = UserRole.CONTRACTOR,
            affiliation = Affiliation.CONTRACTOR_COMPANY,
            entityName = "شركة العلا",
            companyId = "العلا",
            active = true,
            builtIn = true,
        ),
        AccessCodeEntry(
            code = "GM-2026",
            displayName = "مهندس شركة جمعة بدر",
            role = UserRole.CONTRACTOR,
            affiliation = Affiliation.CONTRACTOR_COMPANY,
            entityName = "شركة جمعة بدر",
            companyId = "جمعة بدر",
            active = true,
            builtIn = true,
        ),
    )

    fun normalizeCode(raw: String): String =
        StationUtils.toWesternDigits(raw)
            .trim()
            .replace(" ", "")
            .uppercase()

    fun findMatch(rawCode: String, entries: List<AccessCodeEntry>): AccessCodeEntry? {
        val target = normalizeCode(rawCode)
        if (target.isEmpty()) return null
        return entries.firstOrNull { normalizeCode(it.code) == target }
    }

    fun toSession(entry: AccessCodeEntry, customDisplayName: String = ""): AppSession {
        val normCode = normalizeCode(entry.code)
        return AppSession(
            uid = "code_${normCode.lowercase().replace(Regex("[^a-z0-9_]"), "_")}",
            accessCode = normCode,
            displayName = customDisplayName.trim().ifBlank { entry.displayName }.take(80),
            role = entry.role,
            affiliation = entry.affiliation,
            entityName = entry.entityName,
            companyId = entry.companyId,
        )
    }
}
