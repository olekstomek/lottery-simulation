package lotto.domain;

import java.io.Serial;

public class InvalidTicketException extends IllegalArgumentException {
    @Serial
    private static final long serialVersionUID = 1L;

    public InvalidTicketException(String message) {
        super(message);
    }
}
