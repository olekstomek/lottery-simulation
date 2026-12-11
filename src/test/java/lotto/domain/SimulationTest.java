package lotto.domain;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

        assertEquals(first.attempts(), second.attempts());
        assertEquals(first.milestones(), second.milestones());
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
    void resultCannotBeChangedFromOutside() {
        SimulationResult result = run(42);

        result.histogram()[0] = -1;

        assertTrue(result.drawsWithHits(0) >= 0);
    }
}
