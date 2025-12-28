---
name: "Phase 2: Multimodal Input & Logging"
overview: Add image and audio input support to the LLM inference app, enable file picker for media reuse, and implement comprehensive logging throughout the application using the logger package.
todos:
  - id: add_dependencies
    content: Add image_picker, record, and logger packages using 'flutter pub add' commands
    status: pending
  - id: create_logger_service
    content: Create lib/services/logger_service.dart with Logger initialization and helper methods
    status: pending
    dependencies:
      - add_dependencies
  - id: update_llm_service
    content: Add generateMultimodal() method with support for multiple images/audio (List<String>) and comprehensive logging to LlmService
    status: pending
    dependencies:
      - add_dependencies
      - create_logger_service
  - id: update_ui_main
    content: Add image picker, audio recorder UI components with support for multiple images/audio files and state management to main.dart
    status: pending
    dependencies:
      - add_dependencies
      - create_logger_service
  - id: add_permissions
    content: Add camera, audio, and storage permissions to AndroidManifest.xml
    status: pending
  - id: update_mainactivity
    content: Add generateMultimodal handler with support for multiple images/audio (List<String>) and comprehensive logging to MainActivity.kt
    status: pending
    dependencies:
      - add_permissions
  - id: update_inference_service
    content: Add generateMultimodalResponse() method with support for multiple images/audio (List<String>), image/audio processing, and logging to LlmInferenceService.kt
    status: pending
    dependencies:
      - update_mainactivity
  - id: add_logging_native
    content: Add comprehensive logging throughout native Android code
    status: pending
    dependencies:
      - update_mainactivity
      - update_inference_service
---

# Phase 2: Multimodal Input & Comprehensive Logging

## Overview

Extend the LLM inference app to support multimodal inputs (image + audio + text) and add comprehensive logging throughout the Flutter and Android native layers.

## Architecture

```mermaid
flowchart TD
    FlutterUI[Flutter UI Layer]
    ImagePicker[image_picker Package]
    AudioRecorder[record Package]
    FilePicker[file_picker Package]
    LlmService[LlmService]
    MethodChannel[Method Channel]
    MainActivity[MainActivity.kt]
    LlmInferenceService[LlmInferenceService.kt]
    MediaPipe[MediaPipe LLM API]
    Logger[Logger Package]
    
    FlutterUI -->|"Pick Image"| ImagePicker
    FlutterUI -->|"Record Audio"| AudioRecorder
    FlutterUI -->|"Pick Media File"| FilePicker
    FlutterUI -->|"Generate"| LlmService
    LlmService -->|"invoke: generateMultimodal"| MethodChannel
    MethodChannel --> MainActivity
    MainActivity --> LlmInferenceService
    LlmInferenceService --> MediaPipe
    MediaPipe -->|"Response"| LlmInferenceService
    LlmInferenceService -->|"Success/Error"| MainActivity
    MainActivity --> MethodChannel
    MethodChannel -->|"Result"| LlmService
    LlmService --> FlutterUI
    
    Logger -.->|"Logs"| FlutterUI
    Logger -.->|"Logs"| LlmService
    Logger -.->|"Logs"| MainActivity
    Logger -.->|"Logs"| LlmInferenceService
```



## Implementation Steps

### 1. Flutter Dependencies

**Add packages using Flutter commands for maximum compatibility:**

- Run `flutter pub add image_picker` - for camera and gallery image selection (supports multiple images)
- Run `flutter pub add record` - for audio recording
- Run `flutter pub add logger` - for structured logging
- `path_provider` is already present - for file path utilities

### 2. Flutter UI Layer

**Update [`lib/main.dart`](lib/main.dart):**

- Add state variables:
- `List<String> _imagePaths` - list of paths to selected/recorded images (supports multiple)
- `List<String> _audioPaths` - list of paths to recorded audio files (supports multiple)
- `bool _isRecording` - audio recording state
- `String? _currentRecordingPath` - path to currently recording audio file
- Add UI components:
- Button to pick single image from gallery (`image_picker` with `ImageSource.gallery`)
- Button to pick multiple images from gallery (`image_picker` with `ImageSource.gallery` and `allowMultiple: true`)
- Button to capture image from camera (`image_picker` with `ImageSource.camera`)
- Button to pick image/audio files from file picker (reuse existing `file_picker` with `allowMultiple: true`)
- Button to start/stop audio recording (`record` package)
- Display list of selected image thumbnails with remove buttons (if images selected)
- Display list of selected audio files with remove buttons and duration (if audio files selected)
- Display audio recording status and duration
- Add helper methods:
- `_addImage(String path)` - add image to list
- `_removeImage(int index)` - remove image from list
- `_addAudio(String path)` - add audio to list
- `_removeAudio(int index)` - remove audio from list
- Update `_generate()` method:
- Pass `_imagePaths` and `_audioPaths` (lists) to `LlmService.generateMultimodal()`
- Handle loading states and errors
- Add logging:
- Log entry/exit of all methods
- Log user actions (button presses, file selections, add/remove operations)
- Log success/failure of operations
- Log method parameters and results
- Log number of images/audio files selected

**Create [`lib/services/logger_service.dart`](lib/services/logger_service.dart):**

- Initialize `Logger` instance with custom formatting
- Provide static methods: `logInfo()`, `logError()`, `logWarning()`, `logDebug()`
- Configure logger with appropriate log levels and output formatting

### 3. Flutter Service Layer

**Update [`lib/services/llm_service.dart`](lib/services/llm_service.dart):**

- Add new method `generateMultimodal()`:
- Parameters: `modelPath`, `delegateType`, `maxTokens`, `temperature`, `topK`, `topP`, `promptText`, `List<String>? imagePaths`, `List<String>? audioPaths`
- Support multiple images and multiple audio files (lists can be empty or null)
- Convert image/audio path lists to arrays or pass paths directly to native layer
- Log method entry with all parameters (including counts of images/audio files)
- Log success/failure of method channel invocation
- Handle errors with detailed logging
- Keep existing `generateText()` method for backward compatibility
- Add comprehensive logging to all methods:
- Entry logs with parameters (including list sizes)
- Success logs with results
- Error logs with stack traces

### 4. Android Native Layer - MainActivity

**Update [`android/app/src/main/kotlin/com/hajajprojects/private_assistant_native_only/MainActivity.kt`](android/app/src/main/kotlin/com/hajajprojects/private_assistant_native_only/MainActivity.kt):**

- Add Android logging import: `import android.util.Log`
- Add new method handler `"generateMultimodal"`:
- Extract parameters: `modelPath`, `delegateType`, `maxTokens`, `temperature`, `topK`, `topP`, `promptText`, `imagePaths?` (as List<String>), `audioPaths?` (as List<String>)
- Handle lists of image paths and audio paths (can be empty or null)
- Log method entry with all parameters (including counts of images/audio files)
- Read all image files (if provided) and convert to appropriate format for MediaPipe
- Read all audio files (if provided) and convert to appropriate format for MediaPipe
- Call `LlmInferenceService.generateMultimodalResponse()` with lists
- Log success/failure
- Return response or error to Flutter
- Add logging to existing `"generateText"` handler:
- Log entry with parameters
- Log success/failure
- Add comprehensive logging throughout:
- Use `Log.d()`, `Log.i()`, `Log.e()`, `Log.w()` with consistent tags
- Log all method entries, parameter extraction, service calls, and results

### 5. Android Native Layer - LlmInferenceService

**Update [`android/app/src/main/kotlin/com/hajajprojects/private_assistant_native_only/LlmInferenceService.kt`](android/app/src/main/kotlin/com/hajajprojects/private_assistant_native_only/LlmInferenceService.kt):**

- Add Android logging import: `import android.util.Log`
- Add new method `generateMultimodalResponse()`:
- Parameters: `context`, `modelPath`, `delegateType`, `maxTokens`, `temperature`, `topK`, `topP`, `promptText`, `imagePaths: List<String>?`, `audioPaths: List<String>?`
- Support multiple images and multiple audio files (lists can be empty or null)
- Log method entry with parameters (including counts of images/audio files)
- Process all image files (if provided) - iterate through list and convert each to MediaPipe-compatible format
- Process all audio files (if provided) - iterate through list and convert each to MediaPipe-compatible format
- Build MediaPipe LLM options with multimodal inputs (all images + all audio + text)
- Execute inference with text + multiple images + multiple audio
- Log inference start, progress (if available), and completion
- Log number of images and audio files processed
- Return response string
- Handle errors with detailed logging
- Update existing `generateResponse()` method:
- Add comprehensive logging (entry, parameters, success, failure)
- Add helper methods:
- `loadImageFiles(List<String> paths)` - read all images from paths, convert to MediaPipe format, return list
- `loadAudioFiles(List<String> paths)` - read all audio files from paths, convert to MediaPipe format, return list
- Log all file operations (including which files are being processed)

### 6. Android Permissions

**Update [`android/app/src/main/AndroidManifest.xml`](android/app/src/main/AndroidManifest.xml):**

- Add camera permission: `<uses-permission android:name="android.permission.CAMERA" />`
- Add audio recording permission: `<uses-permission android:name="android.permission.RECORD_AUDIO" />`
- Add storage permissions (if not already present):
- `<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />` (for Android <13)
- `<uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />` (for Android 13+)
- `<uses-permission android:name="android.permission.READ_MEDIA_AUDIO" />` (for Android 13+)

### 7. Flutter Permissions Handling

**Update [`lib/main.dart`](lib/main.dart):**

- Run `flutter pub add permission_handler` (if runtime permission handling needed)
- Request camera permission before opening camera
- Request microphone permission before recording audio
- Request storage permissions before file picking
- Log permission requests and results

### 8. Error Handling & Logging

**Throughout the codebase:**

- Wrap all async operations in try-catch blocks
- Log all exceptions with stack traces
- Provide user-friendly error messages
- Log method entry/exit points
- Log parameter values (sanitize sensitive data if needed)
- Log operation success/failure
- Use consistent log tags: `[LLM_UI]`, `[LLM_SERVICE]`, `[LLM_NATIVE]`, `[LLM_INFERENCE]`

## Notes

- MediaPipe LLM API support for multimodal inputs may need verification - check latest MediaPipe documentation for exact API usage
- Support for multiple images and multiple audio files - all will be passed to the model in a single inference call
- Image and audio files should be validated before passing to native layer (file exists, correct format, size limits)
- Consider memory management for large image/audio files, especially when multiple files are selected
- Audio recording should support pause/resume if `record` package supports it
- File picker should filter by image/audio file types when selecting media files
- UI should clearly show how many images and audio files are selected