package dev.seance.core.translate;

import java.math.BigDecimal;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.UnaryOperator;

import dev.seance.core.ast.AlphanumericPic;
import dev.seance.core.ast.And;
import dev.seance.core.ast.BinaryOp;
import dev.seance.core.ast.Condition;
import dev.seance.core.ast.ConditionNameTest;
import dev.seance.core.ast.DataItem;
import dev.seance.core.ast.Expression;
import dev.seance.core.ast.Figurative;
import dev.seance.core.ast.FigurativeOperand;
import dev.seance.core.ast.Identifier;
import dev.seance.core.ast.Not;
import dev.seance.core.ast.NumberLiteral;
import dev.seance.core.ast.Operand;
import dev.seance.core.ast.Or;
import dev.seance.core.ast.Relational;
import dev.seance.core.ast.SignCondition;
import dev.seance.core.ast.StringLiteral;
import dev.seance.core.ast.UnaryMinus;

/**
 * Turns expressions and conditions into Java expression text. Every numeric value is a method-call chain
 * on {@code BigDecimal}, so the grouping of the COBOL expression carries over without extra parentheses.
 */
final class ExpressionEmitter {

    private final Map<String, DataItem> items;
    private final JavaNames names;
    private final UnaryOperator<String> convert;
    /** Expressions and conditions whose value a local variable holds, by identity. */
    private final Map<Object, String> locals = new IdentityHashMap<>();

    /**
     * @param convert turns COBOL literal text into one character per byte
     */
    ExpressionEmitter(Map<String, DataItem> items, JavaNames names, UnaryOperator<String> convert) {
        this.items = items;
        this.names = names;
        this.convert = convert;
    }

    /** From now on {@code node}, this very instance, is written as {@code local}. */
    void bind(Object node, String local) {
        locals.put(node, local);
    }

    void unbind(Object node) {
        locals.remove(node);
    }

    // ------------------------------------------------------------------ numeric expressions

    String number(Operand o) {
        return switch (o) {
            case Identifier id -> field(id) + ".value()";
            case NumberLiteral n -> decimal(n.value());
        };
    }

    String number(Expression e) {
        String local = locals.get(e);
        if (local != null) {
            return local;
        }
        return switch (e) {
            case NumberLiteral n -> decimal(n.value());
            case Identifier id -> field(id) + ".value()";
            case FigurativeOperand f when f.kind() == Figurative.ZERO -> "CobolMath.ZERO";
            case FigurativeOperand f -> throw new IllegalStateException(f.kind() + " in an arithmetic expression");
            case StringLiteral s -> throw new IllegalStateException("alphanumeric literal in an arithmetic expression");
            case UnaryMinus u -> number(u.operand()) + ".negate()";
            case BinaryOp b -> binary(b);
        };
    }

    String decimal(BigDecimal v) {
        return "CobolMath.decimal(\"" + v.toPlainString() + "\")";
    }

    private String binary(BinaryOp b) {
        return switch (b.op()) {
            case ADD -> number(b.left()) + ".add(" + number(b.right()) + ")";
            case SUB -> number(b.left()) + ".subtract(" + number(b.right()) + ")";
            case MUL -> number(b.left()) + ".multiply(" + number(b.right()) + ")";
            case DIV -> "CobolMath.divide(" + number(b.left()) + ", " + number(b.right()) + ")";
            case POW -> power(b);
        };
    }

    /**
     * {@code a ** n}. GnuCOBOL folds a power of integer literals at compile time in signed 64-bit
     * arithmetic that wraps (probes N18d, N18e); everything else is exact.
     */
    private String power(BinaryOp b) {
        BigDecimal exponent = ((NumberLiteral) b.right()).value();
        long n;
        try {
            n = exponent.toBigIntegerExact().longValueExact();
        } catch (ArithmeticException e) {
            throw new IllegalStateException("exponent is not a small non-negative integer: " + exponent, e);
        }
        Long base = constantInteger(b.left());
        if (base != null) {
            return decimal(BigDecimal.valueOf(wrappedPower(base, n)));
        }
        return "CobolMath.power(" + number(b.left()) + ", " + n + "L)";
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

    /** The value of an expression built only from integer literals with + - * (wrapping), else null. */
    static Long constantInteger(Expression e) {
        return switch (e) {
            case NumberLiteral n -> n.value().scale() <= 0 && n.value().precision() <= 18
                    ? Long.valueOf(n.value().longValueExact()) : null;
            case UnaryMinus u -> {
                Long v = constantInteger(u.operand());
                yield v == null ? null : Long.valueOf(-v);
            }
            case BinaryOp b -> {
                Long l = constantInteger(b.left());
                Long r = l == null ? null : constantInteger(b.right());
                if (l == null || r == null) {
                    yield null;
                }
                yield switch (b.op()) {
                    case ADD -> Long.valueOf(l + r);
                    case SUB -> Long.valueOf(l - r);
                    case MUL -> Long.valueOf(l * r);
                    case DIV, POW -> null;
                };
            }
            default -> null;
        };
    }

    // ------------------------------------------------------------------ division by zero

    /** True when the expression divides by anything other than a non-zero literal. */
    static boolean hasUnsafeDivision(Expression e) {
        return switch (e) {
            case BinaryOp b -> (b.op() == dev.seance.core.ast.BinOp.DIV && !isNonZeroLiteral(b.right()))
                    || hasUnsafeDivision(b.left()) || hasUnsafeDivision(b.right());
            case UnaryMinus u -> hasUnsafeDivision(u.operand());
            default -> false;
        };
    }

    static boolean isNonZeroLiteral(Expression e) {
        return e instanceof NumberLiteral n && n.value().signum() != 0;
    }

    static boolean isNonZeroLiteral(Operand o) {
        return o instanceof NumberLiteral n && n.value().signum() != 0;
    }

    // ------------------------------------------------------------------ conditions

    String condition(Condition c) {
        String local = locals.get(c);
        if (local != null) {
            return local;
        }
        return switch (c) {
            case Relational r -> relational(r);
            case SignCondition s -> sign(s);
            case ConditionNameTest t -> names.condition(t.name().name()) + "()";
            case Not n when n.inner() instanceof ConditionNameTest || locals.containsKey(n.inner()) -> "!" + condition(n.inner());
            case Not n -> "!(" + condition(n.inner()) + ")";
            case And a -> operandOfAnd(a.left()) + " && " + operandOfAnd(a.right());
            case Or o -> condition(o.left()) + " || " + condition(o.right());
        };
    }

    String operandOfAnd(Condition c) {
        return c instanceof Or && !locals.containsKey(c) ? "(" + condition(c) + ")" : condition(c);
    }

    private String sign(SignCondition s) {
        String value = number(s.operand()) + ".signum()";
        String test = switch (s.sign()) {
            case POSITIVE -> s.negated() ? " <= 0" : " > 0";
            case NEGATIVE -> s.negated() ? " >= 0" : " < 0";
            case ZERO -> s.negated() ? " != 0" : " == 0";
        };
        return value + test;
    }

    private String relational(Relational r) {
        String op = switch (r.op()) {
            case EQ -> " == 0";
            case NE -> " != 0";
            case GT -> " > 0";
            case LT -> " < 0";
            case GE -> " >= 0";
            case LE -> " <= 0";
        };
        if (isAlphanumeric(r.left()) || isAlphanumeric(r.right())) {
            String left = text(r.left(), r.right());
            String right = text(r.right(), r.left());
            return "CobolAlphanumeric.compare(" + left + ", " + right + ")" + op;
        }
        return number(r.left()) + ".compareTo(" + number(r.right()) + ")" + op;
    }

    private boolean isAlphanumeric(Expression e) {
        return switch (e) {
            case StringLiteral s -> true;
            case FigurativeOperand f -> f.kind() != Figurative.ZERO;
            case Identifier id -> items.get(id.name()).pic().orElseThrow() instanceof AlphanumericPic;
            default -> false;
        };
    }

    /**
     * An alphanumeric operand of a comparison. ZERO takes the length of the other operand (probe N11:
     * {@code '000' = ZERO} is true, spaces {@code = ZERO} is false).
     */
    private String text(Expression e, Expression other) {
        return switch (e) {
            case Identifier id -> field(id) + ".value()";
            case StringLiteral s -> SourceWriter.javaString(convert.apply(s.value()));
            case FigurativeOperand f when f.kind() == Figurative.SPACE -> "\" \"";
            case FigurativeOperand f -> repeated(pattern(f), length(other));
            default -> throw new IllegalStateException("not an alphanumeric operand: " + e);
        };
    }

    private int length(Expression e) {
        return switch (e) {
            case Identifier id -> items.get(id.name()).pic().orElseThrow() instanceof AlphanumericPic a ? a.length() : 1;
            case StringLiteral s -> Math.max(1, s.value().length());
            default -> 1;
        };
    }

    /** The bytes that a figurative constant repeats. */
    String pattern(FigurativeOperand f) {
        return f.kind() == Figurative.ALL ? convert.apply(f.pattern()) : f.pattern();
    }

    /** Java text for {@code pattern} repeated and cut to {@code n} characters. */
    static String repeated(String pattern, int n) {
        int times = (n + pattern.length() - 1) / pattern.length();
        if (n <= 40) {
            return SourceWriter.javaString(pattern.repeat(times).substring(0, n));
        }
        return SourceWriter.javaString(pattern) + ".repeat(" + times + ")"
                + (n % pattern.length() == 0 ? "" : ".substring(0, " + n + ")");
    }

    private String field(Identifier id) {
        return names.field(id.name());
    }
}
