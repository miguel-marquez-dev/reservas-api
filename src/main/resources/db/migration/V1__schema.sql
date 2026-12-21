-- Esquema base: cada tabla de negocio lleva tenant_id y queda protegida con Row Level Security.
CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE tenants (
    id         uuid PRIMARY KEY,
    name       varchar(120) NOT NULL,
    slug       varchar(60)  NOT NULL UNIQUE,
    created_at timestamptz  NOT NULL DEFAULT now()
);

CREATE TABLE users (
    id            uuid PRIMARY KEY,
    tenant_id     uuid         NOT NULL REFERENCES tenants (id),
    email         varchar(160) NOT NULL,
    password_hash varchar(100) NOT NULL,
    full_name     varchar(120) NOT NULL,
    role          varchar(10)  NOT NULL CHECK (role IN ('ADMIN', 'STAFF')),
    created_at    timestamptz  NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, email)
);

CREATE TABLE services (
    id               uuid PRIMARY KEY,
    tenant_id        uuid          NOT NULL REFERENCES tenants (id),
    name             varchar(120)  NOT NULL,
    duration_minutes int           NOT NULL CHECK (duration_minutes BETWEEN 5 AND 480),
    price            numeric(10,2) NOT NULL CHECK (price >= 0),
    active           boolean       NOT NULL DEFAULT true
);

CREATE TABLE appointments (
    id             uuid PRIMARY KEY,
    tenant_id      uuid         NOT NULL REFERENCES tenants (id),
    service_id     uuid         NOT NULL REFERENCES services (id),
    staff_id       uuid         NOT NULL REFERENCES users (id),
    customer_name  varchar(120) NOT NULL,
    customer_email varchar(160) NOT NULL,
    starts_at      timestamptz  NOT NULL,
    ends_at        timestamptz  NOT NULL,
    status         varchar(10)  NOT NULL DEFAULT 'SCHEDULED'
                   CHECK (status IN ('SCHEDULED', 'CANCELLED', 'COMPLETED')),
    notes          varchar(500),
    created_at     timestamptz  NOT NULL DEFAULT now(),
    CHECK (ends_at > starts_at),
    -- Un mismo empleado no puede tener dos citas activas que se encimen.
    CONSTRAINT appointments_no_overlap EXCLUDE USING gist (
        staff_id WITH =,
        tstzrange(starts_at, ends_at) WITH &&
    ) WHERE (status <> 'CANCELLED')
);

CREATE INDEX idx_users_tenant ON users (tenant_id);
CREATE INDEX idx_services_tenant ON services (tenant_id);
CREATE INDEX idx_appointments_tenant_start ON appointments (tenant_id, starts_at);

-- Row Level Security: la aplicación fija app.tenant_id en cada conexión
-- y PostgreSQL filtra todas las consultas por ese valor.
ALTER TABLE users        ENABLE ROW LEVEL SECURITY;
ALTER TABLE services     ENABLE ROW LEVEL SECURITY;
ALTER TABLE appointments ENABLE ROW LEVEL SECURITY;
ALTER TABLE users        FORCE ROW LEVEL SECURITY;
ALTER TABLE services     FORCE ROW LEVEL SECURITY;
ALTER TABLE appointments FORCE ROW LEVEL SECURITY;

CREATE POLICY tenant_isolation ON users
    USING (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid);
CREATE POLICY tenant_isolation ON services
    USING (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid);
CREATE POLICY tenant_isolation ON appointments
    USING (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid);
