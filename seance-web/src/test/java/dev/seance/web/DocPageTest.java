package dev.seance.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import dev.seance.core.Seance;
import dev.seance.core.coverage.CoverageReport;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The page {@code /doc} tells users which COBOL they can use, so it must not be wrong: each example marked
 * {@code data-ok} has to translate, and each marked {@code data-no} has to be reported under exactly that name. A
 * milestone that adds a construct breaks this test until the page is updated.
 */
@SpringBootTest(properties = {"seance.llm.api-key=", "seance.runtime-jar=", "seance.rate-limit-per-minute=10000"})
@AutoConfigureMockMvc
class DocPageTest {

    private static final Pattern EXAMPLE = Pattern.compile(
            "<code data-(ok|no)=\"([^\"]+)\"(?: data-as=\"([^\"]+)\")?>(.*?)</code>", Pattern.DOTALL);

    /** What the examples of statements refer to. */
    private static final String ITEMS = """
            01 WS-NAME PIC X(20).
            01 WS-CITY PIC X(20).
            01 WS-DATE PIC X(8).
            01 WS-QTY PIC 9(3).
            01 WS-COUNTER PIC 9(5).
            01 WS-REST PIC 9(3).
            01 WS-INDEX PIC 9(3).
            01 WS-PRICE PIC 9(5)V99.
            01 WS-TOTAL PIC S9(8)V99.
            01 WS-STATUS PIC X.
               88 ORDER-OPEN VALUE 'O'.
            01 WS-ITEM.
               05 WS-ITEM-NO PIC 9(5).
               05 WS-ITEM-NAME PIC X(10).
            01 WS-ORDER.
               05 WS-ORDER-NO PIC 9(5).
            """;
    private static final String PARAGRAPHS = "PRINT-LINE.\n    ADD 1 TO WS-QTY.\nLAST-LINE.\n    DISPLAY 'LAST'.\n";

    @Autowired
    MockMvc mvc;

    /** @param construct the expected name in the coverage report, or null when the example has to translate */
    record Example(String construct, String kind, String text) {

        String program() {
            return switch (kind) {
                case "program" -> text + "\n";
                case "data" -> source("", text, "CONTINUE", "");
                case "statement" -> source("", ITEMS, text + (text.endsWith(".") ? "\n    CONTINUE" : ""), PARAGRAPHS);
                case "paragraphs" -> source("", ITEMS, "CONTINUE", text);
                case "recursive" -> source("", ITEMS, text, "");
                case "configuration" -> source("ENVIRONMENT DIVISION.\nCONFIGURATION SECTION.\n" + text, ITEMS, "CONTINUE", "");
                default -> throw new IllegalArgumentException(kind);
            };
        }

        private static String source(String environment, String data, String statements, String paragraphs) {
            String all = "IDENTIFICATION DIVISION.\nPROGRAM-ID. EXAMPLE.\n" + environment
                    + "\nDATA DIVISION.\nWORKING-STORAGE SECTION.\n" + data + "\nPROCEDURE DIVISION.\nMAIN-PARA.\n    "
                    + statements.replace("\n", "\n    ") + "\n    STOP RUN.\n" + paragraphs;
            return all.lines().filter(l -> !l.isBlank()).map(l -> "       " + l + "\n").reduce("", String::concat);
        }
    }

    static List<Example> examples() throws IOException {
        List<Example> out = new ArrayList<>();
        Matcher m = EXAMPLE.matcher(StaticAssetsTest.file("doc.html").replace("\r\n", "\n"));
        while (m.find()) {
            boolean ok = m.group(1).equals("ok");
            out.add(new Example(ok ? null : m.group(2), ok ? m.group(2) : m.group(3),
                    m.group(4).replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")));
        }
        return out;
    }

    @ParameterizedTest
    @MethodSource("examples")
    void anExampleDoesWhatThePageSays(Example example) {
        String program = example.program();
        assertThat(program.lines()).as("fits the fixed format").allMatch(l -> l.length() <= 72);
        CoverageReport report = Seance.coverage(program);
        assertThat(report.stoppedAt()).as(program).isEmpty();
        if (example.construct() == null) {
            assertThat(report.counts()).as(program).isEmpty();
            assertThat(Seance.translate(program).javaSource()).isNotBlank();
        } else {
            assertThat(report.counts()).as(program).containsOnlyKeys(example.construct());
        }
    }

    @Test
    void everyPreformattedTextIsAnExample() throws IOException {
        String html = StaticAssetsTest.file("doc.html");
        assertThat(html.split("<pre", -1).length - 1).isEqualTo(examples().size()).isGreaterThan(60);
    }

    /** Every verb that the parser knows is on the page, in the right half. */
    @Test
    void everyVerbIsListed() throws Exception {
        String html = StaticAssetsTest.file("doc.html");
        int split = html.indexOf("<section id=\"not-supported\"");
        assertThat(split).isPositive();
        for (var half : Map.of("SUPPORTED_VERBS", html.substring(0, split), "UNSUPPORTED_VERBS", html.substring(split)).entrySet()) {
            Set<String> missing = new TreeSet<>(verbs(half.getKey()));
            missing.removeIf(verb -> Pattern.compile("(?<![\\w-])" + verb + "(?![\\w-])").matcher(half.getValue()).find());
            assertThat(missing).as(half.getKey()).isEmpty();
        }
    }

    @SuppressWarnings("unchecked")
    private static Set<String> verbs(String field) throws ReflectiveOperationException {
        Field f = Class.forName("dev.seance.core.parser.Keywords").getDeclaredField(field);
        f.setAccessible(true);
        return (Set<String>) f.get(null);
    }

    @Test
    void thePageIsServedAtDoc() throws Exception {
        assertThat(mvc.perform(get("/doc")).andReturn().getResponse().getForwardedUrl()).isEqualTo("/doc.html");
        var page = mvc.perform(get("/doc.html")).andReturn().getResponse();
        assertThat(page.getStatus()).isEqualTo(200);
        assertThat(page.getContentType()).startsWith("text/html");
        assertThat(mvc.perform(get("/doc/")).andReturn().getResponse().getRedirectedUrl()).isEqualTo("/doc");
    }

    @Test
    void theAnchorsExistAndNothingIsInline() throws IOException {
        String html = StaticAssetsTest.file("doc.html");
        String index = StaticAssetsTest.file("index.html");
        assertThat(index).contains("href=\"/doc\"", "href=\"/doc#not-supported\"");
        Matcher links = Pattern.compile("href=\"(?:/doc)?#([^\"]+)\"").matcher(html + index);
        while (links.find()) {
            assertThat(html).contains("id=\"" + links.group(1) + "\"");
        }
        assertThat(html).doesNotContain("<script", "<style").doesNotContainPattern("\\sstyle\\s*=")
                .doesNotContainPattern("(?i)\\son[a-z]+\\s*=").doesNotContainPattern("(href|src)=\"https?:");
    }
}
