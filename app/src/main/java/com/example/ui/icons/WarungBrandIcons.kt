package com.example.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Kumpulan ikon vektor tajam khusus merek dan metode pembayaran Indonesia
 * (WhatsApp, QRIS, Tunai, dan Transfer) yang mengikuti grid 24x24 agar
 * serasi dengan Lucide Icons dan mendukung tema Terang maupun Gelap.
 */
object WarungBrandIcons {

    val WhatsApp: ImageVector by lazy {
        ImageVector.Builder(
            name = "BrandWhatsApp",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            ) {
                // Outer rounded WhatsApp chat bubble with iconic bottom-left tail
                moveTo(12f, 2.5f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12f, 20.5f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = false, isPositiveArc = true, 7.45f, 19.27f)
                lineTo(3.2f, 20.55f)
                lineTo(4.52f, 16.42f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12f, 2.5f)
                close()

                // Cutout telephone handset silhouette inside the bubble
                moveTo(8.95f, 7.35f)
                curveTo(8.62f, 7.35f, 8.15f, 7.48f, 7.82f, 7.85f)
                curveTo(7.42f, 8.3f, 6.85f, 9.05f, 6.85f, 10.35f)
                curveTo(6.85f, 11.65f, 7.78f, 12.9f, 8.0f, 13.2f)
                curveTo(8.22f, 13.5f, 9.8f, 15.95f, 12.42f, 16.95f)
                curveTo(14.58f, 17.78f, 15.18f, 17.6f, 15.68f, 17.52f)
                curveTo(16.18f, 17.44f, 17.28f, 16.86f, 17.5f, 16.22f)
                curveTo(17.72f, 15.58f, 17.72f, 15.04f, 17.65f, 14.92f)
                curveTo(17.58f, 14.8f, 17.38f, 14.72f, 17.08f, 14.56f)
                curveTo(16.78f, 14.4f, 15.32f, 13.7f, 15.04f, 13.6f)
                curveTo(14.76f, 13.5f, 14.56f, 13.45f, 14.36f, 13.75f)
                curveTo(14.16f, 14.05f, 13.6f, 14.7f, 13.42f, 14.9f)
                curveTo(13.24f, 15.1f, 13.06f, 15.12f, 12.76f, 14.98f)
                curveTo(12.46f, 14.84f, 11.5f, 14.52f, 10.36f, 13.5f)
                curveTo(9.48f, 12.7f, 8.88f, 11.72f, 8.7f, 11.42f)
                curveTo(8.52f, 11.12f, 8.68f, 10.95f, 8.84f, 10.8f)
                curveTo(8.98f, 10.66f, 9.14f, 10.44f, 9.3f, 10.26f)
                curveTo(9.46f, 10.08f, 9.5f, 9.95f, 9.6f, 9.75f)
                curveTo(9.7f, 9.55f, 9.65f, 9.38f, 9.57f, 9.22f)
                curveTo(9.49f, 9.06f, 8.9f, 7.62f, 8.65f, 7.35f)
                close()
            }
        }.build()
    }

    val Qris: ImageVector by lazy {
        ImageVector.Builder(
            name = "BrandQris",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            // Top-left finder frame
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3.5f, 4.5f)
                curveTo(3.5f, 3.95f, 3.95f, 3.5f, 4.5f, 3.5f)
                horizontalLineTo(9f)
                verticalLineTo(9f)
                horizontalLineTo(3.5f)
                close()

                // Top-right finder frame
                moveTo(15f, 3.5f)
                horizontalLineTo(19.5f)
                curveTo(20.05f, 3.5f, 20.5f, 3.95f, 20.5f, 4.5f)
                verticalLineTo(9f)
                horizontalLineTo(15f)
                close()

                // Bottom-left finder frame
                moveTo(3.5f, 15f)
                horizontalLineTo(9f)
                verticalLineTo(20.5f)
                horizontalLineTo(4.5f)
                curveTo(3.95f, 20.5f, 3.5f, 20.05f, 3.5f, 19.5f)
                close()

                // Scan crossbars & QRIS data quadrant
                moveTo(12f, 4f)
                verticalLineTo(8f)
                moveTo(4f, 12f)
                horizontalLineTo(9f)
                moveTo(12f, 12f)
                horizontalLineTo(14.5f)
                verticalLineTo(15.5f)
                moveTo(18f, 12f)
                horizontalLineTo(20.5f)
                moveTo(12f, 18f)
                verticalLineTo(20.5f)
                moveTo(16f, 18f)
                horizontalLineTo(20.5f)
                verticalLineTo(15.5f)
            }
            // Crisp finder center dots
            path(fill = SolidColor(Color.Black)) {
                moveTo(5.6f, 5.6f)
                horizontalLineTo(6.9f)
                verticalLineTo(6.9f)
                horizontalLineTo(5.6f)
                close()

                moveTo(17.1f, 5.6f)
                horizontalLineTo(18.4f)
                verticalLineTo(6.9f)
                horizontalLineTo(17.1f)
                close()

                moveTo(5.6f, 17.1f)
                horizontalLineTo(6.9f)
                verticalLineTo(18.4f)
                horizontalLineTo(5.6f)
                close()
            }
        }.build()
    }

    val Tunai: ImageVector by lazy {
        ImageVector.Builder(
            name = "PaymentTunai",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Banknote outer rounded rectangle
                moveTo(4f, 6f)
                horizontalLineTo(20f)
                curveTo(21.1f, 6f, 22f, 6.9f, 22f, 8f)
                verticalLineTo(16f)
                curveTo(22f, 17.1f, 21.1f, 18f, 20f, 18f)
                horizontalLineTo(4f)
                curveTo(2.9f, 18f, 2f, 17.1f, 2f, 16f)
                verticalLineTo(8f)
                curveTo(2f, 6.9f, 2.9f, 6f, 4f, 6f)
                close()

                // Center medallion circle
                moveTo(14.5f, 12f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 9.5f, 12f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 14.5f, 12f)
                close()

                // Side security bars
                moveTo(5.5f, 10.5f)
                verticalLineTo(13.5f)
                moveTo(18.5f, 10.5f)
                verticalLineTo(13.5f)
            }
        }.build()
    }

    val Transfer: ImageVector by lazy {
        ImageVector.Builder(
            name = "PaymentTransfer",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Rightward send arrow
                moveTo(4f, 8f)
                horizontalLineTo(19.5f)
                moveTo(15.5f, 4f)
                lineTo(19.5f, 8f)
                lineTo(15.5f, 12f)

                // Leftward return arrow
                moveTo(20f, 16f)
                horizontalLineTo(4.5f)
                moveTo(8.5f, 12f)
                lineTo(4.5f, 16f)
                lineTo(8.5f, 20f)
            }
        }.build()
    }
}
