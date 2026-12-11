package lotto.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * @param attempts  number of draws, the last one being the jackpot unless the run was cancelled
 * @param histogram {@code histogram[k]} = how many draws matched exactly {@code k} numbers
 * @param cancelled true when the run was stopped before the jackpot
 */
public record SimulationResult(Ticket ticket, long attempts, long[] histogram, List<Milestone> milestones,
                               boolean cancelled) {

    public SimulationResult {
        Objects.requireNonNull(ticket, "ticket");
        if (histogram.length != Ticket.PICK + 1) {
            throw new IllegalArgumentException("Histogram needs " + (Ticket.PICK + 1) + " entries, got "
                    + histogram.length);
        }
        histogram = histogram.clone();
        milestones = List.copyOf(milestones);
    }

    @Override
    public long[] histogram() {
        return histogram.clone();
    }

    /** Compares the histogram by content; a record compares array components by reference. */
    @Override
    public boolean equals(Object o) {
        return o instanceof SimulationResult other
                && attempts == other.attempts
                && cancelled == other.cancelled
                && ticket.equals(other.ticket)
                && Arrays.equals(histogram, other.histogram)
                && milestones.equals(other.milestones);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ticket, attempts, Arrays.hashCode(histogram), milestones, cancelled);
    }

    @Override
    public String toString() {
        return "SimulationResult[ticket=" + ticket + ", attempts=" + attempts
                + ", histogram=" + Arrays.toString(histogram) + ", milestones=" + milestones
                + ", cancelled=" + cancelled + "]";
    }

    /**
     * How many draws matched exactly {@code hits} numbers.
     *
     * @throws IllegalArgumentException when {@code hits} is not between 0 and {@value Ticket#PICK}
     */
    public long drawsWithHits(int hits) {
        if (hits < 0 || hits > Ticket.PICK) {
            throw new IllegalArgumentException("Hits must be 0-" + Ticket.PICK + ": " + hits);
        }
        return histogram[hits];
    }

    /**
     * How many draws out of {@link #attempts()} should match exactly {@code hits} numbers, in theory.
     *
     * @throws IllegalArgumentException when {@code hits} is not between 0 and {@value Ticket#PICK}
     */
    public double expectedDrawsWithHits(int hits) {
        return attempts * Hypergeometric.probabilityOfHits(hits);
    }
}
