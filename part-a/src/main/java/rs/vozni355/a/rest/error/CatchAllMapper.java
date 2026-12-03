package rs.vozni355.a.rest.error;

import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Anything unexpected: log it with the stack trace, but don't leak it to the client. */
@Provider
public class CatchAllMapper implements ExceptionMapper<Throwable> {

    private static final Logger log = LoggerFactory.getLogger(CatchAllMapper.class);

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(Throwable e) {
        log.error("Unhandled error", e);
        return Problems.response(500, "Unexpected server error", uriInfo);
    }
}
