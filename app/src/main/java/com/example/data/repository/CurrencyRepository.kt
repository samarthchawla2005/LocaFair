package com.example.data.repository

import android.util.Log
import com.example.data.model.CurrencyRateSnapshot
import com.example.data.preferences.UserPreferencesStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "CurrencyRepository"

class CurrencyRepository(private val prefsStore: UserPreferencesStore) {

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Fetches live exchange rates from open.er-api.com (no API key required).
     * Never invents hardcoded current rates; if offline, transparently returns cached snapshot or failure.
     */
    suspend fun fetchLiveRates(baseCode: String = "USD"): Result<CurrencyRateSnapshot> =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://open.er-api.com/v6/latest/${baseCode.uppercase()}"
                val request = Request.Builder().url(url).get().build()
                val response = client.newCall(request).execute()
                response.use { res ->
                    if (!res.isSuccessful) {
                        throw IllegalStateException("Exchange rate service HTTP ${res.code}")
                    }
                    val body = res.body?.string() ?: throw IllegalStateException("Empty exchange rate response")
                    val json = JSONObject(body)
                    if (json.optString("result") != "success") {
                        throw IllegalStateException("Exchange rate service unavailable")
                    }
                    val ratesJson = json.getJSONObject("rates")
                    val rates = mutableMapOf<String, Double>()
                    ratesJson.keys().forEach { key ->
                        rates[key] = ratesJson.getDouble(key)
                    }
                    val updatedUtc = json.optString("time_last_update_utc", "Live")
                        .substringBefore(" +0000")
                    val snapshot = CurrencyRateSnapshot(
                        baseCode = baseCode.uppercase(),
                        rates = rates,
                        lastUpdatedLabel = updatedUtc,
                        dataSource = "ExchangeRate-API (open.er-api.com)",
                        cachedFallback = false
                    )
                    prefsStore.saveCurrencySnapshot(snapshot)
                    Result.success(snapshot)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Live currency fetch failed, checking cache: ${e.message}")
                val cached = prefsStore.cachedCurrencyFlow.firstOrNull()
                if (cached != null) {
                    Result.success(cached)
                } else {
                    Result.failure(e)
                }
            }
        }
}
