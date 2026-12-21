package dev.miguelmarquez.reservas.auth;

import dev.miguelmarquez.reservas.auth.AuthDtos.LoginRequest;
import dev.miguelmarquez.reservas.auth.AuthDtos.RegisterRequest;
import dev.miguelmarquez.reservas.auth.AuthDtos.TokenResponse;
import dev.miguelmarquez.reservas.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public TokenResponse register(@Valid @RequestBody RegisterRequest request) {
        try {
            return TokenResponse.bearer(authService.register(request));
        } finally {
            TenantContext.clear();
        }
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        try {
            return TokenResponse.bearer(authService.login(request));
        } finally {
            TenantContext.clear();
        }
    }
}
