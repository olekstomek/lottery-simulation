package lotto.domain;

import java.util.Collections;
import java.util.SortedSet;
import java.util.TreeSet;

/** The first draw in a simulation that matched more numbers than any draw before it. */
public record Milestone(int hits, long attempt, SortedSet<Integer> numbers) {

    public Milestone {
        numbers = Collections.unmodifiableSortedSet(new TreeSet<>(numbers));
    }
}
