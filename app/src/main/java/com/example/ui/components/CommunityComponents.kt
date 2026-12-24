package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CommunityPostDoc
import com.example.data.model.FriendshipDoc
import com.example.data.model.PlayerCardDoc
import com.example.data.repository.CommunityOptions
import com.example.ui.RandomMatchState
import com.example.ui.UiState
import com.example.ui.theme.DsLayout
import com.example.ui.theme.DsRadius
import com.example.ui.theme.DsSize
import com.example.ui.theme.DsSpace
import com.example.ui.theme.DsStroke

private fun formatShortAccountTag(accountId: String?, accountNumber: Long? = null): String {
    val num = accountNumber ?: accountId?.trimStart('0')?.ifEmpty { "0" }?.toLongOrNull()
    val padded = accountId?.takeIf { it.isNotBlank() } ?: num?.toString()?.padStart(9, '0') ?: "000000000"
    return if (num != null) "#$num ($padded)" else "ID: $padded"
}

@Composable
fun GameCommunitySection(
    gameId: String,
    gameTitle: String,
    currentUserId: String,
    postsState: UiState<List<CommunityPostDoc>>,
    randomMatchState: RandomMatchState,
    friendships: List<FriendshipDoc>,
    onCreatePost: (platform: String, tag: String, message: String) -> Unit,
    onDeletePost: (postId: String) -> Unit,
    onFindRandomPlayer: (preferredPlatform: String) -> Unit,
    onAiRandomJoin: (preferredPlatform: String) -> Unit,
    onSendFriendRequest: (targetUserId: String, targetName: String, targetAccountId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTag by remember(gameId) { mutableStateOf("LFG") }
    var selectedPlatform by remember(gameId) { mutableStateOf("PC") }
    var draftMessage by remember(gameId) { mutableStateOf("") }

    val connectedUserIds = remember(friendships, currentUserId) {
        friendships.flatMap { it.participants }.filter { it != currentUserId }.toSet()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DsRadius.lg))
            .background(MaterialTheme.colorScheme.surface)
            .border(DsStroke.hairline, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(DsRadius.lg))
            .padding(DsSpace.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Groups,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(DsSize.iconMd),
                )
                Spacer(Modifier.width(DsSpace.sm))
                Column {
                    Text(
                        text = "Community & Squads",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "Chat, share tips, or find players for $gameTitle",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(Modifier.height(DsSpace.md))

        // AI Random Join Matchmaker
        RandomMatchCard(
            matchState = randomMatchState,
            connectedUserIds = connectedUserIds,
            onAiJoin = { onAiRandomJoin(selectedPlatform) },
            onFind = { onFindRandomPlayer(selectedPlatform) },
            onAddFriend = { player ->
                onSendFriendRequest(player.userId, player.displayName, player.accountId)
            },
            testTagPrefix = "game_random",
        )

        Spacer(Modifier.height(DsSpace.md))
        HairlineDivider()
        Spacer(Modifier.height(DsSpace.md))

        // Composer
        Text(
            text = "Post to community",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(DsSpace.xs))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
            items(CommunityOptions.tags) { tag ->
                FilterChip(
                    selected = selectedTag == tag,
                    onClick = { selectedTag = tag },
                    label = { Text(tag, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
            items(CommunityOptions.platforms) { plat ->
                FilterChip(
                    selected = selectedPlatform == plat,
                    onClick = { selectedPlatform = plat },
                    label = { Text(plat, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.secondary,
                    ),
                )
            }
        }
        Spacer(Modifier.height(DsSpace.xs))
        OutlinedTextField(
            value = draftMessage,
            onValueChange = { draftMessage = it.take(400) },
            placeholder = {
                Text(
                    "Looking for teammates or sharing a tip...",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("community_post_input"),
        )
        Spacer(Modifier.height(DsSpace.sm))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Button(
                onClick = {
                    val text = draftMessage.trim()
                    if (text.isNotEmpty()) {
                        onCreatePost(selectedPlatform, selectedTag, text)
                        draftMessage = ""
                    }
                },
                enabled = draftMessage.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                shape = RoundedCornerShape(DsRadius.md),
                modifier = Modifier
                    .height(DsSize.compactButton)
                    .testTag("community_post_submit"),
            ) {
                Text("Post")
            }
        }

        Spacer(Modifier.height(DsSpace.md))
        HairlineDivider()
        Spacer(Modifier.height(DsSpace.sm))

        when (postsState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = DsSpace.lg),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            is UiState.Error -> {
                Text(
                    text = postsState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(vertical = DsSpace.sm),
                )
            }

            is UiState.Success -> {
                val posts = postsState.data
                if (posts.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = DsSpace.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Forum,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(DsSize.iconMd),
                        )
                        Spacer(Modifier.width(DsSpace.sm))
                        Text(
                            text = "No posts yet. Start the thread or find a teammate above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                        posts.forEach { post ->
                            CommunityPostRow(
                                post = post,
                                isMine = post.authorId == currentUserId,
                                isAlreadyConnected = post.authorId in connectedUserIds,
                                onAddFriend = {
                                    onSendFriendRequest(
                                        post.authorId,
                                        post.authorName,
                                        post.authorAccountId,
                                    )
                                },
                                onDelete = { onDeletePost(post.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityPostRow(
    post: CommunityPostDoc,
    isMine: Boolean,
    isAlreadyConnected: Boolean,
    onAddFriend: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DsRadius.md))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(DsStroke.hairline, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(DsRadius.md))
            .padding(DsSpace.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = post.authorName,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatShortAccountTag(post.authorAccountId),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(DsRadius.xs),
            ) {
                Text(
                    text = post.tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            Spacer(Modifier.width(DsSpace.xs))
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(DsRadius.xs),
            ) {
                Text(
                    text = post.platform,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        Spacer(Modifier.height(DsSpace.xs))
        Text(
            text = post.message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isMine) {
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_post_${post.id}")) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete post",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(DsSize.iconMd),
                    )
                }
            } else if (!isAlreadyConnected) {
                OutlinedButton(
                    onClick = onAddFriend,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(DsSize.compactButton)
                        .testTag("add_friend_post_${post.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(DsSize.iconSm),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Add Friend", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun RandomMatchCard(
    matchState: RandomMatchState,
    connectedUserIds: Set<String>,
    onAiJoin: () -> Unit,
    onFind: () -> Unit,
    onAddFriend: (PlayerCardDoc) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
) {
    val isSearching = matchState is RandomMatchState.Searching
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DsRadius.md))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(DsStroke.hairline, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(DsRadius.md))
            .padding(DsSpace.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(DsSize.iconMd),
            )
            Spacer(Modifier.width(DsSpace.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AI Random Join",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "AI picks an available player looking for a teammate",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(DsSpace.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
        ) {
            Button(
                onClick = onAiJoin,
                enabled = !isSearching,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                shape = RoundedCornerShape(DsRadius.md),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(DsSize.compactButton)
                    .testTag("${testTagPrefix}_ai_join_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(DsSize.iconSm),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "AI Random Join",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = onFind,
                enabled = !isSearching,
                shape = RoundedCornerShape(DsRadius.md),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(DsSize.compactButton)
                    .testTag("${testTagPrefix}_find_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = null,
                    modifier = Modifier.size(DsSize.iconSm),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (matchState is RandomMatchState.Found) "Next" else "Preview",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }

        when (matchState) {
            is RandomMatchState.Idle -> Unit
            is RandomMatchState.Searching -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = DsSpace.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(DsSpace.sm))
                    Text(
                        text = "AI is selecting the best available teammate...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            is RandomMatchState.Empty -> {
                Text(
                    text = matchState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = DsSpace.sm),
                )
            }

            is RandomMatchState.Error -> {
                Text(
                    text = matchState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = DsSpace.sm),
                )
            }

            is RandomMatchState.Found -> {
                val player = matchState.player
                val alreadyConnected = player.userId in connectedUserIds || matchState.joinedAutomatically
                Spacer(Modifier.height(DsSpace.sm))
                HairlineDivider()
                Spacer(Modifier.height(DsSpace.sm))

                if (matchState.aiChosen) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.xs),
                        modifier = Modifier.padding(bottom = DsSpace.xs),
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(DsRadius.xs),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = if (matchState.matchScore != null) {
                                        "AI PICK • ${matchState.matchScore}% FIT"
                                    } else {
                                        "AI PICK"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        if (matchState.joinedAutomatically) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(DsRadius.xs),
                            ) {
                                Text(
                                    text = "JOIN REQUEST SENT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    if (matchState.aiReason.isNotBlank()) {
                        Text(
                            text = matchState.aiReason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(bottom = DsSpace.sm),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = player.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${formatShortAccountTag(player.accountId, player.accountNumber)} • ${player.preferredPlatform}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        if (player.lookingForGameTitle.isNotBlank()) {
                            Text(
                                text = "Playing: ${player.lookingForGameTitle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (player.statusNote.isNotBlank()) {
                            Text(
                                text = player.statusNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.width(DsSpace.sm))
                    Button(
                        onClick = { onAddFriend(player) },
                        enabled = !alreadyConnected,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        shape = RoundedCornerShape(DsRadius.md),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(DsSize.compactButton)
                            .testTag("${testTagPrefix}_add_friend_button"),
                    ) {
                        Text(
                            text = when {
                                matchState.joinedAutomatically -> "Joined"
                                player.userId in connectedUserIds -> "Added"
                                else -> "Join"
                            },
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FriendsHubContent(
    currentUserId: String,
    myPlayerCard: PlayerCardDoc?,
    friendshipsState: UiState<List<FriendshipDoc>>,
    randomMatchState: RandomMatchState,
    onSaveAvailability: (available: Boolean, platform: String, statusNote: String) -> Unit,
    onFindRandomPlayer: (preferredPlatform: String) -> Unit,
    onAiRandomJoin: (preferredPlatform: String) -> Unit,
    onSendFriendRequest: (targetUserId: String, targetName: String, targetAccountId: String) -> Unit,
    onAcceptRequest: (pairId: String) -> Unit,
    onRemoveFriendship: (pairId: String) -> Unit,
    onStartPrivateChat: (peerUserId: String, peerName: String, peerAccountId: String?) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier,
) {
    var available by remember(myPlayerCard?.availableToPlay) {
        mutableStateOf(myPlayerCard?.availableToPlay ?: false)
    }
    var platform by remember(myPlayerCard?.preferredPlatform) {
        mutableStateOf(myPlayerCard?.preferredPlatform?.ifBlank { "PC" } ?: "PC")
    }
    var note by remember(myPlayerCard?.statusNote) {
        mutableStateOf(myPlayerCard?.statusNote.orEmpty())
    }

    val friendships = (friendshipsState as? UiState.Success)?.data ?: emptyList()
    val connectedUserIds = remember(friendships, currentUserId) {
        friendships.flatMap { it.participants }.filter { it != currentUserId }.toSet()
    }
    val incoming = remember(friendships, currentUserId) {
        friendships.filter { it.status == "pending" && it.recipientId == currentUserId }
    }
    val accepted = remember(friendships) {
        friendships.filter { it.status == "accepted" }
    }
    val outgoing = remember(friendships, currentUserId) {
        friendships.filter { it.status == "pending" && it.requesterId == currentUserId }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DsLayout.screenGutter),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md),
    ) {
        // Opt-in Availability Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(DsRadius.lg))
                .background(MaterialTheme.colorScheme.surface)
                .border(DsStroke.hairline, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(DsRadius.lg))
                .padding(DsSpace.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Available to Play",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Show your gamer name & ID (never email) in random matches",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = available,
                    onCheckedChange = { checked ->
                        available = checked
                        onSaveAvailability(checked, platform, note)
                    },
                    modifier = Modifier.testTag("friends_available_switch"),
                )
            }
            Spacer(Modifier.height(DsSpace.sm))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                items(CommunityOptions.platforms) { plat ->
                    FilterChip(
                        selected = platform == plat,
                        onClick = {
                            platform = plat
                            if (available) onSaveAvailability(true, plat, note)
                        },
                        label = { Text(plat, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.secondary,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(DsSpace.xs))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(120) },
                placeholder = { Text("Status note (e.g. Co-op shooter, mic on)", style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(DsSpace.sm))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(
                    onClick = { onSaveAvailability(available, platform, note) },
                    modifier = Modifier.height(DsSize.compactButton),
                ) {
                    Text("Save Status", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // AI Random Join Matchmaker Card
        RandomMatchCard(
            matchState = randomMatchState,
            connectedUserIds = connectedUserIds,
            onAiJoin = { onAiRandomJoin(platform) },
            onFind = { onFindRandomPlayer(platform) },
            onAddFriend = { player ->
                onSendFriendRequest(player.userId, player.displayName, player.accountId)
            },
            testTagPrefix = "vault_random",
        )

        // Incoming Friend Requests
        if (incoming.isNotEmpty()) {
            Text(
                text = "Friend Requests (${incoming.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            incoming.forEach { req ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(DsRadius.md))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(DsStroke.hairline, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(DsRadius.md))
                        .padding(DsSpace.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(req.requesterName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                        Text(formatShortAccountTag(req.requesterAccountId), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    IconButton(onClick = { onAcceptRequest(req.id) }, modifier = Modifier.testTag("accept_friend_${req.id}")) {
                        Icon(Icons.Rounded.Check, contentDescription = "Accept request", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { onRemoveFriendship(req.id) }, modifier = Modifier.testTag("decline_friend_${req.id}")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Decline request", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // Accepted Friends
        Text(
            text = "Friends (${accepted.size})",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        if (accepted.isEmpty()) {
            Text(
                text = "No friends added yet. Turn on Available to Play, post in a game community, or use AI Random Join above.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            accepted.forEach { item ->
                val isRequester = item.requesterId == currentUserId
                val friendUid = if (isRequester) item.recipientId else item.requesterId
                val friendName = if (isRequester) item.recipientName else item.requesterName
                val friendAcc = if (isRequester) item.recipientAccountId else item.requesterAccountId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(DsRadius.md))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(DsStroke.hairline, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(DsRadius.md))
                        .padding(DsSpace.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(friendName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                        Text(formatShortAccountTag(friendAcc), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(
                        onClick = { onStartPrivateChat(friendUid, friendName, friendAcc) },
                        modifier = Modifier.testTag("dm_friend_${item.id}"),
                    ) {
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Private chat", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { onRemoveFriendship(item.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove friend", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (outgoing.isNotEmpty()) {
            Text(
                text = "Pending Sent (${outgoing.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            outgoing.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(DsRadius.md))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = DsSpace.md, vertical = DsSpace.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.recipientName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
                        Text("Waiting for reply • ${formatShortAccountTag(item.recipientAccountId)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onRemoveFriendship(item.id) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel request", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
