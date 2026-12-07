package com.paymentlab.common.money;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class MonetaryAmounts {

    public static final int SCALE = 2;
    public static final int INTEGER_DIGITS = 13;

    private MonetaryAmounts() {
    }

    public static BigDecimal normalize(BigDecimal amount) {
        return amount.setScale(SCALE, RoundingMode.UNNECESSARY);
    }

    public static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(SCALE);
    }

    public static boolean isGreaterThan(BigDecimal left, BigDecimal right) {
        return left.compareTo(right) > 0;
    }

    public static boolean isEqual(BigDecimal left, BigDecimal right) {
        return left.compareTo(right) == 0;
    }
}
