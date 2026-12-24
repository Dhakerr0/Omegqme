package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.BannerAdContent
import com.example.ui.components.CompactBannerAdStrip
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LinkedStoresDialog
import com.example.ui.components.OmegameIcons
import com.example.ui.components.openExternalUrl
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.NetworkMonitor
import com.example.core.NotificationHelper
import com.example.core.performSignOut
import com.example.data.local.LootPulseDatabase
import com.example.data.local.StorePreferences
import com.example.data.model.DealItem
import com.example.data.remote.NetworkModule
import com.example.data.repository.AiSentimentRepository
import com.example.data.repository.AiSquadMatcher
import com.example.data.repository.CatalogRepository
import com.example.data.repository.ChatRepository
import com.example.data.repository.CommunityRepository
import com.example.data.repository.UserSyncRepository
import com.example.ui.components.AccountManagerDialog
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.DropsScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.GameDetailScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.screens.WishlistScreen
import com.example.ui.theme.LootPulseTheme
import com.example.ui.theme.OmegameThemes
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun LootPulseMainApp(
    currentUserId: String,
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { lazy { CredentialManager.create(context) } }

    val viewModel: LootPulseViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                val dbId = appCtx.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(dbId)
                val dao = LootPulseDatabase.getInstance(appCtx).dao()
                LootPulseViewModel(
                    appContext = appCtx,
                    userId = currentUserId,
                    catalogRepo = CatalogRepository(
                        gamerPowerApi = NetworkModule.gamerPowerApi,
                        cheapSharkApi = NetworkModule.cheapSharkApi,
                        dao = dao,
                    ),
                    userSyncRepo = UserSyncRepository(db = firestore, dao = dao),
                    communityRepo = CommunityRepository(db = firestore),
                    chatRepo = ChatRepository(db = firestore),
                    aiRepo = AiSentimentRepository(),
                    aiSquadMatcher = AiSquadMatcher(),
                    storePreferences = StorePreferences(appCtx),
                    networkMonitor = NetworkMonitor(appCtx),
                )
            }
        },
    )

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { }

    val requestNotifications = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val giveawaysState by viewModel.giveawaysState.collectAsStateWithLifecycle()
    val dealsState by viewModel.dealsState.collectAsStateWithLifecycle()
    val trendingState by viewModel.trendingState.collectAsStateWithLifecycle()
    val selectedPlatform by viewModel.selectedGiveawayPlatform.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedGiveawayType.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedStoreId by viewModel.selectedStoreId.collectAsStateWithLifecycle()
    val selectedSort by viewModel.selectedSort.collectAsStateWithLifecycle()
    val region by viewModel.region.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val profile by viewModel.profileState.collectAsStateWithLifecycle()
    val wishlist by viewModel.localWishlist.collectAsStateWithLifecycle()
    val alertsState by viewModel.alertsState.collectAsStateWithLifecycle()
    val claimedState by viewModel.claimedGiveawaysState.collectAsStateWithLifecycle()
    val claimedIds by viewModel.claimedIds.collectAsStateWithLifecycle()
    val totalSavedUsd by viewModel.totalSavedUsd.collectAsStateWithLifecycle()
    val selectedDetail by viewModel.selectedDetail.collectAsStateWithLifecycle()
    val aiSummaryState by viewModel.aiSummaryState.collectAsStateWithLifecycle()
    val storePrefs by viewModel.storePrefs.collectAsStateWithLifecycle()
    val communityPostsState by viewModel.communityPostsState.collectAsStateWithLifecycle()
    val myPlayerCard by viewModel.myPlayerCard.collectAsStateWithLifecycle()
    val friendshipsState by viewModel.friendshipsState.collectAsStateWithLifecycle()
    val randomMatchState by viewModel.randomMatchState.collectAsStateWithLifecycle()
    val coinLedgerState by viewModel.coinLedgerState.collectAsStateWithLifecycle()
    val isCreditingCoins by viewModel.isCreditingCoins.collectAsStateWithLifecycle()
    val adRewardError by viewModel.adRewardError.collectAsStateWithLifecycle()
    val lastCrateOutcome by viewModel.lastCrateOutcome.collectAsStateWithLifecycle()
    val isStoreBusy by viewModel.isStoreActionBusy.collectAsStateWithLifecycle()
    val publicGroupsState by viewModel.publicGroupsState.collectAsStateWithLifecycle()
    val myRoomsState by viewModel.myRoomsState.collectAsStateWithLifecycle()
    val activeChatRoom by viewModel.activeChatRoom.collectAsStateWithLifecycle()
    val activeChatMessagesState by viewModel.activeChatMessagesState.collectAsStateWithLifecycle()

    val wishlistedIds = remember(wishlist) { wishlist.map { it.gameId }.toSet() }
    val activeThemeId = storePrefs.activeThemeId
    val activeTheme = remember(activeThemeId) { OmegameThemes.byId(activeThemeId) }
    val isDoubleCoinsActive = (profile?.doubleCoinsUntilEpoch ?: 0L) > System.currentTimeMillis()
    val isAdFree = profile?.adFree == true &&
        (profile?.adFreePlan == "lifetime" || (profile?.adFreeUntilEpoch ?: 0L) > System.currentTimeMillis())

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var activeTab by remember { mutableStateOf(MainTab.DROPS) }
    var lastOpenedDeal by remember { mutableStateOf<DealItem?>(null) }
    var showLinkedStoresDialog by remember { mutableStateOf(false) }
    var showAccountManagerDialog by remember { mutableStateOf(false) }
    var bannerAdDismissed by remember { mutableStateOf(false) }
    var openAdDialogSignal by remember { mutableStateOf(0) }

    val featuredBannerAd = remember(giveawaysState, dealsState, claimedIds, region) {
        val topDrop = (giveawaysState as? UiState.Success)?.data
            ?.firstOrNull { !claimedIds.contains(it.giveawayId) && it.worthUsd > 0 }
        val topDeal = (dealsState as? UiState.Success)?.data
            ?.maxByOrNull { it.savingsPct }
        when {
            topDrop != null -> BannerAdContent(
                title = topDrop.title,
                subtitle = "${topDrop.platforms} • Free right now (${topDrop.worthLabel})",
                ctaLabel = "Claim",
                badgeText = "AD",
                imageUrl = topDrop.thumbnail.ifBlank { topDrop.image },
                targetUrl = topDrop.openGiveawayUrl,
            )
            topDeal != null -> BannerAdContent(
                title = topDeal.title,
                subtitle = "${topDeal.storeName} • -${topDeal.savingsPct.toInt()}% (${region.formatPrice(topDeal.salePrice)})",
                ctaLabel = "Deal",
                badgeText = "AD",
                imageUrl = topDeal.thumbUrl,
                targetUrl = topDeal.dealUrl,
            )
            else -> BannerAdContent(
                title = "Featured Official Deals",
                subtitle = "Verified PC & Console giveaways on GamerPower",
                ctaLabel = "Open",
                badgeText = "AD",
                imageUrl = null,
                targetUrl = "https://www.gamerpower.com/",
            )
        }
    }

    LootPulseTheme(themeId = activeThemeId) {
    val openRoom = activeChatRoom
    if (openRoom != null) {
        val friendshipsList = (friendshipsState as? UiState.Success)?.data ?: emptyList()
        val acceptedFriends = remember(friendshipsList) { friendshipsList.filter { it.status == "accepted" } }
        ChatRoomScreen(
            room = openRoom,
            currentUserId = currentUserId,
            messagesState = activeChatMessagesState,
            acceptedFriends = acceptedFriends,
            onBack = { viewModel.closeChatRoom() },
            onSendMessage = viewModel::sendChatMessage,
            onDeleteMessage = viewModel::deleteChatMessage,
            onInviteFriend = viewModel::inviteFriendToActiveGroup,
            onLeaveGroup = viewModel::leaveActiveGroup,
            onDeleteRoom = viewModel::deleteActiveRoom,
        )
        return@LootPulseTheme
    }

    val detailOpen = selectedDetail != null
    if (detailOpen && selectedDetail != null) {
        val currentGameId = (selectedDetail as? UiState.Success)?.data?.deal?.gameId ?: lastOpenedDeal?.gameId
        val friendshipsList = (friendshipsState as? UiState.Success)?.data ?: emptyList()
        GameDetailScreen(
            detailState = selectedDetail!!,
            aiState = aiSummaryState,
            currentUserId = currentUserId,
            communityPostsState = communityPostsState,
            randomMatchState = randomMatchState,
            friendships = friendshipsList,
            region = region,
            isWishlisted = currentGameId != null && wishlistedIds.contains(currentGameId),
            onBack = { viewModel.clearDetail() },
            onToggleWishlist = { viewModel.toggleWishlist(it) },
            onSaveAlert = { gid, title, target, pct, free ->
                viewModel.savePriceAlert(gid, title, target, pct, free)
            },
            onRequestNotificationPermission = requestNotifications,
            onAnalyzeAi = { viewModel.generateAiSentiment(it) },
            onCreatePost = { gameId, plat, tag, msg ->
                viewModel.postCommunityMessage(gameId, plat, tag, msg)
            },
            onDeletePost = { gameId, postId ->
                viewModel.deleteCommunityPost(gameId, postId)
            },
            onFindRandomPlayer = { gameId, plat ->
                viewModel.findRandomPlayer(preferredGameId = gameId, preferredPlatform = plat)
            },
            onAiRandomJoin = { gameId, gameTitle, plat ->
                viewModel.findRandomPlayer(
                    preferredGameId = gameId,
                    preferredPlatform = plat,
                    preferredGameTitle = gameTitle,
                    autoJoin = true,
                )
            },
            onSendFriendRequest = { targetUid, targetName, targetAcc ->
                viewModel.sendFriendRequest(targetUid, targetName, targetAcc)
            },
            onRetry = { lastOpenedDeal?.let { viewModel.openGameDetail(it) } },
        )
        return@LootPulseTheme
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                Column {
                    if (!bannerAdDismissed && !isAdFree) {
                        CompactBannerAdStrip(
                            ad = featuredBannerAd,
                            onOpen = { openExternalUrl(context, featuredBannerAd.targetUrl) },
                            onEarnCoins = {
                                activeTab = MainTab.STORE
                                openAdDialogSignal += 1
                            },
                            earnLabel = if (isDoubleCoinsActive) "+50" else "+25",
                            onDismiss = { bannerAdDismissed = true },
                        )
                    }
                    if (!useNavRail) {
                        HairlineDivider()
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.route}"),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        MainTab.DROPS -> DropsScreen(
                            giveawaysState = giveawaysState,
                            selectedPlatform = selectedPlatform,
                            selectedType = selectedType,
                            claimedIds = claimedIds,
                            totalSavedUsd = totalSavedUsd,
                            autoFreeWatchEnabled = storePrefs.autoFreeWatchEnabled,
                            linkedStoreIds = storePrefs.linkedStoreIds,
                            region = region,
                            isOnline = isOnline,
                            isRefreshing = isRefreshing,
                            onPlatformSelected = viewModel::setGiveawayPlatformFilter,
                            onTypeSelected = viewModel::setGiveawayTypeFilter,
                            onToggleClaim = viewModel::toggleClaimGiveaway,
                            onToggleAutoFreeWatch = { enabled ->
                                if (enabled) requestNotifications()
                                viewModel.toggleAutoFreeWatch(enabled)
                            },
                            onManageStores = { showLinkedStoresDialog = true },
                            onRefresh = viewModel::refreshAll,
                        )

                        MainTab.EXPLORE -> ExploreScreen(
                            dealsState = dealsState,
                            searchQuery = searchQuery,
                            selectedStoreId = selectedStoreId,
                            selectedSort = selectedSort,
                            wishlistedIds = wishlistedIds,
                            region = region,
                            isOnline = isOnline,
                            onSearchChange = viewModel::updateSearchQuery,
                            onStoreSelected = viewModel::selectStoreFilter,
                            onSortSelected = viewModel::selectSort,
                            onToggleWishlist = viewModel::toggleWishlist,
                            onOpenDetail = { deal ->
                                lastOpenedDeal = deal
                                viewModel.openGameDetail(deal)
                            },
                            onRetry = viewModel::refreshAll,
                        )

                        MainTab.COMMUNITY -> CommunityScreen(
                            currentUserId = currentUserId,
                            publicGroupsState = publicGroupsState,
                            myRoomsState = myRoomsState,
                            friendshipsState = friendshipsState,
                            myPlayerCard = myPlayerCard,
                            randomMatchState = randomMatchState,
                            isOnline = isOnline,
                            onEnsureGeneralLounge = viewModel::ensureGeneralLounge,
                            onOpenRoom = viewModel::openChatRoom,
                            onCreateGroup = viewModel::createGroupChat,
                            onStartPrivateChat = viewModel::startPrivateChat,
                            onFindRandomPlayer = { plat ->
                                viewModel.findRandomPlayer(preferredPlatform = plat)
                            },
                            onAiRandomJoin = { plat ->
                                viewModel.findRandomPlayer(preferredPlatform = plat, autoJoin = true)
                            },
                            onSendFriendRequest = { targetUid, targetName, targetAcc ->
                                viewModel.sendFriendRequest(targetUid, targetName, targetAcc)
                            },
                            onSaveAvailability = { available, plat, note ->
                                viewModel.updatePlayerAvailability(available, plat, note)
                            },
                        )

                        MainTab.STORE -> StoreScreen(
                            profile = profile,
                            activeThemeId = activeThemeId,
                            coinLedgerState = coinLedgerState,
                            featuredAd = featuredBannerAd,
                            isCreditingCoins = isCreditingCoins,
                            isStoreBusy = isStoreBusy,
                            adRewardError = adRewardError,
                            lastCrateOutcome = lastCrateOutcome,
                            openAdSignal = openAdDialogSignal,
                            onClearAdRewardError = viewModel::clearAdRewardError,
                            onClearCrateOutcome = viewModel::clearLastCrateOutcome,
                            onWatchAdReward = viewModel::awardAdRewardCoins,
                            onClaimMilestone = viewModel::claimAdMilestone,
                            onBuyDoubleCoins = viewModel::purchaseDoubleCoinsBoost,
                            onBuySpotlightPin = viewModel::purchaseSpotlightPin,
                            onBuyAiBoostPack = viewModel::purchaseAiBoostPack,
                            onOpenMysteryCrate = viewModel::openMysteryCrate,
                            onSelectOrUnlockCosmetic = viewModel::selectOrUnlockCosmetic,
                            onBuyAdFreeWithCoins = viewModel::purchaseAdFreeWithCoins,
                            onSelectOrUnlockTheme = viewModel::selectOrUnlockTheme,
                        )

                        MainTab.WISHLIST -> WishlistScreen(
                            currentUserId = currentUserId,
                            profile = profile,
                            wishlist = wishlist,
                            alertsState = alertsState,
                            claimedState = claimedState,
                            myPlayerCard = myPlayerCard,
                            friendshipsState = friendshipsState,
                            randomMatchState = randomMatchState,
                            totalSavedUsd = totalSavedUsd,
                            linkedStoreIds = storePrefs.linkedStoreIds,
                            region = region,
                            isOnline = isOnline,
                            onRegionSelected = viewModel::setRegion,
                            onManageStores = { showLinkedStoresDialog = true },
                            onOpenAccountManager = { showAccountManagerDialog = true },
                            onOpenDetail = { deal ->
                                lastOpenedDeal = deal
                                viewModel.openGameDetail(deal)
                            },
                            onRemoveWishlist = viewModel::toggleWishlist,
                            onUpdateNote = viewModel::updateNote,
                            onSaveAlert = viewModel::savePriceAlert,
                            onToggleAlert = viewModel::toggleAlert,
                            onDeleteAlert = viewModel::deleteAlert,
                            onSaveAvailability = { available, plat, note ->
                                viewModel.updatePlayerAvailability(available, plat, note)
                            },
                            onFindRandomPlayer = { plat ->
                                viewModel.findRandomPlayer(preferredPlatform = plat)
                            },
                            onAiRandomJoin = { plat ->
                                viewModel.findRandomPlayer(preferredPlatform = plat, autoJoin = true)
                            },
                            onSendFriendRequest = { targetUid, targetName, targetAcc ->
                                viewModel.sendFriendRequest(targetUid, targetName, targetAcc)
                            },
                            onAcceptFriendRequest = viewModel::acceptFriendRequest,
                            onRemoveFriendship = viewModel::removeFriendship,
                            onStartPrivateChat = viewModel::startPrivateChat,
                            onRequestNotificationPermission = requestNotifications,
                            onSyncNow = viewModel::refreshAll,
                            onSignOut = {
                                performSignOut(
                                    credentialManager = credentialManager.value,
                                    scope = scope,
                                    onSignOutComplete = onSignedOut,
                                )
                            },
                        )
                    }
                }
            }
        }

        if (showLinkedStoresDialog) {
            LinkedStoresDialog(
                linkedStoreIds = storePrefs.linkedStoreIds,
                onToggleStore = viewModel::toggleLinkedStore,
                onDismiss = { showLinkedStoresDialog = false },
            )
        }

        if (showAccountManagerDialog) {
            AccountManagerDialog(
                profile = profile,
                region = region,
                linkedStoresCount = storePrefs.linkedStoreIds.size,
                activeThemeName = activeTheme.name,
                onSaveDisplayName = viewModel::updateDisplayName,
                onRegionSelected = viewModel::setRegion,
                onOpenStore = { activeTab = MainTab.STORE },
                onManageStores = { showLinkedStoresDialog = true },
                onClearCache = viewModel::clearLocalCache,
                onDeleteAccountData = {
                    viewModel.deleteAccountData {
                        performSignOut(
                            credentialManager = credentialManager.value,
                            scope = scope,
                            onSignOutComplete = onSignedOut,
                        )
                    }
                },
                onSignOut = {
                    performSignOut(
                        credentialManager = credentialManager.value,
                        scope = scope,
                        onSignOutComplete = onSignedOut,
                    )
                },
                onDismiss = { showAccountManagerDialog = false },
            )
        }
    }
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean) = when (tab) {
    MainTab.DROPS -> if (selected) OmegameIcons.DropTag else Icons.Outlined.CardGiftcard
    MainTab.EXPLORE -> if (selected) Icons.Rounded.Explore else Icons.Outlined.Explore
    MainTab.COMMUNITY -> if (selected) Icons.Rounded.Forum else Icons.Outlined.Forum
    MainTab.STORE -> if (selected) Icons.Rounded.Storefront else Icons.Outlined.Storefront
    MainTab.WISHLIST -> if (selected) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder
}
