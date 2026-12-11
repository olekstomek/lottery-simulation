package lotto.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.LongConsumer;

/** Draws until the ticket hits all six numbers, and keeps statistics on the way. */
public final class Simulation {
    /** How often progress is reported and cancellation is checked: every 65 536 draws. */
    static final long REPORT_EVERY_MASK = (1 << 16) - 1;

    private final LottoMachine machine;

    public Simulation(LottoMachine machine) {
        this.machine = machine;
    }

    public SimulationResult runUntilJackpot(Ticket ticket) {
        return runUntilJackpot(ticket, attempts -> { }, () -> false);
    }

    /**
     * @param progress  called with the number of draws so far, every 65 536 draws
     * @param cancelled checked as often as {@code progress}; when it returns true the simulation stops
     *                  and returns the statistics so far, with {@link SimulationResult#cancelled()} set
     */
    public SimulationResult runUntilJackpot(Ticket ticket, LongConsumer progress, BooleanSupplier cancelled) {
        long[] histogram = new long[Ticket.PICK + 1];
        List<Milestone> milestones = new ArrayList<>();
        int best = 0;
        long attempt = 0;
        while (true) {
            attempt++;
            long draw = machine.draw();
            int hits = ticket.hits(draw);
            histogram[hits]++;
            if (hits > best) {
                best = hits;
                milestones.add(new Milestone(hits, attempt, ticket.matched(draw)));
            }
            if (hits == Ticket.PICK) {
                return new SimulationResult(ticket, attempt, histogram, milestones, false);
            }
            if ((attempt & REPORT_EVERY_MASK) == 0) {
                progress.accept(attempt);
                if (cancelled.getAsBoolean()) {
                    return new SimulationResult(ticket, attempt, histogram, milestones, true);
                }
            }
        }
    }
}
