package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.LinkedStoreCatalog
import com.example.core.NetworkMonitor
import com.example.core.NotificationHelper
import com.example.core.RegionCurrency
import com.example.data.local.StorePreferences
import com.example.data.local.StorePrefsSnapshot
import com.example.data.model.ChatMessageDoc
import com.example.data.model.ChatRoomDoc
import com.example.data.model.ClaimedGiveawayDoc
import com.example.data.model.CoinLedgerEntryDoc
import com.example.data.model.CommunityPostDoc
import com.example.data.model.DealItem
import com.example.data.model.FriendshipDoc
import com.example.data.model.GameDetailBundle
import com.example.data.model.GiveawayItem
import com.example.data.model.PlayerCardDoc
import com.example.data.model.PriceAlertDoc
import com.example.data.model.UserProfileDoc
import com.example.data.model.WishlistEntry
import com.example.data.repository.AiSentimentRepository
import com.example.data.repository.AiSquadMatcher
import com.example.data.repository.CatalogRepository
import com.example.data.repository.ChatRepository
import com.example.data.repository.CommunityRepository
import com.example.data.repository.UserSyncRepository
import com.example.ui.theme.AdMilestone
import com.example.ui.theme.CrateOutcome
import com.example.ui.theme.OmegameThemeOption
import com.example.ui.theme.OmegameThemes
import com.example.ui.theme.StoreCatalog
import com.example.ui.theme.StoreCosmeticItem
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "LootPulseVM"

class LootPulseViewModel(
    private val appContext: Context,
    val userId: String,
    private val catalogRepo: CatalogRepository,
    private val userSyncRepo: UserSyncRepository,
    private val communityRepo: CommunityRepository,
    private val chatRepo: ChatRepository,
    private val aiRepo: AiSentimentRepository,
    private val aiSquadMatcher: AiSquadMatcher,
    private val storePreferences: StorePreferences,
    networkMonitor: NetworkMonitor,
) : ViewModel() {

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnlineFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = networkMonitor.isCurrentlyOnline(),
        )

    val storePrefs: StateFlow<StorePrefsSnapshot> = storePreferences.prefsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = StorePrefsSnapshot(),
        )

    private var notifiedFreeDropIds = mutableSetOf<String>()

    private val _giveawaysState = MutableStateFlow<UiState<List<GiveawayItem>>>(UiState.Loading)
    val giveawaysState: StateFlow<UiState<List<GiveawayItem>>> = _giveawaysState.asStateFlow()

    private val _dealsState = MutableStateFlow<UiState<List<DealItem>>>(UiState.Loading)
    val dealsState: StateFlow<UiState<List<DealItem>>> = _dealsState.asStateFlow()

    private val _trendingState = MutableStateFlow<UiState<List<DealItem>>>(UiState.Loading)
    val trendingState: StateFlow<UiState<List<DealItem>>> = _trendingState.asStateFlow()

    private val _selectedGiveawayPlatform = MutableStateFlow("all")
    val selectedGiveawayPlatform: StateFlow<String> = _selectedGiveawayPlatform.asStateFlow()

    private val _selectedGiveawayType = MutableStateFlow("all")
    val selectedGiveawayType: StateFlow<String> = _selectedGiveawayType.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedStoreId = MutableStateFlow<String?>(null)
    val selectedStoreId: StateFlow<String?> = _selectedStoreId.asStateFlow()

    private val _selectedSort = MutableStateFlow("Deal Rating")
    val selectedSort: StateFlow<String> = _selectedSort.asStateFlow()

    private val _region = MutableStateFlow(RegionCurrency.USD)
    val region: StateFlow<RegionCurrency> = _region.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _syncErrorMessage = MutableStateFlow<String?>(null)
    val syncErrorMessage: StateFlow<String?> = _syncErrorMessage.asStateFlow()

    // Detail screen state
    private val _selectedDetail = MutableStateFlow<UiState<GameDetailBundle>?>(null)
    val selectedDetail: StateFlow<UiState<GameDetailBundle>?> = _selectedDetail.asStateFlow()

    private val _aiSummaryState = MutableStateFlow<AiSummaryState>(AiSummaryState.Idle)
    val aiSummaryState: StateFlow<AiSummaryState> = _aiSummaryState.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    // Gate heavy Firestore & Room snapshot listeners until after the first UI frame commits
    private val syncStarted = MutableStateFlow(false)

    // Firestore-backed streams with two-tier CancellationException unwrapping
    @OptIn(ExperimentalCoroutinesApi::class)
    val profileState: StateFlow<UserProfileDoc?> = syncStarted
        .flatMapLatest { started ->
            if (!started) emptyFlow()
            else userSyncRepo.observeProfile()
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    _syncErrorMessage.value = (fsError ?: error).message ?: "Profile sync paused."
                    emit(null)
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val localWishlist: StateFlow<List<WishlistEntry>> = syncStarted
        .flatMapLatest { started ->
            if (!started) emptyFlow() else userSyncRepo.observeLocalWishlist(userId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val alertsState: StateFlow<UiState<List<PriceAlertDoc>>> = syncStarted
        .flatMapLatest { started ->
            if (!started) emptyFlow()
            else userSyncRepo.observeAlerts()
                .map<List<PriceAlertDoc>, UiState<List<PriceAlertDoc>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).message ?: "Unable to sync alerts."))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val claimedGiveawaysState: StateFlow<UiState<List<ClaimedGiveawayDoc>>> = syncStarted
        .flatMapLatest { started ->
            if (!started) emptyFlow()
            else userSyncRepo.observeClaimedGiveaways()
                .map<List<ClaimedGiveawayDoc>, UiState<List<ClaimedGiveawayDoc>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).message ?: "Unable to sync claimed vault."))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val claimedIds: StateFlow<Set<String>> = claimedGiveawaysState
        .map { state ->
            if (state is UiState.Success) state.data.map { it.giveawayId }.toSet() else emptySet()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val totalSavedUsd: StateFlow<Double> = claimedGiveawaysState
        .map { state ->
            if (state is UiState.Success) state.data.sumOf { it.worthUsd } else 0.0
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0.0)

    private val _communityPostsState = MutableStateFlow<UiState<List<CommunityPostDoc>>>(UiState.Success(emptyList()))
    val communityPostsState: StateFlow<UiState<List<CommunityPostDoc>>> = _communityPostsState.asStateFlow()

    private val _randomMatchState = MutableStateFlow<RandomMatchState>(RandomMatchState.Idle)
    val randomMatchState: StateFlow<RandomMatchState> = _randomMatchState.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val myPlayerCard: StateFlow<PlayerCardDoc?> = syncStarted
        .flatMapLatest { started ->
            if (!started) emptyFlow()
            else communityRepo.observeMyPlayerCard()
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(null)
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val friendshipsState: StateFlow<UiState<List<FriendshipDoc>>> = syncStarted
        .flatMapLatest { started ->
            if (!started) emptyFlow()
            else communityRepo.observeFriendships()
                .map<List<FriendshipDoc>, UiState<List<FriendshipDoc>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).message ?: "Unable to sync friends."))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val coinLedgerState: StateFlow<UiState<List<CoinLedgerEntryDoc>>> = syncStarted
        .flatMapLatest { started ->
            if (!started) emptyFlow()
            else userSyncRepo.observeCoinLedger()
                .map<List<CoinLedgerEntryDoc>, UiState<List<CoinLedgerEntryDoc>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).message ?: "Unable to load coin activity."))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val publicGroupsState: StateFlow<UiState<List<ChatRoomDoc>>> = syncStarted
        .flatMapLatest { started ->
            if (!started) emptyFlow()
            else chatRepo.observePublicGroups()
                .map<List<ChatRoomDoc>, UiState<List<ChatRoomDoc>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).message ?: "Unable to load public groups."))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val myRoomsState: StateFlow<UiState<List<ChatRoomDoc>>> = syncStarted
        .flatMapLatest { started ->
            if (!started) emptyFlow()
            else chatRepo.observeMyRooms()
                .map<List<ChatRoomDoc>, UiState<List<ChatRoomDoc>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).message ?: "Unable to load your chats."))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _activeChatRoom = MutableStateFlow<ChatRoomDoc?>(null)
    val activeChatRoom: StateFlow<ChatRoomDoc?> = _activeChatRoom.asStateFlow()

    private val _activeChatMessagesState = MutableStateFlow<UiState<List<ChatMessageDoc>>>(UiState.Success(emptyList()))
    val activeChatMessagesState: StateFlow<UiState<List<ChatMessageDoc>>> = _activeChatMessagesState.asStateFlow()

    private val seenRandomUserIds = mutableSetOf<String>()
    private var chatMessagesJob: Job? = null
    private var communityPostsJob: Job? = null
    private var searchJob: Job? = null
    private var remoteWishlistJob: Job? = null
    private var generalLoungeEnsured = false
    private var cachedGiveaways: List<GiveawayItem> = emptyList()
    private var cachedDeals: List<DealItem> = emptyList()

    init {
        bootstrap()
    }

    private fun bootstrap() {
        // Defer Room, Firestore snapshot listeners, and Retrofit work past initial frame commits
        viewModelScope.launch {
            delay(180L)
            syncStarted.value = true

            launch {
                catalogRepo.cachedGiveawaysFlow.collect { list ->
                    cachedGiveaways = list
                    if (_giveawaysState.value is UiState.Loading && list.isNotEmpty()) {
                        _giveawaysState.value = UiState.Success(applyGiveawayFilters(list))
                    }
                }
            }
            launch {
                catalogRepo.cachedDealsFlow.collect { list ->
                    cachedDeals = list
                    if (_dealsState.value is UiState.Loading && list.isNotEmpty()) {
                        _dealsState.value = UiState.Success(list)
                    }
                    if (_trendingState.value is UiState.Loading && list.isNotEmpty()) {
                        _trendingState.value = UiState.Success(list.sortedByDescending { it.steamRatingPct * 0.6 + it.dealRating * 4.0 })
                    }
                }
            }

            withContext(Dispatchers.IO) {
                val profileResult = userSyncRepo.ensureUserProfile()
                profileResult.onSuccess { profile ->
                    _region.value = RegionCurrency.fromCode(profile.preferredRegion)
                }.onFailure { err ->
                    _syncErrorMessage.value = err.message
                }
            }
        }

        remoteWishlistJob = viewModelScope.launch {
            delay(250L)
            userSyncRepo.observeRemoteWishlist()
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.w(TAG, "Wishlist remote sync unavailable; using Room offline cache.", error)
                }
                .collect { }
        }

        viewModelScope.launch {
            delay(320L)
            refreshAll()
        }

        // Automatically re-sync whenever connectivity returns
        viewModelScope.launch {
            var previouslyOnline = isOnline.value
            isOnline.collect { online ->
                if (online && !previouslyOnline) {
                    _toastMessages.tryEmit("Back online — syncing live prices & vault.")
                    refreshAll()
                }
                previouslyOnline = online
            }
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _isRefreshing.value = true
            _syncErrorMessage.value = null
            val gResult = catalogRepo.refreshGiveaways()
            gResult.onSuccess { list ->
                cachedGiveaways = list
                _giveawaysState.value = UiState.Success(applyGiveawayFilters(list))
            }.onFailure { err ->
                if (cachedGiveaways.isNotEmpty()) {
                    _giveawaysState.value = UiState.Success(applyGiveawayFilters(cachedGiveaways))
                } else {
                    _giveawaysState.value = UiState.Error(err.localizedMessage ?: "Unable to load free giveaways.")
                }
            }

            val dResult = catalogRepo.searchDeals(
                query = _searchQuery.value,
                storeId = _selectedStoreId.value,
                sortBy = _selectedSort.value,
                pageSize = 40,
            )
            dResult.onSuccess { list ->
                if (_searchQuery.value.isBlank() && _selectedStoreId.value == null) {
                    cachedDeals = list
                }
                _dealsState.value = UiState.Success(list)
                _trendingState.value = UiState.Success(
                    list.sortedByDescending { it.steamRatingPct * 0.6 + it.dealRating * 4.0 + it.metacriticScore * 0.3 },
                )
                evaluateAlerts(list, cachedGiveaways)
            }.onFailure { err ->
                if (cachedDeals.isNotEmpty()) {
                    _dealsState.value = UiState.Success(cachedDeals)
                    _trendingState.value = UiState.Success(cachedDeals)
                } else {
                    val msg = err.localizedMessage ?: "Unable to load game deals."
                    _dealsState.value = UiState.Error(msg)
                    _trendingState.value = UiState.Error(msg)
                }
            }
            _isRefreshing.value = false
        }
    }

    fun toggleAutoFreeWatch(enabled: Boolean) {
        viewModelScope.launch {
            storePreferences.setAutoFreeWatchEnabled(enabled)
            _toastMessages.tryEmit(
                if (enabled) "Auto-Free Watch ON — alerting you when paid games drop free."
                else "Auto-Free Watch paused.",
            )
            if (enabled && cachedGiveaways.isNotEmpty()) {
                evaluateAlerts(cachedDeals, cachedGiveaways)
            }
        }
    }

    fun toggleLinkedStore(storeId: String) {
        viewModelScope.launch {
            storePreferences.toggleLinkedStore(storeId)
            if (cachedGiveaways.isNotEmpty()) {
                _giveawaysState.value = UiState.Success(applyGiveawayFilters(cachedGiveaways))
            }
        }
    }

    fun setGiveawayPlatformFilter(platform: String) {
        _selectedGiveawayPlatform.value = platform
        if (cachedGiveaways.isNotEmpty()) {
            _giveawaysState.value = UiState.Success(applyGiveawayFilters(cachedGiveaways))
        }
    }

    fun setGiveawayTypeFilter(type: String) {
        _selectedGiveawayType.value = type
        if (cachedGiveaways.isNotEmpty()) {
            _giveawaysState.value = UiState.Success(applyGiveawayFilters(cachedGiveaways))
        }
    }

    private fun applyGiveawayFilters(source: List<GiveawayItem>): List<GiveawayItem> {
        val plat = _selectedGiveawayPlatform.value.lowercase()
        val type = _selectedGiveawayType.value.lowercase()
        return source.filter { item ->
            val p = item.platforms.lowercase()
            val platOk = when (plat) {
                "all" -> true
                "pc" -> listOf(
                    "pc", "steam", "epic", "gog", "itch", "ubisoft", "ea", "battle", "amazon", "prime", "legacy",
                ).any { it in p }
                "steam" -> "steam" in p
                "epic" -> "epic" in p
                "gog" -> "gog" in p
                "itch" -> "itch" in p
                "amazon" -> "amazon" in p || "prime" in p
                "console" -> listOf("playstation", "ps4", "ps5", "xbox", "switch", "nintendo").any { it in p }
                "mobile" -> listOf("android", "ios").any { it in p }
                else -> plat in p
            }
            val typeOk = when (type) {
                "all" -> true
                "game" -> "game" in item.type.lowercase()
                "dlc" -> "dlc" in item.type.lowercase() || "loot" in item.type.lowercase()
                else -> true
            }
            platOk && typeOk
        }.sortedWith(
            compareByDescending<GiveawayItem> {
                LinkedStoreCatalog.matchesLinkedStore(it.platforms, storePrefs.value.linkedStoreIds)
            }.thenByDescending { it.worthUsd },
        )
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350L)
            runDealSearch()
        }
    }

    fun selectStoreFilter(storeId: String?) {
        _selectedStoreId.value = if (_selectedStoreId.value == storeId) null else storeId
        searchJob?.cancel()
        searchJob = viewModelScope.launch { runDealSearch() }
    }

    fun selectSort(sortBy: String) {
        _selectedSort.value = sortBy
        searchJob?.cancel()
        searchJob = viewModelScope.launch { runDealSearch() }
    }

    private suspend fun runDealSearch() {
        _dealsState.value = UiState.Loading
        val result = catalogRepo.searchDeals(
            query = _searchQuery.value,
            storeId = _selectedStoreId.value,
            sortBy = _selectedSort.value,
            pageSize = 35,
        )
        result.onSuccess { list ->
            _dealsState.value = UiState.Success(list)
        }.onFailure { err ->
            val q = _searchQuery.value.trim().lowercase()
            val fallback = cachedDeals.filter {
                (q.isBlank() || q in it.title.lowercase()) &&
                    (_selectedStoreId.value == null || it.storeId == _selectedStoreId.value)
            }
            if (fallback.isNotEmpty()) {
                _dealsState.value = UiState.Success(fallback)
                _toastMessages.tryEmit("Showing cached offline deals.")
            } else {
                _dealsState.value = UiState.Error(err.localizedMessage ?: "Search failed.")
            }
        }
    }

    fun setRegion(currency: RegionCurrency) {
        _region.value = currency
        viewModelScope.launch {
            userSyncRepo.updateRegionPreference(currency.code)
                .onSuccess { _toastMessages.tryEmit("Currency switched to ${currency.code}") }
                .onFailure { _toastMessages.tryEmit("Saved locally — reconnect to sync region.") }
        }
    }

    fun updateDisplayName(newName: String) {
        viewModelScope.launch {
            userSyncRepo.updateDisplayName(newName)
                .onSuccess { _toastMessages.tryEmit("Display name updated.") }
                .onFailure { err -> _toastMessages.tryEmit(err.message ?: "Could not update name.") }
        }
    }

    private val _isCreditingCoins = MutableStateFlow(false)
    val isCreditingCoins: StateFlow<Boolean> = _isCreditingCoins.asStateFlow()

    private val _adRewardError = MutableStateFlow<String?>(null)
    val adRewardError: StateFlow<String?> = _adRewardError.asStateFlow()

    private val _lastCrateOutcome = MutableStateFlow<CrateOutcome?>(null)
    val lastCrateOutcome: StateFlow<CrateOutcome?> = _lastCrateOutcome.asStateFlow()

    private val _isStoreActionBusy = MutableStateFlow(false)
    val isStoreActionBusy: StateFlow<Boolean> = _isStoreActionBusy.asStateFlow()

    fun clearAdRewardError() {
        _adRewardError.value = null
    }

    fun clearLastCrateOutcome() {
        _lastCrateOutcome.value = null
    }

    fun awardAdRewardCoins(onSuccess: (earned: Long) -> Unit = {}) {
        if (_isCreditingCoins.value) return
        _isCreditingCoins.value = true
        _adRewardError.value = null
        viewModelScope.launch {
            userSyncRepo.awardAdRewardCoins(
                baseAmount = StoreCatalog.BASE_AD_REWARD_COINS,
                adLabel = "Watched sponsored ad",
            )
                .onSuccess { (newBal, earned) ->
                    _isCreditingCoins.value = false
                    val tag = if (earned > StoreCatalog.BASE_AD_REWARD_COINS) " (2x Boost!)" else ""
                    _toastMessages.tryEmit("+$earned coins earned$tag Balance: $newBal")
                    onSuccess(earned)
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: err.message ?: "Could not credit coins. Check your connection and retry."
                    _isCreditingCoins.value = false
                    _adRewardError.value = msg
                    _toastMessages.tryEmit(msg)
                }
        }
    }

    fun claimAdMilestone(milestone: AdMilestone) {
        if (_isStoreActionBusy.value) return
        _isStoreActionBusy.value = true
        viewModelScope.launch {
            userSyncRepo.claimAdMilestone(milestone)
                .onSuccess { newBal ->
                    _toastMessages.tryEmit("Claimed +${milestone.rewardCoins} coins! Balance: $newBal")
                }
                .onFailure { err ->
                    _toastMessages.tryEmit(err.message ?: "Milestone not ready yet.")
                }
            _isStoreActionBusy.value = false
        }
    }

    fun purchaseDoubleCoinsBoost() {
        if (_isStoreActionBusy.value) return
        _isStoreActionBusy.value = true
        viewModelScope.launch {
            userSyncRepo.purchaseDoubleCoinsBoost()
                .onSuccess { _toastMessages.tryEmit("2x Coin Boost active for 24h! Ads now grant +50 coins.") }
                .onFailure { err -> _toastMessages.tryEmit(err.message ?: "Watch more ads to unlock 2x Boost.") }
            _isStoreActionBusy.value = false
        }
    }

    fun purchaseSpotlightPin() {
        if (_isStoreActionBusy.value) return
        _isStoreActionBusy.value = true
        viewModelScope.launch {
            userSyncRepo.purchaseSpotlightPin()
                .onSuccess { _toastMessages.tryEmit("Spotlight Pin activated for 7 days!") }
                .onFailure { err -> _toastMessages.tryEmit(err.message ?: "Not enough coins yet.") }
            _isStoreActionBusy.value = false
        }
    }

    fun purchaseAiBoostPack() {
        if (_isStoreActionBusy.value) return
        _isStoreActionBusy.value = true
        viewModelScope.launch {
            userSyncRepo.purchaseAiBoostPack()
                .onSuccess { total -> _toastMessages.tryEmit("Added +3 AI Squad Tickets! Total: $total") }
                .onFailure { err -> _toastMessages.tryEmit(err.message ?: "Not enough coins yet.") }
            _isStoreActionBusy.value = false
        }
    }

    fun openMysteryCrate() {
        if (_isStoreActionBusy.value) return
        _isStoreActionBusy.value = true
        viewModelScope.launch {
            userSyncRepo.openMysteryCrate()
                .onSuccess { outcome ->
                    _lastCrateOutcome.value = outcome
                    _toastMessages.tryEmit("Crate opened: ${outcome.title}")
                }
                .onFailure { err -> _toastMessages.tryEmit(err.message ?: "Could not open Mystery Crate.") }
            _isStoreActionBusy.value = false
        }
    }

    fun selectOrUnlockCosmetic(item: StoreCosmeticItem) {
        if (_isStoreActionBusy.value) return
        _isStoreActionBusy.value = true
        viewModelScope.launch {
            userSyncRepo.unlockOrEquipCosmetic(item)
                .onSuccess { unlocked ->
                    _toastMessages.tryEmit(
                        if (unlocked) "Unlocked & equipped ${item.name}!" else "Equipped ${item.name}.",
                    )
                }
                .onFailure { err ->
                    _toastMessages.tryEmit(err.message ?: "Watch ads to unlock ${item.name}.")
                }
            _isStoreActionBusy.value = false
        }
    }

    fun purchaseAdFreeWithCoins() {
        if (_isStoreActionBusy.value) return
        _isStoreActionBusy.value = true
        viewModelScope.launch {
            userSyncRepo.purchaseAdFreeWithCoins(cost = StoreCatalog.AD_FREE_COST, days = StoreCatalog.AD_FREE_DAYS)
                .onSuccess { _toastMessages.tryEmit("Ad-Free Pass activated for 30 days!") }
                .onFailure { err -> _toastMessages.tryEmit(err.message ?: "Not enough coins yet.") }
            _isStoreActionBusy.value = false
        }
    }

    fun selectOrUnlockTheme(option: OmegameThemeOption) {
        viewModelScope.launch {
            val unlocked = (profileState.value?.unlockedThemes ?: emptyList()).toSet() + OmegameThemes.FREE_IDS
            if (option.id in unlocked || option.coinCost <= 0L) {
                storePreferences.setActiveThemeId(option.id)
                userSyncRepo.setActiveTheme(option.id)
                _toastMessages.tryEmit("Theme switched to ${option.name}.")
            } else {
                userSyncRepo.unlockThemeWithCoins(option.id, option.name, option.coinCost)
                    .onSuccess {
                        storePreferences.setActiveThemeId(option.id)
                        _toastMessages.tryEmit("Unlocked & applied ${option.name}!")
                    }
                    .onFailure { err ->
                        _toastMessages.tryEmit(err.message ?: "Watch ads to earn more coins.")
                    }
            }
        }
    }

    fun clearLocalCache() {
        viewModelScope.launch {
            userSyncRepo.clearLocalCache()
                .onSuccess {
                    _toastMessages.tryEmit("Offline cache cleared — refreshing.")
                    refreshAll()
                }
                .onFailure { err -> _toastMessages.tryEmit(err.message ?: "Could not clear cache.") }
        }
    }

    fun deleteAccountData(onComplete: () -> Unit) {
        viewModelScope.launch {
            userSyncRepo.deleteAccountData()
                .onSuccess {
                    _toastMessages.tryEmit("Account data removed.")
                    onComplete()
                }
                .onFailure { err ->
                    _toastMessages.tryEmit(err.message ?: "Could not delete account data.")
                }
        }
    }

    fun toggleClaimGiveaway(giveaway: GiveawayItem) {
        viewModelScope.launch {
            val alreadyClaimed = claimedIds.value.contains(giveaway.giveawayId)
            val result = userSyncRepo.toggleClaimGiveaway(
                giveaway = giveaway,
                currentlyClaimed = alreadyClaimed,
                currentTotalSavedUsd = totalSavedUsd.value,
            )
            result.onSuccess { nowClaimed ->
                val msg = if (nowClaimed) {
                    "Added ${giveaway.title} to your Claimed Vault!"
                } else {
                    "Removed ${giveaway.title} from Claimed Vault."
                }
                _toastMessages.tryEmit(msg)
            }.onFailure { err ->
                _toastMessages.tryEmit(err.message ?: "Could not update Claimed Vault.")
            }
        }
    }

    fun toggleWishlist(deal: DealItem) {
        viewModelScope.launch {
            val exists = localWishlist.value.any { it.gameId == deal.gameId }
            if (exists) {
                userSyncRepo.removeFromWishlist(deal.gameId)
                    .onSuccess { _toastMessages.tryEmit("Removed from Wishlist.") }
                    .onFailure { _toastMessages.tryEmit("Sync delayed — updated locally.") }
            } else {
                userSyncRepo.saveToWishlist(deal)
                    .onSuccess { _toastMessages.tryEmit("Saved ${deal.title} to Wishlist.") }
                    .onFailure { _toastMessages.tryEmit("Saved offline — will sync when online.") }
            }
        }
    }

    fun updateNote(gameId: String, note: String) {
        viewModelScope.launch {
            userSyncRepo.updateWishlistNote(gameId, note)
                .onSuccess { _toastMessages.tryEmit("Personal note saved.") }
                .onFailure { err -> _toastMessages.tryEmit(err.message ?: "Could not save note.") }
        }
    }

    fun savePriceAlert(
        gameId: String,
        gameTitle: String,
        targetPriceUsd: Double,
        minDiscountPct: Int,
        notifyOnFree: Boolean,
    ) {
        viewModelScope.launch {
            userSyncRepo.saveAlert(
                gameId = gameId,
                gameTitle = gameTitle,
                targetPriceUsd = targetPriceUsd,
                minDiscountPercent = minDiscountPct,
                notifyOnFree = notifyOnFree,
                enabled = true,
            ).onSuccess {
                _toastMessages.tryEmit("Alert active for $gameTitle!")
            }.onFailure { err ->
                _toastMessages.tryEmit(err.message ?: "Could not create alert.")
            }
        }
    }

    fun toggleAlert(alert: PriceAlertDoc) {
        viewModelScope.launch {
            userSyncRepo.toggleAlertEnabled(alert.id.ifBlank { "alert_${alert.gameId}" }, !alert.enabled)
        }
    }

    fun deleteAlert(alertId: String) {
        viewModelScope.launch {
            userSyncRepo.deleteAlert(alertId)
                .onSuccess { _toastMessages.tryEmit("Alert removed.") }
        }
    }

    fun openGameDetail(deal: DealItem) {
        _selectedDetail.value = UiState.Loading
        _aiSummaryState.value = AiSummaryState.Idle
        _randomMatchState.value = RandomMatchState.Idle
        communityPostsJob?.cancel()
        _communityPostsState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val bundle = catalogRepo.loadGameDetail(deal)
                _selectedDetail.value = UiState.Success(bundle)
                startObservingCommunity(bundle.deal.gameId)
                val cachedAi = userSyncRepo.getCachedAiSummary(bundle.deal.gameId)
                if (cachedAi != null) {
                    _aiSummaryState.value = AiSummaryState.Ready(
                        pros = cachedAi.pros,
                        cons = cachedAi.cons,
                        recentSentiment = cachedAi.recentSentiment,
                        verdict = cachedAi.verdict,
                        sentimentScore = cachedAi.sentimentScore,
                        fromCache = true,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _selectedDetail.value = UiState.Error(e.localizedMessage ?: "Unable to load game details.")
            }
        }
    }

    private fun startObservingCommunity(gameId: String) {
        communityPostsJob?.cancel()
        _communityPostsState.value = UiState.Loading
        communityPostsJob = viewModelScope.launch {
            communityRepo.observePosts(gameId)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    _communityPostsState.value = UiState.Error((fsError ?: error).message ?: "Unable to load community posts.")
                }
                .collect { posts ->
                    _communityPostsState.value = UiState.Success(posts)
                }
        }
    }

    fun postCommunityMessage(gameId: String, platform: String, tag: String, message: String) {
        viewModelScope.launch {
            val profile = profileState.value
            val result = communityRepo.createPost(
                gameId = gameId,
                authorName = profile?.displayName ?: "omegame Player",
                authorAccountId = profile?.accountId,
                platform = platform,
                tag = tag,
                message = message,
            )
            result.onSuccess {
                _toastMessages.tryEmit("Posted to game community.")
            }.onFailure { err ->
                _toastMessages.tryEmit(err.message ?: "Could not publish post.")
            }
        }
    }

    fun deleteCommunityPost(gameId: String, postId: String) {
        viewModelScope.launch {
            communityRepo.deletePost(gameId, postId)
                .onSuccess { _toastMessages.tryEmit("Post deleted.") }
                .onFailure { err -> _toastMessages.tryEmit(err.message ?: "Could not delete post.") }
        }
    }

    fun updatePlayerAvailability(
        available: Boolean,
        platform: String,
        statusNote: String,
        lookingForGameId: String = "",
        lookingForGameTitle: String = "",
    ) {
        viewModelScope.launch {
            val profile = profileState.value
            communityRepo.savePlayerCard(
                displayName = profile?.displayName ?: "omegame Player",
                accountId = profile?.accountId,
                accountNumber = profile?.accountNumber,
                platform = platform,
                lookingForGameId = lookingForGameId,
                lookingForGameTitle = lookingForGameTitle,
                statusNote = statusNote,
                availableToPlay = available,
            ).onSuccess {
                _toastMessages.tryEmit(
                    if (available) "You are now visible in Random Friend Finder."
                    else "Hidden from Random Friend Finder.",
                )
            }.onFailure { err ->
                _toastMessages.tryEmit(err.message ?: "Could not update player status.")
            }
        }
    }

    fun findRandomPlayer(
        preferredGameId: String? = null,
        preferredPlatform: String? = null,
        preferredGameTitle: String? = null,
        autoJoin: Boolean = false,
    ) {
        _randomMatchState.value = RandomMatchState.Searching
        viewModelScope.launch {
            val currentFriendships = (friendshipsState.value as? UiState.Success)?.data ?: emptyList()
            val connectedIds = currentFriendships
                .flatMap { it.participants }
                .filter { it != userId }
                .toSet()
            val excluded = if (autoJoin) seenRandomUserIds + connectedIds else seenRandomUserIds

            val poolResult = communityRepo.fetchAvailablePlayers(
                preferredGameId = preferredGameId,
                preferredPlatform = preferredPlatform,
                excludeUserIds = excluded,
                maxCandidates = 12,
            )
            val candidates = poolResult.getOrElse { err ->
                _randomMatchState.value = RandomMatchState.Error(
                    err.message ?: "Could not search players right now.",
                )
                return@launch
            }

            if (candidates.isEmpty()) {
                _randomMatchState.value = RandomMatchState.Empty(
                    "No other players are available right now. Turn on Available to Play in Vault -> Friends so AI can pair you up.",
                )
                return@launch
            }

            val myCard = myPlayerCard.value
            val myPlatform = preferredPlatform?.takeIf { it.isNotBlank() }
                ?: myCard?.preferredPlatform?.ifBlank { "PC" }
                ?: "PC"
            val myNote = myCard?.statusNote.orEmpty()
            val gameTitle = preferredGameTitle?.takeIf { it.isNotBlank() }
                ?: myCard?.lookingForGameTitle?.takeIf { it.isNotBlank() }

            val aiResult = aiSquadMatcher.pickBestMatch(
                myPlatform = myPlatform,
                myStatusNote = myNote,
                targetGameTitle = gameTitle,
                candidates = candidates,
            )
            aiResult.onSuccess { pick ->
                val match = pick.player
                seenRandomUserIds.add(match.userId)
                if (seenRandomUserIds.size > 30) seenRandomUserIds.clear()

                var sentAutomatically = false
                if (autoJoin && match.userId !in connectedIds) {
                    val profile = profileState.value
                    val reqResult = communityRepo.sendFriendRequest(
                        myName = profile?.displayName ?: "omegame Player",
                        myAccountId = profile?.accountId,
                        targetUserId = match.userId,
                        targetName = match.displayName,
                        targetAccountId = match.accountId,
                    )
                    sentAutomatically = reqResult.isSuccess
                    if (sentAutomatically) {
                        _toastMessages.tryEmit("AI matched & sent join request to ${match.displayName} (${pick.matchScore}% fit).")
                    } else {
                        _toastMessages.tryEmit(reqResult.exceptionOrNull()?.message ?: "Matched, but could not send join request.")
                    }
                } else if (autoJoin) {
                    _toastMessages.tryEmit("AI picked ${match.displayName} (${pick.matchScore}% fit) — already connected!")
                }

                _randomMatchState.value = RandomMatchState.Found(
                    player = match,
                    aiChosen = true,
                    matchScore = pick.matchScore,
                    aiReason = pick.reason,
                    joinedAutomatically = sentAutomatically,
                )
            }.onFailure { err ->
                _randomMatchState.value = RandomMatchState.Error(
                    err.localizedMessage ?: "AI squad matching failed. Please try again.",
                )
            }
        }
    }

    fun sendFriendRequest(targetUserId: String, targetName: String, targetAccountId: String) {
        viewModelScope.launch {
            val profile = profileState.value
            communityRepo.sendFriendRequest(
                myName = profile?.displayName ?: "omegame Player",
                myAccountId = profile?.accountId,
                targetUserId = targetUserId,
                targetName = targetName,
                targetAccountId = targetAccountId,
            ).onSuccess {
                _toastMessages.tryEmit("Friend request sent to $targetName.")
            }.onFailure { err ->
                _toastMessages.tryEmit(err.message ?: "Could not send friend request.")
            }
        }
    }

    fun acceptFriendRequest(pairId: String) {
        viewModelScope.launch {
            communityRepo.acceptFriendRequest(pairId)
                .onSuccess { _toastMessages.tryEmit("Friend request accepted!") }
                .onFailure { err -> _toastMessages.tryEmit(err.message ?: "Could not accept request.") }
        }
    }

    fun removeFriendship(pairId: String) {
        viewModelScope.launch {
            communityRepo.removeFriendship(pairId)
                .onSuccess { _toastMessages.tryEmit("Removed from friends list.") }
                .onFailure { err -> _toastMessages.tryEmit(err.message ?: "Could not update friend.") }
        }
    }

    fun generateAiSentiment(deal: DealItem) {
        _aiSummaryState.value = AiSummaryState.Loading
        viewModelScope.launch {
            val result = aiRepo.analyzeGameSentiment(deal)
            result.onSuccess { ai ->
                _aiSummaryState.value = AiSummaryState.Ready(
                    pros = ai.pros,
                    cons = ai.cons,
                    recentSentiment = ai.recentSentiment,
                    verdict = ai.verdict,
                    sentimentScore = ai.sentimentScore,
                    fromCache = false,
                )
                userSyncRepo.saveAiSummary(deal.gameId, ai)
            }.onFailure { err ->
                _aiSummaryState.value = AiSummaryState.Error(
                    err.localizedMessage ?: "AI sentiment analysis failed. Please try again.",
                )
            }
        }
    }

    fun clearDetail() {
        communityPostsJob?.cancel()
        _selectedDetail.value = null
        _aiSummaryState.value = AiSummaryState.Idle
        _randomMatchState.value = RandomMatchState.Idle
    }

    private fun evaluateAlerts(deals: List<DealItem>, giveaways: List<GiveawayItem>) {
        val currentAlerts = (alertsState.value as? UiState.Success)?.data ?: emptyList()
        currentAlerts.filter { it.enabled }.forEachIndexed { idx, alert ->
            val matchingDeal = deals.firstOrNull {
                it.gameId == alert.gameId || it.title.equals(alert.gameTitle, ignoreCase = true)
            }
            if (matchingDeal != null) {
                val hitPrice = matchingDeal.salePrice <= alert.targetPriceUsd + 0.01
                val hitDiscount = matchingDeal.savingsPct.toInt() >= alert.minDiscountPercent
                val hitFree = alert.notifyOnFree && matchingDeal.salePrice <= 0.01
                if (hitFree || hitPrice || hitDiscount) {
                    val body = if (hitFree) {
                        "${matchingDeal.title} is FREE right now on ${matchingDeal.storeName}!"
                    } else {
                        "${matchingDeal.title} dropped to $${"%.2f".format(matchingDeal.salePrice)} (${matchingDeal.savingsPct.toInt()}% off) on ${matchingDeal.storeName}."
                    }
                    NotificationHelper.notifyDealOrFreeGame(appContext, 1000 + idx, "omegame Deal Alert", body)
                }
            }
        }
        // Automatically alert on unclaimed premium full games when Auto-Free Watch is enabled
        val prefs = storePrefs.value
        if (prefs.autoFreeWatchEnabled || currentAlerts.any { it.notifyOnFree && it.enabled }) {
            val freshFreeGame = giveaways.firstOrNull {
                !claimedIds.value.contains(it.giveawayId) &&
                    it.giveawayId !in notifiedFreeDropIds &&
                    "game" in it.type.lowercase() &&
                    it.worthUsd >= 5.0 &&
                    (prefs.linkedStoreIds.isEmpty() || LinkedStoreCatalog.matchesLinkedStore(it.platforms, prefs.linkedStoreIds))
            }
            if (freshFreeGame != null) {
                notifiedFreeDropIds.add(freshFreeGame.giveawayId)
                NotificationHelper.notifyDealOrFreeGame(
                    appContext,
                    900,
                    "Free Premium Game Ready!",
                    "${freshFreeGame.title} (${freshFreeGame.worthLabel}) is free to claim on ${freshFreeGame.platforms}.",
                )
            }
        }
    }

    fun ensureGeneralLounge() {
        if (generalLoungeEnsured) return
        generalLoungeEnsured = true
        viewModelScope.launch {
            val profile = profileState.value
            chatRepo.ensureGeneralLounge(
                creatorName = profile?.displayName ?: "omegame Player",
                creatorAccountId = profile?.accountId,
            )
        }
    }

    fun openChatRoom(room: ChatRoomDoc) {
        _activeChatRoom.value = room
        _activeChatMessagesState.value = UiState.Loading
        chatMessagesJob?.cancel()
        viewModelScope.launch {
            val resolvedRoom = if (room.roomType == "group" && room.isPublic && userId !in room.memberIds) {
                chatRepo.joinPublicGroup(room).getOrDefault(room)
            } else {
                room
            }
            _activeChatRoom.value = resolvedRoom
            chatMessagesJob = viewModelScope.launch {
                chatRepo.observeMessages(resolvedRoom.id)
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        _activeChatMessagesState.value = UiState.Error(
                            (fsError ?: error).message ?: "Unable to load messages.",
                        )
                    }
                    .collect { msgs ->
                        _activeChatMessagesState.value = UiState.Success(msgs)
                    }
            }
        }
    }

    fun closeChatRoom() {
        chatMessagesJob?.cancel()
        _activeChatRoom.value = null
        _activeChatMessagesState.value = UiState.Success(emptyList())
    }

    fun createGroupChat(
        name: String,
        description: String,
        gameTag: String,
        isPublic: Boolean,
        invitedMemberIds: Set<String>,
    ) {
        viewModelScope.launch {
            val profile = profileState.value
            chatRepo.createGroupRoom(
                name = name,
                description = description,
                gameTag = gameTag,
                isPublic = isPublic,
                invitedMemberIds = invitedMemberIds,
                creatorName = profile?.displayName ?: "omegame Player",
                creatorAccountId = profile?.accountId,
            ).onSuccess { room ->
                _toastMessages.tryEmit("Group \"${room.name}\" created.")
                openChatRoom(room)
            }.onFailure { err ->
                _toastMessages.tryEmit(err.message ?: "Could not create group.")
            }
        }
    }

    fun startPrivateChat(
        peerUserId: String,
        peerName: String,
        peerAccountId: String?,
    ) {
        viewModelScope.launch {
            val profile = profileState.value
            chatRepo.openOrCreatePrivateChat(
                myName = profile?.displayName ?: "omegame Player",
                myAccountId = profile?.accountId,
                peerUserId = peerUserId,
                peerName = peerName,
                peerAccountId = peerAccountId,
            ).onSuccess { room ->
                openChatRoom(room)
            }.onFailure { err ->
                _toastMessages.tryEmit(err.message ?: "Could not open private chat.")
            }
        }
    }

    fun sendChatMessage(text: String) {
        val room = _activeChatRoom.value ?: return
        viewModelScope.launch {
            val profile = profileState.value
            chatRepo.sendMessage(
                roomId = room.id,
                senderName = profile?.displayName ?: "omegame Player",
                senderAccountId = profile?.accountId,
                text = text,
            ).onFailure { err ->
                _toastMessages.tryEmit(err.message ?: "Could not send message.")
            }
        }
    }

    fun deleteChatMessage(messageId: String) {
        val room = _activeChatRoom.value ?: return
        viewModelScope.launch {
            chatRepo.deleteMessage(room.id, messageId)
                .onFailure { err -> _toastMessages.tryEmit(err.message ?: "Could not delete message.") }
        }
    }

    fun leaveActiveGroup() {
        val room = _activeChatRoom.value ?: return
        viewModelScope.launch {
            chatRepo.leaveGroup(room)
                .onSuccess {
                    _toastMessages.tryEmit("Left ${room.name}.")
                    closeChatRoom()
                }
                .onFailure { err -> _toastMessages.tryEmit(err.message ?: "Could not leave group.") }
        }
    }

    fun deleteActiveRoom() {
        val room = _activeChatRoom.value ?: return
        viewModelScope.launch {
            chatRepo.deleteRoom(room.id)
                .onSuccess {
                    _toastMessages.tryEmit("Chat deleted.")
                    closeChatRoom()
                }
                .onFailure { err -> _toastMessages.tryEmit(err.message ?: "Could not delete chat.") }
        }
    }

    fun inviteFriendToActiveGroup(friendUserId: String, friendName: String) {
        val room = _activeChatRoom.value ?: return
        viewModelScope.launch {
            chatRepo.inviteMemberToGroup(room, friendUserId)
                .onSuccess { updated ->
                    _activeChatRoom.value = updated
                    _toastMessages.tryEmit("Added $friendName to ${updated.name}.")
                }
                .onFailure { err -> _toastMessages.tryEmit(err.message ?: "Could not add member.") }
        }
    }

    override fun onCleared() {
        searchJob?.cancel()
        remoteWishlistJob?.cancel()
        communityPostsJob?.cancel()
        chatMessagesJob?.cancel()
        super.onCleared()
    }
}
