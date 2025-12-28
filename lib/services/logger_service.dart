import 'package:logger/logger.dart';

class LoggerService {
  static final Logger _logger = Logger(printer: PrettyPrinter(methodCount: 0));

  static void i(String msg, [dynamic error, StackTrace? stackTrace]) =>
      _logger.i(msg, error, stackTrace);
  static void d(String msg, [dynamic error, StackTrace? stackTrace]) =>
      _logger.d(msg, error, stackTrace);
  static void w(String msg, [dynamic error, StackTrace? stackTrace]) =>
      _logger.w(msg, error, stackTrace);
  static void e(String msg, [dynamic error, StackTrace? stackTrace]) =>
      _logger.e(msg, error, stackTrace);
}
