package dev.seance.runtime;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * DISPLAY and ACCEPT on stdout and stdin, byte for byte like a GnuCOBOL program on Linux.
 *
 * <p>Both streams use ISO-8859-1, so each byte is one character. One stdin reader is shared by every
 * ACCEPT of the program. Generated programs are single threaded, so there is no locking.
 */
public final class CobolIO {

    private static InputStream in;
    private static OutputStream out;

    private CobolIO() {
    }

    /** Replaces the streams used by later calls. For tests and harnesses; generated code never calls it. */
    public static void bind(InputStream input, OutputStream output) {
        in = new BufferedInputStream(input);
        out = output;
    }

    public static void display(Object... operands) {
        write(text(operands) + "\n");
    }

    public static void displayNoAdvancing(Object... operands) {
        write(text(operands));
    }

    /** ACCEPT into a numeric field. */
    public static void acceptInto(CobolNumeric target) {
        Optional<String> line = readLine();
        if (line.isEmpty()) {
            target.store(BigDecimal.ZERO);
            return;
        }
        String text = line.get();
        int size = target.integerDigits() + target.decimalDigits();
        if (text.length() > size) {
            text = text.substring(0, size);
        }
        target.store(parseNumeric(text, target.integerDigits(), target.decimalDigits()).orElse(BigDecimal.ZERO));
    }

    /** ACCEPT into an alphanumeric field. */
    public static void acceptInto(CobolAlphanumeric target) {
        Optional<String> line = readLine();
        if (line.isEmpty()) {
            target.fill(' ');
        } else {
            target.store(line.get());
        }
    }

    /**
     * Numeric text as GnuCOBOL moves it into a field: an optional sign, then digits with at most one decimal point;
     * white space and commas are dropped. Anything else makes the text invalid, but only up to the character that
     * fills the last digit of the field: what follows is not read, so {@code 8cx} is 8 in {@code 9(5)} and invalid
     * in {@code 9(5)V9} (probe N19d).
     *
     * @return empty for invalid text and text without a digit
     */
    static Optional<BigDecimal> parseNumeric(String text, int integerDigits, int decimalDigits) {
        int from = 0;
        while (from < text.length() && isSpace(text.charAt(from))) {
            from++;
        }
        boolean negative = text.startsWith("-", from);
        if (negative || text.startsWith("+", from)) {
            from++;
        }
        // The digits in front of the point are counted first, whatever stands between them; they end at the point.
        int point = text.indexOf('.', from);
        int whole = (int) text.substring(from, point < 0 ? text.length() : point).chars().filter(CobolIO::isDigit).count();
        for (; whole > integerDigits; whole--) {
            while (!isDigit(text.charAt(from))) {
                from++;
            }
            from++;
        }
        int places = whole + decimalDigits;
        StringBuilder digits = new StringBuilder();
        boolean pointSeen = false;
        for (int k = from; k < text.length() && digits.length() < places; k++) {
            char c = text.charAt(k);
            if (isDigit(c)) {
                digits.append(c);
            } else if (c == '.' && !pointSeen) {
                pointSeen = true;
            } else if (c != ',' && !isSpace(c)) {
                return Optional.empty();
            }
        }
        if (digits.isEmpty()) {
            return Optional.empty();
        }
        BigDecimal value = new BigDecimal(new BigInteger(digits.toString()), digits.length() - whole);
        return Optional.of(negative ? value.negate() : value);
    }

    private static boolean isDigit(int c) {
        return c >= '0' && c <= '9';
    }

    /** C's isspace, without the line feed that ends the line. */
    private static boolean isSpace(char c) {
        return c == ' ' || c >= '\t' && c <= '\r';
    }

    private static String text(Object[] operands) {
        StringBuilder sb = new StringBuilder();
        for (Object o : operands) {
            switch (o) {
                case CobolNumeric n -> sb.append(n.display());
                case CobolAlphanumeric a -> sb.append(a.display());
                case String s -> sb.append(s);
                case null -> throw new IllegalArgumentException("null DISPLAY operand");
                default -> throw new IllegalArgumentException("unsupported DISPLAY operand: " + o.getClass());
            }
        }
        return sb.toString();
    }

    private static void write(String text) {
        try {
            OutputStream o = output();
            o.write(text.getBytes(StandardCharsets.ISO_8859_1));
            o.flush();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The next line without its {@code \n}; a {@code \r} before it stays (probe T9). Empty at end of file. */
    private static Optional<String> readLine() {
        try {
            InputStream i = input();
            ByteArrayOutputStream line = new ByteArrayOutputStream();
            int b = i.read();
            if (b < 0) {
                return Optional.empty();
            }
            while (b >= 0 && b != '\n') {
                line.write(b);
                b = i.read();
            }
            return Optional.of(line.toString(StandardCharsets.ISO_8859_1));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static InputStream input() {
        if (in == null) {
            in = new BufferedInputStream(System.in);
        }
        return in;
    }

    private static OutputStream output() {
        if (out == null) {
            out = System.out;
        }
        return out;
    }
}
