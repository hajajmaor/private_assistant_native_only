package com.hajajprojects.private_assistant_native_only

import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FlutterActivity() {
	private val CHANNEL = "com.hajajprojects.private_assistant/llm"

	override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
		super.configureFlutterEngine(flutterEngine)

		MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL).setMethodCallHandler { call, result ->
			when (call.method) {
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

							val response = LlmInferenceService.generateResponse(
								applicationContext,
								modelPath,
								delegateType,
								maxTokens,
								temperature,
								topK,
								topP,
								promptText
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
				else -> result.notImplemented()
			}
		}
	}
}
