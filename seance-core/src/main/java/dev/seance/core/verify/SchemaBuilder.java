package dev.seance.core.verify;

import dev.seance.core.ast.Accept;
import dev.seance.core.ast.AddGiving;
import dev.seance.core.ast.AddTo;
import dev.seance.core.ast.AlphanumericPic;
import dev.seance.core.ast.And;
import dev.seance.core.ast.Arithmetic;
import dev.seance.core.ast.BinOp;
import dev.seance.core.ast.BinaryOp;
import dev.seance.core.ast.Compute;
import dev.seance.core.ast.Condition;
import dev.seance.core.ast.ConditionNameTest;
import dev.seance.core.ast.DataItem;
import dev.seance.core.ast.DivideByGiving;
import dev.seance.core.ast.DivideInto;
import dev.seance.core.ast.DivideIntoGiving;
import dev.seance.core.ast.Evaluate;
import dev.seance.core.ast.Expression;
import dev.seance.core.ast.Identifier;
import dev.seance.core.ast.If;
import dev.seance.core.ast.MultiplyBy;
import dev.seance.core.ast.MultiplyGiving;
import dev.seance.core.ast.Not;
import dev.seance.core.ast.NumberLiteral;
import dev.seance.core.ast.NumericPic;
import dev.seance.core.ast.Operand;
import dev.seance.core.ast.Or;
import dev.seance.core.ast.Paragraph;
import dev.seance.core.ast.Perform;
import dev.seance.core.ast.PerformUntil;
import dev.seance.core.ast.PerformVarying;
import dev.seance.core.ast.Program;
import dev.seance.core.ast.RelOp;
import dev.seance.core.ast.Relational;
import dev.seance.core.ast.RoundTarget;
import dev.seance.core.ast.SignCondition;
import dev.seance.core.ast.Statement;
import dev.seance.core.ast.StringLiteral;
import dev.seance.core.ast.SubtractFrom;
import dev.seance.core.ast.SubtractGiving;
import dev.seance.core.ast.TypedPic;
import dev.seance.core.ast.UnaryMinus;
import dev.seance.core.semantic.SymbolTable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Walks a validated program in source order (leading statements, then each paragraph; an IF's then-branch
 * before its else-branch; the branches of an EVALUATE in order; an inline PERFORM body in place) and records one {@link SchemaEntry} per ACCEPT.
 */
final class SchemaBuilder {

    /** The numeric constants of one program that are used for every target. */
    static final int MAX_CONSTANTS = 64;
    /** The same limit for the literals, alphanumeric or numeric, that are compared with one item. */
    static final int MAX_LITERALS_PER_ITEM = 64;
    /** And for the values just outside the ranges of one item. With the literals, they fit into 100 runs. */
    static final int MAX_OUTSIDE_PER_ITEM = 32;
    private static final int MAX_OWN_CONSTANTS = MAX_LITERALS_PER_ITEM + MAX_OUTSIDE_PER_ITEM;
    /** With more constants than this a random choice among all of them reaches too few: see {@link ItemConstants}. */
    static final int FEW_CONSTANTS = 16;

    private final SymbolTable symbols;
    private final Set<String> divisorNames = new HashSet<>();
    private final Set<String> performedParagraphs = new HashSet<>();
    private final List<SchemaEntry> entries = new ArrayList<>();
    private final Set<BigDecimal> constants = new LinkedHashSet<>();
    private final Map<String, Set<String>> literals = new LinkedHashMap<>();
    /** The lines just outside the ranges that each item is compared with. */
    private final Map<String, Set<String>> outside = new LinkedHashMap<>();
    /**
     * The numeric literals that each item is compared with directly, without the upper ends of ranges, which follow in
     * a map of their own because the lower end already reaches the branch; then the values just outside the ranges.
     */
    private final Map<String, Set<BigDecimal>> itemConstants = new LinkedHashMap<>();
    private final Map<String, Set<BigDecimal>> itemEnds = new LinkedHashMap<>();
    private final Map<String, Set<BigDecimal>> itemOutside = new LinkedHashMap<>();
    /** The constants that are compared with something else than an item, or stand in an expression. */
    private final Set<BigDecimal> looseConstants = new LinkedHashSet<>();
    private final Map<String, SizeErrorRole> sizeErrorRoles = new LinkedHashMap<>();
    private boolean inCondition;

    private SchemaBuilder(Program program) {
        this.symbols = new SymbolTable(program);
    }

    static InputSchema build(Program program) {
        SchemaBuilder builder = new SchemaBuilder(program);
        builder.collect(program);
        builder.walk(program.leadingStatements(), false);
        for (Paragraph paragraph : program.paragraphs()) {
            builder.walk(paragraph.statements(), builder.performedParagraphs.contains(paragraph.name()));
        }
        return new InputSchema(builder.entries, builder.constants.stream().limit(MAX_CONSTANTS).toList(),
                lists(builder.literals), builder.sizeErrorRoles, lists(builder.outside), builder.constantsPerTarget());
    }

    private static Map<String, List<String>> lists(Map<String, Set<String>> sets) {
        Map<String, List<String>> lists = new LinkedHashMap<>();
        sets.forEach((name, values) -> lists.put(name, List.copyOf(values)));
        return lists;
    }

    /** Empty for a program with few constants. Otherwise a target does without those that only other targets need. */
    private Map<String, ItemConstants> constantsPerTarget() {
        Map<String, ItemConstants> out = new LinkedHashMap<>();
        if (constants.size() <= FEW_CONSTANTS) {
            return out;
        }
        Set<String> targets = new HashSet<>();
        entries.forEach(e -> targets.add(e.targetName()));
        Set<BigDecimal> shared = new HashSet<>(looseConstants);
        Stream.of(itemConstants, itemEnds).forEach(map -> map.forEach((name, values) -> {
            if (!targets.contains(name)) {
                shared.addAll(values);
            }
        }));
        for (SchemaEntry e : entries) {
            if (e.pic() instanceof NumericPic) {
                List<BigDecimal> own = Stream.of(itemConstants, itemEnds, itemOutside)
                        .flatMap(map -> map.getOrDefault(e.targetName(), Set.of()).stream()).distinct()
                        .limit(MAX_OWN_CONSTANTS).toList();
                out.put(e.targetName(), new ItemConstants(own, constants.stream().limit(MAX_CONSTANTS)
                        .filter(c -> shared.contains(c) && !own.contains(c)).toList()));
            }
        }
        return out;
    }

    // ---- first pass: divisor names, size-error phrases and PERFORMed paragraphs ----

    private void collect(Program program) {
        Consumer<Statement> visitor = this::collectFrom;
        forEach(program.leadingStatements(), visitor);
        program.paragraphs().forEach(p -> forEach(p.statements(), visitor));
        // A size-error phrase makes a zero divisor visible, so the item may be zero, also in other statements.
        sizeErrorRoles.forEach((name, role) -> {
            if (role == SizeErrorRole.DIVISOR) {
                divisorNames.remove(name);
            }
        });
    }

    private static void forEach(List<Statement> statements, Consumer<Statement> visitor) {
        for (Statement s : statements) {
            visitor.accept(s);
            s.blocks().forEach(b -> forEach(b, visitor));
        }
    }

    private void collectFrom(Statement s) {
        if (s instanceof Arithmetic a && a.sizeError().isPresent()) {
            sizeErrorRoles(a);
        }
        switch (s) {
            case DivideInto d -> addName(d.divisor());
            case DivideIntoGiving d -> addName(d.divisor());
            case DivideByGiving d -> addName(d.divisor());
            case Compute c -> scan(c.expr());
            case If i -> scan(i.condition());
            // WHEN values and range ends decide branches just as literals in a condition do.
            case Evaluate e -> e.branches().forEach(b -> b.phrases().forEach(p ->
                    e.tests(p).ifPresent(tests -> tests.forEach(this::scan))));
            case Perform p -> {
                p.paragraph().ifPresent(id -> performedParagraphs.add(id.name()));
                switch (p.kind()) {
                    case PerformUntil u -> scan(u.until());
                    case PerformVarying v -> scan(v.until());
                    default -> { }
                }
            }
            default -> { }
        }
    }

    private void sizeErrorRoles(Arithmetic statement) {
        switch (statement) {
            case AddTo x -> {
                roles(x.addends());
                x.targets().forEach(this::role);
            }
            case AddGiving x -> {
                roles(x.addends());
                role(x.giving());
            }
            case SubtractFrom x -> {
                roles(x.subtrahends());
                role(x.target());
            }
            case SubtractGiving x -> {
                roles(x.subtrahends());
                roles(List.of(x.minuend()));
                role(x.giving());
            }
            case MultiplyBy x -> {
                roles(List.of(x.multiplier()));
                role(x.target());
            }
            case MultiplyGiving x -> {
                roles(List.of(x.a(), x.b()));
                role(x.giving());
            }
            case DivideInto x -> {
                divisorRole(x.divisor());
                role(x.target());
            }
            case DivideIntoGiving x -> {
                divisorRole(x.divisor());
                roles(List.of(x.dividend()));
                role(x.giving());
            }
            case DivideByGiving x -> {
                divisorRole(x.divisor());
                roles(List.of(x.dividend()));
                role(x.giving());
            }
            case Compute x -> {
                roles(x.expr(), SizeErrorRole.OPERAND);
                role(x.target().name(), SizeErrorRole.OPERAND);
            }
        }
    }

    private void roles(List<Operand> operands) {
        for (Operand o : operands) {
            if (o instanceof Identifier id) {
                role(id.name(), SizeErrorRole.OPERAND);
            }
        }
    }

    private void divisorRole(Operand divisor) {
        if (divisor instanceof Identifier id) {
            role(id.name(), SizeErrorRole.DIVISOR);
        }
    }

    private void roles(Expression e, SizeErrorRole role) {
        switch (e) {
            case Identifier id -> role(id.name(), role);
            case BinaryOp b -> {
                roles(b.left(), role);
                roles(b.right(), b.op() == BinOp.DIV ? SizeErrorRole.DIVISOR : role);
            }
            case UnaryMinus m -> roles(m.operand(), role);
            default -> { }
        }
    }

    private void role(RoundTarget receiver) {
        role(receiver.name(), SizeErrorRole.OPERAND);
    }

    private void role(String item, SizeErrorRole role) {
        sizeErrorRoles.merge(item, role, (a, b) -> a == SizeErrorRole.DIVISOR ? a : b);
    }

    private void addName(Operand operand) {
        if (operand instanceof Identifier id) {
            divisorNames.add(id.name());
        }
    }

    private void scan(Condition c) {
        boolean outer = inCondition;
        inCondition = true;
        try {
            scanCondition(c);
        } finally {
            inCondition = outer;
        }
    }

    private void scanCondition(Condition c) {
        switch (c) {
            case Relational r -> {
                addLiteral(r.left(), r.op(), r.right());
                addLiteral(r.right(), mirrored(r.op()), r.left());
                scan(r.left());
                scan(r.right());
                if (!isItem(r.left()) && !isItem(r.right())) {
                    addLoose(r.left());
                    addLoose(r.right());
                }
            }
            case SignCondition s -> {
                scan(s.operand());
                addLoose(s.operand());
            }
            // The values of a level-88 name decide branches just as literals in the condition do.
            case ConditionNameTest t -> symbols.condition(t.name().name())
                    .ifPresent(e -> scan(e.condition().test(e.item())));
            case Not n -> scan(n.inner());
            case And a -> {
                addRange(a);
                scan(a.left());
                scan(a.right());
            }
            case Or o -> {
                scan(o.left());
                scan(o.right());
            }
        }
    }

    /**
     * {@code low THRU high} of a numeric item. The neighbours of every constant are boundary values anyway, but the
     * line for an item with decimals may be too short for them: of 9(3)V99, 500.1 is the first above 500.
     */
    private void addRange(And a) {
        if (a.left() instanceof Relational low && a.right() instanceof Relational high && low.op() == RelOp.GE
                && high.op() == RelOp.LE && low.left() instanceof Identifier id && id.equals(high.left())
                && symbols.dataItem(id.name()).flatMap(DataItem::pic).orElse(null) instanceof NumericPic pic) {
            for (Relational end : List.of(low, high)) {
                if (end.right() instanceof NumberLiteral n) {
                    NumericDomain.next(pic, n.value(), end == high).ifPresent(v ->
                            add(outside, id.name(), NumericDomain.canonical(v), MAX_OUTSIDE_PER_ITEM));
                }
            }
        }
    }

    private static RelOp mirrored(RelOp op) {
        return switch (op) {
            case GT -> RelOp.LT;
            case LT -> RelOp.GT;
            case GE -> RelOp.LE;
            case LE -> RelOp.GE;
            case EQ, NE -> op;
        };
    }

    private static boolean isItem(Expression e) {
        return e instanceof Identifier;
    }

    /** Records {@code literal}, and for an end of a range the value next to it, when the item has the same type. */
    private void addLiteral(Expression item, RelOp op, Expression literal) {
        if (!(item instanceof Identifier id)) {
            return;
        }
        TypedPic pic = symbols.dataItem(id.name()).flatMap(DataItem::pic).orElse(null);
        // A range starts at the literal of >= and ends at that of <=; > and < are the same ends seen from outside.
        boolean start = op == RelOp.GE || op == RelOp.LT;
        boolean end = op == RelOp.LE || op == RelOp.GT;
        if (literal instanceof StringLiteral s && pic instanceof AlphanumericPic a) {
            add(literals, id.name(), s.value(), MAX_LITERALS_PER_ITEM);
            if (start || end) {
                AlphanumericDomain.next(s.value(), a.length(), end)
                        .ifPresent(next -> add(outside, id.name(), next, MAX_OUTSIDE_PER_ITEM));
            }
        } else if (literal instanceof NumberLiteral n && pic instanceof NumericPic p) {
            add(op == RelOp.LE ? itemEnds : itemConstants, id.name(), plain(n.value()), MAX_LITERALS_PER_ITEM);
            if (start || end) {
                NumericDomain.next(p, n.value(), end)
                        .ifPresent(next -> add(itemOutside, id.name(), plain(next), MAX_OUTSIDE_PER_ITEM));
            }
        } else {
            addLoose(literal);
        }
    }

    private static <T> void add(Map<String, Set<T>> map, String item, T value, int limit) {
        Set<T> values = map.computeIfAbsent(item, k -> new LinkedHashSet<>());
        if (values.size() < limit) {
            values.add(value);
        }
    }

    private void addLoose(Expression e) {
        switch (e) {
            case NumberLiteral n -> looseConstants.add(plain(n.value()));
            case UnaryMinus m -> addLoose(m.operand());
            case BinaryOp b -> {
                addLoose(b.left());
                addLoose(b.right());
            }
            default -> { }
        }
    }

    private static BigDecimal plain(BigDecimal v) {
        BigDecimal stripped = v.stripTrailingZeros();
        return stripped.scale() < 0 ? v.setScale(0) : stripped;
    }

    private void scan(Expression e) {
        switch (e) {
            case BinaryOp b -> {
                if (b.op() == BinOp.DIV) {
                    namesIn(b.right());
                }
                scan(b.left());
                scan(b.right());
            }
            case UnaryMinus m -> scan(m.operand());
            case NumberLiteral n -> {
                if (inCondition) {
                    constants.add(plain(n.value()));
                }
            }
            default -> { }
        }
    }

    /** Every identifier in a divisor's expression tree. */
    private void namesIn(Expression e) {
        switch (e) {
            case Identifier id -> divisorNames.add(id.name());
            case BinaryOp b -> {
                namesIn(b.left());
                namesIn(b.right());
            }
            case UnaryMinus m -> namesIn(m.operand());
            default -> { }
        }
    }

    // ---- second pass: the entries ----

    private void walk(List<Statement> statements, boolean repeatable) {
        for (Statement s : statements) {
            if (s instanceof Accept a) {
                entries.add(entryFor(a, repeatable));
            }
            boolean loop = s instanceof Perform p && p.isInline();
            s.blocks().forEach(b -> walk(b, repeatable || loop));
        }
    }

    private SchemaEntry entryFor(Accept accept, boolean repeatable) {
        String name = accept.target().name();
        TypedPic pic = symbols.dataItem(name).flatMap(DataItem::pic)
                .orElseThrow(() -> new IllegalStateException("ACCEPT target is not an elementary item: " + name));
        return new SchemaEntry(entries.size(), name, pic, accept.line(), divisorNames.contains(name), repeatable);
    }
}