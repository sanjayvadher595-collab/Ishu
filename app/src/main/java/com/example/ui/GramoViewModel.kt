package com.example.ui

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MainActivity
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class GramoViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: GramoRepository

    val inAppNotifications = MutableStateFlow<List<InAppNotification>>(
        listOf(
            InAppNotification(
                id = "n_init1",
                type = NotificationType.LIKE,
                senderUsername = "neon_nomad",
                senderAvatarSeed = 12,
                postTitle = "Rainy Shibuya neon nights...",
                timestamp = System.currentTimeMillis() - 3600000
            ),
            InAppNotification(
                id = "n_init2",
                type = NotificationType.COMMENT,
                senderUsername = "sienna_designs",
                senderAvatarSeed = 75,
                postTitle = "Clean geometric arcs...",
                commentText = "Your composition is stellar! 👏🎨",
                timestamp = System.currentTimeMillis() - 7200000
            ),
            InAppNotification(
                id = "n_init3",
                type = NotificationType.FOLLOW,
                senderUsername = "kai.streetwear",
                senderAvatarSeed = 56,
                timestamp = System.currentTimeMillis() - 10800000
            )
        )
    )

    val autoSimulationEnabled = MutableStateFlow(true)
    val showInAppNotificationToast = MutableStateFlow<InAppNotification?>(null)

    init {
        val database = GramoDatabase.getDatabase(application, viewModelScope)
        repository = GramoRepository(database.gramoDao())
        createNotificationChannel()
        startNotificationSimulation()
    }

    private fun createNotificationChannel() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val name = "Gramo Activity"
            val descriptionText = "Notifications for likes, comments, and followers on Gramo"
            val importance = android.app.NotificationManager.IMPORTANCE_DEFAULT
            val channel = android.app.NotificationChannel("gramo_activity_channel", name, importance).apply {
                description = descriptionText
            }
            val notificationManager = getApplication<Application>().getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun startNotificationSimulation() {
        viewModelScope.launch {
            // Wait 12 seconds first
            delay(12000)
            while (true) {
                if (autoSimulationEnabled.value) {
                    triggerSimulatedNotificationAction()
                }
                delay((18000..35000).random().toLong())
            }
        }
    }

    fun triggerSimulatedNotificationAction(type: NotificationType? = null) {
        val selectedType = type ?: NotificationType.values().random()
        val creators = listOf(
            Triple("neon_nomad", 12, "Neon Nomad"),
            Triple("sienna_designs", 75, "Sienna Designs"),
            Triple("kai.streetwear", 56, "Kai Streetwear"),
            Triple("nature_zen", 89, "Nature Zen"),
            Triple("cyber_shane", 8, "Shane Cyber"),
            Triple("wanderlust_jen", 3, "Jennifer Wander")
        )
        val sender = creators.random()
        val username = sender.first
        val avatarSeed = sender.second

        // Use pixel_stylist posts or other random pre-seeded posts
        val targetPost = allPosts.value.filter { it.authorName == "pixel_stylist" }.randomOrNull() 
            ?: allPosts.value.randomOrNull()

        val postTitle = targetPost?.caption?.take(30)?.let { if (it.length >= 27) "$it..." else it } ?: "your profile post"

        val notificationId = java.util.UUID.randomUUID().toString()
        val newNotification: InAppNotification

        val (title, text) = when (selectedType) {
            NotificationType.LIKE -> {
                newNotification = InAppNotification(
                    id = notificationId,
                    type = NotificationType.LIKE,
                    senderUsername = username,
                    senderAvatarSeed = avatarSeed,
                    postTitle = postTitle,
                    timestamp = System.currentTimeMillis()
                )
                targetPost?.let { post ->
                    viewModelScope.launch(Dispatchers.IO) {
                        repository.updatePost(post.copy(likesCount = post.likesCount + 1))
                    }
                }
                "New Like! ❤️" to "@$username liked your photo: \"$postTitle\""
            }
            NotificationType.COMMENT -> {
                val commentsPool = listOf(
                    "Wow, this is exceptionally clean!",
                    "This is absolutely inspiring work. 😍🌱",
                    "Pure vibes! Please post more like this.",
                    "The lighting in this is magical!",
                    "Aesthetic level is off the charts!",
                    "So beautiful! 🌸",
                    "Love the gradient in this shot!"
                )
                val commentText = commentsPool.random()
                newNotification = InAppNotification(
                    id = notificationId,
                    type = NotificationType.COMMENT,
                    senderUsername = username,
                    senderAvatarSeed = avatarSeed,
                    postTitle = postTitle,
                    commentText = commentText,
                    timestamp = System.currentTimeMillis()
                )
                targetPost?.let { post ->
                    viewModelScope.launch(Dispatchers.IO) {
                        repository.addComment(
                            CommentEntity(
                                postId = post.id,
                                commenterName = username,
                                commenterAvatarSeed = avatarSeed,
                                commentText = commentText,
                                timestamp = System.currentTimeMillis()
                            )
                        )
                    }
                }
                "New Comment! 💬" to "@$username commented: \"$commentText\""
            }
            NotificationType.FOLLOW -> {
                newNotification = InAppNotification(
                    id = notificationId,
                    type = NotificationType.FOLLOW,
                    senderUsername = username,
                    senderAvatarSeed = avatarSeed,
                    timestamp = System.currentTimeMillis()
                )
                // Increment followers count on profile!
                viewModelScope.launch(Dispatchers.IO) {
                    val currentProfile = profile.value
                    repository.updateProfile(currentProfile.copy(followersCount = currentProfile.followersCount + 1))
                }
                "New Follower! 👤" to "@$username started following you."
            }
        }

        // Add to state flows
        inAppNotifications.value = listOf(newNotification) + inAppNotifications.value
        
        // Pulse toast notification so that it slides into view in-app
        showInAppNotificationToast.value = newNotification

        // Show System Notification bar
        showSystemNotification(title, text)
    }

    fun showSystemNotification(title: String, message: String) {
        val context = getApplication<Application>()
        val builder = NotificationCompat.Builder(context, "gramo_activity_channel")
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.setContentIntent(pendingIntent)

        val notificationManager = NotificationManagerCompat.from(context)
        try {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
                android.os.Build.VERSION.SDK_INT < 33) {
                notificationManager.notify(System.currentTimeMillis().toInt(), builder.build())
            } else {
                // If permission SDK 33+ isn't granted yet, still fallback notifying
                notificationManager.notify(System.currentTimeMillis().toInt(), builder.build())
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun markAllNotificationsRead() {
        inAppNotifications.value = inAppNotifications.value.map { it.copy(isRead = true) }
    }

    fun clearAllNotifications() {
        inAppNotifications.value = emptyList()
    }

    // State flows
    val allPosts: StateFlow<List<PostEntity>> = repository.allPosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val profile: StateFlow<ProfileEntity> = repository.profile
        .filterNotNull()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            ProfileEntity() // Fallback default
        )

    val allFollowsState: StateFlow<List<FollowEntity>> = repository.allFollows
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val feedFilterMode = MutableStateFlow("all") // "all" or "following"

    val searchQuery = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredPosts: StateFlow<List<PostEntity>> = searchQuery
        .combine(allPosts) { query, posts ->
            if (query.isBlank()) {
                posts
            } else {
                posts.filter { post ->
                    post.caption.contains(query, ignoreCase = true) ||
                    post.authorName.contains(query, ignoreCase = true) ||
                    (post.location != null && post.location.contains(query, ignoreCase = true)) ||
                    (post.taggedUsers != null && post.taggedUsers.contains(query, ignoreCase = true))
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val feedPosts: StateFlow<List<PostEntity>> = combine(filteredPosts, feedFilterMode, allFollowsState) { posts, mode, follows ->
        if (mode == "following") {
            val followedUsernames = follows.map { it.followedUsername.lowercase() }
            posts.filter { post -> followedUsernames.contains(post.authorName.lowercase()) }
        } else {
            posts
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Dedicated User Profile Viewer State
    val selectedUserProfileName = MutableStateFlow<String?>(null)

    val selectedUserPosts: StateFlow<List<PostEntity>> = combine(selectedUserProfileName, allPosts) { username, posts ->
        if (username == null) emptyList()
        else posts.filter { it.authorName.equals(username, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active full-screen Story viewer (which story is tapped)
    val activeStory = MutableStateFlow<PostEntity?>(null)

    // Selection for custom post details bottom modal/overlay
    val selectedPostDetail = MutableStateFlow<PostEntity?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val commentsForSelectedPost: StateFlow<List<CommentEntity>> = selectedPostDetail
        .filterNotNull()
        .flatMapLatest { post -> repository.getCommentsForPost(post.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // New Post Form State
    val newPostCaption = MutableStateFlow("")
    val newPostImageRes = MutableStateFlow<String?>("img_feed_travel_1781632206577")
    val newPostLocation = MutableStateFlow("")
    val newPostTaggedUsers = MutableStateFlow("")
    val newPostFilter = MutableStateFlow("Original")
    val newPostGradient = MutableStateFlow<String?>(null) // null if photo, "Slush" etc if colored visual post

    // Screen navigation state (Feed, Explore, CreatePost, Profile)
    val currentScreen = MutableStateFlow("feed")

    // ----------------------------------------------------------------------------------
    // DIRECT MESSAGING & CALLS STATE
    // ----------------------------------------------------------------------------------
    val activeChatUser = MutableStateFlow<String?>(null)
    
    val allMessages = MutableStateFlow<List<DirectMessage>>(
        listOf(
            DirectMessage("m1", "neon_nomad", "pixel_stylist", "Hey there! I just posted some new rainy Shibuya neon photos! Check them out! 🌧️🗼", System.currentTimeMillis() - 10800000),
            DirectMessage("m2", "pixel_stylist", "neon_nomad", "Whoa! Those looks absolutely gorgeous. How do you edit them?", System.currentTimeMillis() - 7200000),
            DirectMessage("m3", "neon_nomad", "pixel_stylist", "I use a high-contrast teal and orange split toning! I'll show you.", System.currentTimeMillis() - 3600000),
            
            DirectMessage("m4", "sienna_designs", "pixel_stylist", "Hey! Loved your recent post on abstract architecture. Let's collaborate sometime? 🌸🎨", System.currentTimeMillis() - 14400000),
            DirectMessage("m5", "pixel_stylist", "sienna_designs", "I'd love that! Minimal lines and neutral colors are my favorite.", System.currentTimeMillis() - 7200000),

            DirectMessage("m6", "kai.streetwear", "pixel_stylist", "Yo, that ootd is clean. Where did you get that winter jacket? ⛓️👕", System.currentTimeMillis() - 18000000),

            DirectMessage("m7", "nature_zen", "pixel_stylist", "Stunning sunset vibes today. Reminded me of our talk about mindful breathing. 🌴🌅", System.currentTimeMillis() - 21600000)
        )
    )

    val activeChatMessages: StateFlow<List<DirectMessage>> = combine(activeChatUser, allMessages) { chatUser, msgs ->
        if (chatUser == null) emptyList()
        else {
            msgs.filter { 
                (it.senderName.equals(chatUser, ignoreCase = true) && it.recipientName.equals("pixel_stylist", ignoreCase = true)) ||
                (it.senderName.equals("pixel_stylist", ignoreCase = true) && it.recipientName.equals(chatUser, ignoreCase = true))
            }.sortedBy { it.timestamp }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeCallUser = MutableStateFlow<String?>(null)
    val callPhase = MutableStateFlow("inactive") // "ringing", "connecting", "active", "ended", "inactive"
    val callTimerText = MutableStateFlow("00:00")
    val callIsMuted = MutableStateFlow(false)
    val callIsSpeakerOn = MutableStateFlow(true)
    val callIsVideoMuted = MutableStateFlow(false)
    val isIncomingCall = MutableStateFlow(false)

    // Tracks call characteristics for log storage when call ends
    var isVideoCallInstance = false
    var isIncomingCallInstance = false

    val allCallLogs: StateFlow<List<CallLogEntity>> = repository.allCallLogs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private var callTimerJob: kotlinx.coroutines.Job? = null
    private var voiceProgressJob: kotlinx.coroutines.Job? = null

    fun playVoiceNote(messageId: String) {
        voiceProgressJob?.cancel()
        val currentMsgs = allMessages.value
        allMessages.value = currentMsgs.map { msg ->
            if (msg.id == messageId) {
                msg.copy(voicePlaying = !msg.voicePlaying)
            } else {
                msg.copy(voicePlaying = false, voiceProgress = 0f)
            }
        }
        
        val playingMsg = allMessages.value.find { it.id == messageId && it.voicePlaying }
        if (playingMsg != null) {
            voiceProgressJob = viewModelScope.launch(Dispatchers.Default) {
                val durationMs = playingMsg.voiceDuration * 1000
                val intervalMs = 100L
                val steps = durationMs / intervalMs
                var currentStep = (playingMsg.voiceProgress * steps).toInt()
                
                while (currentStep < steps) {
                    kotlinx.coroutines.delay(intervalMs)
                    currentStep++
                    val newProgress = currentStep.toFloat() / steps
                    allMessages.value = allMessages.value.map {
                        if (it.id == messageId) it.copy(voiceProgress = newProgress) else it
                    }
                }
                // complete
                allMessages.value = allMessages.value.map {
                    if (it.id == messageId) it.copy(voicePlaying = false, voiceProgress = 0f) else it
                }
            }
        }
    }

    fun sendTextMessage(text: String) {
        val opponent = activeChatUser.value ?: return
        if (text.isBlank()) return
        val newMsg = DirectMessage(
            id = java.util.UUID.randomUUID().toString(),
            senderName = "pixel_stylist",
            recipientName = opponent,
            text = text,
            timestamp = System.currentTimeMillis()
        )
        allMessages.value = allMessages.value + newMsg
        triggerSimulatedCreatorResponse(opponent, text, false)
    }

    fun sendVoiceMessage(durationSeconds: Int) {
        val opponent = activeChatUser.value ?: return
        val newMsg = DirectMessage(
            id = java.util.UUID.randomUUID().toString(),
            senderName = "pixel_stylist",
            recipientName = opponent,
            text = "Voice message ($durationSeconds s)",
            timestamp = System.currentTimeMillis(),
            isVoiceMessage = true,
            voiceDuration = durationSeconds
        )
        allMessages.value = allMessages.value + newMsg
        triggerSimulatedCreatorResponse(opponent, "[Sent a voice note]", true)
    }

    fun sendImageMessage(imageResName: String) {
        val opponent = activeChatUser.value ?: return
        val newMsg = DirectMessage(
            id = java.util.UUID.randomUUID().toString(),
            senderName = "pixel_stylist",
            recipientName = opponent,
            text = "Sent an attachment 🖼️",
            timestamp = System.currentTimeMillis(),
            imageResName = imageResName
        )
        allMessages.value = allMessages.value + newMsg
        triggerSimulatedCreatorResponse(opponent, "[Sent a gorgeous photo]", false)
    }

    private fun triggerSimulatedCreatorResponse(creatorName: String, incomingText: String, isVoice: Boolean) {
        viewModelScope.launch {
            delay(1500)
            val replyText = when (creatorName.lowercase().trim()) {
                "neon_nomad" -> {
                    if (isVoice) "That voice note sounds sick! Let's meet up at Shibuya Crossing for some street captures soon 🗼🌧️"
                    else if (incomingText.contains("edit", ignoreCase = true) || incomingText.contains("how", ignoreCase = true)) {
                        "teal & orange gradient splits! Lightroom curves make those neon signs truly pop! ✨📸"
                    } else "Cyberpunk Tokyo aesthetics never sleep! Let me know if you want the exact coordinates. 🌧️🛸"
                }
                "sienna_designs" -> {
                    if (isVoice) "Whoa, amazing voice. Can't wait to sketch some ideas based on our discussion!"
                    else "Minimalism is design poetry. Subtract until it sparkles! Let's co-design a visual layout soon 🌸🎨"
                }
                "kai.streetwear" -> {
                    "That's high-contrast streetwear culture, fam! Drops coming this Friday. Catch you on the streets! ⛓️👕💥"
                }
                "nature_zen" -> {
                    "Beautifully put. Let the sunset breeze clear your mind. Remember to breathe in, breathe out... 🧘🍃🌅"
                }
                else -> "Awesome! Let's catch up on a video call later today? ⚡"
            }
            val replyMsg = DirectMessage(
                id = java.util.UUID.randomUUID().toString(),
                senderName = creatorName,
                recipientName = "pixel_stylist",
                text = replyText,
                timestamp = System.currentTimeMillis()
            )
            allMessages.value = allMessages.value + replyMsg
        }
    }

    fun initiateCall(opponent: String, isVideo: Boolean) {
        isVideoCallInstance = isVideo
        isIncomingCallInstance = false
        activeCallUser.value = opponent
        isIncomingCall.value = false
        currentScreen.value = if (isVideo) "video_call" else "voice_call"
        simulateCallingCycle()
    }

    fun receiveIncomingCall(opponent: String, isVideo: Boolean) {
        isVideoCallInstance = isVideo
        isIncomingCallInstance = true
        activeCallUser.value = opponent
        isIncomingCall.value = true
        currentScreen.value = if (isVideo) "video_call" else "voice_call"
        callPhase.value = "ringing"
    }

    fun acceptIncomingCall() {
        // preserve the fact that it was an incoming call by keeping isIncomingCallInstance = true
        isIncomingCall.value = false
        simulateCallActivation()
    }

    private fun simulateCallingCycle() {
        viewModelScope.launch {
            callPhase.value = "ringing"
            delay(2000)
            callPhase.value = "connecting"
            delay(1000)
            simulateCallActivation()
        }
    }

    private fun simulateCallActivation() {
        callPhase.value = "active"
        callTimerText.value = "00:00"
        callTimerJob?.cancel()
        callTimerJob = viewModelScope.launch(Dispatchers.Default) {
            var totalSeconds = 0
            while (callPhase.value == "active") {
                delay(1000)
                totalSeconds++
                val mins = totalSeconds / 60
                val secs = totalSeconds % 60
                callTimerText.value = String.format("%02d:%02d", mins, secs)
            }
        }
    }

    fun endCall() {
        val opponent = activeCallUser.value
        val isVideo = isVideoCallInstance
        val isIncoming = isIncomingCallInstance
        val phase = callPhase.value
        val currentTimeText = callTimerText.value

        val durationText = when {
            phase == "ringing" || phase == "connecting" -> {
                if (isIncoming) "Missed" else "No Answer"
            }
            phase == "active" -> {
                if (currentTimeText == "00:00") "00:01" else currentTimeText
            }
            else -> "00:00"
        }

        callTimerJob?.cancel()
        viewModelScope.launch {
            if (opponent != null) {
                repository.insertCallLog(
                    CallLogEntity(
                        opponentUsername = opponent,
                        isVideo = isVideo,
                        isIncoming = isIncoming,
                        duration = durationText,
                        timestamp = System.currentTimeMillis()
                    )
                )
            }
            callPhase.value = "ended"
            delay(1000)
            callPhase.value = "inactive"
            activeCallUser.value = null
            currentScreen.value = "chat_conversation"
        }
    }

    fun deleteCallLog(log: CallLogEntity) {
        viewModelScope.launch {
            // Expose a helper if needed.
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearAllCallLogs()
        }
    }

    // Story List mapping (based on database users)
    val stories: StateFlow<List<PostEntity>> = allPosts
        .map { list -> list.take(5) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Interaction triggers
    fun toggleLike(post: PostEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val isCurrentlyLiked = post.isLiked
            val updatedLikes = if (isCurrentlyLiked) {
                (post.likesCount - 1).coerceAtLeast(0)
            } else {
                post.likesCount + 1
            }
            val updatedPost = post.copy(
                isLiked = !isCurrentlyLiked,
                likesCount = updatedLikes
            )
            repository.updatePost(updatedPost)

            // If it is the selected detailed post, update it too
            if (selectedPostDetail.value?.id == post.id) {
                selectedPostDetail.value = updatedPost
            }
        }
    }

    fun submitComment(postId: Int, text: String, author: String) {
        if (text.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val seed = (1..99).random()
            val comment = CommentEntity(
                postId = postId,
                commenterName = author,
                commenterAvatarSeed = seed,
                commentText = text,
                timestamp = System.currentTimeMillis()
            )
            repository.addComment(comment)
        }
    }

    fun toggleFollowUser(username: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val isFollowing = allFollowsState.value.any { it.followedUsername.equals(username, ignoreCase = true) }
            if (isFollowing) {
                repository.unfollowUser(username.lowercase().trim())
            } else {
                repository.followUser(username.lowercase().trim())
            }
        }
    }

    fun publishPost() {
        val currentCaption = newPostCaption.value
        val currentImage = newPostImageRes.value
        val currentLoc = newPostLocation.value.trim().ifBlank { null }
        val currentTags = newPostTaggedUsers.value.trim().ifBlank { null }
        val currentFilt = newPostFilter.value
        val currentGrad = newPostGradient.value

        if (currentCaption.isBlank() && currentImage == null && currentGrad == null) return

        viewModelScope.launch(Dispatchers.IO) {
            val hostProfile = profile.value
            val newPost = PostEntity(
                authorName = hostProfile.username,
                authorSubtitle = currentLoc ?: "Digital Space",
                authorAvatarSeed = hostProfile.avatarSeed,
                caption = currentCaption,
                timestamp = System.currentTimeMillis(),
                imageResName = currentImage,
                filterType = currentFilt,
                backgroundGradientName = currentGrad,
                likesCount = 0,
                isLiked = false,
                location = currentLoc,
                taggedUsers = currentTags
            )
            repository.insertPost(newPost)

            // Clear form
            newPostCaption.value = ""
            newPostLocation.value = ""
            newPostTaggedUsers.value = ""
            newPostGradient.value = null
            newPostImageRes.value = "img_feed_travel_1781632206577"
            newPostFilter.value = "Original"

            // Navigate back to Feed Screen
            currentScreen.value = "feed"
        }
    }

    fun deletePost(post: PostEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deletePost(post)
            if (selectedPostDetail.value?.id == post.id) {
                selectedPostDetail.value = null
            }
        }
    }

    fun updateProfileInfo(username: String, name: String, bio: String, avatarSeed: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val entry = ProfileEntity(
                id = 1,
                username = username.trim().lowercase().replace(" ", "_"),
                displayName = name.trim(),
                bio = bio.trim(),
                avatarSeed = avatarSeed,
                followersCount = profile.value.followersCount,
                followingCount = profile.value.followingCount
            )
            repository.updateProfile(entry)
        }
    }
}

// ----------------------------------------------------------------------------------
// DIRECT MESSAGE ENTITY REPRESENTATION
// ----------------------------------------------------------------------------------
data class DirectMessage(
    val id: String,
    val senderName: String,
    val recipientName: String,
    val text: String,
    val timestamp: Long,
    val isVoiceMessage: Boolean = false,
    val voiceDuration: Int = 0, // seconds
    val voicePlaying: Boolean = false,
    val voiceProgress: Float = 0f,
    val imageResName: String? = null
)

// ----------------------------------------------------------------------------------
// NOTIFICATION ENTITY REPRESENTATIONS
// ----------------------------------------------------------------------------------
enum class NotificationType {
    LIKE, COMMENT, FOLLOW
}

data class InAppNotification(
    val id: String,
    val type: NotificationType,
    val senderUsername: String,
    val senderAvatarSeed: Int,
    val postTitle: String? = null,
    val commentText: String? = null,
    val timestamp: Long,
    val isRead: Boolean = false
)

