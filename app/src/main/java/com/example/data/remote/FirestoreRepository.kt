package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.domain.Affiliation
import com.example.domain.AppCredits
import com.example.domain.LabTestRecord
import com.example.domain.SoilTestRecord
import com.example.domain.UserRole
import com.example.domain.WirRecord
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreRepository(
    context: Context,
    val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {
    val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id),
    )

    private fun isVerifiedSuperAdmin(user: FirebaseUser?): Boolean {
        return user != null &&
            user.isEmailVerified &&
            user.email.equals(AppCredits.SUPER_ADMIN_EMAIL, ignoreCase = true)
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<FsUserProfile> {
        val docRef = db.collection("users").document(user.uid)
        return try {
            val snap = docRef.get().await()
            val existing = snap.toObject(
                FsUserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            if (existing != null && snap.exists()) {
                Result.success(existing)
            } else {
                val isCreator = isVerifiedSuperAdmin(user)
                val profile = FsUserProfile(
                    id = user.uid,
                    userId = user.uid,
                    displayName = user.displayName?.take(100)?.ifBlank { null }
                        ?: if (isCreator) AppCredits.CREATOR_AR else "مهندس ميداني",
                    email = user.email,
                    affiliation = if (isCreator) Affiliation.CONSULTANT_OFFICE.code else Affiliation.GUEST.code,
                    entityName = if (isCreator) AppCredits.CONSULTANT_NAME_AR else "زائر — بانتظار التفعيل",
                    role = if (isCreator) UserRole.SUPER_ADMIN.code else UserRole.GUEST.code,
                    companyId = if (isCreator) "CONSULTANT" else "",
                    active = isCreator,
                )
                docRef.set(profile.toCreateMap()).await()
                Result.success(profile)
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, "users/${user.uid}", auth)
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<FsUserProfile?> = callbackFlow {
        val reg = db.collection("users").document(uid).addSnapshotListener { snap, err ->
            if (err != null) {
                handleFirestoreError(err, OperationType.GET, "users/$uid", auth)
                cancel(CancellationException("Firestore profile listener failed", err))
                return@addSnapshotListener
            }
            val profile = snap?.toObject(
                FsUserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            trySend(profile)
        }
        awaitClose { reg.remove() }
    }

    fun observeAllUsersForAdmin(): Flow<List<FsUserProfile>> = callbackFlow {
        val reg = db.collection("users")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "users", auth)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        FsUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun adminUpdateUser(
        targetUid: String,
        role: UserRole,
        affiliation: Affiliation,
        entityName: String,
        companyId: String,
        active: Boolean,
    ): Result<Unit> {
        return try {
            db.collection("users").document(targetUid).update(
                mapOf(
                    "role" to role.code,
                    "affiliation" to affiliation.code,
                    "entityName" to entityName.take(120),
                    "companyId" to companyId.take(64),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid", auth)
            Result.failure(e)
        }
    }

    fun observeWirs(user: FirebaseUser): Flow<List<WirRecord>> = callbackFlow {
        val query: Query = if (isVerifiedSuperAdmin(user)) {
            db.collection("wirs").orderBy("updatedAt", Query.Direction.DESCENDING)
        } else {
            db.collection("wirs").whereArrayContains("memberUids", user.uid)
        }
        val reg = query.addSnapshotListener { snap, err ->
            if (err != null) {
                handleFirestoreError(err, OperationType.LIST, "wirs", auth)
                cancel(CancellationException("Firestore WIR listener failed", err))
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                doc.toObject(FsWir::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.toDomain()
            }.orEmpty().sortedByDescending { it.updatedAtMillis }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    suspend fun createWir(wir: WirRecord, uid: String): Result<Unit> {
        val safeId = sanitizeDocId(wir.id)
        return try {
            db.collection("wirs").document(safeId).set(FsWir.toCreateMap(wir, uid)).await()
            Result.success(Unit)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, "wirs/$safeId", auth)
            Result.failure(e)
        }
    }

    suspend fun updateWir(wir: WirRecord): Result<Unit> {
        val safeId = sanitizeDocId(wir.id)
        return try {
            val nextVersion = wir.version + 1
            db.collection("wirs").document(safeId)
                .update(FsWir.toUpdateMap(wir, nextVersion))
                .await()
            Result.success(Unit)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "wirs/$safeId", auth)
            Result.failure(e)
        }
    }

    fun observeSoilTests(user: FirebaseUser): Flow<List<SoilTestRecord>> = callbackFlow {
        val query: Query = if (isVerifiedSuperAdmin(user)) {
            db.collection("soil_tests").orderBy("createdAt", Query.Direction.DESCENDING)
        } else {
            db.collection("soil_tests").whereArrayContains("memberUids", user.uid)
        }
        val reg = query.addSnapshotListener { snap, err ->
            if (err != null) {
                handleFirestoreError(err, OperationType.LIST, "soil_tests", auth)
                cancel(CancellationException("Firestore soil tests listener failed", err))
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                doc.toObject(FsSoilTest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.toDomain()
            }.orEmpty().sortedByDescending { it.createdAtMillis }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    suspend fun createSoilTest(test: SoilTestRecord, uid: String): Result<Unit> {
        val safeId = sanitizeDocId(test.id)
        return try {
            db.collection("soil_tests").document(safeId)
                .set(FsSoilTest.toCreateMap(test, uid))
                .await()
            Result.success(Unit)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, "soil_tests/$safeId", auth)
            Result.failure(e)
        }
    }

    fun observeLabTests(user: FirebaseUser): Flow<List<LabTestRecord>> = callbackFlow {
        val query: Query = if (isVerifiedSuperAdmin(user)) {
            db.collection("lab_tests").orderBy("createdAt", Query.Direction.DESCENDING)
        } else {
            db.collection("lab_tests").whereArrayContains("memberUids", user.uid)
        }
        val reg = query.addSnapshotListener { snap, err ->
            if (err != null) {
                handleFirestoreError(err, OperationType.LIST, "lab_tests", auth)
                cancel(CancellationException("Firestore lab tests listener failed", err))
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                doc.toObject(FsLabTest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.toDomain()
            }.orEmpty().sortedByDescending { it.createdAtMillis }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    suspend fun createLabTest(test: LabTestRecord, uid: String): Result<Unit> {
        val safeId = sanitizeDocId(test.id)
        return try {
            db.collection("lab_tests").document(safeId)
                .set(FsLabTest.toCreateMap(test, uid))
                .await()
            Result.success(Unit)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, "lab_tests/$safeId", auth)
            Result.failure(e)
        }
    }

    suspend fun appendAuditLog(
        uid: String,
        logId: String,
        entity: String,
        entityId: String,
        action: String,
        actorRole: String,
        summary: String,
    ): Result<Unit> {
        val safeId = sanitizeDocId(logId)
        return try {
            db.collection("audit_logs").document(safeId).set(
                mapOf(
                    "userId" to uid,
                    "entity" to entity.take(64),
                    "entityId" to entityId.take(128),
                    "action" to action.take(64),
                    "actorRole" to actorRole.take(64),
                    "summary" to summary.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, "audit_logs/$safeId", auth)
            Result.failure(e)
        }
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.ifBlank { "doc_${System.currentTimeMillis()}" }.take(128)
    }

    companion object {
        fun unwrapFirestoreError(cause: Throwable?): Throwable? {
            var current = cause
            while (current != null && current !is FirebaseFirestoreException) {
                current = current.cause
            }
            return current ?: cause
        }
    }
}
