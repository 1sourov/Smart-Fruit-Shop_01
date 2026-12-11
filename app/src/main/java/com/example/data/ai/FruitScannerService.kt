package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.CatalogFruit
import com.example.data.model.FruitCatalog
import com.example.data.repository.MediaStorageHelper
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

data class FruitScanResult(
    val identified: Boolean,
    val matchedFruit: CatalogFruit?,
    val rawNameEn: String,
    val rawNameBn: String,
    val confidence: String,
    val notes: String
)

class FruitScannerService(
    private val isOnlineProvider: () -> Boolean = { true }
) {
    companion object {
        private const val TAG = "FruitScannerService"
        private const val PRIMARY_TIMEOUT_MS = 8_000L
        private const val FALLBACK_TIMEOUT_MS = 14_000L
        private const val MAX_IMAGE_DIMENSION = 320
        private val VALID_CONFIDENCE_LEVELS = setOf("HIGH", "MEDIUM", "LOW")
        private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand",
            "resource exhausted", "resource_exhausted",
            "quota", "rate limit", "too many requests", "deadline exceeded"
        )

        internal fun sanitizeCatalogLabel(raw: String): String {
            return raw.replace(Regex("[\\r\\n`\"\\\\<>]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(40)
        }

        internal fun parseAndValidateScanResponse(
            jsonString: String,
            availableFruits: List<CatalogFruit>
        ): FruitScanResult {
            val fields = parseStrictJsonObject(jsonString)

            val identified = (fields["identified"] as? Boolean) ?: false
            val rawNameEn = sanitizeCatalogLabel((fields["fruitNameEn"] as? String).orEmpty())
            val rawNameBn = sanitizeCatalogLabel((fields["fruitNameBn"] as? String).orEmpty())
            val rawConfidence = ((fields["confidence"] as? String) ?: "LOW").trim().uppercase()
            val confidence = if (rawConfidence in VALID_CONFIDENCE_LEVELS) rawConfidence else "LOW"
            val notes = (fields["notes"] as? String).orEmpty().trim().take(240)

            if (!identified || confidence == "LOW" || rawNameEn.isBlank()) {
                return FruitScanResult(
                    identified = false,
                    matchedFruit = null,
                    rawNameEn = rawNameEn,
                    rawNameBn = rawNameBn,
                    confidence = "LOW",
                    notes = notes.ifBlank { "Could not clearly recognize a fruit. Please point closer or select manually." }
                )
            }

            val matched = availableFruits.firstOrNull {
                it.nameEn.equals(rawNameEn, ignoreCase = true) ||
                    (rawNameBn.isNotBlank() && it.nameBn == rawNameBn)
            } ?: FruitCatalog.findBestMatch(rawNameEn)

            return FruitScanResult(
                identified = matched != null,
                matchedFruit = matched,
                rawNameEn = matched?.nameEn ?: rawNameEn,
                rawNameBn = matched?.nameBn ?: rawNameBn,
                confidence = confidence,
                notes = if (matched != null) notes else "Detected '$rawNameEn' (confidence: $confidence). Select closest match manually."
            )
        }

        private fun parseStrictJsonObject(raw: String): Map<String, Any?> {
            var pos = 0
            fun skipWs() {
                while (pos < raw.length && raw[pos].isWhitespace()) pos++
            }
            fun fail(): Nothing = throw IllegalStateException("AI returned an invalid response format. Please retry.")

            fun parseString(): String {
                if (pos >= raw.length || raw[pos] != '"') fail()
                pos++
                val sb = StringBuilder()
                while (pos < raw.length) {
                    val ch = raw[pos++]
                    when (ch) {
                        '"' -> return sb.toString()
                        '\\' -> {
                            if (pos >= raw.length) fail()
                            when (val esc = raw[pos++]) {
                                '"', '\\', '/' -> sb.append(esc)
                                'b' -> sb.append('\b')
                                'f' -> sb.append('\u000C')
                                'n' -> sb.append('\n')
                                'r' -> sb.append('\r')
                                't' -> sb.append('\t')
                                'u' -> {
                                    if (pos + 4 > raw.length) fail()
                                    val hex = raw.substring(pos, pos + 4)
                                    val code = hex.toIntOrNull(16) ?: fail()
                                    sb.append(code.toChar())
                                    pos += 4
                                }
                                else -> fail()
                            }
                        }
                        else -> sb.append(ch)
                    }
                }
                fail()
            }

            fun parseValue(): Any? {
                skipWs()
                if (pos >= raw.length) fail()
                return when (raw[pos]) {
                    '"' -> parseString()
                    't' -> if (raw.startsWith("true", pos)) { pos += 4; true } else fail()
                    'f' -> if (raw.startsWith("false", pos)) { pos += 5; false } else fail()
                    'n' -> if (raw.startsWith("null", pos)) { pos += 4; null } else fail()
                    '{' -> {
                        pos++
                        val map = linkedMapOf<String, Any?>()
                        skipWs()
                        if (pos < raw.length && raw[pos] == '}') {
                            pos++
                            return map
                        }
                        while (true) {
                            skipWs()
                            val key = parseString()
                            skipWs()
                            if (pos >= raw.length || raw[pos] != ':') fail()
                            pos++
                            map[key] = parseValue()
                            skipWs()
                            if (pos >= raw.length) fail()
                            when (raw[pos++]) {
                                '}' -> return map
                                ',' -> continue
                                else -> fail()
                            }
                        }
                    }
                    '[' -> {
                        pos++
                        val list = mutableListOf<Any?>()
                        skipWs()
                        if (pos < raw.length && raw[pos] == ']') {
                            pos++
                            return list
                        }
                        while (true) {
                            list.add(parseValue())
                            skipWs()
                            if (pos >= raw.length) fail()
                            when (raw[pos++]) {
                                ']' -> return list
                                ',' -> continue
                                else -> fail()
                            }
                        }
                    }
                    '-', in '0'..'9' -> {
                        val start = pos
                        while (pos < raw.length && raw[pos] in "0123456789+-.eE") pos++
                        val numStr = raw.substring(start, pos)
                        numStr.toDoubleOrNull() ?: fail()
                    }
                    else -> fail()
                }
            }

            val parsed = parseValue()
            skipWs()
            if (pos != raw.length || parsed !is Map<*, *>) fail()
            @Suppress("UNCHECKED_CAST")
            return parsed as Map<String, Any?>
        }
    }

    private val scanSchema = Schema.obj(
        properties = mapOf(
            "identified" to Schema.boolean(description = "True only if a real fruit is clearly visible with reasonable confidence"),
            "fruitNameEn" to Schema.string(description = "Exact English name of the fruit from the provided database, or empty string if uncertain"),
            "fruitNameBn" to Schema.string(description = "Bengali name of the fruit, or empty string if uncertain"),
            "confidence" to Schema.enumeration(
                values = listOf("HIGH", "MEDIUM", "LOW"),
                description = "Recognition confidence level"
            ),
            "notes" to Schema.string(description = "Short helpful note about variety or freshness, or why identification was uncertain")
        )
    )

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = scanSchema
                maxOutputTokens = 160
                temperature = 0.1f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )
    }

    // Fast latency-sensitive primary model per Firebase AI Logic guidance
    private val primaryModel by lazy {
        buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val fallbackModel by lazy {
        buildModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary vision model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary vision model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun identifyFruit(
        bitmap: Bitmap,
        availableFruits: List<CatalogFruit> = FruitCatalog.DEFAULT_FRUITS
    ): Result<FruitScanResult> {
        return try {
            if (!isOnlineProvider()) {
                return Result.failure(
                    IllegalStateException("Offline mode: AI camera scan needs internet. Tap any fruit from the list below.")
                )
            }
            if (Firebase.auth.currentUser == null) {
                return Result.failure(IllegalStateException("Google sign-in is required before using AI fruit recognition."))
            }
            if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
                return Result.failure(IllegalArgumentException("Invalid or empty image captured."))
            }
            val safeBitmap = MediaStorageHelper.scaleBitmap(bitmap, MAX_IMAGE_DIMENSION)

            val promptText =
                "Identify the main fruit in this photo. Return English name, Bengali name, confidence (HIGH/MEDIUM/LOW), and a 4-word note. If blurry or no fruit, set identified=false, confidence=\"LOW\", empty names."

            val input = content {
                image(safeBitmap)
                text(promptText)
            }

            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(input).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("AI Vision returned an empty response."))
            }

            Result.success(parseAndValidateScanResponse(jsonString, availableFruits))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Fruit recognition timed out", e)
            Result.failure(IllegalStateException("AI fruit scan timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Fruit recognition failed", e)
            val safeMsg = when {
                e.message?.contains("app check", ignoreCase = true) == true ->
                    "App verification failed. Please ensure App Check is configured."
                e is IllegalArgumentException || e is IllegalStateException -> e.localizedMessage
                else -> "Could not analyze fruit image right now. Please try again or select manually."
            }
            Result.failure(IllegalStateException(safeMsg ?: "Fruit recognition failed."))
        }
    }
}
