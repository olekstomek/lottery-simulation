package lotto.domain;

import java.util.HashSet;
import java.util.Set;
import java.util.random.RandomGenerator;

/** Draws six unique numbers. The random generator is injected, so tests can use a fixed seed. */
public final class LottoMachine {
    private final RandomGenerator random;

    public LottoMachine(RandomGenerator random) {
        this.random = random;
    }

    /**
     * Rejection sampling: draw a number, try again if it is already in the set. Every set of six numbers
     * is equally likely.
     */
    public Set<Integer> draw() {
        Set<Integer> drawn = new HashSet<>(2 * Ticket.PICK);
        while (drawn.size() < Ticket.PICK) {
            drawn.add(random.nextInt(Ticket.MIN, Ticket.MAX + 1));
        }
        return drawn;
    }
}
