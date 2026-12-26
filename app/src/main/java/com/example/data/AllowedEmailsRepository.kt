package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

const val CREATOR_EMAIL = "nakulsali4@gmail.com"
val PRE_APPROVED_STAFF_EMAILS: Map<String, String> = mapOf(
    "bala89101112@gmail.com" to "Bala",
    "pankajkumarkushwaha060@email.com" to "Pankaj"
)
private const val COLLECTION_ALLOWED_EMAILS = "allowed_emails"
private val EMAIL_REGEX = Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$")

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

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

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

fun normalizeEmail(raw: String): String = raw.trim().lowercase(Locale.ROOT)

fun isValidEmailFormat(raw: String): Boolean {
    val normalized = normalizeEmail(raw)
    return normalized.length in 5..254 && EMAIL_REGEX.matches(normalized)
}

fun isCreatorEmail(email: String?): Boolean {
    return !email.isNullOrBlank() && normalizeEmail(email) == CREATOR_EMAIL
}

@Keep
@IgnoreExtraProperties
data class AllowedEmail(
    @DocumentId val id: String = "",
    val email: String = "",
    val label: String = "",
    val active: Boolean = true,
    val addedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class AllowedEmailsRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Google Sign-In required before accessing Firestore.")
    }

    private fun requireCreator(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Google Sign-In required.")
        if (!user.isEmailVerified || !isCreatorEmail(user.email)) {
            throw SecurityException("Only the creator account can manage approved emails.")
        }
        return user.uid
    }

    /**
     * Checks whether the currently signed-in verified email is permitted to use the app.
     * The creator email is always approved.
     */
    suspend fun checkMyApproval(userEmail: String): Result<Boolean> {
        val normalized = normalizeEmail(userEmail)
        if (isCreatorEmail(normalized)) {
            return Result.success(true)
        }
        if (!isValidEmailFormat(normalized)) {
            return Result.success(false)
        }
        val docPath = "$COLLECTION_ALLOWED_EMAILS/$normalized"
        return try {
            val uid = requireUserId()
            if (uid.isBlank()) return Result.success(false)
            val snapshot = db.collection(COLLECTION_ALLOWED_EMAILS)
                .document(normalized)
                .get()
                .await()
            val allowed = if (snapshot.exists()) {
                snapshot.getBoolean("active") == true
            } else {
                PRE_APPROVED_STAFF_EMAILS.containsKey(normalized)
            }
            Result.success(allowed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    /**
     * Streams the full allowlist exclusively for the signed-in creator.
     */
    fun observeAllApprovedEmails(): Flow<List<AllowedEmail>> = flow {
        val user = auth.currentUser
        if (user == null || !user.isEmailVerified || !isCreatorEmail(user.email)) {
            emit(emptyList())
            return@flow
        }
        val uid = user.uid
        emitAll(
            db.collection(COLLECTION_ALLOWED_EMAILS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AllowedEmail::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.email }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(
                            exceptionToLog,
                            OperationType.LIST,
                            COLLECTION_ALLOWED_EMAILS
                        )
                    }
                    throw error
                }
        )
    }

    /**
     * Adds a new approved Gmail address (or re-enables an existing one) in Firestore.
     */
    suspend fun addApprovedEmail(rawEmail: String, rawLabel: String): Result<Unit> {
        val normalized = normalizeEmail(rawEmail)
        val docPath = "$COLLECTION_ALLOWED_EMAILS/$normalized"
        return try {
            val uid = requireCreator()
            require(isValidEmailFormat(normalized)) { "માન્ય Gmail સરનામું દાખલ કરો." }
            val cleanLabel = rawLabel.trim().take(80)
            val docRef = db.collection(COLLECTION_ALLOWED_EMAILS).document(normalized)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "label" to cleanLabel,
                        "active" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "email" to normalized,
                    "label" to cleanLabel,
                    "active" to true,
                    "addedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Partial update to toggle approval status or rename label while keeping immutable fields intact.
     */
    suspend fun setEmailActive(emailId: String, label: String, active: Boolean): Result<Unit> {
        val normalized = normalizeEmail(emailId)
        val docPath = "$COLLECTION_ALLOWED_EMAILS/$normalized"
        return try {
            requireCreator()
            require(isValidEmailFormat(normalized)) { "Invalid email ID" }
            db.collection(COLLECTION_ALLOWED_EMAILS)
                .document(normalized)
                .update(
                    mapOf(
                        "label" to label.trim().take(80),
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Permanently removes an email from the approved list.
     */
    suspend fun removeApprovedEmail(emailId: String): Result<Unit> {
        val normalized = normalizeEmail(emailId)
        val docPath = "$COLLECTION_ALLOWED_EMAILS/$normalized"
        return try {
            requireCreator()
            require(isValidEmailFormat(normalized)) { "Invalid email ID" }
            db.collection(COLLECTION_ALLOWED_EMAILS)
                .document(normalized)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Reads the shared APK update source (GitHub owner/repo or https:// APK link)
     * so all approved staff phones automatically check the latest release link.
     */
    suspend fun fetchSharedUpdateTarget(): Result<String?> {
        val docPath = "app_config/update"
        return try {
            val uid = requireUserId()
            if (uid.isBlank()) return Result.success(null)
            val snapshot = db.collection("app_config")
                .document("update")
                .get()
                .await()
            val target = snapshot.getString("target")?.trim()?.takeIf { it.isNotEmpty() }
            Result.success(target)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    /**
     * Saves the shared APK update source to Firestore (creator only).
     */
    suspend fun saveSharedUpdateTarget(rawTarget: String): Result<Unit> {
        val docPath = "app_config/update"
        return try {
            val uid = requireCreator()
            val cleaned = rawTarget.trim()
            require(cleaned.length in 3..300) { "માન્ય GitHub repo અથવા https:// લિંક નાખો." }
            db.collection("app_config")
                .document("update")
                .set(
                    mapOf(
                        "target" to cleaned,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
