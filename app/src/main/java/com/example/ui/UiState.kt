package com.example.ui

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiSummaryState {
    data object Idle : AiSummaryState
    data object Loading : AiSummaryState
    data class Ready(
        val pros: List<String>,
        val cons: List<String>,
        val recentSentiment: String,
        val verdict: String,
        val sentimentScore: Int,
        val fromCache: Boolean = false,
    ) : AiSummaryState
    data class Error(val message: String) : AiSummaryState
}

sealed interface RandomMatchState {
    data object Idle : RandomMatchState
    data object Searching : RandomMatchState
    data class Found(
        val player: com.example.data.model.PlayerCardDoc,
        val aiChosen: Boolean = false,
        val matchScore: Int? = null,
        val aiReason: String = "",
        val joinedAutomatically: Boolean = false,
    ) : RandomMatchState
    data class Empty(val message: String) : RandomMatchState
    data class Error(val message: String) : RandomMatchState
}

enum class MainTab(val route: String, val label: String) {
    DROPS("drops", "Drops"),
    EXPLORE("explore", "Explore"),
    COMMUNITY("community", "Community"),
    STORE("store", "Store"),
    WISHLIST("wishlist", "Vault"),
}
