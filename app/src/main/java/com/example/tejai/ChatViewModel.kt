package com.example.tejai

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.launch

data class ChatMessage(
    val id: Long,
    val text: String,
    val isUser: Boolean,
    val isError: Boolean = false
)

class ChatViewModel : ViewModel() {

    private var nextId = 1L

    var isGenerating by mutableStateOf(false)
        private set

    private val generativeModel = GenerativeModel(
        modelName = "gemini-3.5-flash-lite",
        apiKey = BuildConfig.GEMINI_API_KEY,
        systemInstruction = content {
            text("You are TEJ AI, a helpful, friendly, and direct AI assistant. Keep answers clear, practical, and easy to read.")
        }
    )

    private val chat = generativeModel.startChat(
        history = listOf(
            content(role = "user") { text("Hey TEJ AI, are you ready?") },
            content(role = "model") { text("Yo! TEJ AI is live and ready. Ask away! 🔥") }
        )
    )

    val messages = mutableStateListOf(
        ChatMessage(
            id = nextId++,
            text = "Yo! TEJ AI is live and ready. Ask away! 🔥",
            isUser = false
        )
    )

    fun sendMessage(rawInput: String) {
        val prompt = rawInput.trim()
        if (prompt.isEmpty() || isGenerating) return

        if (BuildConfig.GEMINI_API_KEY.isBlank()) {
            messages.add(
                ChatMessage(
                    id = nextId++,
                    text = "GEMINI_API_KEY missing in local.properties. Add your key and sync Gradle.",
                    isUser = false,
                    isError = true
                )
            )
            return
        }

        messages.add(
            ChatMessage(
                id = nextId++,
                text = prompt,
                isUser = true
            )
        )

        val aiMessageId = nextId++
        messages.add(
            ChatMessage(
                id = aiMessageId,
                text = "",
                isUser = false
            )
        )

        isGenerating = true

        viewModelScope.launch {
            try {
                var accumulatedText = ""
                chat.sendMessageStream(prompt).collect { chunk ->
                    val piece = chunk.text
                    if (!piece.isNullOrEmpty()) {
                        accumulatedText += piece
                        val idx = messages.indexOfFirst { it.id == aiMessageId }
                        if (idx != -1) {
                            messages[idx] = messages[idx].copy(text = accumulatedText)
                        }
                    }
                }

                val finalIdx = messages.indexOfFirst { it.id == aiMessageId }
                if (finalIdx != -1 && messages[finalIdx].text.isBlank()) {
                    messages[finalIdx] = messages[finalIdx].copy(
                        text = "No response text returned.",
                        isError = true
                    )
                }
            } catch (e: Exception) {
                val idx = messages.indexOfFirst { it.id == aiMessageId }
                val errorMsg = e.localizedMessage ?: e.message ?: "Unknown error"
                if (idx != -1) {
                    messages[idx] = messages[idx].copy(
                        text = "Error: $errorMsg",
                        isError = true
                    )
                }
            } finally {
                isGenerating = false
            }
        }
    }

    fun clearChat() {
        if (isGenerating) return
        messages.clear()
        messages.add(
            ChatMessage(
                id = nextId++,
                text = "Fresh TEJ AI chat started! What's up? 🚀",
                isUser = false
            )
        )
    }
}