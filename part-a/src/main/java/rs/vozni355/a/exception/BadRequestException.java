package rs.vozni355.a.exception;

/** 400 - invalid input or a rule about the request itself (dates, mileage...). */
public class BadRequestException extends ApiException {
    public BadRequestException(String message) {
        super(400, message);
    }
}
