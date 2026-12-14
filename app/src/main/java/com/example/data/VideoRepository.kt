package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToLong

class VideoRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access ClipGenius AI.")
    }

    fun observeProjects(): Flow<List<VideoProject>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/projects"
        emitAll(
            db.collection("users").document(uid).collection("projects")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VideoProject::class.java,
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

    fun observeClips(projectId: String): Flow<List<GeneratedClip>> = flow {
        val uid = requireUserId()
        require(projectId.isNotBlank()) { "Project ID cannot be blank" }
        val path = "users/$uid/projects/$projectId/clips"
        emitAll(
            db.collection("users").document(uid)
                .collection("projects").document(projectId)
                .collection("clips")
                .orderBy("clipIndex", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GeneratedClip::class.java,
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

    suspend fun saveProjectWithClips(
        draft: VideoProjectDraft,
        clips: List<GeneratedClipDraft>
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects"
        return try {
            val uid = requireUserId()
            val projectRef = db.collection("users").document(uid).collection("projects").document()
            val projectId = projectRef.id
            docPath = projectRef.path

            val safeClips = clips.take(15)
            val safeDuration = draft.durationSec.coerceIn(1L, 36000L)
            val avgScore = if (safeClips.isEmpty()) 0L else {
                safeClips.map { it.qualityScore.coerceIn(0, 100) }.average().roundToLong().coerceIn(0L, 100L)
            }

            val projectPayload = mapOf(
                "userId" to uid,
                "title" to draft.title.trim().ifBlank { "Untitled Video Project" }.take(160),
                "sourceType" to draft.sourceType.name,
                "sourceUrl" to draft.sourceUrl.trim().take(500),
                "thumbnailUrl" to draft.thumbnailUrl.trim().take(500),
                "durationSec" to safeDuration,
                "status" to ProjectStatus.COMPLETED.name,
                "clipCount" to safeClips.size.toLong().coerceIn(0L, 15L),
                "avgQualityScore" to avgScore,
                "captionLanguage" to draft.captionLanguage.name,
                "summary" to draft.summary.trim().take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(projectRef, projectPayload)

            safeClips.forEachIndexed { idx, clip ->
                val clipNum = (idx + 1).coerceIn(1, 15)
                val clipDocId = "clip_%02d".format(clipNum)
                val clipRef = projectRef.collection("clips").document(clipDocId)

                val startSec = clip.startSec.coerceIn(0L, (safeDuration - 1L).coerceAtLeast(0L))
                val endSec = clip.endSec.coerceIn(startSec + 1L, safeDuration.coerceAtLeast(startSec + 1L))

                val clipPayload = mapOf(
                    "userId" to uid,
                    "projectId" to projectId,
                    "clipIndex" to clipNum.toLong(),
                    "title" to clip.title.trim().ifBlank { "Highlight Clip #$clipNum" }.take(120),
                    "hook" to clip.hook.trim().take(220),
                    "summary" to clip.summary.trim().take(500),
                    "category" to clip.category.name,
                    "startSec" to startSec,
                    "endSec" to endSec,
                    "qualityScore" to clip.qualityScore.toLong().coerceIn(0L, 100L),
                    "hookScore" to clip.hookScore.toLong().coerceIn(0L, 100L),
                    "clarityScore" to clip.clarityScore.toLong().coerceIn(0L, 100L),
                    "pacingScore" to clip.pacingScore.toLong().coerceIn(0L, 100L),
                    "captionEn" to clip.captionEn.trim().take(1500),
                    "captionHi" to clip.captionHi.trim().take(1500),
                    "captionStyle" to clip.captionStyle.name,
                    "exported" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(clipRef, clipPayload)
            }

            batch.commit().await()
            Result.success(projectId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProjectCaptionLanguage(
        projectId: String,
        language: CaptionLanguage
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID must not be blank" }
            val ref = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "captionLanguage" to language.name,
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

    suspend fun attachLocalVideoToProject(
        projectId: String,
        localUriString: String,
        durationSec: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID must not be blank" }
            val ref = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "sourceUrl" to localUriString.trim().take(500),
                    "durationSec" to durationSec.coerceIn(1L, 36000L),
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

    suspend fun updateClip(
        projectId: String,
        clipId: String,
        title: String,
        hook: String,
        startSec: Long,
        endSec: Long,
        captionEn: String,
        captionHi: String,
        captionStyle: CaptionStyle
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/clips/$clipId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank() && clipId.isNotBlank()) { "IDs must not be blank" }
            val safeStart = startSec.coerceIn(0L, 35999L)
            val safeEnd = endSec.coerceIn(safeStart + 1L, 36000L)
            val ref = db.collection("users").document(uid)
                .collection("projects").document(projectId)
                .collection("clips").document(clipId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "title" to title.trim().ifBlank { "Highlight Clip" }.take(120),
                    "hook" to hook.trim().take(220),
                    "startSec" to safeStart,
                    "endSec" to safeEnd,
                    "captionEn" to captionEn.trim().take(1500),
                    "captionHi" to captionHi.trim().take(1500),
                    "captionStyle" to captionStyle.name,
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

    suspend fun markClipExported(projectId: String, clipId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId/clips/$clipId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank() && clipId.isNotBlank()) { "IDs must not be blank" }
            val ref = db.collection("users").document(uid)
                .collection("projects").document(projectId)
                .collection("clips").document(clipId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "exported" to true,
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

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID must not be blank" }
            val projectRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = projectRef.path
            val clipsSnap = projectRef.collection("clips").get().await()
            val batch = db.batch()
            clipsSnap.documents.forEach { doc -> batch.delete(doc.reference) }
            batch.delete(projectRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
