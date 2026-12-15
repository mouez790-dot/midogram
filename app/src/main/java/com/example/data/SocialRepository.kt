package com.example.data

import android.content.Context
import com.example.R
import com.example.data.model.CommunityRoom
import com.example.data.model.DirectChat
import com.example.data.model.DirectMessage
import com.example.data.model.Follow
import com.example.data.model.GroupChat
import com.example.data.model.GroupMessage
import com.example.data.model.LikedPost
import com.example.data.model.LikedStory
import com.example.data.model.LiveComment
import com.example.data.model.LiveStream
import com.example.data.model.LoginEvent
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.model.RoomMessage
import com.example.data.model.SavedPost
import com.example.data.model.Story
import com.example.data.model.UserBlock
import com.example.data.model.UserNote
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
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

class SocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً")
        }
        return uid
    }

    private fun <T> Flow<T>.handleStreamErrors(uid: String, path: String): Flow<T> = catch { error ->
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

    suspend fun ensureUserProfile(user: FirebaseUser): Result<UserProfile> {
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val existing = snapshot.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                if (existing != null) {
                    docRef.update(
                        mapOf(
                            "online" to true,
                            "lastActiveAt" to FieldValue.serverTimestamp(),
                            "lastLoginAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    recordLoginEvent(existing)
                    return Result.success(existing.copy(online = true))
                }
            }
            val rawName = user.displayName?.trim().takeIf { !it.isNullOrBlank() } ?: "مستخدم midogram"
            val displayName = rawName.take(50)
            val baseHandle = rawName
                .lowercase()
                .replace(Regex("[^a-z0-9_]"), "")
                .take(18)
                .ifBlank { "midogram" }
            val suffix = user.uid.take(4).lowercase()
            val username = "${baseHandle}_${suffix}".take(30)
            val photoUrl = user.photoUrl?.toString()?.take(1000)

            val payload = mapOf(
                "userId" to user.uid,
                "username" to username,
                "displayName" to displayName,
                "bio" to "مرحباً بكم في حسابي على midogram",
                "photoUrl" to photoUrl,
                "discoverable" to true,
                "verified" to false,
                "banned" to false,
                "online" to true,
                "preventChatScreenshots" to false,
                "lastActiveAt" to FieldValue.serverTimestamp(),
                "lastLoginAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            val created = docRef.get().await()
                .toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(
                    id = user.uid,
                    userId = user.uid,
                    username = username,
                    displayName = displayName,
                    bio = "مرحباً بكم في حسابي على midogram",
                    photoUrl = photoUrl,
                    discoverable = true,
                    online = true
                )
            recordLoginEvent(created)
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun recordLoginEvent(profile: UserProfile) {
        try {
            val payload = mapOf(
                "userId" to profile.userId,
                "username" to profile.username.take(30).ifBlank { "user" },
                "displayName" to profile.displayName.take(50).ifBlank { "مستخدم" },
                "photoUrl" to profile.photoUrl?.take(120_000),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            db.collection("loginEvents").document().set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-blocking audit log
        }
    }

    suspend fun updatePresence(online: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "online" to online,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        photoUrl: String? = null,
        updatePhoto: Boolean = false,
        discoverable: Boolean? = null,
        preventChatScreenshots: Boolean? = null,
        targetUserId: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val resolvedTargetId = targetUserId?.takeIf { it.isNotBlank() } ?: uid
        val path = "users/${resolvedTargetId ?: "unauthenticated"}"
        return try {
            requireUserId()
            val updateId = resolvedTargetId ?: requireUserId()
            val cleanName = displayName.trim().take(50)
            val cleanHandle = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30)
            val cleanBio = bio.trim().take(200)
            require(cleanName.isNotEmpty()) { "الاسم مطلوب" }
            require(cleanHandle.length >= 2) { "اسم المستخدم يجب أن لا يقل عن حرفين باللغة الإنجليزية" }

            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "username" to cleanHandle,
                "bio" to cleanBio,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (updatePhoto) {
                val cleanPhoto = photoUrl?.takeIf { it.isNotBlank() && it.length <= 120_000 }
                if (cleanPhoto != null) {
                    updates["photoUrl"] = cleanPhoto
                } else {
                    updates["photoUrl"] = FieldValue.delete()
                }
            }
            if (discoverable != null) {
                updates["discoverable"] = discoverable
            }
            if (preventChatScreenshots != null) {
                updates["preventChatScreenshots"] = preventChatScreenshots
            }

            db.collection("users").document(updateId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeOwnProfile(uid: String): Flow<UserProfile?> = flow {
        val activeUid = requireUserId()
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamErrors(activeUid, "users/$uid")
        )
    }

    fun observeUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName }
                }
                .handleStreamErrors(uid, "users")
        )
    }

    fun observeVerifiedUserIds(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .whereEqualTo("verified", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.getString("userId")?.takeIf { it.isNotBlank() } ?: doc.id
                    }.toSet()
                }
                .handleStreamErrors(uid, "users")
        )
    }

    fun observeVerifiedBadgeColors(): Flow<Map<String, String>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .whereEqualTo("verified", true)
                .snapshots()
                .map { snapshot ->
                    buildMap {
                        snapshot.documents.forEach { doc ->
                            val userId = doc.getString("userId")?.takeIf { it.isNotBlank() } ?: doc.id
                            val colorKey = doc.getString("verifiedColor")?.takeIf { it.isNotBlank() } ?: "BLUE"
                            put(userId, colorKey)
                        }
                    }
                }
                .handleStreamErrors(uid, "users")
        )
    }

    // Developer Controls
    fun observeIsDeveloper(): Flow<Boolean> = flow {
        val uid = requireUserId()
        val path = "developers/$uid"
        emitAll(
            db.collection("developers").document(uid)
                .snapshots()
                .map { it.exists() }
                .handleStreamErrors(uid, path)
        )
    }

    suspend fun unlockDeveloperMode(passcode: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "developers/${uid ?: "unauth"}"
        return try {
            val activeUid = requireUserId()
            val cleanCode = passcode.trim()
            require(cleanCode.isNotEmpty()) { "أدخل كلمة مرور المطور" }
            db.collection("developers").document(activeUid).set(
                mapOf(
                    "userId" to activeUid,
                    "passcode" to cleanCode,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            ensureManagedOfficialAccounts()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureManagedOfficialAccounts(): Result<Unit> {
        return try {
            requireUserId()
            OFFICIAL_ACCOUNTS_TEMPLATES.forEach { template ->
                val docRef = db.collection("users").document(template.userId)
                val snapshot = docRef.get().await()
                if (!snapshot.exists()) {
                    val payload = mapOf(
                        "userId" to template.userId,
                        "username" to template.username,
                        "displayName" to template.displayName,
                        "bio" to template.bio,
                        "discoverable" to true,
                        "verified" to true,
                        "verifiedColor" to template.verifiedColor,
                        "banned" to false,
                        "online" to true,
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(payload).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users")
            Result.failure(e)
        }
    }

    fun observeAllUsersForDeveloper(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastActiveAt ?: it.lastLoginAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, "users")
        )
    }

    fun observeLoginEvents(): Flow<List<LoginEvent>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("loginEvents")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LoginEvent::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, "loginEvents")
        )
    }

    suspend fun setUserVerified(
        targetUserId: String,
        verified: Boolean,
        verifiedColor: String? = null
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            val updates = if (verified) {
                mapOf(
                    "verified" to true,
                    "verifiedColor" to (verifiedColor?.trim()?.take(24)?.ifBlank { "BLUE" } ?: "BLUE"),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "verified" to false,
                    "verifiedColor" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection("users").document(targetUserId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserBanned(targetUserId: String, banned: Boolean): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            val activeUid = requireUserId()
            require(targetUserId != activeUid) { "لا يمكنك حظر حسابك الحالي" }
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "banned" to banned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeFeedPosts(): Flow<List<Post>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("posts")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Post::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, "posts")
        )
    }

    fun observeLikedPostIds(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/likedPosts"
        emitAll(
            db.collection("users").document(uid).collection("likedPosts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LikedPost::class.java, ServerTimestampBehavior.ESTIMATE)
                        .map { it.postId.ifBlank { it.id } }
                        .toSet()
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeStories(): Flow<List<Story>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("stories")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Story::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, "stories")
        )
    }

    fun observeComments(postId: String): Flow<List<PostComment>> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("postId", postId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PostComment::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, path)
        )
    }

    suspend fun createPost(
        author: UserProfile,
        caption: String,
        imageData: String?,
        accentHex: String?,
        videoData: String? = null,
        audioData: String? = null,
        mediaType: String? = null
    ): Result<Unit> {
        var path = "posts"
        return try {
            val uid = requireUserId()
            val cleanCaption = caption.trim().take(500)
            val cleanVideo = videoData?.takeIf { it.isNotBlank() && it.length <= 920_000 }
            val cleanAudio = audioData?.takeIf { it.isNotBlank() && it.length <= 230_000 }
            val maxImg = if (cleanVideo != null) 70_000 else 250_000
            val cleanImage = imageData?.takeIf { it.isNotBlank() && it.length <= maxImg }
            require(cleanCaption.isNotEmpty() || cleanImage != null || cleanVideo != null) {
                "أضف صورة أو فيديو أو نصاً للمنشور"
            }
            val resolvedType = when {
                mediaType != null && mediaType in setOf("PHOTO", "VIDEO_REEL", "PHOTO_AUDIO", "TEXT") -> mediaType
                cleanVideo != null -> "VIDEO_REEL"
                cleanImage != null && cleanAudio != null -> "PHOTO_AUDIO"
                cleanImage != null -> "PHOTO"
                else -> "TEXT"
            }

            val activeAuthorId = author.userId.takeIf { it.isNotBlank() } ?: uid
            val docRef = db.collection("posts").document()
            path = docRef.path
            val payload = mapOf(
                "authorId" to activeAuthorId,
                "authorName" to author.displayName.take(50).ifBlank { "مستخدم" },
                "authorUsername" to author.username.take(30).ifBlank { "user" },
                "authorPhotoUrl" to author.photoUrl?.take(120_000),
                "caption" to cleanCaption,
                "imageData" to cleanImage,
                "videoData" to cleanVideo,
                "audioData" to cleanAudio,
                "mediaType" to resolvedType,
                "accentHex" to accentHex?.take(12),
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(postId: String, currentlyLiked: Boolean): Result<Unit> {
        val path = "posts/$postId"
        return try {
            val uid = requireUserId()
            val postRef = db.collection("posts").document(postId)
            val postLikeRef = postRef.collection("likes").document(uid)
            val userLikeRef = db.collection("users").document(uid).collection("likedPosts").document(postId)

            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(postLikeRef)
                batch.delete(userLikeRef)
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    postLikeRef,
                    mapOf(
                        "userId" to uid,
                        "postId" to postId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    userLikeRef,
                    mapOf(
                        "postId" to postId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(postId: String, author: UserProfile, text: String): Result<Unit> {
        val path = "posts/$postId/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(300)
            require(cleanText.isNotEmpty()) { "التعليق لا يمكن أن يكون فارغاً" }

            val activeAuthorId = author.userId.takeIf { it.isNotBlank() } ?: uid
            val postRef = db.collection("posts").document(postId)
            val commentRef = postRef.collection("comments").document()
            val payload = mapOf(
                "postId" to postId,
                "authorId" to activeAuthorId,
                "authorName" to author.displayName.take(50).ifBlank { "مستخدم" },
                "authorUsername" to author.username.take(30).ifBlank { "user" },
                "authorPhotoUrl" to author.photoUrl?.take(120_000),
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(commentRef, payload)
            batch.update(
                postRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createStory(
        author: UserProfile,
        caption: String,
        imageData: String?,
        accentHex: String
    ): Result<Unit> {
        var path = "stories"
        return try {
            val uid = requireUserId()
            val cleanCaption = caption.trim().take(150)
            val cleanImage = imageData?.takeIf { it.isNotBlank() && it.length <= 250_000 }
            require(cleanCaption.isNotEmpty() || cleanImage != null) { "أضف نصاً أو صورة للقصة" }

            val activeAuthorId = author.userId.takeIf { it.isNotBlank() } ?: uid
            val docRef = db.collection("stories").document()
            path = docRef.path
            val payload = mapOf(
                "authorId" to activeAuthorId,
                "authorName" to author.displayName.take(50).ifBlank { "مستخدم" },
                "authorUsername" to author.username.take(30).ifBlank { "user" },
                "authorPhotoUrl" to author.photoUrl?.take(120_000),
                "caption" to cleanCaption,
                "imageData" to cleanImage,
                "accentHex" to accentHex.take(12).ifBlank { "#FF5A5F" },
                "likesCount" to 0L,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeLikedStoryIds(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/likedStories"
        emitAll(
            db.collection("users").document(uid).collection("likedStories")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LikedStory::class.java, ServerTimestampBehavior.ESTIMATE)
                        .map { it.storyId.ifBlank { it.id } }
                        .toSet()
                }
                .handleStreamErrors(uid, path)
        )
    }

    suspend fun toggleStoryLike(storyId: String, currentlyLiked: Boolean): Result<Unit> {
        val path = "stories/$storyId"
        return try {
            val uid = requireUserId()
            val storyRef = db.collection("stories").document(storyId)
            val storyLikeRef = storyRef.collection("likes").document(uid)
            val userLikeRef = db.collection("users").document(uid).collection("likedStories").document(storyId)

            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(storyLikeRef)
                batch.delete(userLikeRef)
                batch.update(storyRef, mapOf("likesCount" to FieldValue.increment(-1L)))
            } else {
                batch.set(
                    storyLikeRef,
                    mapOf(
                        "userId" to uid,
                        "storyId" to storyId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    userLikeRef,
                    mapOf(
                        "storyId" to storyId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(storyRef, mapOf("likesCount" to FieldValue.increment(1L)))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStory(storyId: String): Result<Unit> {
        val path = "stories/$storyId"
        return try {
            requireUserId()
            db.collection("stories").document(storyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeDirectChats(actingUserId: String? = null): Flow<List<DirectChat>> = flow {
        val uid = actingUserId?.takeIf { it.isNotBlank() } ?: requireUserId()
        emitAll(
            db.collection("chats")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DirectChat::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, "chats")
        )
    }

    fun observeDirectMessages(chatId: String, actingUserId: String? = null): Flow<List<DirectMessage>> = flow {
        val uid = actingUserId?.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "chats/$chatId/messages"
        emitAll(
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DirectMessage::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, path)
        )
    }

    private suspend fun hasBlockBetween(uid1: String, uid2: String): Boolean {
        val forward = db.collection("blocks").document("${uid1}_${uid2}").get().await()
        if (forward.exists()) return true
        val reverse = db.collection("blocks").document("${uid2}_${uid1}").get().await()
        return reverse.exists()
    }

    suspend fun startOrOpenDirectChat(
        currentUser: UserProfile,
        otherUser: UserProfile
    ): Result<String> {
        val authUid = auth.currentUser?.uid
        val candidateUid = currentUser.userId.takeIf { it.isNotBlank() } ?: authUid ?: ""
        val sortedPair = listOf(candidateUid, otherUser.userId).sorted()
        val chatId = "${sortedPair[0]}_${sortedPair[1]}"
        val path = "chats/$chatId"
        return try {
            val signedInUid = requireUserId()
            val activeUid = currentUser.userId.takeIf { it.isNotBlank() } ?: signedInUid
            require(activeUid != otherUser.userId) { "لا يمكنك مراسلة نفسك" }
            if (hasBlockBetween(activeUid, otherUser.userId)) {
                return Result.failure(IllegalStateException("لا يمكنك مراسلة هذا المستخدم بسبب الحظر"))
            }
            val docRef = db.collection("chats").document(chatId)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val participants = listOf(activeUid, otherUser.userId).sorted()
                val names = mapOf(
                    activeUid to currentUser.displayName.take(50),
                    otherUser.userId to otherUser.displayName.take(50)
                )
                val photos = buildMap {
                    currentUser.photoUrl?.let { put(activeUid, it.take(120_000)) }
                    otherUser.photoUrl?.let { put(otherUser.userId, it.take(120_000)) }
                }
                val payload = mapOf(
                    "participantIds" to participants,
                    "participantNames" to names,
                    "participantPhotos" to photos.takeIf { it.isNotEmpty() },
                    "lastMessage" to "",
                    "lastSenderId" to activeUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendDirectMessage(
        chatId: String,
        sender: UserProfile,
        participantIds: List<String>,
        text: String,
        imageData: String? = null,
        audioData: String? = null,
        audioDurationSec: Long? = null,
        sharedPostId: String? = null,
        sharedPostAuthor: String? = null,
        sharedPostCaption: String? = null,
        sharedPostMediaType: String? = null,
        flameOnce: Boolean = false,
        replyToMessageId: String? = null,
        replyToSenderName: String? = null,
        replyToPreview: String? = null
    ): Result<Unit> {
        val path = "chats/$chatId/messages"
        return try {
            val signedInUid = requireUserId()
            val activeSenderId = sender.userId.takeIf { it.isNotBlank() } ?: signedInUid
            val cleanText = text.trim().take(1000)
            val cleanImage = imageData?.takeIf { it.isNotBlank() && it.length <= 250_000 }
            val cleanAudio = audioData?.takeIf { it.isNotBlank() && it.length <= 230_000 }
            val cleanSharedPostId = sharedPostId?.takeIf { it.isNotBlank() && it.length <= 128 }
            val cleanReplyId = replyToMessageId?.takeIf { it.isNotBlank() }?.take(128)
            require(
                cleanText.isNotEmpty() || cleanImage != null || cleanAudio != null || cleanSharedPostId != null
            ) { "أدخل رسالة أو وسائط للإرسال" }
            if (participantIds.size == 2 && hasBlockBetween(participantIds[0], participantIds[1])) {
                return Result.failure(IllegalStateException("لا يمكنك مراسلة هذا المستخدم بسبب الحظر"))
            }

            val chatRef = db.collection("chats").document(chatId)
            val msgRef = chatRef.collection("messages").document()
            val msgPayload = buildMap<String, Any> {
                put("chatId", chatId)
                put("senderId", activeSenderId)
                put("senderName", sender.displayName.take(50).ifBlank { "مستخدم" })
                put("participantIds", participantIds)
                put("text", cleanText)
                cleanImage?.let { put("imageData", it) }
                cleanAudio?.let {
                    put("audioData", it)
                    put("audioDurationSec", (audioDurationSec ?: 1L).coerceIn(0L, 120L))
                }
                cleanSharedPostId?.let { postId ->
                    put("sharedPostId", postId)
                    sharedPostAuthor?.takeIf { it.isNotBlank() }?.let { put("sharedPostAuthor", it.take(60)) }
                    sharedPostCaption?.takeIf { it.isNotBlank() }?.let { put("sharedPostCaption", it.take(300)) }
                    sharedPostMediaType?.takeIf { it.isNotBlank() }?.let { put("sharedPostMediaType", it.take(24)) }
                }
                if (flameOnce && cleanImage != null) {
                    put("flameOnce", true)
                    put("flameViewed", false)
                }
                cleanReplyId?.let { rId ->
                    put("replyToMessageId", rId)
                    replyToSenderName?.takeIf { it.isNotBlank() }?.let { put("replyToSenderName", it.take(60)) }
                    replyToPreview?.takeIf { it.isNotBlank() }?.let { put("replyToPreview", it.take(200)) }
                }
                put("createdAt", FieldValue.serverTimestamp())
            }

            val summary = when {
                flameOnce && cleanImage != null -> "🔥 صورة فلام (مشاهدة مرة واحدة)"
                cleanAudio != null -> "🎤 رسالة صوتية (${(audioDurationSec ?: 1L).coerceAtLeast(1L)}ث)"
                cleanSharedPostId != null -> "🎬 شارك ريلز"
                cleanText.isNotEmpty() -> cleanText.take(500)
                else -> "📷 أرسل صورة"
            }
            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(
                chatRef,
                mapOf(
                    "lastMessage" to summary,
                    "lastSenderId" to activeSenderId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleDirectMessageReaction(
        chatId: String,
        messageId: String,
        actingUserId: String,
        emoji: String?
    ): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            val signedInUid = requireUserId()
            val uid = actingUserId.takeIf { it.isNotBlank() } ?: signedInUid
            val cleanEmoji = emoji?.trim()?.takeIf { it.isNotEmpty() && it.length <= 16 }
            val value: Any = cleanEmoji ?: FieldValue.delete()
            db.collection("chats").document(chatId)
                .collection("messages").document(messageId)
                .update("reactions.$uid", value)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDirectMessage(chatId: String, messageId: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("chats").document(chatId)
                .collection("messages").document(messageId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markDirectMessageFlameViewed(chatId: String, messageId: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("chats").document(chatId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "flameViewed" to true,
                        "imageData" to ""
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // Private Member-Only Groups
    fun observeGroups(actingUserId: String? = null): Flow<List<GroupChat>> = flow {
        val uid = actingUserId?.takeIf { it.isNotBlank() } ?: requireUserId()
        emitAll(
            db.collection("groups")
                .whereArrayContains("memberIds", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(GroupChat::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, "groups")
        )
    }

    fun observeGroupMessages(groupId: String, actingUserId: String? = null): Flow<List<GroupMessage>> = flow {
        val uid = actingUserId?.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "groups/$groupId/messages"
        emitAll(
            db.collection("groups").document(groupId).collection("messages")
                .whereArrayContains("memberIds", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(GroupMessage::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, path)
        )
    }

    suspend fun createGroup(
        creator: UserProfile,
        name: String,
        photoUrl: String?,
        selectedMemberIds: List<String>
    ): Result<String> {
        var path = "groups"
        return try {
            val signedInUid = requireUserId()
            val adminId = creator.userId.takeIf { it.isNotBlank() } ?: signedInUid
            val cleanName = name.trim().take(60)
            require(cleanName.isNotEmpty()) { "اسم المجموعة مطلوب" }
            val members = (listOf(adminId) + selectedMemberIds)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .take(50)

            val docRef = db.collection("groups").document()
            path = docRef.path
            val payload = mapOf(
                "name" to cleanName,
                "photoUrl" to photoUrl?.takeIf { it.isNotBlank() && it.length <= 120_000 },
                "adminId" to adminId,
                "memberIds" to members,
                "lastMessage" to "تم إنشاء المجموعة",
                "lastSenderId" to adminId,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGroupInfo(
        groupId: String,
        name: String,
        photoUrl: String?,
        updatePhoto: Boolean
    ): Result<Unit> {
        val path = "groups/$groupId"
        return try {
            requireUserId()
            val cleanName = name.trim().take(60)
            require(cleanName.isNotEmpty()) { "اسم المجموعة مطلوب" }
            val updates = mutableMapOf<String, Any>(
                "name" to cleanName,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (updatePhoto) {
                val cleanPhoto = photoUrl?.takeIf { it.isNotBlank() && it.length <= 120_000 }
                updates["photoUrl"] = cleanPhoto ?: FieldValue.delete()
            }
            db.collection("groups").document(groupId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGroupMembers(
        groupId: String,
        adminId: String,
        newMemberIds: List<String>
    ): Result<Unit> {
        val path = "groups/$groupId"
        return try {
            requireUserId()
            val cleanMembers = (listOf(adminId) + newMemberIds)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .take(50)

            val groupRef = db.collection("groups").document(groupId)
            groupRef.update(
                mapOf(
                    "memberIds" to cleanMembers,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Propagate updated memberIds to existing group messages so new members see history and kicked members lose access
            val existingMessages = groupRef.collection("messages").get().await().documents
            if (existingMessages.isNotEmpty()) {
                existingMessages.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { doc ->
                        batch.update(doc.reference, "memberIds", cleanMembers)
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendGroupMessage(
        groupId: String,
        sender: UserProfile,
        memberIds: List<String>,
        text: String,
        imageData: String? = null,
        audioData: String? = null,
        audioDurationSec: Long? = null,
        sharedPostId: String? = null,
        sharedPostAuthor: String? = null,
        sharedPostCaption: String? = null,
        sharedPostMediaType: String? = null,
        flameOnce: Boolean = false,
        replyToMessageId: String? = null,
        replyToSenderName: String? = null,
        replyToPreview: String? = null
    ): Result<Unit> {
        val path = "groups/$groupId/messages"
        return try {
            val signedInUid = requireUserId()
            val activeSenderId = sender.userId.takeIf { it.isNotBlank() } ?: signedInUid
            val cleanText = text.trim().take(1000)
            val cleanImage = imageData?.takeIf { it.isNotBlank() && it.length <= 250_000 }
            val cleanAudio = audioData?.takeIf { it.isNotBlank() && it.length <= 230_000 }
            val cleanSharedPostId = sharedPostId?.takeIf { it.isNotBlank() && it.length <= 128 }
            val cleanReplyId = replyToMessageId?.takeIf { it.isNotBlank() }?.take(128)
            require(
                cleanText.isNotEmpty() || cleanImage != null || cleanAudio != null || cleanSharedPostId != null
            ) { "أدخل رسالة أو وسائط للإرسال" }

            val groupRef = db.collection("groups").document(groupId)
            val msgRef = groupRef.collection("messages").document()
            val msgPayload = buildMap<String, Any> {
                put("groupId", groupId)
                put("senderId", activeSenderId)
                put("senderName", sender.displayName.take(50).ifBlank { "مستخدم" })
                sender.photoUrl?.takeIf { it.isNotBlank() }?.let { put("senderPhotoUrl", it.take(120_000)) }
                put("memberIds", memberIds)
                put("text", cleanText)
                cleanImage?.let { put("imageData", it) }
                cleanAudio?.let {
                    put("audioData", it)
                    put("audioDurationSec", (audioDurationSec ?: 1L).coerceIn(0L, 120L))
                }
                cleanSharedPostId?.let { postId ->
                    put("sharedPostId", postId)
                    sharedPostAuthor?.takeIf { it.isNotBlank() }?.let { put("sharedPostAuthor", it.take(60)) }
                    sharedPostCaption?.takeIf { it.isNotBlank() }?.let { put("sharedPostCaption", it.take(300)) }
                    sharedPostMediaType?.takeIf { it.isNotBlank() }?.let { put("sharedPostMediaType", it.take(24)) }
                }
                if (flameOnce && cleanImage != null) {
                    put("flameOnce", true)
                    put("flameViewed", false)
                }
                cleanReplyId?.let { rId ->
                    put("replyToMessageId", rId)
                    replyToSenderName?.takeIf { it.isNotBlank() }?.let { put("replyToSenderName", it.take(60)) }
                    replyToPreview?.takeIf { it.isNotBlank() }?.let { put("replyToPreview", it.take(200)) }
                }
                put("createdAt", FieldValue.serverTimestamp())
            }

            val senderPrefix = sender.displayName.take(16)
            val summary = when {
                flameOnce && cleanImage != null -> "$senderPrefix: 🔥 صورة فلام"
                cleanAudio != null -> "$senderPrefix: 🎤 رسالة صوتية"
                cleanSharedPostId != null -> "$senderPrefix: 🎬 شارك ريلز"
                cleanText.isNotEmpty() -> "$senderPrefix: $cleanText".take(500)
                else -> "$senderPrefix: 📷 أرسل صورة"
            }

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(
                groupRef,
                mapOf(
                    "lastMessage" to summary,
                    "lastSenderId" to activeSenderId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleGroupMessageReaction(
        groupId: String,
        messageId: String,
        actingUserId: String,
        emoji: String?
    ): Result<Unit> {
        val path = "groups/$groupId/messages/$messageId"
        return try {
            val signedInUid = requireUserId()
            val uid = actingUserId.takeIf { it.isNotBlank() } ?: signedInUid
            val cleanEmoji = emoji?.trim()?.takeIf { it.isNotEmpty() && it.length <= 16 }
            val value: Any = cleanEmoji ?: FieldValue.delete()
            db.collection("groups").document(groupId)
                .collection("messages").document(messageId)
                .update("reactions.$uid", value)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGroupMessage(groupId: String, messageId: String): Result<Unit> {
        val path = "groups/$groupId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("groups").document(groupId)
                .collection("messages").document(messageId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markGroupMessageFlameViewed(groupId: String, messageId: String): Result<Unit> {
        val path = "groups/$groupId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("groups").document(groupId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "flameViewed" to true,
                        "imageData" to ""
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeRooms(): Flow<List<CommunityRoom>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("rooms")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CommunityRoom::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, "rooms")
        )
    }

    fun observeRoomMessages(roomId: String): Flow<List<RoomMessage>> = flow {
        val uid = requireUserId()
        val path = "rooms/$roomId/messages"
        emitAll(
            db.collection("rooms").document(roomId).collection("messages")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RoomMessage::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, path)
        )
    }

    suspend fun createRoom(
        title: String,
        description: String,
        accentHex: String
    ): Result<String> {
        var path = "rooms"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(60)
            val cleanDesc = description.trim().take(200)
            require(cleanTitle.isNotEmpty()) { "اسم الغرفة مطلوب" }

            val docRef = db.collection("rooms").document()
            path = docRef.path
            val payload = mapOf(
                "title" to cleanTitle,
                "description" to cleanDesc,
                "creatorId" to uid,
                "accentHex" to accentHex.take(12).ifBlank { "#2563EB" },
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendRoomMessage(
        roomId: String,
        sender: UserProfile,
        text: String
    ): Result<Unit> {
        val path = "rooms/$roomId/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "الرسالة فارغة" }

            val activeSenderId = sender.userId.takeIf { it.isNotBlank() } ?: uid
            val roomRef = db.collection("rooms").document(roomId)
            val msgRef = roomRef.collection("messages").document()
            val payload = mapOf(
                "roomId" to roomId,
                "senderId" to activeSenderId,
                "senderName" to sender.displayName.take(50).ifBlank { "مستخدم" },
                "senderUsername" to sender.username.take(30).ifBlank { "user" },
                "senderPhotoUrl" to sender.photoUrl?.take(120_000),
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(msgRef, payload)
            batch.update(
                roomRef,
                mapOf(
                    "lastMessage" to "${sender.displayName.take(20)}: $cleanText".take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeSavedPostIds(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/savedPosts"
        emitAll(
            db.collection("users").document(uid).collection("savedPosts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SavedPost::class.java, ServerTimestampBehavior.ESTIMATE)
                        .map { it.postId.ifBlank { it.id } }
                        .toSet()
                }
                .handleStreamErrors(uid, path)
        )
    }

    suspend fun toggleSavePost(postId: String, currentlySaved: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauth"}/savedPosts/$postId"
        return try {
            val activeUid = requireUserId()
            val ref = db.collection("users").document(activeUid).collection("savedPosts").document(postId)
            if (currentlySaved) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "postId" to postId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeFollowerIds(actingUserId: String? = null): Flow<Set<String>> = flow {
        val uid = actingUserId?.takeIf { it.isNotBlank() } ?: requireUserId()
        emitAll(
            db.collection("follows")
                .whereEqualTo("followingId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Follow::class.java, ServerTimestampBehavior.ESTIMATE)
                        .map { it.followerId }
                        .toSet()
                }
                .handleStreamErrors(uid, "follows")
        )
    }

    fun observeFollowingIds(actingUserId: String? = null): Flow<Set<String>> = flow {
        val uid = actingUserId?.takeIf { it.isNotBlank() } ?: requireUserId()
        emitAll(
            db.collection("follows")
                .whereEqualTo("followerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Follow::class.java, ServerTimestampBehavior.ESTIMATE)
                        .map { it.followingId }
                        .toSet()
                }
                .handleStreamErrors(uid, "follows")
        )
    }

    suspend fun toggleFollow(
        targetUserId: String,
        currentlyFollowing: Boolean,
        actingUserId: String? = null
    ): Result<Unit> {
        val signedUid = auth.currentUser?.uid
        val candidateUid = actingUserId?.takeIf { it.isNotBlank() } ?: signedUid ?: "unauth"
        val followId = "${candidateUid}_${targetUserId}"
        val path = "follows/$followId"
        return try {
            val signedInUid = requireUserId()
            val activeUid = actingUserId?.takeIf { it.isNotBlank() } ?: signedInUid
            require(activeUid != targetUserId) { "لا يمكنك متابعة نفسك" }
            val ref = db.collection("follows").document("${activeUid}_${targetUserId}")
            if (currentlyFollowing) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "followerId" to activeUid,
                        "followingId" to targetUserId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeNotes(): Flow<List<UserNote>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("notes")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snapshot ->
                    val cutoffMs = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
                    snapshot.toObjects(UserNote::class.java, ServerTimestampBehavior.ESTIMATE)
                        .filter { note ->
                            val tsMs = (note.updatedAt ?: note.createdAt)?.toDate()?.time ?: System.currentTimeMillis()
                            tsMs >= cutoffMs
                        }
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, "notes")
        )
    }

    suspend fun upsertNote(
        author: UserProfile,
        text: String,
        mood: String? = null
    ): Result<Unit> {
        val activeUid = author.userId.takeIf { it.isNotBlank() } ?: (auth.currentUser?.uid ?: "unauth")
        val path = "notes/$activeUid"
        return try {
            val signedInUid = requireUserId()
            val ownerId = author.userId.takeIf { it.isNotBlank() } ?: signedInUid
            val cleanText = text.trim().take(60)
            val cleanMood = mood?.trim()?.take(40)?.ifBlank { null }
            require(cleanText.isNotEmpty()) { "أدخل نص الملاحظة" }

            val payload = mapOf(
                "userId" to ownerId,
                "username" to author.username.take(30).ifBlank { "user" },
                "displayName" to author.displayName.take(50).ifBlank { "مستخدم" },
                "photoUrl" to author.photoUrl?.take(120_000),
                "text" to cleanText,
                "mood" to cleanMood,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            db.collection("notes").document(ownerId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(userId: String): Result<Unit> {
        val path = "notes/$userId"
        return try {
            requireUserId()
            db.collection("notes").document(userId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeBlockedByUserIds(actingUserId: String? = null): Flow<Set<String>> = flow {
        val uid = actingUserId?.takeIf { it.isNotBlank() } ?: requireUserId()
        emitAll(
            db.collection("blocks")
                .whereEqualTo("blockerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserBlock::class.java, ServerTimestampBehavior.ESTIMATE)
                        .map { it.blockedId }
                        .filter { it.isNotBlank() }
                        .toSet()
                }
                .handleStreamErrors(uid, "blocks")
        )
    }

    fun observeBlockedMeIds(actingUserId: String? = null): Flow<Set<String>> = flow {
        val uid = actingUserId?.takeIf { it.isNotBlank() } ?: requireUserId()
        emitAll(
            db.collection("blocks")
                .whereEqualTo("blockedId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserBlock::class.java, ServerTimestampBehavior.ESTIMATE)
                        .map { it.blockerId }
                        .filter { it.isNotBlank() }
                        .toSet()
                }
                .handleStreamErrors(uid, "blocks")
        )
    }

    suspend fun blockUser(targetUserId: String, actingUserId: String? = null): Result<Unit> {
        val candidateUid = actingUserId?.takeIf { it.isNotBlank() } ?: auth.currentUser?.uid ?: "unauth"
        val blockId = "${candidateUid}_${targetUserId}"
        val path = "blocks/$blockId"
        return try {
            val signedInUid = requireUserId()
            val activeUid = actingUserId?.takeIf { it.isNotBlank() } ?: signedInUid
            require(activeUid != targetUserId) { "لا يمكنك حظر نفسك" }
            db.collection("blocks").document("${activeUid}_${targetUserId}").set(
                mapOf(
                    "blockerId" to activeUid,
                    "blockedId" to targetUserId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(targetUserId: String, actingUserId: String? = null): Result<Unit> {
        val candidateUid = actingUserId?.takeIf { it.isNotBlank() } ?: auth.currentUser?.uid ?: "unauth"
        val blockId = "${candidateUid}_${targetUserId}"
        val path = "blocks/$blockId"
        return try {
            val signedInUid = requireUserId()
            val activeUid = actingUserId?.takeIf { it.isNotBlank() } ?: signedInUid
            db.collection("blocks").document("${activeUid}_${targetUserId}").delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // Live Broadcast Streams
    fun observeActiveLiveStreams(): Flow<List<LiveStream>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("liveStreams")
                .whereEqualTo("liveActive", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LiveStream::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.startedAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, "liveStreams")
        )
    }

    fun observeLiveStream(streamId: String): Flow<LiveStream?> = flow {
        val uid = requireUserId()
        val path = "liveStreams/$streamId"
        emitAll(
            db.collection("liveStreams").document(streamId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(LiveStream::class.java, ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeLiveComments(streamId: String): Flow<List<LiveComment>> = flow {
        val uid = requireUserId()
        val path = "liveStreams/$streamId/comments"
        emitAll(
            db.collection("liveStreams").document(streamId).collection("comments")
                .whereEqualTo("streamId", streamId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LiveComment::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(uid, path)
        )
    }

    suspend fun startLiveStream(host: UserProfile, title: String): Result<String> {
        var path = "liveStreams"
        return try {
            val signedInUid = requireUserId()
            val hostId = host.userId.takeIf { it.isNotBlank() } ?: signedInUid
            val cleanTitle = title.trim().take(80).ifBlank { "بث مباشر على midogram" }
            val docRef = db.collection("liveStreams").document()
            path = docRef.path
            val payload = mapOf(
                "hostId" to hostId,
                "hostName" to host.displayName.take(50).ifBlank { "مستخدم" },
                "hostUsername" to host.username.take(30).ifBlank { "user" },
                "hostPhotoUrl" to host.photoUrl?.take(120_000),
                "hostVerified" to host.verified,
                "hostVerifiedColor" to host.verifiedColor?.take(24),
                "title" to cleanTitle,
                "liveActive" to true,
                "viewerCount" to 0L,
                "heartsCount" to 0L,
                "startedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLivePreviewFrame(streamId: String, previewFrame: String): Result<Unit> {
        val path = "liveStreams/$streamId"
        return try {
            requireUserId()
            if (previewFrame.length > 140_000) return Result.success(Unit)
            db.collection("liveStreams").document(streamId).update(
                mapOf(
                    "previewFrame" to previewFrame,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun endLiveStream(streamId: String): Result<Unit> {
        val path = "liveStreams/$streamId"
        return try {
            requireUserId()
            db.collection("liveStreams").document(streamId).update(
                mapOf(
                    "liveActive" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinOrLeaveLiveViewer(streamId: String, delta: Long): Result<Unit> {
        return try {
            requireUserId()
            db.collection("liveStreams").document(streamId).update(
                mapOf(
                    "viewerCount" to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun sendLiveHeart(streamId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("liveStreams").document(streamId).update(
                mapOf(
                    "heartsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun addLiveComment(streamId: String, author: UserProfile, text: String): Result<Unit> {
        val path = "liveStreams/$streamId/comments"
        return try {
            val signedInUid = requireUserId()
            val authorId = author.userId.takeIf { it.isNotBlank() } ?: signedInUid
            val cleanText = text.trim().take(200)
            require(cleanText.isNotEmpty()) { "أدخل تعليقاً" }
            val docRef = db.collection("liveStreams").document(streamId).collection("comments").document()
            val payload = mapOf(
                "streamId" to streamId,
                "authorId" to authorId,
                "authorName" to author.displayName.take(50).ifBlank { "مستخدم" },
                "authorUsername" to author.username.take(30).ifBlank { "user" },
                "authorPhotoUrl" to author.photoUrl?.take(120_000),
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private data class OfficialAccountTemplate(
        val userId: String,
        val username: String,
        val displayName: String,
        val bio: String,
        val verifiedColor: String
    )

    companion object {
        val OFFICIAL_MANAGED_ACCOUNT_IDS = listOf(
            "official_midogram",
            "official_midogram_support"
        )

        private val OFFICIAL_ACCOUNTS_TEMPLATES = listOf(
            OfficialAccountTemplate(
                userId = "official_midogram",
                username = "midogram",
                displayName = "midogram",
                bio = "الحساب الرسمي لإدارة مجتمع midogram ✨",
                verifiedColor = "BLUE"
            ),
            OfficialAccountTemplate(
                userId = "official_midogram_support",
                username = "midogram_support",
                displayName = "دعم midogram",
                bio = "فريق الدعم الفني ومساعدة أعضاء midogram 🛠️",
                verifiedColor = "CYAN"
            )
        )
    }
}
