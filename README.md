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
   gradlew assembleDebug      # unlimited messages
   gradlew assembleRelease    # limited to 3 free messages per device
   ```

## About the APK

The API key is compiled into the app, so a public APK would expose it. For that reason no
APK is published in this repository. To try the app, build it with your own key as above, or
ask the author for a copy.

Release builds are limited to **3 free messages per device**; debug builds are unlimited.
