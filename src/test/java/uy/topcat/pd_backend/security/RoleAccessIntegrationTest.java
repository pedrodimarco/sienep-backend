package uy.topcat.pd_backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.SpringApplication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import uy.topcat.pd_backend.PdBackendApplication;

import static org.junit.jupiter.api.Assertions.*;

/** Opt-in: base exclusiva de pruebas preparada con db/, sin tráfico concurrente. */
@EnabledIfEnvironmentVariable(named = "SIENEP_INTEGRATION_JDBC_URL", matches = ".+")
class RoleAccessIntegrationTest {
    private static final String PASSWORD = "Inicial123";
    private static final String NEXT = "Siguiente456";
    private static final ObjectMapper JSON = new ObjectMapper();
    private final String url = System.getenv("SIENEP_INTEGRATION_JDBC_URL");
    private final String dbUser = System.getenv().getOrDefault("SIENEP_INTEGRATION_DB_USER", "sienep_user");
    private final String dbPassword = System.getenv().getOrDefault("SIENEP_INTEGRATION_DB_PASSWORD", "admin");
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(10)).build();
    private final List<Account> accounts = new ArrayList<>();
    private final List<Long> customRoles = new ArrayList<>();

    record Account(long id, String email) {}

    @Test
    @Timeout(120)
    void rolesProtegidos_invitaSoloASuCuenta_yRevalidaRolEnCadaPeticion() throws Exception {
        try {
            Account admin = createAccount("ADMIN", false);
            Account funcionario = createAccount("FUNCIONARIO", false);
            Account student = createAccount("ESTUDIANTE", true);
            Account guest = createAccount("INVITADO", false);
            Account changed = createAccount("ADMIN", false);
            try (var app = SpringApplication.run(PdBackendApplication.class,
                    "--server.address=127.0.0.1", "--server.port=0", "--spring.datasource.url=" + url,
                    "--spring.datasource.username=" + dbUser, "--spring.datasource.password=" + dbPassword,
                    "--spring.jpa.hibernate.ddl-auto=validate", "--spring.main.banner-mode=off",
                    "--spring.devtools.restart.enabled=false", "--logging.level.root=WARN",
                    "--security.jwt.secret=auth05-isolated-integration-key-1234567890123456789")) {
                String base = "http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port");
                String adminToken = login(base, admin, PASSWORD);
                String funcionarioToken = login(base, funcionario, PASSWORD);
                String studentToken = login(base, student, PASSWORD);
                String guestToken = login(base, guest, PASSWORD);
                assertEquals(200, send(base, "GET", "/api/estudiante/v1", adminToken, null).statusCode());
                assertEquals(200, send(base, "GET", "/api/estudiante/v1", funcionarioToken, null).statusCode());
                assertEquals(200, send(base, "GET", "/api/estudiante/v1/" + student.id(), studentToken, null).statusCode());

                var me = send(base, "GET", "/api/auth/v1/me?id=" + admin.id(), guestToken, null);
                assertEquals(200, me.statusCode());
                var data = JSON.readTree(me.body());
                assertEquals(guest.id(), data.path("id").asLong());
                assertEquals(guest.email(), data.path("email").asText());
                assertEquals("INVITADO", data.path("rol").asText());
                assertEquals(5, data.size(), "La cuenta no incluye hash, JWT ni versión de credenciales");
                assertFalse(me.body().contains(PASSWORD));
                for (String path : List.of("/api/estudiante/v1", "/api/estudiante/v1/" + guest.id(),
                        "/api/instancia/v1", "/api/recordatorio/v1", "/api/rol/v1", "/api/permiso/v1",
                        "/api/reporte/v1", "/api/archivo/v1", "/api/auditoria/v1", "/api/no-configurada")) {
                    assertEquals(403, send(base, "GET", path, guestToken, null).statusCode(), path);
                }

                for (String role : List.of("ADMIN", "FUNCIONARIO", "ESTUDIANTE", "INVITADO")) {
                    long id = roleId(role);
                    assertEquals(400, send(base, "DELETE", "/api/rol/v1/" + id, adminToken, null).statusCode());
                    assertEquals(400, send(base, "PUT", "/api/rol/v1/" + id, adminToken, Map.of("nombre", "OTRO")).statusCode());
                    assertEquals(400, send(base, "POST", "/api/rol/v1", adminToken, Map.of("nombre", " " + role.toLowerCase(java.util.Locale.ROOT) + " ")).statusCode());
                    try (var db = connect()) {
                        sqlRejected(db, "UPDATE proyecto.roles SET activo = false WHERE id_rol = " + id, "23514");
                        sqlRejected(db, "DELETE FROM proyecto.roles WHERE id_rol = " + id, "23514");
                        sqlRejected(db, "UPDATE proyecto.roles SET nombre = 'OTRO' WHERE id_rol = " + id, "23514");
                    }
                }

                try (var db = connect(); var query = db.prepareStatement("SELECT count(*) FROM proyecto.auditoria WHERE usuario_email = ? AND entidad = 'Rol' AND operacion = 'BAJA' AND exitoso = false")) {
                    query.setString(1, admin.email());
                    try (var row = query.executeQuery()) {
                        assertTrue(row.next());
                        assertEquals(4, row.getLong(1), "Los intentos de baja de roles protegidos deben quedar auditados");
                    }
                }

                String customName = "AUTH05_" + unique().toUpperCase(java.util.Locale.ROOT);
                var created = send(base, "POST", "/api/rol/v1", adminToken, Map.of("nombre", customName.toLowerCase(java.util.Locale.ROOT)));
                assertEquals(200, created.statusCode());
                long custom = JSON.readTree(created.body()).path("id").asLong();
                customRoles.add(custom);
                assertEquals(customName, JSON.readTree(created.body()).path("nombre").asText());
                assertEquals(400, send(base, "POST", "/api/rol/v1", adminToken, Map.of("nombre", " " + customName + " ")).statusCode());
                assertEquals(400, send(base, "PUT", "/api/rol/v1/" + custom, adminToken, Map.of("nombre", "ADMIN")).statusCode());

                Account customUser = createAccount(customName, false);
                String customToken = login(base, customUser, PASSWORD);
                assertEquals(200, send(base, "GET", "/api/auth/v1/me", customToken, null).statusCode());
                assertEquals(403, send(base, "GET", "/api/estudiante/v1", customToken, null).statusCode());
                assertEquals(200, send(base, "DELETE", "/api/rol/v1/" + custom, adminToken, null).statusCode());
                assertEquals(401, send(base, "GET", "/api/auth/v1/me", customToken, null).statusCode());
                assertEquals(401, send(base, "POST", "/api/auth/v1/login", null,
                        Map.of("email", customUser.email(), "password", PASSWORD)).statusCode());
                try (var db = connect(); var query = db.prepareStatement("SELECT usuario_email, id_entidad, exitoso FROM proyecto.auditoria WHERE operacion = 'LOGIN' AND detalle LIKE ? ORDER BY id_auditoria DESC LIMIT 1")) {
                    query.setString(1, "%" + customUser.email() + "%");
                    try (var row = query.executeQuery()) {
                        assertTrue(row.next());
                        assertEquals("ANÓNIMO", row.getString(1));
                        assertNull(row.getObject(2));
                        assertFalse(row.getBoolean(3));
                    }
                }

                // El claim ADMIN de un JWT existente no prevalece frente al rol actual en DB.
                String previousAdminToken = login(base, changed, PASSWORD);
                try (var db = connect(); var update = db.prepareStatement("UPDATE proyecto.usuarios SET id_rol = ? WHERE id_usuario = ?")) {
                    update.setLong(1, roleId("INVITADO"));
                    update.setLong(2, changed.id());
                    update.executeUpdate();
                    sqlRejected(db, "UPDATE proyecto.usuarios SET id_rol = NULL WHERE id_usuario = " + changed.id(), "23502");
                }
                assertEquals(403, send(base, "GET", "/api/auditoria/v1", previousAdminToken, null).statusCode());
                var changedMe = send(base, "GET", "/api/auth/v1/me", previousAdminToken, null);
                assertEquals(200, changedMe.statusCode());
                assertEquals("INVITADO", JSON.readTree(changedMe.body()).path("rol").asText());

                // La cuenta se revalida en DB aunque el JWT todavía no haya vencido.
                try (var db = connect(); var update = db.prepareStatement("UPDATE proyecto.usuarios SET activo = false WHERE id_usuario = ?")) {
                    update.setLong(1, changed.id());
                    assertEquals(1, update.executeUpdate());
                }
                var inactiveMe = send(base, "GET", "/api/auth/v1/me", previousAdminToken, null);
                assertEquals(401, inactiveMe.statusCode());
                assertEquals(401, JSON.readTree(inactiveMe.body()).path("status").asInt());
                var inactiveLogin = send(base, "POST", "/api/auth/v1/login", null,
                        Map.of("email", changed.email(), "password", PASSWORD));
                assertEquals(401, inactiveLogin.statusCode());
                assertEquals("Credenciales inválidas.", JSON.readTree(inactiveLogin.body()).path("message").asText());
                assertEquals(200, send(base, "GET", "/api/auth/v1/me", adminToken, null).statusCode(),
                        "Desactivar una cuenta no invalida la sesión de otra");

                // Alta existente: persiste ESTUDIANTE sin aceptar un rol del cliente.
                String newEmail = "auth05-" + unique() + "@example.invalid";
                var newStudent = send(base, "POST", "/api/estudiante/v1", adminToken,
                        Map.of("nombre", "Prueba", "apellido", "Roles", "email", newEmail,
                                "cedula", validCi(), "password", PASSWORD, "fechaNacimiento", "01/01/2000"));
                assertEquals(200, newStudent.statusCode());
                Account enrolled = new Account(JSON.readTree(newStudent.body()).path("id").asLong(), newEmail);
                accounts.add(enrolled);
                try (var db = connect(); var query = db.prepareStatement("SELECT r.nombre FROM proyecto.usuarios u JOIN proyecto.roles r USING (id_rol) WHERE u.id_usuario = ?")) {
                    query.setLong(1, enrolled.id());
                    try (var row = query.executeQuery()) {
                        assertTrue(row.next());
                        assertEquals("ESTUDIANTE", row.getString(1));
                    }
                }
                assertEquals(200, send(base, "GET", "/api/auth/v1/me", login(base, enrolled, PASSWORD), null).statusCode());

                assertEquals(204, send(base, "PUT", "/api/auth/v1/password", guestToken,
                        Map.of("currentPassword", PASSWORD, "newPassword", NEXT)).statusCode());
                assertEquals(401, send(base, "GET", "/api/auth/v1/me", guestToken, null).statusCode());
                String newGuestToken = login(base, guest, NEXT);
                assertEquals(200, send(base, "POST", "/api/auth/v1/logout", newGuestToken, null).statusCode());
                assertEquals(401, send(base, "GET", "/api/auth/v1/me", newGuestToken, null).statusCode());
            }
        } finally {
            removeFixtures();
        }
    }

    @Test
    void migracionCompletaRolesNulos_preservaAsignacionesYCredenciales_ySePuedeRepetir() throws Exception {
        // DDL y fixtures se revierten íntegramente: simula una base anterior en la misma conexión.
        try (var db = connect()) {
            db.setAutoCommit(false);
            try (var statement = db.createStatement()) {
                statement.execute("ALTER TABLE proyecto.usuarios ALTER COLUMN id_rol DROP NOT NULL");
                long general = legacyAccount(db, null);
                long student = legacyAccount(db, null);
                long assigned = legacyAccount(db, roleId("FUNCIONARIO"));
                statement.execute("INSERT INTO proyecto.estudiantes (id_estudiante, fecha_nacimiento) VALUES (" + student + ", DATE '2000-01-01')");
                String migration = Files.readString(Path.of("db/12_roles_base_y_acceso.sql"))
                        .replaceFirst("(?m)^BEGIN;\\R", "").replaceFirst("(?m)^COMMIT;\\s*$", "");
                for (int attempt = 0; attempt < 2; attempt++) {
                    statement.execute(migration);
                    for (var expected : Map.of(general, "INVITADO", student, "ESTUDIANTE", assigned, "FUNCIONARIO").entrySet()) {
                        try (var query = db.prepareStatement("SELECT r.nombre, u.password, u.version_credenciales FROM proyecto.usuarios u JOIN proyecto.roles r USING (id_rol) WHERE u.id_usuario = ?")) {
                            query.setLong(1, expected.getKey());
                            try (var row = query.executeQuery()) {
                                assertTrue(row.next());
                                assertEquals(expected.getValue(), row.getString(1));
                                assertTrue("hash-de-fixture".equals(row.getString(2)), "No debe modificar el hash");
                                assertEquals(7, row.getLong(3));
                            }
                        }
                    }
                }
                sqlRejected(db, "UPDATE proyecto.usuarios SET id_rol = NULL WHERE id_usuario = " + general, "23502");
            } finally {
                db.rollback();
            }
        }
    }

    private String unique() { return UUID.randomUUID().toString().replace("-", ""); }

    private Connection connect() throws Exception { return DriverManager.getConnection(url, dbUser, dbPassword); }

    private long roleId(String name) throws Exception {
        try (var db = connect(); var query = db.prepareStatement("SELECT id_rol FROM proyecto.roles WHERE nombre = ?")) {
            query.setString(1, name);
            try (var row = query.executeQuery()) { assertTrue(row.next()); return row.getLong(1); }
        }
    }

    private Account createAccount(String role, boolean student) throws Exception {
        String email = "auth05-" + unique() + "@example.invalid";
        try (var db = connect(); var insert = db.prepareStatement("INSERT INTO proyecto.usuarios (nombre, apellido, email, cedula, password, activo, id_rol) VALUES ('Prueba', 'Roles', ?, ?, ?, true, ?) RETURNING id_usuario")) {
            insert.setString(1, email);
            insert.setString(2, unique().substring(0, 20));
            insert.setString(3, new BCryptPasswordEncoder().encode(PASSWORD));
            insert.setLong(4, roleId(role));
            try (var row = insert.executeQuery()) {
                assertTrue(row.next());
                Account account = new Account(row.getLong(1), email);
                accounts.add(account);
                if (student) try (var statement = db.createStatement()) {
                    statement.execute("INSERT INTO proyecto.estudiantes (id_estudiante, fecha_nacimiento) VALUES (" + account.id() + ", DATE '2000-01-01')");
                }
                return account;
            }
        }
    }

    private long legacyAccount(Connection db, Long role) throws Exception {
        try (var insert = db.prepareStatement("INSERT INTO proyecto.usuarios (nombre, apellido, email, cedula, password, activo, id_rol, version_credenciales) VALUES ('Prueba', 'Migracion', ?, ?, 'hash-de-fixture', true, ?, 7) RETURNING id_usuario")) {
            insert.setString(1, "auth05-migracion-" + unique() + "@example.invalid");
            insert.setString(2, unique().substring(0, 20));
            insert.setObject(3, role, java.sql.Types.BIGINT);
            try (var row = insert.executeQuery()) { assertTrue(row.next()); return row.getLong(1); }
        }
    }

    private void sqlRejected(Connection db, String sql, String state) throws Exception {
        var savepoint = db.getAutoCommit() ? null : db.setSavepoint();
        try (var statement = db.createStatement()) {
            SQLException exception = assertThrows(SQLException.class, () -> statement.execute(sql));
            assertEquals(state, exception.getSQLState());
        } finally {
            if (savepoint != null) { db.rollback(savepoint); db.releaseSavepoint(savepoint); }
        }
    }

    private String login(String base, Account account, String password) throws Exception {
        var response = send(base, "POST", "/api/auth/v1/login", null, Map.of("email", account.email(), "password", password));
        assertEquals(200, response.statusCode(), "Login de cuenta habilitada");
        String token = JSON.readTree(response.body()).path("token").asText();
        assertFalse(token.isBlank());
        return token;
    }

    private HttpResponse<String> send(String base, String method, String path, String token, Map<String, ?> body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create(base + path)).timeout(java.time.Duration.ofSeconds(20));
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body != null) request.header("Content-Type", "application/json");
        return http.send(request.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))).build(), HttpResponse.BodyHandlers.ofString());
    }

    private String validCi() {
        String digits = Integer.toString(ThreadLocalRandom.current().nextInt(1000000, 9999999));
        int[] weights = {2, 9, 8, 7, 6, 3, 4};
        int sum = 0;
        for (int i = 0; i < 7; i++) sum += (digits.charAt(i) - '0') * weights[i];
        return digits + ((10 - sum % 10) % 10);
    }

    private void removeFixtures() throws Exception {
        try (var db = connect()) {
            for (Account account : accounts) {
                try (var delete = db.prepareStatement("DELETE FROM proyecto.auditoria WHERE usuario_email = ? OR detalle LIKE ? OR (id_entidad = ? AND entidad IN ('Usuario','Estudiante'))")) {
                    delete.setString(1, account.email()); delete.setString(2, "%" + account.email() + "%");
                    delete.setLong(3, account.id()); delete.executeUpdate();
                }
                for (String table : List.of("estudiantes", "usuarios")) {
                    try (var delete = db.prepareStatement("DELETE FROM proyecto." + table + " WHERE " + (table.equals("estudiantes") ? "id_estudiante" : "id_usuario") + " = ?")) {
                        delete.setLong(1, account.id()); delete.executeUpdate();
                    }
                }
            }
            for (Long id : customRoles) {
                try (var delete = db.prepareStatement("DELETE FROM proyecto.auditoria WHERE entidad = 'Rol' AND id_entidad = ?")) {
                    delete.setLong(1, id); delete.executeUpdate();
                }
                try (var delete = db.prepareStatement("DELETE FROM proyecto.roles WHERE id_rol = ?")) {
                    delete.setLong(1, id); delete.executeUpdate();
                }
            }
        }
    }
}
