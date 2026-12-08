package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream

data class AiKycResult(
    val isMatch: Boolean,
    val confidenceScore: Int,
    val cniDetected: Boolean,
    val summaryEn: String,
    val summaryFr: String
)

class AiVerificationRepository {

    private companion object {
        const val TAG = "AiVerificationRepo"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L

        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }

    private val kycSchema = Schema.obj(
        properties = mapOf(
            "isMatch" to Schema.boolean(description = "True only if the selfie face matches the face on the ID card and valid ID features are visible"),
            "confidenceScore" to Schema.integer(description = "Confidence score from 0 to 100"),
            "cniDetected" to Schema.boolean(description = "True if the front/back images appear to be an official national ID card"),
            "summaryEn" to Schema.string(description = "Concise English verification explanation"),
            "summaryFr" to Schema.string(description = "Concise French verification explanation")
        )
    )

    private fun kycConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = kycSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = kycConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = kycConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int = 960): Pair<Bitmap, ByteArray>? {
        return try {
            val stream = context.contentResolver.openInputStream(uri) ?: return null
            val original = stream.use { BitmapFactory.decodeStream(it) } ?: return null
            val scale = minOf(1f, maxDim.toFloat() / maxOf(original.width, original.height))
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * scale).toInt().coerceAtLeast(1),
                    (original.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                original
            }
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            scaled to out.toByteArray()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode image uri=$uri", e)
            null
        }
    }

    suspend fun verifyClientIdentity(
        claimedName: String,
        claimedCniNumber: String,
        cniFrontBitmap: Bitmap,
        cniBackBitmap: Bitmap,
        selfieBitmap: Bitmap
    ): Result<AiKycResult> {
        return try {
            val prompt = content {
                text(
                    """
                    You are a strict KYC identity verification officer for a Cameroonian contract auction platform.
                    Inspect the 3 attached images in order:
                    1) Front of National ID Card (CNI)
                    2) Back of National ID Card (CNI)
                    3) Live Selfie of the applicant
                    Claimed Full Name: "$claimedName"
                    Claimed CNI Number: "$claimedCniNumber"
                    
                    Determine:
                    - Whether images 1 and 2 appear to be valid national ID card photos (front and back).
                    - Whether the person in the selfie (image 3) matches the portrait photo on the ID card (image 1), and whether the name/CNI details are consistent if legible.
                    - Output a realistic confidenceScore (0-100), isMatch boolean (true if confidenceScore >= 65 and face matches ID photo), cniDetected boolean, and concise explanations in English and French.
                    """.trimIndent()
                )
                image(cniFrontBitmap)
                image(cniBackBitmap)
                image(selfieBitmap)
            }

            val rawJson = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty verification response."))
            }

            val json = JSONObject(rawJson)
            val result = AiKycResult(
                isMatch = json.optBoolean("isMatch", false),
                confidenceScore = json.optInt("confidenceScore", 0).coerceIn(0, 100),
                cniDetected = json.optBoolean("cniDetected", false),
                summaryEn = json.optString("summaryEn", "Verification analyzed."),
                summaryFr = json.optString("summaryFr", "Vérification analysée.")
            )
            Result.success(result)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI KYC verification timed out", e)
            Result.failure(Exception("AI verification timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI KYC verification failed", e)
            Result.failure(e)
        }
    }
}
