package rs.vozni355.b.service;

/** Business rule about the request itself (dates, mileage). Field validation is done by Bean Validation. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
