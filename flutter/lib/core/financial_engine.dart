import 'values.dart';

class CartLine {
  const CartLine({
    required this.price,
    required this.quantity,
    this.discount = Money.zero,
  });

  final Money price;
  final int quantity;
  final Money discount;

  Money get gross => price.multiply(quantity);
  Money get net => (gross - discount).max(Money.zero);
}

class CartTotals {
  const CartTotals({
    required this.gross,
    required this.itemDiscounts,
    required this.orderDiscount,
    required this.totalDiscount,
    required this.net,
  });

  final Money gross;
  final Money itemDiscounts;
  final Money orderDiscount;
  final Money totalDiscount;
  final Money net;
}

class PaymentAmount {
  const PaymentAmount(this.method, this.amount);

  final String method;
  final Money amount;
}

class Validation {
  const Validation.valid() : error = null;
  const Validation.invalid(this.error);

  final String? error;
  bool get isValid => error == null;
}

class FinancialEngine {
  static CartTotals cartTotals(List<CartLine> lines, Money orderDiscount) {
    final gross = lines.fold(Money.zero, (sum, line) => sum + line.gross);
    final itemDiscounts = lines.fold(Money.zero, (sum, line) => sum + line.discount.max(Money.zero));
    final safeOrderDiscount = orderDiscount.max(Money.zero);
    final totalDiscount = (itemDiscounts + safeOrderDiscount).min(gross);
    return CartTotals(
      gross: gross,
      itemDiscounts: itemDiscounts,
      orderDiscount: safeOrderDiscount,
      totalDiscount: totalDiscount,
      net: (gross - totalDiscount).max(Money.zero),
    );
  }

  static Validation validateSplitPayments(Money total, List<PaymentAmount> payments) {
    if (total < Money.zero) return const Validation.invalid('Total transaksi tidak valid.');
    if (payments.isEmpty) return const Validation.invalid('Pilih minimal satu metode pembayaran.');
    if (payments.any((payment) => payment.amount <= Money.zero)) {
      return const Validation.invalid('Nominal setiap metode bayar harus lebih dari Rp0.');
    }
    final paid = payments.fold(Money.zero, (sum, payment) => sum + payment.amount);
    if (paid != total) {
      return Validation.invalid('Total bayar (${formatRupiah(paid)}) harus sama dengan tagihan (${formatRupiah(total)}).');
    }
    return const Validation.valid();
  }

  static Validation validateStockAdjustment({
    required Quantity current,
    required Quantity quantity,
    required bool incoming,
    required String note,
  }) {
    if (quantity <= Quantity.zero) return const Validation.invalid('Jumlah pergerakan stok harus lebih dari 0.');
    if (note.trim().isEmpty) return const Validation.invalid('Catatan alasan pergerakan stok wajib diisi.');
    final result = incoming ? current + quantity : current - quantity;
    if (result < Quantity.zero) {
      return Validation.invalid('Stok akhir tidak boleh negatif (sisa saat ini: ${current.apiValue}).');
    }
    return const Validation.valid();
  }

  static Money weightedAverageCost({
    required Quantity currentStock,
    required Money currentCost,
    required Quantity addedStock,
    required Money addedSubtotal,
  }) {
    final totalUnits = currentStock.units + addedStock.units;
    if (totalUnits <= 0) return Money.zero;
    final totalCostCents = currentCost.cents * BigInt.from(currentStock.units) +
        addedSubtotal.cents * BigInt.from(Quantity.scale);
    final denominator = BigInt.from(totalUnits);
    final rounded = (totalCostCents.abs() + denominator ~/ BigInt.from(2)) ~/ denominator;
    final centsPerStockUnit = totalCostCents.isNegative ? -rounded : rounded;
    return Money.fromCents(centsPerStockUnit);
  }

  static String salesCsv(List<Map<String, Object?>> sales) {
    final rows = <List<Object?>>[
      ['invoice_number', 'business_date', 'status', 'subtotal', 'discount', 'total', 'note'],
      ...sales.map((sale) => [
            sale['invoice_number'],
            sale['business_date'],
            sale['status'],
            sale['subtotal'],
            sale['discount'],
            sale['total'],
            sale['note'],
          ]),
    ];
    return '${rows.map((row) => row.map(csvCell).join(',')).join('\n')}\n';
  }
}
