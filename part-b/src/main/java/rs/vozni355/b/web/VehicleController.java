package rs.vozni355.b.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import rs.vozni355.b.domain.VehicleCategory;
import rs.vozni355.b.domain.VehicleStatus;
import rs.vozni355.b.service.VehicleService;
import rs.vozni355.b.web.dto.PageResponse;
import rs.vozni355.b.web.dto.ServiceRecordResponse;
import rs.vozni355.b.web.dto.VehicleRequest;
import rs.vozni355.b.web.dto.VehicleResponse;

@RestController
@RequestMapping("/api/vehicles")
@Tag(name = "Vehicles", description = "Fleet CRUD, filtering and servicing")
public class VehicleController {

    private final VehicleService vehicleService;

    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @GetMapping
    @Operation(summary = "List vehicles", description = "Paged, optionally filtered by status and category")
    public PageResponse<VehicleResponse> list(@RequestParam(required = false) VehicleStatus status,
                                              @RequestParam(required = false) VehicleCategory category,
                                              @RequestParam(defaultValue = "0") @Min(0) int page,
                                              @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return vehicleService.list(status, category, page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one vehicle")
    public VehicleResponse get(@PathVariable Long id) {
        return vehicleService.get(id);
    }

    @PostMapping
    @Operation(summary = "Add a vehicle", description = "409 if the registration exists or the fleet is full (15)")
    public ResponseEntity<VehicleResponse> create(@Valid @RequestBody VehicleRequest request) {
        VehicleResponse created = vehicleService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update vehicle data", description = "Mileage and status are not changed here")
    public VehicleResponse update(@PathVariable Long id, @Valid @RequestBody VehicleRequest request) {
        return vehicleService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a vehicle", description = "Vehicles with history are retired instead of deleted")
    public void delete(@PathVariable Long id) {
        vehicleService.delete(id);
    }

    @GetMapping("/{id}/services")
    @Operation(summary = "Service history of a vehicle")
    public PageResponse<ServiceRecordResponse> services(@PathVariable Long id,
                                                        @RequestParam(defaultValue = "0") @Min(0) int page,
                                                        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return vehicleService.services(id, page, size);
    }

    @PostMapping("/{id}/service-completion")
    @Operation(summary = "Finish the service", description = "Closes the open service record, vehicle is AVAILABLE again")
    public VehicleResponse completeService(@PathVariable Long id) {
        return vehicleService.completeService(id);
    }
}
