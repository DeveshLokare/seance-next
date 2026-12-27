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
import dev.seance.core.ast.Operand;
import dev.seance.core.ast.Or;
import dev.seance.core.ast.Paragraph;
import dev.seance.core.ast.Perform;
import dev.seance.core.ast.PerformUntil;
import dev.seance.core.ast.PerformVarying;
import dev.seance.core.ast.Program;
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

/**
 * Walks a validated program in source order (leading statements, then each paragraph; an IF's then-branch
 * before its else-branch; the branches of an EVALUATE in order; an inline PERFORM body in place) and records one {@link SchemaEntry} per ACCEPT.
 */
final class SchemaBuilder {

    /** More constants than this add noise, not coverage. */
    private static final int MAX_CONSTANTS = 16;
    /** The same limit for the alphanumeric literals of one item. */
    static final int MAX_LITERALS_PER_ITEM = 16;

    private final SymbolTable symbols;
    private final Set<String> divisorNames = new HashSet<>();
    private final Set<String> performedParagraphs = new HashSet<>();
    private final List<SchemaEntry> entries = new ArrayList<>();
    private final Set<BigDecimal> constants = new LinkedHashSet<>();
    private final Map<String, Set<String>> literals = new LinkedHashMap<>();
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
        Map<String, List<String>> literals = new LinkedHashMap<>();
        builder.literals.forEach((name, values) -> literals.put(name, List.copyOf(values)));
        return new InputSchema(builder.entries, builder.constants.stream().limit(MAX_CONSTANTS).toList(), literals,
                builder.sizeErrorRoles);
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
                addLiteral(r.left(), r.right());
                addLiteral(r.right(), r.left());
                scan(r.left());
                scan(r.right());
            }
            case SignCondition s -> scan(s.operand());
            // The values of a level-88 name decide branches just as literals in the condition do.
            case ConditionNameTest t -> symbols.condition(t.name().name())
                    .ifPresent(e -> scan(e.condition().test(e.item())));
            case Not n -> scan(n.inner());
            case And a -> {
                scan(a.left());
                scan(a.right());
            }
            case Or o -> {
                scan(o.left());
                scan(o.right());
            }
        }
    }

    /** Records {@code literal} for {@code item} when they are an alphanumeric item and an alphanumeric literal. */
    private void addLiteral(Expression item, Expression literal) {
        if (item instanceof Identifier id && literal instanceof StringLiteral s
                && symbols.dataItem(id.name()).flatMap(DataItem::pic).orElse(null) instanceof AlphanumericPic) {
            Set<String> values = literals.computeIfAbsent(id.name(), k -> new LinkedHashSet<>());
            if (values.size() < MAX_LITERALS_PER_ITEM) {
                values.add(s.value());
            }
        }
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
                    constants.add(n.value().stripTrailingZeros().scale() < 0 ? n.value().setScale(0)
                            : n.value().stripTrailingZeros());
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