package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AnalyzedBillResult
import com.example.data.model.ExtractedBillLineItem
import com.example.data.model.IdentifiedPhotoItem
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiAssistanceRepo"

data class TranslationResult(
    val translatedText: String,
    val pronunciation: String,
    val culturalNote: String
)

class AiAssistanceRepository {

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int = 1024): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDim && height <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / width, maxDim.toFloat() / height)
        return Bitmap.createScaledBitmap(
            bitmap,
            (width * ratio).toInt().coerceAtLeast(1),
            (height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    private val identifySchema = Schema.obj(
        properties = mapOf(
            "itemName" to Schema.string(description = "Detected product or service name"),
            "brand" to Schema.string(description = "Brand name if visible, else empty string"),
            "quantity" to Schema.double(description = "Detected numeric quantity or size, e.g. 1.0 or 500.0"),
            "unit" to Schema.string(description = "Unit such as litre, ml, kg, pack, item"),
            "visiblePrice" to Schema.double(description = "Printed MRP or price tag number if visible", nullable = true),
            "currency" to Schema.string(description = "3-letter currency code if visible, e.g. INR, USD", nullable = true),
            "confidenceNote" to Schema.string(description = "Short note explaining what was read and what the user should verify")
        ),
        optionalProperties = listOf("visiblePrice", "currency")
    )

    private val identifyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = identifySchema
            }
        )
    }

    private val billSchema = Schema.obj(
        properties = mapOf(
            "merchantName" to Schema.string(description = "Store or restaurant name on the bill"),
            "currency" to Schema.string(description = "3-letter currency code such as INR, USD, EUR"),
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(),
                        "quantity" to Schema.double(),
                        "unitPrice" to Schema.double(),
                        "lineTotal" to Schema.double()
                    )
                ),
                description = "Extracted line items"
            ),
            "taxes" to Schema.double(description = "Total taxes shown on receipt"),
            "additionalCharges" to Schema.double(description = "Service charge, packaging fee, or extra fees"),
            "statedTotal" to Schema.double(description = "Grand total printed on the receipt"),
            "observations" to Schema.array(
                items = Schema.string(),
                description = "Neutral factual observations such as duplicate lines, calculation discrepancies, or service charges. Never accuse fraud."
            )
        )
    )

    private val billModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = billSchema
            }
        )
    }

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "translatedText" to Schema.string(description = "Accurate translation in the target language"),
            "pronunciation" to Schema.string(description = "Phonetic pronunciation guide in Latin script"),
            "culturalNote" to Schema.string(description = "Brief helpful travel context or pricing/menu tip")
        )
    )

    private val translationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = translationSchema
            }
        )
    }

    suspend fun identifyProductFromImage(bitmap: Bitmap): Result<IdentifiedPhotoItem> {
        return try {
            val scaled = scaleBitmapIfNeeded(bitmap)
            val response = withTimeout(60_000L) {
                identifyModel.generateContent(
                    content {
                        image(scaled)
                        text(
                            "Identify the retail product, packaging label, quantity/unit, and any printed MRP or price tag visible in this photo. " +
                                "Do not invent prices if none are visible."
                        )
                    }
                )
            }
            val jsonStr = response.text ?: throw IllegalStateException("Empty AI response")
            val json = JSONObject(jsonStr)
            Result.success(
                IdentifiedPhotoItem(
                    itemName = json.optString("itemName", "Unknown Item"),
                    brand = json.optString("brand", ""),
                    quantity = json.optDouble("quantity", 1.0).takeIf { it > 0.0 } ?: 1.0,
                    unit = json.optString("unit", "item").ifBlank { "item" },
                    visiblePrice = if (json.isNull("visiblePrice")) null else json.optDouble("visiblePrice"),
                    currency = if (json.isNull("currency")) null else json.optString("currency").takeIf { it.isNotBlank() },
                    confidenceNote = json.optString("confidenceNote", "Please review and confirm the detected details.")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Image identification timed out", e)
            Result.failure(IllegalStateException("Image recognition timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Image identification failed", e)
            Result.failure(e)
        }
    }

    suspend fun analyzeBillFromImage(bitmap: Bitmap): Result<AnalyzedBillResult> {
        return try {
            val scaled = scaleBitmapIfNeeded(bitmap)
            val response = withTimeout(60_000L) {
                billModel.generateContent(
                    content {
                        image(scaled)
                        text(
                            "Extract line items, quantities, unit prices, taxes, additional service/packaging charges, and the stated grand total from this bill or invoice. " +
                                "Check if line totals add up cleanly and note any duplicate items or extra fees objectively as neutral observations without accusing anyone of fraud."
                        )
                    }
                )
            }
            val jsonStr = response.text ?: throw IllegalStateException("Empty AI response")
            val json = JSONObject(jsonStr)
            val itemsArr = json.optJSONArray("items")
            val items = mutableListOf<ExtractedBillLineItem>()
            if (itemsArr != null) {
                for (i in 0 until itemsArr.length()) {
                    val itemObj = itemsArr.getJSONObject(i)
                    items += ExtractedBillLineItem(
                        name = itemObj.optString("name", "Item ${i + 1}"),
                        quantity = itemObj.optDouble("quantity", 1.0),
                        unitPrice = itemObj.optDouble("unitPrice", 0.0),
                        lineTotal = itemObj.optDouble("lineTotal", 0.0)
                    )
                }
            }
            val taxes = json.optDouble("taxes", 0.0)
            val additional = json.optDouble("additionalCharges", 0.0)
            val statedTotal = json.optDouble("statedTotal", 0.0)
            val computed = items.sumOf { it.lineTotal } + taxes + additional

            val obsArr = json.optJSONArray("observations")
            val observations = mutableListOf<String>()
            if (obsArr != null) {
                for (i in 0 until obsArr.length()) {
                    observations += obsArr.getString(i)
                }
            }
            if (kotlin.math.abs(computed - statedTotal) > 1.0 && statedTotal > 0.0) {
                observations.add(
                    0,
                    "Math observation: Extracted items + taxes + charges sum to ${"%.2f".format(computed)}, while stated total is ${"%.2f".format(statedTotal)}. Please verify quantities or handwritten adjustments."
                )
            }

            Result.success(
                AnalyzedBillResult(
                    merchantName = json.optString("merchantName", "Local Merchant"),
                    currency = json.optString("currency", "INR").ifBlank { "INR" },
                    items = items,
                    taxes = taxes,
                    additionalCharges = additional,
                    statedTotal = statedTotal,
                    computedTotal = computed,
                    observations = observations
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Bill analysis timed out", e)
            Result.failure(IllegalStateException("Bill analysis timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Bill analysis failed", e)
            Result.failure(e)
        }
    }

    suspend fun translateTextOrImage(
        textInput: String?,
        bitmap: Bitmap?,
        targetLanguage: String
    ): Result<TranslationResult> {
        return try {
            val scaled = bitmap?.let { scaleBitmapIfNeeded(it) }
            val response = withTimeout(60_000L) {
                translationModel.generateContent(
                    content {
                        if (scaled != null) image(scaled)
                        val promptText = buildString {
                            append("Translate the ")
                            if (scaled != null) append("text/menu/sign in this image ")
                            if (!textInput.isNullOrBlank()) append("following traveller phrase: \"$textInput\" ")
                            append("into $targetLanguage with polite, practical phrasing. Provide phonetic pronunciation and a short cultural or price-context note.")
                        }
                        text(promptText)
                    }
                )
            }
            val jsonStr = response.text ?: throw IllegalStateException("Empty AI response")
            val json = JSONObject(jsonStr)
            Result.success(
                TranslationResult(
                    translatedText = json.optString("translatedText", ""),
                    pronunciation = json.optString("pronunciation", ""),
                    culturalNote = json.optString("culturalNote", "")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Translation timed out", e)
            Result.failure(IllegalStateException("Translation timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Translation failed", e)
            Result.failure(e)
        }
    }
}
