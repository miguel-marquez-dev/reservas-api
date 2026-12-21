package dev.miguelmarquez.reservas.tenant;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import java.util.UUID;

/** Base para entidades que pertenecen a una empresa: el tenant se asigna solo al guardar. */
@MappedSuperclass
public abstract class TenantScopedEntity {

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @PrePersist
    void assignTenant() {
        if (tenantId == null) {
            tenantId = TenantContext.require();
        }
    }

    public UUID getTenantId() {
        return tenantId;
    }
}
