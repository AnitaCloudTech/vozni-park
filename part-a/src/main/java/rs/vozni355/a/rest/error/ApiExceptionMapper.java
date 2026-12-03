package rs.vozni355.a.rest.error;

import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import rs.vozni355.a.exception.ApiException;

/** Our own 400/404/409 exceptions. */
@Provider
public class ApiExceptionMapper implements ExceptionMapper<ApiException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(ApiException e) {
        return Problems.response(e.status(), e.getMessage(), uriInfo);
    }
}
