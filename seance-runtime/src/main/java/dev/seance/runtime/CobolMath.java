package dev.seance.runtime;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Arithmetic helpers for generated code. Everything is {@link BigDecimal}; never double or float. */
public final class CobolMath {

    public static final BigDecimal ZERO = BigDecimal.ZERO;

    /** The decimals of a quotient. */
    private static final int QUOTIENT_DECIMALS = 38;

    private CobolMath() {
    }

    /** A numeric literal exactly as written. */
    public static BigDecimal decimal(String literal) {
        return new BigDecimal(literal);
    }

    /**
     * The quotient truncated to 38 decimals (probe T4: {@code 1 / 3 * 3} gives 0.99), and to more when the dividend
     * has more decimals than the divisor (probe S18).
     *
     * @throws SizeError when the divisor is zero
     */
    public static BigDecimal divide(BigDecimal dividend, BigDecimal divisor) {
        if (divisor.signum() == 0) {
            throw new SizeError();
        }
        int decimals = QUOTIENT_DECIMALS + Math.max(0, dividend.scale() - divisor.scale());
        return dividend.divide(divisor, decimals, RoundingMode.DOWN);
    }

    /**
     * What {@code DIVIDE ... GIVING q REMAINDER r} stores in {@code r}: the dividend minus the divisor times the
     * quotient, truncated to the decimals of {@code q}. ROUNDED on {@code q} and a quotient that is too large for
     * {@code q} change nothing here (probes S3, S3b).
     *
     * @throws SizeError when the divisor is zero
     */
    public static BigDecimal remainder(BigDecimal dividend, BigDecimal divisor, int quotientDecimals) {
        BigDecimal quotient = divide(dividend, divisor).setScale(quotientDecimals, RoundingMode.DOWN);
        return dividend.subtract(quotient.multiply(divisor));
    }

    /**
     * {@code base ** exponent} for a non-negative exponent, exact; {@code 0 ** 0} is 1 (probe N18b). Trailing zero
     * decimals are dropped, which only the decimals of a later quotient show (probe S18).
     */
    public static BigDecimal power(BigDecimal base, long exponent) {
        if (exponent < 0) {
            throw new IllegalArgumentException("negative exponent: " + exponent);
        }
        if (exponent > 999_999_999) {
            if (base.abs().compareTo(BigDecimal.ONE) == 0 || base.signum() == 0) {
                return exponent % 2 == 0 ? base.abs() : base;
            }
            throw new SizeError();
        }
        BigDecimal power = base.pow((int) exponent).stripTrailingZeros();
        return power.scale() < 0 ? power.setScale(0) : power;
    }

    /**
     * The number of passes of {@code PERFORM n TIMES}: the integer part of the count, and zero for a
     * negative count (probe N12).
     */
    public static long timesCount(BigDecimal count) {
        if (count.signum() <= 0) {
            return 0;
        }
        BigDecimal whole = count.setScale(0, RoundingMode.DOWN);
        return whole.compareTo(BigDecimal.valueOf(Long.MAX_VALUE)) > 0 ? Long.MAX_VALUE : whole.longValueExact();
    }
}
