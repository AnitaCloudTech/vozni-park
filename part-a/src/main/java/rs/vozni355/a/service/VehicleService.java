package rs.vozni355.a.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import rs.vozni355.a.config.BusinessRules;
import rs.vozni355.a.dao.ReservationDao;
import rs.vozni355.a.dao.ServiceRecordDao;
import rs.vozni355.a.dao.VehicleDao;
import rs.vozni355.a.db.TransactionRunner;
import rs.vozni355.a.dto.PageResponse;
import rs.vozni355.a.dto.ServiceRecordResponse;
import rs.vozni355.a.dto.VehicleRequest;
import rs.vozni355.a.dto.VehicleResponse;
import rs.vozni355.a.exception.ConflictException;
import rs.vozni355.a.exception.ResourceNotFoundException;
import rs.vozni355.a.model.ServiceRecord;
import rs.vozni355.a.model.Vehicle;
import rs.vozni355.a.model.VehicleCategory;
import rs.vozni355.a.model.VehicleStatus;

public class VehicleService {

    private final TransactionRunner tx;
    private final VehicleDao vehicleDao;
    private final ReservationDao reservationDao;
    private final ServiceRecordDao serviceRecordDao;
    private final BusinessRules rules;

    public VehicleService(TransactionRunner tx, VehicleDao vehicleDao, ReservationDao reservationDao,
                          ServiceRecordDao serviceRecordDao, BusinessRules rules) {
        this.tx = tx;
        this.vehicleDao = vehicleDao;
        this.reservationDao = reservationDao;
        this.serviceRecordDao = serviceRecordDao;
        this.rules = rules;
    }

    public PageResponse<VehicleResponse> list(VehicleStatus status, VehicleCategory category, int page, int size) {
        Checks.paging(page, size);
        return tx.readOnly(c -> {
            long total = vehicleDao.count(c, status, category);
            List<VehicleResponse> items = vehicleDao.findPage(c, status, category, size, (long) page * size)
                    .stream().map(v -> Mappers.vehicle(v, rules)).toList();
            return PageResponse.of(items, page, size, total);
        });
    }

    public VehicleResponse get(long id) {
        return tx.readOnly(c -> Mappers.vehicle(load(c, id), rules));
    }

    public VehicleResponse create(VehicleRequest r) {
        Checks.vehicle(r);
        return tx.inTransaction(c -> {
            if (vehicleDao.registrationTaken(c, r.registration(), null)) {
                throw new ConflictException("Registration " + r.registration() + " already exists");
            }
            // locking count, otherwise two parallel creates could both take the 15th slot
            if (vehicleDao.lockAndCountNotRetired(c) >= rules.fleetCapacity()) {
                throw new ConflictException("Fleet capacity of " + rules.fleetCapacity() + " vehicles is reached");
            }
            int mileage = r.initialMileage() == null ? 0 : r.initialMileage();
            long id = vehicleDao.insert(c, r.registration(), r.make(), r.model(), r.productionYear(),
                    r.category(), mileage, r.dailyRate());
            return Mappers.vehicle(load(c, id), rules);
        });
    }

    public VehicleResponse update(long id, VehicleRequest r) {
        Checks.vehicle(r);
        return tx.inTransaction(c -> {
            Vehicle current = load(c, id);
            if (vehicleDao.registrationTaken(c, r.registration(), id)) {
                throw new ConflictException("Registration " + r.registration() + " already exists");
            }
            int rows = vehicleDao.update(c, id, current.version(), r.registration(), r.make(), r.model(),
                    r.productionYear(), r.category(), r.dailyRate());
            if (rows == 0) {
                throw concurrentChange(id);
            }
            return Mappers.vehicle(load(c, id), rules);
        });
    }

    /**
     * Vehicles with history are only retired (soft delete) so old reservations stay readable.
     * A vehicle nobody ever used is really deleted.
     */
    public void delete(long id) {
        tx.inTransaction(c -> {
            Vehicle v = load(c, id);
            if (reservationDao.existsActiveByVehicle(c, id)) {
                throw new ConflictException("Vehicle " + id + " has active reservations and can't be removed");
            }
            boolean hasHistory = reservationDao.existsByVehicle(c, id) || serviceRecordDao.countByVehicle(c, id) > 0;
            if (!hasHistory) {
                vehicleDao.delete(c, id);
            } else if (v.status() != VehicleStatus.RETIRED
                    && vehicleDao.updateStatus(c, id, v.version(), VehicleStatus.RETIRED) == 0) {
                throw concurrentChange(id);
            }
            return null;
        });
    }

    public PageResponse<ServiceRecordResponse> services(long vehicleId, int page, int size) {
        Checks.paging(page, size);
        return tx.readOnly(c -> {
            load(c, vehicleId);
            long total = serviceRecordDao.countByVehicle(c, vehicleId);
            List<ServiceRecordResponse> items = serviceRecordDao
                    .findPageByVehicle(c, vehicleId, size, (long) page * size)
                    .stream().map(Mappers::serviceRecord).toList();
            return PageResponse.of(items, page, size, total);
        });
    }

    /** Mechanic is done: close the open service record and reset the km counter. */
    public VehicleResponse completeService(long id) {
        return tx.inTransaction(c -> {
            Vehicle v = load(c, id);
            if (v.status() != VehicleStatus.IN_SERVICE) {
                throw new ConflictException("Vehicle " + id + " is not in service (status " + v.status() + ")");
            }
            Optional<ServiceRecord> open = serviceRecordDao.findOpen(c, id);
            if (open.isPresent()) {
                serviceRecordDao.close(c, open.get().id(), LocalDateTime.now());
            }
            if (vehicleDao.markServiced(c, id, v.version()) == 0) {
                throw concurrentChange(id);
            }
            return Mappers.vehicle(load(c, id), rules);
        });
    }

    private Vehicle load(Connection c, long id) throws SQLException {
        return vehicleDao.findById(c, id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle " + id + " not found"));
    }

    private static ConflictException concurrentChange(long id) {
        return new ConflictException("Vehicle " + id + " was modified concurrently, please retry");
    }
}
