package com.example.data.local

/**
 * Daftar master paket catering resmi berdasarkan price list Warung Tiga Siti.
 * Dipisah per kemasan Bungkus dan Kotak (6 jenis lauk × 2 kemasan = 12 paket).
 * Untuk paket ikan dengan rentang harga, sellingPricePerPortion memakai harga
 * batas bawah dan rentang lengkap dicatat pada field description.
 */
object CateringPackageSeed {
    const val CURRENT_SEED_VERSION = 1
    const val DEFAULT_MINIMUM_ORDER = 10

    fun createPriceListPackages(minimumOrder: Int = DEFAULT_MINIMUM_ORDER): List<StoredCateringPackage> {
        val safeMin = minimumOrder.coerceAtLeast(1)
        return listOf(
            StoredCateringPackage(
                id = "pkg-pl-ayam-bungkus",
                packageCode = "PKT-001",
                packageName = "Nasi + Sayur + Ayam (Bungkus)",
                description = "Kemasan: Bungkus • Pilihan lauk: Tepung, Tepung Asam Manis, Karih",
                packageType = "nasi_box_hemat",
                sellingPricePerPortion = "15000.00",
                minimumOrder = safeMin,
                isActive = true,
            ),
            StoredCateringPackage(
                id = "pkg-pl-ayam-kotak",
                packageCode = "PKT-002",
                packageName = "Nasi + Sayur + Ayam (Kotak)",
                description = "Kemasan: Kotak • Pilihan lauk: Tepung, Tepung Asam Manis, Karih",
                packageType = "nasi_box_reguler",
                sellingPricePerPortion = "17000.00",
                minimumOrder = safeMin,
                isActive = true,
            ),
            StoredCateringPackage(
                id = "pkg-pl-telur-bungkus",
                packageCode = "PKT-003",
                packageName = "Nasi + Sayur + Telur Dadar (Bungkus)",
                description = "Kemasan: Bungkus • Nasi, sayur, dan telur dadar",
                packageType = "nasi_box_hemat",
                sellingPricePerPortion = "15000.00",
                minimumOrder = safeMin,
                isActive = true,
            ),
            StoredCateringPackage(
                id = "pkg-pl-telur-kotak",
                packageCode = "PKT-004",
                packageName = "Nasi + Sayur + Telur Dadar (Kotak)",
                description = "Kemasan: Kotak • Nasi, sayur, dan telur dadar",
                packageType = "nasi_box_reguler",
                sellingPricePerPortion = "17000.00",
                minimumOrder = safeMin,
                isActive = true,
            ),
            StoredCateringPackage(
                id = "pkg-pl-ayambakar-bungkus",
                packageCode = "PKT-005",
                packageName = "Nasi + Sayur + Ayam Bakar (Bungkus)",
                description = "Kemasan: Bungkus • Nasi, sayur, dan ayam bakar",
                packageType = "nasi_box_hemat",
                sellingPricePerPortion = "25000.00",
                minimumOrder = safeMin,
                isActive = true,
            ),
            StoredCateringPackage(
                id = "pkg-pl-ayambakar-kotak",
                packageCode = "PKT-006",
                packageName = "Nasi + Sayur + Ayam Bakar (Kotak)",
                description = "Kemasan: Kotak • Nasi, sayur, dan ayam bakar",
                packageType = "nasi_box_reguler",
                sellingPricePerPortion = "28000.00",
                minimumOrder = safeMin,
                isActive = true,
            ),
            StoredCateringPackage(
                id = "pkg-pl-ikanbakar-bungkus",
                packageCode = "PKT-007",
                packageName = "Nasi + Sayur + Ikan Bakar (Bungkus)",
                description = "Kemasan: Bungkus • Pilihan: Patin, Peda, Nila, Haruan • Rentang harga: Rp23.000 - Rp28.000/bungkus",
                packageType = "nasi_box_hemat",
                sellingPricePerPortion = "23000.00",
                minimumOrder = safeMin,
                isActive = true,
            ),
            StoredCateringPackage(
                id = "pkg-pl-ikanbakar-kotak",
                packageCode = "PKT-008",
                packageName = "Nasi + Sayur + Ikan Bakar (Kotak)",
                description = "Kemasan: Kotak • Pilihan: Patin, Peda, Nila, Haruan • Rentang harga: Rp25.000 - Rp30.000/kotak",
                packageType = "nasi_box_reguler",
                sellingPricePerPortion = "25000.00",
                minimumOrder = safeMin,
                isActive = true,
            ),
            StoredCateringPackage(
                id = "pkg-pl-pepes-bungkus",
                packageCode = "PKT-009",
                packageName = "Nasi + Sayur + Pepes (Bungkus)",
                description = "Kemasan: Bungkus • Pilihan: Patin, Peda, Seluang • Rentang harga: Rp23.000 - Rp28.000/bungkus",
                packageType = "nasi_box_hemat",
                sellingPricePerPortion = "23000.00",
                minimumOrder = safeMin,
                isActive = true,
            ),
            StoredCateringPackage(
                id = "pkg-pl-pepes-kotak",
                packageCode = "PKT-010",
                packageName = "Nasi + Sayur + Pepes (Kotak)",
                description = "Kemasan: Kotak • Pilihan: Patin, Peda, Seluang • Rentang harga: Rp25.000 - Rp30.000/kotak",
                packageType = "nasi_box_reguler",
                sellingPricePerPortion = "25000.00",
                minimumOrder = safeMin,
                isActive = true,
            ),
            StoredCateringPackage(
                id = "pkg-pl-ikangoreng-bungkus",
                packageCode = "PKT-011",
                packageName = "Nasi + Sayur + Ikan Goreng (Bungkus)",
                description = "Kemasan: Bungkus • Pilihan: Patin, Peda, Nila • Rentang harga: Rp23.000 - Rp25.000/bungkus",
                packageType = "nasi_box_hemat",
                sellingPricePerPortion = "23000.00",
                minimumOrder = safeMin,
                isActive = true,
            ),
            StoredCateringPackage(
                id = "pkg-pl-ikangoreng-kotak",
                packageCode = "PKT-012",
                packageName = "Nasi + Sayur + Ikan Goreng (Kotak)",
                description = "Kemasan: Kotak • Pilihan: Patin, Peda, Nila • Rentang harga: Rp25.000 - Rp28.000/kotak",
                packageType = "nasi_box_reguler",
                sellingPricePerPortion = "25000.00",
                minimumOrder = safeMin,
                isActive = true,
            ),
        )
    }
}
