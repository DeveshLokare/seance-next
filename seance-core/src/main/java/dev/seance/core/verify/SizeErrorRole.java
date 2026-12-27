package dev.seance.core.verify;

/** What an item does in an arithmetic statement with ON SIZE ERROR or NOT ON SIZE ERROR. */
public enum SizeErrorRole {
    /** It is read or receives a result: a large value makes the result too large. */
    OPERAND,
    /** It is part of a divisor: zero is a size error. */
    DIVISOR
}
