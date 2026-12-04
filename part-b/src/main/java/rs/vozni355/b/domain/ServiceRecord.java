package rs.vozni355.b.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "service_records")
public class ServiceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @Column(name = "opened_at", nullable = false)
    private LocalDateTime openedAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @Column(name = "mileage_at_open", nullable = false)
    private Integer mileageAtOpen;

    @Column(nullable = false, length = 200)
    private String reason;

    protected ServiceRecord() {
    }

    public ServiceRecord(Vehicle vehicle, LocalDateTime openedAt, int mileageAtOpen, String reason) {
        this.vehicle = vehicle;
        this.openedAt = openedAt;
        this.mileageAtOpen = mileageAtOpen;
        this.reason = reason;
    }

    public void close(LocalDateTime when) {
        this.closedAt = when;
    }

    public Long getId() {
        return id;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public LocalDateTime getOpenedAt() {
        return openedAt;
    }

    public LocalDateTime getClosedAt() {
        return closedAt;
    }

    public Integer getMileageAtOpen() {
        return mileageAtOpen;
    }

    public String getReason() {
        return reason;
    }
}
