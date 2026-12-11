package com.example.tejai

import android.util.Xml
import com.google.ai.client.generativeai.type.Schema
import com.google.ai.client.generativeai.type.Tool
import com.google.ai.client.generativeai.type.defineFunction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Live, real-world data the model can ask for through function calling:
 * current time (device clock), weather (Open-Meteo) and news (Google News RSS).
 * None of these services need an API key.
 */
object LiveData {

    private data class ToolParam(val name: String, val description: String, val required: Boolean = false)

    private data class ToolDef(val name: String, val description: String, val params: List<ToolParam>)

    private val toolDefs = listOf(
        ToolDef(
            name = "get_current_time",
            description = "Get the current date and time in a place. Use it for questions like " +
                "'what time is it in Tokyo?'. Leave timezone empty for the user's own local time.",
            params = listOf(
                ToolParam(
                    "timezone",
                    "IANA time zone id, for example Asia/Kolkata, America/New_York, Europe/London, Asia/Tokyo. Empty for the user's own zone."
                )
            )
        ),
        ToolDef(
            name = "get_weather",
            description = "Get the live current weather and a 3-day forecast for a city. " +
                "Use it for any question about weather, temperature, rain, or what to wear.",
            params = listOf(
                ToolParam("location", "City name, for example Pune, Mumbai, London or New York.", required = true)
            )
        ),
        ToolDef(
            name = "get_news",
            description = "Get the latest live news headlines. Use it for any question about news, " +
                "what is happening today, or recent events on a topic.",
            params = listOf(
                ToolParam("topic", "Topic to search for, for example 'cricket', 'AI', 'stock market'. Empty for top headlines."),
                ToolParam("country", "Two-letter country code for the news edition, for example IN, US, GB. Defaults to IN.")
            )
        )
    )

    val tool = Tool(
        functionDeclarations = toolDefs.map { def ->
            defineFunction(
                name = def.name,
                description = def.description,
                parameters = def.params.map { Schema.str(it.name, it.description) },
                requiredParameters = def.params.filter { it.required }.map { it.name }
            )
        }
    )

    /** OpenAI-compatible tool definitions used by Groq function calling. */
    val openAiTools: JSONArray = JSONArray().apply {
        toolDefs.forEach { def ->
            val props = JSONObject()
            val req = JSONArray()
            def.params.forEach { p ->
                props.put(p.name, JSONObject().put("type", "string").put("description", p.description))
                if (p.required) req.put(p.name)
            }
            put(
                JSONObject()
                    .put("type", "function")
                    .put(
                        "function",
                        JSONObject()
                            .put("name", def.name)
                            .put("description", def.description)
                            .put(
                                "parameters",
                                JSONObject()
                                    .put("type", "object")
                                    .put("properties", props)
                                    .put("required", req)
                            )
                    )
            )
        }
    }

    /** One line with the device's current date, time and zone, sent along with every message. */
    fun contextLine(): String {
        val tz = TimeZone.getDefault()
        val now = Date()
        val fmt = SimpleDateFormat("EEEE, d MMMM yyyy, HH:mm", Locale.ENGLISH).apply { timeZone = tz }
        return "[Live context: the user's device time is ${fmt.format(now)} (${tz.id}, ${utcOffset(tz, now)}).]"
    }

    suspend fun execute(name: String, args: Map<String, String?>): JSONObject =
        withContext(Dispatchers.IO) {
            try {
                when (name) {
                    "get_current_time" -> currentTime(args["timezone"])
                    "get_weather" -> weather(args["location"])
                    "get_news" -> news(args["topic"], args["country"])
                    else -> error("Unknown tool: $name")
                }
            } catch (e: Exception) {
                JSONObject().put("error", e.message ?: "The live data request failed. Check the internet connection.")
            }
        }

    // ---- time ----------------------------------------------------------------------------------

    private fun utcOffset(tz: TimeZone, at: Date): String {
        val minutes = tz.getOffset(at.time) / 60_000
        val sign = if (minutes < 0) "-" else "+"
        val abs = kotlin.math.abs(minutes)
        return "UTC%s%02d:%02d".format(sign, abs / 60, abs % 60)
    }

    private fun currentTime(timezone: String?): JSONObject {
        val wanted = timezone?.trim().orEmpty()
        val tz = if (wanted.isEmpty()) {
            TimeZone.getDefault()
        } else {
            val id = TimeZone.getAvailableIDs().firstOrNull { it.equals(wanted.replace(' ', '_'), ignoreCase = true) }
                ?: error("Unknown time zone '$wanted'. Use an IANA id such as Asia/Tokyo.")
            TimeZone.getTimeZone(id)
        }
        val now = Date()
        val fmt = SimpleDateFormat("EEEE, d MMMM yyyy, hh:mm a", Locale.ENGLISH).apply { timeZone = tz }
        return JSONObject()
            .put("timezone", tz.id)
            .put("utc_offset", utcOffset(tz, now))
            .put("local_datetime", fmt.format(now))
    }

    // ---- weather -------------------------------------------------------------------------------

    private fun weather(location: String?): JSONObject {
        val place = location?.trim().orEmpty()
        if (place.isEmpty()) error("A city name is required.")

        val geo = JSONObject(
            httpGet("https://geocoding-api.open-meteo.com/v1/search?name=${enc(place)}&count=1&language=en&format=json")
        ).optJSONArray("results")
        if (geo == null || geo.length() == 0) error("Could not find a place called '$place'.")
        val spot = geo.getJSONObject(0)

        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${spot.getDouble("latitude")}&longitude=${spot.getDouble("longitude")}" +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
            "&forecast_days=3&timezone=auto"
        val data = JSONObject(httpGet(url))
        val cur = data.getJSONObject("current")
        val daily = data.getJSONObject("daily")

        val forecast = JSONArray()
        val days = daily.getJSONArray("time")
        for (i in 0 until days.length()) {
            forecast.put(
                JSONObject()
                    .put("date", days.getString(i))
                    .put("condition", weatherText(daily.getJSONArray("weather_code").getInt(i)))
                    .put("max_c", daily.getJSONArray("temperature_2m_max").getDouble(i))
                    .put("min_c", daily.getJSONArray("temperature_2m_min").getDouble(i))
                    .put("rain_chance_percent", daily.getJSONArray("precipitation_probability_max").optInt(i))
            )
        }

        val label = listOf(spot.optString("name"), spot.optString("admin1"), spot.optString("country"))
            .filter { it.isNotBlank() }.joinToString(", ")
        return JSONObject()
            .put("location", label)
            .put("local_time", cur.getString("time").replace('T', ' '))
            .put(
                "current",
                JSONObject()
                    .put("condition", weatherText(cur.getInt("weather_code")))
                    .put("temperature_c", cur.getDouble("temperature_2m"))
                    .put("feels_like_c", cur.getDouble("apparent_temperature"))
                    .put("humidity_percent", cur.getInt("relative_humidity_2m"))
                    .put("wind_kmh", cur.getDouble("wind_speed_10m"))
                    .put("precipitation_mm", cur.getDouble("precipitation"))
            )
            .put("forecast", forecast)
    }

    private fun weatherText(code: Int): String = when (code) {
        0 -> "Clear sky"
        1 -> "Mainly clear"
        2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog"
        51, 53, 55 -> "Drizzle"
        56, 57 -> "Freezing drizzle"
        61 -> "Light rain"
        63 -> "Rain"
        65 -> "Heavy rain"
        66, 67 -> "Freezing rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Rain showers"
        85, 86 -> "Snow showers"
        95 -> "Thunderstorm"
        96, 99 -> "Thunderstorm with hail"
        else -> "Unknown"
    }

    // ---- news ----------------------------------------------------------------------------------

    private fun news(topic: String?, country: String?): JSONObject {
        val cc = country?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.length == 2 } ?: "IN"
        val edition = "hl=en-$cc&gl=$cc&ceid=$cc:en"
        val query = topic?.trim().orEmpty()
        val url = if (query.isEmpty()) {
            "https://news.google.com/rss?$edition"
        } else {
            "https://news.google.com/rss/search?q=${enc(query)}&$edition"
        }

        val parser = Xml.newPullParser()
        parser.setInput(StringReader(httpGet(url)))
        val items = JSONArray()
        var inItem = false
        var title = ""; var source = ""; var published = ""
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && items.length() < 8) {
            when (event) {
                XmlPullParser.START_TAG -> when {
                    parser.name == "item" -> { inItem = true; title = ""; source = ""; published = "" }
                    inItem && parser.name == "title" -> title = parser.nextText()
                    inItem && parser.name == "pubDate" -> published = parser.nextText()
                    inItem && parser.name == "source" -> source = parser.nextText()
                }
                XmlPullParser.END_TAG -> if (parser.name == "item") {
                    inItem = false
                    val clean = if (source.isNotEmpty()) title.removeSuffix(" - $source") else title
                    items.put(
                        JSONObject().put("headline", clean).put("source", source).put("published", published)
                    )
                }
            }
            event = parser.next()
        }
        if (items.length() == 0) error("No news found${if (query.isNotEmpty()) " for '$query'" else ""}.")
        return JSONObject()
            .put("topic", query.ifEmpty { "top headlines" })
            .put("edition", cc)
            .put("articles", items)
    }

    // ---- http ----------------------------------------------------------------------------------

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun httpGet(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 8_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("User-Agent", "TejAI/1.0 (Android)")
            if (conn.responseCode !in 200..299) error("The service returned HTTP ${conn.responseCode}.")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
