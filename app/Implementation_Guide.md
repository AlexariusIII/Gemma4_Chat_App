

## Goal

Build a **native Android** app in **Kotlin** with a simple chat UI that sends every prompt to a **locally stored model** and returns answers **entirely on-device**. Use **Jetpack Compose** for UI and **LiteRT-LM** for inference; LiteRT-LM’s Kotlin API supports `Engine`, `Conversation`, and streaming responses via `sendMessageAsync`, and Compose is Google’s modern native UI toolkit with Material 3 support.

## Recommended stack

- Kotlin
- Jetpack Compose + Material 3
- ViewModel
- Coroutines + Flow
- LiteRT-LM Android Kotlin SDK
- A local **Gemma 3 1B Chat Ready** model in `.litertlm` format

The LiteRT-LM Kotlin getting-started doc shows the Android Maven artifact `com.google.ai.edge.litertlm:litertlm-android:latest.release`, the `EngineConfig` / `Engine` / `ConversationConfig` flow, and notes that `engine.initialize()` can take significant time, so it should run off the UI thread. The same doc uses **Gemma3-1B-IT** as the example model in its sample chat app, and Google’s LiteRT-LM overview marks “Chat Ready” models as instruction-tuned.

## Offline delivery strategy

If you distribute through Google Play, package the model in an **AI pack** and choose **install-time** delivery so the model is present before first launch. Play for On-device AI supports install-time, fast-follow, and on-demand delivery, and AI packs contain models only. If you do not use Play, bundle the model locally and copy it into app-specific storage before first use; do not add any cloud fallback.

## Legal notes

Gemma can be used, reproduced, modified, and distributed only under the **Gemma Terms of Use**, and you must comply with the **Gemma Prohibited Use Policy** and applicable law.

## Project structure

app/  
  src/main/java/com/yourapp/  
    MainActivity.kt  
  
    ui/  
      ChatScreen.kt  
      ChatViewModel.kt  
      MessageBubble.kt  
  
    ai/  
      LlmService.kt  
      PromptBuilder.kt  
  
    data/  
      AppDatabase.kt  
      MessageEntity.kt  
      ChatDao.kt  
  
  src/main/assets/models/  
    gemma3_1b.litertlm

## Implementation steps

### 1) Create the Android app

Start with a standard **Android Studio** project in **Kotlin** using **Jetpack Compose** and **Material 3**. Keep the app single-module for v1. The UI only needs one screen: chat history, input box, send button, and a streaming assistant reply area.

### 2) Add the LiteRT-LM dependency

Add the Android LiteRT-LM artifact shown in the official getting-started doc:

dependencies {  
    implementation("com.google.ai.edge.litertlm:litertlm-android:latest.release")  
}

The doc also shows that the model path is supplied to `EngineConfig`, so you will want to keep the model file in a known local path or copy it there on first run.

### 3) Put the model on device

For development, place the `.litertlm` file in `src/main/assets/models/` and copy it to `context.filesDir` on first launch. For production via Play, move to an AI pack with install-time delivery. The app must never depend on a remote model download if “100% offline” is a hard requirement.

### 4) Build the inference service

Create a small Kotlin service that owns the LiteRT-LM engine and conversation.

The official pattern is:

val engineConfig = EngineConfig(  
    modelPath = modelPath,  
    backend = Backend.CPU(),  
    cacheDir = context.cacheDir.path  
)  
  
val engine = Engine(engineConfig)  
engine.initialize()  
  
val conversation = engine.createConversation(  
    ConversationConfig(  
        systemInstruction = Contents.of("You are a helpful assistant."),  
        samplerConfig = SamplerConfig(  
            topK = 40,  
            topP = 0.95,  
            temperature = 0.7f  
        )  
    )  
)

The docs say `engine.initialize()` can take up to about 10 seconds, so initialize it in a coroutine or background thread. Start with **CPU** first; GPU/NPU can come later if needed.

### 5) Stream responses into the UI

Use the Flow-based streaming API:

conversation.sendMessageAsync(userPrompt)  
    .catch { error -> /* show error state */ }  
    .collect { message -> /* append partial output */ }

The getting-started doc explicitly recommends the Flow form for coroutine users. That is the best fit for a Compose chat screen because it lets you update the assistant bubble token-by-token.

### 6) Build the ViewModel

Keep UI state in a `ChatViewModel`:

- list of messages
- current input text
- loading / streaming state
- error state

The ViewModel should call `LlmService.send()` and expose the streamed result as state for Compose. Do not let the UI talk to LiteRT-LM directly.

### 7) Build the Compose chat screen

The screen should contain:

- `LazyColumn` for message history
- `TextField` for prompt input
- `Button` to send
- optional progress indicator while the engine loads

Use Material 3 components and keep the layout simple. Compose is the right choice here because it is Google’s native declarative UI toolkit for Android.

### 8) Add lifecycle handling

Load the model once when the app starts or when the chat screen opens. Close the `Conversation` and `Engine` when the app is destroyed or when you explicitly reset the session. The LiteRT-LM docs show both objects are intended to be closed when done.

### 9) Keep the first version tiny

For v1, do **only** this:

- one local model
- one chat screen
- one session
- no voice
- no avatar
- no diary
- no cloud

That keeps the first implementation focused on proving the offline LLM loop.

## Suggested classes

MainActivity  
ChatScreen  
ChatViewModel  
LlmService  
PromptBuilder  
ChatMessageEntity (later, if you add persistence)

## Prompt builder

Keep prompt formatting in one place:

object PromptBuilder {  
    fun build(userText: String): String = """  
        You are a helpful assistant.  
        Reply naturally and concisely.  
  
        User: $userText  
        Assistant:  
    """.trimIndent()  
}

For the first version, a simple prompt wrapper is enough.

## Acceptance criteria

The first version is done when all of these are true:

- the app opens without network access
- the model loads locally on the device
- user messages produce local responses
- streamed output appears in the UI
- airplane mode still works
- the app does not call any cloud endpoint

## Copy/paste instructions for the implementing AI

Use this as the implementation constraint set:

Build a native Android app in Kotlin using Jetpack Compose and Material 3.  
Use LiteRT-LM Kotlin SDK for all inference.  
Load a local Gemma 3 1B Chat Ready .litertlm model from device storage.  
Stream responses into the Compose UI with Flow.  
Run inference fully offline.  
Do not add cloud calls, avatars, voice, diary, or backend services.  
Initialize the model off the UI thread.  
Close the engine and conversation on teardown.

## First implementation order

1. Create the Compose Android project.
2. Add LiteRT-LM dependency.
3. Copy model locally on first run.
4. Implement `LlmService`.
5. Implement `ChatViewModel`.
6. Implement `ChatScreen`.
7. Test offline.
8. Package for release.

If you want, I can turn this into a second markdown file that is just a **coding prompt for another AI agent**, optimized for code generation.