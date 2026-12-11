package lotto.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TicketTest {

    @Test
    void keepsNumbersSorted() {
        Ticket ticket = Ticket.of(List.of(46, 4, 23, 15, 43, 42));

        assertEquals(List.of(4, 15, 23, 42, 43, 46), List.copyOf(ticket.numbers()));
    }

    @Test
    void rejectsDuplicates() {
        var ex = assertThrows(InvalidTicketException.class,
                () -> Ticket.of(List.of(4, 27, 25, 4, 33, 23)));

        assertTrue(ex.getMessage().contains("4"), ex.getMessage());
    }

    @Test
    void rejectsSevenNumbers() {
        // the input that used to slip through after a duplicate alert and hang the app
        assertThrows(InvalidTicketException.class, () -> Ticket.of(List.of(33, 1, 2, 4, 23, 25, 27)));
    }

    @Test
    void rejectsFiveNumbers() {
        assertThrows(InvalidTicketException.class, () -> Ticket.of(List.of(1, 2, 3, 4, 5)));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 50, -1})
    void rejectsNumbersOutOfRange(int outOfRange) {
        assertThrows(InvalidTicketException.class, () -> Ticket.of(List.of(outOfRange, 2, 3, 4, 5, 6)));
    }

    @Test
    void countsAndListsHits() {
        Ticket ticket = Ticket.of(List.of(1, 2, 3, 4, 5, 6));
        long draw = Ticket.toMask(Set.of(2, 1, 49, 30, 31, 32));

        assertEquals(2, ticket.hits(draw));
        assertEquals(List.of(1, 2), List.copyOf(ticket.matched(draw)));
    }

    @Test
    void bitNMinusOneStandsForNumberN() {
        assertEquals(1L, Ticket.toMask(Set.of(1)));
        assertEquals(1L << 48, Ticket.toMask(Set.of(49)));
        assertEquals(0b111111L, Ticket.of(List.of(1, 2, 3, 4, 5, 6)).mask());
    }

    @Test
    void maskAndNumbersConvertBothWays() {
        Set<Integer> numbers = Set.of(1, 7, 24, 33, 48, 49);

        assertEquals(numbers, Ticket.toNumbers(Ticket.toMask(numbers)));
    }

    @Test
    void numbersCannotBeModified() {
        Ticket ticket = Ticket.of(List.of(1, 2, 3, 4, 5, 6));

        assertThrows(UnsupportedOperationException.class, () -> ticket.numbers().add(7));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 50, 65})
    void maskRejectsNumbersOutOfRange(int outOfRange) {
        // 65 used to set bit 0, i.e. number 1, because a shift by 64 wraps around
        assertThrows(InvalidTicketException.class, () -> Ticket.toMask(Set.of(outOfRange)));
    }

    @Test
    void numbersRejectBitsAboveFortyNine() {
        // bit 49 would otherwise come back as number 50
        assertThrows(IllegalArgumentException.class, () -> Ticket.toNumbers(1L << Ticket.MAX));
    }

    @Test
    void maskRejectsNull() {
        assertThrows(InvalidTicketException.class, () -> Ticket.toMask(Arrays.asList(1, null)));
    }
}
