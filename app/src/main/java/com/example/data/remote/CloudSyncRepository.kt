package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.core.Constants
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireSuperAdminUid(): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")
        if (uid != Constants.SUPER_ADMIN_UID) {
            throw SecurityException("Cloud sync is unavailable for this account.")
        }
        return uid
    }

    fun observeCloudBackups(): Flow<List<CloudBackupDoc>> = flow {
        val uid = requireSuperAdminUid()
        val path = "shops/$uid/backups"
        emitAll(
            db.collection("shops").document(uid).collection("backups")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudBackupDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw (firestoreError ?: error)
                }
        )
    }

    suspend fun syncShopProfile(
        ownerEmail: String?,
        ownerPhone: String?,
        language: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val docPath = "shops/$uid/profile/main"
        return try {
            val verifiedUid = requireSuperAdminUid()
            val docRef = db.collection("shops").document(verifiedUid)
                .collection("profile").document("main")
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "ownerUid" to verifiedUid,
                    "shopName" to Constants.OFFICIAL_APP_NAME,
                    "ownerEmail" to ownerEmail?.take(120),
                    "ownerPhone" to ownerPhone?.take(32),
                    "language" to if (language == "en") "en" else "bn",
                    "currency" to Constants.CURRENCY_SYMBOL,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updatePayload = mapOf(
                    "shopName" to Constants.OFFICIAL_APP_NAME,
                    "ownerEmail" to ownerEmail?.take(120),
                    "ownerPhone" to ownerPhone?.take(32),
                    "language" to if (language == "en") "en" else "bn",
                    "currency" to Constants.CURRENCY_SYMBOL,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun uploadCloudBackup(
        backupId: String,
        fileName: String,
        recordCount: Int,
        checksum: String,
        summary: Map<String, Any>,
        snapshot: Map<String, Any>,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val safeId = backupId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        val docPath = "shops/$uid/backups/$safeId"
        return try {
            val verifiedUid = requireSuperAdminUid()
            require(safeId.isNotBlank()) { "Invalid backup ID" }
            val docRef = db.collection("shops").document(verifiedUid)
                .collection("backups").document(safeId)
            val payload = mapOf(
                "ownerUid" to verifiedUid,
                "fileName" to fileName.take(120),
                "recordCount" to recordCount.toLong(),
                "checksum" to checksum.take(128),
                "summary" to summary,
                "snapshot" to snapshot,
                "appVersion" to "1.0",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudBackup(backupId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val docPath = "shops/$uid/backups/$backupId"
        return try {
            val verifiedUid = requireSuperAdminUid()
            db.collection("shops").document(verifiedUid)
                .collection("backups").document(backupId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
