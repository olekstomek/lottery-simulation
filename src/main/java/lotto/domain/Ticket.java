package lotto.domain;

import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * The six numbers a player picks. Can only be created valid: exactly {@value #PICK} unique numbers
 * from {@value #MIN} to {@value #MAX}.
 */
public final class Ticket {
    public static final int PICK = 6;
    public static final int MIN = 1;
    public static final int MAX = 49;

    private final SortedSet<Integer> numbers;

    private Ticket(SortedSet<Integer> numbers) {
        this.numbers = Collections.unmodifiableSortedSet(numbers);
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

    /** How many of this ticket's numbers are in the draw. */
    public int hits(Set<Integer> draw) {
        int hits = 0;
        for (int n : numbers) {
            if (draw.contains(n)) {
                hits++;
            }
        }
        return hits;
    }

    /** This ticket's numbers that are in the draw, in ascending order. */
    public SortedSet<Integer> matched(Set<Integer> draw) {
        SortedSet<Integer> matched = new TreeSet<>(numbers);
        matched.retainAll(draw);
        return matched;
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
