package rs.vozni355.a.exception;

/** Base for errors that map to a specific HTTP status (see ApiExceptionMapper). */
public abstract class ApiException extends RuntimeException {

    private final int status;

    protected ApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int status() {
        return status;
    }
}
