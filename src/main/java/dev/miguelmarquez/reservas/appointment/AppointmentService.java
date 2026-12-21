package dev.miguelmarquez.reservas.appointment;

import dev.miguelmarquez.reservas.appointment.AppointmentDtos.AppointmentResponse;
import dev.miguelmarquez.reservas.appointment.AppointmentDtos.CreateAppointmentRequest;
import dev.miguelmarquez.reservas.catalog.ServiceOffering;
import dev.miguelmarquez.reservas.catalog.ServiceOfferingRepository;
import dev.miguelmarquez.reservas.common.ConflictException;
import dev.miguelmarquez.reservas.common.NotFoundException;
import dev.miguelmarquez.reservas.staff.AppUser;
import dev.miguelmarquez.reservas.staff.AppUserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {

    static final Duration MAX_RANGE = Duration.ofDays(62);

    private final AppointmentRepository appointments;
    private final ServiceOfferingRepository services;
    private final AppUserRepository users;

    public AppointmentService(AppointmentRepository appointments, ServiceOfferingRepository services,
                              AppUserRepository users) {
        this.appointments = appointments;
        this.services = services;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> list(Instant from, Instant to, UUID staffId) {
        if (!to.isAfter(from) || Duration.between(from, to).compareTo(MAX_RANGE) > 0) {
            throw new IllegalArgumentException("El rango debe ser válido y de máximo 62 días");
        }
        return appointments.findInRange(from, to, staffId).stream().map(AppointmentResponse::from).toList();
    }

    @Transactional
    public AppointmentResponse create(CreateAppointmentRequest request) {
        ServiceOffering service = services.findById(request.serviceId())
                .filter(ServiceOffering::isActive)
                .orElseThrow(() -> new NotFoundException("Servicio no encontrado"));
        AppUser staff = users.findById(request.staffId())
                .orElseThrow(() -> new NotFoundException("Empleado no encontrado"));
        Appointment appointment = new Appointment(service, staff, request.customerName(), request.customerEmail(),
                request.startsAt(), request.notes());
        try {
            appointments.saveAndFlush(appointment);
        } catch (DataIntegrityViolationException ex) {
            if (isOverlap(ex)) {
                throw new ConflictException("El empleado ya tiene una cita en ese horario");
            }
            throw ex;
        }
        return AppointmentResponse.from(appointment);
    }

    @Transactional
    public AppointmentResponse cancel(UUID id) {
        Appointment a = find(id);
        a.cancel();
        return AppointmentResponse.from(a);
    }

    @Transactional
    public AppointmentResponse complete(UUID id) {
        Appointment a = find(id);
        a.complete();
        return AppointmentResponse.from(a);
    }

    private Appointment find(UUID id) {
        return appointments.findById(id).orElseThrow(() -> new NotFoundException("Cita no encontrada"));
    }

    /** La restricción de exclusión de PostgreSQL es la que realmente garantiza que no haya empalmes. */
    private static boolean isOverlap(DataIntegrityViolationException ex) {
        Throwable cause = ex.getMostSpecificCause();
        return cause.getMessage() != null && cause.getMessage().contains("appointments_no_overlap");
    }
}
