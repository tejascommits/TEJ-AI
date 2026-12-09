package com.example.tejai

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.FunctionCallPart
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

data class ChatMessage(
    val id: Long,
    val text: String,
    val isUser: Boolean,
    val isError: Boolean = false,
    val image: Bitmap? = null,
    /** True for replies generated live, so the UI reveals them word by word. */
    val animate: Boolean = false
)

/** Prompt used by the "Extract text" (OCR) action. */
const val OCR_PROMPT =
    "Extract all the text from this image exactly as it appears (OCR). " +
        "Keep the original reading order and line breaks. " +
        "Output only the extracted text with no commentary. " +
        "If the image contains no readable text, reply: No text found."

const val OCR_DISPLAY_TEXT = "📄 Extract text from this image"

private val GREETINGS = listOf(
    "Yo! Tej AI is live and ready. Ask away! 🔥",
    "Hey there! Tej AI at your service. What's on your mind? 😎",
    "Welcome back! Ready when you are. What shall we build today? 🚀",
    "Hello! I'm Tej AI. Ask me anything, I've got you covered. ✨",
    "What's up? Tej AI is online and fully charged. ⚡",
    "Namaste! Tej AI here. How can I help you today? 🙏",
    "Hey hey! Got a question, an idea, or an image? Let's dive in. 💡",
    "Good to see you! Throw me your toughest question. 🧠",
    "Tej AI reporting for duty! What are we solving first? 🫡",
    "Hi! Let's make something awesome together. Where do we start? 🌟"
)

/** A tappable idea shown under the chat. */
data class Suggestion(val emoji: String, val prompt: String)

private val STARTER_IDEAS = listOf(
    Suggestion("💡", "Explain quantum computing in simple words"),
    Suggestion("✍️", "Write a short poem about coding"),
    Suggestion("🗓️", "Help me plan a productive day"),
    Suggestion("🎲", "Tell me a fun fact I don't know"),
    Suggestion("🍳", "Suggest a quick dinner I can cook in 20 minutes"),
    Suggestion("🧘", "Give me a 5-minute routine to calm down"),
    Suggestion("💻", "Teach me one useful Kotlin trick"),
    Suggestion("🚀", "Give me 5 side-project ideas for an Android developer"),
    Suggestion("📚", "Summarize the key ideas of a famous book"),
    Suggestion("🌍", "Tell me something surprising about space"),
    Suggestion("🎯", "Help me set 3 realistic goals for this month"),
    Suggestion("🧠", "Give me a riddle and don't reveal the answer yet"),
    Suggestion("💬", "Help me write a polite message to decline an invite"),
    Suggestion("🏋️", "Make a simple 15-minute home workout"),
    Suggestion("🎬", "Recommend 3 movies based on a mood I pick"),
    Suggestion("🔐", "Explain how to create strong passwords I can remember")
)

private const val MAX_SAVED_CHATS = 50

class ChatViewModel(application: Application) : AndroidViewModel(application) {

    private var nextId = 1L

    // ---- saved chat history -------------------------------------------------------------------

    private val store = ChatStore(File(application.filesDir, "chats.json"))

    /** Saved chats, newest first. */
    val conversations = mutableStateListOf<Conversation>()

    /** Id of the chat on screen (the time it was started). */
    var currentChatId by mutableLongStateOf(System.currentTimeMillis())
        private set

    // saving runs in its own scope so the last write still finishes if the screen is closing
    private val saveScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val saveMutex = Mutex()

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { store.load() }
            val known = conversations.map { it.id }.toSet()
            conversations.addAll(loaded.filter { it.id !in known })
            conversations.sortByDescending { it.updatedAt }
        }
    }

    private fun persist() {
        val snapshot = conversations.toList()
        saveScope.launch { saveMutex.withLock { runCatching { store.save(snapshot) } } }
    }

    /** Saves the chat on screen (once it has at least one question from the user). */
    private fun saveCurrent() {
        val stored = messages
            .filter { it.text.isNotBlank() || it.image != null }
            .map { m ->
                StoredMessage(
                    text = if (m.isUser && m.image != null) "🖼️ " + m.text.ifBlank { "Photo" } else m.text,
                    isUser = m.isUser,
                    isError = m.isError
                )
            }
        val firstQuestion = stored.firstOrNull { it.isUser } ?: return
        val title = firstQuestion.text.replace('\n', ' ').trim().take(48)
        conversations.removeAll { it.id == currentChatId }
        conversations.add(0, Conversation(currentChatId, title, System.currentTimeMillis(), stored))
        while (conversations.size > MAX_SAVED_CHATS) conversations.removeAt(conversations.lastIndex)
        persist()
    }

    /** Loads a saved chat onto the screen and gives the AI its memory of it back. */
    fun openConversation(id: Long) {
        if (isGenerating) return
        val chat = conversations.firstOrNull { it.id == id } ?: return
        suggestionsJob?.cancel()
        suggestions.clear()
        suggestionsAreFollowUps = false

        messages.clear()
        chat.messages.forEach { messages.add(ChatMessage(nextId++, it.text, it.isUser, it.isError)) }

        history.clear()
        history.add(content(role = "user") { text("Hey Tej AI, are you ready?") })
        chat.messages.filter { !it.isError && it.text.isNotBlank() }.forEach { m ->
            history.add(content(role = if (m.isUser) "user" else "model") { text(m.text) })
        }
        currentChatId = id
    }

    fun deleteConversation(id: Long) {
        if (id == currentChatId && isGenerating) return
        conversations.removeAll { it.id == id }
        persist()
        if (id == currentChatId) clearChat()
    }

    /** Ideas shown under the chat: random starters at first, then follow-ups based on the conversation. */
    val suggestions = mutableStateListOf<Suggestion>().apply { addAll(STARTER_IDEAS.shuffled().take(4)) }

    /** True when [suggestions] are follow-ups to the conversation rather than starter ideas. */
    var suggestionsAreFollowUps by mutableStateOf(false)
        private set

    private var suggestionsJob: Job? = null

    private fun resetStarterSuggestions() {
        suggestionsJob?.cancel()
        suggestionsAreFollowUps = false
        suggestions.clear()
        suggestions.addAll(STARTER_IDEAS.shuffled().take(4))
    }

    /** Asks the model for 3 short follow-up questions that fit the latest part of the chat. */
    private fun refreshFollowUps() {
        suggestionsJob?.cancel()
        val transcript = messages
            .filter { !it.isError && it.text.isNotBlank() }
            .takeLast(6)
            .joinToString("\n") { m ->
                (if (m.isUser) "User: " else "Assistant: ") + m.text.take(500)
            }
        if (transcript.isBlank()) return

        suggestionsJob = viewModelScope.launch {
            try {
                val reply = plainModel.generateContent(
                    "Here is a conversation between a user and an AI assistant:\n\n$transcript\n\n" +
                        "Write exactly 3 short follow-up questions or requests the USER might want to send next, " +
                        "based on this conversation. Each must be under 9 words, written from the user's point of view, " +
                        "and different from each other. Output one per line with no numbering, bullets, quotes or extra text."
                ).text.orEmpty()

                val ideas = reply.lines()
                    .map { it.trim().trimStart('-', '*', '•', '·').replace(Regex("^\\d+[.)]\\s*"), "").trim().trim('"') }
                    .filter { it.length in 4..90 }
                    .take(3)
                if (ideas.isNotEmpty()) {
                    suggestions.clear()
                    suggestions.addAll(ideas.map { Suggestion("💬", it) })
                    suggestionsAreFollowUps = true
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // follow-ups are a nicety: if they fail just show nothing
            }
        }
    }

    private var lastGreeting = ""

    /** A random greeting that differs from the previous one. */
    private fun pickGreeting(): String {
        val next = GREETINGS.filter { it != lastGreeting }.random()
        lastGreeting = next
        return next
    }

    private val firstGreeting = pickGreeting()

    var isGenerating by mutableStateOf(false)
        private set

    // Per-device message limit (set by BuildConfig.MESSAGE_LIMIT; 0 = unlimited).
    // The count is stored on the device, so "New chat" and restarting the app do not reset it.
    private val usagePrefs = application.getSharedPreferences("usage", Application.MODE_PRIVATE)

    private var sentCount by mutableIntStateOf(usagePrefs.getInt("sent", 0))

    val limitEnabled: Boolean get() = BuildConfig.MESSAGE_LIMIT > 0

    val messagesLeft: Int
        get() = if (limitEnabled) (BuildConfig.MESSAGE_LIMIT - sentCount).coerceAtLeast(0) else Int.MAX_VALUE

    val limitReached: Boolean get() = limitEnabled && messagesLeft <= 0

    private val systemPrompt = content {
        text(
            "You are Tej AI, a helpful, friendly, and direct AI assistant. " +
                "Keep answers clear, practical, and easy to read. " +
                "You can look at images the user sends: describe them, answer questions about them, and read text in them. " +
                "You have live tools: get_weather (weather and forecast for a city), get_news (latest headlines, optionally on a topic) " +
                "and get_current_time (time in any time zone). Always use them for weather, news, today's events or the time somewhere else, " +
                "instead of guessing or relying on memory. Each user message starts with a [Live context] line giving the user's current " +
                "date, time and time zone: use it for 'today', 'now' and the user's own time, but never mention that line itself. " +
                "If the user asks about weather without naming a city, ask which city. " +
                "Report tool results faithfully, mention the place and day, and if a tool returns an error, say plainly that live data could not be fetched."
        )
    }

    /** Main model: can call the live-data tools. */
    private val generativeModel = GenerativeModel(
        modelName = "gemini-3.5-flash-lite",
        apiKey = BuildConfig.GEMINI_API_KEY,
        tools = listOf(LiveData.tool),
        systemInstruction = systemPrompt
    )

    /** Same persona but without tools: writes the final answer once live data has been fetched. */
    private val answerModel = GenerativeModel(
        modelName = "gemini-3.5-flash-lite",
        apiKey = BuildConfig.GEMINI_API_KEY,
        systemInstruction = systemPrompt
    )

    /** Plain model (no tools) used for the follow-up suggestions. */
    private val plainModel = GenerativeModel(
        modelName = "gemini-3.5-flash-lite",
        apiKey = BuildConfig.GEMINI_API_KEY
    )

    private fun freshHistory(greeting: String) = mutableListOf(
        content(role = "user") { text("Hey Tej AI, are you ready?") },
        content(role = "model") { text(greeting) }
    )

    /** Conversation sent to the model. Kept by hand so tool calls and results stay in it. */
    private val history = freshHistory(firstGreeting)

    val messages = mutableStateListOf(
        ChatMessage(
            id = nextId++,
            text = firstGreeting,
            isUser = false
        )
    )

    /**
     * @param rawInput what is sent to the model.
     * @param attachment optional image sent together with the prompt.
     * @param displayText what is shown in the user's bubble (defaults to [rawInput]).
     */
    fun sendMessage(rawInput: String, attachment: Bitmap? = null, displayText: String? = null) {
        val prompt = rawInput.trim()
        if ((prompt.isEmpty() && attachment == null) || isGenerating) return
        if (limitReached) return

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
                text = displayText ?: prompt,
                isUser = true,
                image = attachment
            )
        )

        val aiMessageId = nextId++
        messages.add(
            ChatMessage(
                id = aiMessageId,
                text = "",
                isUser = false,
                animate = true
            )
        )

        isGenerating = true
        suggestionsJob?.cancel()
        suggestions.clear()
        saveCurrent()

        viewModelScope.launch {
            try {
                val question = LiveData.contextLine() + "\n" + prompt.ifEmpty { "Describe this image." }

                fun userTurn(text: String) = content(role = "user") {
                    if (attachment != null) image(attachment)
                    text(text)
                }

                fun showAnswer(text: String) {
                    val idx = messages.indexOfFirst { it.id == aiMessageId }
                    if (idx != -1) messages[idx] = messages[idx].copy(text = text)
                }

                // Step 1: the model answers, or asks for live data (weather / news / time).
                var answer = ""
                val calls = mutableListOf<FunctionCallPart>()
                generativeModel.generateContentStream(*(history + userTurn(question)).toTypedArray()).collect { chunk ->
                    calls += chunk.functionCalls
                    chunk.text?.takeIf { it.isNotEmpty() }?.let { answer += it; showAnswer(answer) }
                }

                var sentQuestion = question
                if (calls.isNotEmpty()) {
                    // Step 2: fetch the live data, then ask again with the real data attached as plain text.
                    // (Tool calls are not echoed back to the model: the library cannot carry the
                    // "thought signature" the API demands for that, and plain text works just as well.)
                    answer = ""
                    showAnswer("")
                    val live = StringBuilder()
                    for (call in calls) {
                        if (live.isNotEmpty()) live.append("\n\n")
                        live.append("Live data from ${call.name}(${call.args.entries.joinToString { "${it.key}=${it.value}" }}):\n")
                        live.append(LiveData.execute(call.name, call.args).toString())
                    }
                    sentQuestion = question +
                        "\n\n[Live data fetched just now for this question. Use it to answer, and do not mention this block:\n$live\n]"
                    answerModel.generateContentStream(*(history + userTurn(sentQuestion)).toTypedArray()).collect { chunk ->
                        chunk.text?.takeIf { it.isNotEmpty() }?.let { answer += it; showAnswer(answer) }
                    }
                }

                history.add(userTurn(sentQuestion))
                history.add(content(role = "model") { text(answer) })

                val finalIdx = messages.indexOfFirst { it.id == aiMessageId }
                if (finalIdx != -1 && messages[finalIdx].text.isBlank()) {
                    messages[finalIdx] = messages[finalIdx].copy(
                        text = "No response text returned.",
                        isError = true
                    )
                } else {
                    // Only answers that really arrived use up one of the free messages.
                    sentCount += 1
                    usagePrefs.edit().putInt("sent", sentCount).apply()
                    if (!limitReached) refreshFollowUps()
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
                saveCurrent()
            }
        }
    }

    fun clearChat() {
        if (isGenerating) return
        resetStarterSuggestions()
        currentChatId = System.currentTimeMillis()
        messages.clear()
        history.clear()
        messages.add(
            ChatMessage(
                id = nextId++,
                text = pickGreeting().also { history.addAll(freshHistory(it)) },
                isUser = false
            )
        )
    }
}
