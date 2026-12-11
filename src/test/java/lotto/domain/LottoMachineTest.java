package lotto.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LottoMachineTest {
    private static final int DRAWS = 200_000;

    private final LottoMachine machine = new LottoMachine(new SplittableRandom(7));

    @Test
    void drawsSixUniqueNumbersInRange() {
        for (int i = 0; i < DRAWS; i++) {
            Set<Integer> draw = machine.draw();

            assertEquals(Ticket.PICK, draw.size());
            assertTrue(draw.stream().allMatch(n -> n >= Ticket.MIN && n <= Ticket.MAX), draw::toString);
        }
    }

    @Test
    void everyNumberIsEquallyLikely() {
        long[] counts = new long[Ticket.MAX + 1];
        for (int i = 0; i < DRAWS; i++) {
            machine.draw().forEach(n -> counts[n]++);
        }

        double expected = (double) DRAWS * Ticket.PICK / Ticket.MAX;   // ~24 490 per number
        for (int n = Ticket.MIN; n <= Ticket.MAX; n++) {
            assertEquals(expected, counts[n], expected * 0.03, "number " + n);
        }
    }

    @Test
    void hitsFollowTheHypergeometricDistribution() {
        Ticket ticket = Ticket.of(List.of(4, 15, 23, 42, 43, 46));
        long[] histogram = new long[Ticket.PICK + 1];
        for (int i = 0; i < DRAWS; i++) {
            histogram[ticket.hits(machine.draw())]++;
        }

        for (int k = 0; k <= 3; k++) {
            assertEquals(Hypergeometric.probabilityOfHits(k), (double) histogram[k] / DRAWS, 0.005, "hits = " + k);
        }
    }
}
