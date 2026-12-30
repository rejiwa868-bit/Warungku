import 'csv_export_stub.dart'
    if (dart.library.html) 'csv_export_web.dart' as platform;

/// Triggers a direct file download on web browsers, or falls back to share sheet on mobile.
Future<bool> exportCsvFile({
  required String filename,
  required String content,
}) =>
    platform.exportCsvFile(filename: filename, content: content);
