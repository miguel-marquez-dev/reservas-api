package dev.miguelmarquez.reservas.auth;

import dev.miguelmarquez.reservas.auth.AuthDtos.LoginRequest;
import dev.miguelmarquez.reservas.auth.AuthDtos.RegisterRequest;
import dev.miguelmarquez.reservas.common.ConflictException;
import dev.miguelmarquez.reservas.staff.AppUser;
import dev.miguelmarquez.reservas.staff.AppUserRepository;
import dev.miguelmarquez.reservas.staff.Role;
import dev.miguelmarquez.reservas.tenant.Tenant;
import dev.miguelmarquez.reservas.tenant.TenantRepository;
import dev.miguelmarquez.reservas.tenant.TenantSwitcher;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final TenantRepository tenants;
    private final AppUserRepository users;
    private final TenantSwitcher tenantSwitcher;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(TenantRepository tenants, AppUserRepository users, TenantSwitcher tenantSwitcher,
                       PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.tenants = tenants;
        this.users = users;
        this.tenantSwitcher = tenantSwitcher;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    /** Crea la empresa y su primer usuario administrador en una sola transacción. */
    @Transactional
    public String register(RegisterRequest request) {
        if (tenants.existsBySlug(request.slug())) {
            throw new ConflictException("El identificador de empresa ya está en uso");
        }
        Tenant tenant = tenants.saveAndFlush(new Tenant(request.businessName(), request.slug()));
        tenantSwitcher.switchTo(tenant.getId());
        AppUser admin = users.save(new AppUser(request.email(), passwordEncoder.encode(request.password()),
                request.fullName(), Role.ADMIN));
        return tokenService.issue(admin);
    }

    /** Busca al usuario solo dentro de la empresa indicada: RLS impide ver usuarios de otras. */
    @Transactional(readOnly = true)
    public String login(LoginRequest request) {
        Tenant tenant = tenants.findBySlug(request.tenantSlug())
                .orElseThrow(() -> new BadCredentialsException("tenant"));
        tenantSwitcher.switchTo(tenant.getId());
        AppUser user = users.findByEmail(request.email().toLowerCase())
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("credenciales"));
        return tokenService.issue(user);
    }
}
