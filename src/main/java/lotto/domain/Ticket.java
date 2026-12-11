package lotto.domain;

import java.util.Collection;
import java.util.Collections;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * The six numbers a player picks. Can only be created valid: exactly {@value #PICK} unique numbers
 * from {@value #MIN} to {@value #MAX}.
 *
 * <p>Numbers are also kept as a bitmask: bit {@code n - 1} of a {@code long} is set when number {@code n}
 * is on the ticket. 49 numbers fit in 64 bits, so the hits of a draw are a single AND and a popcount,
 * like matching an IP address against a subnet mask.
 */
public final class Ticket {
    public static final int PICK = 6;
    public static final int MIN = 1;
    public static final int MAX = 49;

    private final SortedSet<Integer> numbers;
    private final long mask;

    private Ticket(SortedSet<Integer> numbers) {
        this.numbers = Collections.unmodifiableSortedSet(numbers);
        this.mask = toMask(numbers);
    }

    /**
     * @throws InvalidTicketException when a number is out of range, repeated, or there are not exactly six of them
     */
    public static Ticket of(Collection<Integer> numbers) {
        SortedSet<Integer> unique = new TreeSet<>();
        for (Integer n : numbers) {
            if (n == null || n < MIN || n > MAX) {
                throw new InvalidTicketException("Number out of range " + MIN + "-" + MAX + ": " + n);
            }
            if (!unique.add(n)) {
                throw new InvalidTicketException("Duplicate value: " + n);
            }
        }
        if (unique.size() != PICK) {
            throw new InvalidTicketException("Expected " + PICK + " numbers, got " + unique.size());
        }
        return new Ticket(unique);
    }

    public SortedSet<Integer> numbers() {
        return numbers;
    }

    public long mask() {
        return mask;
    }

    /** How many of this ticket's numbers are in the draw, given as a bitmask. */
    public int hits(long draw) {
        return Long.bitCount(mask & draw);
    }

    /** This ticket's numbers that are in the draw, in ascending order. */
    public SortedSet<Integer> matched(long draw) {
        return toNumbers(mask & draw);
    }

    /**
     * Bitmask with bit {@code n - 1} set for every number {@code n}.
     *
     * @throws InvalidTicketException when a number is out of range: {@code 1L << s} uses only the lowest
     *                                six bits of {@code s}, so 65 would silently set the bit of number 1
     */
    public static long toMask(Collection<Integer> numbers) {
        long mask = 0;
        for (Integer n : numbers) {
            if (n == null || n < MIN || n > MAX) {
                throw new InvalidTicketException("Number out of range " + MIN + "-" + MAX + ": " + n);
            }
            mask |= 1L << (n - 1);
        }
        return mask;
    }

    /**
     * The numbers whose bits are set in the mask, in ascending order.
     *
     * @throws IllegalArgumentException when a bit above number {@value #MAX} is set: bit 49 would become 50
     */
    public static SortedSet<Integer> toNumbers(long mask) {
        if (mask >>> MAX != 0) {
            throw new IllegalArgumentException("Bits above number " + MAX + " set: " + Long.toBinaryString(mask));
        }
        SortedSet<Integer> numbers = new TreeSet<>();
        for (long m = mask; m != 0; m &= m - 1) {          // m & (m - 1) clears the lowest set bit
            numbers.add(Long.numberOfTrailingZeros(m) + 1);
        }
        return numbers;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Ticket other && numbers.equals(other.numbers);
    }

    @Override
    public int hashCode() {
        return numbers.hashCode();
    }

    @Override
    public String toString() {
        return numbers.toString();
    }
}
