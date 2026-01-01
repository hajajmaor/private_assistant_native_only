import 'dart:async';
import 'dart:io';

import 'package:flutter/material.dart';
import 'package:permission_handler/permission_handler.dart';
import 'package:path_provider/path_provider.dart';
import 'package:record/record.dart';

typedef OnRecorded = void Function(String path);

class AudioRecorderWidget extends StatefulWidget {
  final OnRecorded onRecorded;
  final int maxSeconds;

  const AudioRecorderWidget({super.key, required this.onRecorded, this.maxSeconds = 10});

  @override
  State<AudioRecorderWidget> createState() => _AudioRecorderWidgetState();
}

class _AudioRecorderWidgetState extends State<AudioRecorderWidget> with TickerProviderStateMixin {
  final AudioRecorder _recorder = AudioRecorder();
  Timer? _timer;
  int _elapsed = 0;
  bool _recording = false;
  String? _filePath;

  @override
  void dispose() {
    _timer?.cancel();
    _recorder.dispose();
    super.dispose();
  }

  Future<bool> _ensurePermission() async {
    try {
      return await _recorder.hasPermission();
    } catch (_) {
      final status = await Permission.microphone.status;
      if (status.isGranted) return true;
      final res = await Permission.microphone.request();
      return res.isGranted;
    }
  }

  Future<void> _startRecording() async {
    if (!await _ensurePermission()) return;

    final tmp = await getTemporaryDirectory();
    final file = File('${tmp.path}/recording_${DateTime.now().millisecondsSinceEpoch}.wav');
    _filePath = file.path;

    try {
      await _recorder.start(
        const RecordConfig(
          encoder: AudioEncoder.wav,
          sampleRate: 16000,
          numChannels: 1,
        ),
        path: _filePath!,
      );
      setState(() {
        _recording = true;
        _elapsed = 0;
      });

      _timer = Timer.periodic(const Duration(milliseconds: 200), (t) {
        setState(() {
          _elapsed += 200;
        });
        if (_elapsed >= widget.maxSeconds * 1000) {
          _stopRecording();
        }
      });
    } catch (e) {
      // ignore
    }
  }

  Future<void> _stopRecording() async {
    _timer?.cancel();
    if (!_recording) return;
    try {
      final path = await _recorder.stop();
      setState(() {
        _recording = false;
        _elapsed = widget.maxSeconds * 1000;
      });
      if (path != null) {
        widget.onRecorded(path);
      }
    } catch (e) {
      // ignore
    }
  }

  @override
  Widget build(BuildContext context) {
    final progress = (_elapsed / (widget.maxSeconds * 1000)).clamp(0.0, 1.0);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Row(
          children: [
            ElevatedButton.icon(
              onPressed: _recording ? _stopRecording : _startRecording,
              icon: Icon(_recording ? Icons.stop : Icons.mic),
              label: Text(_recording ? 'Stop' : 'Record (${widget.maxSeconds}s)'),
            ),
            const SizedBox(width: 12),
            Text(_recording ? '${(progress * widget.maxSeconds).toStringAsFixed(1)}s' : ''),
          ],
        ),
        const SizedBox(height: 8),
        LinearProgressIndicator(value: progress, minHeight: 6),
        const SizedBox(height: 8),
      ],
    );
  }
}
