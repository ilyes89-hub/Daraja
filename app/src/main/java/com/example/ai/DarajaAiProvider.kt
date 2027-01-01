package com.example.ai

import android.content.Context
import kotlinx.coroutines.flow.Flow

/**
 * Tunable generation parameters shared across Daraja AI providers.
 * Balanced defaults produce deep, structured academic explanations while staying grounded.
 */
data class DarajaAiGenerationConfig(
    val maxTokens: Int = DarajaAiTransport.DEFAULT_MAX_TOKENS,
    val temperature: Double = DarajaAiTransport.DEFAULT_TEMPERATURE,
    val topP: Double = DarajaAiTransport.DEFAULT_TOP_P
)

/**
 * Provider-agnostic chat request envelope.
 * Future providers (e.g., Groq, OpenAI-compatible endpoints) implement [DarajaAiProvider]
 * against this same contract with zero UI changes.
 */
data class DarajaAiProviderRequest(
    val messages: List<DarajaAiMessage>,
    val academicContext: String,
    val documentContext: String = "",
    val preferences: DarajaAiPreferences,
    val image: DarajaAiImagePayload? = null,
    val config: DarajaAiGenerationConfig = DarajaAiGenerationConfig(),
    val byokApiKey: String? = null,
    val proxyBaseUrl: String = DarajaAiTransport.DEFAULT_PROXY_BASE_URL
)

/**
 * Clean abstraction for streaming AI backends in Daraja AI.
 */
interface DarajaAiProvider {
    val id: String
    val supportsImages: Boolean

    fun stream(
        context: Context,
        request: DarajaAiProviderRequest
    ): Flow<DarajaAiStreamEvent>
}

/**
 * Default Cloudflare Worker proxy provider (`daraja-ai-proxy`).
 */
object ProxyDarajaAiProvider : DarajaAiProvider {
    override val id: String = "daraja_proxy"
    override val supportsImages: Boolean = false

    override fun stream(
        context: Context,
        request: DarajaAiProviderRequest
    ): Flow<DarajaAiStreamEvent> {
        val anonDeviceId = DarajaAiTransport.getOrCreateDeviceId(context)
        return DarajaAiTransport.executeProxyStream(
            request = request,
            deviceId = anonDeviceId
        )
    }
}

/**
 * Optional Bring-Your-Own-Key Gemini provider (direct device → Google AI HTTPS).
 */
object ByokGeminiAiProvider : DarajaAiProvider {
    override val id: String = "byok_gemini"
    override val supportsImages: Boolean = true

    override fun stream(
        context: Context,
        request: DarajaAiProviderRequest
    ): Flow<DarajaAiStreamEvent> {
        return DarajaAiTransport.executeByokGeminiStream(request = request)
    }
}

/**
 * Registry resolving the active [DarajaAiProvider] from user preferences.
 */
object DarajaAiProviderRegistry {
    fun resolve(mode: DarajaAiTransportMode): DarajaAiProvider = when (mode) {
        DarajaAiTransportMode.PROXY -> ProxyDarajaAiProvider
        DarajaAiTransportMode.BYOK -> ByokGeminiAiProvider
    }
}

/**
 * Smart sliding-window conversation trimmer.
 *
 * Preserves:
 * 1. The opening anchor turn (initial topic/question + reply when available) so long
 *    threads never lose their original context.
 * 2. The most recent turns fitting within [maxTotalChars] and [maxMessages].
 * 3. Always guarantees the latest valid user message is included.
 */
object DarajaAiConversationWindow {
    const val DEFAULT_MAX_MESSAGES = 18
    const val DEFAULT_MAX_TOTAL_CHARS = 18_000

    fun trim(
        messages: List<DarajaAiMessage>,
        maxMessages: Int = DEFAULT_MAX_MESSAGES,
        maxTotalChars: Int = DEFAULT_MAX_TOTAL_CHARS
    ): List<DarajaAiMessage> {
        val valid = messages.filter { it.content.isNotBlank() && it.error == null }
        if (valid.isEmpty()) return emptyList()
        if (valid.size <= maxMessages && valid.sumOf { it.content.length } <= maxTotalChars) {
            return valid
        }

        val lastIndex = valid.lastIndex
        val latestMsg = valid[lastIndex]
        val reservedAnchorIndices = linkedSetOf<Int>()

        // Preserve first user message (topic anchor) when distinct from the latest message
        val firstUserIdx = valid.indexOfFirst { it.role == DarajaAiRole.USER }
        if (firstUserIdx in 0 until lastIndex) {
            reservedAnchorIndices.add(firstUserIdx)
            val nextIdx = firstUserIdx + 1
            if (nextIdx < lastIndex && valid[nextIdx].role == DarajaAiRole.ASSISTANT &&
                valid[nextIdx].content.length <= 2_400
            ) {
                reservedAnchorIndices.add(nextIdx)
            }
        }

        val selectedIndices = linkedSetOf<Int>()
        var usedChars = latestMsg.content.length
        selectedIndices.add(lastIndex)

        // Reserve anchor turn if it fits comfortably (< 30% of budget)
        val anchorBudget = (maxTotalChars * 0.30).toInt()
        var anchorChars = 0
        for (idx in reservedAnchorIndices) {
            val len = valid[idx].content.length
            if (anchorChars + len <= anchorBudget && selectedIndices.size < maxMessages) {
                selectedIndices.add(idx)
                anchorChars += len
                usedChars += len
            }
        }

        // Fill newest → oldest turns until hitting message or character budget
        for (idx in (lastIndex - 1) downTo 0) {
            if (idx in selectedIndices) continue
            if (selectedIndices.size >= maxMessages) break
            val len = valid[idx].content.length
            if (usedChars + len > maxTotalChars) break
            selectedIndices.add(idx)
            usedChars += len
        }

        return selectedIndices.sorted().map { valid[it] }
    }
}
