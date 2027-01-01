package com.example

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.PhoneWidthTier
import com.example.ui.theme.WarungLayoutMetrics
import com.example.ui.theme.WarungTypography
import org.junit.Assert.assertEquals
import org.junit.Test

class LayoutDpiAndTypographyTest {

    @Test
    fun `width tiers adapt smoothly across Android phone widths`() {
        val compact = WarungLayoutMetrics.forWidth(360.dp)
        assertEquals(PhoneWidthTier.COMPACT, compact.widthTier)
        assertEquals(10.dp, compact.screenHorizontalPadding)
        assertEquals(12.dp, compact.cardPadding)
        assertEquals(24.sp, compact.headerTitleSize)

        val standard = WarungLayoutMetrics.forWidth(393.dp)
        assertEquals(PhoneWidthTier.STANDARD, standard.widthTier)
        assertEquals(12.dp, standard.screenHorizontalPadding)
        assertEquals(14.dp, standard.cardPadding)
        assertEquals(26.sp, standard.headerTitleSize)

        val large = WarungLayoutMetrics.forWidth(430.dp)
        assertEquals(PhoneWidthTier.LARGE, large.widthTier)
        assertEquals(16.dp, large.screenHorizontalPadding)
        assertEquals(16.dp, large.cardPadding)
        assertEquals(28.sp, large.headerTitleSize)
    }

    @Test
    fun `fontScale clamping protects UI from extreme system scaling`() {
        assertEquals(WarungLayoutMetrics.MIN_SAFE_FONT_SCALE, WarungLayoutMetrics.clampFontScale(0.75f), 0.001f)
        assertEquals(1.0f, WarungLayoutMetrics.clampFontScale(1.0f), 0.001f)
        assertEquals(1.15f, WarungLayoutMetrics.clampFontScale(1.15f), 0.001f)
        assertEquals(WarungLayoutMetrics.MAX_SAFE_FONT_SCALE, WarungLayoutMetrics.clampFontScale(1.75f), 0.001f)
    }

    @Test
    fun `typography uses comfortable 15sp body scale`() {
        assertEquals(15.sp, WarungTypography.bodyLarge.fontSize)
        assertEquals(22.sp, WarungTypography.bodyLarge.lineHeight)
        assertEquals(14.sp, WarungTypography.bodyMedium.fontSize)
        assertEquals(11.5.sp, WarungTypography.labelSmall.fontSize)
    }
}
