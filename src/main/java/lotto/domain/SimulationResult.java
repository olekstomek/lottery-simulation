package lotto.domain;

import java.util.List;

/**
 * @param attempts  number of draws, the last one being the jackpot unless the run was cancelled
 * @param histogram {@code histogram[k]} = how many draws matched exactly {@code k} numbers
 * @param cancelled true when the run was stopped before the jackpot
 */
public record SimulationResult(Ticket ticket, long attempts, long[] histogram, List<Milestone> milestones,
                               boolean cancelled) {

    public SimulationResult {
        histogram = histogram.clone();
        milestones = List.copyOf(milestones);
    }

    @Override
    public long[] histogram() {
        return histogram.clone();
    }

    /** How many draws matched exactly {@code hits} numbers. */
    public long drawsWithHits(int hits) {
        return histogram[hits];
    }

    /** How many draws out of {@link #attempts()} should match exactly {@code hits} numbers, in theory. */
    public double expectedDrawsWithHits(int hits) {
        return attempts * Hypergeometric.probabilityOfHits(hits);
    }
}
