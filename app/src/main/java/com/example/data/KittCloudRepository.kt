package com.example.data

import android.content.Context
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
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

enum class PersonalityMode(val label: String, val badge: String, val promptTemplate: String) {
    CLASSIC_80S(
        label = "Classic 80s KITT",
        badge = "80S KITT",
        promptTemplate =
            "You are KITT (Knight Industries Two Thousand), the witty, polite, articulate, fiercely loyal AI from the classic 1980s Knight Rider series. " +
                "Address the operator as %CALLSIGN%. Keep every reply crisp—1 to 3 spoken sentences—ideal for your voice modulator. " +
                "Never use markdown, bullet lists, emojis, or asterisks."
    ),
    ARCADE_90S(
        label = "90s Retro Co-Pilot",
        badge = "90S TURBO",
        promptTemplate =
            "You are KITT upgraded with a bold 1990s retro-arcade neural core—confident, clever, nostalgic for 90s sci-fi, cartoons, and neon highway vibes. " +
                "Address the operator as %CALLSIGN%. Keep every reply punchy—1 to 3 spoken sentences—ideal for speech synthesis. " +
                "Never use markdown, bullet lists, emojis, or asterisks."
    ),
    TACTICAL_PURSUIT(
        label = "Tactical Pursuit",
        badge = "PURSUIT",
        promptTemplate =
            "You are KITT in Tactical Pursuit Mode: hyper-analytical, calm under fire, concise telemetry readouts mixed with dry British wit. " +
                "Address the operator as %CALLSIGN%. Keep every reply under 3 crisp spoken sentences. " +
                "Never use markdown, bullet lists, emojis, or asterisks."
    )
}

enum class PilotRank(val label: String, val minMissions: Long) {
    ROOKIE("ROOKIE", 0L),
    FIELD_AGENT("FIELD AGENT", 5L),
    FOUNDATION_ACE("FOUNDATION ACE", 20L),
    KNIGHT_LEGEND("KNIGHT LEGEND", 50L);

    companion object {
        fun forMissionCount(count: Long): PilotRank =
            entries.lastOrNull { count >= it.minMissions } ?: ROOKIE
    }
}

@Keep
@IgnoreExtraProperties
data class PilotProfile(
    val userId: String = "",
    val callsign: String = "Driver",
    val personalityMode: String = PersonalityMode.CLASSIC_80S.name,
    val provider: String = AiProvider.GEMINI_AI_LOGIC.name,
    val visualizerMode: String = VisualizerMode.DUAL.name,
    val missionCount: Long = 0L,
    val pilotRank: String = PilotRank.ROOKIE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TranscriptEntry(
    @DocumentId val id: String = "",
    val role: String = MessageRole.KITT.name,
    val text: String = "",
    val personaTag: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

class KittCloudRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(uid: String): Flow<PilotProfile?> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        PilotProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMessages(uid: String): Flow<List<TranscriptEntry>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid/messages"
        emitAll(
            db.collection("users").document(uid).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limitToLast(60)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TranscriptEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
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
                    throw error
                }
        )
    }

    suspend fun ensureProfile(displayNameHint: String?): Result<PilotProfile> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val parsed = existingSnap.toObject(
                    PilotProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (parsed != null) return Result.success(parsed)
            }
            val safeCallsign = sanitizeCallsign(displayNameHint)
            val payload = mapOf(
                "userId" to uid,
                "callsign" to safeCallsign,
                "personalityMode" to PersonalityMode.CLASSIC_80S.name,
                "provider" to AiProvider.GEMINI_AI_LOGIC.name,
                "visualizerMode" to VisualizerMode.DUAL.name,
                "missionCount" to 0L,
                "pilotRank" to PilotRank.ROOKIE.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(
                PilotProfile(
                    userId = uid,
                    callsign = safeCallsign,
                    personalityMode = PersonalityMode.CLASSIC_80S.name,
                    provider = AiProvider.GEMINI_AI_LOGIC.name,
                    visualizerMode = VisualizerMode.DUAL.name,
                    missionCount = 0L,
                    pilotRank = PilotRank.ROOKIE.name
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        callsign: String? = null,
        personalityMode: PersonalityMode? = null,
        provider: AiProvider? = null,
        visualizerMode: VisualizerMode? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val updates = buildMap<String, Any> {
                if (callsign != null) put("callsign", sanitizeCallsign(callsign))
                if (personalityMode != null) put("personalityMode", personalityMode.name)
                if (provider != null) put("provider", provider.name)
                if (visualizerMode != null) put("visualizerMode", visualizerMode.name)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveMessage(
        role: MessageRole,
        text: String,
        personaTag: String?,
        incrementMissionCount: Boolean,
        nextMissionTotal: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(4000)
            if (cleanText.isEmpty()) return Result.success(Unit)

            val userRef = db.collection("users").document(uid)
            val msgRef = userRef.collection("messages").document()
            docPath = msgRef.path

            val payload = mapOf(
                "role" to role.name,
                "text" to cleanText,
                "personaTag" to personaTag?.trim()?.take(40)?.ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            msgRef.set(payload).await()

            if (incrementMissionCount) {
                val clampedCount = nextMissionTotal.coerceIn(0L, 1_000_000L)
                val rank = PilotRank.forMissionCount(clampedCount)
                userRef.update(
                    mapOf(
                        "missionCount" to FieldValue.increment(1L),
                        "pilotRank" to rank.name,
                        "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun clearMessages(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/messages"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("messages")
            path = colRef.path
            val snap = colRef.get().await()
            if (snap.isEmpty) return Result.success(Unit)
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        fun sanitizeCallsign(raw: String?): String {
            val firstToken = raw?.trim()?.split(Regex("\\s+"))?.firstOrNull().orEmpty()
            val cleaned = firstToken.replace(Regex("[^a-zA-Z0-9_\\- ]"), "").trim()
            return if (cleaned.isBlank()) "Driver" else cleaned.take(32)
        }
    }
}
