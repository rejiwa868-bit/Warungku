import 'package:flutter/material.dart';

abstract final class WarungTokens {
  // Warm Culinary POS palette: warm cream, crisp ivory cards, espresso ink, terracotta & sage green
  static const canvas = Color(0xFFF7F3EC);
  static const surface = Color(0xFFFFFDF9);
  static const subtleBg = Color(0xFFEFE9DF);
  static const border = Color(0xFFE6DDD0);
  static const borderStrong = Color(0xFFD4C7B4);

  static const ink = Color(0xFF231B16);
  static const inkSecondary = Color(0xFF534840);
  static const muted = Color(0xFF685C52);

  static const accent = Color(0xFFC65B34);
  static const accentDark = Color(0xFF963D1C);
  static const accentSoft = Color(0xFFFCEEE8);
  static const accentBorder = Color(0xFFEDCBBC);

  static const positive = Color(0xFF336149);
  static const positiveDark = Color(0xFF234734);
  static const positiveSoft = Color(0xFFE9F3ED);
  static const positiveBorder = Color(0xFFC5DCCD);
  static const warning = Color(0xFF9E5A0B);
  static const warningDark = Color(0xFF784305);
  static const warningSoft = Color(0xFFFEF3E2);
  static const negative = Color(0xFFBA342B);
  static const negativeSoft = Color(0xFFFCECEB);
  static const info = Color(0xFF285780);
  static const infoSoft = Color(0xFFEDF4FA);

  // Backward-compatible aliases for existing imports
  static const outline = border;
  static const accentContainer = accentSoft;
  static const success = positive;
  static const danger = negative;
  static const sage = positive;
  static const sageSoft = positiveSoft;

  static const space1 = 4.0;
  static const space2 = 8.0;
  static const space3 = 12.0;
  static const space4 = 16.0;
  static const space5 = 20.0;
  static const space6 = 24.0;

  static const radiusSmall = 8.0;
  static const radiusChip = 10.0;
  static const radiusMedium = 12.0;
  static const radiusCard = 14.0;
  static const radiusLarge = 16.0;

  static const cardShadow = BoxShadow(
    color: Color(0x0D231B16),
    blurRadius: 10,
    offset: Offset(0, 2),
  );

  static const contentMaxWidth = 1200.0;
  static const wideNavBreakpoint = 760.0;
  static const posSplitBreakpoint = 1024.0;

  static const uiFontFamily = 'PlusJakartaSans';
  static const monoFontFamily = 'JetBrainsMono';

  static TextStyle heroMoneyStyle({Color color = ink}) => TextStyle(
        fontFamily: uiFontFamily,
        fontSize: 34,
        height: 1.12,
        fontWeight: FontWeight.w800,
        letterSpacing: -0.9,
        color: color,
        fontFeatures: const [FontFeature.tabularFigures()],
      );

  static TextStyle moneyLargeStyle({Color color = ink}) => TextStyle(
        fontFamily: uiFontFamily,
        fontSize: 20,
        height: 1.2,
        fontWeight: FontWeight.w700,
        letterSpacing: -0.4,
        color: color,
        fontFeatures: const [FontFeature.tabularFigures()],
      );

  static TextStyle moneyMediumStyle({Color color = ink}) => TextStyle(
        fontFamily: uiFontFamily,
        fontSize: 15,
        height: 1.25,
        fontWeight: FontWeight.w700,
        letterSpacing: -0.15,
        color: color,
        fontFeatures: const [FontFeature.tabularFigures()],
      );

  static TextStyle moneySmallStyle({Color color = ink, FontWeight weight = FontWeight.w600}) => TextStyle(
        fontFamily: uiFontFamily,
        fontSize: 13,
        height: 1.3,
        fontWeight: weight,
        color: color,
        fontFeatures: const [FontFeature.tabularFigures()],
      );

  static TextStyle codeMonoSmallStyle({Color color = inkSecondary, FontWeight weight = FontWeight.w500}) => TextStyle(
        fontFamily: monoFontFamily,
        fontSize: 12,
        height: 1.3,
        fontWeight: weight,
        color: color,
        fontFeatures: const [FontFeature.tabularFigures()],
      );
}
