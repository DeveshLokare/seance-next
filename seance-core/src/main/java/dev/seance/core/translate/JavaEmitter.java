package dev.seance.core.translate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import dev.seance.core.TranslationException;
import dev.seance.core.ast.Accept;
import dev.seance.core.ast.AddGiving;
import dev.seance.core.ast.AddTo;
import dev.seance.core.ast.AlphanumericPic;
import dev.seance.core.ast.And;
import dev.seance.core.ast.BinaryOp;
import dev.seance.core.ast.Compute;
import dev.seance.core.ast.Condition;
import dev.seance.core.ast.ConditionName;
import dev.seance.core.ast.ConditionNameTest;
import dev.seance.core.ast.Continue;
import dev.seance.core.ast.DataItem;
import dev.seance.core.ast.Display;
import dev.seance.core.ast.DisplayOperand;
import dev.seance.core.ast.DivideByGiving;
import dev.seance.core.ast.DivideInto;
import dev.seance.core.ast.DivideIntoGiving;
import dev.seance.core.ast.Evaluate;
import dev.seance.core.ast.EvaluateSubject;
import dev.seance.core.ast.Expression;
import dev.seance.core.ast.Figurative;
import dev.seance.core.ast.FigurativeOperand;
import dev.seance.core.ast.FigurativeValue;
import dev.seance.core.ast.Goback;
import dev.seance.core.ast.Identifier;
import dev.seance.core.ast.If;
import dev.seance.core.ast.Move;
import dev.seance.core.ast.MultiplyBy;
import dev.seance.core.ast.MultiplyGiving;
import dev.seance.core.ast.NextSentence;
import dev.seance.core.ast.NumberLiteral;
import dev.seance.core.ast.NumericPic;
import dev.seance.core.ast.NumericValue;
import dev.seance.core.ast.Operand;
import dev.seance.core.ast.Or;
import dev.seance.core.ast.Paragraph;
import dev.seance.core.ast.Perform;
import dev.seance.core.ast.PerformOnce;
import dev.seance.core.ast.PerformTimes;
import dev.seance.core.ast.PerformUntil;
import dev.seance.core.ast.PerformVarying;
import dev.seance.core.ast.Program;
import dev.seance.core.ast.RoundTarget;
import dev.seance.core.ast.Sentence;
import dev.seance.core.ast.SetTrue;
import dev.seance.core.ast.Statement;
import dev.seance.core.ast.StopRun;
import dev.seance.core.ast.StringLiteral;
import dev.seance.core.ast.StringValue;
import dev.seance.core.ast.SubtractFrom;
import dev.seance.core.ast.SubtractGiving;
import dev.seance.core.ast.TypedPic;
import dev.seance.core.ast.UnaryMinus;
import dev.seance.core.ast.Value;
import dev.seance.core.ast.WhenBranch;
import dev.seance.core.ast.WhenObject;
import dev.seance.core.ast.WhenPhrase;
import dev.seance.core.semantic.SymbolTable;

/**
 * Turns a validated {@link Program} into one readable Java 21 class that behaves like the GnuCOBOL
 * binary. Every store, display, compare and division rule lives in {@code seance-runtime}; the code
 * written here is plain control flow that can be read against the COBOL line by line.
 *
 * <p>One instance translates one program. After a failure, {@link #currentLine()} and
 * {@link #currentColumn()} give the statement that was being translated.
 */
public final class JavaEmitter {

    /** The generated source and the warnings found while writing it. */
    public record Result(String source, List<String> warnings) {
    }

    private JavaNames names;
    private Map<String, DataItem> items;
    private SymbolTable symbols;
    private SourceWriter w;
    private ExpressionEmitter expr;
    private List<String> warnings;
    private int currentLine = 1;
    private int currentColumn = 1;
    private final MethodSplitter splitter = new MethodSplitter();
    private final java.util.ArrayDeque<MethodSplitter.Helper> pending = new java.util.ArrayDeque<>();
    private final Map<String, Integer> parts = new HashMap<>();
    private String owner = "";
    private boolean dry;
    private SentenceFlow flow;
    /** The Java statement for a NEXT SENTENCE that has something to skip. */
    private String jump = BREAK_SENTENCE;
    private static final String BREAK_SENTENCE = "break sentence;";
    /** Locals of the method being written; the next method may use their names again. */
    private final List<String> methodLocals = new ArrayList<>();

    public int currentLine() {
        return currentLine;
    }

    public int currentColumn() {
        return currentColumn;
    }

    public Result emit(Program program, JavaNames javaNames) {
        this.names = javaNames;
        this.items = new HashMap<>();
        this.symbols = new SymbolTable(program);
        this.w = new SourceWriter();
        this.warnings = new ArrayList<>();
        this.currentLine = 1;
        this.currentColumn = 1;
        this.pending.clear();
        this.parts.clear();
        this.leafWeights.clear();
        this.owner = "";
        this.dry = false;
        this.flow = new SentenceFlow();
        this.jump = BREAK_SENTENCE;
        this.methodLocals.clear();
        for (DataItem item : program.workingStorage()) {
            index(item);
        }
        this.expr = new ExpressionEmitter(items, names, text -> convert(text, currentLine));

        w.line("import dev.seance.runtime.*;");
        w.blank();
        w.line("/**");
        w.line(" * Translated from COBOL program " + SourceWriter.comment(program.programId()) + " by Seance.");
        w.line(" */");
        w.open("public final class " + names.className());
        for (DataItem item : program.workingStorage()) {
            field(item);
        }
        w.blank();
        mainMethod();
        w.blank();
        runMethod(program);
        if (!program.leadingStatements().isEmpty()) {
            w.blank();
            w.line("/** Statements before the first paragraph. */");
            w.open("private void " + names.procedureStartMethod() + "()");
            owner = names.procedureStartMethod();
            block(program.leadingStatements());
            closeMethod();
            flushHelpers();
        }
        for (Paragraph p : program.paragraphs()) {
            w.blank();
            currentLine = Math.max(1, p.line());
            currentColumn = Math.max(1, p.column());
            w.line("// L" + p.line() + ": " + SourceWriter.comment(p.name()) + ".");
            w.open("private void " + names.method(p.name()) + "()");
            owner = names.method(p.name());
            block(p.statements());
            closeMethod();
            flushHelpers();
        }
        program.workingStorage().forEach(this::conditionMethods);
        w.close();
        return new Result(w.toString(), List.copyOf(warnings));
    }

    private void index(DataItem item) {
        items.put(item.name(), item);
        item.children().forEach(this::index);
    }

    // ------------------------------------------------------------------ class skeleton

    private void mainMethod() {
        w.open("public static void main(String[] args)");
        w.open("try");
        w.line("new " + names.className() + "().run();");
        w.closeAndOpen("catch (StopRun stop)");
        w.line("// STOP RUN or GOBACK ended the program.");
        w.close();
        w.close();
    }

    private void runMethod(Program program) {
        w.line("/** Runs the paragraphs in source order, as COBOL falls through from one to the next. */");
        w.open("private void run()");
        if (!program.leadingStatements().isEmpty()) {
            w.line(names.procedureStartMethod() + "();");
        }
        for (Paragraph p : program.paragraphs()) {
            w.line(names.method(p.name()) + "();");
        }
        w.close();
    }

    /** One method per level-88 name. */
    private void conditionMethods(DataItem item) {
        for (ConditionName c : item.conditionNames()) {
            currentLine = Math.max(1, c.line());
            currentColumn = Math.max(1, c.column());
            w.blank();
            w.line("// L" + c.line() + ": 88 " + SourceWriter.comment(c.name() + " VALUE " + valuesText(c)));
            w.open("private boolean " + names.condition(c.name()) + "()");
            conditionBody(c.test(item));
            w.close();
        }
        item.children().forEach(this::conditionMethods);
    }

    /** One line per value or end of a range; {@code &&} binds tighter than {@code ||}, as intended here. */
    private void conditionBody(Condition test) {
        List<String> lines = new ArrayList<>();
        conditionLines(test, "return ", lines);
        for (int k = 0; k < lines.size(); k++) {
            w.line(lines.get(k) + (k == lines.size() - 1 ? ";" : ""));
            if (k == 0) {
                w.indent();
                w.indent();
            }
        }
        w.dedent();
        w.dedent();
    }

    private void conditionLines(Condition c, String prefix, List<String> lines) {
        switch (c) {
            case Or o -> {
                conditionLines(o.left(), prefix, lines);
                conditionLines(o.right(), "|| ", lines);
            }
            case And a -> {
                conditionLines(a.left(), prefix, lines);
                conditionLines(a.right(), "&& ", lines);
            }
            default -> lines.add(prefix + expr.condition(c));
        }
    }

    private static String valuesText(ConditionName c) {
        return c.values().stream()
                .map(r -> valueText(r.low()) + r.high().map(high -> " THRU " + valueText(high)).orElse(""))
                .collect(Collectors.joining(" "));
    }

    // ------------------------------------------------------------------ data division

    private void field(DataItem item) {
        currentLine = Math.max(1, item.line());
        currentColumn = Math.max(1, item.column());
        if (item.isGroup()) {
            w.line("// L" + item.line() + ": " + String.format("%02d", item.level()) + " "
                    + SourceWriter.comment(shown(item)) + " (group)");
            item.children().forEach(this::field);
            return;
        }
        TypedPic pic = item.pic().orElseThrow();
        String comment = "// L" + item.line() + ": " + String.format("%02d", item.level()) + " "
                + SourceWriter.comment(shown(item)) + " PIC " + picText(pic)
                + item.value().map(v -> " VALUE " + SourceWriter.comment(valueText(v))).orElse("");
        w.line(comment);
        if (item.isFiller() && item.conditionNames().isEmpty()) {
            return; // nothing can refer to it
        }
        String type = pic instanceof NumericPic ? "CobolNumeric" : "CobolAlphanumeric";
        w.line("private final " + type + " " + names.field(item.name()) + " = " + initializer(item, pic) + ";");
    }

    private static String shown(DataItem item) {
        return item.isFiller() ? "FILLER" : item.name();
    }

    private String initializer(DataItem item, TypedPic pic) {
        return switch (pic) {
            case NumericPic n -> numericInitializer(item, n);
            case AlphanumericPic a -> alphanumericInitializer(item, a);
        };
    }

    private String numericInitializer(DataItem item, NumericPic n) {
        String base = n.intDigits() + ", " + n.decDigits() + ", " + n.signed();
        if (item.value().isPresent() && item.value().get() instanceof FigurativeValue f && f.kind() == Figurative.ALL) {
            // VALUE fills the item from the left, unlike MOVE (probe S14); the Validator allows only unsigned integers.
            String digits = f.all().repeat(n.intDigits() / f.all().length() + 1).substring(0, n.intDigits());
            return "new CobolNumeric(" + base + ", \"" + digits + "\")";
        }
        if (item.value().isEmpty() || item.value().get() instanceof FigurativeValue) {
            return "new CobolNumeric(" + base + ")";
        }
        BigDecimal v = ((NumericValue) item.value().get()).value();
        BigDecimal kept = v.setScale(n.decDigits(), RoundingMode.DOWN).remainder(BigDecimal.TEN.pow(n.intDigits()));
        if (!n.signed()) {
            kept = kept.abs();
        }
        if (kept.compareTo(v) != 0) {
            warnings.add("Line " + item.line() + ": VALUE " + v.toPlainString() + " of " + shown(item)
                    + " does not fit PIC " + picText(n) + "; GnuCOBOL keeps " + kept.toPlainString());
        }
        return "new CobolNumeric(" + base + ", \"" + v.toPlainString() + "\")";
    }

    private String alphanumericInitializer(DataItem item, AlphanumericPic a) {
        String length = String.valueOf(a.length());
        if (item.value().isEmpty()) {
            return "new CobolAlphanumeric(" + length + ")";
        }
        return switch (item.value().get()) {
            case FigurativeValue f when f.kind() == Figurative.SPACE -> "new CobolAlphanumeric(" + length + ")";
            case FigurativeValue f -> "new CobolAlphanumeric(" + length + ", " + ExpressionEmitter.repeated(
                    f.kind() == Figurative.ALL ? convert(f.all(), item.line()) : f.pattern(), a.length()) + ")";
            case StringValue s -> {
                String text = convert(s.value(), item.line());
                if (text.length() > a.length()) {
                    warnings.add("Line " + item.line() + ": VALUE '" + s.value() + "' of " + shown(item)
                            + " does not fit PIC " + picText(a) + "; GnuCOBOL keeps '" + text.substring(0, a.length()) + "'");
                }
                yield "new CobolAlphanumeric(" + length + ", " + SourceWriter.javaString(text) + ")";
            }
            case NumericValue nv -> throw new IllegalStateException("numeric VALUE on an alphanumeric item");
        };
    }
    private static String picText(TypedPic pic) {
        return switch (pic) {
            case NumericPic n -> (n.signed() ? "S" : "") + (n.intDigits() > 0 ? "9(" + n.intDigits() + ")" : "")
                    + (n.decDigits() > 0 ? "V9(" + n.decDigits() + ")" : "");
            case AlphanumericPic a -> "X(" + a.length() + ")";
        };
    }

    private static String valueText(Value v) {
        return switch (v) {
            case NumericValue n -> n.value().toPlainString();
            case StringValue s -> "'" + s.value().replace("'", "''") + "'";
            case FigurativeValue f -> f.kind() == Figurative.ALL ? "ALL '" + f.all().replace("'", "''") + "'"
                    : f.kind().cobol();
        };
    }

    // ------------------------------------------------------------------ literals

    /** Converts text to the ISO-8859-1 view GnuCOBOL's bytes have: non-ASCII text becomes its UTF-8 bytes. */
    private String convert(String text, int line) {
        if (SourceWriter.isAscii(text)) {
            return text;
        }
        warnings.add("Line " + line + ": a literal contains non-ASCII characters; they are written as their UTF-8 bytes");
        return SourceWriter.utf8AsLatin1(text);
    }

    private String literal(String text) {
        return SourceWriter.javaString(convert(text, currentLine));
    }

    // ------------------------------------------------------------------ statements

    private void closeMethod() {
        w.close();
        methodLocals.forEach(names.locals()::release);
        methodLocals.clear();
    }

    /**
     * Writes a statement list, without the statements that a NEXT SENTENCE always skips. A list too large for one JVM method is cut into consecutive chunks: the first
     * stays here, each later one becomes a helper method that is called in order (behaviour is unchanged,
     * because generated statements share no locals).
     */
    private void block(List<Statement> list) {
        List<Statement> statements = SentenceFlow.reachable(list);
        reachableBlock(statements);
        if (statements.size() < list.size()) {
            w.line("// L" + list.get(statements.size()).line() + ": never reached, because NEXT SENTENCE skips it.");
        }
    }

    private void reachableBlock(List<Statement> statements) {
        if (dry || splitter.fits(statements, this::weight)) {
            for (Statement s : statements) {
                statement(s);
            }
            return;
        }
        List<List<Statement>> chunks = splitter.chunks(statements, this::weight);
        for (int k = 0; k < chunks.size(); k++) {
            if (k == 0) {
                for (Statement s : chunks.get(0)) {
                    statement(s);
                }
            } else {
                callHelper(chunks.get(k));
            }
        }
    }

    /** Moves statements into a method of their own. A NEXT SENTENCE there makes it return true, and the caller jump. */
    private void callHelper(List<Statement> statements) {
        int part = parts.merge(owner, 1, Integer::sum) + 1;
        String name = names.freshMethod(owner + "Part" + part);
        boolean jumps = flow.needsJump(statements);
        pending.add(new MethodSplitter.Helper(name, statements, jumps));
        if (jumps && !flow.neverCompletes(statements)) {
            w.open("if (" + name + "())");
            w.line(jump);
            w.close();
            return;
        }
        w.line(name + "();");
        if (jumps) {
            w.line(jump);
        }
    }

    private void flushHelpers() {
        while (!pending.isEmpty()) {
            MethodSplitter.Helper helper = pending.removeFirst();
            w.blank();
            w.line("/** Continues " + owner + ", which was too large for one JVM method."
                    + (helper.jumps() ? " Returns true after NEXT SENTENCE." : "") + " */");
            w.open("private " + (helper.jumps() ? "boolean " : "void ") + helper.name() + "()");
            jump = helper.jumps() ? "return true;" : BREAK_SENTENCE;
            block(helper.statements());
            if (helper.jumps() && !flow.neverCompletes(helper.statements())) {
                w.line("return false;");
            }
            closeMethod();
        }
        jump = BREAK_SENTENCE;
    }

    /** The estimated size of a statement in generated characters; nested lists count at most one method. */
    private long weight(Statement s) {
        return switch (s) {
            case If i -> 120 + 6L * i.statementText().length() + capped(i.thenBranch()) + capped(i.elseBranch());
            case Perform p when !p.inlineBody().isEmpty() ->
                    160 + 6L * p.statementText().length() + capped(p.inlineBody());
            case Evaluate e -> evaluateHeaderWeight(e) + Math.min(branchesWeight(e), MethodSplitter.LIMIT);
            case Sentence x -> 60 + capped(x.statements());
            default -> leafWeight(s);
        };
    }

    private long capped(List<Statement> list) {
        long sum = 0;
        for (Statement s : list) {
            sum += weight(s);
            if (sum >= MethodSplitter.LIMIT) {
                return MethodSplitter.LIMIT;
            }
        }
        return sum;
    }

    private long branchesWeight(Evaluate e) {
        return e.branches().stream().mapToLong(b -> capped(b.statements())).sum();
    }

    private final Map<Statement, Long> leafWeights = new java.util.IdentityHashMap<>();

    /** A chain of tests cannot be cut, so it has to fit into one method. */
    private long evaluateHeaderWeight(Evaluate e) {
        return measured(e, 2 * MethodSplitter.LIMIT, () -> evaluateStatement(e, false));
    }

    private long leafWeight(Statement s) {
        return measured(s, MethodSplitter.LIMIT, () -> statement(s));
    }

    /** Renders a statement, without its nested lists, into a scratch writer and measures it. */
    private long measured(Statement s, long limit, Runnable render) {
        Long known = leafWeights.get(s);
        if (known != null) {
            return known;
        }
        SourceWriter saved = w;
        List<String> savedWarnings = warnings;
        int line = currentLine;
        int column = currentColumn;
        boolean savedDry = dry;
        w = new SourceWriter();
        warnings = new ArrayList<>();
        dry = true;
        long size;
        try {
            render.run();
            size = w.toString().length();
            currentLine = line;
            currentColumn = column;
        } finally {
            // On failure the position stays on the statement that failed, for the error report.
            w = saved;
            warnings = savedWarnings;
            dry = savedDry;
        }
        if (size > limit) {
            throw new TranslationException("Statement too large to translate (about " + size
                    + " characters of Java; one method holds at most " + limit + "): "
                    + abbreviate(s.statementText()), Math.max(1, s.line()), Math.max(1, s.column()));
        }
        leafWeights.put(s, size);
        return size;
    }

    private static String abbreviate(String text) {
        return text.length() <= 60 ? text : text.substring(0, 57) + "...";
    }

    private void statement(Statement s) {
        if (s instanceof Sentence sentence) {
            sentence(sentence);
            return;
        }
        currentLine = Math.max(1, s.line());
        currentColumn = Math.max(1, s.column());
        w.line("// L" + s.line() + ": " + SourceWriter.comment(s.statementText()));
        switch (s) {
            case Move m -> move(m);
            case Display d -> display(d);
            case Accept a -> w.line("CobolIO.acceptInto(" + names.field(a.target().name()) + ");");
            case AddTo a -> addTo(a);
            case AddGiving a -> store(a.giving(), sum(a.addends()), false);
            case SubtractFrom sf -> store(sf.target(),
                    field(sf.target()) + ".value().subtract(" + sum(sf.subtrahends()) + ")", false);
            case SubtractGiving sg -> store(sg.giving(),
                    expr.number(sg.minuend()) + ".subtract(" + sum(sg.subtrahends()) + ")", false);
            case MultiplyBy mb -> store(mb.target(),
                    expr.number(mb.multiplier()) + ".multiply(" + field(mb.target()) + ".value())", false);
            case MultiplyGiving mg -> store(mg.giving(),
                    expr.number(mg.a()) + ".multiply(" + expr.number(mg.b()) + ")", false);
            case DivideInto d -> store(d.target(),
                    "CobolMath.divide(" + field(d.target()) + ".value(), " + expr.number(d.divisor()) + ")",
                    !ExpressionEmitter.isNonZeroLiteral(d.divisor()));
            case DivideIntoGiving d -> store(d.giving(),
                    "CobolMath.divide(" + expr.number(d.dividend()) + ", " + expr.number(d.divisor()) + ")",
                    !ExpressionEmitter.isNonZeroLiteral(d.divisor()));
            case DivideByGiving d -> store(d.giving(),
                    "CobolMath.divide(" + expr.number(d.dividend()) + ", " + expr.number(d.divisor()) + ")",
                    !ExpressionEmitter.isNonZeroLiteral(d.divisor()));
            case Compute c -> store(new RoundTarget(c.target().name(), c.rounded()), expr.number(c.expr()),
                    ExpressionEmitter.hasUnsafeDivision(c.expr()));
            case If i -> ifStatement(i);
            case Perform p -> perform(p);
            case Evaluate e -> evaluateStatement(e, true);
            case NextSentence n -> {
                if (!flow.isAtEnd(n)) {
                    w.line(jump);
                }
            }
            case Sentence x -> throw new IllegalStateException("handled above");
            case StopRun stop -> w.line("StopRun.raise();");
            case Goback g -> w.line("StopRun.raise();");
            case SetTrue set -> {
                for (Identifier id : set.names()) {
                    SymbolTable.ConditionEntry entry = symbols.condition(id.name()).orElseThrow();
                    moveTo(entry.item().name(), entry.condition().settingValue());
                }
            }
            case Continue c -> {
                // CONTINUE does nothing: only the comment above is written.
            }
        }
    }

    private String field(RoundTarget t) {
        return names.field(t.name());
    }

    /** {@code target.store(value);}, wrapped in the size-error handler when the value divides by a maybe-zero. */
    private void store(RoundTarget target, String value, boolean guarded) {
        String call = field(target) + (target.rounded() ? ".storeRounded(" : ".store(") + value + ");";
        if (!guarded) {
            w.line(call);
            return;
        }
        w.open("try");
        w.line(call);
        w.closeAndOpen("catch (SizeError ignored)");
        w.line("// Division by zero: " + SourceWriter.comment(target.name()) + " keeps its value, as in GnuCOBOL.");
        w.close();
    }

    /** The sum of sending operands: {@code a.add(b).add(c)}. */
    private String sum(List<Operand> operands) {
        StringBuilder sb = new StringBuilder(expr.number(operands.get(0)));
        for (int k = 1; k < operands.size(); k++) {
            sb.append(".add(").append(expr.number(operands.get(k))).append(')');
        }
        return sb.toString();
    }

    /**
     * {@code ADD a b TO c d}: for each receiving field in order the addends are read again and summed
     * before they are added (probes N6 and N6b), so {@code ADD P TO P Q} adds the new P to Q.
     */
    private void addTo(AddTo a) {
        for (RoundTarget t : a.targets()) {
            store(t, field(t) + ".value().add(" + sum(a.addends()) + ")", false);
        }
    }

    private void move(Move m) {
        for (Identifier target : m.targets()) {
            moveTo(target.name(), m.source());
        }
    }

    private void moveTo(String target, DisplayOperand source) {
        String t = names.field(target);
        switch (items.get(target).pic().orElseThrow()) {
            case NumericPic n -> w.line(t + ".store(" + moveToNumeric(source, n) + ");");
            case AlphanumericPic a -> w.line(moveToAlphanumeric(t, a, source));
        }
    }

    /**
     * The digits that {@code ALL literal} puts into a numeric item: GnuCOBOL repeats the literal to 38 digits and
     * stores that whole number, so decimals become zero (probe S14).
     */
    private static String allDigits(String all, NumericPic n) {
        String digits = all.repeat(38 / all.length() + 1).substring(0, 38);
        return n.intDigits() == 0 ? "0" : digits.substring(38 - n.intDigits());
    }

    private String moveToNumeric(DisplayOperand source, NumericPic target) {
        return switch (source) {
            case Identifier id -> names.field(id.name()) + ".value()";
            case NumberLiteral n -> expr.decimal(n.value());
            case FigurativeOperand f when f.kind() == Figurative.ZERO -> "CobolMath.ZERO";
            case FigurativeOperand f when f.kind() == Figurative.ALL ->
                    "CobolMath.decimal(\"" + allDigits(f.all(), target) + "\")";
            case FigurativeOperand f -> throw new IllegalStateException("MOVE " + f.kind() + " to a numeric item");
            case StringLiteral s -> throw new IllegalStateException("MOVE of an alphanumeric literal to a numeric item");
        };
    }

    private String moveToAlphanumeric(String target, AlphanumericPic pic, DisplayOperand source) {
        return switch (source) {
            case Identifier id -> {
                boolean numeric = items.get(id.name()).pic().orElseThrow() instanceof NumericPic;
                yield target + ".store(" + names.field(id.name()) + (numeric ? ".digits()" : ".value()") + ");";
            }
            case NumberLiteral n -> target + ".store(" + SourceWriter.javaString(n.text().replaceAll("[^0-9]", "")) + ");";
            case StringLiteral s -> target + ".store(" + literal(s.value()) + ");";
            case FigurativeOperand f when f.kind() == Figurative.ZERO -> target + ".fill('0');";
            case FigurativeOperand f when f.kind() == Figurative.SPACE -> target + ".fill(' ');";
            case FigurativeOperand f ->
                    target + ".store(" + ExpressionEmitter.repeated(expr.pattern(f), pic.length()) + ");";
        };
    }

    private void display(Display d) {
        List<String> operands = new ArrayList<>();
        for (DisplayOperand o : d.operands()) {
            operands.add(switch (o) {
                case Identifier id -> names.field(id.name());
                case NumberLiteral n -> SourceWriter.javaString(n.text());
                // GnuCOBOL turns a zero-length literal into a single space (probe N26).
                case StringLiteral s -> literal(s.value().isEmpty() ? " " : s.value());
                case FigurativeOperand f -> SourceWriter.javaString(expr.pattern(f));
            });
        }
        w.line("CobolIO." + (d.noAdvancing() ? "displayNoAdvancing" : "display") + "(" + String.join(", ", operands) + ");");
    }

    // ------------------------------------------------------------------ conditions and control flow

    /** A condition as Java text. The Validator has rejected every division by anything but a non-zero literal. */
    private String condition(Condition c) {
        return expr.condition(c);
    }

    private void ifStatement(If i) {
        w.open("if (" + condition(i.condition()) + ")");
        block(i.thenBranch());
        if (!i.elseBranch().isEmpty()) {
            w.closeAndOpen("else");
            block(i.elseBranch());
        }
        w.close();
    }

    /** A sentence with a NEXT SENTENCE: a labelled block, unless every jump is already at its end. */
    private void sentence(Sentence s) {
        flow.enter(s);
        if (!flow.needsJump(s.statements())) {
            block(s.statements());
            return;
        }
        String outer = jump;
        jump = BREAK_SENTENCE;
        w.open("sentence:");
        block(s.statements());
        w.close();
        jump = outer;
    }

    /**
     * {@code if / else if / else} in the order of the WHEN phrases. A subject that has to be computed is computed once,
     * into a local variable.
     *
     * @param complete false to write only the tests and comments, to measure them
     */
    private void evaluateStatement(Evaluate e, boolean complete) {
        List<SentenceFlow.Arm> arms = SentenceFlow.arms(e);
        List<Object> bound = new ArrayList<>();
        List<String> locals = new ArrayList<>();
        for (int i = 0; i < e.subjects().size(); i++) {
            Object node = computed(e, i);
            if (node == null) {
                continue;
            }
            String local = names.locals().temporary("subject");
            locals.add(local);
            if (node instanceof Condition c) {
                w.condition("boolean " + local + " = ", List.of(condition(c)), ";");
            } else {
                w.line("var " + local + " = " + expr.number((Expression) node) + ";");
            }
            expr.bind(node, local);
            bound.add(node);
        }
        boolean separate = complete && !dry && branchesWeight(e) > MethodSplitter.LIMIT;
        for (int k = 0; k < arms.size(); k++) {
            SentenceFlow.Arm arm = arms.get(k);
            boolean opened = k > 0 || !arm.always();
            if (opened) {
                openArm(arm, k == 0);
            }
            whenComments(arm.branch());
            if (complete && separate && capped(arm.branch().statements()) > SMALL_BRANCH) {
                callHelper(arm.branch().statements());
            } else if (complete) {
                block(arm.branch().statements());
            }
            if (opened && k == arms.size() - 1) {
                w.close();
            }
        }
        if (arms.size() < e.branches().size()) {
            w.line("// L" + e.branches().get(arms.size()).line() + ": never reached, because the WHEN before it"
                    + " always matches.");
        }
        bound.forEach(expr::unbind);
        if (complete && !dry) {
            methodLocals.addAll(locals);
        } else {
            locals.forEach(names.locals()::release);
        }
    }

    /** A branch up to this size stays in the method of its EVALUATE when the large ones move out. */
    private static final long SMALL_BRANCH = 200;

    /** The expression or condition of subject {@code i} when it needs a local variable, else null. */
    private static Object computed(Evaluate e, int i) {
        boolean used = e.branches().stream().flatMap(b -> b.phrases().stream())
                .anyMatch(p -> !(p.objects().get(i) instanceof WhenObject.Any));
        return switch (e.subjects().get(i)) {
            case EvaluateSubject.Of s when used && (s.value() instanceof BinaryOp || s.value() instanceof UnaryMinus) ->
                    s.value();
            case EvaluateSubject.Test s when used && !(s.condition() instanceof ConditionNameTest) -> s.condition();
            default -> null;
        };
    }

    private void openArm(SentenceFlow.Arm arm, boolean first) {
        if (arm.always()) {
            w.closeAndOpen("else");
            return;
        }
        List<String> phrases = arm.tests().stream().map(tests -> tests.size() == 1 ? expr.condition(tests.get(0))
                : tests.stream().map(expr::operandOfAnd).collect(Collectors.joining(" && "))).toList();
        if (!first) {
            w.dedent();
        }
        w.condition(first ? "if (" : "} else if (", phrases.isEmpty() ? List.of("false") : phrases, ") {");
        w.indent();
    }

    private void whenComments(WhenBranch b) {
        if (b.isOther()) {
            w.line("// L" + b.line() + ": WHEN OTHER");
        }
        for (WhenPhrase p : b.phrases()) {
            w.line("// L" + p.line() + ": " + SourceWriter.comment(p.text()));
        }
    }

    private void perform(Perform p) {
        switch (p.kind()) {
            case PerformOnce once -> performBody(p);
            case PerformTimes times -> {
                String counter = names.locals().counter();
                switch (times.count()) {
                    case NumberLiteral n -> {
                        long count = n.value().signum() <= 0 ? 0 : n.value().setScale(0, RoundingMode.DOWN).longValue();
                        String type = count <= Integer.MAX_VALUE ? "int" : "long";
                        String suffix = count <= Integer.MAX_VALUE ? "" : "L";
                        w.open("for (" + type + " " + counter + " = 0; " + counter + " < " + count + suffix + "; "
                                + counter + "++)");
                    }
                    case Identifier id -> {
                        String limit = names.locals().limit(counter);
                        w.open("for (long " + counter + " = 0, " + limit + " = CobolMath.timesCount("
                                + names.field(id.name()) + ".value()); " + counter + " < " + limit + "; " + counter + "++)");
                    }
                }
                performBody(p);
                w.close();
                names.locals().release(counter);
            }
            case PerformUntil until -> {
                w.open("while (!(" + condition(until.until()) + "))");
                performBody(p);
                w.close();
            }
            case PerformVarying v -> {
                String control = names.field(v.control().name());
                w.line(control + ".store(" + expr.number(v.from()) + ");");
                w.open("while (!(" + condition(v.until()) + "))");
                performBody(p);
                if (flow.neverCompletes(p.inlineBody())) {
                    w.close();
                    return;
                }
                w.line(control + ".store(" + control + ".value().add(" + expr.number(v.by()) + "));");
                w.close();
            }
        }
    }

    private void performBody(Perform p) {
        if (p.paragraph().isPresent()) {
            w.line(names.method(p.paragraph().get().name()) + "();");
        } else {
            block(p.inlineBody());
        }
    }
}
