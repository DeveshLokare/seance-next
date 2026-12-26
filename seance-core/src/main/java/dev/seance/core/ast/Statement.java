package dev.seance.core.ast;

import java.util.List;

/**
 * A PROCEDURE DIVISION statement. {@link #line()}, {@link #column()} and {@link #statementText()} are
 * diagnostics only and are ignored by {@link AstEquality}.
 */
public sealed interface Statement
        permits Move, AddTo, AddGiving, SubtractFrom, SubtractGiving,
                MultiplyBy, MultiplyGiving, DivideInto, DivideIntoGiving,
                DivideByGiving, Compute, If, Perform, Display, Accept,
                StopRun, Goback, Continue, SetTrue, Evaluate, NextSentence, Sentence {

    /** Original_Line_Number of the first token of the statement. */
    int line();

    /** Original_Column of the first token of the statement. */
    int column();

    /** Statement_Text: source tokens joined by single spaces (header only for IF, EVALUATE and inline PERFORM). */
    String statementText();

    /** The statement lists inside this statement, in source order. */
    default List<List<Statement>> blocks() {
        return List.of();
    }
}
