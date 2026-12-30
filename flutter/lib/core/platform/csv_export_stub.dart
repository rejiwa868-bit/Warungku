import 'package:share_plus/share_plus.dart';

Future<bool> exportCsvFile({
  required String filename,
  required String content,
}) async {
  await Share.share(content, subject: filename);
  return false;
}
