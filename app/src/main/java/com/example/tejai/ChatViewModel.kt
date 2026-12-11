package com.example.tejai

import android.app.Application
import android.graphics.Bitmap
import android.net.ConnectivityManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.Content
import com.google.ai.client.generativeai.type.FunctionCallPart
import com.google.ai.client.generativeai.type.RequestOptions
import com.google.ai.client.generativeai.type.RequestTimeoutException
import com.google.ai.client.generativeai.type.content
import com.example.tejai.ui.theme.AppAppearance
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Supported AI providers users can switch between in the header. */
enum class AiProvider(val label: String, val modelLabel: String, val keyName: String) {
    GEMINI("Gemini", "gemini-3.5-flash-lite", "GEMINI_API_KEY"),
    GROQ("Groq", GroqClient.TEXT_MODEL, "GROQ_API_KEY")
}

/** Provider-neutral conversation turn kept in memory for the active chat. */
data class ChatTurn(
    val isUser: Boolean,
    val text: String,
    val image: Bitmap? = null
)

data class ChatMessage(
    val id: Long,
    val text: String,
    val isUser: Boolean,
    val isError: Boolean = false,
    val image: Bitmap? = null,
    /** True for replies generated live, so the UI reveals them word by word. */
    val animate: Boolean = false,
    val localOnly: Boolean = false
)

/** Prompt used by the "Extract text" (OCR) action. */
const val OCR_PROMPT =
    "Extract all the text from this image exactly as it appears (OCR). " +
        "Keep the original reading order and line breaks. " +
        "Output only the extracted text with no commentary. " +
        "If the image contains no readable text, reply: No text found."

const val OCR_DISPLAY_TEXT = "📄 Extract text from this image"

internal const val API_KEY_SETUP_MESSAGE =
    "You can add your own Gemini or Groq API key in Settings → API keys and start chatting."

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

private val HISTORY_TOPICS = listOf(
    Regex("""\b(?:weather|forecasts?|temperatures?|rain)\b""") to listOf(
        Suggestion("☀️", "Will it rain where I live tomorrow?"),
        Suggestion("🌦️", "Help me plan around this weekend's weather")
    ),
    Regex("""\b(?:kotlin|android|code|coding|programming|apps?)\b""") to listOf(
        Suggestion("💻", "Give me a small coding challenge"),
        Suggestion("🛠️", "Show me a practical Android development tip")
    ),
    Regex("""\b(?:movies?|films?|cinema|watch)\b""") to listOf(
        Suggestion("🎬", "Suggest a feel-good movie for tonight"),
        Suggestion("🍿", "Recommend a movie based on my mood")
    ),
    Regex("""\b(?:cook|cooking|breakfast|dinner|recipes?|meals?|lunch)\b""") to listOf(
        Suggestion("🍳", "Suggest a healthy breakfast I can make quickly"),
        Suggestion("🥗", "Help me plan three easy meals for this week")
    ),
    Regex("""\b(?:study|studying|lessons?|exams?|learning|quiz)\b""") to listOf(
        Suggestion("📚", "Help me make a short study plan"),
        Suggestion("🧠", "Quiz me on a topic I choose")
    ),
    Regex("""\b(?:news|headlines?|cricket|sports)\b""") to listOf(
        Suggestion("📰", "What's making headlines today?"),
        Suggestion("🏏", "Summarize the latest cricket news")
    ),
    Regex("""\b(?:story|stories|poems?|writing|books?)\b""") to listOf(
        Suggestion("✍️", "Give me a creative writing prompt"),
        Suggestion("📖", "Recommend a short book based on my mood")
    )
)

private const val MAX_SAVED_CHATS = 50
private const val TRIAL_MESSAGES_SENT = "messages_sent"

class ChatViewModel(application: Application) : AndroidViewModel(application) {

    private var nextId = 1L

    // ---- saved chat history -------------------------------------------------------------------

    private val store = ChatStore(File(application.filesDir, "chats.json"))
    private val memory = ChatMemory(application.getSharedPreferences("personal_memory", Application.MODE_PRIVATE))
    private val settingsPrefs = application.getSharedPreferences("settings", Application.MODE_PRIVATE)
    private val apiKeyPrefs = application.getSharedPreferences("api_keys", Application.MODE_PRIVATE)
    private var savedApiKeys by mutableStateOf(
        AiProvider.entries.associateWith { apiKeyPrefs.getString(it.keyName, "").orEmpty() }
    )

    internal fun hasSavedApiKey(provider: AiProvider) = savedApiKeys[provider].orEmpty().isNotBlank()

    internal fun hasApiKey(provider: AiProvider) = apiKey(provider).isNotBlank()

    internal fun setApiKey(provider: AiProvider, value: String) {
        val key = value.trim()
        savedApiKeys = savedApiKeys + (provider to key)
        val edit = apiKeyPrefs.edit()
        if (key.isEmpty()) edit.remove(provider.keyName) else edit.putString(provider.keyName, key)
        edit.apply()
        if (!hasApiKey(selectedProvider)) {
            AiProvider.entries.firstOrNull(::hasApiKey)?.let(::selectProvider)
        }
    }

    private fun apiKey(provider: AiProvider): String =
        savedApiKeys[provider].orEmpty().ifBlank {
            when (provider) {
                AiProvider.GEMINI -> BuildConfig.GEMINI_API_KEY
                AiProvider.GROQ -> BuildConfig.GROQ_API_KEY
            }
        }

    internal var appearance by mutableStateOf(
        AppAppearance.entries.firstOrNull { it.name == settingsPrefs.getString("appearance", null) }
            ?: AppAppearance.DARK
    )
        private set

    internal fun selectAppearance(value: AppAppearance) {
        if (appearance == value) return
        appearance = value
        settingsPrefs.edit().putString("appearance", value.name).apply()
    }

    internal var showCreatorCredit by mutableStateOf(settingsPrefs.getBoolean("show_creator_credit", true))
        private set

    internal fun setCreatorCreditVisible(visible: Boolean) {
        showCreatorCredit = visible
        settingsPrefs.edit().putBoolean("show_creator_credit", visible).apply()
    }

    internal val savedMemories: List<String> get() = memory.entries

    internal fun saveMemory(text: String) = memory.save(text)

    internal fun forgetMemory(text: String) = memory.forget(text)

    /** Saved chats, newest first. */
    val conversations = mutableStateListOf<Conversation>()

    /** Id of the chat on screen (the time it was started). */
    var currentChatId by mutableLongStateOf(System.currentTimeMillis())
        private set

    // saving runs in its own scope so the last write still finishes if the screen is closing
    private val saveScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val saveMutex = Mutex()
    private var historyLoaded by mutableStateOf(false)
    internal var clearingHistory by mutableStateOf(false)
        private set
    internal var clearHistoryFailed by mutableStateOf(false)
        private set

    internal val canClearHistory: Boolean
        get() = historyLoaded && !isGenerating && !clearingHistory &&
            (conversations.isNotEmpty() || messages.any { it.isUser && !it.localOnly })

    private fun persist() {
        val snapshot = conversations.toList()
        saveScope.launch {
            saveMutex.withLock { withContext(Dispatchers.IO) { runCatching { store.save(snapshot) } } }
        }
    }

    internal fun clearAllHistory(onCleared: () -> Unit) {
        if (!canClearHistory) return
        clearingHistory = true
        clearHistoryFailed = false
        saveScope.launch {
            try {
                saveMutex.withLock { withContext(Dispatchers.IO) { store.save(emptyList()) } }
                conversations.clear()
                resetChat()
                onCleared()
            } catch (_: IOException) {
                clearHistoryFailed = true
            } finally {
                clearingHistory = false
            }
        }
    }

    /** Saves the chat on screen (once it has at least one question from the user). */
    private fun saveCurrent() {
        val stored = messages
            .filter { !it.localOnly && (it.text.isNotBlank() || it.image != null) }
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
        if (isGenerating || clearingHistory) return
        val chat = conversations.firstOrNull { it.id == id } ?: return
        suggestionsJob?.cancel()
        suggestions.clear()
        suggestionsAreFollowUps = false

        messages.clear()
        chat.messages.forEach { messages.add(ChatMessage(nextId++, it.text, it.isUser, it.isError)) }

        history.clear()
        history.add(ChatTurn(isUser = true, text = "Hey Tej AI, are you ready?"))
        chat.messages.filter { !it.isError && it.text.isNotBlank() }.forEach { m ->
            history.add(ChatTurn(isUser = m.isUser, text = m.text))
        }
        currentChatId = id
        refreshFollowUps()
    }

    fun deleteConversation(id: Long) {
        if (clearingHistory || (id == currentChatId && isGenerating)) return
        conversations.removeAll { it.id == id }
        persist()
        if (id == currentChatId) clearChat()
        else if (messages.none { it.isUser }) resetStarterSuggestions()
    }

    /** Recent topics for a fresh chat, or follow-ups to the conversation on screen. */
    val suggestions = mutableStateListOf<Suggestion>().apply { addAll(STARTER_IDEAS.shuffled().take(4)) }

    /** True when [suggestions] are follow-ups to the conversation rather than starter ideas. */
    var suggestionsAreFollowUps by mutableStateOf(false)
        private set

    private var suggestionsJob: Job? = null
    private var replyJob: Job? = null
    private var visibleReply: String? = null

    fun updateVisibleReply(messageId: Long, text: String) {
        if (replyJob?.isActive == true && messages.lastOrNull()?.id == messageId) {
            visibleReply = text
        }
    }

    fun stopReply() {
        replyJob?.cancel()
    }

    private fun recordReplyUsage() {
        if (!limitEnabled) return
        sentCount += 1
        trialPrefs.edit().putInt(TRIAL_MESSAGES_SENT, sentCount).apply()
    }

    private fun resetStarterSuggestions() {
        suggestionsJob?.cancel()
        suggestionsAreFollowUps = false
        val recentPrompts = conversations.take(6).flatMap { chat ->
            chat.messages.asReversed().filter { it.isUser && !it.isError }.take(3)
        }.map { it.text.lowercase() }
        val matchedTopics = recentPrompts.flatMap { prompt ->
            HISTORY_TOPICS.filter { (pattern, _) -> pattern.containsMatchIn(prompt) }
        }.distinct()
        val relatedIdeas = matchedTopics.take(3).map { (_, ideas) -> ideas.random() }
        suggestions.clear()
        suggestions.addAll((relatedIdeas + STARTER_IDEAS.shuffled()).distinctBy { it.prompt }.take(4))
    }

    /** Asks the model for 3 short follow-up questions that fit the latest part of the chat. */
    private fun refreshFollowUps() {
        suggestionsJob?.cancel()
        if (limitReached) return
        val conversation = messages.filterNot { it.localOnly }.dropWhile { !it.isUser }
            .filter { !it.isError && it.text.isNotBlank() }
        if (conversation.none { it.isUser } || conversation.none { !it.isUser }) return
        val previousQuestions = conversation.filter { it.isUser }.map { it.text.lowercase().trimEnd('?', '.') }.toSet()
        val transcript = conversation
            .takeLast(6)
            .joinToString("\n") { m ->
                (if (m.isUser) "User: " else "Assistant: ") + m.text.take(500)
            }
        val activeProvider = selectedProvider
        val key = apiKey(activeProvider)
        if (key.isBlank()) return
        suggestionsJob = viewModelScope.launch {
            try {
                delay(500)
                val prompt =
                    "Here is a conversation between a user and an AI assistant:\n\n$transcript\n\n" +
                        "Write exactly 3 short follow-up questions or requests the USER might want to send next, " +
                        "based on this conversation. Each must be under 9 words, written from the user's point of view, " +
                        "and move the conversation forward without repeating an earlier question. " +
                        "Output one per line with no numbering, bullets, quotes or extra text."
                val reply = when (activeProvider) {
                    AiProvider.GEMINI -> GenerativeModel(
                        modelName = activeProvider.modelLabel,
                        apiKey = key,
                        requestOptions = RequestOptions(timeout = 8_000L)
                    ).generateContent(prompt).text.orEmpty()
                    AiProvider.GROQ -> GroqClient.generateText(key, prompt)
                }

                val ideas = reply.lines()
                    .map { it.trim().trimStart('-', '*', '•', '·').replace(Regex("^\\d+[.)]\\s*"), "").trim().trim('"') }
                    .filter { it.length in 4..90 && it.lowercase().trimEnd('?', '.') !in previousQuestions }
                    .distinctBy { it.lowercase().trimEnd('?', '.') }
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
    private val trialPrefs = application.getSharedPreferences("trial_usage", Application.MODE_PRIVATE)

    var selectedProvider by mutableStateOf(loadInitialProvider())
        private set

    fun selectProvider(provider: AiProvider) {
        if (isGenerating || selectedProvider == provider) return
        suggestionsJob?.cancel()
        selectedProvider = provider
        usagePrefs.edit().putString("provider", provider.name).apply()
    }

    private fun loadInitialProvider(): AiProvider {
        val saved = usagePrefs.getString("provider", null)?.let { name ->
            AiProvider.entries.firstOrNull { it.name == name }
        }
        return saved?.takeIf(::hasApiKey)
            ?: AiProvider.entries.firstOrNull(::hasApiKey)
            ?: saved
            ?: AiProvider.GEMINI
    }

    private var sentCount by mutableIntStateOf(trialPrefs.getInt(TRIAL_MESSAGES_SENT, 0))

    val limitEnabled: Boolean get() = BuildConfig.MESSAGE_LIMIT > 0

    val messagesLeft: Int
        get() = if (limitEnabled) (BuildConfig.MESSAGE_LIMIT - sentCount).coerceAtLeast(0) else Int.MAX_VALUE

    val limitReached: Boolean get() = limitEnabled && messagesLeft <= 0

    private val systemPromptText =
        "You are Tej AI, a helpful, friendly, and direct AI assistant. " +
            "Answer directly in about 2–4 sentences by default. For lists or steps, use 3–5 short bullets instead. " +
            "Skip filler, repeated summaries, and extra examples. Give a longer answer only when the user asks for detail " +
            "or the task needs more explanation to be correct. Honor requests for complete transcriptions or other complete outputs. " +
            "You can look at images the user sends: describe them, answer questions about them, and read text in them. " +
            "You have live tools: get_weather (weather and forecast for a city), get_news (latest headlines, optionally on a topic) " +
            "and get_current_time (time in any time zone). Always use them for weather, news, today's events or the time somewhere else, " +
            "instead of guessing or relying on memory. Each user message starts with a [Live context] line giving the user's current " +
            "date, time and time zone: use it for 'today', 'now' and the user's own time, but never mention that line itself. " +
            "If the user asks about weather without naming a city, ask which city. " +
            "Report tool results faithfully, mention the place and day, and if a tool returns an error, say plainly that live data could not be fetched."

    private fun geminiModel(key: String, systemPrompt: Content, useTools: Boolean) = GenerativeModel(
        modelName = AiProvider.GEMINI.modelLabel,
        apiKey = key,
        requestOptions = RequestOptions(timeout = 25_000L),
        tools = if (useTools) listOf(LiveData.tool) else null,
        systemInstruction = systemPrompt
    )

    private fun freshHistory(greeting: String) = mutableListOf(
        ChatTurn(isUser = true, text = "Hey Tej AI, are you ready?"),
        ChatTurn(isUser = false, text = greeting)
    )

    private fun ChatTurn.toGeminiContent(): Content = content(role = if (isUser) "user" else "model") {
        if (image != null) image(image)
        text(text)
    }

    /** Conversation sent to the active model. Kept provider-neutral so switching works mid-chat. */
    private val history = freshHistory(firstGreeting)

    val messages = mutableStateListOf(
        ChatMessage(
            id = nextId++,
            text = firstGreeting,
            isUser = false
        )
    )

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { store.load() }
            val known = conversations.map { it.id }.toSet()
            conversations.addAll(loaded.filter { it.id !in known })
            conversations.sortByDescending { it.updatedAt }
            historyLoaded = true
            if (messages.none { it.isUser }) resetStarterSuggestions()
        }
    }

    /**
     * @param rawInput what is sent to the model.
     * @param attachment optional image sent together with the prompt.
     * @param displayText what is shown in the user's bubble (defaults to [rawInput]).
     */
    fun sendMessage(rawInput: String, attachment: Bitmap? = null, displayText: String? = null) {
        val prompt = rawInput.trim()
        if ((prompt.isEmpty() && attachment == null) || isGenerating || clearingHistory || limitReached) return
        if (attachment == null) {
            val memoryReply = memory.handleCommand(prompt)
            if (memoryReply != null) {
                messages.add(ChatMessage(nextId++, prompt, isUser = true, localOnly = true))
                messages.add(ChatMessage(nextId++, memoryReply, isUser = false, localOnly = true))
                recordReplyUsage()
                return
            }
        }
        val provider = selectedProvider
        val activeKey = apiKey(provider)
        if (activeKey.isBlank()) {
            messages.add(
                ChatMessage(
                    id = nextId++,
                    text = API_KEY_SETUP_MESSAGE,
                    isUser = false,
                    isError = true
                )
            )
            return
        }

        if (attachment == null) memory.rememberPreference(prompt)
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
        visibleReply = null
        suggestionsJob?.cancel()
        suggestions.clear()
        saveCurrent()

        replyJob = viewModelScope.launch(start = CoroutineStart.LAZY) {
            val question = LiveData.contextLine() + "\n" + prompt.ifEmpty { "Describe this image." }
            try {
                val connectivity = getApplication<Application>().getSystemService(ConnectivityManager::class.java)
                if (connectivity != null && connectivity.activeNetwork == null) throw NoRouteToHostException()

                fun showAnswer(text: String) {
                    val idx = messages.indexOfFirst { it.id == aiMessageId }
                    if (idx != -1) messages[idx] = messages[idx].copy(text = text)
                }

                val (sentQuestion, answer) = withTimeout(45_000L) {
                    when (provider) {
                        AiProvider.GEMINI -> streamGemini(activeKey, question, attachment, ::showAnswer)
                        AiProvider.GROQ -> streamGroq(activeKey, question, attachment, ::showAnswer)
                    }
                }

                val finalIdx = messages.indexOfFirst { it.id == aiMessageId }
                if (finalIdx != -1 && answer.isBlank()) {
                    messages[finalIdx] = messages[finalIdx].copy(
                        text = "No response text returned.",
                        isError = true
                    )
                } else if (finalIdx != -1) {
                    history.add(ChatTurn(isUser = true, text = sentQuestion, image = attachment))
                    history.add(ChatTurn(isUser = false, text = answer))
                    // Only answers that really arrived use up one of the free messages.
                    recordReplyUsage()
                    if (!limitReached) refreshFollowUps()
                }
            } catch (e: Exception) {
                val idx = messages.indexOfFirst { it.id == aiMessageId }
                val stopped = e !is TimeoutCancellationException &&
                    (e is CancellationException || !currentCoroutineContext().isActive)
                if (stopped) {
                    if (idx != -1) {
                        val partial = (visibleReply ?: messages[idx].text).trimEnd()
                        if (partial.isBlank()) {
                            messages.removeAt(idx)
                        } else {
                            messages[idx] = messages[idx].copy(text = partial, animate = false)
                            history.add(ChatTurn(isUser = true, text = question, image = attachment))
                            history.add(ChatTurn(isUser = false, text = partial))
                            recordReplyUsage()
                        }
                    }
                    currentCoroutineContext().ensureActive()
                    throw e
                } else if (idx != -1) {
                    messages[idx] = messages[idx].copy(
                        text = replyError(provider, activeKey, e),
                        isError = true,
                        animate = false
                    )
                }
            } finally {
                isGenerating = false
                replyJob = null
                saveCurrent()
            }
        }
        replyJob?.start()
    }

    private fun replyError(provider: AiProvider, activeKey: String, error: Exception): String {
        val causes = generateSequence<Throwable>(error) { it.cause }.toList()
        return when {
            causes.any { it is TimeoutCancellationException || it is RequestTimeoutException || it is SocketTimeoutException } ->
                "${provider.label} took too long to reply. Please try again."
            causes.any { it is UnknownHostException || it is ConnectException || it is NoRouteToHostException } ->
                "Couldn't reach ${provider.label}. Check your internet connection and try again."
            else -> {
                val detail = error.message?.replace(activeKey, "[redacted]") ?: "Please try again."
                "${provider.label} couldn't finish the reply. $detail"
            }
        }
    }

    private suspend fun streamGemini(
        key: String,
        question: String,
        attachment: Bitmap?,
        onText: (String) -> Unit
    ): Pair<String, String> {
        val systemPrompt = content { text(systemPromptText + memory.promptContext()) }
        val baseHistory = history.map { it.toGeminiContent() }
        fun userTurn(text: String) = content(role = "user") {
            if (attachment != null) image(attachment)
            text(text)
        }

        // Step 1: the model answers, or asks for live data (weather / news / time).
        var answer = ""
        val calls = mutableListOf<FunctionCallPart>()
        geminiModel(key, systemPrompt, useTools = true)
            .generateContentStream(*(baseHistory + userTurn(question)).toTypedArray()).collect { chunk ->
            calls += chunk.functionCalls
            chunk.text?.takeIf { it.isNotEmpty() }?.let { answer += it; onText(answer) }
        }

        if (calls.isEmpty()) return question to answer

        // Step 2: fetch the live data, then ask again with the real data attached as plain text.
        // (Tool calls are not echoed back to the model: the library cannot carry the
        // "thought signature" the API demands for that, and plain text works just as well.)
        answer = ""
        onText("")
        val sentQuestion = attachLiveData(question, calls.map { it.name to it.args })
        geminiModel(key, systemPrompt, useTools = false)
            .generateContentStream(*(baseHistory + userTurn(sentQuestion)).toTypedArray()).collect { chunk ->
            chunk.text?.takeIf { it.isNotEmpty() }?.let { answer += it; onText(answer) }
        }
        return sentQuestion to answer
    }

    private suspend fun streamGroq(
        apiKey: String,
        question: String,
        attachment: Bitmap?,
        onText: (String) -> Unit
    ): Pair<String, String> {
        val promptWithMemory = systemPromptText + memory.promptContext()
        val firstTurn = ChatTurn(isUser = true, text = question, image = attachment)
        val first = GroqClient.streamChat(
            apiKey = apiKey,
            systemPrompt = promptWithMemory,
            turns = history + firstTurn,
            tools = LiveData.openAiTools,
            onText = onText
        )
        if (first.toolCalls.isEmpty()) return question to first.text

        onText("")
        val sentQuestion = attachLiveData(question, first.toolCalls.map { it.name to it.args })
        val secondTurn = ChatTurn(isUser = true, text = sentQuestion, image = attachment)
        val second = GroqClient.streamChat(
            apiKey = apiKey,
            systemPrompt = promptWithMemory,
            turns = history + secondTurn,
            tools = null,
            onText = onText
        )
        return sentQuestion to second.text
    }

    private suspend fun attachLiveData(
        question: String,
        calls: List<Pair<String, Map<String, String?>>>
    ): String {
        val live = StringBuilder()
        for ((name, args) in calls) {
            if (live.isNotEmpty()) live.append("\n\n")
            live.append("Live data from $name(${args.entries.joinToString { "${it.key}=${it.value}" }}):\n")
            live.append(LiveData.execute(name, args).toString())
        }
        return question +
            "\n\n[Live data fetched just now for this question. Use it to answer, and do not mention this block:\n$live\n]"
    }

    fun clearChat() {
        if (isGenerating || clearingHistory) return
        resetChat()
    }

    private fun resetChat() {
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
