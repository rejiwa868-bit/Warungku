# WarungKu Design System — Crisp Utilitarian POS

Panduan ini menggabungkan prinsip **`no-ai-design-slop`** (kualitas visual anti-template) dan **`ui-ux-pro-max`** (standar arsitektur & performa Jetpack Compose) untuk seluruh layar Android **WarungKu**. Arah visual mengacu pada ketajaman operasional **Square** dan **Moka**: putih bersih, garis pembatas tipis tunggal, hirarki angka tegas, dan nol dekorasi kosong.

## 1. Anti-AI-Slop Rules (`no-ai-design-slop`)

1. **Dilarang kotak di dalam kotak (*nested box soup*)**: Jangan membungkus kartu KPI, saldo, atau daftar baris di dalam kartu berbingkai lain. Gunakan permukaan putih penuh (`#FFFFFF`) yang dipisahkan oleh ruang napas atau garis hairline tunggal `1.dp` (`#E6E8EB`).
2. **Satu fokus utama per layar**: Beranda menampilkan **satu angka utama** (*Omzet Bersih Hari Ini*), bukan lima angka setara di grid warna-warni.
3. **Hapus dekorasi template SaaS**:
   - Tidak ada eyebrow huruf kapital berulang di atas setiap judul.
   - Tidak ada ikon `30.dp` di dalam kotak abu-abu pada setiap sudut kanan KPI.
   - Tidak ada kartu NFC/dompet palsu untuk akun tunai laci.
   - Tidak ada grafik arsiran fiktif yang mencampur satuan penjualan dengan saldo.
4. **Warna aksen sangat terbatas**: Hitam karbon (`#111315`) memimpin aksi primer dan navigasi aktif. Terakota (`#C65B34`) hanya dipakai seperlunya untuk indikator pesanan aktif, badge kecil kritis, dan sorotan grafik.
5. **Realisme konten & aset**: Katalog Kasir memakai foto kuliner asli rasio `4:3` yang seragam per kategori agar kasir memindai menu secara visual dalam hitungan detik.
6. **Ketahanan status nyata**: Setiap layar harus menangani kondisi memuat (*minimal skeleton*), kosong (*empty state* satu aksi), gagal (*retry*), akses terbatas (*role gate*), dan teks panjang tanpa terpotong.

## 2. Color Tokens

| Peran | Nama Token | Hex | Penggunaan |
| --- | --- | --- | --- |
| Background | `PosCanvas` | `#F5F6F7` | Latar dasar antar blok bagian |
| Surface | `PosSurface` | `#FFFFFF` | Permukaan utama daftar, header, sheet |
| Surface Subtle | `PosSubtleBg` | `#F1F2F4` | Skeleton, input/chip netral |
| Hairline Divider | `PosBorder` | `#E6E8EB` | Garis pembatas `1.dp` tunggal |
| Strong Border | `PosBorderStrong` | `#CFD4DA` | Batas input/tombol outlined |
| Primary Ink | `PosInk` | `#111315` | Judul, angka utama, tombol primer, tab aktif |
| Secondary Ink | `PosInkSecondary` | `#5E6670` | Subjudul, label kolom, metadata |
| Muted Ink | `PosMuted` | `#868E96` | Placeholder, keterangan waktu |
| Brand Accent | `PosAccent` | `#C65B34` | Indikator keranjang aktif, peringatan ringan |
| Accent Soft | `PosAccentSoft` | `#FCF1EC` | Latar tipis khusus sorotan aktif |
| Positive / Safe | `PosPositive` | `#0F7B43` | Laba positif, kas masuk, stok aman |
| Warning / Pending | `PosWarning` | `#B45309` | QRIS belum cair, tagihan tempo |
| Negative / Critical | `PosNegative` | `#C92A2A` | Batal/void, defisit, stok kritis |

## 3. Typography, Tabular Numerals & Microcopy

- **UI & Display**: `Plus Jakarta Sans` multi-weight statis (`Regular 400`, `Medium 500`, `SemiBold 600`, `Bold 700`, `ExtraBold 800`) dibundel lokal di `res/font/`.
- **Numbers, Invoices & Stock**: `JetBrains Mono` multi-weight statis (`Regular 400`, `Medium 500`, `SemiBold 600`, `Bold 700`) dengan `fontFeatureSettings = "tnum"` agar semua nominal rupiah lurus sejajar secara vertikal di setiap tabel.
- **Scale**:
  - Hero metric: `34.sp` ExtraBold, tracking `-1.0.sp` (`tnum`)
  - Screen title: `22.sp` Bold, tracking `-0.4.sp`
  - Section title: `16.sp` SemiBold
  - Body: `14.sp` Regular / `13.sp` Medium
  - Caption / metadata: `12.sp` Regular
  - Table header: `11.sp` SemiBold
- **Microcopy Bahasa Indonesia**:
  - Jangan pernah menampilkan kode mentah backend (`sale_void_reversal`, `VOID_SALE`, `business_settings`, `payable`) di UI; selalu gunakan helper di `Formatters.kt`.
  - Format waktu konsisten lokal Indonesia: `"dd MMM yyyy, HH.mm"` atau `"HH.mm WIB"` tanpa menggandakan tanggal.
  - Gunakan istilah seragam: **Pemilik**, **Mode Simulasi**, **Estimasi / Aktual**, **Proses Pembayaran**, **Simpan Tutup Kas**.

## 4. Shape, Spacing & Navigation

- **Grid**: Kelipatan `4.dp` / `8.dp`; margin horizontal layar standar `16.dp`; jeda antar blok bagian `12.dp` (via latar `PosCanvas`).
- **Corner Radius**: `8.dp` (thumbnail, tag kecil), `10.dp` (tombol utama, input, tile), `12.dp` (dialog & bottom sheet). Tidak memakai kapsul penuh untuk tombol besar.
- **Navigation**: Bilah atas putih rata dengan garis bawah `1.dp`; bilah bawah datar dengan garis atas `1.dp` dan penanda aktif hitam karbon. Layar lebar (`≥ 760.dp`) beralih ke `NavigationRail` ramping.
- **Multi-section Tabs**: Selalu gunakan **underline tabs** rata dengan garis indikator `2.dp` `#111315`.

## 5. Jetpack Compose Guardrails (`ui-ux-pro-max`)

- **Pure Composables**: Komponen UI hanya menerima state eksplisit dan meneruskan event callback. Tidak ada query database atau logika mutasi langsung di dalam Composable.
- **Recomposition Hygiene**: Gunakan `remember(...)` untuk turunan agregasi (seperti distribusi penjualan per sesi waktu, metode bayar, dan peta lookup ID).
- **Virtualization**: Gunakan `LazyColumn`, `LazyRow`, dan `LazyVerticalGrid` untuk semua daftar dinamis dan katalog menu.
- **Accessibility**: Target sentuh minimal `48.dp x 48.dp` pada seluruh tombol, chip, stepper `- / +`, dan baris klik; sediakan `contentDescription` bermakna pada setiap ikon/tombol non-teks.
- **Edge-to-Edge**: Hormati `WindowInsets.navigationBars` dan `statusBarsPadding()` pada seluruh shell dan sticky checkout bar.
- **Local Images**: Muat foto raster lokal via `AsyncImage` dengan batas rasio/ukuran eksplisit dan guard `LocalInspectionMode`.

## 6. Pre-Delivery Audit Checklist

- [ ] Tidak ada kartu di dalam kartu atau shadow dekoratif berlebih.
- [ ] Setiap angka finansial di Beranda & Laporan hanya berasal dari data nyata (tidak ada persentase/budget fiktif).
- [ ] Tidak ada saldo atau metrik yang diduplikasi 2–3 kali pada layar yang sama.
- [ ] Foto menu di Kasir dan Menu & Resep memakai rasio konsisten dan tombol tambah cepat responsif.
- [ ] Seluruh `testTag` dan teks `"Audit Log Aktivitas Sensitif"` terjaga.
- [ ] Kompilasi dan seluruh unit/Robolectric test lulus tanpa regresi.
