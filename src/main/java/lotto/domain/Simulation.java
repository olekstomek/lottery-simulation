package lotto.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Draws until the ticket hits all six numbers, and keeps statistics on the way. */
public final class Simulation {
    private final LottoMachine machine;

    public Simulation(LottoMachine machine) {
        this.machine = machine;
    }

    public SimulationResult runUntilJackpot(Ticket ticket) {
        long[] histogram = new long[Ticket.PICK + 1];
        List<Milestone> milestones = new ArrayList<>();
        int best = 0;
        long attempt = 0;
        while (true) {
            attempt++;
            Set<Integer> draw = machine.draw();
            int hits = ticket.hits(draw);
            histogram[hits]++;
            if (hits > best) {
                best = hits;
                milestones.add(new Milestone(hits, attempt, ticket.matched(draw)));
            }
            if (hits == Ticket.PICK) {
                return new SimulationResult(ticket, attempt, histogram, milestones);
            }
        }
    }
}
