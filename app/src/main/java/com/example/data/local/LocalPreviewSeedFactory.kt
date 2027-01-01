package com.example.data.local

import com.example.domain.AccountingType
import com.example.domain.UserRole

object LocalPreviewSeedFactory {

    /**
     * Data awal bersih tanpa transaksi simulasi:
     * seluruh saldo akun Rp0 dan riwayat jualan/belanja/pengeluaran kosong,
     * sementara daftar menu, kategori, bahan, dan resep siap langsung dipakai.
     */
    fun createInitialSeed(): LocalStoreSnapshot {
        val businessSettings = StoredBusinessSettings(
            id = "biz-1",
            businessName = "Warung Tiga Siti",
            businessAddress = "Jl. Merdeka No. 18, Jakarta Selatan",
            timezone = "Asia/Jakarta",
            currency = "IDR",
            autoDeductRecipeStock = false,
        )

        val staffProfiles = listOf(
            StoredStaffProfile("u-warung", "Warung Tiga Siti", "", "", UserRole.OWNER.apiValue, true),
        )

        val cashAccounts = listOf(
            StoredCashAccount("acc-cash", "Uang Cash", "cash", "0.00"),
            StoredCashAccount("acc-qris", "Qris", "qris_clearing", "0.00"),
            StoredCashAccount("acc-bank", "Transfer", "bank", "0.00"),
        )

        val expenseCategories = listOf(
            StoredExpenseCategory("expcat-gas", "Gas LPG & Bahan Bakar", AccountingType.OPERATING_EXPENSE.apiValue, true),
            StoredExpenseCategory("expcat-listrik", "Listrik & Air", AccountingType.OPERATING_EXPENSE.apiValue, true),
            StoredExpenseCategory("expcat-kemasan", "Kemasan, Kertas Nasi & Plastik", AccountingType.OPERATING_EXPENSE.apiValue, true),
            StoredExpenseCategory("expcat-gaji", "Gaji & Uang Makan Karyawan", AccountingType.OPERATING_EXPENSE.apiValue, true),
            StoredExpenseCategory("expcat-bersih", "Kebersihan & Perlengkapan", AccountingType.OPERATING_EXPENSE.apiValue, true),
            StoredExpenseCategory("expcat-equity", "Tambah Modal", AccountingType.OWNER_EQUITY.apiValue, true),
            StoredExpenseCategory("expcat-draw", "Ambil Uang", AccountingType.OWNER_DRAW.apiValue, true),
            StoredExpenseCategory("expcat-payable", "Bayar Bon Belanja", AccountingType.PAYABLE_SETTLEMENT.apiValue, true),
        )

        val menuCategories = listOf(
            StoredMenuCategory("mcat-nasi", "Nasi", 1, true),
            StoredMenuCategory("mcat-lauk", "Lauk", 2, true),
            StoredMenuCategory("mcat-sayur", "Sayur", 3, true),
            StoredMenuCategory("mcat-minum", "Minuman", 4, true),
        )

        val menus = listOf(
            StoredMenuItem("menu-nasi-putih", "mcat-nasi", "Nasi Putih", "5000.00", "2000.00", isActive = true),
            StoredMenuItem("menu-nasi-uduk", "mcat-nasi", "Nasi Uduk", "7000.00", "3000.00", isActive = true),
            StoredMenuItem("menu-paket-ayam", "mcat-nasi", "Paket Nasi Ayam Goreng", "22000.00", "11500.00", isActive = true),
            StoredMenuItem("menu-ayam-goreng", "mcat-lauk", "Ayam Goreng Lengkuas", "15000.00", "8000.00", isActive = true),
            StoredMenuItem("menu-ayam-bakar", "mcat-lauk", "Ayam Bakar Kecap", "16000.00", "8500.00", isActive = true),
            StoredMenuItem("menu-lele-goreng", "mcat-lauk", "Lele Goreng Sambal", "13000.00", "6800.00", isActive = true),
            StoredMenuItem("menu-telur-balado", "mcat-lauk", "Telur Balado", "7000.00", "3500.00", isActive = true),
            StoredMenuItem("menu-tempe-tahu", "mcat-lauk", "Tempe & Tahu Bacem", "5000.00", "2200.00", isActive = true),
            StoredMenuItem("menu-sayur-asem", "mcat-sayur", "Sayur Asem Jakarta", "6000.00", "2500.00", isActive = true),
            StoredMenuItem("menu-tumis-kangkung", "mcat-sayur", "Tumis Kangkung", "6000.00", "2500.00", isActive = true),
            StoredMenuItem("menu-capcay", "mcat-sayur", "Capcay Kuah", "8000.00", "3800.00", isActive = true),
            StoredMenuItem("menu-es-teh", "mcat-minum", "Es Teh Manis", "4000.00", "1200.00", isActive = true),
            StoredMenuItem("menu-es-jeruk", "mcat-minum", "Es Jeruk Peras", "6000.00", "2400.00", isActive = true),
            StoredMenuItem("menu-kopi-hitam", "mcat-minum", "Kopi Hitam Panas", "5000.00", "1600.00", isActive = true),
        )

        val ingredientCategories = listOf(
            StoredIngredientCategory("icat-pokok", "Beras & Pokok", true),
            StoredIngredientCategory("icat-protein", "Protein & Lauk", true),
            StoredIngredientCategory("icat-sayur", "Sayuran Segar", true),
            StoredIngredientCategory("icat-bumbu", "Bumbu & Minyak", true),
            StoredIngredientCategory("icat-minum", "Minuman & Gula", true),
        )

        val ingredients = listOf(
            StoredIngredient("ing-beras", "icat-pokok", "Beras Pandan Wangi", "kg", "25.0000", "10.0000", "15000.00", true),
            StoredIngredient("ing-ayam", "icat-protein", "Ayam Potong Segar", "potong", "12.0000", "15.0000", "7200.00", true),
            StoredIngredient("ing-lele", "icat-protein", "Ikan Lele Segar", "ekor", "25.0000", "10.0000", "4500.00", true),
            StoredIngredient("ing-telur", "icat-protein", "Telur Ayam Negeri", "butir", "60.0000", "20.0000", "2100.00", true),
            StoredIngredient("ing-tempe", "icat-protein", "Tempe Papan", "potong", "30.0000", "10.0000", "1200.00", true),
            StoredIngredient("ing-kangkung", "icat-sayur", "Kangkung Segar", "ikat", "12.0000", "5.0000", "3000.00", true),
            StoredIngredient("ing-sayurasem", "icat-sayur", "Paket Sayur Asem", "porsi", "15.0000", "5.0000", "2200.00", true),
            StoredIngredient("ing-minyak", "icat-bumbu", "Minyak Goreng", "liter", "3.5000", "4.0000", "17500.00", true),
            StoredIngredient("ing-bawang", "icat-bumbu", "Bawang Merah & Putih", "kg", "3.0000", "1.0000", "38000.00", true),
            StoredIngredient("ing-cabai", "icat-bumbu", "Cabai Rawit Merah", "kg", "0.6000", "0.8000", "52000.00", true),
            StoredIngredient("ing-kecap", "icat-bumbu", "Kecap Manis", "liter", "3.0000", "1.0000", "24000.00", true),
            StoredIngredient("ing-teh", "icat-minum", "Teh Celup Melati", "pcs", "80.0000", "25.0000", "400.00", true),
            StoredIngredient("ing-gula", "icat-minum", "Gula Pasir", "kg", "5.0000", "2.0000", "17500.00", true),
            StoredIngredient("ing-jeruk", "icat-minum", "Jeruk Peras", "kg", "4.0000", "1.5000", "18000.00", true),
        )

        val menuRecipes = listOf(
            StoredMenuRecipe("rec-1", "menu-nasi-putih", "ing-beras", "0.1300"),
            StoredMenuRecipe("rec-2", "menu-paket-ayam", "ing-beras", "0.1300"),
            StoredMenuRecipe("rec-3", "menu-paket-ayam", "ing-ayam", "1.0000"),
            StoredMenuRecipe("rec-4", "menu-paket-ayam", "ing-minyak", "0.0400"),
            StoredMenuRecipe("rec-5", "menu-ayam-goreng", "ing-ayam", "1.0000"),
            StoredMenuRecipe("rec-6", "menu-ayam-goreng", "ing-minyak", "0.0400"),
            StoredMenuRecipe("rec-7", "menu-lele-goreng", "ing-lele", "1.0000"),
            StoredMenuRecipe("rec-8", "menu-lele-goreng", "ing-cabai", "0.0250"),
            StoredMenuRecipe("rec-9", "menu-es-teh", "ing-teh", "1.0000"),
            StoredMenuRecipe("rec-10", "menu-es-teh", "ing-gula", "0.0250"),
        )

        return LocalStoreSnapshot(
            businessSettings = businessSettings,
            staffProfiles = staffProfiles,
            cashAccounts = cashAccounts,
            menuCategories = menuCategories,
            menus = menus,
            menuRecipes = menuRecipes,
            ingredientCategories = ingredientCategories,
            ingredients = ingredients,
            expenseCategories = expenseCategories,
            sales = emptyList(),
            stockMovements = emptyList(),
            purchases = emptyList(),
            expenses = emptyList(),
            cashTransactions = emptyList(),
            qrisSettlements = emptyList(),
            cashClosings = emptyList(),
            auditLogs = emptyList(),
            businessUnits = listOf(
                StoredBusinessUnit("unit-warung", "warung", "Warung Makan"),
                StoredBusinessUnit("unit-catering", "catering", "Catering"),
                StoredBusinessUnit("unit-shared", "shared", "Bersama"),
            ),
            customers = emptyList(),
            cateringPackages = CateringPackageSeed.createPriceListPackages(),
            recipes = emptyList(),
            cateringOrders = emptyList(),
            cateringQuotations = emptyList(),
            cateringPayments = emptyList(),
            productionBatches = emptyList(),
            deliveries = emptyList(),
            cateringPackageSeedVersion = CateringPackageSeed.CURRENT_SEED_VERSION,
        )
    }
}
