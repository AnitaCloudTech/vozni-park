package rs.vozni355.a.exception;

/** 409 - request is valid but clashes with the current state (overlap, capacity, lost race...). */
public class ConflictException extends ApiException {
    public ConflictException(String message) {
        super(409, message);
    }
}
