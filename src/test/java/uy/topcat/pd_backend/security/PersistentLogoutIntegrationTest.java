package uy.topcat.pd_backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import uy.topcat.pd_backend.PdBackendApplication;

import static org.junit.jupiter.api.Assertions.*;

/** Opt-in: base exclusiva preparada con db/, sin tráfico concurrente. */
@EnabledIfEnvironmentVariable(named = "SIENEP_INTEGRATION_JDBC_URL", matches = ".+")
@Timeout(180)
class PersistentLogoutIntegrationTest {
    private static final String PASSWORD = "Inicial123";
    private static final String SECRET = "auth04-persistent-logout-test-key-123456789012345678901234567";
    private static final ObjectMapper JSON = new ObjectMapper();
    private final String url = System.getenv("SIENEP_INTEGRATION_JDBC_URL");
    private final String dbUser = System.getenv().getOrDefault("SIENEP_INTEGRATION_DB_USER", "sienep_user");
    private final String dbPassword = System.getenv().getOrDefault("SIENEP_INTEGRATION_DB_PASSWORD", "admin");
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    @Test
    void logoutPersisteEntreInstanciasYReinicio_sinInvalidarOtrasSesiones() throws Exception {
        try (var fixtures = new Fixtures()) {
            String first = fixtures.account();
            String other = fixtures.account();
            Session revoked;
            Session secondSession;
            Session otherAccount;
            Session concurrent;
            try (var appA = start(); var appB = start()) {
                revoked = login(appA, first, fixtures);
                secondSession = login(appA, first, fixtures);
                otherAccount = login(appA, other, fixtures);
                assertEquals(200, me(appA, revoked));
                assertEquals(200, logout(appA, revoked));
                assertStored(revoked);
                assertEquals(401, me(appA, revoked));
                assertEquals(401, me(appB, revoked), "La segunda instancia consulta la misma revocación");
                assertEquals(200, me(appB, secondSession));
                assertEquals(200, me(appB, otherAccount));

                assertEquals(200, logout(appB, revoked), "Repetir logout debe ser idempotente");
                // Un reintento con vencimiento menor no puede acortar una revocación existente.
                appB.getBean(TokenBlacklistService.class).revocar(revoked.jti(), Instant.now().plusSeconds(30));
                assertStored(revoked);

                concurrent = login(appB, first, fixtures);
                var requests = new ArrayList<java.util.concurrent.CompletableFuture<HttpResponse<Void>>>();
                for (int i = 0; i < 4; i++) {
                    requests.add(http.sendAsync(request(i % 2 == 0 ? appA : appB, "/logout", concurrent)
                            .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.discarding()));
                }
                for (var request : requests) assertEquals(200, request.join().statusCode());
                assertStored(concurrent);
                assertEquals(401, me(appA, concurrent));
                try (var db = connect(); var statement = db.createStatement()) {
                    String migration = Files.readString(Path.of("db/13_tokens_revocados.sql"));
                    statement.execute(migration);
                    statement.execute(migration);
                }
                assertStored(revoked);
                assertStored(concurrent);
            }
            try (var restarted = start()) {
                assertEquals(401, me(restarted, revoked), "La revocación sobrevive al cierre de ambas instancias");
                assertEquals(401, me(restarted, concurrent));
                assertEquals(200, me(restarted, secondSession));
                assertEquals(200, me(restarted, otherAccount));
            }
        }
    }

    @Test
    void vencimientoLimpiezaYFallos_noConfirmanLogoutSinPersistencia() throws Exception {
        try (var fixtures = new Fixtures()) {
            String email = fixtures.account();
            try (var app = start()) {
                Session revoked = login(app, email, fixtures);
                Session live = login(app, email, fixtures);
                assertEquals(200, logout(app, revoked));

                String expiredJti = UUID.randomUUID().toString();
                Instant past = Instant.now().minusSeconds(60).truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
                String expiredJwt = Jwts.builder().setSubject(email).setId(expiredJti)
                        .setIssuedAt(Date.from(past.minusSeconds(60))).setExpiration(Date.from(past))
                        .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                        .compact();
                Session expired = new Session(expiredJwt, expiredJti, past);
                fixtures.sessions.add(expired);
                try (var db = connect(); var insert = db.prepareStatement(
                        "INSERT INTO proyecto.tokens_revocados (jti_hash, expiracion) VALUES (?, ?)")) {
                    insert.setString(1, hash(expired.jti()));
                    insert.setObject(2, past.atOffset(java.time.ZoneOffset.UTC));
                    insert.executeUpdate();
                }
                assertEquals(1, count(expired));
                assertFalse(app.getBean(TokenBlacklistService.class).estaRevocado(expiredJti));
                app.getBean(TokenBlacklistService.class).limpiarExpirados();
                assertEquals(0, count(expired));
                assertStored(revoked);
                assertEquals(401, me(app, expired), "Eliminar la revocación vencida no habilita el JWT vencido");
                assertEquals(200, logout(app, expired));
                assertEquals(0, count(expired), "No se vuelve a guardar una revocación vencida");
                assertEquals(401, me(app, revoked));
                assertEquals(200, me(app, live));

                Session persistenceFailure = login(app, email, fixtures);
                String constraint = "auth04_write_" + UUID.randomUUID().toString().replace("-", "");
                try {
                    try (var db = connect(); var statement = db.createStatement()) {
                        statement.execute("ALTER TABLE proyecto.tokens_revocados ADD CONSTRAINT " + constraint
                                + " CHECK (jti_hash <> '" + hash(persistenceFailure.jti()) + "') NOT VALID");
                    }
                    assertEquals(500, logout(app, persistenceFailure));
                    assertEquals(0, count(persistenceFailure));
                    assertEquals(200, me(app, persistenceFailure));
                } finally {
                    dropConstraint("tokens_revocados", constraint);
                }
                assertEquals(200, logout(app, persistenceFailure));
                assertEquals(401, me(app, persistenceFailure));

                Session auditFailure = login(app, email, fixtures);
                constraint = "auth04_audit_" + UUID.randomUUID().toString().replace("-", "");
                try {
                    try (var db = connect(); var statement = db.createStatement()) {
                        statement.execute("ALTER TABLE proyecto.auditoria ADD CONSTRAINT " + constraint
                                + " CHECK (NOT (usuario_email = " + statement.enquoteLiteral(email)
                                + " AND operacion = 'LOGOUT' AND exitoso = true)) NOT VALID");
                    }
                    assertEquals(500, logout(app, auditFailure));
                    assertEquals(0, count(auditFailure), "La revocación se revierte si falla la auditoría exitosa");
                    assertEquals(200, me(app, auditFailure));
                } finally {
                    dropConstraint("auditoria", constraint);
                }
                assertEquals(200, logout(app, auditFailure));
                assertEquals(401, me(app, auditFailure));
                try (var db = connect(); var query = db.prepareStatement(
                        "SELECT detalle FROM proyecto.auditoria WHERE usuario_email = ? AND operacion = 'LOGOUT'")) {
                    query.setString(1, email);
                    try (var rows = query.executeQuery()) {
                        int audits = 0;
                        while (rows.next()) {
                            audits++;
                            String detail = String.valueOf(rows.getString(1));
                            for (Session session : fixtures.sessions) {
                                assertFalse(detail.contains(session.value()), "La auditoría no debe contener JWT");
                                assertFalse(detail.contains(session.jti()), "La auditoría no debe contener jti en claro");
                            }
                        }
                        assertTrue(audits > 0);
                    }
                }
            }
        }
    }

    private record Session(String value, String jti, Instant expiration) {}

    private ConfigurableApplicationContext start() {
        return SpringApplication.run(PdBackendApplication.class,
                "--server.address=127.0.0.1", "--server.port=0", "--spring.datasource.url=" + url,
                "--spring.datasource.username=" + dbUser, "--spring.datasource.password=" + dbPassword,
                "--spring.jpa.hibernate.ddl-auto=validate", "--spring.main.banner-mode=off",
                "--spring.devtools.restart.enabled=false", "--logging.level.root=WARN", "--security.jwt.secret=" + SECRET);
    }

    private Connection connect() throws Exception { return DriverManager.getConnection(url, dbUser, dbPassword); }

    private HttpRequest.Builder request(ConfigurableApplicationContext app, String path, Session session) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                        + app.getEnvironment().getProperty("local.server.port") + "/api/auth/v1" + path))
                .timeout(Duration.ofSeconds(20)).header("Authorization", "Bearer " + session.value());
    }

    private Session login(ConfigurableApplicationContext app, String email, Fixtures fixtures) throws Exception {
        var response = http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                        + app.getEnvironment().getProperty("local.server.port") + "/api/auth/v1/login"))
                .timeout(Duration.ofSeconds(20)).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(Map.of("email", email, "password", PASSWORD))))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        String value = JSON.readTree(response.body()).path("token").asText();
        assertFalse(value.isBlank());
        var jwt = app.getBean(JwtService.class);
        Session session = new Session(value, jwt.extractJti(value), jwt.extractExpiration(value).toInstant());
        fixtures.sessions.add(session);
        return session;
    }

    private int logout(ConfigurableApplicationContext app, Session session) throws Exception {
        return http.send(request(app, "/logout", session).POST(HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    private int me(ConfigurableApplicationContext app, Session session) throws Exception {
        var response = http.send(request(app, "/me", session).GET().build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 401) {
            assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/json"));
            assertEquals("Bearer", response.headers().firstValue("WWW-Authenticate").orElse(""));
            var body = JSON.readTree(response.body());
            assertEquals(5, body.size());
            assertFalse(body.path("timestamp").asText().isBlank());
            assertEquals(401, body.path("status").asInt());
            assertEquals("Unauthorized", body.path("error").asText());
            assertEquals("Autenticación ausente o inválida.", body.path("message").asText());
            assertEquals("/api/auth/v1/me", body.path("path").asText());
            assertFalse(response.body().contains(session.value()));
        }
        return response.statusCode();
    }

    private static String hash(String value) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
    }

    private long count(Session session) throws Exception {
        try (var db = connect(); var query = db.prepareStatement("SELECT count(*) FROM proyecto.tokens_revocados WHERE jti_hash = ?")) {
            query.setString(1, hash(session.jti()));
            try (var rows = query.executeQuery()) { assertTrue(rows.next()); return rows.getLong(1); }
        }
    }

    private void assertStored(Session session) throws Exception {
        assertEquals(1, count(session));
        try (var db = connect(); var query = db.prepareStatement("SELECT * FROM proyecto.tokens_revocados WHERE jti_hash = ?")) {
            query.setString(1, hash(session.jti()));
            try (var rows = query.executeQuery()) {
                assertTrue(rows.next());
                assertEquals(2, rows.getMetaData().getColumnCount(), "Solo se almacenan hash y vencimiento");
                assertTrue(rows.getString("jti_hash").matches("[0-9a-f]{64}"));
                assertEquals(session.expiration(), rows.getObject("expiracion", OffsetDateTime.class).toInstant());
            }
        }
    }

    private void dropConstraint(String table, String constraint) throws Exception {
        try (var db = connect(); var statement = db.createStatement()) {
            statement.execute("ALTER TABLE proyecto." + table + " DROP CONSTRAINT IF EXISTS " + constraint);
        }
    }

    private class Fixtures implements AutoCloseable {
        final List<Long> users = new ArrayList<>();
        final List<Session> sessions = new ArrayList<>();

        String account() throws Exception {
            String unique = UUID.randomUUID().toString().replace("-", "");
            String email = "auth04-" + unique + "@example.invalid";
            try (var db = connect(); var insert = db.prepareStatement("""
                    INSERT INTO proyecto.usuarios (nombre, apellido, email, cedula, password, activo, id_rol)
                    VALUES ('Prueba', 'Logout', ?, ?, ?, true,
                            (SELECT id_rol FROM proyecto.roles WHERE nombre = 'INVITADO')) RETURNING id_usuario
                    """)) {
                insert.setString(1, email); insert.setString(2, unique.substring(0, 20));
                insert.setString(3, new BCryptPasswordEncoder().encode(PASSWORD));
                try (var rows = insert.executeQuery()) { assertTrue(rows.next()); users.add(rows.getLong(1)); }
            }
            return email;
        }

        @Override
        public void close() throws Exception {
            try (var db = connect()) {
                for (Session session : sessions) {
                    try (var delete = db.prepareStatement("DELETE FROM proyecto.tokens_revocados WHERE jti_hash = ?")) {
                        delete.setString(1, hash(session.jti())); delete.executeUpdate();
                    }
                }
                for (long id : users) {
                    try (var delete = db.prepareStatement("""
                            DELETE FROM proyecto.auditoria WHERE (entidad = 'Usuario' AND id_entidad = ?)
                            OR usuario_email = (SELECT email FROM proyecto.usuarios WHERE id_usuario = ?)
                            """)) {
                        delete.setLong(1, id); delete.setLong(2, id); delete.executeUpdate();
                    }
                    try (var delete = db.prepareStatement("DELETE FROM proyecto.usuarios WHERE id_usuario = ?")) {
                        delete.setLong(1, id); delete.executeUpdate();
                    }
                }
            }
        }
    }
}
