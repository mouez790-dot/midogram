package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SocialRepository
import com.example.data.model.CommunityRoom
import com.example.data.model.DirectChat
import com.example.data.model.DirectMessage
import com.example.data.model.GroupChat
import com.example.data.model.GroupMessage
import com.example.data.model.LiveComment
import com.example.data.model.LiveStream
import com.example.data.model.LoginEvent
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.model.RoomMessage
import com.example.data.model.Story
import com.example.data.model.UiState
import com.example.data.model.UserNote
import com.example.data.model.UserProfile
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.security.MessageDigest

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: SocialRepository,
    val personalUserId: String,
    initialUser: FirebaseUser?
) : ViewModel() {

    private val initialPersonalProfile = UserProfile(
        id = personalUserId,
        userId = personalUserId,
        username = (initialUser?.displayName ?: "midogram").lowercase().replace(Regex("[^a-z0-9_]"), "").ifBlank { "midogram" },
        displayName = initialUser?.displayName?.ifBlank { "مستخدم midogram" } ?: "مستخدم midogram",
        photoUrl = initialUser?.photoUrl?.toString()
    )

    private val _personalProfile = MutableStateFlow(initialPersonalProfile)
    val personalProfile: StateFlow<UserProfile> = _personalProfile.asStateFlow()

    private val _activeAccountId = MutableStateFlow(personalUserId)
    val activeAccountId: StateFlow<String> = _activeAccountId.asStateFlow()

    val currentUserId: String
        get() = _activeAccountId.value

    val currentProfile: StateFlow<UserProfile> = _activeAccountId
        .flatMapLatest { activeId ->
            if (activeId == personalUserId) {
                _personalProfile
            } else {
                repository.observeOwnProfile(activeId)
                    .catch { error ->
                        unwrapAndRethrowIfPureCancellation(error, "actingProfile")
                        emit(null)
                    }
                    .map { profile ->
                        profile ?: UserProfile(
                            id = activeId,
                            userId = activeId,
                            username = activeId.removePrefix("official_"),
                            displayName = "midogram",
                            verified = true
                        )
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialPersonalProfile)

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    val postsState: StateFlow<UiState<List<Post>>> = repository.observeFeedPosts()
        .toUiStateFlow("posts")

    val storiesState: StateFlow<UiState<List<Story>>> = repository.observeStories()
        .toUiStateFlow("stories")

    val usersState: StateFlow<UiState<List<UserProfile>>> = repository.observeUsers()
        .toUiStateFlow("users")

    val verifiedUserIds: StateFlow<Set<String>> = repository.observeVerifiedUserIds()
        .catch { error ->
            unwrapAndRethrowIfPureCancellation(error, "verifiedUsers")
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val verifiedBadgeColors: StateFlow<Map<String, String>> = repository.observeVerifiedBadgeColors()
        .catch { error ->
            unwrapAndRethrowIfPureCancellation(error, "verifiedBadgeColors")
            emit(emptyMap())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    val notesState: StateFlow<UiState<List<UserNote>>> = repository.observeNotes()
        .toUiStateFlow("notes")

    val blockedByMeIds: StateFlow<Set<String>> = _activeAccountId
        .flatMapLatest { activeId ->
            repository.observeBlockedByUserIds(activeId)
                .catch { error ->
                    unwrapAndRethrowIfPureCancellation(error, "blockedByMe")
                    emit(emptySet())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val blockedMeIds: StateFlow<Set<String>> = _activeAccountId
        .flatMapLatest { activeId ->
            repository.observeBlockedMeIds(activeId)
                .catch { error ->
                    unwrapAndRethrowIfPureCancellation(error, "blockedMe")
                    emit(emptySet())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val directChatsState: StateFlow<UiState<List<DirectChat>>> = _activeAccountId
        .flatMapLatest { activeId ->
            repository.observeDirectChats(activeId).toUiStateFlowInternal("chats")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val groupsState: StateFlow<UiState<List<GroupChat>>> = _activeAccountId
        .flatMapLatest { activeId ->
            repository.observeGroups(activeId).toUiStateFlowInternal("groups")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val activeLiveStreamsState: StateFlow<UiState<List<LiveStream>>> = repository.observeActiveLiveStreams()
        .toUiStateFlow("liveStreams")

    val roomsState: StateFlow<UiState<List<CommunityRoom>>> = repository.observeRooms()
        .toUiStateFlow("rooms")

    val likedPostIds: StateFlow<Set<String>> = repository.observeLikedPostIds()
        .catch { error ->
            unwrapAndRethrowIfPureCancellation(error, "likedPosts")
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val likedStoryIds: StateFlow<Set<String>> = repository.observeLikedStoryIds()
        .catch { error ->
            unwrapAndRethrowIfPureCancellation(error, "likedStories")
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val savedPostIds: StateFlow<Set<String>> = repository.observeSavedPostIds()
        .catch { error ->
            unwrapAndRethrowIfPureCancellation(error, "savedPosts")
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val followerIds: StateFlow<Set<String>> = _activeAccountId
        .flatMapLatest { activeId ->
            repository.observeFollowerIds(activeId)
                .catch { error ->
                    unwrapAndRethrowIfPureCancellation(error, "followers")
                    emit(emptySet())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val followingIds: StateFlow<Set<String>> = _activeAccountId
        .flatMapLatest { activeId ->
            repository.observeFollowingIds(activeId)
                .catch { error ->
                    unwrapAndRethrowIfPureCancellation(error, "follows")
                    emit(emptySet())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    private val _activeCommentPostId = MutableStateFlow<String?>(null)
    val activeCommentsState: StateFlow<UiState<List<PostComment>>> = _activeCommentPostId
        .flatMapLatest { postId ->
            if (postId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeComments(postId).toUiStateFlowInternal("comments")
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    private val _activeChatId = MutableStateFlow<String?>(null)
    val activeChatId: StateFlow<String?> = _activeChatId.asStateFlow()
    val activeDirectMessagesState: StateFlow<UiState<List<DirectMessage>>> = _activeChatId
        .flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) {
                flowOf(UiState.Loading)
            } else {
                _activeAccountId.flatMapLatest { activeId ->
                    repository.observeDirectMessages(chatId, activeId).toUiStateFlowInternal("directMessages")
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomMessagesState: StateFlow<UiState<List<RoomMessage>>> = _activeRoomId
        .flatMapLatest { roomId ->
            if (roomId.isNullOrBlank()) {
                flowOf(UiState.Loading)
            } else {
                repository.observeRoomMessages(roomId).toUiStateFlowInternal("roomMessages")
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    private val _activeGroupId = MutableStateFlow<String?>(null)
    val activeGroupId: StateFlow<String?> = _activeGroupId.asStateFlow()
    val activeGroupMessagesState: StateFlow<UiState<List<GroupMessage>>> = _activeGroupId
        .flatMapLatest { groupId ->
            if (groupId.isNullOrBlank()) {
                flowOf(UiState.Loading)
            } else {
                _activeAccountId.flatMapLatest { activeId ->
                    repository.observeGroupMessages(groupId, activeId).toUiStateFlowInternal("groupMessages")
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val isDeveloper: StateFlow<Boolean> = repository.observeIsDeveloper()
        .catch { error ->
            unwrapAndRethrowIfPureCancellation(error, "developerAccess")
            emit(false)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val developerUsersState: StateFlow<UiState<List<UserProfile>>> = isDeveloper
        .flatMapLatest { unlocked ->
            if (!unlocked) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeAllUsersForDeveloper().toUiStateFlowInternal("developerUsers")
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val managedAccounts: StateFlow<List<UserProfile>> = developerUsersState
        .map { state ->
            val users = (state as? UiState.Success)?.data.orEmpty()
            val byId = users.associateBy { it.userId }
            SocialRepository.OFFICIAL_MANAGED_ACCOUNT_IDS.mapNotNull { byId[it] }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val loginEventsState: StateFlow<UiState<List<LoginEvent>>> = isDeveloper
        .flatMapLatest { unlocked ->
            if (!unlocked) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeLoginEvents().toUiStateFlowInternal("loginEvents")
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    init {
        if (initialUser != null) {
            viewModelScope.launch {
                repository.ensureUserProfile(initialUser).onSuccess { profile ->
                    _personalProfile.value = profile
                }
            }
        }
        viewModelScope.launch {
            repository.observeOwnProfile(personalUserId)
                .catch { error ->
                    unwrapAndRethrowIfPureCancellation(error, "ownProfile")
                }
                .collect { fresh ->
                    if (fresh != null) {
                        _personalProfile.value = fresh
                    }
                }
        }
        viewModelScope.launch {
            isDeveloper.collect { unlocked ->
                if (unlocked) {
                    repository.ensureManagedOfficialAccounts()
                } else if (_activeAccountId.value != personalUserId) {
                    _activeAccountId.value = personalUserId
                }
            }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun setActiveCommentPost(postId: String?) {
        _activeCommentPostId.value = postId
    }

    fun setActiveChat(chatId: String?) {
        _activeChatId.value = chatId
    }

    fun setActiveRoom(roomId: String?) {
        _activeRoomId.value = roomId
    }

    fun setActiveGroup(groupId: String?) {
        _activeGroupId.value = groupId
    }

    private val _targetProfileUserId = MutableStateFlow<String?>(null)
    val targetUserProfile: StateFlow<UserProfile?> = _targetProfileUserId
        .flatMapLatest { targetId ->
            if (targetId.isNullOrBlank()) {
                flowOf(null)
            } else {
                repository.observeOwnProfile(targetId)
                    .catch { error ->
                        unwrapAndRethrowIfPureCancellation(error, "targetProfile")
                        emit(null)
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun setTargetProfileUserId(userId: String?) {
        _targetProfileUserId.value = userId
    }

    fun observeProfileById(userId: String): Flow<UserProfile?> =
        repository.observeOwnProfile(userId)
            .catch { error ->
                unwrapAndRethrowIfPureCancellation(error, "observeProfileById")
                emit(null)
            }

    fun observeFollowerIdsOf(userId: String): Flow<Set<String>> =
        repository.observeFollowerIds(userId)
            .catch { error ->
                unwrapAndRethrowIfPureCancellation(error, "followersOf")
                emit(emptySet())
            }

    fun observeFollowingIdsOf(userId: String): Flow<Set<String>> =
        repository.observeFollowingIds(userId)
            .catch { error ->
                unwrapAndRethrowIfPureCancellation(error, "followingOf")
                emit(emptySet())
            }

    fun createPost(
        caption: String,
        imageData: String?,
        accentHex: String?,
        videoData: String? = null,
        audioData: String? = null,
        mediaType: String? = null,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.createPost(
                author = currentProfile.value,
                caption = caption,
                imageData = imageData,
                accentHex = accentHex,
                videoData = videoData,
                audioData = audioData,
                mediaType = mediaType
            )
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = if (videoData != null) {
                    "تم نشر الريلز بنجاح"
                } else {
                    "تم نشر مشاركتك بنجاح"
                }
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر نشر المشاركة"
            }
        }
    }

    fun createStory(caption: String, imageData: String?, accentHex: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.createStory(
                author = currentProfile.value,
                caption = caption,
                imageData = imageData,
                accentHex = accentHex
            )
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = "تمت إضافة قصتك بنجاح"
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر إضافة القصة"
            }
        }
    }

    fun toggleStoryLike(storyId: String) {
        val liked = likedStoryIds.value.contains(storyId)
        viewModelScope.launch {
            repository.toggleStoryLike(storyId, liked).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر الإعجاب بالقصة"
            }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(postId).onSuccess {
                _actionMessage.value = "تم حذف المنشور"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر حذف المنشور"
            }
        }
    }

    fun deleteStory(storyId: String) {
        viewModelScope.launch {
            repository.deleteStory(storyId).onSuccess {
                _actionMessage.value = "تم حذف القصة"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر حذف القصة"
            }
        }
    }

    fun toggleLike(postId: String) {
        val liked = likedPostIds.value.contains(postId)
        viewModelScope.launch {
            repository.toggleLike(postId, liked).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر تحديث الإعجاب"
            }
        }
    }

    fun toggleSavePost(postId: String) {
        val saved = savedPostIds.value.contains(postId)
        viewModelScope.launch {
            repository.toggleSavePost(postId, saved).onSuccess {
                _actionMessage.value = if (saved) "تمت إزالة الحفظ" else "تم حفظ المنشور"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر حفظ المنشور"
            }
        }
    }

    fun sharePostToDirectChat(otherUser: UserProfile, post: Post, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val chatResult = repository.startOrOpenDirectChat(currentProfile.value, otherUser)
            chatResult.onSuccess { chatId ->
                val participants = listOf(currentUserId, otherUser.userId).sorted()
                val previewText = buildString {
                    append("مشاركة من @${post.authorUsername}")
                    if (post.caption.isNotBlank()) {
                        append(": ${post.caption.take(180)}")
                    }
                }
                repository.sendDirectMessage(
                    chatId = chatId,
                    sender = currentProfile.value,
                    participantIds = participants,
                    text = previewText,
                    imageData = post.imageData,
                    sharedPostId = post.id,
                    sharedPostAuthor = "@${post.authorUsername}",
                    sharedPostCaption = post.caption.take(200),
                    sharedPostMediaType = post.mediaType
                )
                _isSubmitting.value = false
                onOpened(chatId)
            }.onFailure { err ->
                _isSubmitting.value = false
                _actionMessage.value = err.localizedMessage ?: "تعذر مشاركة المنشور"
            }
        }
    }

    fun sharePostToGroup(group: GroupChat, post: Post, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val previewText = buildString {
                append("مشاركة من @${post.authorUsername}")
                if (post.caption.isNotBlank()) {
                    append(": ${post.caption.take(180)}")
                }
            }
            val result = repository.sendGroupMessage(
                groupId = group.id,
                sender = currentProfile.value,
                memberIds = group.memberIds,
                text = previewText,
                imageData = post.imageData,
                sharedPostId = post.id,
                sharedPostAuthor = "@${post.authorUsername}",
                sharedPostCaption = post.caption.take(200),
                sharedPostMediaType = post.mediaType
            )
            _isSubmitting.value = false
            result.onSuccess {
                onOpened(group.id)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر مشاركة المنشور في المجموعة"
            }
        }
    }

    fun addComment(postId: String, text: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.addComment(postId, currentProfile.value, text)
            _isSubmitting.value = false
            result.onSuccess {
                onDone()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر إرسال التعليق"
            }
        }
    }

    fun toggleFollow(targetUserId: String) {
        val following = followingIds.value.contains(targetUserId)
        viewModelScope.launch {
            repository.toggleFollow(targetUserId, following, currentUserId).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر تحديث المتابعة"
            }
        }
    }

    fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        photoUrl: String? = null,
        updatePhoto: Boolean = false,
        discoverable: Boolean? = null,
        preventChatScreenshots: Boolean? = null,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.updateProfile(
                displayName = displayName,
                username = username,
                bio = bio,
                photoUrl = photoUrl,
                updatePhoto = updatePhoto,
                discoverable = discoverable,
                preventChatScreenshots = preventChatScreenshots,
                targetUserId = currentUserId
            )
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = "تم تحديث الملف الشخصي"
                onDone()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر حفظ التغييرات"
            }
        }
    }

    fun updateProfilePhoto(photoUrl: String?, onDone: () -> Unit = {}) {
        val current = currentProfile.value
        updateProfile(
            displayName = current.displayName.ifBlank { "مستخدم midogram" },
            username = current.username.ifBlank { "user_${currentUserId.take(4)}" },
            bio = current.bio.orEmpty(),
            photoUrl = photoUrl,
            updatePhoto = true,
            onDone = onDone
        )
    }

    fun switchActingAccount(targetUserId: String?, label: String? = null) {
        val nextId = if (targetUserId != null &&
            isDeveloper.value &&
            SocialRepository.OFFICIAL_MANAGED_ACCOUNT_IDS.contains(targetUserId)
        ) {
            targetUserId
        } else {
            personalUserId
        }
        _activeAccountId.value = nextId
        _actionMessage.value = if (nextId == personalUserId) {
            "تمت العودة إلى حسابك الشخصي"
        } else {
            "تعمل الآن بحساب الإدارة ${label ?: "@midogram"}"
        }
    }

    fun setPresenceOnline(online: Boolean) {
        viewModelScope.launch {
            repository.updatePresence(online)
        }
    }

    fun unlockDeveloperMode(passcode: String, onResult: (Boolean, String?) -> Unit) {
        val trimmed = passcode.trim()
        if (sha256Hex(trimmed) != DEVELOPER_PASSCODE_SHA256) {
            onResult(false, "كلمة مرور قسم المطور غير صحيحة")
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.unlockDeveloperMode(trimmed)
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = "تم تفعيل وضع المطور بنجاح"
                onResult(true, null)
            }.onFailure { err ->
                onResult(false, err.localizedMessage ?: "تعذر تفعيل وضع المطور")
            }
        }
    }

    fun setUserVerified(targetUserId: String, verified: Boolean, verifiedColor: String? = null) {
        viewModelScope.launch {
            repository.setUserVerified(targetUserId, verified, verifiedColor).onSuccess {
                _actionMessage.value = if (verified) "تم توثيق الحساب بنجاح" else "تمت إزالة التوثيق"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر تحديث حالة التوثيق"
            }
        }
    }

    fun setUserBanned(targetUserId: String, banned: Boolean) {
        viewModelScope.launch {
            repository.setUserBanned(targetUserId, banned).onSuccess {
                _actionMessage.value = if (banned) "تم حظر الحساب من التطبيق" else "تم رفع الحظر عن الحساب"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر تحديث حالة الحظر"
            }
        }
    }

    fun saveNote(text: String, mood: String? = null, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.upsertNote(currentProfile.value, text, mood)
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = "تمت مشاركة ملاحظتك"
                onDone()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر حفظ الملاحظة"
            }
        }
    }

    fun deleteNote(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.deleteNote(currentUserId)
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = "تم حذف الملاحظة"
                onDone()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر حذف الملاحظة"
            }
        }
    }

    fun blockUser(targetUserId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.blockUser(targetUserId, currentUserId)
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = "تم حظر المستخدم ولن يتمكن من مراسلتك"
                onDone()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر حظر المستخدم"
            }
        }
    }

    fun unblockUser(targetUserId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.unblockUser(targetUserId, currentUserId)
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = "تم إلغاء حظر المستخدم"
                onDone()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر إلغاء الحظر"
            }
        }
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun openDirectChatWith(otherUser: UserProfile, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.startOrOpenDirectChat(currentProfile.value, otherUser)
            _isSubmitting.value = false
            result.onSuccess { chatId ->
                onOpened(chatId)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر فتح المحادثة"
            }
        }
    }

    fun sendDirectMessage(
        chatId: String,
        participantIds: List<String>,
        text: String,
        imageData: String? = null,
        audioData: String? = null,
        audioDurationSec: Long? = null,
        flameOnce: Boolean = false,
        replyToMessageId: String? = null,
        replyToSenderName: String? = null,
        replyToPreview: String? = null,
        onSent: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.sendDirectMessage(
                chatId = chatId,
                sender = currentProfile.value,
                participantIds = participantIds,
                text = text,
                imageData = imageData,
                audioData = audioData,
                audioDurationSec = audioDurationSec,
                flameOnce = flameOnce,
                replyToMessageId = replyToMessageId,
                replyToSenderName = replyToSenderName,
                replyToPreview = replyToPreview
            )
            _isSubmitting.value = false
            result.onSuccess {
                onSent()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر إرسال الرسالة"
            }
        }
    }

    fun toggleDirectMessageReaction(chatId: String, messageId: String, currentReactions: Map<String, String>, emoji: String) {
        viewModelScope.launch {
            val uid = _activeAccountId.value
            val nextEmoji = if (currentReactions[uid] == emoji) null else emoji
            repository.toggleDirectMessageReaction(chatId, messageId, uid, nextEmoji)
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "تعذر إضافة التفاعل"
                }
        }
    }

    fun deleteDirectMessage(chatId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteDirectMessage(chatId, messageId)
                .onSuccess {
                    _actionMessage.value = "تم إلغاء إرسال الرسالة"
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "تعذر حذف الرسالة"
                }
        }
    }

    fun markDirectMessageFlameViewed(chatId: String, messageId: String) {
        viewModelScope.launch {
            repository.markDirectMessageFlameViewed(chatId, messageId)
        }
    }

    fun createGroup(
        name: String,
        photoUrl: String?,
        memberIds: List<String>,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.createGroup(currentProfile.value, name, photoUrl, memberIds)
            _isSubmitting.value = false
            result.onSuccess { groupId ->
                _actionMessage.value = "تم إنشاء المجموعة الخاصة بنجاح"
                onCreated(groupId)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر إنشاء المجموعة"
            }
        }
    }

    fun updateGroupInfo(
        groupId: String,
        name: String,
        photoUrl: String?,
        updatePhoto: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.updateGroupInfo(groupId, name, photoUrl, updatePhoto)
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = "تم تحديث معلومات المجموعة"
                onDone()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر تحديث المجموعة"
            }
        }
    }

    fun updateGroupMembers(
        groupId: String,
        newMemberIds: List<String>,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.updateGroupMembers(groupId, currentUserId, newMemberIds)
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = "تم تحديث أعضاء المجموعة"
                onDone()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر تحديث الأعضاء"
            }
        }
    }

    fun sendGroupMessage(
        groupId: String,
        memberIds: List<String>,
        text: String,
        imageData: String? = null,
        audioData: String? = null,
        audioDurationSec: Long? = null,
        flameOnce: Boolean = false,
        replyToMessageId: String? = null,
        replyToSenderName: String? = null,
        replyToPreview: String? = null,
        onSent: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.sendGroupMessage(
                groupId = groupId,
                sender = currentProfile.value,
                memberIds = memberIds,
                text = text,
                imageData = imageData,
                audioData = audioData,
                audioDurationSec = audioDurationSec,
                flameOnce = flameOnce,
                replyToMessageId = replyToMessageId,
                replyToSenderName = replyToSenderName,
                replyToPreview = replyToPreview
            )
            _isSubmitting.value = false
            result.onSuccess {
                onSent()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر إرسال الرسالة"
            }
        }
    }

    fun toggleGroupMessageReaction(groupId: String, messageId: String, currentReactions: Map<String, String>, emoji: String) {
        viewModelScope.launch {
            val uid = _activeAccountId.value
            val nextEmoji = if (currentReactions[uid] == emoji) null else emoji
            repository.toggleGroupMessageReaction(groupId, messageId, uid, nextEmoji)
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "تعذر إضافة التفاعل"
                }
        }
    }

    fun deleteGroupMessage(groupId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteGroupMessage(groupId, messageId)
                .onSuccess {
                    _actionMessage.value = "تم إلغاء إرسال الرسالة"
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "تعذر حذف الرسالة"
                }
        }
    }

    fun markGroupMessageFlameViewed(groupId: String, messageId: String) {
        viewModelScope.launch {
            repository.markGroupMessageFlameViewed(groupId, messageId)
        }
    }

    // Live Streams
    fun observeLiveStream(streamId: String): Flow<LiveStream?> =
        repository.observeLiveStream(streamId)
            .catch { error ->
                unwrapAndRethrowIfPureCancellation(error, "liveStream")
                emit(null)
            }

    fun observeLiveComments(streamId: String): Flow<List<LiveComment>> =
        repository.observeLiveComments(streamId)
            .catch { error ->
                unwrapAndRethrowIfPureCancellation(error, "liveComments")
                emit(emptyList())
            }

    fun startLiveStream(title: String, onStarted: (String) -> Unit, onFailure: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.startLiveStream(currentProfile.value, title)
            result.onSuccess { streamId ->
                onStarted(streamId)
            }.onFailure { err ->
                onFailure(err.localizedMessage ?: "تعذر بدء البث المباشر")
            }
        }
    }

    fun updateLivePreviewFrame(streamId: String, frameBase64: String) {
        viewModelScope.launch {
            repository.updateLivePreviewFrame(streamId, frameBase64)
        }
    }

    fun endLiveStream(streamId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.endLiveStream(streamId)
            onDone()
        }
    }

    fun joinOrLeaveLiveViewer(streamId: String, delta: Long) {
        viewModelScope.launch {
            repository.joinOrLeaveLiveViewer(streamId, delta)
        }
    }

    fun sendLiveHeart(streamId: String) {
        viewModelScope.launch {
            repository.sendLiveHeart(streamId)
        }
    }

    fun addLiveComment(streamId: String, text: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.addLiveComment(streamId, currentProfile.value, text).onSuccess {
                onDone()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر إرسال التعليق"
            }
        }
    }

    fun createRoom(title: String, description: String, accentHex: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.createRoom(title, description, accentHex)
            _isSubmitting.value = false
            result.onSuccess { roomId ->
                _actionMessage.value = "تم إنشاء الغرفة بنجاح"
                onCreated(roomId)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر إنشاء الغرفة"
            }
        }
    }

    fun sendRoomMessage(roomId: String, text: String, onSent: () -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.sendRoomMessage(roomId, currentProfile.value, text)
            _isSubmitting.value = false
            result.onSuccess {
                onSent()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "تعذر إرسال الرسالة"
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        toUiStateFlowInternal(label)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private fun <T> Flow<T>.toUiStateFlowInternal(label: String): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val rootError = unwrapAndRethrowIfPureCancellation(error, label)
                emit(UiState.Error(rootError.localizedMessage ?: "تعذر تحميل البيانات"))
            }

    private fun unwrapAndRethrowIfPureCancellation(error: Throwable, label: String): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        return rootError
    }

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val DEVELOPER_PASSCODE_SHA256 = "d2fd12ed076c807d3a1d8baebd0dab28858cb295755fd119a3a49baa964d6fed"
    }
}
