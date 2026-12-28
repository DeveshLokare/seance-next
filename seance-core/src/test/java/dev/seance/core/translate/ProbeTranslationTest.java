package dev.seance.core.translate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import dev.seance.core.Seance;
import dev.seance.core.SeanceException;
import dev.seance.core.UnsupportedFeatureException;
import dev.seance.core.probe.ProbeFiles;

/**
 * Ties the runtime and the emitter to GnuCOBOL's recorded output without needing cobc at test time: every
 * probe is translated, run on its {@code .in} file, and must print its {@code .expected} file byte for
 * byte. A probe that cobc rejects must make the translator throw.
 */
class ProbeTranslationTest {

    /**
     * Division by anything but a non-zero literal inside a condition: GnuCOBOL gives inconsistent results
     * (probes N20 to N20d), so the Validator rejects these programs.
     */
    static final Set<String> DIVISION_IN_CONDITION = Set.of(
            "N20-divide-in-condition", "N20b-divide-in-until", "N20c-divide-zero-more", "N20d-divide-zero-arith");

    /**
     * Probes of syntax that the coverage-and-syntax spec adds. Each must be rejected until its task is done;
     * remove the name then. S9b (non-numeric data in a numeric item), S1h, S1i, S3c, S5m, S6c, S6h, S7c, S7e, S11i, S15, S16, S17
     * and S19b (GnuCOBOL bugs) stay, and so do the forms that are never read as GnuCOBOL does: S7d (phrases of later
     * standards), S11e and S11g (a second program).
     */
    static final Set<String> NOT_SUPPORTED_YET = Set.of(
            "S1h-size-error-empty-when-open", "S1i-zero-power-zero", "S3c-remainder-rounded",
            "S7c-initialize-text-to-number", "S7d-initialize-other-phrases", "S7e-initialize-category-twice",
            "S11e-second-program", "S11g-nested-program", "S11i-exit-before-when",
            "S25-duplicate-names", "S25d-numeric-names-zero", "S24-decimal-comma", "S24b-collating-sequence", "S24c-debugging-mode", "S24d-special-names-used",
            "S9b-high-to-numeric",
            "S15-negative-literal", "S6c-abbreviation-parentheses", "S6h-not-unequal-list", "S16-not-zero",
            "S5m-empty-when-nested", "S5p-empty-other-nested", "S22-constant-comparison", "S15b-negative-constant", "S17-constant-overflow", "S19b-constant-quotient");

    static List<Path> probes() {
        return ProbeFiles.cblFiles();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("probes")
    void translatedProbeReproducesRecordedOutput(Path probe) throws Exception {
        String name = ProbeFiles.name(probe);
        String cobol = Files.readString(probe, StandardCharsets.ISO_8859_1);

        if (ProbeFiles.expectsCompileError(probe)) {
            Throwable t = catchThrowable(() -> Seance.translate(cobol));
            assertThat(t).as("cobc rejects %s, so the translator must too", name).isInstanceOf(SeanceException.class);
            return;
        }
        if (DIVISION_IN_CONDITION.contains(name)) {
            Throwable t = catchThrowable(() -> Seance.translate(cobol));
            assertThat(t).as("%s divides inside a condition", name).isInstanceOf(UnsupportedFeatureException.class)
                    .hasMessageContaining("inside a condition is not supported");
            return;
        }
        if (NOT_SUPPORTED_YET.contains(name)) {
            Throwable t = catchThrowable(() -> Seance.translate(cobol));
            assertThat(t).as("%s translates now: remove it from NOT_SUPPORTED_YET", name)
                    .isInstanceOf(SeanceException.class);
            return;
        }
        String actual = RunHarness.run(Seance.translate(cobol), ProbeFiles.input(probe));
        assertThat(actual).as("output of %s", name)
                .isEqualTo(new String(ProbeFiles.expected(probe), StandardCharsets.ISO_8859_1));
    }
}
