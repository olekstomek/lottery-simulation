package lotto.ui;

import lotto.domain.LottoMachine;
import lotto.domain.Simulation;
import lotto.domain.SimulationResult;
import lotto.domain.Ticket;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import java.util.List;
import java.util.Locale;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/** Changes the default locale, so no other test may run at the same time if tests ever run in parallel. */
@ResourceLock(Resources.LOCALE)
class DetailsFormatterTest {
    private static final Ticket TICKET = Ticket.of(List.of(4, 15, 23, 42, 43, 46));
    private static Locale previous;
    private static SimulationResult jackpotRun;

    /** A Polish system locale would print 65 536 and 0,4: the formatter must not depend on it. */
    @BeforeAll
    static void usePolishDefaultLocaleAndRunOnce() {
        previous = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("pl-PL"));
        jackpotRun = new Simulation(new LottoMachine(new SplittableRandom(42))).runUntilJackpot(TICKET);
    }

    @AfterAll
    static void restoreLocale() {
        Locale.setDefault(previous);
    }

    @Test
    void listsMilestonesAndActualVersusExpectedHits() {
        SimulationResult result = jackpotRun;

        String text = LottoApp.DetailsFormatter.format(result);

        assertTrue(text.startsWith("---------------------\nResults for numbers: [4, 15, 23, 42, 43, 46]\n"), text);
        assertTrue(text.contains("Found 6 values [4, 15, 23, 42, 43, 46] in draw no. "), text);
        assertTrue(text.contains("  hits          actual          expected"), text);
        // a jackpot happens exactly once; the expected count is attempts / 13 983 816
        String expectedJackpots = String.format(Locale.US, "%.1f", result.expectedDrawsWithHits(6));
        assertTrue(text.matches("(?s).*\n     6               1 +" + expectedJackpots.replace(".", "\\.") + "\n.*"), text);
    }

    @Test
    void singularForOneHit() {
        for (long seed = 0; seed < 100; seed++) {
            // a short run (cancelled after 65 536 draws) is enough to see the first milestones
            SimulationResult result = new Simulation(new LottoMachine(new SplittableRandom(seed)))
                    .runUntilJackpot(TICKET, attempts -> { }, () -> true);
            if (result.milestones().getFirst().hits() == 1) {
                String text = LottoApp.DetailsFormatter.format(result);

                assertTrue(text.contains("Found 1 value ["), text);
                assertTrue(text.contains("Found 2 values ["), text);
                return;
            }
        }
        fail("no seed with a single hit in the first draw");
    }

    @Test
    void marksCancelledRuns() {
        SimulationResult result = new Simulation(new LottoMachine(new SplittableRandom(42)))
                .runUntilJackpot(TICKET, attempts -> { }, () -> true);

        String text = LottoApp.DetailsFormatter.format(result);

        assertTrue(text.contains("(cancelled after 65,536 draws)"), text);
    }
}
