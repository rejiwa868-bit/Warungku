package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.StaffProfile
import com.example.ui.components.PosHairlineDivider
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.warungColors
import com.example.ui.theme.warungStrokes

@Composable
fun CloudLoginScreen(
    isSupabaseConfigured: Boolean,
    isBusy: Boolean,
    errorMessage: String?,
    onLogin: (String, String) -> Unit,
    onBackToPreview: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.warungColors
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Scaffold(containerColor = colors.surface) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                if (LocalInspectionMode.current) {
                    Image(
                        painter = painterResource(R.drawable.img_warung_hero_1798634466863),
                        contentDescription = "Ilustrasi konter Warung Tiga Siti",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                } else {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    val heroRequest = remember(context) {
                        coil.request.ImageRequest.Builder(context)
                            .data(R.drawable.img_warung_hero_1798634466863)
                            .allowRgb565(false)
                            .bitmapConfig(android.graphics.Bitmap.Config.ARGB_8888)
                            .precision(coil.size.Precision.EXACT)
                            .crossfade(160)
                            .build()
                    }
                    AsyncImage(
                        model = heroRequest,
                        contentDescription = "Ilustrasi konter Warung Tiga Siti",
                        placeholder = painterResource(R.drawable.img_warung_hero_1798634466863),
                        error = painterResource(R.drawable.img_warung_hero_1798634466863),
                        contentScale = ContentScale.Crop,
                        filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                }

                Spacer(Modifier.height(18.dp))
                Text("Warung Tiga Siti", style = MaterialTheme.typography.displaySmall, color = colors.ink)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Kasir, bahan masakan & catatan uang warung dalam satu aplikasi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                )

                if (!isSupabaseConfigured) {
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        color = colors.warningBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Info, contentDescription = null, tint = colors.warning, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Konfigurasi Supabase Diperlukan",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.warningDark,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "1. Isi SUPABASE_URL dan SUPABASE_ANON_KEY pada panel Secrets.\n" +
                                    "2. Jalankan SQL di supabase/migrations/ dan supabase/seed.sql.\n" +
                                    "3. Buat akun Auth di Supabase Authentication > Users.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.warningDark,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
                Text("Masuk Akun Cloud", style = MaterialTheme.typography.titleLarge, color = colors.ink)
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Akun") },
                    leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null, tint = colors.muted) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_email_input"),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Kata Sandi") },
                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.muted) },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showPassword) "Sembunyikan sandi" else "Tampilkan sandi",
                                tint = colors.muted,
                            )
                        }
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_password_input"),
                )

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = colors.negativeBg,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errorMessage,
                            color = colors.negative,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { onLogin(email, password) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("login_submit_button"),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Menghubungkan...")
                    } else {
                        Text("Masuk ke Warung Tiga Siti", fontWeight = FontWeight.SemiBold)
                    }
                }

                if (onBackToPreview != null) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onBackToPreview,
                        enabled = !isBusy,
                        border = BorderStroke(MaterialTheme.warungStrokes.strongBorder, colors.borderStrong),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("back_to_preview_button"),
                    ) {
                        Text("Lanjut Mode Offline")
                    }
                }
            }
        }
    }
}

@Composable
fun StaffPinScreen(
    cloudEmail: String,
    staffList: List<StaffProfile>,
    isBusy: Boolean,
    pinError: String?,
    onRefreshStaff: () -> Unit,
    onVerifyPin: (staffId: String, pin: String) -> Unit,
    onLogoutCloud: () -> Unit,
) {
    val colors = MaterialTheme.warungColors
    var selectedStaff by remember(staffList) { mutableStateOf(staffList.firstOrNull()) }
    var pinDigits by remember { mutableStateOf("") }

    Scaffold(containerColor = colors.canvas) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pilih Staf & PIN", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                        Text(cloudEmail, style = MaterialTheme.typography.bodySmall, color = colors.muted)
                    }
                    TextButton(
                        onClick = onLogoutCloud,
                        modifier = Modifier.testTag("logout_cloud_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.ink)
                        Spacer(Modifier.width(4.dp))
                        Text("Keluar", color = colors.ink)
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (staffList.isEmpty()) {
                    Surface(
                        color = colors.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(MaterialTheme.warungStrokes.border, colors.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("Daftar staf belum tersedia", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Pastikan skrip supabase/seed.sql telah dijalankan pada database Supabase Anda.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(onClick = onRefreshStaff, shape = RoundedCornerShape(10.dp)) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Muat Ulang Staf")
                            }
                        }
                    }
                } else {
                    Surface(
                        color = colors.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(MaterialTheme.warungStrokes.border, colors.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            staffList.forEachIndexed { idx, staff ->
                                val isSelected = selectedStaff?.id == staff.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isSelected) colors.subtleBg else colors.surface)
                                        .clickable {
                                            selectedStaff = staff
                                            pinDigits = ""
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("staff_card_${staff.role.apiValue}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            staff.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = colors.ink,
                                        )
                                        Text(staff.email, style = MaterialTheme.typography.bodySmall, color = colors.muted)
                                    }
                                    Text(
                                        text = staff.role.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) colors.accent else colors.inkSecondary,
                                    )
                                }
                                if (idx < staffList.lastIndex) PosHairlineDivider()
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Masukkan PIN 4 digit (${selectedStaff?.name ?: "-"})",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.ink,
                    )
                    Spacer(Modifier.height(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(4) { index ->
                            val filled = index < pinDigits.length
                            val dotSize by animateDpAsState(
                                targetValue = if (filled) 16.dp else 12.dp,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                                label = "pin_dot_size",
                            )
                            val dotColor by animateColorAsState(
                                targetValue = if (filled) colors.ink else colors.borderStrong,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                                label = "pin_dot_color",
                            )
                            Box(
                                modifier = Modifier
                                    .size(dotSize)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                        }
                    }

                    if (!pinError.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(pinError, color = colors.negative, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                    }

                    Spacer(Modifier.height(10.dp))

                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("C", "0", "<"),
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.widthIn(max = 280.dp),
                    ) {
                        rows.forEach { row ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                row.forEach { key ->
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.surface)
                                            .border(BorderStroke(MaterialTheme.warungStrokes.border, colors.border), RoundedCornerShape(10.dp))
                                            .clickable(enabled = !isBusy) {
                                                when (key) {
                                                    "C" -> pinDigits = ""
                                                    "<" -> if (pinDigits.isNotEmpty()) pinDigits = pinDigits.dropLast(1)
                                                    else -> if (pinDigits.length < 4) {
                                                        val next = pinDigits + key
                                                        pinDigits = next
                                                        val target = selectedStaff
                                                        if (next.length == 4 && target != null && !isBusy) {
                                                            onVerifyPin(target.id, next)
                                                        }
                                                    }
                                                }
                                            }
                                            .testTag("pin_key_$key"),
                                    ) {
                                        if (key == "<") {
                                            Icon(Icons.AutoMirrored.Outlined.Backspace, contentDescription = "Hapus digit", tint = colors.ink)
                                        } else {
                                            Text(
                                                text = key,
                                                fontFamily = JetBrainsMono,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = if (key == "C") colors.muted else colors.ink,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), color = colors.ink)
                    } else {
                        Button(
                            onClick = { selectedStaff?.let { onVerifyPin(it.id, pinDigits) } },
                            enabled = selectedStaff != null && pinDigits.length == 4,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pin_confirm_button"),
                        ) {
                            Text("Masuk Shift", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
