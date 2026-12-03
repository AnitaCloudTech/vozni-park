package rs.vozni355.a.rest;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import rs.vozni355.a.dto.PageResponse;
import rs.vozni355.a.dto.ServiceRecordResponse;
import rs.vozni355.a.dto.VehicleRequest;
import rs.vozni355.a.dto.VehicleResponse;
import rs.vozni355.a.model.VehicleCategory;
import rs.vozni355.a.model.VehicleStatus;
import rs.vozni355.a.service.VehicleService;

/** REST layer only translates HTTP <-> service calls. No SQL, no business rules here. */
@Path("vehicles")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class VehicleResource {

    private final VehicleService vehicleService;

    public VehicleResource(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @GET
    public PageResponse<VehicleResponse> list(@QueryParam("status") String status,
                                              @QueryParam("category") String category,
                                              @QueryParam("page") @DefaultValue("0") int page,
                                              @QueryParam("size") @DefaultValue("20") int size) {
        return vehicleService.list(
                QueryParams.enumValue(VehicleStatus.class, status, "status"),
                QueryParams.enumValue(VehicleCategory.class, category, "category"),
                page, size);
    }

    @GET
    @Path("{id}")
    public VehicleResponse get(@PathParam("id") long id) {
        return vehicleService.get(id);
    }

    @POST
    public Response create(VehicleRequest request, @Context UriInfo uriInfo) {
        VehicleResponse created = vehicleService.create(request);
        return Response.created(uriInfo.getAbsolutePathBuilder().path(String.valueOf(created.id())).build())
                .entity(created)
                .build();
    }

    @PUT
    @Path("{id}")
    public VehicleResponse update(@PathParam("id") long id, VehicleRequest request) {
        return vehicleService.update(id, request);
    }

    @DELETE
    @Path("{id}")
    public Response delete(@PathParam("id") long id) {
        vehicleService.delete(id);
        return Response.noContent().build();
    }

    @GET
    @Path("{id}/services")
    public PageResponse<ServiceRecordResponse> services(@PathParam("id") long id,
                                                        @QueryParam("page") @DefaultValue("0") int page,
                                                        @QueryParam("size") @DefaultValue("20") int size) {
        return vehicleService.services(id, page, size);
    }

    @POST
    @Path("{id}/service-completion")
    public VehicleResponse completeService(@PathParam("id") long id) {
        return vehicleService.completeService(id);
    }
}
