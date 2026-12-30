import 'package:flutter/material.dart';

import 'warung_tokens.dart';

abstract final class WarungTheme {
  static ThemeData get light {
    final scheme = ColorScheme.fromSeed(
      seedColor: WarungTokens.accent,
      brightness: Brightness.light,
      surface: WarungTokens.surface,
      error: WarungTokens.danger,
    );

    return ThemeData(
      useMaterial3: true,
      colorScheme: scheme,
      scaffoldBackgroundColor: WarungTokens.canvas,
      appBarTheme: const AppBarTheme(
        backgroundColor: WarungTokens.canvas,
        foregroundColor: WarungTokens.ink,
        surfaceTintColor: Colors.transparent,
        centerTitle: false,
        elevation: 0,
      ),
      cardTheme: CardTheme(
        color: WarungTokens.surface,
        elevation: 0,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(WarungTokens.radiusLarge),
          side: const BorderSide(color: WarungTokens.outline),
        ),
      ),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: WarungTokens.surface,
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(WarungTokens.radiusMedium),
          borderSide: const BorderSide(color: WarungTokens.outline),
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(WarungTokens.radiusMedium),
          borderSide: const BorderSide(color: WarungTokens.outline),
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(WarungTokens.radiusMedium),
          borderSide: const BorderSide(color: WarungTokens.accent, width: 1.5),
        ),
      ),
      navigationBarTheme: NavigationBarThemeData(
        backgroundColor: WarungTokens.surface,
        indicatorColor: WarungTokens.accentContainer,
        labelTextStyle: WidgetStateProperty.resolveWith((states) {
          final selected = states.contains(WidgetState.selected);
          return TextStyle(
            fontSize: 12,
            fontWeight: selected ? FontWeight.w700 : FontWeight.w500,
          );
        }),
      ),
    );
  }
}
