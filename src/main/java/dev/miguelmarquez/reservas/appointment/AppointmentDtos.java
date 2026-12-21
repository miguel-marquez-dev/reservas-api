package dev.miguelmarquez.reservas.appointment;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class AppointmentDtos {

    private AppointmentDtos() {
    }

    public record CreateAppointmentRequest(
            @NotNull UUID serviceId,
            @NotNull UUID staffId,
            @NotBlank @Size(max = 120) String customerName,
            @NotBlank @Email @Size(max = 160) String customerEmail,
            @NotNull @Future Instant startsAt,
            @Size(max = 500) String notes) {
    }

    public record AppointmentResponse(
            UUID id,
            UUID serviceId,
            String serviceName,
            UUID staffId,
            String staffName,
            String customerName,
            String customerEmail,
            Instant startsAt,
            Instant endsAt,
            AppointmentStatus status,
            String notes) {

        static AppointmentResponse from(Appointment a) {
            return new AppointmentResponse(a.getId(), a.getService().getId(), a.getService().getName(),
                    a.getStaff().getId(), a.getStaff().getFullName(), a.getCustomerName(), a.getCustomerEmail(),
                    a.getStartsAt(), a.getEndsAt(), a.getStatus(), a.getNotes());
        }
    }
}
