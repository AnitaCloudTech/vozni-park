package rs.vozni355.b.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import rs.vozni355.b.domain.Vehicle;
import rs.vozni355.b.domain.VehicleCategory;
import rs.vozni355.b.domain.VehicleStatus;

/** If the entities don't match schema.sql, this context won't even start (ddl-auto=validate). */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class VehicleRepositoryTest {

    @Autowired
    private VehicleRepository vehicleRepository;

    @Test
    void specificationFiltersByStatusAndCategory() {
        Page<Vehicle> page = vehicleRepository.findAll(
                VehicleSpecs.filter(VehicleStatus.AVAILABLE, VehicleCategory.VAN), PageRequest.of(0, 50));

        // data.sql has two available vans: NS-355-VA and NS-355-VB
        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent())
                .allMatch(v -> v.getStatus() == VehicleStatus.AVAILABLE && v.getCategory() == VehicleCategory.VAN)
                .extracting(Vehicle::getRegistration)
                .allMatch(reg -> reg.contains("355"));
    }

    @Test
    void nullFiltersMeanNoFilter() {
        long all = vehicleRepository.count();
        assertThat(vehicleRepository.findAll(VehicleSpecs.filter(null, null), PageRequest.of(0, 100))
                .getTotalElements()).isEqualTo(all);
    }

    @Test
    void retiredVehiclesAreNotCountedInFleet() {
        long active = vehicleRepository.findAll().stream().filter(v -> v.getStatus() != VehicleStatus.RETIRED).count();
        assertThat(vehicleRepository.countByStatusNot(VehicleStatus.RETIRED)).isEqualTo(active);
    }

    @Test
    void lockingLookupReturnsTheVehicle() {
        assertThat(vehicleRepository.findByIdForUpdate(10L))
                .get()
                .extracting(Vehicle::getRegistration)
                .isEqualTo("LT-355-01");
    }
}
