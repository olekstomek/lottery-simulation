package lotto.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HypergeometricTest {

    @Test
    void jackpotIsOneIn13983816() {
        assertEquals(13_983_816, Hypergeometric.binomial(49, 6));
        assertEquals(1.0 / 13_983_816, Hypergeometric.probabilityOfHits(6), 1e-15);
    }

    @Test
    void knownOdds() {
        assertEquals(0.4130, Hypergeometric.probabilityOfHits(1), 1e-4);
        assertEquals(0.01765, Hypergeometric.probabilityOfHits(3), 1e-5);
    }

    @Test
    void probabilitiesSumToOne() {
        double sum = 0;
        for (int k = 0; k <= Ticket.PICK; k++) {
            sum += Hypergeometric.probabilityOfHits(k);
        }
        assertEquals(1.0, sum, 1e-12);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 7})
    void rejectsImpossibleHitCounts(int hits) {
        // -1 used to give 2.30, a "probability" above 1
        assertThrows(IllegalArgumentException.class, () -> Hypergeometric.probabilityOfHits(hits));
    }
}
