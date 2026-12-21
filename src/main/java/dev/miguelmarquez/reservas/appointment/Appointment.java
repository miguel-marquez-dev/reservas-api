package dev.miguelmarquez.reservas.appointment;

import dev.miguelmarquez.reservas.catalog.ServiceOffering;
import dev.miguelmarquez.reservas.common.ConflictException;
import dev.miguelmarquez.reservas.staff.AppUser;
import dev.miguelmarquez.reservas.tenant.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "appointments")
public class Appointment extends TenantScopedEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id")
    private ServiceOffering service;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "staff_id")
    private AppUser staff;

    @Column(name = "customer_name", nullable = false)
    private String customerName;

    @Column(name = "customer_email", nullable = false)
    private String customerEmail;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AppointmentStatus status = AppointmentStatus.SCHEDULED;

    private String notes;

    protected Appointment() {
    }

    public Appointment(ServiceOffering service, AppUser staff, String customerName, String customerEmail,
                       Instant startsAt, String notes) {
        this.id = UUID.randomUUID();
        this.service = service;
        this.staff = staff;
        this.customerName = customerName;
        this.customerEmail = customerEmail.toLowerCase();
        this.startsAt = startsAt;
        this.endsAt = startsAt.plusSeconds(service.getDurationMinutes() * 60L);
        this.notes = notes;
    }

    public void cancel() {
        if (status != AppointmentStatus.SCHEDULED) {
            throw new ConflictException("Solo se pueden cancelar citas programadas");
        }
        status = AppointmentStatus.CANCELLED;
    }

    public void complete() {
        if (status != AppointmentStatus.SCHEDULED) {
            throw new ConflictException("Solo se pueden completar citas programadas");
        }
        status = AppointmentStatus.COMPLETED;
    }

    public UUID getId() {
        return id;
    }

    public ServiceOffering getService() {
        return service;
    }

    public AppUser getStaff() {
        return staff;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public String getNotes() {
        return notes;
    }
}
