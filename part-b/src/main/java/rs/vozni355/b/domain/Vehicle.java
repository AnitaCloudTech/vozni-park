package rs.vozni355.b.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Mapped onto the existing vehicles table (ddl-auto=validate).
 *
 * Note on the enums: since Hibernate 6.2 an @Enumerated(STRING) field on MySQL is
 * expected to be a native ENUM column, and validation fails against our VARCHAR(20).
 * @JdbcTypeCode(SqlTypes.VARCHAR) tells Hibernate to treat it as a plain string column.
 */
@Entity
@Table(name = "vehicles")
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String registration;

    @Column(nullable = false, length = 50)
    private String make;

    @Column(nullable = false, length = 50)
    private String model;

    @Column(name = "production_year", nullable = false)
    private Integer productionYear;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private VehicleCategory category;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private VehicleStatus status;

    @Column(nullable = false)
    private Integer mileage;

    @Column(name = "last_service_mileage", nullable = false)
    private Integer lastServiceMileage;

    @Column(name = "daily_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal dailyRate;

    @Column(name = "last_reserved_at")
    private LocalDateTime lastReservedAt;

    // Hibernate adds "and version = ?" to every UPDATE of this entity and bumps it
    @Version
    @Column(nullable = false)
    private Long version;

    protected Vehicle() {
        // for JPA
    }

    public Vehicle(String registration, String make, String model, int productionYear,
                   VehicleCategory category, BigDecimal dailyRate, int mileage) {
        this.registration = registration;
        this.make = make;
        this.model = model;
        this.productionYear = productionYear;
        this.category = category;
        this.dailyRate = dailyRate;
        this.mileage = mileage;
        this.lastServiceMileage = mileage;
        this.status = VehicleStatus.AVAILABLE;
    }

    public int kmSinceService() {
        return mileage - lastServiceMileage;
    }

    public void markServiced() {
        this.lastServiceMileage = this.mileage;
        this.status = VehicleStatus.AVAILABLE;
    }

    public Long getId() {
        return id;
    }

    public String getRegistration() {
        return registration;
    }

    public void setRegistration(String registration) {
        this.registration = registration;
    }

    public String getMake() {
        return make;
    }

    public void setMake(String make) {
        this.make = make;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public Integer getProductionYear() {
        return productionYear;
    }

    public void setProductionYear(Integer productionYear) {
        this.productionYear = productionYear;
    }

    public VehicleCategory getCategory() {
        return category;
    }

    public void setCategory(VehicleCategory category) {
        this.category = category;
    }

    public VehicleStatus getStatus() {
        return status;
    }

    public void setStatus(VehicleStatus status) {
        this.status = status;
    }

    public Integer getMileage() {
        return mileage;
    }

    public void setMileage(Integer mileage) {
        this.mileage = mileage;
    }

    public Integer getLastServiceMileage() {
        return lastServiceMileage;
    }

    public BigDecimal getDailyRate() {
        return dailyRate;
    }

    public void setDailyRate(BigDecimal dailyRate) {
        this.dailyRate = dailyRate;
    }

    public LocalDateTime getLastReservedAt() {
        return lastReservedAt;
    }

    public void setLastReservedAt(LocalDateTime lastReservedAt) {
        this.lastReservedAt = lastReservedAt;
    }

    public Long getVersion() {
        return version;
    }
}
