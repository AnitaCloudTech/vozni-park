package rs.vozni355.a.rest.error;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.glassfish.jersey.server.ParamException;

/**
 * Errors Jersey throws on its own (unknown path, wrong method...) get the same JSON body.
 *
 * One gotcha: by default Jersey answers a path/query param it can't convert
 * (e.g. /vehicles/abc) with 404. Spring gives 400 for that, so we do the same here.
 */
@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(WebApplicationException e) {
        if (e instanceof ParamException pe) {
            return Problems.response(400, "Invalid value for parameter '" + pe.getParameterName() + "'", uriInfo);
        }
        int status = e.getResponse().getStatus();
        String detail = status == 404 ? "Resource not found" : e.getMessage();
        return Problems.response(status, detail, uriInfo);
    }
}
