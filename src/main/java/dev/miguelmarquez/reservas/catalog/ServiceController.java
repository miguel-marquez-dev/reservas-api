package dev.miguelmarquez.reservas.catalog;

import dev.miguelmarquez.reservas.catalog.ServiceDtos.ServiceRequest;
import dev.miguelmarquez.reservas.catalog.ServiceDtos.ServiceResponse;
import dev.miguelmarquez.reservas.common.NotFoundException;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/services")
public class ServiceController {

    private final ServiceOfferingRepository services;

    public ServiceController(ServiceOfferingRepository services) {
        this.services = services;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<ServiceResponse> list() {
        return services.findByActiveTrueOrderByNameAsc().stream().map(ServiceResponse::from).toList();
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ServiceResponse get(@PathVariable UUID id) {
        return ServiceResponse.from(find(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ServiceResponse create(@Valid @RequestBody ServiceRequest request) {
        ServiceOffering s = new ServiceOffering(request.name(), request.durationMinutes(), request.price());
        return ServiceResponse.from(services.save(s));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ServiceResponse update(@PathVariable UUID id, @Valid @RequestBody ServiceRequest request) {
        ServiceOffering s = find(id);
        s.update(request.name(), request.durationMinutes(), request.price());
        return ServiceResponse.from(s);
    }

    /** No se borra para no romper el historial de citas: solo se desactiva. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void deactivate(@PathVariable UUID id) {
        find(id).deactivate();
    }

    private ServiceOffering find(UUID id) {
        return services.findById(id).orElseThrow(() -> new NotFoundException("Servicio no encontrado"));
    }
}
