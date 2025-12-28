package com.hajajprojects.private_assistant_native_only

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.mediapipe.tasks.genai.llminference.AudioModelOptions
import com.google.mediapipe.tasks.genai.llminference.GraphOptions
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession
import com.hajajprojects.private_assistant_native_only.AudioDecoder.decodeToMonoWav
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage


object LlmInferenceService {
    /**
     * Suspended function to run LLM inference.
     * Replace the placeholder implementation below with MediaPipe LLM initialization
     * and invocation following Google AI Edge MediaPipe docs.
     */
    suspend fun generateResponse(
        context: Context,
        modelPath: String?,
        delegateType: String,
        maxTokens: Int,
        temperature: Double,
        topK: Int,
        topP: Double,
        promptText: String
    ): String = withContext(Dispatchers.IO) {
        if (modelPath.isNullOrEmpty()) {
            throw IllegalArgumentException("modelPath is required for native inference")
        }
        try {
            val optionsBuilder = LlmInference.LlmInferenceOptions.builder()
                .setModelPath(modelPath)
                .setMaxTokens(maxTokens)
                .setMaxTopK(topK)

            // Additional options (topP, randomSeed, etc.) may be available on the builder.
            val options = optionsBuilder.build()

            LlmInference.createFromOptions(context, options).use { llmInference ->
                // Synchronous generation
                val result = llmInference.generateResponse(promptText)
                return@withContext result.toString()
            }
        } catch (e: Exception) {
            throw RuntimeException("LLM inference failed: ${e.localizedMessage}", e)
        }
    }


    suspend fun generateMultimodalResponse(
        context: Context,
        modelPath: String?,
        delegateType: String,
        maxTokens: Int,
        temperature: Double,
        topK: Int,
        topP: Double,
        promptText: String,
        imagePaths: List<String>?,
        audioPaths: List<String>?
    ): String = withContext(Dispatchers.IO) {
        if (modelPath.isNullOrEmpty()) {
            throw IllegalArgumentException("modelPath is required for native inference")
        }
        try {
            Log.d(
                "LLM_INFERENCE",
                "generateMultimodal: images=${imagePaths?.size ?: 0}, audio=${audioPaths?.size ?: 0}"
            )

            // Build inference options and session options enabling vision/audio modalities
            val inferenceOptionsBuilder = LlmInference.LlmInferenceOptions.builder()
                .setModelPath(modelPath)
                .setMaxTokens(maxTokens)
                .setMaxTopK(topK)
                .setMaxNumImages(10)


            /// Audio files
            val audioBlobs = mutableListOf<ByteArray>()
            audioPaths?.let {
                audioPaths.forEach { path ->
                    try {
                        val f = java.io.File(path)
                        if (f.exists()) {
                            val wavBytes = decodeToMonoWav(f.absolutePath)
                            Log.d(
                                "LLM_INFERENCE",
                                "Decoded audio to WAV: ${f.name}, bytes=${wavBytes.size}"
                            )
                            audioBlobs.add(wavBytes)
                        } else {
                            Log.w("LLM_INFERENCE", "Audio file not found: ${f.absolutePath}")
                        }
                    } catch (e: Exception) {
                        Log.e("LLM_INFERENCE", "Error loading audio $path", e)
                    }
                }
            }

            /// Images

            val mpImages = mutableListOf<MPImage>()
            imagePaths?.let { paths ->
                paths.forEach { path ->
                    try {
                        val f = java.io.File(path)
                        if (f.exists()) {
                            val image = android.graphics.BitmapFactory.decodeFile(f.absolutePath)
                            val mpImage = BitmapImageBuilder(image).build()
                            mpImages.add(mpImage)
                        } else {
                            Log.w("LLM_INFERENCE", "Audio file not found: ${f.absolutePath}")
                        }
                    } catch (e: Exception) {
                        Log.e("LLM_INFERENCE", "Error loading audio $path", e)
                    }
                }
            }


            val inferenceOptions = inferenceOptionsBuilder.build()

            val sessionOptions = LlmInferenceSession.LlmInferenceSessionOptions.builder()
                .setTopK(topK)
                .setTemperature(temperature.toFloat())
                .setGraphOptions(
                    GraphOptions.builder().setEnableVisionModality(mpImages.isNotEmpty())
                        .setEnableAudioModality(audioBlobs.isNotEmpty()).build()
                )
                .build()

            LlmInference.createFromOptions(context, inferenceOptions).use { llmInference ->
                LlmInferenceSession.createFromOptions(llmInference, sessionOptions).use { session ->
                    if (promptText.isNotEmpty()) session.addQueryChunk(promptText)
                    mpImages.forEach { session.addImage(it) }
                    audioBlobs.forEach { session.addAudio(it) }
                    val result = session.generateResponse()
                    return@withContext result.toString()
                }
            }
        } catch (e: Exception) {
            throw RuntimeException("LLM inference failed: ${e.localizedMessage}", e)
        }
    }
}
