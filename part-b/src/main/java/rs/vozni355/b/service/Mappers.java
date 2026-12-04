package rs.vozni355.b.service;

import rs.vozni355.b.config.AppProperties;
import rs.vozni355.b.domain.AppUser;
import rs.vozni355.b.domain.Reservation;
import rs.vozni355.b.domain.ServiceRecord;
import rs.vozni355.b.domain.Vehicle;
import rs.vozni355.b.web.dto.ReservationResponse;
import rs.vozni355.b.web.dto.ServiceRecordResponse;
import rs.vozni355.b.web.dto.UserResponse;
import rs.vozni355.b.web.dto.VehicleResponse;

/**
 * Entity -> DTO. Called inside the service transaction, because with open-in-view=false
 * a lazy association touched later (in the controller) would throw LazyInitializationException.
 */
final class Mappers {

    private Mappers() {
    }

    static VehicleResponse vehicle(Vehicle v, AppProperties.Rules rules) {
        int untilService = Math.max(0, rules.serviceThresholdKm() - v.kmSinceService());
        return new VehicleResponse(v.getId(), v.getRegistration(), v.getMake(), v.getModel(),
                v.getProductionYear(), v.getCategory(), v.getStatus(), v.getMileage(),
                v.getLastServiceMileage(), untilService, v.getDailyRate(), v.getVersion());
    }

    static UserResponse user(AppUser u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getFullName(), u.getCreatedAt());
    }

    static ReservationResponse reservation(Reservation r) {
        return new ReservationResponse(r.getId(), r.getVehicle().getId(), r.getVehicle().getRegistration(),
                r.getUser().getId(), r.getUser().getUsername(), r.getStartAt(), r.getEndAt(), r.getStatus(),
                r.getTotalPrice(), r.getCreatedAt(), r.getReturnedAt(), r.getReturnMileage());
    }

    static ServiceRecordResponse serviceRecord(ServiceRecord s) {
        // getVehicle().getId() doesn't initialize the proxy, the id is already known
        return new ServiceRecordResponse(s.getId(), s.getVehicle().getId(), s.getOpenedAt(), s.getClosedAt(),
                s.getMileageAtOpen(), s.getReason());
    }
}
