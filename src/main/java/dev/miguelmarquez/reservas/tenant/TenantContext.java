package dev.miguelmarquez.reservas.tenant;

import java.util.Optional;
import java.util.UUID;

/** Guarda la empresa (tenant) de la petición actual en el hilo que la atiende. */
public final class TenantContext {

    private static final ThreadLocal<UUID> CURRENT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(UUID tenantId) {
        CURRENT.set(tenantId);
    }

    public static Optional<UUID> get() {
        return Optional.ofNullable(CURRENT.get());
    }

    public static UUID require() {
        return get().orElseThrow(() -> new IllegalStateException("No hay tenant en el contexto"));
    }

    public static void clear() {
        CURRENT.remove();
    }
}
