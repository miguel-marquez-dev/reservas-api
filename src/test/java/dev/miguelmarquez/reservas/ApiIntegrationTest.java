package dev.miguelmarquez.reservas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Pruebas de punta a punta contra un PostgreSQL real (con RLS activo).
 * Cada prueba crea sus propias empresas con identificadores únicos, así no dependen entre sí.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void adminRegistersCreatesServiceAndListsIt() throws Exception {
        String token = register("Clínica Sol");

        String id = createService(token, "Consulta general", 30);

        call(get("/api/services"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].name").value("Consulta general"));
    }

    @Test
    void tenantsCannotSeeEachOthersData() throws Exception {
        String tokenA = register("Gimnasio A");
        String tokenB = register("Gimnasio B");
        String serviceA = createService(tokenA, "Clase de spinning", 45);

        call(get("/api/services"), tokenB)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        call(get("/api/services/" + serviceA), tokenB)
                .andExpect(status().isNotFound());
        call(get("/api/staff"), tokenB)
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void rowLevelSecurityHidesRowsWhenNoTenantIsSet() throws Exception {
        String token = register("Barbería Norte");
        createService(token, "Corte", 30);

        Integer visible = jdbc.queryForObject("select count(*) from services", Integer.class);
        Boolean superuser = jdbc.queryForObject("select rolsuper from pg_roles where rolname = current_user",
                Boolean.class);

        assertThat(superuser).as("la app no debe conectarse como superusuario").isFalse();
        assertThat(visible).isZero();
    }

    @Test
    void overlappingAppointmentsForSameStaffAreRejected() throws Exception {
        String token = register("Spa Luna");
        String service = createService(token, "Masaje", 60);
        String staffId = JsonPath.read(call(get("/api/staff"), token)
                .andReturn().getResponse().getContentAsString(), "$[0].id");
        Instant start = Instant.now().plus(3, ChronoUnit.DAYS).truncatedTo(ChronoUnit.HOURS);

        String first = book(token, service, staffId, start).andExpect(status().isCreated())
                .andExpect(jsonPath("$.endsAt").value(start.plus(60, ChronoUnit.MINUTES).toString()))
                .andReturn().getResponse().getContentAsString();

        book(token, service, staffId, start.plus(30, ChronoUnit.MINUTES))
                .andExpect(status().isConflict());

        call(post("/api/appointments/" + JsonPath.read(first, "$.id") + "/cancel"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        book(token, service, staffId, start.plus(30, ChronoUnit.MINUTES))
                .andExpect(status().isCreated());

        call(get("/api/appointments")
                .param("from", start.toString())
                .param("to", start.plus(1, ChronoUnit.DAYS).toString()), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void staffUsersCannotManageServices() throws Exception {
        String slug = uniqueSlug();
        String adminToken = register("Consultorio Dental", slug);
        call(post("/api/staff").contentType(MediaType.APPLICATION_JSON).content("""
                {"fullName":"Ana López","email":"ana@example.com","password":"password123","role":"STAFF"}
                """), adminToken).andExpect(status().isCreated());

        String staffToken = login(slug, "ana@example.com", "password123");

        call(post("/api/services").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Limpieza","durationMinutes":40,"price":500}
                """), staffToken).andExpect(status().isForbidden());
        call(get("/api/services"), staffToken).andExpect(status().isOk());
    }

    @Test
    void invalidCredentialsAndMissingTokenAreRejected() throws Exception {
        String slug = uniqueSlug();
        register("Estudio Foto", slug);

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"tenantSlug":"%s","email":"admin@example.com","password":"incorrecta"}
                """.formatted(slug))).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/services")).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidRequestReturnsProblemDetail() throws Exception {
        String token = register("Veterinaria Paz");

        call(post("/api/services").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"","durationMinutes":1,"price":-5}
                """), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // ---------- helpers ----------

    private String register(String businessName) throws Exception {
        return register(businessName, uniqueSlug());
    }

    private String register(String businessName, String slug) throws Exception {
        String body = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"businessName":"%s","slug":"%s","fullName":"Admin","email":"admin@example.com","password":"password123"}
                        """.formatted(businessName, slug)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    private String login(String slug, String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"tenantSlug":"%s","email":"%s","password":"%s"}
                        """.formatted(slug, email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    private String createService(String token, String name, int minutes) throws Exception {
        String body = call(post("/api/services").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"%s","durationMinutes":%d,"price":350.00}
                        """.formatted(name, minutes)), token)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions book(String token, String serviceId, String staffId, Instant start) throws Exception {
        return call(post("/api/appointments").contentType(MediaType.APPLICATION_JSON).content("""
                {"serviceId":"%s","staffId":"%s","customerName":"Luis Pérez",
                 "customerEmail":"luis@example.com","startsAt":"%s"}
                """.formatted(serviceId, staffId, start)), token);
    }

    private ResultActions call(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + token));
    }

    private static String uniqueSlug() {
        return "test-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
