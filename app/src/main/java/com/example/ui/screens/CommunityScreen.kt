package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.ChatRoomDoc
import com.example.data.model.FriendshipDoc
import com.example.data.model.PlayerCardDoc
import com.example.data.repository.ChatDefaults
import com.example.ui.RandomMatchState
import com.example.ui.UiState
import com.example.ui.components.EmptyPlaceholderState
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.RandomMatchCard
import com.example.ui.theme.DsLayout
import com.example.ui.theme.DsRadius
import com.example.ui.theme.DsSize
import com.example.ui.theme.DsSpace
import com.example.ui.theme.DsStroke

@Composable
fun CommunityScreen(
    currentUserId: String,
    publicGroupsState: UiState<List<ChatRoomDoc>>,
    myRoomsState: UiState<List<ChatRoomDoc>>,
    friendshipsState: UiState<List<FriendshipDoc>>,
    myPlayerCard: PlayerCardDoc?,
    randomMatchState: RandomMatchState,
    isOnline: Boolean,
    onEnsureGeneralLounge: () -> Unit,
    onOpenRoom: (ChatRoomDoc) -> Unit,
    onCreateGroup: (name: String, description: String, gameTag: String, isPublic: Boolean, invitedIds: Set<String>) -> Unit,
    onStartPrivateChat: (peerUserId: String, peerName: String, peerAccountId: String?) -> Unit,
    onFindRandomPlayer: (preferredPlatform: String) -> Unit,
    onAiRandomJoin: (preferredPlatform: String) -> Unit,
    onSendFriendRequest: (targetUserId: String, targetName: String, targetAccountId: String) -> Unit,
    onSaveAvailability: (available: Boolean, platform: String, statusNote: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Groups, 1 = Private, 2 = Find Squad
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showNewPrivateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(publicGroupsState) {
        if (publicGroupsState is UiState.Success && publicGroupsState.data.isEmpty() && isOnline) {
            onEnsureGeneralLounge()
        }
    }

    val myRooms = (myRoomsState as? UiState.Success)?.data ?: emptyList()
    val publicGroups = (publicGroupsState as? UiState.Success)?.data ?: emptyList()
    val privateChats = remember(myRooms) { myRooms.filter { it.roomType == "private" } }
    val myPrivateGroups = remember(myRooms) { myRooms.filter { it.roomType == "group" && !it.isPublic } }
    val allGroups = remember(myPrivateGroups, publicGroups) {
        (myPrivateGroups + publicGroups).distinctBy { it.id }
    }

    val friendships = (friendshipsState as? UiState.Success)?.data ?: emptyList()
    val acceptedFriends = remember(friendships) { friendships.filter { it.status == "accepted" } }
    val connectedUserIds = remember(friendships, currentUserId) {
        friendships.flatMap { it.participants }.filter { it != currentUserId }.toSet()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = DsLayout.contentMaxWidth)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = DsSpace.xl),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = DsLayout.screenGutter, end = DsSpace.sm, top = DsSpace.md, bottom = DsSpace.xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Community",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = "Group chats, private DMs & AI squad matching",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = { showCreateGroupDialog = true },
                        modifier = Modifier.testTag("community_new_group_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GroupAdd,
                            contentDescription = "New group chat",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = { showNewPrivateDialog = true },
                        modifier = Modifier.testTag("community_new_private_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "New private chat",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }

            if (!isOnline) {
                item { OfflineStatusBanner() }
            }

            // Segmented Tabs
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = DsLayout.screenGutter, vertical = DsSpace.sm),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                ) {
                    val tabs = listOf(
                        "Groups (${allGroups.size})",
                        "Private (${privateChats.size})",
                        "AI Squad",
                    )
                    items(tabs.size) { index ->
                        FilterChip(
                            selected = selectedSection == index,
                            onClick = { selectedSection = index },
                            label = { Text(tabs[index], style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("community_tab_$index"),
                        )
                    }
                }
            }

            when (selectedSection) {
                0 -> {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = DsLayout.screenGutter, vertical = DsSpace.xs),
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                        ) {
                            Button(
                                onClick = { showCreateGroupDialog = true },
                                shape = RoundedCornerShape(DsRadius.md),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(DsSize.compactButton)
                                    .testTag("community_create_group_cta"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(DsSize.iconSm))
                                Spacer(Modifier.width(6.dp))
                                Text("New Group", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { showNewPrivateDialog = true },
                                shape = RoundedCornerShape(DsRadius.md),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(DsSize.compactButton)
                                    .testTag("community_start_dm_cta"),
                            ) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(DsSize.iconSm))
                                Spacer(Modifier.width(6.dp))
                                Text("Private DM", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Spacer(Modifier.height(DsSpace.sm))
                    }

                    when (publicGroupsState) {
                        is UiState.Loading -> {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(DsSpace.xl),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }

                        is UiState.Error -> {
                            item {
                                ErrorRetryCard(
                                    message = publicGroupsState.message,
                                    onRetry = onEnsureGeneralLounge,
                                )
                            }
                        }

                        is UiState.Success -> {
                            if (allGroups.isEmpty()) {
                                item {
                                    EmptyPlaceholderState(
                                        icon = Icons.Rounded.Groups,
                                        title = "No group chats yet",
                                        subtitle = "Create a public community lounge or a private invite-only squad group.",
                                    )
                                }
                            } else {
                                items(allGroups, key = { it.id }) { room ->
                                    ChatRoomListRow(
                                        room = room,
                                        currentUserId = currentUserId,
                                        isMember = currentUserId in room.memberIds,
                                        onClick = { onOpenRoom(room) },
                                        modifier = Modifier.padding(horizontal = DsLayout.screenGutter, vertical = DsSpace.xs),
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        if (acceptedFriends.isNotEmpty()) {
                            Text(
                                text = "Quick Message Friends",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = DsLayout.screenGutter, vertical = DsSpace.xs),
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = DsLayout.screenGutter, vertical = DsSpace.xs),
                                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                            ) {
                                items(acceptedFriends, key = { it.id }) { fr ->
                                    val isReq = fr.requesterId == currentUserId
                                    val peerUid = if (isReq) fr.recipientId else fr.requesterId
                                    val peerName = if (isReq) fr.recipientName else fr.requesterName
                                    val peerAcc = if (isReq) fr.recipientAccountId else fr.requesterAccountId
                                    OutlinedButton(
                                        onClick = { onStartPrivateChat(peerUid, peerName, peerAcc) },
                                        shape = RoundedCornerShape(DsRadius.md),
                                        modifier = Modifier.height(DsSize.compactButton),
                                    ) {
                                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(DsSize.iconSm))
                                        Spacer(Modifier.width(6.dp))
                                        Text(peerName, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }
                                }
                            }
                            Spacer(Modifier.height(DsSpace.sm))
                        }
                    }

                    when (myRoomsState) {
                        is UiState.Loading -> {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(DsSpace.xl),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }

                        is UiState.Error -> {
                            item {
                                ErrorRetryCard(message = myRoomsState.message, onRetry = {})
                            }
                        }

                        is UiState.Success -> {
                            if (privateChats.isEmpty()) {
                                item {
                                    EmptyPlaceholderState(
                                        icon = Icons.Outlined.Lock,
                                        title = "No private chats yet",
                                        subtitle = "Add friends via AI Squad or tap + to start a private 1-on-1 message.",
                                    )
                                }
                            } else {
                                items(privateChats, key = { it.id }) { room ->
                                    ChatRoomListRow(
                                        room = room,
                                        currentUserId = currentUserId,
                                        isMember = true,
                                        onClick = { onOpenRoom(room) },
                                        modifier = Modifier.padding(horizontal = DsLayout.screenGutter, vertical = DsSpace.xs),
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        val platform = myPlayerCard?.preferredPlatform?.ifBlank { "PC" } ?: "PC"
                        var available by remember(myPlayerCard?.availableToPlay) {
                            mutableStateOf(myPlayerCard?.availableToPlay ?: false)
                        }
                        var statusNote by remember(myPlayerCard?.statusNote) {
                            mutableStateOf(myPlayerCard?.statusNote.orEmpty())
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = DsLayout.screenGutter),
                            verticalArrangement = Arrangement.spacedBy(DsSpace.md),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(DsRadius.md))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(DsStroke.hairline, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(DsRadius.md))
                                    .padding(DsSpace.md),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Open to Squad Up",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = "Appear in AI Random Join (your email stays private)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = available,
                                    onCheckedChange = {
                                        available = it
                                        onSaveAvailability(it, platform, statusNote)
                                    },
                                )
                            }

                            RandomMatchCard(
                                matchState = randomMatchState,
                                connectedUserIds = connectedUserIds,
                                onAiJoin = { onAiRandomJoin(platform) },
                                onFind = { onFindRandomPlayer(platform) },
                                onAddFriend = { player ->
                                    onSendFriendRequest(player.userId, player.displayName, player.accountId)
                                },
                                testTagPrefix = "community_random",
                            )

                            if (randomMatchState is RandomMatchState.Found) {
                                val matched = randomMatchState.player
                                OutlinedButton(
                                    onClick = {
                                        onStartPrivateChat(matched.userId, matched.displayName, matched.accountId)
                                    },
                                    shape = RoundedCornerShape(DsRadius.md),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(DsSize.compactButton)
                                        .testTag("community_dm_matched_player"),
                                ) {
                                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(DsSize.iconSm))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Start Private Chat with ${matched.displayName}", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateGroupDialog) {
        CreateGroupChatDialog(
            acceptedFriends = acceptedFriends,
            currentUserId = currentUserId,
            onDismiss = { showCreateGroupDialog = false },
            onCreate = { name, desc, tag, isPublic, invited ->
                showCreateGroupDialog = false
                onCreateGroup(name, desc, tag, isPublic, invited)
            },
        )
    }

    if (showNewPrivateDialog) {
        StartPrivateChatDialog(
            acceptedFriends = acceptedFriends,
            currentUserId = currentUserId,
            onDismiss = { showNewPrivateDialog = false },
            onSelectFriend = { uid, name, acc ->
                showNewPrivateDialog = false
                onStartPrivateChat(uid, name, acc)
            },
            onGoToAiSquad = {
                showNewPrivateDialog = false
                selectedSection = 2
            },
        )
    }
}

@Composable
private fun ChatRoomListRow(
    room: ChatRoomDoc,
    currentUserId: String,
    isMember: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isGroup = room.roomType == "group"
    val displayTitle = remember(room, currentUserId) { resolveRoomDisplayName(room, currentUserId) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DsRadius.md))
            .background(MaterialTheme.colorScheme.surface)
            .border(DsStroke.hairline, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(DsRadius.md))
            .clickable(onClick = onClick)
            .padding(DsSpace.md)
            .testTag("chat_room_${room.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            color = if (room.isPublic) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(DsRadius.sm),
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = when {
                        !isGroup -> Icons.Outlined.Lock
                        room.isPublic -> Icons.Rounded.Groups
                        else -> Icons.Outlined.Lock
                    },
                    contentDescription = null,
                    tint = if (room.isPublic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(DsSize.iconMd),
                )
            }
        }
        Spacer(Modifier.width(DsSpace.md))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(DsRadius.xs),
                ) {
                    Text(
                        text = when {
                            !isGroup -> "DM"
                            room.isPublic -> "PUBLIC"
                            else -> "PRIVATE"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
            val preview = when {
                room.lastMessageText.isNotBlank() ->
                    if (room.lastSenderName.isNotBlank()) "${room.lastSenderName}: ${room.lastMessageText}"
                    else room.lastMessageText
                room.description.isNotBlank() -> room.description
                isGroup -> "${room.memberIds.size} member${if (room.memberIds.size == 1) "" else "s"} • Tap to chat"
                else -> "Private 1-on-1 chat"
            }
            Text(
                text = preview,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(DsSpace.sm))
        Text(
            text = if (isGroup && !isMember) "Join" else "Open",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun CreateGroupChatDialog(
    acceptedFriends: List<FriendshipDoc>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String, gameTag: String, isPublic: Boolean, invitedIds: Set<String>) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf(ChatDefaults.groupTags.first()) }
    var isPublic by remember { mutableStateOf(true) }
    var selectedFriendIds by remember { mutableStateOf(setOf<String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Group Chat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text("Group name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_group_name_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(200) },
                    label = { Text("Topic (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                    items(ChatDefaults.groupTags) { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = tag },
                            label = { Text(tag, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isPublic) Icons.Outlined.Public else Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = if (isPublic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(DsSize.iconSm),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isPublic) "Public group (anyone can join)" else "Private group (invite only)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Switch(checked = isPublic, onCheckedChange = { isPublic = it })
                }

                if (acceptedFriends.isNotEmpty()) {
                    Text(
                        text = "Invite friends (optional)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    acceptedFriends.take(5).forEach { fr ->
                        val isReq = fr.requesterId == currentUserId
                        val fid = if (isReq) fr.recipientId else fr.requesterId
                        val fname = if (isReq) fr.recipientName else fr.requesterName
                        val checked = fid in selectedFriendIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedFriendIds = if (checked) selectedFriendIds - fid else selectedFriendIds + fid
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { on ->
                                    selectedFriendIds = if (on) selectedFriendIds + fid else selectedFriendIds - fid
                                },
                            )
                            Text(fname, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name.trim(), description.trim(), selectedTag, isPublic, selectedFriendIds) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.testTag("create_group_confirm_button"),
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun StartPrivateChatDialog(
    acceptedFriends: List<FriendshipDoc>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onSelectFriend: (userId: String, name: String, accountId: String?) -> Unit,
    onGoToAiSquad: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Private Chat") },
        text = {
            if (acceptedFriends.isEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    Text(
                        "Add a friend first or use AI Squad to match with a player looking to team up.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onGoToAiSquad,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open AI Squad")
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                    acceptedFriends.forEach { fr ->
                        val isReq = fr.requesterId == currentUserId
                        val uid = if (isReq) fr.recipientId else fr.requesterId
                        val name = if (isReq) fr.recipientName else fr.requesterName
                        val acc = if (isReq) fr.recipientAccountId else fr.requesterAccountId
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(DsRadius.md),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectFriend(uid, name, acc) },
                        ) {
                            Row(
                                modifier = Modifier.padding(DsSpace.md),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
                                Text("Chat", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
