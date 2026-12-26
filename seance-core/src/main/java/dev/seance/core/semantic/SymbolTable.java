package dev.seance.core.semantic;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import dev.seance.core.ParseException;
import dev.seance.core.ast.DataItem;
import dev.seance.core.ast.Paragraph;
import dev.seance.core.ast.Program;
import dev.seance.core.coverage.CoverageCollector;

/**
 * Indexes every data item (at any nesting depth) and every paragraph of a program by upper-case name
 * (Req 17.1). Names are unique across both kinds; a duplicate is reported at its second declaration
 * (Req 17.3).
 */
public final class SymbolTable {

    private final Map<String, DataItem> dataItems = new HashMap<>();
    private final Map<String, Paragraph> paragraphs = new HashMap<>();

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
        for (Paragraph p : program.paragraphs()) {
            String name = p.name();
            if (paragraphs.containsKey(name)) {
                if (coverage != null && coverage.hasSections()) {
                    continue; // allowed in different sections
                }
                duplicate(new ParseException("Duplicate paragraph name " + name + " (first declared at line "
                        + paragraphs.get(name).line() + ")", line(p.line()), column(p.column())));
                continue;
            }
            if (dataItems.containsKey(name)) {
                duplicate(new ParseException("Paragraph name " + name + " is already the name of a data item (line "
                        + dataItems.get(name).line() + ")", line(p.line()), column(p.column())));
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

    private void addData(DataItem item) {
        DataItem previous = dataItems.putIfAbsent(item.name(), item);
        if (previous != null) {
            duplicate(new ParseException("Duplicate data name " + item.name() + " (first declared at line "
                    + previous.line() + ")", line(item.line()), column(item.column())));
        }
        for (DataItem child : item.children()) {
            addData(child);
        }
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
