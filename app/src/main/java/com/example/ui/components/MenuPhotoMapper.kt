package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.PosSubtleBg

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
) {
    val fallbackRes = resolveMenuPhotoRes(categoryId, categoryName, menuName)
    if (LocalInspectionMode.current) {
        Image(
            painter = painterResource(fallbackRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier.background(PosSubtleBg),
        )
    } else {
        val model: Any = if (!imageUrl.isNullOrBlank()) imageUrl else fallbackRes
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            placeholder = painterResource(fallbackRes),
            error = painterResource(fallbackRes),
            contentScale = ContentScale.Crop,
            modifier = modifier.background(PosSubtleBg),
        )
    }
}
