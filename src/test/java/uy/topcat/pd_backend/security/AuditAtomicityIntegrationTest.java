package uy.topcat.pd_backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.SpringApplication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import uy.topcat.pd_backend.PdBackendApplication;

import static org.junit.jupiter.api.Assertions.*;

/** Opt-in: base exclusiva preparada con db/, sin tráfico concurrente. */
@EnabledIfEnvironmentVariable(named = "SIENEP_INTEGRATION_JDBC_URL", matches = ".+")
class AuditAtomicityIntegrationTest {
    private static final String CURRENT = "Anterior123";
    private static final String NEXT = "NuevaClave456";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final BCryptPasswordEncoder BCRYPT = new BCryptPasswordEncoder();
    private final String url = System.getenv("SIENEP_INTEGRATION_JDBC_URL");
    private final String dbUser = System.getenv().getOrDefault("SIENEP_INTEGRATION_DB_USER", "sienep_user");
    private final String dbPassword = System.getenv().getOrDefault("SIENEP_INTEGRATION_DB_PASSWORD", "admin");
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    @Timeout(90)
    void falloDeAuditoria_reviertePasswordYVersion_yConservaSesion(boolean fallaTambienRegistroFallido) throws Exception {
        String unique = UUID.randomUUID().toString().replace("-", "");
        String email = "auth05-atomicidad-" + unique + "@example.invalid";
        String constraint = "auth05_atomicidad_" + unique;
        String hash = BCRYPT.encode(CURRENT);
        long id;
        try (var db = connect(); var insert = db.prepareStatement("""
                INSERT INTO proyecto.usuarios (nombre, apellido, email, cedula, password, activo, id_rol)
                VALUES ('Prueba', 'Atomicidad', ?, ?, ?, true,
                        (SELECT id_rol FROM proyecto.roles WHERE nombre = 'INVITADO')) RETURNING id_usuario
                """)) {
            insert.setString(1, email);
            insert.setString(2, unique.substring(0, 20));
            insert.setString(3, hash);
            try (var row = insert.executeQuery()) { assertTrue(row.next()); id = row.getLong(1); }
        }
        try {
            try (var app = SpringApplication.run(PdBackendApplication.class,
                    "--server.address=127.0.0.1", "--server.port=0", "--spring.datasource.url=" + url,
                    "--spring.datasource.username=" + dbUser, "--spring.datasource.password=" + dbPassword,
                    "--spring.jpa.hibernate.ddl-auto=validate", "--spring.main.banner-mode=off",
                    "--spring.devtools.restart.enabled=false", "--logging.level.root=WARN",
                    "--security.jwt.secret=auth05-atomicity-test-key-123456789012345678901234567")) {
                String base = "http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port");
                String token = login(base, email, CURRENT);
                try (var db = connect(); var statement = db.createStatement()) {
                    statement.execute("ALTER TABLE proyecto.auditoria ADD CONSTRAINT " + constraint
                            + " CHECK (NOT (usuario_email = " + statement.enquoteLiteral(email)
                            + " AND operacion = 'MODIFICACION' AND entidad = 'Usuario' AND "
                            + (fallaTambienRegistroFallido ? "true" : "exitoso = true") + ")) NOT VALID");
                }

                var response = change(base, token);
                assertEquals(500, response.statusCode());
                assertFalse(response.body().contains(CURRENT));
                assertFalse(response.body().contains(NEXT));
                assertFalse(response.body().contains(hash));
                try (var db = connect(); var query = db.prepareStatement("SELECT password, version_credenciales FROM proyecto.usuarios WHERE id_usuario = ?")) {
                    query.setLong(1, id);
                    try (var row = query.executeQuery()) {
                        assertTrue(row.next());
                        assertTrue(hash.equals(row.getString(1)), "El fallo debe conservar exactamente el hash anterior");
                        assertEquals(0, row.getLong(2), "El fallo no debe incrementar la versión");
                    }
                }
                assertEquals(200, me(base, token), "La sesión previa sigue vigente después del rollback");
                try (var db = connect(); var query = db.prepareStatement("""
                        SELECT count(*) FILTER (WHERE exitoso), count(*) FILTER (WHERE NOT exitoso)
                        FROM proyecto.auditoria WHERE usuario_email = ? AND operacion = 'MODIFICACION' AND entidad = 'Usuario'
                        """)) {
                    query.setString(1, email);
                    try (var row = query.executeQuery()) {
                        assertTrue(row.next());
                        assertEquals(0, row.getLong(1), "No debe quedar un éxito para un cambio revertido");
                        assertEquals(fallaTambienRegistroFallido ? 0 : 1, row.getLong(2),
                                "La auditoría fallida usa otra transacción y sobrevive si la base la permite");
                    }
                }

                // Al recuperarse la auditoría, el mismo token permite cambiar con la contraseña anterior.
                dropConstraint(constraint);
                assertEquals(204, change(base, token).statusCode());
                assertEquals(401, me(base, token));
                assertEquals(200, me(base, login(base, email, NEXT)));
            }
        } finally {
            dropConstraint(constraint);
            try (var db = connect(); var delete = db.prepareStatement("DELETE FROM proyecto.auditoria WHERE usuario_email = ? OR (entidad = 'Usuario' AND id_entidad = ?)")) {
                delete.setString(1, email); delete.setLong(2, id); delete.executeUpdate();
            }
            try (var db = connect(); var delete = db.prepareStatement("DELETE FROM proyecto.usuarios WHERE id_usuario = ?")) {
                delete.setLong(1, id); delete.executeUpdate();
            }
        }
    }

    private Connection connect() throws Exception { return DriverManager.getConnection(url, dbUser, dbPassword); }

    private void dropConstraint(String constraint) throws Exception {
        try (var db = connect(); var statement = db.createStatement()) {
            statement.execute("ALTER TABLE proyecto.auditoria DROP CONSTRAINT IF EXISTS " + constraint);
        }
    }

    private String login(String base, String email, String password) throws Exception {
        var request = HttpRequest.newBuilder(URI.create(base + "/api/auth/v1/login"))
                .timeout(Duration.ofSeconds(15)).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(Map.of("email", email, "password", password))));
        var response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        String token = JSON.readTree(response.body()).path("token").asText();
        assertFalse(token.isBlank());
        return token;
    }

    private HttpResponse<String> change(String base, String token) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create(base + "/api/auth/v1/password"))
                .timeout(Duration.ofSeconds(20)).header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json").PUT(HttpRequest.BodyPublishers.ofString(
                        JSON.writeValueAsString(Map.of("currentPassword", CURRENT, "newPassword", NEXT))))
                .build(), HttpResponse.BodyHandlers.ofString());
    }

    private int me(String base, String token) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create(base + "/api/auth/v1/me"))
                .timeout(Duration.ofSeconds(15)).header("Authorization", "Bearer " + token).GET().build(),
                HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}
