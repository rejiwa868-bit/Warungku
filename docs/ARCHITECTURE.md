# Arsitektur Sistem — WarungKu

1. **Presentation Layer (Jetpack Compose Material 3)**:
   - MVVM dengan `WarungViewModel` (`StateFlow<WarungUiState>`)
   - Navigasi adaptif (`NavigationBar` pada ponsel, `NavigationRail` pada tablet/layar lebar)
   - Enam status UI eksplisit: Loading, Empty, Error, Success, Validation Error, Permission Denied.
2. **Domain & Financial Engine (`com.example.core`, `com.example.domain`)**:
   - Perhitungan berbasis `BigDecimal` (menghindari galat *floating point*)
   - Validasi pra-kirim untuk diskon, *split payment*, stok negatif, dan selisih tutup kas.
3. **Data & Backend Layer (`com.example.data`, `supabase/`)**:
   - Supabase Auth untuk sesi cloud perangkat + DataStore `SessionStore`
   - RPC PostgreSQL `SECURITY DEFINER` untuk transaksi atomik (ACID) dan verifikasi PIN `pgcrypto`.
