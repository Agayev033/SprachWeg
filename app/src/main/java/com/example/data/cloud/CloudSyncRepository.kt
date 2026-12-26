package com.example.data.cloud

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class CloudSyncProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val cefrLevel: String = "A1",
    val uiLanguage: String = "en",
    val supportLanguage: String = "en",
    val dailyGoalMinutes: Long = 20L,
    val streakDays: Long = 0L,
    val completedLessonsCount: Long = 0L,
    val reviewedCardsCount: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudBackupSnapshot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val schemaVersion: Long = 1L,
    val backupJson: String = "",
    val summary: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

class CloudSyncRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before using Cloud Sync.")

    suspend fun pushSyncProfile(
        displayName: String,
        cefrLevel: String,
        uiLanguage: String,
        supportLanguage: String,
        dailyGoalMinutes: Int,
        streakDays: Int,
        completedLessonsCount: Int,
        reviewedCardsCount: Int,
    ): Result<Unit> {
        var docPath = "users/unauthenticated/sync_profile/current"
        return try {
            val uid = requireUserId()
            require(cefrLevel in listOf("A0", "A1", "A2", "B1", "B2", "C1", "C2")) {
                "Unsupported CEFR level: $cefrLevel"
            }
            val safeGoal = dailyGoalMinutes.coerceIn(5, 240)
            val safeName = displayName.take(80)
            val docRef = db.collection("users").document(uid)
                .collection("sync_profile").document("current")
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mapOf<String, Any?>(
                    "displayName" to safeName,
                    "cefrLevel" to cefrLevel,
                    "uiLanguage" to uiLanguage.take(8),
                    "supportLanguage" to supportLanguage.take(8),
                    "dailyGoalMinutes" to safeGoal.toLong(),
                    "streakDays" to streakDays.coerceIn(0, 10000).toLong(),
                    "completedLessonsCount" to completedLessonsCount.coerceIn(0, 10000).toLong(),
                    "reviewedCardsCount" to reviewedCardsCount.coerceIn(0, 1000000).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.update(updates).await()
            } else {
                val createPayload = mapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "cefrLevel" to cefrLevel,
                    "uiLanguage" to uiLanguage.take(8),
                    "supportLanguage" to supportLanguage.take(8),
                    "dailyGoalMinutes" to safeGoal.toLong(),
                    "streakDays" to streakDays.coerceIn(0, 10000).toLong(),
                    "completedLessonsCount" to completedLessonsCount.coerceIn(0, 10000).toLong(),
                    "reviewedCardsCount" to reviewedCardsCount.coerceIn(0, 1000000).toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun uploadBackup(backupJson: String, summary: String): Result<Unit> {
        var docPath = "users/unauthenticated/backups/latest"
        return try {
            val uid = requireUserId()
            require(backupJson.length in 2..800000) {
                "Backup payload exceeds the 800 KB cloud limit. Export locally instead."
            }
            val safeSummary = summary.ifBlank { "SprachWeg cloud backup" }.take(200)
            val docRef = db.collection("users").document(uid)
                .collection("backups").document("latest")
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "schemaVersion" to 1L,
                        "backupJson" to backupJson,
                        "summary" to safeSummary,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "schemaVersion" to 1L,
                        "backupJson" to backupJson,
                        "summary" to safeSummary,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchLatestBackup(): Result<CloudBackupSnapshot?> {
        var docPath = "users/unauthenticated/backups/latest"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("backups").document("latest")
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                val model = snap.toObject(
                    CloudBackupSnapshot::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                Result.success(model)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchSyncProfile(): Result<CloudSyncProfile?> {
        var docPath = "users/unauthenticated/sync_profile/current"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("sync_profile").document("current")
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                val model = snap.toObject(
                    CloudSyncProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                Result.success(model)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }
}
