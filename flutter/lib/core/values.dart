import 'package:flutter/foundation.dart';
import 'package:intl/intl.dart';

@immutable
class Money implements Comparable<Money> {
  const Money._(this._cents);

  final BigInt? _cents;
  BigInt get cents => _cents ?? BigInt.zero;
  static const zero = Money._(null);

  factory Money.from(Object? value) {
    if (value == null) return zero;
    final raw = value.toString().trim();
    final negative = raw.startsWith('-');
    final clean = raw.replaceFirst(RegExp(r'^[+-]'), '');
    final parts = clean.split('.');
    final whole = BigInt.tryParse(parts.first.replaceAll(',', '')) ?? BigInt.zero;
    final fraction = parts.length > 1 ? parts[1].replaceAll(RegExp(r'[^0-9]'), '') : '';
    final padded = (fraction + '00').substring(0, 2);
    var result = whole * BigInt.from(100) + (BigInt.tryParse(padded) ?? BigInt.zero);
    if (fraction.length > 2 && int.parse(fraction[2]) >= 5) result += BigInt.one;
    return Money._(negative ? -result : result);
  }

  factory Money.rupiah(int amount) => Money._(BigInt.from(amount) * BigInt.from(100));
  factory Money.fromCents(BigInt cents) => Money._(cents);

  Money operator +(Money other) => Money._(cents + other.cents);
  Money operator -(Money other) => Money._(cents - other.cents);
  Money operator -() => Money._(-cents);
  bool operator <(Money other) => cents < other.cents;
  bool operator <=(Money other) => cents <= other.cents;
  bool operator >(Money other) => cents > other.cents;
  bool operator >=(Money other) => cents >= other.cents;

  Money multiply(int quantity) => Money._(cents * BigInt.from(quantity));
  Money multiplyQuantity(Quantity quantity) {
    final numerator = cents * BigInt.from(quantity.units);
    final denominator = BigInt.from(Quantity.scale);
    final rounded = (numerator.abs() + denominator ~/ BigInt.from(2)) ~/ denominator;
    return Money._(numerator.isNegative ? -rounded : rounded);
  }
  Money max(Money other) => this < other ? other : this;
  Money min(Money other) => this > other ? other : this;

  String get apiValue {
    final negative = cents.isNegative;
    final value = cents.abs();
    final whole = value ~/ BigInt.from(100);
    final fraction = (value % BigInt.from(100)).toString().padLeft(2, '0');
    return '${negative ? '-' : ''}$whole.$fraction';
  }

  int get wholeRupiah {
    final abs = cents.abs();
    final rounded = (abs + BigInt.from(50)) ~/ BigInt.from(100);
    return (cents.isNegative ? -rounded : rounded).toInt();
  }

  @override
  int compareTo(Money other) => cents.compareTo(other.cents);

  @override
  bool operator ==(Object other) => other is Money && cents == other.cents;

  @override
  int get hashCode => cents.hashCode;

  @override
  String toString() => apiValue;
}

@immutable
class Quantity implements Comparable<Quantity> {
  const Quantity._(this.units);

  static const _scale = 10000;
  static const scale = _scale;
  static const zero = Quantity._(0);
  final int units;

  factory Quantity.from(Object? value) {
    final raw = value?.toString().trim() ?? '0';
    final negative = raw.startsWith('-');
    final parts = raw.replaceFirst(RegExp(r'^[+-]'), '').split('.');
    final whole = int.tryParse(parts.first) ?? 0;
    final fraction = parts.length > 1 ? parts[1].replaceAll(RegExp(r'[^0-9]'), '') : '';
    var scaled = whole * _scale + int.parse((fraction + '0000').substring(0, 4));
    if (fraction.length > 4 && int.parse(fraction[4]) >= 5) scaled++;
    return Quantity._(negative ? -scaled : scaled);
  }

  factory Quantity.fromUnits(int units) => Quantity._(units);

  Quantity operator +(Quantity other) => Quantity._(units + other.units);
  Quantity operator -(Quantity other) => Quantity._(units - other.units);
  bool operator <(Quantity other) => units < other.units;
  bool operator <=(Quantity other) => units <= other.units;
  bool operator >(Quantity other) => units > other.units;
  bool operator >=(Quantity other) => units >= other.units;

  Quantity max(Quantity other) => this < other ? other : this;

  String get apiValue {
    final negative = units.isNegative;
    final value = units.abs();
    final whole = value ~/ _scale;
    final fraction = (value % _scale).toString().padLeft(4, '0').replaceFirst(RegExp(r'0+$'), '');
    return '${negative ? '-' : ''}$whole${fraction.isEmpty ? '' : '.$fraction'}';
  }

  @override
  int compareTo(Quantity other) => units.compareTo(other.units);
}

String formatRupiah(Money value) {
  final formatted = NumberFormat('#,##0', 'id_ID').format(value.wholeRupiah.abs());
  return '${value.wholeRupiah < 0 ? '-' : ''}Rp$formatted';
}

String formatQuantity(Quantity quantity, String unit) {
  final amount = quantity.apiValue.replaceAll('.', ',');
  return '$amount $unit';
}

DateTime jakartaNow() => DateTime.now().toUtc().add(const Duration(hours: 7));

String jakartaDate([DateTime? date]) {
  final value = date ?? jakartaNow();
  return DateFormat('yyyy-MM-dd').format(value);
}

String displayDate(String isoDate) {
  if (isoDate.length < 10) return isoDate;
  try {
    return DateFormat('dd MMM yyyy', 'id_ID').format(DateTime.parse(isoDate.substring(0, 10)));
  } on FormatException {
    return isoDate;
  }
}

String displayTimestamp(String? isoTimestamp) {
  if (isoTimestamp == null || isoTimestamp.trim().isEmpty) return '-';
  final clean = isoTimestamp.trim().replaceFirst(' ', 'T');
  try {
    final parsed = DateTime.parse(clean);
    final jakarta = parsed.isUtc ? parsed.add(const Duration(hours: 7)) : parsed;
    return DateFormat('dd MMM yyyy, HH.mm', 'id_ID').format(jakarta);
  } on FormatException {
    return displayDate(isoTimestamp);
  }
}

String csvCell(Object? value) {
  final text = value?.toString() ?? '';
  final escaped = text.replaceAll('"', '""');
  return RegExp(r'[,"\r\n]').hasMatch(text) ? '"$escaped"' : escaped;
}

extension WarungFirstOrNull<T> on Iterable<T> {
  T? get firstOrNull {
    final iterator = this.iterator;
    return iterator.moveNext() ? iterator.current : null;
  }
}
