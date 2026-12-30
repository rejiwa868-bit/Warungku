---
name: "warungku-ui-ux"
description: >-
  Combined anti-AI-slop (no-ai-design-slop) and Jetpack Compose (ui-ux-pro-max)
  UI/UX quality gate for WarungKu. Read before creating or refactoring any screen,
  component, chart, or theme token.
---

# WarungKu UI/UX Quality Gate

Skill lokal ini menggabungkan prinsip **MengTo/Skills (`no-ai-design-slop`)** dan **nextlevelbuilder/ui-ux-pro-max-skill (`jetpack-compose`)** yang disesuaikan untuk aplikasi kasir Android **WarungKu**.

Lihat token lengkap dan spesifikasi layout di `docs/DESIGN_SYSTEM.md`.

## Mandatory Rules

1. **No Nested Box Soup**: Letakkan section langsung di permukaan putih (`PosSurface`) dipisahkan `HorizontalDivider(1.dp, PosBorder)` atau jarak `PosCanvas` (`#F5F6F7`). Dilarang menumpuk bordered card di dalam bordered card.
2. **One Focal Metric**: Setiap layar utama memiliki satu titik pandang jelas. Di Beranda, fokus tunggal adalah *Omzet Bersih Hari Ini* diikuti baris posisi kas dan tren transaksi nyata.
3. **Real Data Visualizations Only**: Jangan campur satuan flow (penjualan) dan balance (saldo) dalam satu grafik. Jangan tampilkan angka target/limit buatan.
4. **Fast-Tap POS Ergonomics**: Tampilkan foto kuliner 4:3, harga tabular (`JetBrains Mono` + `tnum`), dan tombol `+` / stepper langsung di kartu menu dengan target sentuh `>= 48.dp`.
5. **Restrained Accent & Intentional Type**: Gunakan `Plus Jakarta Sans` + `JetBrains Mono`. Dominasi warna `#FFFFFF` + `#111315`; gunakan `#C65B34` hanya untuk penanda fokus penting.
6. **Pure & Efficient Compose**: Cache agregasi dengan `remember`, gunakan `Lazy*` untuk list/grid, dan jaga semua callback terhubung ke `WarungViewModel`.
7. **Zero Dead Affordances & Test Safety**: Pertahankan semua `testTag`, `"Audit Log Aktivitas Sensitif"`, dan `48.dp` minimum touch targets. Verifikasi dengan `compile_applet` dan `./gradlew :app:testDebugUnitTest`.
