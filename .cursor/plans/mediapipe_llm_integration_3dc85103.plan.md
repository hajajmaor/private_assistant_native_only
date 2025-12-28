---
name: MediaPipe LLM Integration
overview: Integrate MediaPipe LLM inference into the Flutter app with a UI for configuring inference parameters, file picking for the model, and native Android service for running inference.
todos:
  - id: flutter-deps
    content: Add file_picker and path_provider dependencies to pubspec.yaml
    status: pending
  - id: flutter-service
    content: Create llm_service.dart with MethodChannel for native communication
    status: pending
  - id: flutter-ui
    content: Build UI with file picker, parameter inputs, submit button, and result display
    status: pending
  - id: android-deps
    content: Add MediaPipe LLM and coroutines dependencies to build.gradle.kts
    status: pending
    dependencies:
      - flutter-deps
  - id: android-permissions
    content: Add storage permissions to AndroidManifest.xml
    status: pending
    dependencies:
      - android-deps
  - id: native-service
    content: Create LlmInferenceService.kt with MediaPipe integration and error handling
    status: pending
    dependencies:
      - android-deps
  - id: method-channel
    content: Implement MethodChannel handler in MainActivity.kt
    status: pending
    dependencies:
      - native-service
  - id: testing
    content: Run flutter analyze and build Android artifacts
    status: pending
    dependencies:
      - flutter-ui
      - method-channel
---

# MediaPipe LLM Integration Plan

## Overview

This plan integrates Google AI Edge's MediaPipe LLM Inference API into the Flutter app, allowing users to select a large .task model file (3GB), configure inference parameters, input text, and receive generated responses from the LLM running natively on Android.

## Architecture

```mermaid
flowchart TD
    FlutterUI[Flutter UI Layer]
    MethodChannel[Method Channel Bridge]
    MainActivity[MainActivity.kt]
    LLMService[LlmInferenceService.kt]
    MediaPipe[MediaPipe LLM API]
    
    FlutterUI -->|"invoke: generateText"| MethodChannel
    MethodChannel --> MainActivity
    MainActivity --> LLMService
    LLMService --> MediaPipe
    MediaPipe -->|"Response"| LLMService
    LLMService -->|"Success/Error"| MainActivity
    MainActivity --> MethodChannel
    MethodChannel -->|"Result"| FlutterUI
```



## Implementation Steps

### 1. Flutter Dependencies & UI Layer

**Add dependencies to [`pubspec.yaml`](pubspec.yaml):**

- `file_picker: ^8.1.4` - for selecting the .task model file
- `path_provider: ^2.1.5` - for file path utilities

**Create new UI in [`lib/main.dart`](lib/main.dart):**

- Replace demo counter app with LLM inference form
- File picker button for model selection (displays path, no file loading)
- Parameter input fields: delegate type (CPU/GPU dropdown), max_tokens, temperature, top_k, top_p
- Multi-line text input for user prompt
- Submit button (handles async call, shows loading state)
- Scrollable multi-line text area for displaying LLM response
- Error display widget

**Create service layer [`lib/services/llm_service.dart`](lib/services/llm_service.dart):**

- MethodChannel setup: `com.hajajprojects.private_assistant/llm`
- Method: `generateText` with parameters: modelPath, delegateType, maxTokens, temperature, topK, topP, promptText
- Proper error handling with try-catch, logging entry/success/failure
- Return response string or throw descriptive errors

### 2. Android Native Layer

**Update [`android/app/build.gradle.kts`](android/app/build.gradle.kts):**

- Add MediaPipe LLM Inference dependency (check latest version from Google AI Edge docs)
- Set minSdk to 24 or higher (MediaPipe requirement)
- Add Kotlin coroutines dependencies for async operations

**Update [`android/app/src/main/AndroidManifest.xml`](android/app/src/main/AndroidManifest.xml):**

- Add permissions:
- `READ_EXTERNAL_STORAGE` (for Android <13)
- `READ_MEDIA_IMAGES` (Android 13+, if needed)
- Or use scoped storage with `MANAGE_EXTERNAL_STORAGE` for accessing large model files
- Note: Modern Android uses SAF (Storage Access Framework), which file_picker handles automatically

**Update [`android/app/src/main/kotlin/com/hajajprojects/private_assistant_native_only/MainActivity.kt`](android/app/src/main/kotlin/com/hajajprojects/private_assistant_native_only/MainActivity.kt):**

- Implement MethodChannel handler for "generateText"
- Extract parameters from method call
- Call LlmInferenceService asynchronously
- Wrap everything in try-catch to return errors to Flutter
- Use coroutines to avoid blocking UI thread

**Create [`android/app/src/main/kotlin/com/hajajprojects/private_assistant_native_only/LlmInferenceService.kt`](android/app/src/main/kotlin/com/hajajprojects/private_assistant_native_only/LlmInferenceService.kt):**

- Singleton or instantiable service class
- `suspend fun generateResponse(...)` method
- Initialize MediaPipe LLM Inference with:
- Model file path from user selection
- InferenceOptions: delegate type (CPU/GPU), maxTokens, temperature, topK, topP
- Execute `generateResponse()` from MediaPipe API
- Proper error handling with try-catch blocks
- Clean disposal of LLM instance after use
- Memory management: explicitly close/dispose model after inference
- Log all operations (entry, params, success, failure)

### 3. Error Handling & Memory Management

**Native layer error handling:**

- Catch MediaPipe initialization errors (invalid model, unsupported device)
- Catch inference errors (OOM, invalid parameters, inference timeout)
- Catch file access errors (file not found, permission denied)
- Return structured error messages to Flutter with error codes

**Memory management:**

- Dispose LLM instance after each inference call (don't keep in memory)
- Use try-finally blocks to ensure cleanup
- Handle large model loading (3GB) carefully - let MediaPipe manage memory
- Consider adding explicit GC suggestion after disposal (optional)

**Flutter error handling:**

- Display user-friendly error messages in UI
- Log errors for debugging
- Handle loading states (show spinner during inference)
- Timeout handling for long-running inference

## Key Files to Create/Modify

**New Files:**

- `lib/services/llm_service.dart` - Flutter service for native communication
- `android/app/src/main/kotlin/com/hajajprojects/private_assistant_native_only/LlmInferenceService.kt` - Native LLM inference logic

**Modified Files:**

- [`lib/main.dart`](lib/main.dart) - New UI implementation
- [`pubspec.yaml`](pubspec.yaml) - Add Flutter dependencies
- [`android/app/build.gradle.kts`](android/app/build.gradle.kts) - Add MediaPipe dependencies
- [`android/app/src/main/AndroidManifest.xml`](android/app/src/main/AndroidManifest.xml) - Add permissions
- [`android/app/src/main/kotlin/com/hajajprojects/private_assistant_native_only/MainActivity.kt`](android/app/src/main/kotlin/com/hajajprojects/private_assistant_native_only/MainActivity.kt) - MethodChannel bridge

## Testing Approach

1. Run `flutter analyze` and `flutter pub get`
2. Build Android APK to verify native compilation
3. Test on physical device with actual .task model file