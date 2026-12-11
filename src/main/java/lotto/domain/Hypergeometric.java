package lotto.domain;

/**
 * Theoretical odds of a draw: P(exactly k hits) = C(6, k) * C(43, 6 - k) / C(49, 6).
 * For example P(6 hits) = 1 / 13 983 816.
 */
public final class Hypergeometric {

    public static double probabilityOfHits(int k) {
        int misses = Ticket.MAX - Ticket.PICK;
        return (double) binomial(Ticket.PICK, k) * binomial(misses, Ticket.PICK - k)
                / binomial(Ticket.MAX, Ticket.PICK);
    }

    static long binomial(int n, int k) {
        long result = 1;
        for (int i = 1; i <= k; i++) {
            result = result * (n - k + i) / i;
        }
        return result;
    }

    private Hypergeometric() {
    }
}
