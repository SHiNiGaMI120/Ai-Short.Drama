package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.Niche
import com.example.model.PilotStarterData
import com.example.model.VideoProject
import com.example.model.VideoScene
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

class StudioRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeNiches(userId: String): Flow<List<Niche>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch." }
        val path = "users/$uid/niches"
        emitAll(
            db.collection("users").document(uid).collection("niches")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Niche::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.slotIndex }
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

    fun observeVideos(userId: String): Flow<List<VideoProject>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch." }
        val path = "users/$uid/videos"
        emitAll(
            db.collection("users").document(uid).collection("videos")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VideoProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<VideoProject> { it.status == "SAMPLE" }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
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

    suspend fun seedPilotStarterIfEmpty(userId: String): Result<Unit> {
        val nichesPath = "users/$userId/niches"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user seed." }

            val existingNiches = db.collection("users").document(uid)
                .collection("niches")
                .limit(1)
                .get()
                .await()

            if (existingNiches.isEmpty) {
                val batch = db.batch()
                PilotStarterData.defaultNiches(uid).forEach { (docId, niche) ->
                    val ref = db.collection("users").document(uid)
                        .collection("niches").document(docId)
                    batch.set(ref, niche.toCreateMap(uid))
                }
                val (sampleId, sampleVideo) = PilotStarterData.finishedSampleVideo(uid)
                val sampleRef = db.collection("users").document(uid)
                    .collection("videos").document(sampleId)
                batch.set(sampleRef, sampleVideo.toCreateMap(uid))
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, nichesPath)
            Result.failure(e)
        }
    }

    suspend fun updateNiche(
        nicheId: String,
        name: String,
        premise: String,
        toneStyle: String,
        targetAudience: String,
        languageCode: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/niches/$nicheId"
        return try {
            val uid = requireUserId()
            require(nicheId.isNotBlank()) { "Niche ID is required." }
            val safeName = name.trim().take(80)
            val safePremise = premise.trim().take(400)
            require(safeName.isNotEmpty()) { "Niche name cannot be empty." }
            require(safePremise.isNotEmpty()) { "Niche premise cannot be empty." }

            val ref = db.collection("users").document(uid).collection("niches").document(nicheId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "name" to safeName,
                    "premise" to safePremise,
                    "toneStyle" to toneStyle.trim().take(120).ifBlank { "Fast-paced emotional drama" },
                    "targetAudience" to targetAudience.trim().take(120).ifBlank { "Short-form viewers" },
                    "languageCode" to if (languageCode == "ar") "ar" else "en",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveVideoProject(project: VideoProject): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/videos"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("videos").document()
            docPath = ref.path
            ref.set(project.toCreateMap(uid)).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateVideoSchedule(
        videoId: String,
        status: String,
        scheduledSlot: String,
        bestPostTime: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/videos/$videoId"
        return try {
            val uid = requireUserId()
            require(videoId.isNotBlank()) { "Video ID is required." }
            val safeStatus = if (status in VideoProject.ALLOWED_STATUSES) status else "READY"
            val ref = db.collection("users").document(uid).collection("videos").document(videoId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "status" to safeStatus,
                    "scheduledSlot" to scheduledSlot.trim().take(120),
                    "bestPostTime" to bestPostTime.trim().take(120).ifBlank { "19:00 - 21:00 Local" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateVideoHookAndCaption(
        videoId: String,
        primaryHook: String,
        caption: String,
        scenes: List<VideoScene>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/videos/$videoId"
        return try {
            val uid = requireUserId()
            require(videoId.isNotBlank()) { "Video ID is required." }
            val ref = db.collection("users").document(uid).collection("videos").document(videoId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "primaryHook" to primaryHook.trim().take(260).ifBlank { "Wait for the twist!" },
                    "caption" to caption.trim().take(800).ifBlank { "Watch until the end." },
                    "scenes" to scenes.take(12).map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteVideoProject(videoId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/videos/$videoId"
        return try {
            val uid = requireUserId()
            require(videoId.isNotBlank()) { "Video ID is required." }
            val ref = db.collection("users").document(uid).collection("videos").document(videoId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
