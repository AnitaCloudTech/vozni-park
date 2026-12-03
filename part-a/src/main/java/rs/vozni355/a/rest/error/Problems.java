package rs.vozni355.a.rest.error;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import rs.vozni355.a.dto.ProblemDetail;

/** Builds the single error format used by every mapper. */
final class Problems {

    static final String PROBLEM_JSON = "application/problem+json";

    private Problems() {
    }

    static Response response(int status, String detail, UriInfo uriInfo) {
        Response.Status known = Response.Status.fromStatusCode(status);
        String title = known != null ? known.getReasonPhrase() : "Error";
        String instance = uriInfo != null ? uriInfo.getRequestUri().getPath() : null;
        ProblemDetail body = new ProblemDetail("about:blank", title, status, detail, instance);
        return Response.status(status).type(PROBLEM_JSON).entity(body).build();
    }
}
