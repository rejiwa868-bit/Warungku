import 'package:flutter/material.dart';

abstract final class WarungTokens {
  // Crisp Square & Moka utilitarian palette (aligned with docs/DESIGN_SYSTEM.md)
  static const canvas = Color(0xFFF5F6F7);
  static const surface = Color(0xFFFFFFFF);
  static const subtleBg = Color(0xFFF1F2F4);
  static const border = Color(0xFFE6E8EB);
  static const borderStrong = Color(0xFFCFD4DA);

  static const ink = Color(0xFF111315);
  static const inkSecondary = Color(0xFF5E6670);
  static const muted = Color(0xFF868E96);

  static const accent = Color(0xFFC65B34);
  static const accentSoft = Color(0xFFFCF1EC);

  static const positive = Color(0xFF0F7B43);
  static const positiveSoft = Color(0xFFECFDF3);
  static const warning = Color(0xFFB45309);
  static const warningSoft = Color(0xFFFFFBEB);
  static const negative = Color(0xFFC92A2A);
  static const negativeSoft = Color(0xFFFEF2F2);

  // Backward-compatible aliases for existing imports
  static const outline = border;
  static const accentContainer = accentSoft;
  static const success = positive;
  static const danger = negative;

  static const space1 = 4.0;
  static const space2 = 8.0;
  static const space3 = 12.0;
  static const space4 = 16.0;
  static const space5 = 20.0;
  static const space6 = 24.0;

  static const radiusSmall = 8.0;
  static const radiusMedium = 10.0;
  static const radiusLarge = 12.0;

  static const contentMaxWidth = 1200.0;
  static const wideNavBreakpoint = 760.0;
  static const posSplitBreakpoint = 1024.0;

  static const uiFontFamily = 'PlusJakartaSans';
  static const monoFontFamily = 'JetBrainsMono';

  static TextStyle heroMoneyStyle({Color color = ink}) => TextStyle(
        fontFamily: monoFontFamily,
        fontSize: 34,
        height: 1.12,
        fontWeight: FontWeight.w700,
        letterSpacing: -1.0,
        color: color,
        fontFeatures: const [FontFeature.tabularFigures()],
      );

  static TextStyle moneyLargeStyle({Color color = ink}) => TextStyle(
        fontFamily: monoFontFamily,
        fontSize: 20,
        height: 1.2,
        fontWeight: FontWeight.w700,
        letterSpacing: -0.4,
        color: color,
        fontFeatures: const [FontFeature.tabularFigures()],
      );

  static TextStyle moneyMediumStyle({Color color = ink}) => TextStyle(
        fontFamily: monoFontFamily,
        fontSize: 15,
        height: 1.25,
        fontWeight: FontWeight.w600,
        color: color,
        fontFeatures: const [FontFeature.tabularFigures()],
      );

  static TextStyle moneySmallStyle({Color color = ink, FontWeight weight = FontWeight.w500}) => TextStyle(
        fontFamily: monoFontFamily,
        fontSize: 13,
        height: 1.3,
        fontWeight: weight,
        color: color,
        fontFeatures: const [FontFeature.tabularFigures()],
      );
}
