package dev.seance.core.semantic;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import dev.seance.core.ParseException;
import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.ast.ConditionName;
import dev.seance.core.ast.DataItem;
import dev.seance.core.ast.Paragraph;
import dev.seance.core.ast.Program;
import dev.seance.core.coverage.CoverageCollector;

/**
 * Indexes every data item (at any nesting depth) and every paragraph of a program by upper-case name
 * (Req 17.1). Names are unique across both kinds; a duplicate is reported at its second declaration
 * (Req 17.3). GnuCOBOL accepts two items or two paragraphs of one name while nothing uses it without qualification
 * (probe S25), so such a duplicate is unsupported; an item and a paragraph of one name are an error.
 */
public final class SymbolTable {

    private final Map<String, DataItem> dataItems = new HashMap<>();
    private final Map<String, ConditionEntry> conditions = new HashMap<>();
    private final Map<String, Paragraph> paragraphs = new HashMap<>();

    /** A level-88 name and the item that it tests. */
    public record ConditionEntry(ConditionName condition, DataItem item) {
    }

    private final CoverageCollector coverage;

    public SymbolTable(Program program) {
        this(program, null);
    }

    /** With {@code coverage}, a duplicate is recorded there and its first declaration is kept. */
    SymbolTable(Program program, CoverageCollector coverage) {
        this.coverage = coverage;
        for (DataItem item : program.workingStorage()) {
            addData(item);
        }
        for (DataItem item : program.workingStorage()) {
            addConditions(item);
        }
        for (Paragraph p : program.paragraphs()) {
            String name = p.name();
            if (paragraphs.containsKey(name)) {
                if (coverage != null && coverage.hasSections()) {
                    continue; // allowed in different sections
                }
                repeated(name, new UnsupportedFeatureException("Duplicate name", "Duplicate paragraph name " + name
                        + " (first declared at line " + paragraphs.get(name).line() + ") is not supported",
                        line(p.line()), column(p.column())));
                continue;
            }
            if (dataItems.containsKey(name)) {
                duplicate(new ParseException("Paragraph name " + name + " is already the name of a data item (line "
                        + dataItems.get(name).line() + ")", line(p.line()), column(p.column())));
                continue;
            }
            if (conditions.containsKey(name)) {
                duplicate(new ParseException("Paragraph name " + name + " is already a condition name (line "
                        + conditions.get(name).condition().line() + ")", line(p.line()), column(p.column())));
                continue;
            }
            paragraphs.put(name, p);
        }
    }

    private void duplicate(ParseException e) {
        if (coverage == null) {
            throw e;
        }
        coverage.stopped(e);
    }

    private void repeated(String name, UnsupportedFeatureException e) {
        if (coverage == null) {
            throw e;
        }
        coverage.unsupported(e);
        coverage.uncertain(name);
    }

    private void addData(DataItem item) {
        DataItem previous = dataItems.putIfAbsent(item.name(), item);
        if (previous != null) {
            repeated(item.name(), new UnsupportedFeatureException("Duplicate name", "Duplicate data name " + item.name()
                    + " (first declared at line " + previous.line() + ") is not supported",
                    line(item.line()), column(item.column())));
        }
        for (DataItem child : item.children()) {
            addData(child);
        }
    }

    private void addConditions(DataItem item) {
        for (ConditionName c : item.conditionNames()) {
            Integer previous = conditions.containsKey(c.name()) ? Integer.valueOf(conditions.get(c.name()).condition().line())
                    : dataItems.containsKey(c.name()) ? Integer.valueOf(dataItems.get(c.name()).line()) : null;
            if (previous != null) {
                repeated(c.name(), new UnsupportedFeatureException("Duplicate name", "Duplicate data name " + c.name()
                        + " (first declared at line " + previous + ") is not supported",
                        line(c.line()), column(c.column())));
                continue;
            }
            conditions.put(c.name(), new ConditionEntry(c, item));
        }
        item.children().forEach(this::addConditions);
    }

    public Optional<ConditionEntry> condition(String name) {
        return Optional.ofNullable(conditions.get(name));
    }

    public Optional<DataItem> dataItem(String name) {
        return Optional.ofNullable(dataItems.get(name));
    }

    public Optional<Paragraph> paragraph(String name) {
        return Optional.ofNullable(paragraphs.get(name));
    }

    public boolean isParagraph(String name) {
        return paragraphs.containsKey(name);
    }

    static int line(int line) {
        return Math.max(1, line);
    }

    static int column(int column) {
        return Math.max(1, column);
    }
}
