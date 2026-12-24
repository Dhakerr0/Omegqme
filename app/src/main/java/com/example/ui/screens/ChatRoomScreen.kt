package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessageDoc
import com.example.data.model.ChatRoomDoc
import com.example.data.model.FriendshipDoc
import com.example.ui.UiState
import com.example.ui.components.HairlineDivider
import com.example.ui.theme.DsLayout
import com.example.ui.theme.DsRadius
import com.example.ui.theme.DsSize
import com.example.ui.theme.DsSpace
import com.example.ui.theme.DsStroke
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatShortChatTag(accountId: String?): String {
    val padded = accountId?.filter { it.isDigit() }?.padStart(9, '0')?.takeLast(18) ?: "000000000"
    val num = padded.trimStart('0').ifEmpty { "0" }
    return "#$num"
}

private fun formatMsgTime(epochMs: Long?): String {
    if (epochMs == null || epochMs <= 0L) return ""
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochMs))
}

fun resolveRoomDisplayName(room: ChatRoomDoc, currentUserId: String): String {
    if (room.roomType == "private") {
        return if (room.createdBy == currentUserId) {
            room.peerName.ifBlank { room.name }
        } else {
            room.createdByName.ifBlank { room.name }
        }
    }
    return room.name.ifBlank { "Community Group" }
}

@Composable
fun ChatRoomScreen(
    room: ChatRoomDoc,
    currentUserId: String,
    messagesState: UiState<List<ChatMessageDoc>>,
    acceptedFriends: List<FriendshipDoc>,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onInviteFriend: (friendUserId: String, friendName: String) -> Unit,
    onLeaveGroup: () -> Unit,
    onDeleteRoom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var draft by remember(room.id) { mutableStateOf("") }
    var showInviteDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val messages = (messagesState as? UiState.Success)?.data ?: emptyList()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val title = remember(room, currentUserId) { resolveRoomDisplayName(room, currentUserId) }
    val isCreator = room.createdBy == currentUserId
    val isGroup = room.roomType == "group"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .widthIn(max = DsLayout.contentMaxWidth)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = DsSpace.xs, vertical = DsSpace.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Community",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.xs),
                ) {
                    Icon(
                        imageVector = if (room.isPublic) Icons.Outlined.Public else Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = if (room.isPublic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = when {
                            !isGroup -> "Private DM"
                            room.isPublic -> "Public Group • ${room.memberIds.size} members"
                            else -> "Private Group • ${room.memberIds.size} members"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isGroup && room.gameTag.isNotBlank()) {
                        Text(
                            text = "• ${room.gameTag}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (isGroup && isCreator) {
                IconButton(
                    onClick = { showInviteDialog = true },
                    modifier = Modifier.testTag("chat_invite_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonAdd,
                        contentDescription = "Add friend to group",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (isCreator || !isGroup) {
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.testTag("chat_delete_room_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete chat",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (isGroup && currentUserId in room.memberIds) {
                IconButton(
                    onClick = onLeaveGroup,
                    modifier = Modifier.testTag("chat_leave_group_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                        contentDescription = "Leave group",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        HairlineDivider()

        // Messages List
        Box(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = DsLayout.contentMaxWidth)
                .fillMaxWidth(),
        ) {
            when (messagesState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(DsSpace.xl),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = messagesState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                is UiState.Success -> {
                    if (messages.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(DsSpace.xl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (room.isPublic) Icons.Rounded.Groups else Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp),
                            )
                            Spacer(Modifier.height(DsSpace.sm))
                            Text(
                                text = "No messages yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = if (isGroup) {
                                    "Say hello to start the group conversation."
                                } else {
                                    "Send a private message — only you two can read it."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = DsSpace.md, vertical = DsSpace.md),
                            verticalArrangement = Arrangement.spacedBy(DsSpace.sm),
                        ) {
                            items(messages, key = { it.id.ifBlank { "${it.senderId}_${it.text.hashCode()}" } }) { msg ->
                                ChatBubbleRow(
                                    message = msg,
                                    isMine = msg.senderId == currentUserId,
                                    onDelete = { onDeleteMessage(msg.id) },
                                )
                            }
                        }
                    }
                }
            }
        }

        HairlineDivider()

        // Composer
        Row(
            modifier = Modifier
                .widthIn(max = DsLayout.contentMaxWidth)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = DsSpace.md, vertical = DsSpace.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(1000) },
                placeholder = {
                    Text(
                        text = if (isGroup) "Message group..." else "Message privately...",
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                maxLines = 4,
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input"),
            )
            Spacer(Modifier.width(DsSpace.xs))
            IconButton(
                onClick = {
                    val clean = draft.trim()
                    if (clean.isNotEmpty()) {
                        onSendMessage(clean)
                        draft = ""
                    }
                },
                enabled = draft.isNotBlank(),
                modifier = Modifier
                    .size(DsSize.touchTarget)
                    .testTag("chat_send_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send message",
                    tint = if (draft.isNotBlank()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }

    if (showInviteDialog) {
        val candidates = acceptedFriends.mapNotNull { fr ->
            val isReq = fr.requesterId == currentUserId
            val friendUid = if (isReq) fr.recipientId else fr.requesterId
            val friendName = if (isReq) fr.recipientName else fr.requesterName
            if (friendUid in room.memberIds) null else friendUid to friendName
        }
        AlertDialog(
            onDismissRequest = { showInviteDialog = false },
            title = { Text("Add Friend to Group") },
            text = {
                if (candidates.isEmpty()) {
                    Text(
                        "All of your accepted friends are already in this group, or add friends first in Find Squad.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                        candidates.forEach { (uid, name) ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(DsRadius.md),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onInviteFriend(uid, name)
                                        showInviteDialog = false
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(DsSpace.md),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
                                    Text("Invite", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInviteDialog = false }) { Text("Close") }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(if (isGroup) "Delete group?" else "Delete private chat?") },
            text = {
                Text(
                    if (isGroup) "This removes the group room for members." else "This deletes this direct message thread.",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteRoom()
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ChatBubbleRow(
    message: ChatMessageDoc,
    isMine: Boolean,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
    ) {
        if (!isMine) {
            Text(
                text = "${message.senderName} ${formatShortChatTag(message.senderAccountId)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        ) {
            if (isMine && message.id.isNotBlank()) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_msg_${message.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete message",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .clip(RoundedCornerShape(DsRadius.md))
                    .background(
                        if (isMine) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainer,
                    )
                    .border(
                        DsStroke.hairline,
                        if (isMine) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        else MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(DsRadius.md),
                    )
                    .padding(horizontal = DsSpace.md, vertical = DsSpace.sm),
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isMine) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onBackground,
                )
                val ts = formatMsgTime(message.createdAt?.toDate()?.time)
                if (ts.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = ts,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
