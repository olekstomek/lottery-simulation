package lotto.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulationTest {
    private final Ticket ticket = Ticket.of(List.of(4, 15, 23, 42, 43, 46));

    private SimulationResult run(long seed) {
        return new Simulation(new LottoMachine(new SplittableRandom(seed))).runUntilJackpot(ticket);
    }

    @Test
    void sameSeedGivesSameResult() {
        SimulationResult first = run(42);
        SimulationResult second = run(42);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void toStringShowsHistogramValues() {
        SimulationResult result = run(42);

        assertTrue(result.toString().contains("histogram=" + Arrays.toString(result.histogram())), result::toString);
    }

    @Test
    void everyDrawIsCountedExactlyOnce() {
        // the invariant that the old ++counter inside the log message broke
        SimulationResult result = run(42);

        assertEquals(result.attempts(), Arrays.stream(result.histogram()).sum());
        assertEquals(1, result.drawsWithHits(Ticket.PICK), "only the last draw is a jackpot");
    }

    @Test
    void milestonesGrowAndEndWithTheJackpot() {
        SimulationResult result = run(42);
        List<Milestone> milestones = result.milestones();

        for (int i = 1; i < milestones.size(); i++) {
            assertTrue(milestones.get(i).hits() > milestones.get(i - 1).hits());
            assertTrue(milestones.get(i).attempt() > milestones.get(i - 1).attempt());
        }
        Milestone last = milestones.getLast();
        assertEquals(Ticket.PICK, last.hits());
        assertEquals(result.attempts(), last.attempt());
        assertEquals(ticket.numbers(), last.numbers());
        milestones.forEach(m -> assertTrue(ticket.numbers().containsAll(m.numbers())));
    }

    @Test
    void jackpotRunIsNotCancelled() {
        assertFalse(run(42).cancelled());
    }

    @Test
    void reportsProgressEvery65536Draws() {
        List<Long> reported = new ArrayList<>();
        var simulation = new Simulation(new LottoMachine(new SplittableRandom(42)));

        SimulationResult result = simulation.runUntilJackpot(ticket, reported::add, () -> false);

        assertEquals(result.attempts() / 65_536, reported.size());
        for (int i = 0; i < reported.size(); i++) {
            assertEquals((i + 1) * 65_536L, reported.get(i));
        }
    }

    @Test
    void stopsWhenCancelledAndKeepsStatisticsSoFar() {
        AtomicInteger checks = new AtomicInteger();
        var simulation = new Simulation(new LottoMachine(new SplittableRandom(42)));

        // cancel at the third check, i.e. after 3 * 65 536 draws
        SimulationResult result = simulation.runUntilJackpot(ticket, attempts -> { },
                () -> checks.incrementAndGet() == 3);

        assertTrue(result.cancelled());
        assertEquals(3 * 65_536L, result.attempts());
        assertEquals(result.attempts(), Arrays.stream(result.histogram()).sum());
        assertEquals(0, result.drawsWithHits(Ticket.PICK));
    }

    @Test
    void resultCannotBeChangedFromOutside() {
        SimulationResult result = run(42);

        result.histogram()[0] = -1;

        assertTrue(result.drawsWithHits(0) >= 0);
    }
}
