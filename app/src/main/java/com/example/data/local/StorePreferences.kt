package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.OmegameThemes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.storePrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "omegame_store_prefs",
)

data class StorePrefsSnapshot(
    val autoFreeWatchEnabled: Boolean = true,
    val linkedStoreIds: Set<String> = setOf("steam", "epic", "gog"),
    val activeThemeId: String = OmegameThemes.DEFAULT_ID,
)

class StorePreferences(private val context: Context) {

    private object Keys {
        val AUTO_FREE_WATCH = booleanPreferencesKey("auto_free_watch_enabled")
        val LINKED_STORES = stringSetPreferencesKey("linked_store_ids")
        val ACTIVE_THEME = stringPreferencesKey("active_theme_id")
    }

    val prefsFlow: Flow<StorePrefsSnapshot> = context.storePrefsDataStore.data.map { prefs ->
        StorePrefsSnapshot(
            autoFreeWatchEnabled = prefs[Keys.AUTO_FREE_WATCH] ?: true,
            linkedStoreIds = prefs[Keys.LINKED_STORES] ?: setOf("steam", "epic", "gog"),
            activeThemeId = prefs[Keys.ACTIVE_THEME] ?: OmegameThemes.DEFAULT_ID,
        )
    }

    suspend fun setAutoFreeWatchEnabled(enabled: Boolean) {
        context.storePrefsDataStore.edit { prefs ->
            prefs[Keys.AUTO_FREE_WATCH] = enabled
        }
    }

    suspend fun setActiveThemeId(themeId: String) {
        context.storePrefsDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_THEME] = themeId
        }
    }

    suspend fun toggleLinkedStore(storeId: String) {
        context.storePrefsDataStore.edit { prefs ->
            val current = (prefs[Keys.LINKED_STORES] ?: setOf("steam", "epic", "gog")).toMutableSet()
            if (storeId in current) {
                current.remove(storeId)
            } else {
                current.add(storeId)
            }
            prefs[Keys.LINKED_STORES] = current
        }
    }
}
