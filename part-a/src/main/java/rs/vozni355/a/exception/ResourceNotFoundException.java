package rs.vozni355.a.exception;

/** 404 - the id from the path or the body doesn't exist. */
public class ResourceNotFoundException extends ApiException {
    public ResourceNotFoundException(String message) {
        super(404, message);
    }
}
