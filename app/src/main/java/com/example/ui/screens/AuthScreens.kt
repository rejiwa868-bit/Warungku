package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Badge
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
import androidx.compose.ui.graphics.Color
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
import com.example.domain.UserRole
import com.example.ui.components.BadgeTone
import com.example.ui.components.FinexyBentoCard
import com.example.ui.components.FinexyCoralHeroCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.FinexyAmberBg
import com.example.ui.theme.FinexyAmberText
import com.example.ui.theme.FinexyBorder
import com.example.ui.theme.FinexyCanvas
import com.example.ui.theme.FinexyCharcoal
import com.example.ui.theme.FinexyCoralBorder
import com.example.ui.theme.FinexyCoralMid
import com.example.ui.theme.FinexyCoralSoft
import com.example.ui.theme.FinexyMuted
import com.example.ui.theme.FinexyPearl
import com.example.ui.theme.FinexyRedBg
import com.example.ui.theme.FinexyRedText
import com.example.ui.theme.FinexyWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.TableHeaderStyle
import com.example.ui.theme.bentoFrostedGlass
import com.example.ui.theme.bentoGradientBorder
import com.example.ui.theme.bentoInteractive

@Composable
fun CloudLoginScreen(
    isSupabaseConfigured: Boolean,
    isBusy: Boolean,
    errorMessage: String?,
    onLogin: (String, String) -> Unit,
    onBackToPreview: (() -> Unit)? = null,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_warung_hero_1798634466863)
    } else null

    Scaffold(containerColor = FinexyCanvas) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                FinexyCoralHeroCard(contentPadding = PaddingValues(14.dp)) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AsyncImage(
                            model = R.drawable.img_warung_hero_1798634466863,
                            contentDescription = "Ilustrasi konter WarungKu",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f)),
                        ) {
                            Icon(Icons.Filled.Storefront, contentDescription = "Logo WarungKu", tint = FinexyWhite, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("WarungKu", style = MaterialTheme.typography.headlineMedium, color = FinexyWhite)
                            Text(
                                "Kasir, Stok Bahan & Keuangan dalam Satu Aplikasi",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (!isSupabaseConfigured) {
                    FinexyBentoCard(
                        containerColor = FinexyAmberBg,
                        borderColor = FinexyAmberText.copy(alpha = 0.35f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = FinexyAmberText)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Konfigurasi Supabase Diperlukan",
                                style = MaterialTheme.typography.titleMedium,
                                color = FinexyAmberText,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "1. Isi SUPABASE_URL dan SUPABASE_ANON_KEY pada panel Secrets di AI Studio.\n" +
                                "2. Jalankan skrip SQL di folder supabase/migrations/ dan supabase/seed.sql pada SQL Editor Supabase Anda.\n" +
                                "3. Buat minimal satu akun Auth di Supabase Authentication > Users untuk login perangkat warung.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FinexyAmberText,
                        )
                    }
                }

                FinexyBentoCard(
                    frosted = true,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Text("AKUN CLOUD", style = TableHeaderStyle, color = FinexyCoralMid)
                    Spacer(Modifier.height(2.dp))
                    Text("Masuk Mode Cloud", style = MaterialTheme.typography.headlineSmall, color = FinexyCharcoal)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Masuk dengan akun cloud warung Anda sebelum membuka shift kasir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FinexyMuted,
                    )
                    Spacer(Modifier.height(14.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Akun") },
                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_email_input"),
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Kata Sandi") },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showPassword) "Sembunyikan sandi" else "Tampilkan sandi",
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input"),
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = FinexyRedBg,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = errorMessage,
                                color = FinexyRedText,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { onLogin(email, password) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal, contentColor = FinexyWhite),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("login_submit_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = FinexyWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Menghubungkan...")
                        } else {
                            Text("Masuk ke WarungKu")
                        }
                    }

                    if (onBackToPreview != null) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onBackToPreview,
                            enabled = !isBusy,
                            border = BorderStroke(1.dp, FinexyCoralBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = FinexyCoralSoft,
                                contentColor = FinexyCoralMid,
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("back_to_preview_button"),
                        ) {
                            Text("Kembali ke Mode Preview Lokal")
                        }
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
    var selectedStaff by remember(staffList) { mutableStateOf(staffList.firstOrNull()) }
    var pinDigits by remember { mutableStateOf("") }

    Scaffold(containerColor = FinexyCanvas) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("PILIH STAF", style = TableHeaderStyle, color = FinexyCoralMid)
                        Text("Pilih Akun Kasir / Staf", style = MaterialTheme.typography.headlineSmall, color = FinexyCharcoal)
                        Text(
                            "Cloud: $cloudEmail",
                            style = MaterialTheme.typography.bodySmall,
                            color = FinexyMuted,
                        )
                    }
                    TextButton(
                        onClick = onLogoutCloud,
                        modifier = Modifier.testTag("logout_cloud_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp), tint = FinexyCharcoal)
                        Spacer(Modifier.width(6.dp))
                        Text("Keluar", color = FinexyCharcoal)
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (staffList.isEmpty()) {
                    FinexyBentoCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("Daftar staf belum tersedia", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Pastikan skrip supabase/seed.sql telah dijalankan pada database Supabase Anda.",
                                style = MaterialTheme.typography.bodySmall,
                                color = FinexyMuted,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(onClick = onRefreshStaff, shape = RoundedCornerShape(50)) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Muat Ulang Staf")
                            }
                        }
                    }
                } else {
                    Text(
                        "1. Pilih Staf Bertugas",
                        style = MaterialTheme.typography.titleSmall,
                        color = FinexyCharcoal,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        staffList.forEach { staff ->
                            val isSelected = selectedStaff?.id == staff.id
                            val shape = MaterialTheme.shapes.medium
                            val cardBg by animateColorAsState(
                                targetValue = if (isSelected) FinexyCoralSoft else FinexyWhite,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                                label = "staff_card_bg",
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .background(cardBg, shape)
                                    .bentoGradientBorder(
                                        active = isSelected,
                                        shape = shape,
                                        inactiveColor = FinexyBorder,
                                        activeWidth = 1.6.dp,
                                    )
                                    .bentoInteractive(shape = shape, highlightColor = FinexyCoralMid) {
                                        selectedStaff = staff
                                        pinDigits = ""
                                    }
                                    .testTag("staff_card_${staff.role.apiValue}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Outlined.Badge,
                                            contentDescription = null,
                                            tint = if (isSelected) FinexyCoralMid else FinexyMuted,
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(staff.name, style = MaterialTheme.typography.titleSmall, color = FinexyCharcoal)
                                            Text(staff.email, style = MaterialTheme.typography.bodySmall, color = FinexyMuted)
                                        }
                                    }
                                    StatusBadge(
                                        text = staff.role.label,
                                        tone = when (staff.role) {
                                            UserRole.OWNER -> BadgeTone.EXECUTIVE
                                            UserRole.CASHIER -> BadgeTone.NEUTRAL
                                            UserRole.INVENTORY -> BadgeTone.WARNING
                                        },
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        "2. Masukkan PIN 4-Digit (${selectedStaff?.name ?: "-"})",
                        style = MaterialTheme.typography.titleSmall,
                        color = FinexyCharcoal,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(4) { index ->
                            val filled = index < pinDigits.length
                            val dotSize by animateDpAsState(
                                targetValue = if (filled) 18.dp else 14.dp,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                                label = "pin_dot_size",
                            )
                            val dotColor by animateColorAsState(
                                targetValue = if (filled) FinexyCoralMid else FinexyBorder,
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
                        Text(pinError, color = FinexyRedText, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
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
                        modifier = Modifier.widthIn(max = 300.dp),
                    ) {
                        rows.forEach { row ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                row.forEach { key ->
                                    OutlinedButton(
                                        onClick = {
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
                                        },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = FinexyWhite,
                                            contentColor = FinexyCharcoal,
                                        ),
                                        border = BorderStroke(1.dp, FinexyBorder),
                                        contentPadding = PaddingValues(0.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("pin_key_$key"),
                                    ) {
                                        if (key == "<") {
                                            Icon(Icons.AutoMirrored.Outlined.Backspace, contentDescription = "Hapus digit")
                                        } else {
                                            Text(
                                                text = key,
                                                fontFamily = JetBrainsMono,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleLarge,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), color = FinexyCoralMid)
                    } else {
                        Button(
                            onClick = {
                                selectedStaff?.let { onVerifyPin(it.id, pinDigits) }
                            },
                            enabled = selectedStaff != null && pinDigits.length == 4,
                            colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal, contentColor = FinexyWhite),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pin_confirm_button"),
                        ) {
                            Text("Buka Shift Kasir")
                        }
                    }
                }
            }
        }
    }
}
