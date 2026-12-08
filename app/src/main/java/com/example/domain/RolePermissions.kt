package com.example.domain

import com.example.data.remote.FsUserProfile

/**
 * Centralized UI & ViewModel RBAC guard matching Master Build v6 Part 2.3.
 * Server-side Firestore Rules remain the ultimate enforcement boundary.
 */
object RolePermissions {

    fun effectiveRole(profile: FsUserProfile?, isSuperAdminOverride: Boolean = false): UserRole {
        if (isSuperAdminOverride) return UserRole.SUPER_ADMIN
        if (profile == null || !profile.active) return UserRole.GUEST
        return UserRole.fromCode(profile.role)
    }

    fun isPendingActivation(profile: FsUserProfile?, isSuperAdminOverride: Boolean = false): Boolean {
        if (isSuperAdminOverride) return false
        return profile == null || !profile.active || UserRole.fromCode(profile.role) == UserRole.GUEST
    }

    fun canCreateOrSubmitWir(role: UserRole): Boolean = when (role) {
        UserRole.SUPER_ADMIN,
        UserRole.CONTRACTOR,
        UserRole.CONSULTANT_ENGINEER,
        UserRole.SURVEY_CONSULTANT -> true
        else -> false
    }

    fun canDecideWir(role: UserRole): Boolean = when (role) {
        UserRole.SUPER_ADMIN,
        UserRole.CONSULTANT_ENGINEER,
        UserRole.SURVEY_CONSULTANT,
        UserRole.OWNER_ENGINEER -> true
        else -> false
    }

    fun canEditLabOrSoilTests(role: UserRole): Boolean = when (role) {
        UserRole.SUPER_ADMIN,
        UserRole.CONSULTANT_ENGINEER,
        UserRole.SURVEY_CONSULTANT,
        UserRole.CONTRACTOR -> true
        else -> false
    }

    fun canImportDeliveriesOrGis(role: UserRole): Boolean = when (role) {
        UserRole.SUPER_ADMIN,
        UserRole.CONSULTANT_ENGINEER,
        UserRole.SURVEY_CONSULTANT -> true
        else -> false
    }

    fun canManageUsersAndSettings(role: UserRole): Boolean =
        role == UserRole.SUPER_ADMIN

    fun filterWirsForRole(
        wirs: List<WirRecord>,
        role: UserRole,
        companyId: String,
    ): List<WirRecord> {
        return when (role) {
            UserRole.CONTRACTOR -> {
                if (companyId.isBlank()) emptyList()
                else wirs.filter { it.companyId.equals(companyId, ignoreCase = true) || StationUtils.normalizeArabic(it.companyId) == StationUtils.normalizeArabic(companyId) }
            }
            UserRole.GUEST -> emptyList()
            else -> wirs
        }
    }

    fun filterSoilTestsForRole(
        tests: List<SoilTestRecord>,
        role: UserRole,
        companyId: String,
    ): List<SoilTestRecord> {
        return when (role) {
            UserRole.CONTRACTOR -> {
                if (companyId.isBlank()) emptyList()
                else tests.filter { it.companyId.equals(companyId, ignoreCase = true) || StationUtils.normalizeArabic(it.companyId) == StationUtils.normalizeArabic(companyId) }
            }
            UserRole.GUEST -> emptyList()
            else -> tests
        }
    }
}
