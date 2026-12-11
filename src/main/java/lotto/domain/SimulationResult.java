package lotto.domain;

import java.util.List;

/**
 * @param attempts  number of draws, the last one being the jackpot
 * @param histogram {@code histogram[k]} = how many draws matched exactly {@code k} numbers
 */
public record SimulationResult(Ticket ticket, long attempts, long[] histogram, List<Milestone> milestones) {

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
}
