package uy.topcat.pd_backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.SpringApplication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import uy.topcat.pd_backend.PdBackendApplication;
import uy.topcat.pd_backend.service.AuditoriaService;

import static org.junit.jupiter.api.Assertions.*;

/** Opt-in: requiere una base exclusiva de pruebas, sin tráfico concurrente. */
@EnabledIfEnvironmentVariable(named = "SIENEP_INTEGRATION_JDBC_URL", matches = ".+")
class LoginAuditIntegrationTest {
    private static final String PASSWORD = "Inicial123";
    private static final String WRONG = "Incorrecta456";
    private static final ObjectMapper JSON = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final String url = System.getenv("SIENEP_INTEGRATION_JDBC_URL");
    private final String dbUser = System.getenv().getOrDefault("SIENEP_INTEGRATION_DB_USER", "sienep_user");
    private final String dbPassword = System.getenv().getOrDefault("SIENEP_INTEGRATION_DB_PASSWORD", "admin");
    private final List<Account> accounts = new ArrayList<>();
    private final List<String> attemptedEmails = new ArrayList<>();

    record Account(long id, String email, String hash) {}
    record Event(String email, Long userId, String entity, String detail, String ip,
                 LocalDateTime time, boolean success) {}

    @Test
    @Timeout(120)
    void auditaIdentidadVerificadaYRechazos_persisteSinSecretosYFallaSiNoPuedeAuditar() throws Exception {
        try {
            Account first = createAccount("ADMIN", true);
            Account second = createAccount("FUNCIONARIO", true);
            Account inactive = createAccount("ESTUDIANTE", false);
            String unknown = newEmail();
            String rolledBackAttempt = newEmail();
            try (var app = SpringApplication.run(PdBackendApplication.class,
                    "--server.address=127.0.0.1", "--server.port=0", "--spring.datasource.url=" + url,
                    "--spring.datasource.username=" + dbUser, "--spring.datasource.password=" + dbPassword,
                    "--spring.jpa.hibernate.ddl-auto=validate", "--spring.main.banner-mode=off",
                    "--spring.devtools.restart.enabled=false", "--logging.level.root=WARN",
                    "--security.jwt.secret=auth03-isolated-integration-key-1234567890123456789")) {
                String base = "http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port");

                long marker = lastAuditId();
                LocalDateTime before = LocalDateTime.now();
                var response = login(base, first.email(), PASSWORD, null);
                String firstToken = token(response);
                assertSuccessful(singleEvent(marker), first, before, firstToken);

                String secondToken = token(login(base, second.email(), PASSWORD, null));
                marker = lastAuditId();
                before = LocalDateTime.now();
                String renewed = token(login(base, first.email(), PASSWORD, secondToken));
                assertSuccessful(singleEvent(marker), first, before, renewed, firstToken, secondToken);

                for (String email : List.of(first.email(), unknown, inactive.email())) {
                    marker = lastAuditId();
                    response = login(base, email, WRONG, secondToken);
                    assertRejectedLogin(response);
                    assertFailed(singleEvent(marker), email, firstToken, secondToken);
                }

                // También rechaza una cuenta inactiva aunque la contraseña sea correcta.
                marker = lastAuditId();
                assertRejectedLogin(login(base, inactive.email(), PASSWORD, null));
                assertFailed(singleEvent(marker), inactive.email(), firstToken, secondToken);

                // Una petición inválida se rechaza antes de procesar la autenticación.
                marker = lastAuditId();
                assertEquals(400, login(base, first.email(), "", null).statusCode());
                assertTrue(eventsAfter(marker).isEmpty());

                // La bitácora sobrevive al rollback de una transacción de quien la invoca.
                marker = lastAuditId();
                new TransactionTemplate(app.getBean(PlatformTransactionManager.class)).executeWithoutResult(status -> {
                    app.getBean(AuditoriaService.class).registrarLoginFallido(rolledBackAttempt);
                    status.setRollbackOnly();
                });
                assertFailed(singleEvent(marker), rolledBackAttempt, firstToken, secondToken);

                // Provoca un error real de INSERT solo para esta cuenta y quita la restricción después.
                String constraint = "auth03_test_" + UUID.randomUUID().toString().replace("-", "");
                try (var db = connect(); var statement = db.createStatement()) {
                    statement.execute("ALTER TABLE proyecto.auditoria ADD CONSTRAINT " + constraint
                            + " CHECK (usuario_email <> " + statement.enquoteLiteral(first.email()) + ") NOT VALID");
                    try {
                        marker = lastAuditId();
                        response = login(base, first.email(), PASSWORD, null);
                        assertEquals(500, response.statusCode());
                        assertFalse(JSON.readTree(response.body()).has("token"));
                        assertNoSecrets(response.body(), firstToken, secondToken);
                        assertTrue(eventsAfter(marker).isEmpty());
                    } finally {
                        statement.execute("ALTER TABLE proyecto.auditoria DROP CONSTRAINT " + constraint);
                    }
                }
                marker = lastAuditId();
                before = LocalDateTime.now();
                renewed = token(login(base, first.email(), PASSWORD, null));
                assertSuccessful(singleEvent(marker), first, before, renewed, firstToken, secondToken);
            }
        } finally {
            removeFixtures();
        }
    }

    private void assertSuccessful(Event event, Account account, LocalDateTime before, String... tokens) {
        assertEquals(account.email(), event.email());
        assertEquals(Long.valueOf(account.id()), event.userId());
        assertEquals("Usuario", event.entity());
        assertTrue(event.success());
        assertEquals("{}", event.detail());
        assertEquals("127.0.0.1", event.ip());
        assertFalse(event.time().isBefore(before.minusSeconds(1)));
        assertFalse(event.time().isAfter(LocalDateTime.now().plusSeconds(1)));
        assertNoSecrets(event.detail(), tokens);
    }

    private void assertFailed(Event event, String attemptedEmail, String... tokens) throws Exception {
        assertEquals("ANÓNIMO", event.email());
        assertNull(event.userId());
        assertEquals("Usuario", event.entity());
        assertFalse(event.success());
        assertNotNull(event.time());
        var detail = JSON.readTree(event.detail());
        assertEquals(2, detail.size());
        assertEquals(attemptedEmail, detail.path("emailIntentado").asText());
        assertEquals("CREDENCIALES_INVALIDAS", detail.path("motivo").asText());
        assertNoSecrets(event.detail(), tokens);
    }

    private void assertNoSecrets(String value, String... tokens) {
        assertFalse(value.contains(PASSWORD));
        assertFalse(value.contains(WRONG));
        for (Account account : accounts) assertFalse(value.contains(account.hash()), "No debe guardar hashes");
        for (String token : tokens) assertFalse(value.contains(token), "No debe guardar JWT");
    }

    private String token(HttpResponse<String> response) throws Exception {
        assertEquals(200, response.statusCode(), "Login con credenciales válidas");
        String token = JSON.readTree(response.body()).path("token").asText();
        assertFalse(token.isBlank());
        return token;
    }

    private void assertRejectedLogin(HttpResponse<String> response) throws Exception {
        assertEquals(401, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/json"));
        assertEquals("Bearer", response.headers().firstValue("WWW-Authenticate").orElse(""));
        var body = JSON.readTree(response.body());
        assertEquals(5, body.size());
        assertFalse(body.path("timestamp").asText().isBlank());
        assertEquals(401, body.path("status").asInt());
        assertEquals("Unauthorized", body.path("error").asText());
        assertEquals("Credenciales inválidas.", body.path("message").asText());
        assertEquals("/api/auth/v1/login", body.path("path").asText());
        assertNoSecrets(response.body());
    }

    private HttpResponse<String> login(String base, String email, String password, String previousToken) throws Exception {
        var request = HttpRequest.newBuilder(URI.create(base + "/api/auth/v1/login"))
                .timeout(Duration.ofSeconds(20)).header("Content-Type", "application/json")
                .header("X-Forwarded-For", "203.0.113.99")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(Map.of("email", email, "password", password))));
        if (previousToken != null) request.header("Authorization", "Bearer " + previousToken);
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private long lastAuditId() throws Exception {
        try (var db = connect(); var statement = db.createStatement();
             var rows = statement.executeQuery("SELECT COALESCE(MAX(id_auditoria), 0) FROM proyecto.auditoria")) {
            assertTrue(rows.next());
            return rows.getLong(1);
        }
    }

    private Event singleEvent(long marker) throws Exception {
        List<Event> events = eventsAfter(marker);
        assertEquals(1, events.size(), "Exactamente un LOGIN por intento procesado");
        return events.getFirst();
    }

    private List<Event> eventsAfter(long marker) throws Exception {
        try (var db = connect(); var query = db.prepareStatement("""
                SELECT usuario_email, id_entidad, entidad, detalle, direccion_ip, fecha_hora, exitoso
                FROM proyecto.auditoria WHERE operacion = 'LOGIN' AND id_auditoria > ? ORDER BY id_auditoria
                """)) {
            query.setLong(1, marker);
            try (var rows = query.executeQuery()) {
                var events = new ArrayList<Event>();
                while (rows.next()) {
                    events.add(new Event(rows.getString(1), rows.getObject(2, Long.class), rows.getString(3),
                            rows.getString(4), rows.getString(5), rows.getTimestamp(6).toLocalDateTime(), rows.getBoolean(7)));
                }
                return events;
            }
        }
    }

    private Connection connect() throws Exception {
        return DriverManager.getConnection(url, dbUser, dbPassword);
    }

    private String newEmail() {
        String email = "auth03-" + UUID.randomUUID().toString().replace("-", "") + "@example.invalid";
        attemptedEmails.add(email);
        return email;
    }

    private Account createAccount(String role, boolean active) throws Exception {
        String email = newEmail();
        String hash = new BCryptPasswordEncoder().encode(PASSWORD);
        try (var db = connect(); var insert = db.prepareStatement("""
                INSERT INTO proyecto.usuarios (nombre, apellido, email, cedula, password, activo, id_rol)
                VALUES ('Prueba', 'Auth', ?, ?, ?, ?,
                        (SELECT id_rol FROM proyecto.roles WHERE nombre = ?)) RETURNING id_usuario
                """)) {
            insert.setString(1, email);
            insert.setString(2, UUID.randomUUID().toString().replace("-", "").substring(0, 20));
            insert.setString(3, hash);
            insert.setBoolean(4, active);
            insert.setString(5, role);
            try (var row = insert.executeQuery()) {
                assertTrue(row.next());
                Account account = new Account(row.getLong(1), email, hash);
                accounts.add(account);
                return account;
            }
        }
    }

    private void removeFixtures() throws Exception {
        try (var db = connect()) {
            for (String email : attemptedEmails) {
                try (var delete = db.prepareStatement("DELETE FROM proyecto.auditoria WHERE operacion = 'LOGIN' AND (usuario_email = ? OR detalle LIKE ?)")) {
                    delete.setString(1, email);
                    delete.setString(2, "%" + email + "%");
                    delete.executeUpdate();
                }
            }
            for (Account account : accounts) {
                try (var delete = db.prepareStatement("DELETE FROM proyecto.usuarios WHERE id_usuario = ?")) {
                    delete.setLong(1, account.id());
                    delete.executeUpdate();
                }
            }
        }
    }
}
