package dev.miguelmarquez.reservas.staff;

import dev.miguelmarquez.reservas.common.ConflictException;
import dev.miguelmarquez.reservas.staff.StaffDtos.CreateStaffRequest;
import dev.miguelmarquez.reservas.staff.StaffDtos.StaffResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/staff")
public class StaffController {

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;

    public StaffController(AppUserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<StaffResponse> list() {
        return users.findAllByOrderByFullNameAsc().stream().map(StaffResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public StaffResponse create(@Valid @RequestBody CreateStaffRequest request) {
        if (users.existsByEmail(request.email().toLowerCase())) {
            throw new ConflictException("Ya existe un usuario con ese correo");
        }
        AppUser user = new AppUser(request.email(), passwordEncoder.encode(request.password()),
                request.fullName(), request.role());
        return StaffResponse.from(users.save(user));
    }
}
