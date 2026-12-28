package dev.seance.core.parser;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import dev.seance.core.ParseException;
import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.ast.AlphanumericPic;
import dev.seance.core.ast.ConditionName;
import dev.seance.core.ast.DataItem;
import dev.seance.core.ast.FigurativeOperand;
import dev.seance.core.ast.FigurativeValue;
import dev.seance.core.ast.NumericValue;
import dev.seance.core.ast.StringValue;
import dev.seance.core.ast.TypedPic;
import dev.seance.core.ast.Value;
import dev.seance.core.ast.ValueRange;
import dev.seance.core.lexer.Token;
import dev.seance.core.lexer.TokenType;

/** WORKING-STORAGE data description entries (Req 9). */
final class DataDivisionParser {

    private final TokenCursor c;
    private final PicParser picParser = new PicParser();

    /** Clause words at which a coverage scan continues after an unsupported clause. */
    private static final Set<String> CLAUSE_WORDS = Set.of("PIC", "PICTURE", "VALUE", "VALUES", "USAGE", "DISPLAY",
            "OCCURS", "REDEFINES");

    DataDivisionParser(TokenCursor cursor) {
        this.c = cursor;
    }

    /** Mutable entry used while nesting is resolved. */
    private static final class Entry {
        final int level;
        final Token levelToken;
        final Token nameToken;
        final Optional<TypedPic> pic;
        final Optional<Value> value;
        final Token valueToken; // null when no VALUE
        final List<Entry> children = new ArrayList<>();
        /** Coverage scan only: a clause of the entry was skipped, so its checks say nothing. */
        boolean incomplete;
        final List<ConditionName> conditionNames = new ArrayList<>();

        Entry(int level, Token levelToken, Token nameToken, Optional<TypedPic> pic, Optional<Value> value,
              Token valueToken) {
            this.level = level;
            this.levelToken = levelToken;
            this.nameToken = nameToken;
            this.pic = pic;
            this.value = value;
            this.valueToken = valueToken;
        }

        /** An incomplete elementary item without a PIC would look like a group. */
        boolean isUsable() {
            return !incomplete || pic.isPresent() || !children.isEmpty();
        }

        DataItem build() {
            return new DataItem(level, nameToken.text(), pic, value,
                    children.stream().filter(Entry::isUsable).map(Entry::build).toList(), conditionNames,
                    nameToken.line(), nameToken.column(),
                    valueToken == null ? 0 : valueToken.line(), valueToken == null ? 0 : valueToken.column());
        }
    }

    /** Parses entries while the current token is a level number. */
    List<DataItem> entries() {
        List<Entry> top = new ArrayList<>();
        Deque<Entry> open = new ArrayDeque<>();
        while (c.peek().type() == TokenType.NUMERIC_LITERAL || atFileDescription() || atRestOfCopybookEntry()) {
            if (atFileDescription() || atRestOfCopybookEntry()) {
                skipEntry();
                continue;
            }
            // Resolve nesting as soon as the level number is known, so that an error in an earlier
            // entry (for example a missing PIC) is reported before anything in this entry.
            Token levelToken = c.advance();
            int level;
            try {
                level = level(levelToken);
            } catch (UnsupportedFeatureException e) {
                report(e);
                c.coverage().uncertain(c.peek().text());
                skipEntry();
                continue;
            } catch (ParseException e) {
                if (!lenient(levelToken)) {
                    throw e;
                }
                skipEntry(); // the rest of an entry that began in the copybook
                continue;
            }
            if (level == 88) {
                conditionName(open.peek(), levelToken);
                continue;
            }
            if (level == 1 || level == 77) {
                closeAll(open, levelToken);
                Entry e = entryBody(level, levelToken);
                top.add(e);
                open.push(e);
                continue;
            }
            // A level-77 item is never closed by level comparison, so a following 05-49 entry is
            // reported as "level 77 as a group" below.
            while (!open.isEmpty() && open.peek().level != 77 && open.peek().level >= level) {
                close(open.pop(), open, levelToken);
            }
            Entry parent = open.peek();
            if (parent == null && lenient(levelToken)) {
                Entry e = entryBody(level, levelToken);
                top.add(e);
                open.push(e);
                continue;
            }
            if (parent == null) {
                throw new ParseException("Level " + levelToken.text()
                        + " item must be subordinate to a level-01 group item", levelToken.line(), levelToken.column());
            }
            if (parent.level == 77) {
                report(new UnsupportedFeatureException("Level 77 as a group",
                        "Level 77 item " + describe(parent)
                        + " cannot have subordinate items (level 77 as a group is not supported)",
                        levelToken.line(), levelToken.column()));
                closeAll(open, levelToken);
                Entry e = entryBody(level, levelToken);
                e.incomplete = true;
                top.add(e);
                open.push(e);
                continue;
            }
            if (parent.pic.isPresent() && !parent.incomplete && !lenient(levelToken)) {
                throw new ParseException("Data item " + describe(parent)
                        + " has a PIC clause, so it cannot have subordinate items", levelToken.line(),
                        levelToken.column());
            }
            if (parent.valueToken != null && parent.children.isEmpty() && !parent.incomplete) {
                report(new UnsupportedFeatureException("VALUE on a group item", "VALUE on a group item (" + describe(parent)
                        + ") is not supported", parent.valueToken.line(), parent.valueToken.column()));
            }
            if (!parent.children.isEmpty() && parent.children.get(0).level != level && !lenient(levelToken)) {
                throw new ParseException("Level " + levelToken.text() + " does not match the level "
                        + String.format("%02d", parent.children.get(0).level) + " of the other items in "
                        + describe(parent), levelToken.line(), levelToken.column());
            }
            Entry e = entryBody(level, levelToken);
            parent.children.add(e);
            open.push(e);
        }
        closeAll(open, c.peek());
        return top.stream().filter(Entry::isUsable).map(Entry::build).toList();
    }

    // ------------------------------------------------------------------ coverage scan

    /** In a translation the first unsupported construct ends parsing; a coverage scan records it and goes on. */
    private void report(UnsupportedFeatureException e) {
        if (!c.collecting()) {
            throw e;
        }
        c.coverage().unsupported(e);
    }

    /** Behind a skipped copybook, a missing parent, child or PIC in front of {@code at} says nothing about the program. */
    private boolean lenient(Token at) {
        return c.collecting() && c.coverage().hasCopybookBefore(at.line(), at.column());
    }

    /** FD and SD entries of a FILE SECTION, which only a coverage scan reads this far. */
    private boolean atFileDescription() {
        return c.collecting() && (c.atWord("FD") || c.atWord("SD"));
    }

    /** Clauses of an entry that began in a skipped copybook: {@code 77 COPY ENTRY. VALUE 5.} */
    private boolean atRestOfCopybookEntry() {
        return lenient(c.peek()) && atClause();
    }

    private void skipEntry() {
        int from = c.position();
        while (!c.atEof() && !c.atPeriod()) {
            c.advance();
        }
        c.markSkipped(from);
        if (c.atPeriod()) {
            c.advance();
        }
    }

    /** Skips the rest of an unsupported clause and remembers the index names that it declares. */
    private void skipClause(int line, int column) {
        int from = c.position();
        Token at = c.peek();
        if (at.line() == line && at.column() == column && !c.atPeriod()) {
            c.advance();
        }
        boolean indexes = false;
        while (!c.atEof() && !c.atPeriod() && !atClause()) {
            Token t = c.advance();
            if (indexes && t.type() == TokenType.WORD && !Keywords.isReserved(t.text())) {
                c.coverage().uncertain(t.text());
            }
            indexes |= t.isWord("INDEXED");
        }
        c.markSkipped(from);
    }

    private boolean atClause() {
        Token t = c.peek();
        return t.type() == TokenType.WORD && (CLAUSE_WORDS.contains(t.text())
                || Keywords.UNSUPPORTED_USAGES.contains(t.text()) || Keywords.UNSUPPORTED_DATA_CLAUSES.contains(t.text()));
    }

    private void closeAll(Deque<Entry> open, Token next) {
        while (!open.isEmpty()) {
            close(open.pop(), open, next);
        }
    }

    /**
     * An item without PIC must have children (Req 9.9). {@code next} is the first token behind them.
     * The USAGE of a group around it may stand in for the PIC (USAGE INDEX), but is unsupported.
     */
    private void close(Entry e, Deque<Entry> around, Token next) {
        if (e.incomplete || around.stream().anyMatch(group -> group.incomplete) || lenient(next)) {
            return;
        }
        if (e.pic.isEmpty() && e.children.isEmpty()) {
            String what = e.level == 77 ? "Level 77 item " : "Elementary item ";
            throw new ParseException(what + describe(e) + " has no PIC clause",
                    e.levelToken.line(), e.levelToken.column());
        }
    }

    /** A level-88 entry, which belongs to the item above it. */
    private void conditionName(Entry parent, Token levelToken) {
        Token name = c.peek();
        if (name.type() != TokenType.WORD || Keywords.isReserved(name.text())) {
            throw c.expected("a condition name after level 88");
        }
        if (parent == null && !lenient(levelToken)) {
            throw new ParseException("Level 88 item " + name.text() + " has no data item above it",
                    levelToken.line(), levelToken.column());
        }
        c.advance();
        try {
            if (parent != null && parent.pic.isEmpty() && !parent.incomplete) {
                throw TokenCursor.unsupported(levelToken, "Level 88 on a group item",
                        "Level 88 on a group item (" + describe(parent) + ")");
            }
            if (!c.atWord("VALUE") && !c.atWord("VALUES")) {
                throw c.expected("VALUE in the level 88 entry for " + name.text());
            }
            c.advance();
            if (c.atWord("IS") || c.atWord("ARE")) {
                c.advance();
            }
            boolean text = parent != null && parent.pic.orElse(null) instanceof AlphanumericPic;
            List<ValueRange> values = new ArrayList<>();
            do {
                Value low = conditionValue(text);
                Optional<Value> high = Optional.empty();
                if (c.atWord("THRU") || c.atWord("THROUGH")) {
                    c.advance();
                    high = Optional.of(conditionValue(text));
                }
                values.add(new ValueRange(low, high));
            } while (!c.atPeriod() && !c.atEof() && !c.atWord("WHEN"));
            if (c.atWord("WHEN")) {
                throw TokenCursor.unsupported(c.peek(), "SET ... TO FALSE", "WHEN SET TO FALSE");
            }
            c.expectPeriod("to end the level 88 entry for " + name.text());
            if (parent == null || parent.incomplete) {
                c.coverage().uncertain(name.text());
            } else {
                parent.conditionNames.add(new ConditionName(name.text(), values, name.line(), name.column()));
                c.addConditionName(name.text());
            }
        } catch (UnsupportedFeatureException e) {
            report(e);
            c.coverage().uncertain(name.text());
            skipEntry();
        }
    }

    /** For a text item GnuCOBOL takes a number as its digits: {@code VALUE 005} is {@code '005'}. */
    private Value conditionValue(boolean text) {
        Token t = c.peek();
        if (text && t.type() == TokenType.NUMERIC_LITERAL) {
            if (!t.text().chars().allMatch(ch -> ch >= '0' && ch <= '9')) {
                throw TokenCursor.unsupported(t, "Signed or decimal VALUE for a text item");
            }
            c.advance();
            return new StringValue(t.text());
        }
        return valueLiteral();
    }

    private static String describe(Entry e) {
        return shown(e.nameToken);
    }

    private static String shown(Token name) {
        return name.text().startsWith("FILLER ") ? "FILLER" : name.text();
    }

    private Entry entryBody(int level, Token levelToken) {
        Token nameToken = c.peek();
        if (nameToken.isWord("FILLER")) {
            c.advance();
            nameToken = new Token(TokenType.WORD, c.nextFillerName(), nameToken.line(), nameToken.column());
        } else if (c.atPeriod() || atClause()) {
            nameToken = new Token(TokenType.WORD, c.nextFillerName(), levelToken.line(), levelToken.column());
        } else if (nameToken.type() != TokenType.WORD || Keywords.isReserved(nameToken.text())) {
            throw c.expected("a data name after level " + levelToken.text());
        } else {
            c.advance();
        }

        Optional<TypedPic> pic = Optional.empty();
        Optional<Value> value = Optional.empty();
        Token valueToken = null;
        boolean usageSeen = false;
        boolean incomplete = false;

        while (!c.atPeriod()) {
            Token t = c.peek();
            try {
                if (t.type() != TokenType.WORD) {
                    throw c.expected("'.' to end the data description entry for " + shown(nameToken));
                }
                switch (t.text()) {
                    case "PIC", "PICTURE" -> {
                        if (pic.isPresent()) {
                            throw new ParseException("Duplicate PIC clause for " + shown(nameToken), t.line(), t.column());
                        }
                        c.advance();
                        c.acceptWord("IS");
                        Token picToken = c.peek();
                        if (picToken.type() != TokenType.WORD) {
                            throw c.expected("a PIC character string");
                        }
                        c.advance();
                        pic = Optional.of(picParser.parse(picToken.text(), picToken.line(), picToken.column()));
                    }
                    case "VALUE" -> {
                        if (valueToken != null) {
                            throw new ParseException("Duplicate VALUE clause for " + shown(nameToken), t.line(), t.column());
                        }
                        valueToken = c.advance();
                        c.acceptWord("IS");
                        value = Optional.of(valueLiteral());
                    }
                    case "USAGE" -> {
                        c.advance();
                        c.acceptWord("IS");
                        usage(usageSeen, nameToken);
                        usageSeen = true;
                    }
                    case "DISPLAY" -> {
                        usage(usageSeen, nameToken);
                        usageSeen = true;
                    }
                    case "IS" -> {
                        if (!c.peek(1).isWord("EXTERNAL") && !c.peek(1).isWord("GLOBAL")) {
                            throw c.expected("'.' to end the data description entry for " + shown(nameToken));
                        }
                        c.advance();
                    }
                    case "LEADING", "TRAILING" -> throw TokenCursor.unsupported(t, "SIGN", "The SIGN clause");
                    case "OCCURS" -> throw TokenCursor.unsupported(t, "OCCURS", "OCCURS (tables)");
                    case "REDEFINES" -> throw TokenCursor.unsupported(t, "REDEFINES");
                    default -> {
                        if (Keywords.UNSUPPORTED_USAGES.contains(t.text())) {
                            throw TokenCursor.unsupported(t, "USAGE " + t.text());
                        }
                        if (Keywords.UNSUPPORTED_DATA_CLAUSES.contains(t.text())) {
                            throw TokenCursor.unsupported(t, t.text(), "The " + t.text() + " clause");
                        }
                        if (t.text().equals("VALUES")) {
                            throw TokenCursor.unsupported(t, "VALUES", "VALUES (multiple values)");
                        }
                        throw c.expected("'.' to end the data description entry for " + shown(nameToken));
                    }
                }
            } catch (UnsupportedFeatureException e) {
                report(e);
                skipClause(e.line(), e.column());
                incomplete = true;
                c.coverage().uncertain(nameToken.text());
            } catch (ParseException e) {
                if (!lenient(c.peek())) {
                    throw e;
                }
                skipClause(c.peek().line(), c.peek().column());
                incomplete = true;
                c.coverage().uncertain(nameToken.text());
            }
        }
        c.advance(); // period
        Entry entry = new Entry(level, levelToken, nameToken, pic, value, valueToken);
        entry.incomplete = incomplete;
        return entry;
    }

    private void usage(boolean usageSeen, Token nameToken) {
        Token t = c.peek();
        if (t.isWord("DISPLAY")) {
            if (usageSeen) {
                throw new ParseException("Duplicate USAGE clause for " + shown(nameToken), t.line(), t.column());
            }
            c.advance();
            return;
        }
        if (t.type() == TokenType.WORD && Keywords.UNSUPPORTED_USAGES.contains(t.text())) {
            throw TokenCursor.unsupported(t, "USAGE " + t.text());
        }
        throw c.expected("DISPLAY after USAGE");
    }

    private Value valueLiteral() {
        Token t = c.peek();
        switch (t.type()) {
            case NUMERIC_LITERAL -> {
                c.advance();
                return new NumericValue(new BigDecimal(t.text()));
            }
            case ALPHANUMERIC_LITERAL -> {
                c.advance();
                return new StringValue(t.text());
            }
            case WORD -> {
                if (StatementSupport.atFigurative(c)) {
                    FigurativeOperand f = StatementSupport.figurative(c);
                    return new FigurativeValue(f.kind(), f.all());
                }
                if (Keywords.UNSUPPORTED_FIGURATIVES.contains(t.text())) {
                    throw TokenCursor.unsupported(t, t.text(), "The figurative constant " + t.text());
                }
                throw c.expected("a literal or a figurative constant after VALUE");
            }
            default -> throw c.expected("a literal or a figurative constant after VALUE");
        }
    }

    private static int level(Token t) {
        String s = t.text();
        if (!s.chars().allMatch(ch -> ch >= '0' && ch <= '9') || s.length() > 2) {
            throw new ParseException("Invalid level number " + s, t.line(), t.column());
        }
        int level = Integer.parseInt(s);
        if (level >= 1 && level <= 49 || level == 77 || level == 88) {
            return level;
        }
        if (level == 66) {
            throw TokenCursor.unsupported(t, "RENAMES", "Level 66 (RENAMES)");
        }
        throw new ParseException("Invalid level number " + s, t.line(), t.column());
    }
}
