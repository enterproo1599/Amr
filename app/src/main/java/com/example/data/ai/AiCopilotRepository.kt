package com.example.data.ai

import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

class AiCopilotRepository {

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = content {
                text(
                    "أنت مساعد هندسي ميداني متخصص في أعمال الطرق والدمك وفحص الجودة (WIR) لمشروع تنمية الريف المصري الجديد بغرب غرب المنيا بإشراف مكتب أ.د/ حسن مهدي. أجب بالعربية الفصحى الهندسية المختصرة والدقيقة اعتماداً على بيانات السياق المرفقة فقط، ولا تخترع أرقاماً غير موجودة.",
                )
            },
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = content {
                text(
                    "أنت مساعد هندسي ميداني لمشروع الريف المصري بغرب غرب المنيا. أجب بالعربية باختصار ودقة بناءً على المعطيات فقط.",
                )
            },
        )
    }

    fun streamEngineeringAnswer(
        prompt: String,
        projectContextSummary: String,
    ): Flow<String> = flow {
        val redactedPrompt = redactPii(prompt)
        val fullPrompt = "سياق المشروع الحالي:\n$projectContextSummary\n\nسؤال المهندس:\n$redactedPrompt"
        val responseText = generateWithFallback(fullPrompt)
        emit(responseText)
    }

    private suspend fun generateWithFallback(prompt: String): String {
        return try {
            withTimeout(25_000L) {
                primaryModel.generateContent(prompt).text ?: "لم يتم استلام رد من النموذج."
            }
        } catch (t: Throwable) {
            if (t is CancellationException && t !is TimeoutCancellationException) throw t
            if (!isTransientOrTimeout(t)) {
                throw t
            }
            withTimeout(35_000L) {
                fallbackModel.generateContent(prompt).text ?: "لم يتم استلام رد من النموذج."
            }
        }
    }

    private fun isTransientOrTimeout(t: Throwable): Boolean {
        if (t is TimeoutCancellationException) return true
        val msg = (t.message ?: "").lowercase()
        // Never silently fall back on App Check / client 400 / 403 configuration errors
        if (msg.contains("403") || msg.contains("400") || msg.contains("app check")) return false
        return msg.contains("429") ||
            msg.contains("503") ||
            msg.contains("504") ||
            msg.contains("unavailable") ||
            msg.contains("resource exhausted") ||
            msg.contains("timeout")
    }

    private fun redactPii(text: String): String = text
        .replace(Regex("""[a-zA-Z0-9._%+\-]+@[a-zA-Z0-9.\-]+\.[a-zA-Z]{2,}"""), "[بريد-محجوب]")
        .replace(Regex("""\b01\d{9}\b"""), "[رقم-محجوب]")
}
