package dev.seance.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.math.BigInteger;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.constraints.IntRange;

/** Feature: java-translator, Property 12: division precision. */
class CobolMathProperties {

    @Provide
    Arbitrary<BigDecimal> decimals() {
        BigInteger limit = BigInteger.TEN.pow(25);
        return Combinators.combine(
                        Arbitraries.bigIntegers().between(limit.negate(), limit),
                        Arbitraries.integers().between(0, 12))
                .as((unscaled, scale) -> new BigDecimal(unscaled, scale));
    }

    @Provide
    Arbitrary<BigDecimal> nonZeroDecimals() {
        return decimals().filter(d -> d.signum() != 0);
    }

    /**
     * Feature: java-translator, Property 12: the quotient is the exact quotient cut to 38 decimals, plus the decimals
     * that the dividend has more than the divisor (probe S18; it was 38 significant digits before).
     */
    @Property
    void divideIsLongDivisionTruncatedTo38Decimals(
            @ForAll("decimals") BigDecimal a, @ForAll("nonZeroDecimals") BigDecimal b) {
        int decimals = 38 + Math.max(0, a.scale() - b.scale());
        assertThat(CobolMath.divide(a, b)).isEqualByComparingTo(new BigDecimal(longDivision(a, b, decimals)));
    }

    /** Feature: coverage-and-syntax: dividend = quotient * divisor + remainder, for the quotient cut on its digits. */
    @Property
    void remainderBelongsToTheTruncatedQuotient(@ForAll("decimals") BigDecimal a, @ForAll("nonZeroDecimals") BigDecimal b,
            @ForAll @IntRange(max = 18) int quotientDecimals) {
        BigDecimal quotient = new BigDecimal(longDivision(a, b, quotientDecimals));
        BigDecimal remainder = CobolMath.remainder(a, b, quotientDecimals);
        assertThat(quotient.multiply(b).add(remainder)).isEqualByComparingTo(a);
        assertThat(remainder.signum()).isIn(0, a.signum());
        assertThat(remainder.abs()).isLessThan(b.abs().movePointLeft(quotientDecimals));
    }

    /** Test-side long division on integers: scale both operands to integers, then produce decimals one at a time. */
    static String longDivision(BigDecimal a, BigDecimal b, int decimals) {
        int shift = Math.max(a.scale(), b.scale());
        BigInteger num = a.movePointRight(shift).toBigIntegerExact().abs();
        BigInteger den = b.movePointRight(shift).toBigIntegerExact().abs();
        boolean negative = (a.signum() * b.signum()) < 0;
        BigInteger[] qr = num.divideAndRemainder(den);
        StringBuilder text = new StringBuilder(negative ? "-" : "").append(qr[0]);
        BigInteger rem = qr[1];
        for (int k = 0; k < decimals; k++) {
            BigInteger[] step = rem.multiply(BigInteger.TEN).divideAndRemainder(den);
            text.append(k == 0 ? "." : "").append(step[0]);
            rem = step[1];
        }
        return text.toString();
    }
}
