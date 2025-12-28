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
// no-op: coroutine Mutex removed per user's preference
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage


object LlmInferenceService {
    private var llmInferenceInstance: LlmInference? = null
    private val instanceLock = Any()
    // No session mutex — MethodChannel is expected to serialize requests

    suspend fun initModel(context: Context, modelPath: String?, delegateType: String) = withContext(Dispatchers.IO) {
        if (modelPath.isNullOrEmpty()) {
            throw IllegalArgumentException("modelPath is required for native init")
        }

        synchronized(instanceLock) {
            if (llmInferenceInstance != null) {
                Log.d("LLM_INFERENCE", "initModel: already initialized")
                return@withContext
            }

            try {
                Log.d("LLM_INFERENCE", "initModel: creating LlmInference instance modelPath=$modelPath delegate=$delegateType")
                val optionsBuilder = LlmInference.LlmInferenceOptions.builder()
                    .setModelPath(modelPath)
                    // reserve capacity for vision modality up to 10 images by default
                    .setMaxNumImages(10)
                val options = optionsBuilder.build()
                // create and keep instance
                llmInferenceInstance = LlmInference.createFromOptions(context, options)
                Log.d("LLM_INFERENCE", "initModel: instance created")
            } catch (e: Exception) {
                Log.e("LLM_INFERENCE", "initModel error", e)
                throw e
            }
        }
    }

    fun disposeModel() {
        synchronized(instanceLock) {
            try {
                if (llmInferenceInstance != null) {
                    Log.d("LLM_INFERENCE", "disposeModel: closing instance and freeing resources")
                    try {
                        llmInferenceInstance?.close()
                    } catch (e: Exception) {
                        Log.e("LLM_INFERENCE", "Error closing llmInferenceInstance", e)
                    }
                    llmInferenceInstance = null
                } else {
                    Log.d("LLM_INFERENCE", "disposeModel: no instance to dispose")
                }
            } catch (e: Exception) {
                Log.e("LLM_INFERENCE", "disposeModel error", e)
            }
        }
    }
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
        promptText: String,
        systemMessage: String
    ): String = withContext(Dispatchers.IO) {
        if (modelPath.isNullOrEmpty()) {
            throw IllegalArgumentException("modelPath is required for native inference")
        }
        try {
            // If we have a persistent instance use it, otherwise create temporarily
            val instance = synchronized(instanceLock) { llmInferenceInstance }
            if (instance != null) {
                Log.d("LLM_INFERENCE", "generateResponse: using persistent instance")
                val input = if (systemMessage.isNotEmpty()) "${systemMessage}\n${promptText}" else promptText
                val result = instance.generateResponse(input)
                return@withContext result.toString()
            } else {
                val optionsBuilder = LlmInference.LlmInferenceOptions.builder()
                    .setModelPath(modelPath)
                    .setMaxTokens(maxTokens)
                    .setMaxTopK(topK)

                val options = optionsBuilder.build()

                LlmInference.createFromOptions(context, options).use { llmInference ->
                    val input = if (systemMessage.isNotEmpty()) "${systemMessage}\n${promptText}" else promptText
                    val result = llmInference.generateResponse(input)
                    return@withContext result.toString()
                }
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
        systemMessage: String,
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

            val instance = synchronized(instanceLock) { llmInferenceInstance }
            if (instance != null) {
                Log.d("LLM_INFERENCE", "generateMultimodal: using persistent instance")
                try {
                    LlmInferenceSession.createFromOptions(instance, sessionOptions).use { session ->
                        if (systemMessage.isNotEmpty()) session.addQueryChunk(systemMessage)
                        if (promptText.isNotEmpty()) session.addQueryChunk(promptText)
                        mpImages.forEach { session.addImage(it) }
                        audioBlobs.forEach { session.addAudio(it) }
                        val result = session.generateResponse()
                        return@withContext result.toString()
                    }
                } catch (e: Exception) {
                    val msg = e.localizedMessage ?: ""
                    if (msg.contains("max_num_images") || msg.contains("maximum number of images") || msg.contains("Image added exceeds")) {
                        Log.w("LLM_INFERENCE", "Persistent instance lacks image capacity, recreating with image support", e)
                        // attempt to recreate instance with image support and retry once
                        synchronized(instanceLock) {
                            try {
                                try {
                                    llmInferenceInstance?.close()
                                } catch (_: Exception) {}
                                val optionsBuilderNew = LlmInference.LlmInferenceOptions.builder()
                                    .setModelPath(modelPath)
                                    .setMaxNumImages(10)
                                llmInferenceInstance = LlmInference.createFromOptions(context, optionsBuilderNew.build())
                                Log.d("LLM_INFERENCE", "Recreated persistent instance with maxNumImages=10")
                            } catch (re: Exception) {
                                Log.e("LLM_INFERENCE", "Failed to recreate instance with image support", re)
                                throw RuntimeException("LLM inference failed: ${re.localizedMessage}", re)
                            }
                        }

                        // retry with the new instance
                        val newInstance = synchronized(instanceLock) { llmInferenceInstance }
                        if (newInstance != null) {
                            LlmInferenceSession.createFromOptions(newInstance, sessionOptions).use { session ->
                                if (promptText.isNotEmpty()) session.addQueryChunk(promptText)
                                mpImages.forEach { session.addImage(it) }
                                audioBlobs.forEach { session.addAudio(it) }
                                val result = session.generateResponse()
                                return@withContext result.toString()
                            }
                        }
                    }

                    throw e
                }
            } else {
                LlmInference.createFromOptions(context, inferenceOptions).use { llmInference ->
                    LlmInferenceSession.createFromOptions(llmInference, sessionOptions).use { session ->
                        if (systemMessage.isNotEmpty()) session.addQueryChunk(systemMessage)
                        if (promptText.isNotEmpty()) session.addQueryChunk(promptText)
                        mpImages.forEach { session.addImage(it) }
                        audioBlobs.forEach { session.addAudio(it) }
                        val result = session.generateResponse()
                        return@withContext result.toString()
                    }
                }
            }
        } catch (e: Exception) {
            throw RuntimeException("LLM inference failed: ${e.localizedMessage}", e)
        }
    }
}
