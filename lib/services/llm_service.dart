import 'package:flutter/services.dart';

import 'logger_service.dart';

class LlmService {
  static const MethodChannel _channel = MethodChannel('com.hajajprojects.private_assistant/llm');
  static bool _initialized = false;

  /// Initialize the native model once. Safe to call multiple times.
  static Future<void> initModel({
    required String modelPath,
    String delegateType = 'CPU',
  }) async {
    if (_initialized) {
      LoggerService.d('LlmService.initModel already initialized', {'modelPath': modelPath});
      return;
    }

    LoggerService.d('LlmService.initModel calling native init', {'modelPath': modelPath, 'delegateType': delegateType});
    try {
      final Map<String, dynamic> args = {
        'modelPath': modelPath,
        'delegateType': delegateType,
      };
      await _channel.invokeMethod('initModel', args);
      _initialized = true;
      LoggerService.i('LlmService.initModel success', {'modelPath': modelPath});
    } catch (e, st) {
      LoggerService.e('LlmService.initModel failed', e, st);
      rethrow;
    }
  }

  /// Dispose the native model and free memory.
  static Future<void> disposeModel() async {
    if (!_initialized) {
      LoggerService.d('LlmService.disposeModel called but not initialized');
      return;
    }

    LoggerService.d('LlmService.disposeModel calling native dispose');
    try {
      await _channel.invokeMethod('disposeModel');
      _initialized = false;
      LoggerService.i('LlmService.disposeModel success');
    } catch (e, st) {
      LoggerService.e('LlmService.disposeModel failed', e, st);
      rethrow;
    }
  }

  static Future<String> generateText({
    required String modelPath,
    String delegateType = 'CPU',
    int maxTokens = 256,
    double temperature = 1.0,
    int topK = 0,
    double topP = 1.0,
    required String promptText,
    String systemMessage = '',
  }) async {
    // Ensure native model is initialized on first message
    if (!_initialized) {
      await initModel(modelPath: modelPath, delegateType: delegateType);
    }
    try {
      final Map<String, dynamic> args = {
        'modelPath': modelPath,
        'delegateType': delegateType,
        'maxTokens': maxTokens,
        'temperature': temperature,
        'topK': topK,
        'topP': topP,
        'promptText': promptText,
        'systemMessage': systemMessage,
      };
      final String? result = await _channel.invokeMethod<String>('generateText', args);
      if (result == null) {
        throw PlatformException(code: 'NULL_RESPONSE', message: 'Native layer returned null');
      }
      return result;
    } on PlatformException {
      rethrow;
    } catch (e) {
      LoggerService.e('generateText unknown error', e, StackTrace.current);
      throw PlatformException(code: 'UNKNOWN', message: e.toString());
    }
  }

  static Future<String> generateMultimodal({
    required String modelPath,
    String delegateType = 'CPU',
    int maxTokens = 256,
    double temperature = 1.0,
    int topK = 0,
    double topP = 1.0,
    required String promptText,
    String systemMessage = '',
    List<String>? imagePaths,
    List<String>? audioPaths,
  }) async {
    LoggerService.d('generateMultimodal entry', {
      'modelPath': modelPath,
      'delegateType': delegateType,
      'maxTokens': maxTokens,
      'temperature': temperature,
      'topK': topK,
      'topP': topP,
      'promptTextLength': promptText.length,
      'imageCount': imagePaths?.length ?? 0,
      'audioCount': audioPaths?.length ?? 0,
    });

    try {
      // Ensure native model is initialized on first message
      if (!_initialized) {
        await initModel(modelPath: modelPath, delegateType: delegateType);
      }
      final Map<String, dynamic> args = {
        'modelPath': modelPath,
        'delegateType': delegateType,
        'maxTokens': maxTokens,
        'temperature': temperature,
        'topK': topK,
        'topP': topP,
        'promptText': promptText,
        'systemMessage': systemMessage,
        'imagePaths': imagePaths ?? <String>[],
        'audioPaths': audioPaths ?? <String>[],
      };

      final String? result = await _channel.invokeMethod<String>('generateMultimodal', args);
      if (result == null) {
        LoggerService.w('generateMultimodal native returned null');
        throw PlatformException(code: 'NULL_RESPONSE', message: 'Native layer returned null');
      }

      LoggerService.i('generateMultimodal success, result length: ${result.length}');
      return result;
    } on PlatformException catch (e, st) {
      LoggerService.e('generateMultimodal platform exception', e, st);
      rethrow;
    } catch (e, st) {
      LoggerService.e('generateMultimodal unknown error', e, st);
      throw PlatformException(code: 'UNKNOWN', message: e.toString());
    }
  }
}
