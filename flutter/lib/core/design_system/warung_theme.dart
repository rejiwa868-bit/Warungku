import 'package:flutter/material.dart';

import 'warung_tokens.dart';

abstract final class WarungTheme {
  static ThemeData get light {
    const scheme = ColorScheme.light(
      primary: WarungTokens.ink,
      onPrimary: WarungTokens.surface,
      secondary: WarungTokens.accent,
      onSecondary: WarungTokens.surface,
      secondaryContainer: WarungTokens.accentSoft,
      onSecondaryContainer: WarungTokens.accent,
      tertiary: WarungTokens.positive,
      onTertiary: WarungTokens.surface,
      tertiaryContainer: WarungTokens.positiveSoft,
      onTertiaryContainer: WarungTokens.positive,
      surface: WarungTokens.surface,
      onSurface: WarungTokens.ink,
      onSurfaceVariant: WarungTokens.inkSecondary,
      outline: WarungTokens.borderStrong,
      outlineVariant: WarungTokens.border,
      error: WarungTokens.negative,
      onError: WarungTokens.surface,
      errorContainer: WarungTokens.negativeSoft,
      onErrorContainer: WarungTokens.negative,
    );

    const baseTextTheme = TextTheme(
      displaySmall: TextStyle(fontSize: 28, height: 1.15, fontWeight: FontWeight.w800, letterSpacing: -0.7, color: WarungTokens.ink),
      headlineMedium: TextStyle(fontSize: 22, height: 1.2, fontWeight: FontWeight.w700, letterSpacing: -0.4, color: WarungTokens.ink),
      headlineSmall: TextStyle(fontSize: 18, height: 1.25, fontWeight: FontWeight.w700, letterSpacing: -0.25, color: WarungTokens.ink),
      titleLarge: TextStyle(fontSize: 16, height: 1.3, fontWeight: FontWeight.w700, letterSpacing: -0.15, color: WarungTokens.ink),
      titleMedium: TextStyle(fontSize: 14, height: 1.35, fontWeight: FontWeight.w600, color: WarungTokens.ink),
      titleSmall: TextStyle(fontSize: 13, height: 1.35, fontWeight: FontWeight.w600, color: WarungTokens.ink),
      bodyLarge: TextStyle(fontSize: 14, height: 1.4, fontWeight: FontWeight.w400, color: WarungTokens.ink),
      bodyMedium: TextStyle(fontSize: 13, height: 1.4, fontWeight: FontWeight.w400, color: WarungTokens.inkSecondary),
      bodySmall: TextStyle(fontSize: 12, height: 1.35, fontWeight: FontWeight.w400, color: WarungTokens.muted),
      labelLarge: TextStyle(fontSize: 13, height: 1.2, fontWeight: FontWeight.w600, color: WarungTokens.ink),
      labelMedium: TextStyle(fontSize: 12, height: 1.2, fontWeight: FontWeight.w600, color: WarungTokens.inkSecondary),
      labelSmall: TextStyle(fontSize: 11, height: 1.2, fontWeight: FontWeight.w600, color: WarungTokens.muted),
    );

    return ThemeData(
      useMaterial3: true,
      fontFamily: WarungTokens.uiFontFamily,
      colorScheme: scheme,
      textTheme: baseTextTheme,
      scaffoldBackgroundColor: WarungTokens.canvas,
      dividerTheme: const DividerThemeData(
        color: WarungTokens.border,
        thickness: 1,
        space: 1,
      ),
      appBarTheme: const AppBarTheme(
        backgroundColor: WarungTokens.surface,
        foregroundColor: WarungTokens.ink,
        surfaceTintColor: Colors.transparent,
        centerTitle: false,
        elevation: 0,
        scrolledUnderElevation: 0,
        shape: Border(bottom: BorderSide(color: WarungTokens.border)),
      ),
      cardTheme: CardTheme(
        color: WarungTokens.surface,
        surfaceTintColor: Colors.transparent,
        elevation: 0,
        margin: EdgeInsets.zero,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(WarungTokens.radiusCard),
          side: const BorderSide(color: WarungTokens.border),
        ),
      ),
      dialogTheme: DialogTheme(
        backgroundColor: WarungTokens.surface,
        surfaceTintColor: Colors.transparent,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(WarungTokens.radiusLarge),
        ),
      ),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(
          backgroundColor: WarungTokens.ink,
          foregroundColor: WarungTokens.surface,
          minimumSize: const Size(48, 48),
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(WarungTokens.radiusChip)),
          textStyle: const TextStyle(fontFamily: WarungTokens.uiFontFamily, fontWeight: FontWeight.w600, fontSize: 13.5),
        ),
      ),
      outlinedButtonTheme: OutlinedButtonThemeData(
        style: OutlinedButton.styleFrom(
          foregroundColor: WarungTokens.ink,
          backgroundColor: WarungTokens.surface,
          minimumSize: const Size(48, 48),
          side: const BorderSide(color: WarungTokens.borderStrong),
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(WarungTokens.radiusChip)),
          textStyle: const TextStyle(fontFamily: WarungTokens.uiFontFamily, fontWeight: FontWeight.w600, fontSize: 13.5),
        ),
      ),
      textButtonTheme: TextButtonThemeData(
        style: TextButton.styleFrom(
          foregroundColor: WarungTokens.accentDark,
          minimumSize: const Size(48, 48),
          textStyle: const TextStyle(fontFamily: WarungTokens.uiFontFamily, fontWeight: FontWeight.w600, fontSize: 13.5),
        ),
      ),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: WarungTokens.surface,
        contentPadding: const EdgeInsets.symmetric(horizontal: 12, vertical: 11),
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(WarungTokens.radiusChip),
          borderSide: const BorderSide(color: WarungTokens.borderStrong),
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(WarungTokens.radiusChip),
          borderSide: const BorderSide(color: WarungTokens.border),
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(WarungTokens.radiusChip),
          borderSide: const BorderSide(color: WarungTokens.accent, width: 1.5),
        ),
      ),
      tabBarTheme: const TabBarTheme(
        labelColor: WarungTokens.accent,
        unselectedLabelColor: WarungTokens.inkSecondary,
        indicatorColor: WarungTokens.accent,
        indicatorSize: TabBarIndicatorSize.label,
        dividerColor: WarungTokens.border,
        labelStyle: TextStyle(fontFamily: WarungTokens.uiFontFamily, fontSize: 13.5, fontWeight: FontWeight.w700),
        unselectedLabelStyle: TextStyle(fontFamily: WarungTokens.uiFontFamily, fontSize: 13.5, fontWeight: FontWeight.w500),
      ),
      chipTheme: ChipThemeData(
        backgroundColor: WarungTokens.surface,
        selectedColor: WarungTokens.ink,
        labelStyle: const TextStyle(fontFamily: WarungTokens.uiFontFamily, fontSize: 12.5, fontWeight: FontWeight.w600, color: WarungTokens.inkSecondary),
        secondaryLabelStyle: const TextStyle(fontFamily: WarungTokens.uiFontFamily, fontSize: 12.5, fontWeight: FontWeight.w600, color: WarungTokens.surface),
        side: const BorderSide(color: WarungTokens.border),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(WarungTokens.radiusChip)),
      ),
      navigationBarTheme: NavigationBarThemeData(
        backgroundColor: WarungTokens.surface,
        indicatorColor: WarungTokens.accentSoft,
        iconTheme: WidgetStateProperty.resolveWith((states) {
          final selected = states.contains(WidgetState.selected);
          return IconThemeData(
            color: selected ? WarungTokens.accent : WarungTokens.muted,
            size: 22,
          );
        }),
        labelTextStyle: WidgetStateProperty.resolveWith((states) {
          final selected = states.contains(WidgetState.selected);
          return TextStyle(
            fontFamily: WarungTokens.uiFontFamily,
            fontSize: 11,
            fontWeight: selected ? FontWeight.w700 : FontWeight.w500,
            color: selected ? WarungTokens.accent : WarungTokens.muted,
          );
        }),
      ),
      navigationRailTheme: const NavigationRailThemeData(
        backgroundColor: WarungTokens.surface,
        indicatorColor: WarungTokens.accentSoft,
        selectedIconTheme: IconThemeData(color: WarungTokens.accent, size: 22),
        unselectedIconTheme: IconThemeData(color: WarungTokens.muted, size: 22),
        selectedLabelTextStyle: TextStyle(fontFamily: WarungTokens.uiFontFamily, fontSize: 11, fontWeight: FontWeight.w700, color: WarungTokens.accent),
        unselectedLabelTextStyle: TextStyle(fontFamily: WarungTokens.uiFontFamily, fontSize: 11, fontWeight: FontWeight.w500, color: WarungTokens.muted),
      ),
      snackBarTheme: SnackBarThemeData(
        backgroundColor: WarungTokens.ink,
        contentTextStyle: const TextStyle(fontFamily: WarungTokens.uiFontFamily, color: WarungTokens.surface, fontSize: 13),
        behavior: SnackBarBehavior.floating,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(WarungTokens.radiusChip)),
      ),
    );
  }
}
