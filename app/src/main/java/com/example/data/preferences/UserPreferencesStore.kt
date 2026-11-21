package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CurrencyRateSnapshot
import com.example.data.model.LocaFairLocation
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "locafair_prefs")

class UserPreferencesStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SELECTED_COUNTRY = stringPreferencesKey("selected_country")
        val SELECTED_STATE = stringPreferencesKey("selected_state")
        val SELECTED_CITY = stringPreferencesKey("selected_city")
        val SELECTED_NEIGHBOURHOOD = stringPreferencesKey("selected_neighbourhood")
        val SELECTED_CURRENCY = stringPreferencesKey("selected_currency")
        val SELECTED_SYMBOL = stringPreferencesKey("selected_symbol")
        val SEARCH_HISTORY_JSON = stringPreferencesKey("search_history_json")
        val CACHED_CURRENCY_JSON = stringPreferencesKey("cached_currency_json")
        val OFFLINE_CITIES_JSON = stringPreferencesKey("offline_cities_json")
    }

    val themeModeFlow: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    val selectedLocationFlow: Flow<LocaFairLocation> = context.dataStore.data.map { prefs ->
        LocaFairLocation(
            country = prefs[Keys.SELECTED_COUNTRY] ?: "India",
            state = prefs[Keys.SELECTED_STATE] ?: "Delhi",
            city = prefs[Keys.SELECTED_CITY] ?: "New Delhi",
            neighbourhood = prefs[Keys.SELECTED_NEIGHBOURHOOD] ?: "Connaught Place",
            currencyCode = prefs[Keys.SELECTED_CURRENCY] ?: "INR",
            currencySymbol = prefs[Keys.SELECTED_SYMBOL] ?: "₹"
        )
    }

    val searchHistoryFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.SEARCH_HISTORY_JSON] ?: "[]"
        try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    val cachedCurrencyFlow: Flow<CurrencyRateSnapshot?> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.CACHED_CURRENCY_JSON] ?: return@map null
        try {
            val obj = JSONObject(raw)
            val ratesObj = obj.getJSONObject("rates")
            val ratesMap = mutableMapOf<String, Double>()
            ratesObj.keys().forEach { k -> ratesMap[k] = ratesObj.getDouble(k) }
            CurrencyRateSnapshot(
                baseCode = obj.optString("baseCode", "USD"),
                rates = ratesMap,
                lastUpdatedLabel = obj.optString("lastUpdatedLabel", "Cached"),
                dataSource = obj.optString("dataSource", "Cached Exchange Rate"),
                cachedFallback = true
            )
        } catch (_: Exception) {
            null
        }
    }

    val offlineCitiesFlow: Flow<Map<String, String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.OFFLINE_CITIES_JSON] ?: "{}"
        try {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, String>()
            obj.keys().forEach { city -> map[city] = obj.getString(city) }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSelectedLocation(location: LocaFairLocation) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SELECTED_COUNTRY] = location.country
            prefs[Keys.SELECTED_STATE] = location.state
            prefs[Keys.SELECTED_CITY] = location.city
            prefs[Keys.SELECTED_NEIGHBOURHOOD] = location.neighbourhood
            prefs[Keys.SELECTED_CURRENCY] = location.currencyCode
            prefs[Keys.SELECTED_SYMBOL] = location.currencySymbol
        }
    }

    suspend fun addSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = try {
                val arr = JSONArray(prefs[Keys.SEARCH_HISTORY_JSON] ?: "[]")
                (0 until arr.length()).map { arr.getString(it) }
            } catch (_: Exception) {
                emptyList()
            }
            val updated = (listOf(trimmed) + current.filterNot { it.equals(trimmed, ignoreCase = true) }).take(8)
            prefs[Keys.SEARCH_HISTORY_JSON] = JSONArray(updated).toString()
        }
    }

    suspend fun saveCurrencySnapshot(snapshot: CurrencyRateSnapshot) {
        context.dataStore.edit { prefs ->
            val ratesJson = JSONObject()
            snapshot.rates.forEach { (k, v) -> ratesJson.put(k, v) }
            val obj = JSONObject().apply {
                put("baseCode", snapshot.baseCode)
                put("lastUpdatedLabel", snapshot.lastUpdatedLabel)
                put("dataSource", snapshot.dataSource)
                put("rates", ratesJson)
            }
            prefs[Keys.CACHED_CURRENCY_JSON] = obj.toString()
        }
    }

    suspend fun saveOfflineCityPack(city: String, savedTimestamp: String) {
        context.dataStore.edit { prefs ->
            val obj = try {
                JSONObject(prefs[Keys.OFFLINE_CITIES_JSON] ?: "{}")
            } catch (_: Exception) {
                JSONObject()
            }
            obj.put(city, savedTimestamp)
            prefs[Keys.OFFLINE_CITIES_JSON] = obj.toString()
        }
    }

    suspend fun removeOfflineCityPack(city: String) {
        context.dataStore.edit { prefs ->
            val obj = try {
                JSONObject(prefs[Keys.OFFLINE_CITIES_JSON] ?: "{}")
            } catch (_: Exception) {
                JSONObject()
            }
            obj.remove(city)
            prefs[Keys.OFFLINE_CITIES_JSON] = obj.toString()
        }
    }
}
