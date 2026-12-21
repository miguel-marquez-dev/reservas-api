package dev.miguelmarquez.reservas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.miguelmarquez.reservas.appointment.Appointment;
import dev.miguelmarquez.reservas.appointment.AppointmentStatus;
import dev.miguelmarquez.reservas.catalog.ServiceOffering;
import dev.miguelmarquez.reservas.common.ConflictException;
import dev.miguelmarquez.reservas.staff.AppUser;
import dev.miguelmarquez.reservas.staff.Role;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Pruebas unitarias de las reglas de negocio de una cita (sin base de datos). */
class AppointmentTest {

    private final ServiceOffering service = new ServiceOffering("Consulta", 45, new BigDecimal("400.00"));
    private final AppUser staff = new AppUser("dra@example.com", "hash", "Dra. Ruiz", Role.STAFF);
    private final Instant start = Instant.parse("2027-01-15T16:00:00Z");

    @Test
    void endTimeIsCalculatedFromServiceDuration() {
        Appointment a = new Appointment(service, staff, "Luis", "LUIS@Example.com", start, null);

        assertThat(a.getEndsAt()).isEqualTo(Instant.parse("2027-01-15T16:45:00Z"));
        assertThat(a.getCustomerEmail()).isEqualTo("luis@example.com");
        assertThat(a.getStatus()).isEqualTo(AppointmentStatus.SCHEDULED);
    }

    @Test
    void cancelledAppointmentCannotBeCompleted() {
        Appointment a = new Appointment(service, staff, "Luis", "luis@example.com", start, null);
        a.cancel();

        assertThatThrownBy(a::complete).isInstanceOf(ConflictException.class);
    }

    @Test
    void completedAppointmentCannotBeCancelled() {
        Appointment a = new Appointment(service, staff, "Luis", "luis@example.com", start, null);
        a.complete();

        assertThatThrownBy(a::cancel).isInstanceOf(ConflictException.class);
    }
}
