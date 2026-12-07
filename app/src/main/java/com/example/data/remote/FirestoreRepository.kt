package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.domain.Affiliation
import com.example.domain.AppCredits
import com.example.domain.LabTestRecord
import com.example.domain.SoilTestRecord
import com.example.domain.UserRole
import com.example.domain.WirRecord
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await

class FirestoreRepository(
    context: Context,
    val authOrNull: FirebaseAuth? = resolveAuth(context),
) {
    val dbOrNull: FirebaseFirestore? = resolveFirestore(context)
    val isFirebaseReady: Boolean get() = authOrNull != null && dbOrNull != null

    private fun isVerifiedSuperAdmin(user: FirebaseUser?): Boolean {
        return user != null &&
            user.isEmailVerified &&
            user.email.equals(AppCredits.SUPER_ADMIN_EMAIL, ignoreCase = true)
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<FsUserProfile> {
        val db = dbOrNull ?: return Result.success(fallbackProfile(user))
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
                val profile = fallbackProfile(user)
                docRef.set(profile.toCreateMap()).await()
                Result.success(profile)
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, "users/${user.uid}", authOrNull)
            Result.failure(e)
        }
    }

    private fun fallbackProfile(user: FirebaseUser): FsUserProfile {
        val isCreator = isVerifiedSuperAdmin(user)
        return FsUserProfile(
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
    }

    fun observeUserProfile(uid: String): Flow<FsUserProfile?> {
        val db = dbOrNull ?: return flowOf(null)
        return callbackFlow {
            val reg = runCatching {
                db.collection("users").document(uid).addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.GET, "users/$uid", authOrNull)
                        trySend(null)
                        return@addSnapshotListener
                    }
                    val profile = snap?.toObject(
                        FsUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                    trySend(profile)
                }
            }.getOrNull()
            if (reg == null) trySend(null)
            awaitClose { runCatching { reg?.remove() } }
        }
    }

    fun observeAllUsersForAdmin(): Flow<List<FsUserProfile>> {
        val db = dbOrNull ?: return flowOf(emptyList())
        return callbackFlow {
            val reg = runCatching {
                db.collection("users")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .addSnapshotListener { snap, err ->
                        if (err != null) {
                            handleFirestoreError(err, OperationType.LIST, "users", authOrNull)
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
            }.getOrNull()
            if (reg == null) trySend(emptyList())
            awaitClose { runCatching { reg?.remove() } }
        }
    }

    suspend fun adminUpdateUser(
        targetUid: String,
        role: UserRole,
        affiliation: Affiliation,
        entityName: String,
        companyId: String,
        active: Boolean,
    ): Result<Unit> {
        val db = dbOrNull ?: return Result.failure(IllegalStateException("Firebase unavailable"))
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
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid", authOrNull)
            Result.failure(e)
        }
    }

    fun observeWirs(user: FirebaseUser): Flow<List<WirRecord>> {
        val db = dbOrNull ?: return flowOf(emptyList())
        return callbackFlow {
            val query: Query = if (isVerifiedSuperAdmin(user)) {
                db.collection("wirs").orderBy("updatedAt", Query.Direction.DESCENDING)
            } else {
                db.collection("wirs").whereArrayContains("memberUids", user.uid)
            }
            val reg = runCatching {
                query.addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.LIST, "wirs", authOrNull)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { doc ->
                        doc.toObject(FsWir::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.toDomain()
                    }.orEmpty().sortedByDescending { it.updatedAtMillis }
                    trySend(list)
                }
            }.getOrNull()
            if (reg == null) trySend(emptyList())
            awaitClose { runCatching { reg?.remove() } }
        }
    }

    suspend fun createWir(wir: WirRecord, uid: String): Result<Unit> {
        val db = dbOrNull ?: return Result.failure(IllegalStateException("Firebase unavailable"))
        val safeId = sanitizeDocId(wir.id)
        return try {
            db.collection("wirs").document(safeId).set(FsWir.toCreateMap(wir, uid)).await()
            Result.success(Unit)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, "wirs/$safeId", authOrNull)
            Result.failure(e)
        }
    }

    suspend fun updateWir(wir: WirRecord): Result<Unit> {
        val db = dbOrNull ?: return Result.failure(IllegalStateException("Firebase unavailable"))
        val safeId = sanitizeDocId(wir.id)
        return try {
            val nextVersion = wir.version + 1
            db.collection("wirs").document(safeId)
                .update(FsWir.toUpdateMap(wir, nextVersion))
                .await()
            Result.success(Unit)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "wirs/$safeId", authOrNull)
            Result.failure(e)
        }
    }

    fun observeSoilTests(user: FirebaseUser): Flow<List<SoilTestRecord>> {
        val db = dbOrNull ?: return flowOf(emptyList())
        return callbackFlow {
            val query: Query = if (isVerifiedSuperAdmin(user)) {
                db.collection("soil_tests").orderBy("createdAt", Query.Direction.DESCENDING)
            } else {
                db.collection("soil_tests").whereArrayContains("memberUids", user.uid)
            }
            val reg = runCatching {
                query.addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.LIST, "soil_tests", authOrNull)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { doc ->
                        doc.toObject(FsSoilTest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.toDomain()
                    }.orEmpty().sortedByDescending { it.createdAtMillis }
                    trySend(list)
                }
            }.getOrNull()
            if (reg == null) trySend(emptyList())
            awaitClose { runCatching { reg?.remove() } }
        }
    }

    suspend fun createSoilTest(test: SoilTestRecord, uid: String): Result<Unit> {
        val db = dbOrNull ?: return Result.failure(IllegalStateException("Firebase unavailable"))
        val safeId = sanitizeDocId(test.id)
        return try {
            db.collection("soil_tests").document(safeId)
                .set(FsSoilTest.toCreateMap(test, uid))
                .await()
            Result.success(Unit)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, "soil_tests/$safeId", authOrNull)
            Result.failure(e)
        }
    }

    fun observeLabTests(user: FirebaseUser): Flow<List<LabTestRecord>> {
        val db = dbOrNull ?: return flowOf(emptyList())
        return callbackFlow {
            val query: Query = if (isVerifiedSuperAdmin(user)) {
                db.collection("lab_tests").orderBy("createdAt", Query.Direction.DESCENDING)
            } else {
                db.collection("lab_tests").whereArrayContains("memberUids", user.uid)
            }
            val reg = runCatching {
                query.addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.LIST, "lab_tests", authOrNull)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { doc ->
                        doc.toObject(FsLabTest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.toDomain()
                    }.orEmpty().sortedByDescending { it.createdAtMillis }
                    trySend(list)
                }
            }.getOrNull()
            if (reg == null) trySend(emptyList())
            awaitClose { runCatching { reg?.remove() } }
        }
    }

    suspend fun createLabTest(test: LabTestRecord, uid: String): Result<Unit> {
        val db = dbOrNull ?: return Result.failure(IllegalStateException("Firebase unavailable"))
        val safeId = sanitizeDocId(test.id)
        return try {
            db.collection("lab_tests").document(safeId)
                .set(FsLabTest.toCreateMap(test, uid))
                .await()
            Result.success(Unit)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, "lab_tests/$safeId", authOrNull)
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
        val db = dbOrNull ?: return Result.failure(IllegalStateException("Firebase unavailable"))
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
            handleFirestoreError(e, OperationType.CREATE, "audit_logs/$safeId", authOrNull)
            Result.failure(e)
        }
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.ifBlank { "doc_${System.currentTimeMillis()}" }.take(128)
    }

    companion object {
        private fun resolveAuth(context: Context): FirebaseAuth? = runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) FirebaseApp.initializeApp(context)
            if (FirebaseApp.getApps(context).isNotEmpty()) FirebaseAuth.getInstance() else null
        }.getOrNull()

        private fun resolveFirestore(context: Context): FirebaseFirestore? = runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) FirebaseApp.initializeApp(context)
            if (FirebaseApp.getApps(context).isEmpty()) return@runCatching null
            val dbId = runCatching { context.getString(R.string.firestore_database_id) }.getOrNull()
            if (!dbId.isNullOrBlank()) FirebaseFirestore.getInstance(dbId)
            else FirebaseFirestore.getInstance()
        }.getOrNull()

        fun unwrapFirestoreError(cause: Throwable?): Throwable? {
            var current = cause
            while (current != null && current !is FirebaseFirestoreException) {
                current = current.cause
            }
            return current ?: cause
        }
    }
}
