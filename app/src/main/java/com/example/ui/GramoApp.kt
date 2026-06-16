package com.example.ui

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.CommentEntity
import com.example.data.PostEntity
import com.example.data.ProfileEntity
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GramoApp(viewModel: GramoViewModel) {
    val context = LocalContext.current
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val allPosts by viewModel.allPosts.collectAsStateWithLifecycle()
    val filteredPosts by viewModel.filteredPosts.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val stories by viewModel.stories.collectAsStateWithLifecycle()
    val feedPosts by viewModel.feedPosts.collectAsStateWithLifecycle()
    val selectedUserProfileName by viewModel.selectedUserProfileName.collectAsStateWithLifecycle()
    val activeStory by viewModel.activeStory.collectAsStateWithLifecycle()
    val selectedPostDetail by viewModel.selectedPostDetail.collectAsStateWithLifecycle()

    Scaffold(
        bottomBar = {
            if (currentScreen in listOf("feed", "explore", "create", "profile", "notifications")) {
                GramoBottomNavigation(
                    currentScreen = currentScreen,
                    onScreenSelected = { viewModel.currentScreen.value = it }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            // Main views transit nicely using animated content
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                },
                label = "ScreenTransition"
            ) { screen ->
                when (screen) {
                    "feed" -> FeedScreen(
                        viewModel = viewModel,
                        stories = stories,
                        posts = feedPosts,
                        onLikeClicked = { viewModel.toggleLike(it) },
                        onCommentClicked = { viewModel.selectedPostDetail.value = it },
                        onStoryClicked = { viewModel.activeStory.value = it },
                        onAuthorClicked = { author ->
                            viewModel.selectedUserProfileName.value = author
                            viewModel.currentScreen.value = "view_profile"
                        }
                    )
                    "explore" -> ExploreScreen(
                        viewModel = viewModel,
                        posts = filteredPosts,
                        onPostClicked = { viewModel.selectedPostDetail.value = it }
                    )
                    "create" -> CreatePostScreen(
                        viewModel = viewModel
                    )
                    "profile" -> ProfileScreen(
                        viewModel = viewModel,
                        posts = allPosts.filter { it.authorName == profile.username },
                        profile = profile,
                        onPostClicked = { viewModel.selectedPostDetail.value = it }
                    )
                    "view_profile" -> {
                        selectedUserProfileName?.let { targetUsername ->
                            ViewProfileScreen(
                                viewModel = viewModel,
                                username = targetUsername,
                                onBack = { viewModel.currentScreen.value = "feed" },
                                onPostClicked = { viewModel.selectedPostDetail.value = it }
                            )
                        }
                    }
                    "notifications" -> {
                        NotificationsScreen(viewModel = viewModel)
                    }
                    "chat_lobby" -> {
                        ChatLobbyScreen(viewModel = viewModel)
                    }
                    "chat_conversation" -> {
                        ChatConversationScreen(viewModel = viewModel)
                    }
                    "voice_call" -> {
                        VoiceCallScreen(viewModel = viewModel)
                    }
                    "video_call" -> {
                        VideoCallScreen(viewModel = viewModel)
                    }
                }
            }

            // High-fidelity Immersive Story Viewer
            activeStory?.let { story ->
                StoryViewer(
                    post = story,
                    onDismiss = { viewModel.activeStory.value = null }
                )
            }

            // Post Detail & Comments Bottom Sheet Modal overlay
            selectedPostDetail?.let { post ->
                CommentsOverlay(
                    post = post,
                    viewModel = viewModel,
                    onDismiss = { viewModel.selectedPostDetail.value = null }
                )
            }

            // Delightful Slide-in In-App Toast notification banner
            val toastNotification by viewModel.showInAppNotificationToast.collectAsStateWithLifecycle()
            toastNotification?.let { toast ->
                LaunchedEffect(toast.id) {
                    delay(3500)
                    viewModel.showInAppNotificationToast.value = null
                }
                InAppToastBanner(
                    notification = toast,
                    onClick = {
                        viewModel.showInAppNotificationToast.value = null
                        if (toast.type == NotificationType.FOLLOW) {
                            viewModel.selectedUserProfileName.value = toast.senderUsername
                            viewModel.currentScreen.value = "view_profile"
                        } else {
                            viewModel.currentScreen.value = "notifications"
                        }
                    },
                    onDismiss = { viewModel.showInAppNotificationToast.value = null }
                )
            }
        }
    }
}

// Bottom navigation selector
@Composable
fun GramoBottomNavigation(
    currentScreen: String,
    onScreenSelected: (String) -> Unit
) {
    NavigationBar(
        modifier = Modifier
            .testTag("gramo_bottom_nav")
            .border(
                width = 0.5.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            ),
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 0.dp
    ) {
        val items = listOf(
            Triple("feed", Icons.Filled.Home, Icons.Outlined.Home),
            Triple("explore", Icons.Filled.Search, Icons.Outlined.Search),
            Triple("create", Icons.Filled.AddCircle, Icons.Outlined.AddCircle),
            Triple("profile", Icons.Filled.Person, Icons.Outlined.Person)
        )

        items.forEach { (screen, filledIcon, outlinedIcon) ->
            val isSelected = currentScreen == screen
            NavigationBarItem(
                modifier = Modifier.testTag("nav_item_$screen"),
                selected = isSelected,
                onClick = { onScreenSelected(screen) },
                icon = {
                    Icon(
                        imageVector = if (isSelected) filledIcon else outlinedIcon,
                        contentDescription = screen,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                )
            )
        }
    }
}

// Render dynamic user avatar using random seed with distinct gradients
@Composable
fun UserAvatar(
    seed: Int,
    size: Int = 40,
    modifier: Modifier = Modifier,
    hasStoryRing: Boolean = false
) {
    val gradientColors = remember(seed) {
        val list = listOf(
            listOf(HotPink, RadiantGold),
            listOf(CyberPurple, ElectricBlue),
            listOf(DeepCoral, HotPink),
            listOf(ElectricBlue, RadiantGold),
            listOf(Color(0xFF00F5D4), Color(0xFF7B2CBF))
        )
        list[seed % list.size]
    }

    val initials = remember(seed) {
        val uppercase = ('A'..'Z').toList()
        "${uppercase[seed % uppercase.size]}${uppercase[(seed + 3) % uppercase.size]}"
    }

    val boxModifier = if (hasStoryRing) {
        modifier
            .size((size + 8).dp)
            .border(
                width = 2.dp,
                color = MaterialTheme.colorScheme.primary,
                shape = CircleShape
            )
            .padding(4.dp)
    } else {
        modifier.size(size.dp)
    }


    Box(
        modifier = boxModifier
            .clip(CircleShape)
            .background(Brush.radialGradient(gradientColors)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (size / 2.5).sp,
            textAlign = TextAlign.Center
        )
    }
}

// Convert asset naming to resource ID with fallback mechanism
@Composable
fun getPostImagePainter(imageName: String?): androidx.compose.ui.graphics.painter.Painter? {
    if (imageName.isNullOrBlank()) return null
    val context = LocalContext.current
    val resId = remember(imageName) {
        context.resources.getIdentifier(imageName, "drawable", context.packageName)
    }
    return if (resId > 0) painterResource(id = resId) else null
}

// Dynamic gradient background presets for styled visual text posts
fun getGradientByName(name: String?): Brush {
    val colors = when (name) {
        "Slush" -> listOf(Color(0xFFFF0844), Color(0xFFFFB199))
        "Orange" -> listOf(Color(0xFFF27121), Color(0xFFE94057), Color(0xFF8A2387))
        "Ocean" -> listOf(Color(0xFF00C6FF), Color(0xFF0072FF))
        "Purple" -> listOf(Color(0xFF7000FF), Color(0xFFFF007F))
        "Neon" -> listOf(Color(0xFF0575E6), Color(0xFF00F260))
        else -> listOf(Color(0xFF1E293B), Color(0xFF0F172A))
    }
    return Brush.linearGradient(colors)
}

// Filter matrix applicator helper
fun getColorFilterByName(filterName: String): ColorFilter? {
    return when (filterName) {
        "Slush Pink" -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
            1.2f, 0f, 0f, 0f, 30f,
            0f, 0.9f, 0f, 0f, 0f,
            0f, 0f, 1.1f, 0f, 20f,
            0f, 0f, 0f, 1f, 0f
        )))
        "Warm Amber" -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
            1.3f, 0f, 0f, 0f, 25f,
            0f, 1.1f, 0f, 0f, 10f,
            0f, 0f, 0.8f, 0f, -15f,
            0f, 0f, 0f, 1f, 0f
        )))
        "Retro Cyan" -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
            0.8f, 0f, 0f, 0f, -10f,
            0f, 1.2f, 0f, 0f, 20f,
            0f, 0f, 1.3f, 0f, 30f,
            0f, 0f, 0f, 1f, 0f
        )))
        "Noir" -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        else -> null
    }
}

// ----------------------------------------------------------------------------------
// FEED SCREEN
// ----------------------------------------------------------------------------------
@Composable
fun FeedScreen(
    viewModel: GramoViewModel,
    stories: List<PostEntity>,
    posts: List<PostEntity>,
    onLikeClicked: (PostEntity) -> Unit,
    onCommentClicked: (PostEntity) -> Unit,
    onStoryClicked: (PostEntity) -> Unit,
    onAuthorClicked: (String) -> Unit
) {
    val filterMode by viewModel.feedFilterMode.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        // Gramo Header with cursive text & action buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Gramo",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.primary,
                fontFamily = FontFamily.Serif
            )
            Row {
                IconButton(
                    onClick = { viewModel.currentScreen.value = "notifications" },
                    modifier = Modifier.testTag("notifications_header_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = "Notifications",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(
                    onClick = { viewModel.currentScreen.value = "chat_lobby" },
                    modifier = Modifier.testTag("direct_messages_header_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Send,
                        contentDescription = "Direct Messages",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // Horizontal Stories Section
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(stories) { story ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onStoryClicked(story) }
                ) {
                    UserAvatar(
                        seed = story.authorAvatarSeed,
                        size = 62,
                        hasStoryRing = true
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = story.authorName,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(68.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Divider(
            color = MaterialTheme.colorScheme.surfaceVariant,
            thickness = 0.5.dp,
            modifier = Modifier.padding(top = 8.dp)
        )

        // Segment Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(24.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                "all" to "Explore Posts",
                "following" to "Following Feed"
            ).forEach { (mode, label) ->
                val isSelected = filterMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .clickable { viewModel.feedFilterMode.value = mode }
                        .padding(vertical = 8.dp)
                        .testTag("feed_tab_$mode"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Vertical Post Feed
        if (posts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoCamera,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (filterMode == "following") {
                            "You are not following anyone with posts yet.\nDiscover creators on the Explore tab!"
                        } else {
                            "Your feed is empty.\nTap Create to publish!"
                        },
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(posts, key = { it.id }) { post ->
                    PostCard(
                        post = post,
                        onLikeClicked = { onLikeClicked(post) },
                        onCommentClicked = { onCommentClicked(post) },
                        onAuthorClicked = onAuthorClicked
                    )
                }
            }
        }
    }
}

@Composable
fun PostCard(
    post: PostEntity,
    onLikeClicked: () -> Unit,
    onCommentClicked: () -> Unit,
    onAuthorClicked: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                shape = RoundedCornerShape(32.dp)
            )
            .testTag("post_card_${post.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(32.dp)
    ) {
        Column {
            // Card Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onAuthorClicked(post.authorName) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UserAvatar(seed = post.authorAvatarSeed, size = 38)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = post.authorName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    post.location?.let { loc ->
                        Text(
                            text = loc,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Central Image / Graphic Content
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .aspectRatio(1.2f)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                val painter = getPostImagePainter(post.imageResName)
                if (painter != null) {
                    Image(
                        painter = painter,
                        contentDescription = "Post image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        colorFilter = getColorFilterByName(post.filterType)
                    )
                } else {
                    // Styled textured text visual post
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(getGradientByName(post.backgroundGradientName)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(
                                text = "“",
                                color = Color.White.copy(alpha = 0.3f),
                                fontSize = 60.sp,
                                fontFamily = FontFamily.Serif
                            )
                            Text(
                                text = post.caption.take(80) + if (post.caption.length > 80) "..." else "",
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Medium,
                                fontSize = 18.sp,
                                fontFamily = FontFamily.SansSerif
                            )
                        }
                    }
                }

                // If filter is active show filter label briefly
                if (post.filterType != "Original") {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = post.filterType,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Interaction Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onLikeClicked,
                    modifier = Modifier.testTag("like_button_${post.id}")
                ) {
                    Icon(
                        imageVector = if (post.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (post.isLiked) EditorialLove else MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(onClick = onCommentClicked) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comment",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = {}) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = {}) {
                    Icon(
                        imageVector = Icons.Outlined.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Likes count & caption
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${post.likesCount} likes",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row {
                    Text(
                        text = "${post.authorName} ",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = post.caption,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!post.taggedUsers.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.People,
                            contentDescription = "Tagged Users",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Tagged: ",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val tagsList = post.taggedUsers.split(Regex("[,;\\s]+")).filter { it.isNotBlank() }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            tagsList.forEach { tagRaw ->
                                val cleanTag = tagRaw.trim().removePrefix("@")
                                Text(
                                    text = "@$cleanTag",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clickable { onAuthorClicked(cleanTag) }
                                        .testTag("tagged_user_$cleanTag")
                                )
                            }
                        }
                    }
                }

                // Comment click trigger label
                Text(
                    text = "View comments...",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .clickable { onCommentClicked() }
                )
            }
        }
    }
}

// ----------------------------------------------------------------------------------
// EXPLORE SCREEN WITH ASYMMETRICAL GRID
// ----------------------------------------------------------------------------------
@Composable
fun ExploreScreen(
    viewModel: GramoViewModel,
    posts: List<PostEntity>,
    onPostClicked: (PostEntity) -> Unit
) {
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        // Gramo styling search input
        OutlinedTextField(
            value = query,
            onValueChange = { viewModel.searchQuery.value = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("explore_search_bar"),
            placeholder = { Text("Search captions, authors, tags...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.searchQuery.value = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            },
            shape = RoundedCornerShape(24.dp),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
            )
        )

        // Categories Row
        val categories = listOf("All", "Travel", "Nature", "Fashion", "Art")
        var selectedCategory by remember { mutableStateOf("All") }
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { category ->
                val active = selectedCategory == category
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .clickable {
                            selectedCategory = category
                            viewModel.searchQuery.value = if (category == "All") "" else category
                        }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = category,
                        color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Asymmetric visual grid for exploration
        if (posts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No trending matches found.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(posts) { post ->
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onPostClicked(post) }
                    ) {
                        val painter = getPostImagePainter(post.imageResName)
                        if (painter != null) {
                            Image(
                                painter = painter,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                colorFilter = getColorFilterByName(post.filterType)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(getGradientByName(post.backgroundGradientName)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = post.caption.take(20) + "...",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(4.dp)
                                )
                            }
                        }

                        // Hot indicators overlay on explore grid
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))))
                                .padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "${post.likesCount}",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------------
// CREATE POST BUILDER
// ----------------------------------------------------------------------------------
@Composable
fun CreatePostScreen(viewModel: GramoViewModel) {
    val caption by viewModel.newPostCaption.collectAsStateWithLifecycle()
    val location by viewModel.newPostLocation.collectAsStateWithLifecycle()
    val activeImage by viewModel.newPostImageRes.collectAsStateWithLifecycle()
    val activeFilter by viewModel.newPostFilter.collectAsStateWithLifecycle()
    val activeGradient by viewModel.newPostGradient.collectAsStateWithLifecycle()

    val options = listOf(
        Triple("Urban Cyberpunk", "img_feed_travel_1781632206577", false),
        Triple("Seaside Palm", "img_feed_nature_1781632280970", false),
        Triple("Street Fashion", "img_feed_fashion_1781632296185", false),
        Triple("Abstract Curves", "img_feed_art_1781632311803", false),
        Triple("Slush Pink Text", "Slush", true),
        Triple("Sunset Orange Text", "Orange", true),
        Triple("Ocean Depth Text", "Ocean", true),
        Triple("Hyper Neon Text", "Neon", true)
    )

    val cameraFilters = listOf("Original", "Slush Pink", "Warm Amber", "Retro Cyan", "Noir")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "New Post",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Live preview box
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.3f)
                    .shadow(12.dp, RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (activeGradient != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(getGradientByName(activeGradient)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = caption.ifBlank { "Live Caption Preview..." },
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        val painter = getPostImagePainter(activeImage)
                        if (painter != null) {
                            Image(
                                painter = painter,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                colorFilter = getColorFilterByName(activeFilter)
                            )
                        }
                    }
                }
            }
        }

        // Selected Template picker
        item {
            Column {
                Text(
                    text = "Select Media Template",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(options) { (label, value, isGrad) ->
                        val selected = if (isGrad) activeGradient == value else (activeGradient == null && activeImage == value)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    width = 2.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable {
                                    if (isGrad) {
                                        viewModel.newPostGradient.value = value
                                        viewModel.newPostImageRes.value = null
                                    } else {
                                        viewModel.newPostGradient.value = null
                                        viewModel.newPostImageRes.value = value
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Camera Filters Slider (Only if it's an image post!)
        if (activeGradient == null) {
            item {
                Column {
                    Text(
                        text = "Camera Filter Effect",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(cameraFilters) { filter ->
                            val selected = activeFilter == filter
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { viewModel.newPostFilter.value = filter }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = filter,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Caption text fields
        item {
            OutlinedTextField(
                value = caption,
                onValueChange = { viewModel.newPostCaption.value = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("caption_input"),
                label = { Text("Caption writeup...") },
                placeholder = { Text("What is on your mind? #aesthetic #lifestyle") },
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                )
            )
        }

        // Location text field
        item {
            OutlinedTextField(
                value = location,
                onValueChange = { viewModel.newPostLocation.value = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("location_input"),
                label = { Text("Add Location Tag (Optional)") },
                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                )
            )
        }

        // Tagged Users text field
        item {
            val taggedUsers by viewModel.newPostTaggedUsers.collectAsStateWithLifecycle()
            OutlinedTextField(
                value = taggedUsers,
                onValueChange = { viewModel.newPostTaggedUsers.value = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tag_users_input"),
                label = { Text("Tag Creators (Optional)") },
                placeholder = { Text("e.g. sienna_designs, neon_nomad") },
                leadingIcon = { Icon(Icons.Default.People, contentDescription = null) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                )
            )
        }

        // Publish Button
        item {
            Button(
                onClick = { viewModel.publishPost() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("share_post_button"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Send, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Share to Gramo",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ----------------------------------------------------------------------------------
// PROFILE SCREEN
// ----------------------------------------------------------------------------------
@Composable
fun ProfileScreen(
    viewModel: GramoViewModel,
    posts: List<PostEntity>,
    profile: ProfileEntity,
    onPostClicked: (PostEntity) -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showConnectionDialogType by remember { mutableStateOf<String?>(null) }
    val follows by viewModel.allFollowsState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Top row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = profile.username,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            IconButton(onClick = { showEditDialog = true }) {
                Icon(Icons.Default.Settings, contentDescription = "Edit Profile")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Profile details Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(seed = profile.avatarSeed, size = 76, hasStoryRing = true)
            Spacer(modifier = Modifier.width(28.dp))

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ProfileStat(count = posts.size.toString(), label = "Posts")
                ProfileStat(count = getFollowersList("pixel_stylist", follows).size.toString(), label = "Followers") {
                    showConnectionDialogType = "followers"
                }
                ProfileStat(count = follows.size.toString(), label = "Following") {
                    showConnectionDialogType = "following"
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Display Name & Bio
        Text(
            text = profile.displayName,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = profile.bio,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(vertical = 4.dp),
            lineHeight = 18.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Edit button
        Button(
            onClick = { showEditDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_profile_button"),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text("Edit Profile Details", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Divider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 0.5.dp)

        Spacer(modifier = Modifier.height(8.dp))

        // Personal post grid
        if (posts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No private posts yet.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(posts) { post ->
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onPostClicked(post) }
                    ) {
                        val painter = getPostImagePainter(post.imageResName)
                        if (painter != null) {
                            Image(
                                painter = painter,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                colorFilter = getColorFilterByName(post.filterType)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(getGradientByName(post.backgroundGradientName)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = post.caption.take(15) + "...",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Edit Profile Dialog
    if (showEditDialog) {
        var usernameInput by remember { mutableStateOf(profile.username) }
        var displayNameInput by remember { mutableStateOf(profile.displayName) }
        var bioInput by remember { mutableStateOf(profile.bio) }
        var seedInput by remember { mutableStateOf(profile.avatarSeed) }

        Dialog(onDismissRequest = { showEditDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .testTag("edit_profile_dialog"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Edit Profile Info",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { usernameInput = it },
                        label = { Text("Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = displayNameInput,
                        onValueChange = { displayNameInput = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = bioInput,
                        onValueChange = { bioInput = it },
                        label = { Text("Profile Bio") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Style Theme Seed: $seedInput", fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilledIconButton(
                                onClick = { seedInput = (seedInput - 5).coerceAtLeast(1) },
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Text("-")
                            }
                            FilledIconButton(
                                onClick = { seedInput = (seedInput + 5).coerceAtMost(999) },
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Text("+")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showEditDialog = false }) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                viewModel.updateProfileInfo(usernameInput, displayNameInput, bioInput, seedInput)
                                showEditDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Save info")
                        }
                    }
                }
            }
        }
    }

    if (showConnectionDialogType != null) {
        val title = if (showConnectionDialogType == "followers") "Followers" else "Following"
        val usernamesList = if (showConnectionDialogType == "followers") {
            getFollowersList("pixel_stylist", follows)
        } else {
            getFollowingList("pixel_stylist", follows)
        }
        
        ConnectionsDialog(
            title = title,
            usernames = usernamesList,
            currentFollows = follows,
            onDismiss = { showConnectionDialogType = null },
            onUserClick = { clickedUser ->
                showConnectionDialogType = null
                if (clickedUser.equals("pixel_stylist", ignoreCase = true)) {
                    viewModel.currentScreen.value = "profile"
                } else {
                    viewModel.selectedUserProfileName.value = clickedUser
                    viewModel.currentScreen.value = "view_profile"
                }
            },
            onToggleFollow = { targetUser ->
                viewModel.toggleFollowUser(targetUser)
            }
        )
    }
}

@Composable
fun ProfileStat(count: String, label: String, onClick: (() -> Unit)? = null) {
    val modifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(vertical = 4.dp).testTag("profile_stat_$label")
    ) {
        Text(text = count, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ViewProfileScreen(
    viewModel: GramoViewModel,
    username: String,
    onBack: () -> Unit,
    onPostClicked: (PostEntity) -> Unit
) {
    val posts by viewModel.selectedUserPosts.collectAsStateWithLifecycle()
    val follows by viewModel.allFollowsState.collectAsStateWithLifecycle()
    
    val isFollowing = remember(follows, username) {
        follows.any { it.followedUsername.equals(username, ignoreCase = true) }
    }
    
    val displayName = when (username.lowercase()) {
        "neon_nomad" -> "Neon Nomad"
        "sienna_designs" -> "Sienna Designs"
        "kai.streetwear" -> "Kai Streetwear"
        "nature_zen" -> "Nature Zen"
        else -> username.replaceFirstChar { it.uppercase() }
    }
    
    val bio = when (username.lowercase()) {
        "neon_nomad" -> "Rainy Shibuya neon nights. Reflecting on a futuristic city skyline from the coffee shop alley. 🌧️☕✨\n#cyberpunk #tokyo"
        "sienna_designs" -> "Clean geometric arcs and pastels. Today's mood is soft, curves and quiet gallery walks. 🌸🎨🏛️\n#minimalist #abstract"
        "kai.streetwear" -> "High contrast, drop shoulders, cold concrete. Streetwear dropped winter aesthetic. ⛓️👕💨\n#streetstyle #ootd"
        "nature_zen" -> "A quiet sunset escape on empty shores. Warm trade winds and palm leaves swaying silently. 🌴🌅🍃\n#sunset #paradise"
        else -> "Gramo creative explorer. Sharing visual moments and design studies with the community. ✨🎨📸"
    }
    
    val avatarSeed = when (username.lowercase()) {
        "neon_nomad" -> 12
        "sienna_designs" -> 75
        "kai.streetwear" -> 56
        "nature_zen" -> 89
        else -> username.hashCode().coerceAtLeast(1) % 100
    }
    
    val baseFollowers = when (username.lowercase()) {
        "neon_nomad" -> 1248
        "sienna_designs" -> 895
        "kai.streetwear" -> 412
        "nature_zen" -> 2106
        else -> 108
    }
    
    val baseFollowing = when (username.lowercase()) {
        "neon_nomad" -> 351
        "sienna_designs" -> 210
        "kai.streetwear" -> 98
        "nature_zen" -> 472
        else -> 79
    }
    
    val followersCount = if (isFollowing) baseFollowers + 1 else baseFollowers
    var showConnectionDialogType by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Top Back Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("profile_back_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = username,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                fontFamily = FontFamily.Serif
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Profile details Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(seed = avatarSeed, size = 76, hasStoryRing = true)
            Spacer(modifier = Modifier.width(28.dp))

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ProfileStat(count = posts.size.toString(), label = "Posts")
                ProfileStat(count = followersCount.toString(), label = "Followers") {
                    showConnectionDialogType = "followers"
                }
                ProfileStat(count = baseFollowing.toString(), label = "Following") {
                    showConnectionDialogType = "following"
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Display Name & Bio
        Text(
            text = displayName,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = bio,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(vertical = 4.dp),
            lineHeight = 18.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Follow / Unfollow custom Button
        Button(
            onClick = { viewModel.toggleFollowUser(username) },
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("follow_toggle_button_${username}"),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isFollowing) {
                    MaterialTheme.colorScheme.surfaceVariant
                } else {
                    MaterialTheme.colorScheme.primary
                }
            ),
            shape = RoundedCornerShape(24.dp),
            border = if (isFollowing) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)) else null
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isFollowing) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Following",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Follow",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), thickness = 1.dp)

        Spacer(modifier = Modifier.height(12.dp))

        // Grid of user's posts
        if (posts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No posts from this creator.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(posts) { post ->
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPostClicked(post) }
                            .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                    ) {
                        val painter = getPostImagePainter(post.imageResName)
                        if (painter != null) {
                            Image(
                                painter = painter,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                colorFilter = getColorFilterByName(post.filterType)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(getGradientByName(post.backgroundGradientName)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = post.caption.take(15) + "...",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(4.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConnectionDialogType != null) {
        val title = if (showConnectionDialogType == "followers") "Followers" else "Following"
        val usernamesList = if (showConnectionDialogType == "followers") {
            getFollowersList(username, follows)
        } else {
            getFollowingList(username, follows)
        }
        
        ConnectionsDialog(
            title = title,
            usernames = usernamesList,
            currentFollows = follows,
            onDismiss = { showConnectionDialogType = null },
            onUserClick = { clickedUser ->
                showConnectionDialogType = null
                if (clickedUser.equals("pixel_stylist", ignoreCase = true)) {
                    viewModel.currentScreen.value = "profile"
                } else {
                    viewModel.selectedUserProfileName.value = clickedUser
                    viewModel.currentScreen.value = "view_profile"
                }
            },
            onToggleFollow = { targetUser ->
                viewModel.toggleFollowUser(targetUser)
            }
        )
    }
}

// ----------------------------------------------------------------------------------
// IMMERSIVE FULL-SCREEN STORIES OVERLAY
// ----------------------------------------------------------------------------------
@Composable
fun StoryViewer(
    post: PostEntity,
    onDismiss: () -> Unit
) {
    var progress by remember { mutableStateOf(0f) }

    LaunchedEffect(post) {
        val duration = 4000
        val intervals = 100
        val step = 1f / intervals
        for (i in 1..intervals) {
            delay((duration / intervals).toLong())
            progress = i * step
        }
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // Underlay image
            val painter = getPostImagePainter(post.imageResName)
            if (painter != null) {
                Image(
                    painter = painter,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    colorFilter = getColorFilterByName(post.filterType)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(getGradientByName(post.backgroundGradientName)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = post.caption,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(32.dp)
                    )
                }
            }

            // High contrast status overlays
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // Horizontal Story Progress Bar
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = EditorialLove,
                    trackColor = Color.White.copy(alpha = 0.3f),

                )

                Spacer(modifier = Modifier.height(12.dp))

                // Author Details
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatar(seed = post.authorAvatarSeed, size = 34)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = post.authorName,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = post.location ?: "Active",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
            }

            // Bottom Story Actions
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))))
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                Text(
                    text = post.caption,
                    color = Color.White,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ----------------------------------------------------------------------------------
// POST COMMENTS & DETAILS SLIDE-UP BOTTOM SHEET SCREEN
// ----------------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsOverlay(
    post: PostEntity,
    viewModel: GramoViewModel,
    onDismiss: () -> Unit
) {
    val comments by viewModel.commentsForSelectedPost.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    var commentInput by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.7f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            // Slides up from the bottom!
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.82f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* Do nothing to prevent dismissal when tapping sheet */ }
                    .testTag("comments_bottom_sheet"),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Grabber / Head indicator
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 10.dp)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                    )

                    // Title Header with details
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Comments",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 0.5.dp)

                    // Scrollable area for Caption & Comments
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        // Header item is the post caption itself
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                UserAvatar(seed = post.authorAvatarSeed, size = 36)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Row {
                                        Text(
                                            text = post.authorName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Author",
                                            fontSize = 9.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .background(
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                                    RoundedCornerShape(4.dp)
                                                )
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = post.caption,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Divider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 0.5.dp)
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        // List of user comments
                        if (comments.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No comments yet.\nBe the first to share your thoughts!",
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        } else {
                            items(comments) { comment ->
                                CommentItemRow(
                                    comment = comment,
                                    onAuthorClicked = { author ->
                                        // Close and open profile
                                        viewModel.selectedUserProfileName.value = author
                                        viewModel.currentScreen.value = "view_profile"
                                        viewModel.selectedPostDetail.value = null
                                    }
                                )
                            }
                        }
                    }

                    // Input Write Comment Bar (Locks to bottom)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatar(seed = profile.avatarSeed, size = 34)
                        Spacer(modifier = Modifier.width(10.dp))
                        OutlinedTextField(
                            value = commentInput,
                            onValueChange = { commentInput = it },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("comment_input_field"),
                            placeholder = { Text("Comment as ${profile.username}...", fontSize = 13.sp) },
                            singleLine = true,
                            shape = CircleShape,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                if (commentInput.isNotBlank()) {
                                    viewModel.submitComment(post.id, commentInput, profile.username)
                                    commentInput = ""
                                    keyboardController?.hide()
                                }
                            }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = {
                                if (commentInput.isNotBlank()) {
                                    viewModel.submitComment(post.id, commentInput, profile.username)
                                    commentInput = ""
                                    keyboardController?.hide()
                                }
                            },
                            modifier = Modifier.testTag("submit_comment_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Submit Comment",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CommentItemRow(comment: CommentEntity, onAuthorClicked: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAuthorClicked(comment.commenterName) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        UserAvatar(seed = comment.commenterAvatarSeed, size = 32)
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = comment.commenterName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(8.dp))
                // Convert timestamp to simple minutes ago format
                val minsAgo = ((System.currentTimeMillis() - comment.timestamp) / 60000).coerceAtLeast(1)
                val timeLabel = if (minsAgo < 60) "${minsAgo}m" else "${minsAgo / 60}h"
                Text(
                    text = timeLabel,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = comment.commentText,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

// ----------------------------------------------------------------------------------
// HELPERS AND DIALOGS FOR FOLLOWERS & FOLLOWING
// ----------------------------------------------------------------------------------

fun getMemberDetails(username: String): Pair<String, Int> {
    return when (username.lowercase().trim()) {
        "neon_nomad" -> "Neon Nomad" to 12
        "sienna_designs" -> "Sienna Designs" to 75
        "kai.streetwear" -> "Kai Streetwear" to 56
        "nature_zen" -> "Nature Zen" to 89
        "pixel_stylist" -> "Sienna Stone" to 75
        "cyber_shane" -> "Shane Cyber" to 8
        "wanderlust_jen" -> "Jennifer Wander" to 3
        "echo_mind" -> "Echo Mind" to 44
        else -> username.replaceFirstChar { it.uppercase() } to (username.hashCode().coerceAtLeast(1) % 100)
    }
}

fun getFollowersList(username: String, currentFollows: List<com.example.data.FollowEntity>): List<String> {
    return when (username.lowercase().trim()) {
        "pixel_stylist" -> listOf("neon_nomad", "kai.streetwear", "cyber_shane", "nature_zen")
        "neon_nomad" -> {
            val list = mutableListOf("sienna_designs", "nature_zen")
            if (currentFollows.any { it.followedUsername.lowercase().trim() == "neon_nomad" }) {
                list.add(0, "pixel_stylist")
            }
            list
        }
        "sienna_designs" -> {
            val list = mutableListOf("neon_nomad", "kai.streetwear")
            if (currentFollows.any { it.followedUsername.lowercase().trim() == "sienna_designs" }) {
                list.add(0, "pixel_stylist")
            }
            list
        }
        "kai.streetwear" -> {
            val list = mutableListOf("cyber_shane", "nature_zen")
            if (currentFollows.any { it.followedUsername.lowercase().trim() == "kai.streetwear" }) {
                list.add(0, "pixel_stylist")
            }
            list
        }
        "nature_zen" -> {
            val list = mutableListOf("neon_nomad", "sienna_designs", "wanderlust_jen")
            if (currentFollows.any { it.followedUsername.lowercase().trim() == "nature_zen" }) {
                list.add(0, "pixel_stylist")
            }
            list
        }
        else -> {
            val list = mutableListOf<String>()
            if (currentFollows.any { it.followedUsername.lowercase().trim() == username.lowercase().trim() }) {
                list.add("pixel_stylist")
            }
            list
        }
    }
}

fun getFollowingList(username: String, currentFollows: List<com.example.data.FollowEntity>): List<String> {
    return when (username.lowercase().trim()) {
        "pixel_stylist" -> currentFollows.map { it.followedUsername }
        "neon_nomad" -> listOf("sienna_designs", "nature_zen", "pixel_stylist")
        "sienna_designs" -> listOf("pixel_stylist", "nature_zen", "neon_nomad")
        "kai.streetwear" -> listOf("pixel_stylist", "nature_zen")
        "nature_zen" -> listOf("neon_nomad", "sienna_designs", "kai.streetwear")
        else -> listOf("pixel_stylist")
    }
}

@Composable
fun ConnectionsDialog(
    title: String,
    usernames: List<String>,
    currentFollows: List<com.example.data.FollowEntity>,
    onDismiss: () -> Unit,
    onUserClick: (String) -> Unit,
    onToggleFollow: (String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.65f)
                .testTag("connections_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = FontFamily.Serif
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_connections_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (usernames.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No users found in this list.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(usernames) { username ->
                            val cleanUser = username.trim()
                            val (displayName, avatarSeed) = getMemberDetails(cleanUser)
                            val isFollowing = currentFollows.any { it.followedUsername.equals(cleanUser, ignoreCase = true) }
                            
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { 
                                        onUserClick(cleanUser)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(seed = avatarSeed, size = 44)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "@$cleanUser",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = displayName,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                
                                if (!cleanUser.equals("pixel_stylist", ignoreCase = true)) {
                                    Button(
                                        onClick = { onToggleFollow(cleanUser) },
                                        modifier = Modifier
                                            .height(32.dp)
                                            .testTag("connection_follow_toggle_$cleanUser"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isFollowing) {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Text(
                                            text = if (isFollowing) "Following" else "Follow",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isFollowing) MaterialTheme.colorScheme.onSurfaceVariant else Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------------
// IN-APP NOTIFICATION TOAST BANNER SCREEN
// ----------------------------------------------------------------------------------
@Composable
fun InAppToastBanner(
    notification: InAppNotification,
    onClick: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .clickable { onClick() }
                .testTag("in_app_toast_banner"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.inverseOnSurface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UserAvatar(seed = notification.senderAvatarSeed, size = 40)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val actionText = when (notification.type) {
                        NotificationType.LIKE -> "liked your post"
                        NotificationType.COMMENT -> "commented: \"${notification.commentText ?: ""}\""
                        NotificationType.FOLLOW -> "started following you"
                    }
                    Text(
                        text = androidx.compose.ui.text.buildAnnotatedString {
                            append("@${notification.senderUsername} ")
                            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold))
                            append(actionText)
                            pop()
                        },
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.inverseSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss",
                        tint = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------------
// NOTIFICATION CENTER SCREEN
// ----------------------------------------------------------------------------------
@Composable
fun NotificationsScreen(viewModel: GramoViewModel) {
    val notifications by viewModel.inAppNotifications.collectAsStateWithLifecycle()
    val autoSim by viewModel.autoSimulationEnabled.collectAsStateWithLifecycle()
    val allPosts by viewModel.allPosts.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { viewModel.currentScreen.value = "feed" }) {
                    Icon(
                        imageVector = Icons.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Notification Center",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (notifications.isNotEmpty()) {
                TextButton(onClick = { viewModel.clearAllNotifications() }) {
                    Text("Clear All", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        // Simulation Controller Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Interactive Simulation Engine",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Test instant system & push notifications!",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                    Switch(
                        checked = autoSim,
                        onCheckedChange = { viewModel.autoSimulationEnabled.value = it },
                        modifier = Modifier.testTag("auto_simulation_switch")
                    )
                }
                
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Tap to simulate instant real-time interactions:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.triggerSimulatedNotificationAction(NotificationType.LIKE) },
                        modifier = Modifier.weight(1f).height(36.dp),
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Filled.Favorite, contentDescription = "Like", modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Like", fontSize = 11.sp)
                    }
                    Button(
                        onClick = { viewModel.triggerSimulatedNotificationAction(NotificationType.COMMENT) },
                        modifier = Modifier.weight(1f).height(36.dp),
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(Icons.Filled.Email, contentDescription = "Comment", modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Comment", fontSize = 11.sp)
                    }
                    Button(
                        onClick = { viewModel.triggerSimulatedNotificationAction(NotificationType.FOLLOW) },
                        modifier = Modifier.weight(1f).height(36.dp),
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                    ) {
                        Icon(Icons.Filled.Person, contentDescription = "Follow", modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Follow", fontSize = 11.sp)
                    }
                }
            }
        }

        // Notifications List
        if (notifications.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = "No notifications",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No activities yet",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    )
                    Text(
                        text = "Use the simulation engine above to trigger one!",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 4.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(notifications) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                // If follow type, go to view profile
                                if (item.type == NotificationType.FOLLOW) {
                                    viewModel.selectedUserProfileName.value = item.senderUsername
                                    viewModel.currentScreen.value = "view_profile"
                                } else {
                                    // Match a post to showcase bottom-sheet comments
                                    val matchedPost = allPosts.firstOrNull { it.authorName == "pixel_stylist" } 
                                        ?: allPosts.firstOrNull()
                                    matchedPost?.let {
                                        viewModel.selectedPostDetail.value = it
                                    }
                                }
                            },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(seed = item.senderAvatarSeed, size = 46)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                val textAnnotated = androidx.compose.ui.text.buildAnnotatedString {
                                    pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold))
                                    append("@${item.senderUsername}")
                                    pop()
                                    append(" ")
                                    when (item.type) {
                                        NotificationType.LIKE -> append("liked your photo: \"${item.postTitle}\"")
                                        NotificationType.COMMENT -> {
                                            append("commented: \"")
                                            pushStyle(androidx.compose.ui.text.SpanStyle(fontStyle = FontStyle.Italic))
                                            append(item.commentText ?: "")
                                            pop()
                                            append("\"")
                                        }
                                        NotificationType.FOLLOW -> append("started following you on Gramo!")
                                    }
                                }
                                Text(
                                    text = textAnnotated,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 18.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                // Time ago helper
                                Text(
                                    text = formatNotificationTime(item.timestamp),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            // Small decorative icon indicator
                            Icon(
                                imageVector = when (item.type) {
                                    NotificationType.LIKE -> Icons.Filled.Favorite
                                    NotificationType.COMMENT -> Icons.Filled.Email
                                    NotificationType.FOLLOW -> Icons.Filled.CheckCircle
                                },
                                contentDescription = null,
                                tint = when (item.type) {
                                    NotificationType.LIKE -> Color.Red
                                    NotificationType.COMMENT -> MaterialTheme.colorScheme.secondary
                                    NotificationType.FOLLOW -> MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

fun formatNotificationTime(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    if (diff < 60000) return "Just now"
    val mins = diff / 60000
    if (mins < 60) return "$mins m ago"
    val hours = mins / 60
    if (hours < 24) return "$hours h ago"
    val days = hours / 24
    return "$days d ago"
}

// ----------------------------------------------------------------------------------
// DIRECT MESSAGES LOBBY SCREEN
// ----------------------------------------------------------------------------------
@Composable
fun ChatLobbyScreen(viewModel: GramoViewModel) {
    val directMessages by viewModel.allMessages.collectAsStateWithLifecycle()
    var searchChatQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(0) } // 0 for Messages, 1 for Calls
    
    // Hardcoded active contact list to DM
    val creators = listOf(
        Triple("neon_nomad", 12, "Neon Nomad"),
        Triple("sienna_designs", 75, "Sienna Designs"),
        Triple("kai.streetwear", 56, "Kai Streetwear"),
        Triple("nature_zen", 89, "Nature Zen")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // DM top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.currentScreen.value = "feed" }) {
                Icon(
                    imageVector = Icons.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "pixel_stylist",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Direct Messages",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            }
            IconButton(onClick = { 
                // Easily simulate receiving an incoming voice/video call!
                val randomOpponent = creators.random().first
                viewModel.receiveIncomingCall(randomOpponent, isVideo = (0..1).random() == 0)
            }) {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = "Simulate Call",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Segmented Tabs Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { selectedTab = 0 },
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .testTag("tab_messages"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    contentColor = if (selectedTab == 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Email, 
                    contentDescription = null, 
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Messages", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = { selectedTab = 1 },
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .testTag("tab_calls"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedTab == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    contentColor = if (selectedTab == 1) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Call, 
                    contentDescription = null, 
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                val logList by viewModel.allCallLogs.collectAsStateWithLifecycle()
                val unreadText = if (logList.isNotEmpty()) " (${logList.size})" else ""
                Text("Calls Hub$unreadText", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (selectedTab == 0) {
            // Search Bar
            OutlinedTextField(
                value = searchChatQuery,
                onValueChange = { searchChatQuery = it },
                placeholder = { Text("Search messages...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(24.dp),
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Horizontal online active creators drawer
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(creators) { (username, seed, name) ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            viewModel.activeChatUser.value = username
                            viewModel.currentScreen.value = "chat_conversation"
                        }
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            UserAvatar(seed = seed, size = 52)
                            // Active status green ring/dot
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.background)
                                    .padding(2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(Color(0xFF4CAF50))
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = username.take(8) + if (username.length > 8) ".." else "",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                modifier = Modifier.padding(vertical = 12.dp)
            )

            // Threads list
            val filteredCreators = creators.filter { 
                it.first.contains(searchChatQuery, ignoreCase = true) || 
                it.third.contains(searchChatQuery, ignoreCase = true) 
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(filteredCreators) { (username, seed, fullName) ->
                    // Find latest message between search user and pixel_stylist
                    val threadMsgs = directMessages.filter {
                        (it.senderName.equals(username, ignoreCase = true) && it.recipientName.equals("pixel_stylist", ignoreCase = true)) ||
                        (it.senderName.equals("pixel_stylist", ignoreCase = true) && it.recipientName.equals(username, ignoreCase = true))
                    }.sortedBy { it.timestamp }
                    
                    val lastMsg = threadMsgs.lastOrNull()
                    val lastMsgText = lastMsg?.text ?: "No messages yet. Send a greeting! 👋"
                    val lastMsgTime = lastMsg?.timestamp?.let { formatNotificationTime(it) } ?: ""

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.activeChatUser.value = username
                                viewModel.currentScreen.value = "chat_conversation"
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            UserAvatar(seed = seed, size = 56)
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.background)
                                    .padding(2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(Color(0xFF4CAF50))
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = fullName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = lastMsgText,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (lastMsgTime.isNotBlank()) {
                                    Text(
                                        text = " • $lastMsgTime",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
                                    )
                                }
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f)
                        )
                    }
                }
            }
        } else {
            // CALL LOGS VIEW
            val callLogs by viewModel.allCallLogs.collectAsStateWithLifecycle()
            
            if (callLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f),
                            modifier = Modifier.size(72.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No call history yet",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "Tap the Call icon on top to simulate incoming calls, or call the creators directly!",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Calls",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = { viewModel.clearLogs() }) {
                        Text("Clear All", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
                
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(callLogs) { log ->
                        val (displayName, avatarSeed) = getMemberDetails(log.opponentUsername)
                        
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(seed = avatarSeed, size = 52)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    // Status color & description
                                    val statusColor = when (log.duration) {
                                        "Missed", "Declined" -> Color(0xFFE53935)
                                        else -> if (log.isIncoming) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(statusColor)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = buildString {
                                            append(if (log.isIncoming) "Incoming" else "Outgoing")
                                            append(" • ")
                                            append(if (log.isVideo) "Video" else "Voice")
                                            if (log.duration != "Missed" && log.duration != "Declined" && log.duration != "No Answer") {
                                                append(" (${log.duration})")
                                            } else {
                                                append(" - ")
                                                append(log.duration)
                                            }
                                        },
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                // Format date time
                                Text(
                                    text = formatNotificationTime(log.timestamp),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
                                )
                            }
                            
                            // Callback action: Voice call or Video call back
                            IconButton(
                                onClick = { viewModel.initiateCall(log.opponentUsername, log.isVideo) },
                                modifier = Modifier.testTag("call_back_${log.opponentUsername}")
                            ) {
                                Icon(
                                    imageVector = if (log.isVideo) Icons.Default.Videocam else Icons.Default.Call,
                                    contentDescription = "Call Back",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f),
                            modifier = Modifier.padding(start = 82.dp)
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------------
// DIRECT MESSAGES CONVERSATION SCREEN
// ----------------------------------------------------------------------------------
@Composable
fun ChatConversationScreen(viewModel: GramoViewModel) {
    val activeChatUser by viewModel.activeChatUser.collectAsStateWithLifecycle()
    val chatMessages by viewModel.activeChatMessages.collectAsStateWithLifecycle()
    var inputMsgText by remember { mutableStateOf("") }
    
    val opponentName = activeChatUser ?: "Unknown"
    val (displayName, avatarSeed) = getMemberDetails(opponentName)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Conversation Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.currentScreen.value = "chat_lobby" }) {
                Icon(
                    imageVector = Icons.Filled.ArrowBack,
                    contentDescription = "Inbox",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Row(
                modifier = Modifier.weight(1f).clickable {
                    viewModel.selectedUserProfileName.value = opponentName
                    viewModel.currentScreen.value = "view_profile"
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                UserAvatar(seed = avatarSeed, size = 36)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = displayName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Active now",
                        fontSize = 10.sp,
                        color = Color(0xFF4CAF50)
                    )
                }
            }
            // Instagram Action Calls
            IconButton(onClick = { viewModel.initiateCall(opponentName, isVideo = false) }) {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = "Voice Call",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            IconButton(onClick = { viewModel.initiateCall(opponentName, isVideo = true) }) {
                Icon(
                    imageVector = Icons.Default.Videocam,
                    contentDescription = "Video Call",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))

        // Chats lists
        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(chatMessages) { msg ->
                val isSelf = msg.senderName.equals("pixel_stylist", ignoreCase = true)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isSelf) Alignment.End else Alignment.Start
                ) {
                    if (msg.imageResName != null) {
                        Card(
                            modifier = Modifier
                                .widthIn(max = 240.dp)
                                .padding(start = if (isSelf) 40.dp else 0.dp, end = if (isSelf) 0.dp else 40.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            AsyncImage(
                                model = "https://picsum.photos/seed/${msg.id}/300/200", // Dynamically populated elegant picsum image
                                contentDescription = "Shared photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                            )
                        }
                    } else if (msg.isVoiceMessage) {
                        Card(
                            modifier = Modifier
                                .widthIn(max = 240.dp)
                                .padding(start = if (isSelf) 40.dp else 0.dp, end = if (isSelf) 0.dp else 40.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelf) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val playIcon = if (msg.voicePlaying) Icons.Filled.Close else Icons.Filled.PlayArrow
                                IconButton(
                                    onClick = { viewModel.playVoiceNote(msg.id) },
                                    modifier = Modifier.size(28.dp).background(Color.White.copy(alpha = 0.2f), CircleShape)
                                ) {
                                    Icon(
                                        imageVector = playIcon,
                                        contentDescription = "Play voice note",
                                        tint = if (isSelf) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    // Simulated active Waveform playing indicator!
                                    Box(
                                        modifier = Modifier.width(100.dp).height(12.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().height(2.dp).background(
                                                color = (if (isSelf) Color.White else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.3f)
                                            )
                                        )
                                        Box(
                                            modifier = Modifier.fillMaxWidth(msg.voiceProgress).height(2.dp).background(
                                                color = if (isSelf) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                        // Simple wave peaks block
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            (1..12).forEach { _ ->
                                                val h = (4..12).random().dp
                                                Box(
                                                    modifier = Modifier
                                                        .width(2.dp)
                                                        .height(h)
                                                        .background(if (isSelf) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${msg.voiceDuration}s voice note",
                                        fontSize = 9.sp,
                                        color = (if (isSelf) Color.White else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    } else {
                        // Plain text Message text bubble
                        Card(
                            modifier = Modifier
                                .widthIn(max = 280.dp)
                                .padding(start = if (isSelf) 40.dp else 0.dp, end = if (isSelf) 0.dp else 40.dp),
                            shape = RoundedCornerShape(
                                topStart = 16.dp, 
                                topEnd = 16.dp,
                                bottomStart = if (isSelf) 16.dp else 4.dp,
                                bottomEnd = if (isSelf) 4.dp else 16.dp
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelf) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Text(
                                text = msg.text,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                color = if (isSelf) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Message typing bottom bar with attachments drawer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Photos attachment button
            IconButton(onClick = { viewModel.sendImageMessage("attachment_photo") }) {
                Icon(
                    imageVector = Icons.Default.AddCircle,
                    contentDescription = "Send Photo Attachment",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            
            // Audio Mic Voice note sending button
            IconButton(onClick = { viewModel.sendVoiceMessage((4..18).random()) }) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp, // Visually triggers audio submission recorder representation
                    contentDescription = "Send Voice Note Attachment",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            OutlinedTextField(
                value = inputMsgText,
                onValueChange = { inputMsgText = it },
                placeholder = { Text("Message...", fontSize = 13.sp) },
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
                    .testTag("chat_message_input"),
                shape = RoundedCornerShape(24.dp),
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    focusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                ),
                maxLines = 4,
                singleLine = false
            )

            if (inputMsgText.isNotBlank()) {
                TextButton(
                    onClick = {
                        viewModel.sendTextMessage(inputMsgText)
                        inputMsgText = ""
                    },
                    modifier = Modifier.testTag("chat_send_button")
                ) {
                    Text("Send", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------------
// VOICE CALLING INTERACTIVE SCREEN
// ----------------------------------------------------------------------------------
@Composable
fun VoiceCallScreen(viewModel: GramoViewModel) {
    val activeCallUser by viewModel.activeCallUser.collectAsStateWithLifecycle()
    val callPhase by viewModel.callPhase.collectAsStateWithLifecycle()
    val timerText by viewModel.callTimerText.collectAsStateWithLifecycle()
    val isMuted by viewModel.callIsMuted.collectAsStateWithLifecycle()
    val isSpeakerOn by viewModel.callIsSpeakerOn.collectAsStateWithLifecycle()
    val isIncoming by viewModel.isIncomingCall.collectAsStateWithLifecycle()

    val opponent = activeCallUser ?: "User"
    val (displayName, avatarSeed) = getMemberDetails(opponent)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1E1E1E)) // Dark dark immersive visual calling layout
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Info
            Column(
                modifier = Modifier.padding(top = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.4f),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "End-to-end encrypted",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 11.sp
                )
                
                Spacer(modifier = Modifier.height(32.dp))
                UserAvatar(seed = avatarSeed, size = 110)
                
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = displayName,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "@$opponent",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 14.sp
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                val subText = when (callPhase) {
                    "ringing" -> if (isIncoming) "Incoming voice call..." else "Ringing..."
                    "connecting" -> "Connecting..."
                    "active" -> timerText
                    "ended" -> "Call ended"
                    else -> "Offline"
                }
                Text(
                    text = subText,
                    color = if (callPhase == "active") Color(0xFF4CAF50) else Color.White.copy(alpha = 0.7f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Dial Keys / Controller buttons
            if (callPhase == "active" || (!isIncoming && callPhase != "ended")) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 60.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mute
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { viewModel.callIsMuted.value = !isMuted },
                            modifier = Modifier
                                .size(56.dp)
                                .background(if (isMuted) Color.White else Color.White.copy(alpha = 0.15f), CircleShape)
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = "Mute",
                                tint = if (isMuted) Color.Black else Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Mute", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                    }

                    // Hangup red button
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { viewModel.endCall() },
                            modifier = Modifier
                                .size(64.dp)
                                .background(Color(0xFFE53935), CircleShape)
                                .testTag("hangup_voice_call")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "End Call",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("End", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                    }

                    // Speaker
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { viewModel.callIsSpeakerOn.value = !isSpeakerOn },
                            modifier = Modifier
                                .size(56.dp)
                                .background(if (isSpeakerOn) Color.White else Color.White.copy(alpha = 0.15f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = "Speaker",
                                tint = if (isSpeakerOn) Color.Black else Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Speaker", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                    }
                }
            } else if (callPhase == "ringing" && isIncoming) {
                // Ringing Incoming Controls: Accept or Decline
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 60.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Decline
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { viewModel.endCall() },
                            modifier = Modifier
                                .size(60.dp)
                                .background(Color(0xFFE53935), CircleShape)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Decline", tint = Color.White)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Decline", color = Color.White, fontSize = 12.sp)
                    }

                    // Accept
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { viewModel.acceptIncomingCall() },
                            modifier = Modifier
                                .size(60.dp)
                                .background(Color(0xFF4CAF50), CircleShape)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Accept", tint = Color.White)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Accept", color = Color.White, fontSize = 12.sp)
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(100.dp))
            }
        }
    }
}

// ----------------------------------------------------------------------------------
// VIDEO CALLING INTERACTIVE SCREEN
// ----------------------------------------------------------------------------------
@Composable
fun VideoCallScreen(viewModel: GramoViewModel) {
    val activeCallUser by viewModel.activeCallUser.collectAsStateWithLifecycle()
    val callPhase by viewModel.callPhase.collectAsStateWithLifecycle()
    val timerText by viewModel.callTimerText.collectAsStateWithLifecycle()
    val isVideoMuted by viewModel.callIsVideoMuted.collectAsStateWithLifecycle()
    val isMuted by viewModel.callIsMuted.collectAsStateWithLifecycle()
    val isIncoming by viewModel.isIncomingCall.collectAsStateWithLifecycle()

    val opponent = activeCallUser ?: "User"
    val (displayName, avatarSeed) = getMemberDetails(opponent)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
    ) {
        // Simulated beautiful video background
        if (!isVideoMuted && callPhase == "active") {
            // Show custom aesthetic background matching their style of seed
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1F3C75),
                                Color(0xFF0D1424)
                            )
                        )
                    )
            ) {
                // Large styled simulation details
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    UserAvatar(seed = avatarSeed, size = 120)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "$displayName's Stream",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 13.sp,
                        fontStyle = FontStyle.Italic
                    )
                }
            }

            // Small self-camera PIP preview (like real video calls!)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 48.dp, end = 16.dp)
                    .size(width = 110.dp, height = 160.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.5.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                    .background(Color(0xFF222222)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    UserAvatar(seed = 75, size = 48) // pixel_stylist avatar
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Self", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            // Muted or Ringing Mode
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                UserAvatar(seed = avatarSeed, size = 110)
                Spacer(modifier = Modifier.height(16.dp))
                Text(displayName, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Video Call", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp)
            }
        }

        // Overlay Content & controls
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Info
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 36.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.endCall() }) {
                    Icon(Icons.Default.Close, contentDescription = "Minimize", tint = Color.White)
                }
                
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.5f))
                ) {
                    val statusText = when (callPhase) {
                        "ringing" -> if (isIncoming) "Incoming Call" else "Ringing"
                        "connecting" -> "Connecting"
                        "active" -> timerText
                        "ended" -> "Ended"
                        else -> "Video"
                    }
                    Text(
                        text = statusText,
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(48.dp)) // Equalizer space
            }

            // Bottom Controller
            if (callPhase == "active") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 36.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Video Mute toggler
                    IconButton(
                        onClick = { viewModel.callIsVideoMuted.value = !isVideoMuted },
                        modifier = Modifier
                            .size(54.dp)
                            .background(if (isVideoMuted) Color.White else Color.Black.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isVideoMuted) Icons.Default.VideocamOff else Icons.Default.Videocam,
                            contentDescription = "Mute video",
                            tint = if (isVideoMuted) Color.Black else Color.White
                        )
                    }

                    // Mute Audio
                    IconButton(
                        onClick = { viewModel.callIsMuted.value = !isMuted },
                        modifier = Modifier
                            .size(54.dp)
                            .background(if (isMuted) Color.White else Color.Black.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                            contentDescription = "Mute audio",
                            tint = if (isMuted) Color.Black else Color.White
                        )
                    }

                    // End call red button
                    IconButton(
                        onClick = { viewModel.endCall() },
                        modifier = Modifier
                            .size(64.dp)
                            .background(Color(0xFFE53935), CircleShape)
                            .testTag("hangup_video_call")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Hang up",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            } else if (callPhase == "ringing" && isIncoming) {
                // Incoming ring controls
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 36.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.endCall() },
                        modifier = Modifier.size(56.dp).background(Color(0xFFE53935), CircleShape)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Decline", tint = Color.White)
                    }
                    IconButton(
                        onClick = { viewModel.acceptIncomingCall() },
                        modifier = Modifier.size(56.dp).background(Color(0xFF4CAF50), CircleShape)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Accept", tint = Color.White)
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(100.dp))
            }
        }
    }
}
