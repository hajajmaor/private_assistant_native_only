package com.hajajprojects.private_assistant_native_only

import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.util.Log

class MainActivity : FlutterActivity() {
	private val CHANNEL = "com.hajajprojects.private_assistant/llm"

	override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
		super.configureFlutterEngine(flutterEngine)

		MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL).setMethodCallHandler { call, result ->
			when (call.method) {
				"initModel" -> {
					val args = call.arguments as? Map<String, Any?>
					if (args == null) {
						result.error("INVALID_ARGS", "Arguments missing", null)
						return@setMethodCallHandler
					}

					CoroutineScope(Dispatchers.IO).launch {
						try {
							val modelPath = args["modelPath"] as? String
							val delegateType = args["delegateType"] as? String ?: "CPU"
							Log.d("LLM_NATIVE", "initModel called: modelPath=${modelPath}")
							LlmInferenceService.initModel(applicationContext, modelPath, delegateType)
							withContext(Dispatchers.Main) { result.success("OK") }
						} catch (e: Exception) {
							withContext(Dispatchers.Main) { result.error("INIT_ERROR", e.localizedMessage ?: "Unknown init error", null) }
						}
					}
				}
				"disposeModel" -> {
					CoroutineScope(Dispatchers.IO).launch {
						try {
							Log.d("LLM_NATIVE", "disposeModel called from Flutter/native bridge")
							LlmInferenceService.disposeModel()
							withContext(Dispatchers.Main) { result.success("OK") }
						} catch (e: Exception) {
							withContext(Dispatchers.Main) { result.error("DISPOSE_ERROR", e.localizedMessage ?: "Unknown dispose error", null) }
						}
					}
				}
				"generateText" -> {
					val args = call.arguments as? Map<String, Any?>
					if (args == null) {
						result.error("INVALID_ARGS", "Arguments missing", null)
						return@setMethodCallHandler
					}

					CoroutineScope(Dispatchers.IO).launch {
						try {
							val modelPath = args["modelPath"] as? String
							val delegateType = args["delegateType"] as? String ?: "CPU"
							val maxTokens = when (val v = args["maxTokens"]) {
								is Int -> v
								is Double -> v.toInt()
								else -> 256
							}
							val temperature = when (val v = args["temperature"]) {
								is Double -> v
								is Int -> v.toDouble()
								else -> 1.0
							}
							val topK = when (val v = args["topK"]) {
								is Int -> v
								is Double -> v.toInt()
								else -> 0
							}
							val topP = when (val v = args["topP"]) {
								is Double -> v
								is Int -> v.toDouble()
								else -> 1.0
							}
							val promptText = args["promptText"] as? String ?: ""
	                            val systemMessage = args["systemMessage"] as? String ?: ""

							val response = LlmInferenceService.generateResponse(
								applicationContext,
								modelPath,
								delegateType,
								maxTokens,
								temperature,
								topK,
								topP,
								promptText,
								systemMessage
							)

							withContext(Dispatchers.Main) {
								result.success(response)
							}
						} catch (e: Exception) {
							withContext(Dispatchers.Main) {
								result.error("INFERENCE_ERROR", e.localizedMessage ?: "Unknown error", null)
							}
						}
					}
				}
				"generateMultimodal" -> {
					val args = call.arguments as? Map<String, Any?>
					if (args == null) {
						result.error("INVALID_ARGS", "Arguments missing", null)
						return@setMethodCallHandler
					}

					CoroutineScope(Dispatchers.IO).launch {
						try {
							val modelPath = args["modelPath"] as? String
							val delegateType = args["delegateType"] as? String ?: "CPU"
							val maxTokens = when (val v = args["maxTokens"]) {
								is Int -> v
								is Double -> v.toInt()
								else -> 256
							}
							val temperature = when (val v = args["temperature"]) {
								is Double -> v
								is Int -> v.toDouble()
								else -> 1.0
							}
							val topK = when (val v = args["topK"]) {
								is Int -> v
								is Double -> v.toInt()
								else -> 0
							}
							val topP = when (val v = args["topP"]) {
								is Double -> v
								is Int -> v.toDouble()
								else -> 1.0
							}
							val promptText = args["promptText"] as? String ?: ""
	                            val systemMessage = args["systemMessage"] as? String ?: ""
							val imagePaths = (args["imagePaths"] as? List<*>)?.mapNotNull { it as? String }
							val audioPaths = (args["audioPaths"] as? List<*>)?.mapNotNull { it as? String }

							Log.d("LLM_NATIVE", "generateMultimodal called: modelPath=")
							Log.d("LLM_NATIVE", "imageCount=${imagePaths?.size ?: 0}, audioCount=${audioPaths?.size ?: 0}")

							val response = LlmInferenceService.generateMultimodalResponse(
								applicationContext,
								modelPath,
								delegateType,
								maxTokens,
								temperature,
								topK,
								topP,
								promptText,
								systemMessage,
								imagePaths,
								audioPaths
							)

							withContext(Dispatchers.Main) {
								result.success(response)
							}
						} catch (e: Exception) {
							withContext(Dispatchers.Main) {
								Log.e("LLM_NATIVE", "generateMultimodal error", e)
								result.error("INFERENCE_ERROR", e.localizedMessage ?: "Unknown error", null)
							}
						}
					}
				}
				else -> result.notImplemented()
			}
		}
	}

	override fun onDestroy() {
		super.onDestroy()
		Log.d("LLM_NATIVE", "MainActivity.onDestroy: disposing native model")
		LlmInferenceService.disposeModel()
	}
}
