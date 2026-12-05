package rs.vozni355.b.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import rs.vozni355.b.domain.ReservationStatus;
import rs.vozni355.b.service.ReservationService;
import rs.vozni355.b.web.dto.PageResponse;
import rs.vozni355.b.web.dto.ReservationRequest;
import rs.vozni355.b.web.dto.ReservationResponse;
import rs.vozni355.b.web.dto.ReturnRequest;

@RestController
@RequestMapping("/api/reservations")
@Tag(name = "Reservations", description = "Booking a vehicle for a period, cancelling and returning it")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping
    @Operation(summary = "List reservations", description = "Paged, filter by status, vehicleId and userId")
    public PageResponse<ReservationResponse> list(@RequestParam(required = false) ReservationStatus status,
                                                  @RequestParam(required = false) Long vehicleId,
                                                  @RequestParam(required = false) Long userId,
                                                  @RequestParam(defaultValue = "0") @Min(0) int page,
                                                  @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return reservationService.list(status, vehicleId, userId, page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one reservation")
    public ReservationResponse get(@PathVariable Long id) {
        return reservationService.get(id);
    }

    @PostMapping
    @Operation(summary = "Reserve a vehicle",
            description = "At most 4 days, no overlap with another active reservation of the same vehicle, "
                    + "at most 2 active reservations per user. 409 when the vehicle is taken.")
    public ResponseEntity<ReservationResponse> reserve(@Valid @RequestBody ReservationRequest request) {
        ReservationResponse created = reservationService.reserve(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a reservation", description = "Only ACTIVE reservations")
    public ReservationResponse cancel(@PathVariable Long id) {
        return reservationService.cancel(id);
    }

    @PostMapping("/{id}/return")
    @Operation(summary = "Return the vehicle",
            description = "Stores the mileage. At 10000 km since the last service the vehicle goes to service.")
    public ReservationResponse returnVehicle(@PathVariable Long id, @Valid @RequestBody ReturnRequest request) {
        return reservationService.returnVehicle(id, request);
    }
}
