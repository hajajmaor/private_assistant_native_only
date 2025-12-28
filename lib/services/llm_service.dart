import 'package:flutter/services.dart';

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
      throw PlatformException(code: 'UNKNOWN', message: e.toString());
    }
  }
}
