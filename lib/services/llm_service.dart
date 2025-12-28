import 'package:flutter/services.dart';

import 'logger_service.dart';

class LlmService {
  static const MethodChannel _channel = MethodChannel('com.hajajprojects.private_assistant/llm');

  static Future<String> generateText({
    required String modelPath,
    String delegateType = 'CPU',
    int maxTokens = 256,
    double temperature = 1.0,
    int topK = 0,
    double topP = 1.0,
    required String promptText,
  }) async {
    try {
      final Map<String, dynamic> args = {
        'modelPath': modelPath,
        'delegateType': delegateType,
        'maxTokens': maxTokens,
        'temperature': temperature,
        'topK': topK,
        'topP': topP,
        'promptText': promptText,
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
      final Map<String, dynamic> args = {
        'modelPath': modelPath,
        'delegateType': delegateType,
        'maxTokens': maxTokens,
        'temperature': temperature,
        'topK': topK,
        'topP': topP,
        'promptText': promptText,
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
