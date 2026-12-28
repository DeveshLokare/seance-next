package dev.seance.core.semantic;

import java.math.BigDecimal;
import java.math.BigInteger;

import dev.seance.core.ast.BinaryOp;
import dev.seance.core.ast.Expression;
import dev.seance.core.ast.NumberLiteral;

/**
 * Which parts of an expression GnuCOBOL 3.2.0 replaces by a literal while compiling (probe S19). It matters in three
 * places: a product with the literal 0 is 0 even when its other factor divides by zero, a power of a whole literal
 * wraps around in signed 64 bits (probe N18d), and so do sums and products of literals (probe S17).
 */
public final class ConstantFolding {

    private ConstantFolding() {
    }

    /**
     * The literal that GnuCOBOL puts in place of {@code e}, with its scale, or null when it computes {@code e} at run
     * time. ZERO and a minus sign written apart ({@code - 2}) are never folded. Sums and products are not wrapped
     * here; the Validator rejects those that would.
     */
    public static BigDecimal literal(Expression e) {
        if (e instanceof NumberLiteral n) {
            return n.value();
        }
        if (!(e instanceof BinaryOp b)) {
            return null;
        }
        BigDecimal left = literal(b.left());
        BigDecimal right = left == null ? null : literal(b.right());
        if (right == null) {
            // Only here is x * 0 the plain 0: a product of two literals keeps its decimals (0.5 * 0 is 0.0).
            return isTimesZero(b) ? BigDecimal.ZERO : null;
        }
        return switch (b.op()) {
            case ADD -> trimmed(left.add(right));
            case SUB -> trimmed(left.subtract(right));
            case MUL -> trimmed(left.multiply(right));
            case DIV -> quotient(left, right);
            case POW -> power(left, right);
        };
    }

    /** Whether {@code b} is {@code x * 0}; {@code 0 * x} and {@code x * 0.0} are computed like any product. */
    public static boolean isTimesZero(BinaryOp b) {
        if (b.op() != dev.seance.core.ast.BinOp.MUL) {
            return false;
        }
        BigDecimal right = literal(b.right());
        return right != null && right.signum() == 0 && right.scale() <= 0;
    }

    /**
     * Whether the literal has other decimals than the Java operation on the two operands gives: trailing zeros are
     * dropped, and a quotient has only the decimals it needs. The decimals of a later quotient depend on it.
     */
    public static boolean changesDecimals(BinaryOp b) {
        BigDecimal folded = literal(b);
        if (folded == null || isTimesZero(b)) {
            return false;
        }
        int left = literal(b.left()).scale();
        int right = literal(b.right()).scale();
        return switch (b.op()) {
            case ADD, SUB -> folded.scale() != Math.max(left, right);
            case MUL -> folded.scale() != left + right;
            case DIV, POW -> true;
        };
    }

    /** Without trailing zeros. A zero with two or more decimals is not folded at all. */
    private static BigDecimal trimmed(BigDecimal v) {
        if (v.scale() <= 0) {
            return v;
        }
        if (v.signum() == 0) {
            return v.scale() == 1 ? v : null;
        }
        BigDecimal stripped = v.stripTrailingZeros();
        return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
    }

    /** Only a quotient that needs no digit more than the dividend has is folded. */
    private static BigDecimal quotient(BigDecimal left, BigDecimal right) {
        if (right.signum() == 0) {
            return null;
        }
        if (left.signum() == 0) {
            return left.scale() <= 0 && right.scale() <= 0 ? BigDecimal.ZERO : null;
        }
        int scale = Math.max(left.scale(), right.scale());
        BigInteger[] qr = left.setScale(scale).unscaledValue().divideAndRemainder(right.unscaledValue());
        return qr[1].signum() == 0 ? trimmed(new BigDecimal(qr[0], scale - right.scale())) : null;
    }

    private static BigDecimal power(BigDecimal base, BigDecimal exponent) {
        boolean whole = base.scale() <= 0 && exponent.signum() >= 0 && exponent.stripTrailingZeros().scale() <= 0;
        if (!whole || base.toBigInteger().bitLength() > 63 || exponent.toBigInteger().bitLength() > 63) {
            return null;
        }
        return BigDecimal.valueOf(wrappedPower(base.longValueExact(), exponent.longValueExact()));
    }

    static long wrappedPower(long base, long exponent) {
        long result = 1;
        long b = base;
        for (long e = exponent; e > 0; e >>= 1) {
            if ((e & 1) == 1) {
                result *= b;
            }
            b *= b;
        }
        return result;
    }
}
