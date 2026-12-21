# Reservas API

API REST **multiempresa** para agendar citas (consultorios, gimnasios, barberías, spas…).
Cada empresa tiene sus propios usuarios, servicios y agenda, y **PostgreSQL garantiza con Row Level Security
que ninguna empresa pueda ver los datos de otra**, aunque el código tuviera un error.

![CI](https://github.com/miguel-marquez-dev/reservas-api/actions/workflows/ci.yml/badge.svg)
![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-336791)

## Qué demuestra este proyecto

- **Multi-tenancy con Row Level Security (RLS):** cada conexión fija `app.tenant_id` y las políticas de PostgreSQL filtran todas las consultas. La app se conecta con un rol sin privilegios de superusuario y las tablas usan `FORCE ROW LEVEL SECURITY`.
- **Autenticación JWT** (Spring Security, OAuth2 Resource Server) con roles `ADMIN` y `STAFF`.
- **Reglas de negocio en la base de datos:** una restricción de exclusión (`EXCLUDE USING gist`) impide que un empleado tenga dos citas que se encimen, incluso con peticiones simultáneas.
- **Migraciones con Flyway**, validación con Bean Validation y errores en formato estándar *Problem Details* (RFC 9457).
- **Pruebas de integración** contra PostgreSQL real y pruebas unitarias del dominio.
- **Docker Compose**, documentación **Swagger/OpenAPI** e integración continua con **GitHub Actions**.

## Arquitectura

```mermaid
flowchart LR
    C[Cliente] -->|JWT| F[Spring Security]
    F --> T[TenantFilter<br/>lee el tenant del token]
    T --> API[Controladores REST]
    API --> S[Servicios]
    S --> R[Repositorios JPA]
    R --> DS[TenantAwareDataSource<br/>set_config app.tenant_id]
    DS --> PG[(PostgreSQL<br/>políticas RLS)]
```

```mermaid
erDiagram
    TENANTS ||--o{ USERS : tiene
    TENANTS ||--o{ SERVICES : ofrece
    TENANTS ||--o{ APPOINTMENTS : agenda
    SERVICES ||--o{ APPOINTMENTS : "se reserva en"
    USERS ||--o{ APPOINTMENTS : atiende
```

## Cómo ejecutarlo

Requisitos: Docker.

```bash
git clone https://github.com/miguel-marquez-dev/reservas-api.git
cd reservas-api
docker compose up --build
```

- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html

### Sin Docker (desarrollo)

Necesitas Java 21 y PostgreSQL 16. Ejecuta `docker/init.sql` como superusuario para crear el rol y las bases, y luego:

```bash
./mvnw spring-boot:run
./mvnw verify   # pruebas (usan la base reservas_test)
```

## Ejemplo de uso

```bash
# 1. Registrar una empresa y su administrador (devuelve un token)
curl -X POST localhost:8080/api/auth/register -H 'Content-Type: application/json' -d '{
  "businessName": "Clínica Sol", "slug": "clinica-sol",
  "fullName": "Laura Gómez", "email": "admin@clinicasol.mx", "password": "password123"}'

TOKEN=...   # copia el accessToken

# 2. Crear un servicio
curl -X POST localhost:8080/api/services -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"name":"Consulta general","durationMinutes":30,"price":400}'

# 3. Agendar una cita (staffId sale de GET /api/staff)
curl -X POST localhost:8080/api/appointments -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{
  "serviceId":"<id>", "staffId":"<id>", "customerName":"Luis Pérez",
  "customerEmail":"luis@example.com", "startsAt":"2027-01-15T16:00:00Z"}'
```

## Endpoints

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| POST | `/api/auth/register` | público | Crea empresa + administrador |
| POST | `/api/auth/login` | público | Inicia sesión (`tenantSlug`, `email`, `password`) |
| GET | `/api/staff` | cualquiera | Lista el personal |
| POST | `/api/staff` | ADMIN | Agrega personal |
| GET | `/api/services` | cualquiera | Servicios activos |
| POST / PUT / DELETE | `/api/services/{id}` | ADMIN | Alta, edición y desactivación |
| GET | `/api/appointments?from=&to=&staffId=` | cualquiera | Agenda en un rango (máx. 62 días) |
| POST | `/api/appointments` | cualquiera | Agenda una cita (409 si se empalma) |
| POST | `/api/appointments/{id}/cancel` | cualquiera | Cancela |
| POST | `/api/appointments/{id}/complete` | cualquiera | Marca como atendida |

## Cómo funciona el aislamiento por empresa

1. El token JWT incluye el claim `tenant`.
2. `TenantFilter` lo guarda en `TenantContext` durante la petición.
3. `TenantAwareDataSource` ejecuta `set_config('app.tenant_id', ...)` cada vez que se toma una conexión del pool.
4. Las políticas de `V1__schema.sql` comparan `tenant_id` con ese valor en cada `SELECT`, `INSERT`, `UPDATE` y `DELETE`.

Si no hay tenant, la variable queda vacía y las tablas protegidas no devuelven filas. Hay una prueba que lo verifica.

## Próximas mejoras

- [ ] Endpoint de horarios disponibles por empleado y día
- [ ] Horario laboral por empleado
- [ ] Recordatorios por correo
- [ ] Paginación en la agenda

## Autor

**Miguel Márquez** · Desarrollador Backend · [GitHub](https://github.com/miguel-marquez-dev)
