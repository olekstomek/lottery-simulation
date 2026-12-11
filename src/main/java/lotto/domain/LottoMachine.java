package lotto.domain;

import java.util.random.RandomGenerator;

/** Draws six unique numbers. The random generator is injected, so tests can use a fixed seed. */
public final class LottoMachine {
    private final RandomGenerator random;

    public LottoMachine(RandomGenerator random) {
        this.random = random;
    }

    /**
     * Draws six unique numbers as a bitmask (bit {@code n - 1} set for number {@code n}; see {@link Ticket}).
     * Rejection sampling: a number that is already drawn sets a bit that is already set, so the loop simply
     * draws again. Every set of six numbers is equally likely.
     */
    public long draw() {
        long drawn = 0;
        while (Long.bitCount(drawn) < Ticket.PICK) {
            drawn |= 1L << random.nextInt(Ticket.MAX);
        }
        return drawn;
    }
}
