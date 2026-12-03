package rs.vozni355.a.rest.error;

import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/** Broken JSON, wrong types, unknown enum value in the body... all of it is a 400. */
@Provider
public class JsonErrorMapper implements ExceptionMapper<JsonProcessingException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(JsonProcessingException e) {
        return Problems.response(400, "Malformed JSON request body", uriInfo);
    }
}
