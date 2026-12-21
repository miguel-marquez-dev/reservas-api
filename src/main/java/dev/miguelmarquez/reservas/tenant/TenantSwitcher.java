package dev.miguelmarquez.reservas.tenant;

import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Cambia el tenant dentro de una transacción ya abierta (por ejemplo, al registrar una
 * empresa nueva y crear su primer usuario en la misma transacción).
 */
@Component
public class TenantSwitcher {

    private final EntityManager entityManager;

    public TenantSwitcher(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void switchTo(UUID tenantId) {
        TenantContext.set(tenantId);
        entityManager.createNativeQuery("select set_config('app.tenant_id', ?1, false)")
                .setParameter(1, tenantId.toString())
                .getSingleResult();
    }
}
