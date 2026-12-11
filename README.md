# Tej AI

An Android AI chat assistant built with Kotlin and Jetpack Compose, powered by Gemini and Groq.

Created by **Tejas Londhe** — [LinkedIn](https://www.linkedin.com/in/tejas-londhe-4a2155339)

## Features

- Streaming AI chat with a word-by-word answer animation
- Camera and photo attachments with text extraction (OCR)
- Live data inside the AI: current time, weather and latest news
- Chat history saved on the device (open, continue or delete old chats)
- Rotating greetings and suggestions that follow the conversation
- Markdown answers with code blocks, one-tap copy, and read-aloud
- Light and dark themes, plus saved preferences the assistant can remember

## Tech

- Kotlin, Jetpack Compose (Material 3)
- Google Gemini API (`generativeai` SDK) & Groq Chat Completions API (`openai/gpt-oss-120b` / `qwen/qwen3.8-27b`)
- Open-Meteo (weather) and Google News RSS (headlines) — no extra keys needed
- Min Android 7.0 (API 24)

## Build it yourself

1. Get API keys from [Google AI Studio](https://aistudio.google.com/app/apikey) and/or [Groq Console](https://console.groq.com/keys).
2. Create a file named `local.properties` in the project root (it is git-ignored) and add:

   ```properties
   GEMINI_API_KEY=your_gemini_key_here
   GROQ_API_KEY=your_groq_key_here
   ```

3. Open the project in Android Studio and press Run, or build from a terminal:

   ```
   gradlew assembleDebug       # personal build with unlimited messages
   gradlew assembleRelease     # public build with five messages per device
   ```

## Download

**[Download Tej-AI.apk](https://github.com/tejascommits/TEJ-AI/raw/refs/heads/main/apk/Tej-AI.apk)** (Android 7.0 and newer)

1. Open the file on your phone and allow installing from your browser or Files app if asked.
2. In TEJ AI, open **Settings → API keys** and save your own [Gemini](https://aistudio.google.com/app/apikey) or [Groq](https://console.groq.com/keys) key.

The public APK includes **five messages per device** across Gemini and Groq. The app counts messages that receive a reply and locks the composer after the fifth. It stores the count locally, so clearing the app's data resets it.

Release builds ship with empty API key fields. Your personal debug build reads its keys from `local.properties`.
