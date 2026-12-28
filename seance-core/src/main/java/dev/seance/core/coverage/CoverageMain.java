package dev.seance.core.coverage;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import dev.seance.core.Seance;

/** Prints the coverage of every COBOL file in a folder (scripts/coverage). Reads files only; runs nothing. */
public final class CoverageMain {

    private static final List<String> EXTENSIONS = List.of(".cbl", ".cob", ".cobol");

    private CoverageMain() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 1 || !Files.isDirectory(Path.of(args[0]))) {
            System.err.println("usage: coverage <folder>");
            System.exit(2);
        }
        print(Path.of(args[0]), System.out);
    }

    /** One line per file, then the constructs, those that block the most files first. */
    static void print(Path folder, PrintStream out) throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(folder)) {
            files = walk.filter(Files::isRegularFile).filter(CoverageMain::isCobol).sorted().toList();
        }
        record Total(int files, int uses) {
            Total plus(int more) {
                return new Total(files + 1, uses + more);
            }
        }
        Map<String, Total> totals = new TreeMap<>();
        int translatable = 0;
        int incomplete = 0;
        for (Path file : files) {
            CoverageReport r = Seance.coverage(Files.readString(file, StandardCharsets.ISO_8859_1));
            String status;
            if (r.translatable()) {
                translatable++;
                status = "OK";
            } else if (r.complete()) {
                status = "UNSUPPORTED";
            } else {
                incomplete++;
                status = "INCOMPLETE";
            }
            out.printf(Locale.ROOT, "%-12s %5d of %5d statements  %s%n", status, r.supported(), r.statements(),
                    folder.relativize(file));
            r.stoppedAt().ifPresent(e -> out.printf(Locale.ROOT, "             stopped at line %d: %s%n", e.line(),
                    e.message()));
            r.counts().forEach((construct, n) ->
                    totals.put(construct, totals.getOrDefault(construct, new Total(0, 0)).plus(n)));
        }
        out.printf(Locale.ROOT, "%n%d files: %d translate, %d scanned only in part%n", files.size(), translatable,
                incomplete);
        if (!totals.isEmpty()) {
            out.printf(Locale.ROOT, "%nFiles   Uses  Construct%n");
            totals.entrySet().stream()
                    .sorted((a, b) -> a.getValue().files() != b.getValue().files()
                            ? b.getValue().files() - a.getValue().files() : b.getValue().uses() - a.getValue().uses())
                    .forEach(e -> out.printf(Locale.ROOT, "%5d  %5d  %s%n", e.getValue().files(), e.getValue().uses(),
                            e.getKey()));
        }
    }

    private static boolean isCobol(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        return EXTENSIONS.stream().anyMatch(name::endsWith);
    }
}
