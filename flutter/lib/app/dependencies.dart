import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:supabase_flutter/supabase_flutter.dart';

import '../data/supabase/warung_repository.dart';

final sharedPreferencesProvider = Provider<SharedPreferences>(
  (_) => throw StateError('SharedPreferences belum tersedia.'),
);

final supabaseClientProvider = Provider<SupabaseClient?>((_) => null);

final warungRepositoryProvider = Provider<WarungRepository?>((ref) {
  final client = ref.watch(supabaseClientProvider);
  return client == null ? null : WarungRepository(client);
});
