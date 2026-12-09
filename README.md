# Tej AI

A modern Android AI chat assistant built with Kotlin and Jetpack Compose, powered by Google Gemini.

Created by **Tejas Londhe** — [LinkedIn](https://www.linkedin.com/in/tejas-londhe-4a2155339)

## Features

- Streaming AI chat with a word-by-word answer animation
- Image upload with text extraction (OCR)
- Live data inside the AI: current time, weather and latest news
- Chat history saved on the device (open, continue or delete old chats)
- Rotating greetings and suggestions that follow the conversation
- Markdown answers with code blocks and one-tap copy
- Dark, edge-to-edge UI with smooth animations

## Tech

- Kotlin, Jetpack Compose (Material 3)
- Google Gemini API (`generativeai` SDK)
- Open-Meteo (weather) and Google News RSS (headlines) — no extra keys needed
- Min Android 7.0 (API 24)

## Build it yourself

1. Get a free API key from [Google AI Studio](https://aistudio.google.com/app/apikey).
2. Create a file named `local.properties` in the project root (it is git-ignored) and add:

   ```properties
   GEMINI_API_KEY=your_key_here
   ```

3. Open the project in Android Studio and press Run, or build from a terminal:

   ```
   gradlew assembleDebug                         # unlimited messages
   gradlew assembleRelease                       # unlimited messages
   gradlew assembleRelease -PmessageLimit=3      # limited to 3 free messages per device
   ```

## Download

**[Download Tej-AI.apk](apk/Tej-AI.apk)** (Android 7.0 and newer)

1. Open the file on your phone and allow installing from your browser or Files app if asked.
2. If Play Protect warns about an unknown developer, tap **More details → Install anyway**.

This APK is limited to **3 free messages per device**. Builds made from the source are
unlimited by default.

> The AI key used by this APK belongs to the author and is limited in usage. To run the app
> with your own key, build it from source as described above.
