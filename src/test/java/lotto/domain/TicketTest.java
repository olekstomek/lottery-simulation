package lotto.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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
        Set<Integer> draw = Set.of(2, 1, 49, 30, 31, 32);

        assertEquals(2, ticket.hits(draw));
        assertEquals(List.of(1, 2), List.copyOf(ticket.matched(draw)));
    }

    @Test
    void numbersCannotBeModified() {
        Ticket ticket = Ticket.of(List.of(1, 2, 3, 4, 5, 6));

        assertThrows(UnsupportedOperationException.class, () -> ticket.numbers().add(7));
    }
}
