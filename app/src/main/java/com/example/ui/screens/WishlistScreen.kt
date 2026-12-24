package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.DsLayout
import com.example.ui.theme.DsSpace
import com.example.core.LinkedStoreCatalog
import com.example.core.RegionCurrency
import com.example.data.model.ClaimedGiveawayDoc
import com.example.data.model.DealItem
import com.example.data.model.FriendshipDoc
import com.example.data.model.PlayerCardDoc
import com.example.data.model.PriceAlertDoc
import com.example.data.model.UserProfileDoc
import com.example.data.model.WishlistEntry
import com.example.ui.RandomMatchState
import com.example.ui.UiState
import com.example.ui.components.EmptyPlaceholderState
import com.example.ui.components.FriendsHubContent
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.StoreBadgePill
import com.example.ui.components.openExternalUrl
import kotlin.math.roundToInt

@Composable
fun WishlistScreen(
    currentUserId: String,
    profile: UserProfileDoc?,
    wishlist: List<WishlistEntry>,
    alertsState: UiState<List<PriceAlertDoc>>,
    claimedState: UiState<List<ClaimedGiveawayDoc>>,
    myPlayerCard: PlayerCardDoc?,
    friendshipsState: UiState<List<FriendshipDoc>>,
    randomMatchState: RandomMatchState,
    totalSavedUsd: Double,
    linkedStoreIds: Set<String>,
    region: RegionCurrency,
    isOnline: Boolean,
    onRegionSelected: (RegionCurrency) -> Unit,
    onManageStores: () -> Unit,
    onOpenAccountManager: () -> Unit,
    onOpenDetail: (DealItem) -> Unit,
    onRemoveWishlist: (DealItem) -> Unit,
    onUpdateNote: (String, String) -> Unit,
    onSaveAlert: (gameId: String, gameTitle: String, targetPriceUsd: Double, minDiscountPct: Int, notifyOnFree: Boolean) -> Unit,
    onToggleAlert: (PriceAlertDoc) -> Unit,
    onDeleteAlert: (String) -> Unit,
    onSaveAvailability: (available: Boolean, platform: String, statusNote: String) -> Unit,
    onFindRandomPlayer: (preferredPlatform: String) -> Unit,
    onAiRandomJoin: (preferredPlatform: String) -> Unit,
    onSendFriendRequest: (targetUserId: String, targetName: String, targetAccountId: String) -> Unit,
    onAcceptFriendRequest: (pairId: String) -> Unit,
    onRemoveFriendship: (pairId: String) -> Unit,
    onStartPrivateChat: (peerUserId: String, peerName: String, peerAccountId: String?) -> Unit = { _, _, _ -> },
    onRequestNotificationPermission: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var sectionIndex by remember { mutableIntStateOf(0) }
    var editingNoteEntry by remember { mutableStateOf<WishlistEntry?>(null) }
    var creatingAlertEntry by remember { mutableStateOf<WishlistEntry?>(null) }

    val alertsList = (alertsState as? UiState.Success)?.data ?: emptyList()
    val claimedList = (claimedState as? UiState.Success)?.data ?: emptyList()
    val friendshipsList = (friendshipsState as? UiState.Success)?.data ?: emptyList()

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
                        .padding(start = DsLayout.screenGutter, end = DsSpace.sm, top = DsSpace.md, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "My Vault",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                    Text(
                        text = profile?.displayName ?: "Signed in with Google",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    profile?.accountId?.takeIf { it.isNotBlank() }?.let { accId ->
                        val accNumLabel = profile.accountNumber?.let { " (#$it)" }.orEmpty()
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    val cm = context.getSystemService(ClipboardManager::class.java)
                                    cm?.setPrimaryClip(ClipData.newPlainText("Account ID", accId))
                                    Toast.makeText(context, "Copied ID: $accId$accNumLabel", Toast.LENGTH_SHORT).show()
                                }
                                .testTag("account_id_badge"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "ID: $accId$accNumLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                                Spacer(Modifier.width(5.dp))
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy account ID",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                    }
                }
                IconButton(onClick = onOpenAccountManager, modifier = Modifier.testTag("open_account_manager_button")) {
                    Icon(
                        Icons.Outlined.ManageAccounts,
                        contentDescription = "Account Manager",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(onClick = onSyncNow, modifier = Modifier.testTag("sync_vault_button")) {
                    Icon(
                        Icons.Rounded.Sync,
                        contentDescription = "Sync now",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = onSignOut, modifier = Modifier.testTag("sign_out_button")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Sign out",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (!isOnline) {
            item { OfflineStatusBanner() }
        }

        // Savings summary + Region selector
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                    .padding(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "FREE GAMES CLAIMED VALUE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = region.formatPrice(totalSavedUsd),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = "${claimedList.size} Claimed • ${wishlist.size} Saved",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Region:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    RegionCurrency.entries.forEach { curr ->
                        FilterChip(
                            selected = region == curr,
                            onClick = { onRegionSelected(curr) },
                            label = { Text(curr.code, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.secondary,
                            ),
                        )
                    }
                }
            }
        }

        // Linked Game Stores Card (sign in to official Steam, Epic, GOG, console stores)
        item {
            val activeStores = remember(linkedStoreIds) {
                LinkedStoreCatalog.stores.filter { it.id in linkedStoreIds }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    .padding(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Linked Game Stores (${activeStores.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Sign in to Steam, Epic, GOG & more for 1-tap claims",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onManageStores,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("vault_manage_stores_button"),
                    ) {
                        Text("Sign in", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (activeStores.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(activeStores, key = { it.id }) { store ->
                            Surface(
                                color = store.color.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { openExternalUrl(context, store.signInUrl) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(store.color),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = store.shortName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = store.color,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Segmented tabs: Wishlist | Alerts | Claimed | Friends
        item {
            val friendBadge = friendshipsList.count { it.status == "accepted" || (it.status == "pending" && it.recipientId == currentUserId) }
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val tabs = listOf(
                    "Wishlist (${wishlist.size})",
                    "Alerts (${alertsList.size})",
                    "Claimed (${claimedList.size})",
                    "Friends ($friendBadge)",
                )
                items(tabs.indices.toList()) { idx ->
                    FilterChip(
                        selected = sectionIndex == idx,
                        onClick = { sectionIndex = idx },
                        label = {
                            Text(
                                tabs[idx],
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.testTag("vault_tab_$idx"),
                    )
                }
            }
        }

        when (sectionIndex) {
            0 -> {
                if (wishlist.isEmpty()) {
                    item {
                        EmptyPlaceholderState(
                            icon = Icons.Outlined.BookmarkBorder,
                            title = "Your wishlist is empty",
                            subtitle = "Tap the heart on any deal in Explore to cache prices, ratings, and offline notes here.",
                        )
                    }
                } else {
                    items(wishlist, key = { it.gameId }) { entry ->
                        val asDeal = DealItem(
                            gameId = entry.gameId,
                            dealId = "",
                            storeId = "1",
                            storeName = entry.storeName,
                            title = entry.title,
                            salePrice = entry.salePrice,
                            normalPrice = entry.normalPrice,
                            savingsPct = entry.savingsPct,
                            dealRating = 0.0,
                            metacriticScore = entry.metacriticScore,
                            steamRatingPct = entry.steamRatingPct,
                            steamRatingText = "",
                            steamRatingCount = 0,
                            steamAppId = "",
                            thumbUrl = entry.thumbUrl,
                            dealUrl = entry.dealUrl,
                            releaseDateEpoch = 0L,
                            cheapestEver = entry.cheapestEver,
                        )
                        WishlistItemCard(
                            entry = entry,
                            region = region,
                            onOpen = { onOpenDetail(asDeal) },
                            onEditNote = { editingNoteEntry = entry },
                            onSetAlert = {
                                onRequestNotificationPermission()
                                creatingAlertEntry = entry
                            },
                            onRemove = { onRemoveWishlist(asDeal) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            1 -> {
                if (alertsList.isEmpty()) {
                    item {
                        EmptyPlaceholderState(
                            icon = Icons.Outlined.Notifications,
                            title = "No active alerts yet",
                            subtitle = "Open any game or tap the bell on a wishlisted title to get notified when it drops free or hits your target price.",
                        )
                    }
                } else {
                    items(alertsList, key = { it.id.ifBlank { it.gameId } }) { alert ->
                        AlertRuleCard(
                            alert = alert,
                            region = region,
                            onToggle = { onToggleAlert(alert) },
                            onDelete = { onDeleteAlert(alert.id.ifBlank { "alert_${alert.gameId}" }) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            2 -> {
                if (claimedList.isEmpty()) {
                    item {
                        EmptyPlaceholderState(
                            icon = Icons.Outlined.CardGiftcard,
                            title = "No claimed free games yet",
                            subtitle = "Head to Free Drops, claim a premium giveaway, and tap Mark Owned to build your vault.",
                        )
                    }
                } else {
                    items(claimedList, key = { it.giveawayId }) { claim ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 5.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .clickable { openExternalUrl(context, claim.claimUrl) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AsyncImage(
                                model = claim.thumbnail,
                                contentDescription = claim.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(72.dp)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = claim.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = claim.platforms,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Claimed",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (claim.worthUsd > 0) "Saved ${region.formatPrice(claim.worthUsd)}" else "FREE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
            3 -> {
                item {
                    FriendsHubContent(
                        currentUserId = currentUserId,
                        myPlayerCard = myPlayerCard,
                        friendshipsState = friendshipsState,
                        randomMatchState = randomMatchState,
                        onSaveAvailability = onSaveAvailability,
                        onFindRandomPlayer = onFindRandomPlayer,
                        onAiRandomJoin = onAiRandomJoin,
                        onSendFriendRequest = onSendFriendRequest,
                        onAcceptRequest = onAcceptFriendRequest,
                        onRemoveFriendship = onRemoveFriendship,
                        onStartPrivateChat = onStartPrivateChat,
                    )
                }
            }
        }
    }
    }

    editingNoteEntry?.let { entry ->
        var noteText by remember(entry.gameId) { mutableStateOf(entry.personalNote) }
        AlertDialog(
            onDismissRequest = { editingNoteEntry = null },
            title = { Text("Personal Note") },
            text = {
                Column {
                    Text(entry.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it.take(500) },
                        label = { Text("Offline-synced note") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateNote(entry.gameId, noteText)
                    editingNoteEntry = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingNoteEntry = null }) { Text("Cancel") }
            },
        )
    }

    creatingAlertEntry?.let { entry ->
        AlertRuleDialog(
            gameTitle = entry.title,
            defaultTargetPrice = (entry.salePrice * 0.75).coerceAtLeast(1.0),
            onDismiss = { creatingAlertEntry = null },
            onConfirm = { targetPrice, minPct, notifyFree ->
                onSaveAlert(entry.gameId, entry.title, targetPrice, minPct, notifyFree)
                creatingAlertEntry = null
            },
        )
    }
}

@Composable
private fun WishlistItemCard(
    entry: WishlistEntry,
    region: RegionCurrency,
    onOpen: () -> Unit,
    onEditNote: () -> Unit,
    onSetAlert: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = entry.thumbUrl,
                contentDescription = entry.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(84.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                StoreBadgePill(storeName = entry.storeName)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = region.formatPrice(entry.salePrice),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Low ${region.formatPrice(entry.cheapestEver)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (entry.personalNote.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Note: ${entry.personalNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            OutlinedButton(
                onClick = onEditNote,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier.height(48.dp),
            ) {
                Icon(Icons.Outlined.EditNote, contentDescription = "Edit note", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Note", style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = onSetAlert,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier.height(48.dp),
            ) {
                Icon(Icons.Rounded.AddAlert, contentDescription = "Set alert", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Alert", style = MaterialTheme.typography.labelMedium)
            }
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Remove from wishlist",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun AlertRuleCard(
    alert: PriceAlertDoc,
    region: RegionCurrency,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = alert.gameTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val ruleText = buildString {
                if (alert.notifyOnFree) append("Free alert • ")
                append("Under ${region.formatPrice(alert.targetPriceUsd)} or ≥${alert.minDiscountPercent}% off")
            }
            Text(
                text = ruleText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Switch(checked = alert.enabled, onCheckedChange = { onToggle() })
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Outlined.DeleteOutline,
                contentDescription = "Delete alert",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun AlertRuleDialog(
    gameTitle: String,
    defaultTargetPrice: Double,
    onDismiss: () -> Unit,
    onConfirm: (targetPriceUsd: Double, minDiscountPct: Int, notifyOnFree: Boolean) -> Unit,
) {
    var targetPrice by remember { mutableFloatStateOf(defaultTargetPrice.toFloat().coerceIn(0f, 70f)) }
    var minDiscount by remember { mutableFloatStateOf(50f) }
    var notifyFree by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Price & Free Alert") },
        text = {
            Column {
                Text(gameTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(12.dp))
                Text(
                    "Notify when under $${"%.2f".format(targetPrice)} USD",
                    style = MaterialTheme.typography.bodySmall,
                )
                Slider(
                    value = targetPrice,
                    onValueChange = { targetPrice = it },
                    valueRange = 0f..70f,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Or at least ${minDiscount.roundToInt()}% off",
                    style = MaterialTheme.typography.bodySmall,
                )
                Slider(
                    value = minDiscount,
                    onValueChange = { minDiscount = it },
                    valueRange = 10f..95f,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { notifyFree = !notifyFree },
                ) {
                    Checkbox(checked = notifyFree, onCheckedChange = { notifyFree = it })
                    Text("Always notify if game becomes FREE", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(targetPrice.toDouble(), minDiscount.roundToInt(), notifyFree) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) { Text("Enable Alert") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
