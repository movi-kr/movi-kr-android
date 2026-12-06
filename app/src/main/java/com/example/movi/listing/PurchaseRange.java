package com.example.movi.listing;

import java.math.BigDecimal;
import java.util.regex.Pattern;

final class PurchaseRange {
    enum Error { NEGATIVE, FORMAT, MILEAGE_DECIMAL, BUDGET_PRECISION, OVERFLOW, REVERSED }
    enum Field { MINIMUM, MAXIMUM, BOTH }

    private static final Pattern NUMBER = Pattern.compile(
            "(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+)(?:\\.([0-9]+))?");

    final long minimum, maximum;
    final Error error;
    final Field field;

    private PurchaseRange(long minimum, long maximum, Error error, Field field) {
        this.minimum = minimum;
        this.maximum = maximum;
        this.error = error;
        this.field = field;
    }

    static PurchaseRange read(String minimum, String maximum, boolean money) {
        NumberValue low = parse(minimum, money);
        if (low.error != null) return new PurchaseRange(-1, -1, low.error, Field.MINIMUM);
        NumberValue high = parse(maximum, money);
        if (high.error != null) return new PurchaseRange(-1, -1, high.error, Field.MAXIMUM);
        if (high.amount >= 0 && low.amount > high.amount) {
            return new PurchaseRange(-1, -1, Error.REVERSED, Field.BOTH);
        }
        return new PurchaseRange(low.amount, high.amount, null, null);
    }

    private static NumberValue parse(String raw, boolean money) {
        String value = raw.trim();
        if (value.isEmpty()) return new NumberValue(-1, null);
        if (value.startsWith("-")) return new NumberValue(-1, Error.NEGATIVE);
        java.util.regex.Matcher number = NUMBER.matcher(value);
        if (!number.matches()) return new NumberValue(-1, Error.FORMAT);
        String fraction = number.group(1);
        if (fraction != null && !money) return new NumberValue(-1, Error.MILEAGE_DECIMAL);
        if (fraction != null && fraction.length() > 4) return new NumberValue(-1, Error.BUDGET_PRECISION);
        try {
            BigDecimal parsed = new BigDecimal(value.replace(",", ""));
            return new NumberValue((money ? parsed.movePointRight(4) : parsed).longValueExact(), null);
        } catch (ArithmeticException error) {
            return new NumberValue(-1, Error.OVERFLOW);
        }
    }

    private static final class NumberValue {
        final long amount;
        final Error error;

        NumberValue(long amount, Error error) {
            this.amount = amount;
            this.error = error;
        }
    }
}
