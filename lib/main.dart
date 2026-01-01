import 'package:file_picker/file_picker.dart';
import 'package:flutter/material.dart';
import 'package:image_picker/image_picker.dart';

import 'services/llm_service.dart';
import 'services/logger_service.dart';
import 'widgets/audio_recorder_widget.dart';

void main() {
  runApp(const MyApp());
}

class MyApp extends StatelessWidget {
  const MyApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'LLM Inference',
      theme: ThemeData(useMaterial3: true),
      home: const LlmPage(),
    );
  }
}

class LlmPage extends StatefulWidget {
  const LlmPage({super.key});

  @override
  State<LlmPage> createState() => _LlmPageState();
}

class _LlmPageState extends State<LlmPage> {
  String? _modelPath;
  String _delegate = 'GPU';
  final _maxTokensCtl = TextEditingController(text: '4096');
  final _temperatureCtl = TextEditingController(text: '1.0');
  final _topKCtl = TextEditingController(text: '0');
  final _topPCtl = TextEditingController(text: '1.0');
  final _promptCtl = TextEditingController();
  final _systemCtl = TextEditingController(text: 'You are a helpful assistant.');
  String _result = '';
  bool _loading = false;
  List<String> _imagePaths = [];
  List<String> _audioPaths = [];

  Future<void> _pickModel() async {
    final res = await FilePicker.platform.pickFiles(type: FileType.any, allowMultiple: false);
    if (res != null && res.files.isNotEmpty) {
      setState(() => _modelPath = res.files.first.path);
    }
  }

  Future<void> _pickImages() async {
    try {
      // final res = await FilePicker.platform.pickFiles(type: FileType.image, allowMultiple: true);
      // if (res != null && res.files.isNotEmpty) {
      //   final paths = res.files.map((f) => f.path).whereType<String>().toList();
      //   setState(() => _imagePaths = paths);
      //   LoggerService.i('Picked ${paths.length} images');
      // }
      final res = await ImagePicker().pickMultiImage(imageQuality: 80, requestFullMetadata: false);
      if (res.isNotEmpty) {
        final paths = res.map((e) => e.path).toList();
        setState(() => _imagePaths = paths);
        LoggerService.i('Picked ${paths.length} images');
        return;
      }
      LoggerService.i('Picked 1 image from camera');
    } catch (e, st) {
      LoggerService.e('Error picking images', e, st);
    }
  }

  Future<void> _pickAudioFiles() async {
    try {
      final res = await FilePicker.platform.pickFiles(type: FileType.audio, allowMultiple: true);
      if (res != null && res.files.isNotEmpty) {
        final paths = res.files.map((f) => f.path).whereType<String>().toList();
        setState(() => _audioPaths = paths);
        LoggerService.i('Picked ${paths.length} audio files');
      }
    } catch (e, st) {
      LoggerService.e('Error picking audio files', e, st);
    }
  }

  Future<void> _generate() async {
    if (_modelPath == null) {
      setState(() => _result = 'Please pick a model file first');
      return;
    }
    setState(() {
      _loading = true;
      _result = '';
    });

    try {
      final maxTokens = int.tryParse(_maxTokensCtl.text) ?? 256;
      final temperature = double.tryParse(_temperatureCtl.text) ?? 1.0;
      final topK = int.tryParse(_topKCtl.text) ?? 0;
      final topP = double.tryParse(_topPCtl.text) ?? 1.0;

      final response = await LlmService.generateMultimodal(
        modelPath: _modelPath!,
        delegateType: _delegate,
        maxTokens: maxTokens,
        temperature: temperature,
        topK: topK,
        topP: topP,
        promptText: _promptCtl.text,
        systemMessage: _systemCtl.text,
        imagePaths: _imagePaths,
        audioPaths: _audioPaths,
      );

      setState(() => _result = response);
    } catch (e) {
      setState(() => _result = 'Error: ${e.toString()}');
    } finally {
      setState(() => _loading = false);
    }
  }

  @override
  void dispose() {
    _maxTokensCtl.dispose();
    _temperatureCtl.dispose();
    _topKCtl.dispose();
    _topPCtl.dispose();
    _promptCtl.dispose();
    LlmService.disposeModel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('MediaPipe LLM Inference')),
      body: Padding(
        padding: const EdgeInsets.all(12.0),
        child: SingleChildScrollView(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              ElevatedButton.icon(
                onPressed: _pickModel,
                icon: const Icon(Icons.folder_open),
                label: const Text('Pick model file (.task)'),
              ),
              const SizedBox(height: 8),
              Row(
                children: [
                  ElevatedButton.icon(
                    onPressed: _pickImages,
                    icon: const Icon(Icons.image),
                    label: const Text('Pick images'),
                  ),
                  const SizedBox(width: 8),
                  Text('${_imagePaths.length} selected'),
                ],
              ),
              const SizedBox(height: 8),
              Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      ElevatedButton.icon(
                        onPressed: _pickAudioFiles,
                        icon: const Icon(Icons.audiotrack),
                        label: const Text('Pick audio'),
                      ),
                      const SizedBox(width: 8),
                      Text('${_audioPaths.length} selected'),
                    ],
                  ),
                  const SizedBox(height: 8),
                  AudioRecorderWidget(
                    maxSeconds: 10,
                    onRecorded: (path) {
                      setState(() => _audioPaths.add(path));
                      LoggerService.i('Recorded audio saved to $path');
                    },
                  ),
                ],
              ),
              const Divider(),
              Text(_modelPath ?? 'No model selected'),
              const Divider(),

              Row(
                children: [
                  const Text('Delegate:'),
                  const SizedBox(width: 12),
                  DropdownButton<String>(
                    value: _delegate,
                    items: const [
                      DropdownMenuItem(value: 'CPU', child: Text('CPU')),
                      DropdownMenuItem(value: 'GPU', child: Text('GPU')),
                    ],
                    onChanged: (v) => setState(() => _delegate = v ?? 'CPU'),
                  ),
                ],
              ),

              const SizedBox(height: 8),
              Row(
                children: [
                  Flexible(
                    child: TextField(
                      controller: _maxTokensCtl,
                      keyboardType: TextInputType.number,
                      decoration: const InputDecoration(labelText: 'max_tokens'),
                    ),
                  ),
                  const SizedBox(width: 8),
                  Flexible(
                    child: TextField(
                      controller: _temperatureCtl,
                      keyboardType: TextInputType.numberWithOptions(decimal: true),
                      decoration: const InputDecoration(labelText: 'temperature'),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 8),
              Row(
                children: [
                  Flexible(
                    child: TextField(
                      controller: _topKCtl,
                      keyboardType: TextInputType.number,
                      decoration: const InputDecoration(labelText: 'top_k'),
                    ),
                  ),
                  const SizedBox(width: 8),
                  Flexible(
                    child: TextField(
                      controller: _topPCtl,
                      keyboardType: TextInputType.numberWithOptions(decimal: true),
                      decoration: const InputDecoration(labelText: 'top_p'),
                    ),
                  ),
                ],
              ),

              const SizedBox(height: 12),
              TextField(
                controller: _promptCtl,
                maxLines: 6,
                decoration: const InputDecoration(
                  labelText: 'Prompt',
                  border: OutlineInputBorder(),
                ),
              ),
              const SizedBox(height: 8),
              TextField(
                controller: _systemCtl,
                maxLines: 3,
                decoration: const InputDecoration(
                  labelText: 'System prompt (prefill)',
                  border: OutlineInputBorder(),
                ),
              ),
              const SizedBox(height: 12),
              SizedBox(
                width: double.infinity,
                child: ElevatedButton(
                  onPressed: _loading ? null : _generate,
                  child: _loading
                      ? const SizedBox(
                          height: 16,
                          width: 16,
                          child: CircularProgressIndicator(strokeWidth: 2),
                        )
                      : const Text('Generate'),
                ),
              ),

              const SizedBox(height: 12),
              const Text('Result:'),
              const SizedBox(height: 8),
              Container(
                padding: const EdgeInsets.all(12),
                width: double.infinity,
                decoration: BoxDecoration(
                  border: Border.all(color: Colors.grey.shade300),
                  borderRadius: BorderRadius.circular(8),
                ),
                child: SelectableText(_result.isEmpty ? '<no result yet>' : _result),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
