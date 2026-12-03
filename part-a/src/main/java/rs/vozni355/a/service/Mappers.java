package rs.vozni355.a.service;

import rs.vozni355.a.config.BusinessRules;
import rs.vozni355.a.dto.ReservationResponse;
import rs.vozni355.a.dto.ServiceRecordResponse;
import rs.vozni355.a.dto.UserResponse;
import rs.vozni355.a.dto.VehicleResponse;
import rs.vozni355.a.model.AppUser;
import rs.vozni355.a.model.Reservation;
import rs.vozni355.a.model.ServiceRecord;
import rs.vozni355.a.model.Vehicle;

/** Model -> DTO. The REST layer only ever sees what comes out of here. */
final class Mappers {

    private Mappers() {
    }

    static VehicleResponse vehicle(Vehicle v, BusinessRules rules) {
        int untilService = Math.max(0, rules.serviceThresholdKm() - v.kmSinceService());
        return new VehicleResponse(v.id(), v.registration(), v.make(), v.model(), v.productionYear(),
                v.category(), v.status(), v.mileage(), v.lastServiceMileage(), untilService,
                v.dailyRate(), v.version());
    }

    static UserResponse user(AppUser u) {
        return new UserResponse(u.id(), u.username(), u.fullName(), u.createdAt());
    }

    static ReservationResponse reservation(Reservation r) {
        return new ReservationResponse(r.id(), r.vehicleId(), r.vehicleRegistration(), r.userId(), r.username(),
                r.startAt(), r.endAt(), r.status(), r.totalPrice(), r.createdAt(), r.returnedAt(),
                r.returnMileage());
    }

    static ServiceRecordResponse serviceRecord(ServiceRecord s) {
        return new ServiceRecordResponse(s.id(), s.vehicleId(), s.openedAt(), s.closedAt(),
                s.mileageAtOpen(), s.reason());
    }
}
