package dev.seance.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.Example;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.Tuple;
import net.jqwik.api.constraints.IntRange;
import net.jqwik.api.statistics.Statistics;

/**
 * Feature: java-translator. Properties P1 to P5 for {@link CobolNumeric}: store invariants, an
 * independent oracle, idempotence, ROUNDED against truncation, and the DISPLAY shape.
 */
class CobolNumericProperties {

    /** PIC description: integer digits, decimal digits, signed. */
    record Pic(int i, int d, boolean signed) {
    }

    @Provide
    Arbitrary<Pic> pics() {
        return Arbitraries.integers().between(1, 18).flatMap(total ->
                Arbitraries.integers().between(0, total).flatMap(d ->
                        Arbitraries.of(true, false).map(signed -> new Pic(total - d, d, signed))));
    }

    @Provide
    Arbitrary<BigDecimal> values() {
        BigInteger limit = BigInteger.TEN.pow(40);
        Arbitrary<BigDecimal> random = Combinators.combine(
                        Arbitraries.bigIntegers().between(limit.negate(), limit),
                        Arbitraries.integers().between(-5, 25))
                .as((unscaled, scale) -> new BigDecimal(unscaled, scale));
        Arbitrary<BigDecimal> edges = Arbitraries.of(
                "0", "0.5", "-0.5", "0.05", "-0.05", "9", "99", "999", "10", "100", "1000", "9.995", "-9.995",
                "0.999999999999999999", "99999999999999999999", "-99999999999999999999",
                "100000000000000000000", "0.001", "-0.001").map(BigDecimal::new);
        return Arbitraries.frequencyOf(Tuple.of(8, random), Tuple.of(2, edges));
    }

    // P1 -------------------------------------------------------------------------------------------

    /** Feature: java-translator, Property 1: store invariants. */
    @Property
    void storeKeepsScaleMagnitudeSignAndCanonicalZero(
            @ForAll("pics") Pic pic, @ForAll("values") BigDecimal x, @ForAll boolean rounded) {
        CobolNumeric n = new CobolNumeric(pic.i(), pic.d(), pic.signed());
        if (rounded) {
            n.storeRounded(x);
        } else {
            n.store(x);
        }
        BigDecimal v = n.value();
        assertThat(v.scale()).isEqualTo(pic.d());
        assertThat(v.abs()).isLessThan(BigDecimal.TEN.pow(pic.i()));
        if (!pic.signed()) {
            assertThat(v.signum()).isGreaterThanOrEqualTo(0);
        }
        if (v.signum() == 0) {
            assertThat(v).isEqualTo(BigDecimal.ZERO.setScale(pic.d()));
        }
    }

    // P2 -------------------------------------------------------------------------------------------

    /** Feature: java-translator, Property 2: the store function equals the string-based oracle. */
    @Property
    void fitEqualsTheReferenceStore(
            @ForAll("pics") Pic pic, @ForAll("values") BigDecimal x, @ForAll boolean rounded) {
        BigDecimal actual = CobolNumeric.fit(x, pic.i(), pic.d(), pic.signed(), rounded);
        String expected = ReferenceStore.fit(x.toPlainString(), pic.i(), pic.d(), pic.signed(), rounded);
        assertThat(actual.toPlainString())
                .as("fit(%s, i=%d, d=%d, signed=%s, rounded=%s)", x.toPlainString(), pic.i(), pic.d(),
                        pic.signed(), rounded)
                .isEqualTo(expected);
    }

    @Example
    void referenceStoreMatchesTheProbes() {
        // T3, T8, N1, N4, N5
        assertThat(CobolNumeric.fit(new BigDecimal("105"), 2, 0, false, false)).isEqualByComparingTo("5");
        assertThat(ReferenceStore.fit("105", 2, 0, false, false)).isEqualTo("5");
        assertThat(ReferenceStore.fit("-2.5", 1, 0, true, true)).isEqualTo("-3");
        assertThat(ReferenceStore.fit("-2.5", 1, 0, true, false)).isEqualTo("-2");
        assertThat(ReferenceStore.fit("-0.001", 1, 2, true, false)).isEqualTo("0.00");
        assertThat(ReferenceStore.fit("9.995", 1, 2, false, true)).isEqualTo("0.00");
        assertThat(ReferenceStore.fit("-3", 2, 0, false, false)).isEqualTo("3");
    }

    /** Regression: the oracle kept a fraction digit as an integer digit when i = 0 (found by P2). */
    @Example
    void zeroIntegerDigitsKeepsOnlyTheFraction() {
        assertThat(ReferenceStore.fit("0.5", 0, 1, true, true)).isEqualTo("0.5");
        assertThat(ReferenceStore.fit("0.5", 0, 1, true, true))
                .isEqualTo(CobolNumeric.fit(new BigDecimal("0.5"), 0, 1, true, true).toPlainString());
        assertThat(ReferenceStore.fit("5.5", 0, 1, false, false)).isEqualTo("0.5");
    }

    // P3 -------------------------------------------------------------------------------------------

    /** Feature: java-translator, Property 3: storing the held value again changes nothing. */
    @Property
    void storeIsIdempotent(
            @ForAll("pics") Pic pic, @ForAll("values") BigDecimal x, @ForAll boolean rounded,
            @ForAll boolean roundedAgain) {
        CobolNumeric n = new CobolNumeric(pic.i(), pic.d(), pic.signed());
        if (rounded) {
            n.storeRounded(x);
        } else {
            n.store(x);
        }
        BigDecimal before = n.value();
        String shown = n.display();
        if (roundedAgain) {
            n.storeRounded(before);
        } else {
            n.store(before);
        }
        assertThat(n.value()).isEqualTo(before);
        assertThat(n.display()).isEqualTo(shown);
    }

    // P4 -------------------------------------------------------------------------------------------

    /** Feature: java-translator, Property 4: ROUNDED differs from truncation by at most one unit. */
    @Property
    void roundedIsHalfUpAndAtMostOneUnitFromTruncation(@ForAll("pics") Pic pic, @ForAll("values") BigDecimal x) {
        BigDecimal t = CobolNumeric.fit(x, pic.i(), pic.d(), pic.signed(), false);
        BigDecimal r = CobolNumeric.fit(x, pic.i(), pic.d(), pic.signed(), true);

        // In every case ROUNDED is HALF_UP followed by the high-order and unsigned rules.
        BigDecimal half = x.setScale(pic.d(), RoundingMode.HALF_UP).remainder(BigDecimal.TEN.pow(pic.i()));
        if (!pic.signed()) {
            half = half.abs();
        }
        assertThat(r).isEqualByComparingTo(half);

        // When no high-order digit is lost, the two differ by zero or one unit in the last place.
        if (x.abs().compareTo(BigDecimal.TEN.pow(pic.i()).subtract(BigDecimal.ONE)) < 0) {
            BigDecimal unit = BigDecimal.ONE.movePointLeft(pic.d());
            assertThat(r.abs().subtract(t.abs()).abs()).isIn(BigDecimal.ZERO.setScale(pic.d()), unit);
        }
    }

    // P5 -------------------------------------------------------------------------------------------

    /** Feature: java-translator, Property 5: DISPLAY length and shape. */
    @Property
    void displayHasTheDeclaredShape(@ForAll("pics") Pic pic, @ForAll("values") BigDecimal x) {
        CobolNumeric n = new CobolNumeric(pic.i(), pic.d(), pic.signed());
        n.store(x);
        String shown = n.display();
        int expectedLength = pic.i() + pic.d() + (pic.d() > 0 ? 1 : 0) + (pic.signed() ? 1 : 0);
        assertThat(shown).hasSize(expectedLength);
        String regex = (pic.signed() ? "[+-]" : "") + "\\d{" + pic.i() + "}" + (pic.d() > 0 ? "\\.\\d{" + pic.d() + "}" : "");
        assertThat(shown).matches(regex);
        if (!pic.signed()) {
            assertThat(shown).doesNotContain("-", "+");
        }
        // The text read back as a number is the stored value.
        assertThat(new BigDecimal(shown.startsWith("+") ? shown.substring(1) : shown))
                .isEqualByComparingTo(n.value());
        assertThat(n.digits()).hasSize(pic.i());
    }

    // Size errors ----------------------------------------------------------------------------------

    /** A value next to the limit of a PIC, where rounding decides. */
    private static BigDecimal nearLimit(Pic pic, int units, int fourths) {
        BigDecimal unit = BigDecimal.ONE.movePointLeft(pic.d());
        return BigDecimal.TEN.pow(pic.i()).add(unit.multiply(BigDecimal.valueOf(units)))
                .add(unit.multiply(BigDecimal.valueOf(fourths)).multiply(new BigDecimal("0.25")));
    }

    /**
     * Feature: coverage-and-syntax, Property 5: tryStore refuses exactly the values whose rounded integer part exceeds
     * the PIC and then changes nothing; every other value is stored as by the string-based oracle.
     */
    @Property
    void tryStoreRefusesExactlyWhatDoesNotFit(@ForAll("pics") Pic pic, @ForAll("values") BigDecimal any,
            @ForAll("values") BigDecimal before, @ForAll boolean rounded, @ForAll boolean near,
            @ForAll @IntRange(min = -3, max = 3) int units, @ForAll @IntRange(min = -3, max = 3) int fourths,
            @ForAll boolean negative) {
        BigDecimal limit = nearLimit(pic, units, fourths);
        BigDecimal x = !near ? any : negative ? limit.negate() : limit;
        CobolNumeric n = new CobolNumeric(pic.i(), pic.d(), pic.signed(), before);
        String old = n.value().toPlainString();

        boolean stored = rounded ? n.tryStoreRounded(x) : n.tryStore(x);

        boolean overflows = ReferenceStore.overflows(x.toPlainString(), pic.i(), pic.d(), rounded);
        assertThat(stored).as("%s into %s, rounded %s", x.toPlainString(), pic, rounded).isEqualTo(!overflows);
        assertThat(n.value().toPlainString()).isEqualTo(overflows ? old
                : ReferenceStore.fit(x.toPlainString(), pic.i(), pic.d(), pic.signed(), rounded));
        Statistics.label("outcome").collect(stored ? "stored" : "size error", near ? "near the limit" : "any");
    }

    @Example
    void tryStoreMatchesTheProbes() {
        // S1, S1f
        CobolNumeric e = new CobolNumeric(1, 1, false, "1");
        assertThat(e.tryStoreRounded(new BigDecimal("9.96"))).isFalse();
        assertThat(e.display()).isEqualTo("1.0");
        assertThat(e.tryStoreRounded(new BigDecimal("9.94"))).isTrue();
        assertThat(e.display()).isEqualTo("9.9");
        assertThat(e.tryStore(new BigDecimal("9.99"))).isTrue();
        CobolNumeric unsigned = new CobolNumeric(2, 0, false);
        assertThat(unsigned.tryStore(new BigDecimal("-10"))).isTrue();
        assertThat(unsigned.display()).isEqualTo("10");
        assertThat(unsigned.tryStore(new BigDecimal("-190"))).isFalse();
        assertThat(unsigned.display()).isEqualTo("10");
        CobolNumeric fraction = new CobolNumeric(0, 2, true, "-.50");
        assertThat(fraction.tryStore(new BigDecimal("-1"))).isFalse();
        assertThat(fraction.tryStore(new BigDecimal("-.999"))).isTrue();
        assertThat(fraction.display()).isEqualTo("-.99");
    }
}
