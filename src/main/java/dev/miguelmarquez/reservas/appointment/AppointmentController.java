package dev.miguelmarquez.reservas.appointment;

import dev.miguelmarquez.reservas.appointment.AppointmentDtos.AppointmentResponse;
import dev.miguelmarquez.reservas.appointment.AppointmentDtos.CreateAppointmentRequest;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService service;

    public AppointmentController(AppointmentService service) {
        this.service = service;
    }

    /** Agenda en un rango de fechas (ISO-8601, por ejemplo 2027-01-10T00:00:00Z). */
    @GetMapping
    public List<AppointmentResponse> list(@RequestParam Instant from, @RequestParam Instant to,
                                          @RequestParam(required = false) UUID staffId) {
        return service.list(from, to, staffId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentResponse create(@Valid @RequestBody CreateAppointmentRequest request) {
        return service.create(request);
    }

    @PostMapping("/{id}/cancel")
    public AppointmentResponse cancel(@PathVariable UUID id) {
        return service.cancel(id);
    }

    @PostMapping("/{id}/complete")
    public AppointmentResponse complete(@PathVariable UUID id) {
        return service.complete(id);
    }
}
