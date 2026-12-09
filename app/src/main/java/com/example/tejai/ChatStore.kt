package com.example.tejai

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** A message as saved on disk (images are not saved, only their text). */
data class StoredMessage(val text: String, val isUser: Boolean, val isError: Boolean)

/** One saved chat. [id] is the time it was started, [updatedAt] the time of its latest change. */
data class Conversation(
    val id: Long,
    val title: String,
    val updatedAt: Long,
    val messages: List<StoredMessage>
)

/** Keeps all saved chats in one small JSON file inside the app's private storage. */
class ChatStore(private val file: File) {

    fun load(): List<Conversation> = try {
        if (!file.exists()) {
            emptyList()
        } else {
            val root = JSONObject(file.readText())
            val list = root.optJSONArray("conversations") ?: JSONArray()
            (0 until list.length()).map { i ->
                val c = list.getJSONObject(i)
                val msgs = c.optJSONArray("messages") ?: JSONArray()
                Conversation(
                    id = c.getLong("id"),
                    title = c.optString("title"),
                    updatedAt = c.optLong("updatedAt"),
                    messages = (0 until msgs.length()).map { j ->
                        val m = msgs.getJSONObject(j)
                        StoredMessage(m.optString("t"), m.optBoolean("u"), m.optBoolean("e"))
                    }
                )
            }.sortedByDescending { it.updatedAt }
        }
    } catch (e: Exception) {
        // A damaged file must never crash the app: start with an empty history.
        emptyList()
    }

    fun save(conversations: List<Conversation>) {
        val list = JSONArray()
        conversations.forEach { c ->
            list.put(
                JSONObject()
                    .put("id", c.id)
                    .put("title", c.title)
                    .put("updatedAt", c.updatedAt)
                    .put(
                        "messages",
                        JSONArray().also { arr ->
                            c.messages.forEach { m ->
                                arr.put(JSONObject().put("t", m.text).put("u", m.isUser).put("e", m.isError))
                            }
                        }
                    )
            )
        }
        // write to a temp file first so a crash mid-write cannot corrupt the saved history
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(JSONObject().put("conversations", list).toString())
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText())
            tmp.delete()
        }
    }
}
