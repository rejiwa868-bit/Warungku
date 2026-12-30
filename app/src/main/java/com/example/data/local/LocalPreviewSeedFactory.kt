package com.example.data.local

import com.example.core.Formatters
import com.example.domain.AccountingType
import com.example.domain.PaymentMethod
import com.example.domain.StockMovementType
import com.example.domain.UserRole

object LocalPreviewSeedFactory {

    fun createInitialSeed(): LocalStoreSnapshot {
        val today = Formatters.todayJakartaDate()
        val yesterday = Formatters.daysAgoJakartaDate(1)
        val todayTag = today.replace("-", "")
        val yesterdayTag = yesterday.replace("-", "")

        val businessSettings = StoredBusinessSettings(
            id = "biz-1",
            businessName = "Warung Makan Sederhana WarungKu",
            businessAddress = "Jl. Merdeka No. 18, Jakarta Selatan",
            timezone = "Asia/Jakarta",
            currency = "IDR",
            autoDeductRecipeStock = false,
        )

        val staffProfiles = listOf(
            StoredStaffProfile("u-owner", "Pak Hendra (Owner)", "owner@warungku.id", "081234567890", UserRole.OWNER.apiValue, true),
            StoredStaffProfile("u-kasir-1", "Siti (Kasir 1)", "siti@warungku.id", "081234567891", UserRole.CASHIER.apiValue, true),
            StoredStaffProfile("u-kasir-2", "Budi (Kasir 2)", "budi@warungku.id", "081234567892", UserRole.CASHIER.apiValue, true),
            StoredStaffProfile("u-stok", "Rina (Stok & Dapur)", "rina@warungku.id", "081234567893", UserRole.INVENTORY.apiValue, true),
        )

        val cashAccounts = listOf(
            StoredCashAccount("acc-cash", "Kas Tunai Laci", "cash", "500000.00"),
            StoredCashAccount("acc-qris", "QRIS Clearing", "qris_clearing", "0.00"),
            StoredCashAccount("acc-bank", "Bank BCA Warung", "bank", "2500000.00"),
        )

        val expenseCategories = listOf(
            StoredExpenseCategory("expcat-gas", "Gas LPG & Bahan Bakar", AccountingType.OPERATING_EXPENSE.apiValue, true),
            StoredExpenseCategory("expcat-listrik", "Listrik & Air", AccountingType.OPERATING_EXPENSE.apiValue, true),
            StoredExpenseCategory("expcat-kemasan", "Kemasan, Kertas Nasi & Plastik", AccountingType.OPERATING_EXPENSE.apiValue, true),
            StoredExpenseCategory("expcat-gaji", "Gaji & Uang Makan Karyawan", AccountingType.OPERATING_EXPENSE.apiValue, true),
            StoredExpenseCategory("expcat-bersih", "Kebersihan & Perlengkapan", AccountingType.OPERATING_EXPENSE.apiValue, true),
            StoredExpenseCategory("expcat-mdr", "Biaya Admin MDR QRIS", AccountingType.OPERATING_EXPENSE.apiValue, true),
            StoredExpenseCategory("expcat-equity", "Tambah Modal Owner", AccountingType.OWNER_EQUITY.apiValue, true),
            StoredExpenseCategory("expcat-draw", "Prive / Tarik Dana Owner", AccountingType.OWNER_DRAW.apiValue, true),
            StoredExpenseCategory("expcat-payable", "Pelunasan Utang Usaha", AccountingType.PAYABLE_SETTLEMENT.apiValue, true),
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

        // Intentionally set 3 ingredients below minimumStock so low-stock badges & alerts preview immediately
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

        // Realistic sample sales (Today: Cash, QRIS, Split Payment, Voided; Yesterday: QRIS settled)
        val sales = listOf(
            StoredSale(
                id = "sale-seed-1",
                invoiceNumber = "INV-$todayTag-0001",
                userId = "u-kasir-1",
                businessDate = today,
                subtotal = "52000.00",
                discount = "0.00",
                total = "52000.00",
                cogsTotal = "21375.00",
                cogsSource = "recipe",
                status = "completed",
                note = "Makan di tempat meja 2",
                createdAt = "${today}T09:15:00",
                items = listOf(
                    StoredSaleItem("si-1", "menu-paket-ayam", "Paket Nasi Ayam Goreng", 2, "22000.00", "0.00", "44000.00"),
                    StoredSaleItem("si-2", "menu-es-teh", "Es Teh Manis", 2, "4000.00", "0.00", "8000.00"),
                ),
                payments = listOf(
                    StoredPayment("pay-1", PaymentMethod.CASH.apiValue, "52000.00", "paid", ""),
                ),
            ),
            StoredSale(
                id = "sale-seed-2",
                invoiceNumber = "INV-$todayTag-0002",
                userId = "u-kasir-1",
                businessDate = today,
                subtotal = "30000.00",
                discount = "0.00",
                total = "30000.00",
                cogsTotal = "12650.00",
                cogsSource = "mixed",
                status = "completed",
                note = "Bungkus ojol",
                createdAt = "${today}T10:30:00",
                items = listOf(
                    StoredSaleItem("si-3", "menu-lele-goreng", "Lele Goreng Sambal", 1, "13000.00", "0.00", "13000.00"),
                    StoredSaleItem("si-4", "menu-nasi-putih", "Nasi Putih", 1, "5000.00", "0.00", "5000.00"),
                    StoredSaleItem("si-5", "menu-tumis-kangkung", "Tumis Kangkung", 1, "6000.00", "0.00", "6000.00"),
                    StoredSaleItem("si-6", "menu-es-jeruk", "Es Jeruk Peras", 1, "6000.00", "0.00", "6000.00"),
                ),
                payments = listOf(
                    StoredPayment("pay-2", PaymentMethod.QRIS.apiValue, "30000.00", "paid", "QR-2026-881"),
                ),
            ),
            StoredSale(
                id = "sale-seed-3",
                invoiceNumber = "INV-$todayTag-0003",
                userId = "u-kasir-2",
                businessDate = today,
                subtotal = "52000.00",
                discount = "2000.00",
                total = "50000.00",
                cogsTotal = "25500.00",
                cogsSource = "estimate",
                status = "completed",
                note = "Split bayar pelanggan",
                createdAt = "${today}T12:05:00",
                items = listOf(
                    StoredSaleItem("si-7", "menu-ayam-bakar", "Ayam Bakar Kecap", 2, "16000.00", "0.00", "32000.00"),
                    StoredSaleItem("si-8", "menu-nasi-uduk", "Nasi Uduk", 2, "7000.00", "0.00", "14000.00"),
                    StoredSaleItem("si-9", "menu-sayur-asem", "Sayur Asem Jakarta", 1, "6000.00", "0.00", "6000.00"),
                ),
                payments = listOf(
                    StoredPayment("pay-3a", PaymentMethod.CASH.apiValue, "20000.00", "paid", ""),
                    StoredPayment("pay-3b", PaymentMethod.QRIS.apiValue, "30000.00", "paid", "QR-2026-882"),
                ),
            ),
            StoredSale(
                id = "sale-seed-4",
                invoiceNumber = "INV-$todayTag-0004",
                userId = "u-kasir-1",
                businessDate = today,
                subtotal = "13000.00",
                discount = "0.00",
                total = "13000.00",
                cogsTotal = "5400.00",
                cogsSource = "estimate",
                status = "voided",
                note = "Pesanan dibatalkan",
                createdAt = "${today}T12:20:00",
                voidReason = "Salah input pesanan meja 3",
                items = listOf(
                    StoredSaleItem("si-10", "menu-capcay", "Capcay Kuah", 1, "8000.00", "0.00", "8000.00"),
                    StoredSaleItem("si-11", "menu-kopi-hitam", "Kopi Hitam Panas", 1, "5000.00", "0.00", "5000.00"),
                ),
                payments = listOf(
                    StoredPayment("pay-4", PaymentMethod.CASH.apiValue, "13000.00", "voided", ""),
                ),
            ),
            StoredSale(
                id = "sale-seed-0",
                invoiceNumber = "INV-$yesterdayTag-0012",
                userId = "u-kasir-1",
                businessDate = yesterday,
                subtotal = "75000.00",
                discount = "0.00",
                total = "75000.00",
                cogsTotal = "36000.00",
                cogsSource = "estimate",
                status = "completed",
                note = "Pesanan rombongan kemarin",
                createdAt = "${yesterday}T17:40:00",
                items = listOf(
                    StoredSaleItem("si-0", "menu-ayam-goreng", "Ayam Goreng Lengkuas", 5, "15000.00", "0.00", "75000.00"),
                ),
                payments = listOf(
                    StoredPayment("pay-0", PaymentMethod.QRIS.apiValue, "75000.00", "paid", "QR-PREV-01"),
                ),
            ),
        )

        val purchases = listOf(
            StoredPurchase(
                id = "po-seed-2",
                purchaseNumber = "PO-$todayTag-0002",
                purchaseDate = today,
                supplierName = "Supplier Ayam Jaya",
                totalAmount = "288000.00",
                paymentStatus = "unpaid",
                note = "Tempo 3 hari — 40 potong ayam segar",
                createdAt = "${today}T06:45:00",
            ),
            StoredPurchase(
                id = "po-seed-1",
                purchaseNumber = "PO-$yesterdayTag-0001",
                purchaseDate = yesterday,
                supplierName = "Pasar Induk Kramat Jati",
                totalAmount = "375000.00",
                paymentStatus = "paid",
                note = "Belanja beras 25 kg lunas kas laci",
                createdAt = "${yesterday}T06:20:00",
            ),
        )

        val expenses = listOf(
            StoredExpense(
                id = "exp-seed-1",
                categoryId = "expcat-gas",
                amount = "22000.00",
                paymentMethod = "cash",
                paymentStatus = "paid",
                cashAccountId = "acc-cash",
                expenseDate = today,
                note = "Isi ulang gas LPG 3kg",
                createdAt = "${today}T07:30:00",
            ),
            StoredExpense(
                id = "exp-seed-2",
                categoryId = "expcat-kemasan",
                amount = "18000.00",
                paymentMethod = "cash",
                paymentStatus = "paid",
                cashAccountId = "acc-cash",
                expenseDate = today,
                note = "Kertas nasi & plastik bungkus",
                createdAt = "${today}T08:15:00",
            ),
            StoredExpense(
                id = "exp-seed-mdr",
                categoryId = "expcat-mdr",
                amount = "525.00",
                paymentMethod = "qris_mdr",
                paymentStatus = "paid",
                cashAccountId = null,
                expenseDate = yesterday,
                note = "Potongan MDR QRIS 0.7% settlement kemarin",
                createdAt = "${yesterday}T20:10:00",
            ),
        )

        val qrisSettlements = listOf(
            StoredQrisSettlement(
                id = "qset-seed-1",
                sourceAccountId = "acc-qris",
                destinationAccountId = "acc-bank",
                grossAmount = "75000.00",
                feeAmount = "525.00",
                netAmount = "74475.00",
                settlementDate = yesterday,
                referenceNumber = "SETTLE-BCA-001",
                note = "Pencairan QRIS harian kemarin",
            )
        )

        // Ledger cash transactions matching every paid sale/void/purchase/expense/settlement
        val cashTransactions = listOf(
            StoredCashTransaction("ctx-s4-rev", "acc-cash", "sale_void_reversal", "-13000.00", "sale_void", "sale-seed-4", today, "Void INV-$todayTag-0004: Salah input pesanan meja 3", "${today}T12:22:00"),
            StoredCashTransaction("ctx-s4", "acc-cash", "sale", "13000.00", "sale", "sale-seed-4", today, "Penjualan INV-$todayTag-0004 (Tunai)", "${today}T12:20:00"),
            StoredCashTransaction("ctx-s3b", "acc-qris", "sale", "30000.00", "sale", "sale-seed-3", today, "Penjualan INV-$todayTag-0003 (QRIS)", "${today}T12:05:00"),
            StoredCashTransaction("ctx-s3a", "acc-cash", "sale", "20000.00", "sale", "sale-seed-3", today, "Penjualan INV-$todayTag-0003 (Tunai)", "${today}T12:05:00"),
            StoredCashTransaction("ctx-s2", "acc-qris", "sale", "30000.00", "sale", "sale-seed-2", today, "Penjualan INV-$todayTag-0002 (QRIS)", "${today}T10:30:00"),
            StoredCashTransaction("ctx-s1", "acc-cash", "sale", "52000.00", "sale", "sale-seed-1", today, "Penjualan INV-$todayTag-0001 (Tunai)", "${today}T09:15:00"),
            StoredCashTransaction("ctx-e2", "acc-cash", "expense", "-18000.00", "expense", "exp-seed-2", today, "Kertas nasi & plastik bungkus", "${today}T08:15:00"),
            StoredCashTransaction("ctx-e1", "acc-cash", "expense", "-22000.00", "expense", "exp-seed-1", today, "Isi ulang gas LPG 3kg", "${today}T07:30:00"),
            StoredCashTransaction("ctx-qset-in", "acc-bank", "qris_settlement_in", "74475.00", "qris_settlement", "qset-seed-1", yesterday, "Settlement QRIS bersih masuk Bank BCA", "${yesterday}T20:10:00"),
            StoredCashTransaction("ctx-qset-out", "acc-qris", "qris_settlement_out", "-75000.00", "qris_settlement", "qset-seed-1", yesterday, "Pencairan QRIS SETTLE-BCA-001", "${yesterday}T20:10:00"),
            StoredCashTransaction("ctx-s0", "acc-qris", "sale", "75000.00", "sale", "sale-seed-0", yesterday, "Penjualan INV-$yesterdayTag-0012 (QRIS)", "${yesterday}T17:40:00"),
            StoredCashTransaction("ctx-po1", "acc-cash", "purchase", "-375000.00", "purchase", "po-seed-1", yesterday, "Belanja beras 25 kg lunas kas laci", "${yesterday}T06:20:00"),
        )

        val stockMovements = listOf(
            StoredStockMovement("sm-seed-u1", "ing-minyak", "u-stok", StockMovementType.USAGE.apiValue, "-1.5000", "17500.00", "manual_adjustment", note = "Pemakaian menggoreng shift pagi", createdAt = "${today}T08:00:00"),
            StoredStockMovement("sm-seed-p2", "ing-ayam", "u-stok", StockMovementType.PURCHASE.apiValue, "40.0000", "7200.00", "purchase", "po-seed-2", "Belanja PO-$todayTag-0002 (Supplier Ayam Jaya)", "${today}T06:45:00"),
            StoredStockMovement("sm-seed-p1", "ing-beras", "u-stok", StockMovementType.PURCHASE.apiValue, "25.0000", "15000.00", "purchase", "po-seed-1", "Belanja PO-$yesterdayTag-0001 (Pasar Induk)", "${yesterday}T06:20:00"),
        ) + ingredients.mapIndexed { idx, ing ->
            StoredStockMovement(
                id = "sm-open-$idx",
                ingredientId = ing.id,
                userId = "u-owner",
                movementType = StockMovementType.OPENING.apiValue,
                quantity = ing.currentStock,
                unitCost = ing.averageCost,
                referenceType = "seed",
                note = "Stok awal preview warung",
                createdAt = "${yesterday}T05:30:00",
            )
        }

        // Yesterday closed cleanly (500,000 - 375,000 = 125,000); today left open so user can test Tutup Kas
        val cashClosings = listOf(
            StoredCashClosing(
                id = "cl-seed-1",
                businessDate = yesterday,
                openingCash = "500000.00",
                expectedCash = "125000.00",
                actualCash = "125000.00",
                difference = "0.00",
                note = "Kas laci sesuai catatan kemarin",
                closedAt = "${yesterday}T21:15:00",
            )
        )

        val auditLogs = listOf(
            StoredAuditLog(
                id = "aud-seed-1",
                action = "VOID_SALE",
                entityType = "sales",
                createdAt = "${today}T12:22:00",
                newValueSummary = "Invoice: INV-$todayTag-0004, Nominal: Rp13.000, Alasan: Salah input pesanan meja 3",
            ),
            StoredAuditLog(
                id = "aud-seed-2",
                action = "CLOSE_CASH_DAY",
                entityType = "cash_closings",
                createdAt = "${yesterday}T21:15:00",
                newValueSummary = "Tanggal: $yesterday, Ekspektasi: Rp125.000, Aktual: Rp125.000, Selisih: Rp0",
            ),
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
            sales = sales,
            stockMovements = stockMovements,
            purchases = purchases,
            expenses = expenses,
            cashTransactions = cashTransactions,
            qrisSettlements = qrisSettlements,
            cashClosings = cashClosings,
            auditLogs = auditLogs,
        )
    }
}
