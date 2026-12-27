package dev.seance.runtime;

/**
 * Independent oracle for {@link CobolNumeric#fit}: it works on the decimal digit string only (no
 * BigDecimal arithmetic, no CobolNumeric code) and returns the canonical plain text of the stored value
 * (sign only when negative, exactly {@code d} decimals, no leading zeros beyond one).
 */
final class ReferenceStore {

    private ReferenceStore() {
    }

    /** @param plain decimal text as produced by {@code BigDecimal.toPlainString()} */
    static String fit(String plain, int i, int d, boolean signed, boolean rounded) {
        boolean negative = plain.startsWith("-");
        String body = negative ? plain.substring(1) : plain;
        int dot = body.indexOf('.');
        String intPart = dot < 0 ? body : body.substring(0, dot);
        String fracPart = dot < 0 ? "" : body.substring(dot + 1);

        // Digits of the integer part followed by the fraction padded or cut to d digits.
        boolean roundUp = false;
        if (fracPart.length() > d && rounded) {
            roundUp = fracPart.charAt(d) >= '5';
        }
        String frac = fracPart.length() >= d ? fracPart.substring(0, d) : fracPart + "0".repeat(d - fracPart.length());
        char[] digits = (intPart + frac).toCharArray();
        if (roundUp) {
            int k = digits.length - 1;
            while (k >= 0) {
                if (digits[k] == '9') {
                    digits[k] = '0';
                    k--;
                } else {
                    digits[k]++;
                    break;
                }
            }
            if (k < 0) {
                digits = ("1" + new String(digits)).toCharArray();
            }
        }
        String all = new String(digits);
        // Keep the low-order i integer digits and the d decimals.
        int intLen = all.length() - d;
        String keptInt = intLen > i ? all.substring(intLen - i, intLen) : all.substring(0, intLen);
        String keptFrac = all.substring(intLen);
        boolean allZero = (keptInt + keptFrac).chars().allMatch(c -> c == '0');
        String intText = keptInt.replaceFirst("^0+(?=.)", "");
        if (intText.isEmpty()) {
            intText = "0";
        }
        String text = intText + (d > 0 ? "." + keptFrac : "");
        return negative && signed && !allZero ? "-" + text : text;
    }

    /**
     * Whether a store with a size-error phrase refuses the value: some digit other than 0 is left of the {@code i}
     * integer digits, after rounding. Works on the digit string like {@link #fit}, with room for every digit.
     */
    static boolean overflows(String plain, int i, int d, boolean rounded) {
        String all = fit(plain, plain.length() + 1, d, false, rounded);
        String integer = d > 0 ? all.substring(0, all.indexOf('.')) : all;
        return integer.length() > i && !integer.substring(0, integer.length() - i).chars().allMatch(c -> c == '0');
    }
}
