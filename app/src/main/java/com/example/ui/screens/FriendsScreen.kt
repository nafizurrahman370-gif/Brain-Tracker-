package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.entity.DailyStatisticsEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.remote.FriendRequestDto
import com.example.data.remote.GoogleAuthHelper
import com.example.data.remote.SocialProfileDto
import com.example.data.remote.WeeklyChallengeDto
import com.example.domain.model.BrainStage
import com.example.ui.components.BrainTrackGradientCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingPulseView
import com.example.ui.theme.BrainTrackMono
import com.example.ui.viewmodel.DashboardBundle
import com.example.ui.viewmodel.SocialViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.auth.FirebaseUser

@Composable
fun FriendsScreen(
    currentUser: FirebaseUser?,
    dashboard: DashboardBundle,
    socialSharingEnabled: Boolean,
    onToggleSocialSharing: (Boolean) -> Unit,
    socialViewModel: SocialViewModel?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var authError by remember { mutableStateOf<String?>(null) }
    var isSigningIn by remember { mutableStateOf(false) }

    if (currentUser == null || socialViewModel == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.primary) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = "Friends & Social",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Friends & Accountability", style = MaterialTheme.typography.headlineMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Sign in with Google to sync your wellbeing streaks, add friends, join weekly challenges, and view opt-in leaderboards. Your local tracker continues working offline even without signing in.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            authError = null
                            isSigningIn = true
                            val credentialManager = CredentialManager.create(context)
                            GoogleAuthHelper.onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = { isSigningIn = false },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    authError = msg
                                },
                                onAuthCancelled = { isSigningIn = false }
                            )
                        },
                        enabled = !isSigningIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("friends_google_signin_button")
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Sign in with Google")
                        }
                    }
                    if (authError != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        ErrorStateCard(message = authError!!)
                    }
                }
            }
        }
        return
    }

    AuthenticatedFriendsContent(
        currentUser = currentUser,
        dashboard = dashboard,
        socialSharingEnabled = socialSharingEnabled,
        onToggleSocialSharing = onToggleSocialSharing,
        socialViewModel = socialViewModel,
        modifier = modifier
    )
}

@Composable
private fun AuthenticatedFriendsContent(
    currentUser: FirebaseUser,
    dashboard: DashboardBundle,
    socialSharingEnabled: Boolean,
    onToggleSocialSharing: (Boolean) -> Unit,
    socialViewModel: SocialViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val leaderboardState by socialViewModel.leaderboardState.collectAsStateWithLifecycle()
    val requestsState by socialViewModel.friendRequestsState.collectAsStateWithLifecycle()
    val challengesState by socialViewModel.challengesState.collectAsStateWithLifecycle()
    val isSyncing by socialViewModel.isSyncing.collectAsStateWithLifecycle()
    val actionMessage by socialViewModel.actionMessage.collectAsStateWithLifecycle()

    var showAddFriendDialog by remember { mutableStateOf(false) }
    var showCreateChallengeDialog by remember { mutableStateOf(false) }
    var copiedFeedback by remember { mutableStateOf(false) }

    val profile = dashboard.profile ?: UserProfileEntity(displayName = currentUser.displayName ?: "Explorer")
    val todayStats = dashboard.todayStats ?: DailyStatisticsEntity(dateKey = com.example.tracking.DateUtils.todayKey())
    val unlockedAchievements = dashboard.achievements.filter { it.unlocked }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (currentUser.photoUrl != null) {
                            AsyncImage(
                                model = currentUser.photoUrl,
                                contentDescription = "User avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                        Column {
                            Text(currentUser.displayName ?: profile.displayName, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Streak: ${profile.currentStreakDays}d • ${unlockedAchievements.size} badges",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = {
                            socialViewModel.syncNow(
                                profile = profile,
                                todayStats = todayStats,
                                socialSharingEnabled = socialSharingEnabled,
                                unlockedAchievementCount = unlockedAchievements.size,
                                latestSharedBadge = unlockedAchievements.firstOrNull()?.title
                            )
                        },
                        enabled = !isSyncing,
                        modifier = Modifier.testTag("friends_sync_button")
                    ) {
                        Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isSyncing) "Syncing..." else "Sync")
                    }
                }
            }

            if (actionMessage != null) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = actionMessage!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { socialViewModel.clearActionMessage() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss")
                            }
                        }
                    }
                }
            }

            // Privacy Sharing Control + Friend UID Copy
            item {
                BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.primary) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Share Stats on Leaderboard", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Private unless explicitly enabled. Email is never shared publicly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = socialSharingEnabled,
                            onCheckedChange = { enabled ->
                                onToggleSocialSharing(enabled)
                                socialViewModel.syncNow(
                                    profile = profile,
                                    todayStats = todayStats,
                                    socialSharingEnabled = enabled,
                                    unlockedAchievementCount = unlockedAchievements.size,
                                    latestSharedBadge = unlockedAchievements.firstOrNull()?.title
                                )
                            },
                            modifier = Modifier.testTag("friends_sharing_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Friend ID: ${currentUser.uid.take(12)}...",
                            style = BrainTrackMono.MetricSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row {
                            OutlinedButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("BrainTrack ID", currentUser.uid))
                                    copiedFeedback = true
                                }
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (copiedFeedback) "Copied" else "Copy ID")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = { showAddFriendDialog = true },
                                modifier = Modifier.testTag("friends_add_button")
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add")
                            }
                        }
                    }
                }
            }

            // Friend Requests & Friends List
            item {
                Text("Friends & Requests", style = MaterialTheme.typography.titleLarge)
            }

            when (val reqState = requestsState) {
                is UiState.Loading -> item { LoadingPulseView("Loading friend requests...") }
                is UiState.Error -> item { ErrorStateCard(message = reqState.message) }
                is UiState.Success -> {
                    val incomingPending = reqState.data.filter { it.status == "pending" && it.toUid == currentUser.uid }
                    val acceptedFriends = reqState.data.filter { it.status == "accepted" }

                    if (incomingPending.isEmpty() && acceptedFriends.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No friends connected yet",
                                subtitle = "Share your Friend ID or add a friend to compete on streaks and weekly challenges.",
                                icon = Icons.Rounded.Group,
                                actionLabel = "Add Friend",
                                onAction = { showAddFriendDialog = true }
                            )
                        }
                    } else {
                        items(incomingPending, key = { it.id }) { req ->
                            FriendRequestCard(
                                request = req,
                                onRespond = { accept -> socialViewModel.respondToFriendRequest(req.id, accept) }
                            )
                        }
                        items(acceptedFriends, key = { it.id }) { friendship ->
                            val friendName = if (friendship.fromUid == currentUser.uid) friendship.toName else friendship.fromName
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(friendName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Connected",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Daily Leaderboard & Streak Competition
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Leaderboard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Daily Wellbeing Leaderboard", style = MaterialTheme.typography.titleLarge)
                }
            }

            when (val lbState = leaderboardState) {
                is UiState.Loading -> item { LoadingPulseView("Loading leaderboard...") }
                is UiState.Error -> item { ErrorStateCard(message = lbState.message) }
                is UiState.Success -> {
                    if (lbState.data.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "Leaderboard is waiting for participants",
                                subtitle = "Enable 'Share Stats on Leaderboard' above and tap Sync to appear here.",
                                icon = Icons.Rounded.Leaderboard
                            )
                        }
                    } else {
                        items(lbState.data.take(15), key = { it.userId }) { entry ->
                            LeaderboardRowCard(entry = entry, isSelf = entry.userId == currentUser.uid)
                        }
                    }
                }
            }

            // Weekly Challenges
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Weekly Challenges", style = MaterialTheme.typography.titleLarge)
                    }
                    FilledTonalButton(
                        onClick = { showCreateChallengeDialog = true },
                        modifier = Modifier.testTag("create_challenge_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New")
                    }
                }
            }

            when (val chState = challengesState) {
                is UiState.Loading -> item { LoadingPulseView("Loading challenges...") }
                is UiState.Error -> item { ErrorStateCard(message = chState.message) }
                is UiState.Success -> {
                    if (chState.data.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No active weekly challenges",
                                subtitle = "Create a 7-day low-scroll challenge with your friends.",
                                icon = Icons.Rounded.EmojiEvents,
                                actionLabel = "Create Challenge",
                                onAction = { showCreateChallengeDialog = true }
                            )
                        }
                    } else {
                        items(chState.data, key = { it.id }) { challenge ->
                            ChallengeCard(challenge = challenge)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showAddFriendDialog) {
        AddFriendDialog(
            onDismiss = { showAddFriendDialog = false },
            onSend = { toUid, toName ->
                socialViewModel.sendFriendRequest(
                    toUid = toUid,
                    toName = toName,
                    fromName = currentUser.displayName ?: profile.displayName
                )
                showAddFriendDialog = false
            }
        )
    }

    if (showCreateChallengeDialog) {
        val acceptedFriends = (requestsState as? UiState.Success)?.data
            ?.filter { it.status == "accepted" }
            ?.map { if (it.fromUid == currentUser.uid) it.toUid else it.fromUid }
            ?: emptyList()
        CreateChallengeDialog(
            onDismiss = { showCreateChallengeDialog = false },
            onCreate = { title, desc, maxMin, focusMin ->
                socialViewModel.createWeeklyChallenge(title, desc, maxMin, focusMin, acceptedFriends)
                showCreateChallengeDialog = false
            }
        )
    }
}

@Composable
private fun FriendRequestCard(
    request: FriendRequestDto,
    onRespond: (Boolean) -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(request.fromName, style = MaterialTheme.typography.titleMedium)
                Text("Sent you a friend request", style = MaterialTheme.typography.bodySmall)
            }
            Row {
                IconButton(onClick = { onRespond(false) }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Decline request")
                }
                IconButton(onClick = { onRespond(true) }) {
                    Icon(Icons.Rounded.Check, contentDescription = "Accept request", tint = MaterialTheme.colorScheme.tertiary)
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRowCard(entry: SocialProfileDto, isSelf: Boolean) {
    val stage = BrainStage.fromLevel(entry.brainStageLevel.toInt())
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isSelf) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isSelf) "${entry.displayName} (You)" else entry.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${stage.title} • ${entry.currentStreakDays}d streak" +
                        (entry.latestSharedBadge?.let { " • $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${entry.wellbeingScore} pts",
                    style = BrainTrackMono.MetricSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${entry.todayTrackedMinutes}m used",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ChallengeCard(challenge: WeeklyChallengeDto) {
    BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.secondary) {
        Text(challenge.title, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = challenge.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Max ${challenge.targetMaxMinutesPerDay}m/day • ${challenge.targetFocusMinutes}m focus • ${challenge.memberUids.size} members",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary
        )
    }
}

@Composable
private fun AddFriendDialog(
    onDismiss: () -> Unit,
    onSend: (toUid: String, toName: String) -> Unit
) {
    var uidInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Friend by ID") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = uidInput,
                    onValueChange = { uidInput = it },
                    label = { Text("Friend's BrainTrack ID") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Display Name") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(uidInput.trim(), nameInput.trim().ifEmpty { "Friend" }) },
                enabled = uidInput.trim().length >= 3
            ) {
                Text("Send Request")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CreateChallengeDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, desc: String, maxMin: Int, focusMin: Int) -> Unit
) {
    var title by remember { mutableStateOf("Mindful Scroll Week") }
    var desc by remember { mutableStateOf("Keep reels under 45m/day and log 25m focus daily.") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Weekly Challenge") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Challenge Title") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Goal Description") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, desc, 45, 25) },
                enabled = title.trim().length >= 3 && desc.trim().isNotEmpty()
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
