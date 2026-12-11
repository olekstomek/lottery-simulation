package lotto.domain;

public class InvalidTicketException extends IllegalArgumentException {
    public InvalidTicketException(String message) {
        super(message);
    }
}
