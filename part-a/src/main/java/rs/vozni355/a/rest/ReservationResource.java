package rs.vozni355.a.rest;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import rs.vozni355.a.dto.PageResponse;
import rs.vozni355.a.dto.ReservationRequest;
import rs.vozni355.a.dto.ReservationResponse;
import rs.vozni355.a.dto.ReturnRequest;
import rs.vozni355.a.model.ReservationStatus;
import rs.vozni355.a.service.ReservationService;

@Path("reservations")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ReservationResource {

    private final ReservationService reservationService;

    public ReservationResource(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GET
    public PageResponse<ReservationResponse> list(@QueryParam("status") String status,
                                                  @QueryParam("vehicleId") Long vehicleId,
                                                  @QueryParam("userId") Long userId,
                                                  @QueryParam("page") @DefaultValue("0") int page,
                                                  @QueryParam("size") @DefaultValue("20") int size) {
        return reservationService.list(QueryParams.enumValue(ReservationStatus.class, status, "status"),
                vehicleId, userId, page, size);
    }

    @GET
    @Path("{id}")
    public ReservationResponse get(@PathParam("id") long id) {
        return reservationService.get(id);
    }

    @POST
    public Response reserve(ReservationRequest request, @Context UriInfo uriInfo) {
        ReservationResponse created = reservationService.reserve(request);
        return Response.created(uriInfo.getAbsolutePathBuilder().path(String.valueOf(created.id())).build())
                .entity(created)
                .build();
    }

    @POST
    @Path("{id}/cancel")
    public ReservationResponse cancel(@PathParam("id") long id) {
        return reservationService.cancel(id);
    }

    @POST
    @Path("{id}/return")
    public ReservationResponse returnVehicle(@PathParam("id") long id, ReturnRequest request) {
        return reservationService.returnVehicle(id, request);
    }
}
