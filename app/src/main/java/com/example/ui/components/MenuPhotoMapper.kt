package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.ui.theme.warungColors
import java.io.File
import java.util.UUID

/**
 * Copies a photo picked via Android Photo Picker into internal app storage
 * so it remains readable across restarts without requiring storage permissions.
 */
fun copyMenuPhotoToInternalStorage(context: Context, uri: Uri): String? = runCatching {
    val photoDir = File(context.filesDir, "menu_photos").apply {
        if (!exists()) mkdirs()
    }
    val dest = File(photoDir, "menu_${UUID.randomUUID()}.jpg")
    val input = context.contentResolver.openInputStream(uri) ?: return null
    input.use { src ->
        dest.outputStream().use { out ->
            src.copyTo(out)
        }
    }
    dest.toURI().toString()
}.getOrNull()

@DrawableRes
fun resolveMenuPhotoRes(
    categoryId: String,
    categoryName: String,
    menuName: String,
): Int {
    val catId = categoryId.lowercase()
    val cat = categoryName.lowercase()
    val name = menuName.lowercase()
    return when {
        catId.contains("minum") || cat.contains("minum") ||
            name.contains("teh") || name.contains("jeruk") ||
            name.contains("kopi") || name.contains("es ") ||
            name.contains("jus") || name.contains("susu") ->
            R.drawable.img_menu_minum_1798645436755

        catId.contains("sayur") || cat.contains("sayur") ||
            name.contains("sayur") || name.contains("sup") ||
            name.contains("tumis") || name.contains("capcay") ||
            name.contains("soto") || name.contains("kangkung") ->
            R.drawable.img_menu_sayur_1798645434160

        catId.contains("lauk") || cat.contains("lauk") ||
            name.contains("ayam") && !name.contains("paket") && !name.contains("nasi") ||
            name.contains("lele") || name.contains("ikan") ||
            name.contains("telur") || name.contains("tempe") ||
            name.contains("tahu") || name.contains("rendang") ->
            R.drawable.img_menu_lauk_1798645435021

        else -> R.drawable.img_menu_nasi_1798645436116
    }
}

@Composable
fun MenuThumbnail(
    categoryId: String,
    categoryName: String,
    menuName: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    imageUrl: String? = null,
    thumbnailPx: Int = 384,
) {
    val fallbackRes = remember(categoryId, categoryName, menuName) {
        resolveMenuPhotoRes(categoryId, categoryName, menuName)
    }
    val bgColor = MaterialTheme.warungColors.subtleBg
    if (LocalInspectionMode.current) {
        Image(
            painter = painterResource(fallbackRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier.background(bgColor),
        )
    } else {
        val context = LocalContext.current
        val model: Any = remember(imageUrl, fallbackRes) {
            when {
                imageUrl.isNullOrBlank() -> fallbackRes
                imageUrl.startsWith("/") -> File(imageUrl)
                else -> imageUrl
            }
        }
        val cacheKey = remember(imageUrl, fallbackRes, thumbnailPx) {
            "menu_thumb_${imageUrl ?: fallbackRes}_$thumbnailPx"
        }
        val request = remember(context, model, cacheKey, thumbnailPx) {
            ImageRequest.Builder(context)
                .data(model)
                .size(thumbnailPx)
                .memoryCacheKey(cacheKey)
                .diskCacheKey(cacheKey)
                .allowRgb565(false)
                .bitmapConfig(Bitmap.Config.ARGB_8888)
                .precision(Precision.INEXACT)
                .crossfade(120)
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            placeholder = painterResource(fallbackRes),
            error = painterResource(fallbackRes),
            contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.High,
            modifier = modifier.background(bgColor),
        )
    }
}
