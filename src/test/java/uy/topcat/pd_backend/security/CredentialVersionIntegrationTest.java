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
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import uy.topcat.pd_backend.PdBackendApplication;

import static org.junit.jupiter.api.Assertions.*;

/** Opt-in: solo crea y modifica sus propias cuentas ficticias en la base indicada. */
@EnabledIfEnvironmentVariable(named = "SIENEP_INTEGRATION_JDBC_URL", matches = ".+")
class CredentialVersionIntegrationTest {
    private static final String OLD = "Inicial123";
    private static final String FIRST = "Primera456";
    private static final String SECOND = "Segunda789";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final BCryptPasswordEncoder BCRYPT = new BCryptPasswordEncoder();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final String url = System.getenv("SIENEP_INTEGRATION_JDBC_URL");
    private final String dbUser = System.getenv().getOrDefault("SIENEP_INTEGRATION_DB_USER", "sienep_user");
    private final String dbPassword = System.getenv().getOrDefault("SIENEP_INTEGRATION_DB_PASSWORD", "admin");

    record Account(long id, String email) {}
    record Credentials(long version, String hash) {}

    @Test
    @Timeout(120)
    void invalidaSesionesDeUnaCuenta_inclusoConCambiosConcurrentesYReinicio() throws Exception {
        Account admin = null;
        Account student = null;
        try {
            admin = createAccount("ADMIN", false);
            student = createAccount("ESTUDIANTE", true);
            String firstSession;
            String secondSession;
            String thirdSession;
            String activeSession;
            String studentSession;
            String activePassword;

            try (var app = startBackend()) {
                String base = base(app);
                firstSession = login(base, admin, OLD);
                secondSession = login(base, admin, OLD);
                studentSession = login(base, student, OLD);
                assertEquals(200, access(base, firstSession));
                assertEquals(200, access(base, secondSession));
                assertEquals(200, access(base, studentSession));

                assertEquals(204, change(base, firstSession, OLD, FIRST));
                assertEquals(1, credentials(admin).version());
                assertEquals(401, access(base, firstSession));
                assertEquals(401, access(base, secondSession));
                assertEquals(200, access(base, studentSession), "La otra cuenta conserva su sesión");
                assertEquals(401, send(base, "POST", "/api/auth/v1/login", null,
                        Map.of("email", admin.email(), "password", OLD)).statusCode());
                thirdSession = login(base, admin, FIRST);
                assertEquals(200, access(base, thirdSession));

                Credentials beforeFailure = credentials(admin);
                assertEquals(400, change(base, thirdSession, "Incorrecta123", SECOND));
                assertEquals(beforeFailure, credentials(admin), "Un rechazo no modifica hash ni versión");
                assertEquals(200, access(base, thirdSession));

                assertEquals(204, change(base, thirdSession, FIRST, SECOND));
                assertEquals(2, credentials(admin).version(), "Los cambios rápidos también invalidan sesiones");
                assertEquals(401, access(base, thirdSession));
                String fourthSession = login(base, admin, SECOND);

                var one = http.sendAsync(request(base, "PUT", "/api/auth/v1/password", fourthSession,
                        Map.of("currentPassword", SECOND, "newPassword", "Concurrente123")), HttpResponse.BodyHandlers.ofString());
                var two = http.sendAsync(request(base, "PUT", "/api/auth/v1/password", fourthSession,
                        Map.of("currentPassword", SECOND, "newPassword", "Concurrente456")), HttpResponse.BodyHandlers.ofString());
                int statusOne = one.get(30, TimeUnit.SECONDS).statusCode();
                int statusTwo = two.get(30, TimeUnit.SECONDS).statusCode();
                assertEquals(1, (statusOne == 204 ? 1 : 0) + (statusTwo == 204 ? 1 : 0),
                        "Solo una solicitud simultánea con la contraseña anterior puede completar el cambio");
                int rejected = statusOne == 204 ? statusTwo : statusOne;
                assertTrue(rejected == 400 || rejected == 401);
                assertEquals(3, credentials(admin).version());
                assertEquals(401, access(base, fourthSession));
                activePassword = statusOne == 204 ? "Concurrente123" : "Concurrente456";
                assertTrue(BCRYPT.matches(activePassword, credentials(admin).hash()));
                activeSession = login(base, admin, activePassword);
                assertEquals(200, access(base, activeSession));

                // La migración puede repetirse sin restablecer las versiones existentes.
                try (var db = connect(); var statement = db.createStatement()) {
                    statement.execute(Files.readString(Path.of("db/11_version_credenciales.sql")));
                }
                assertEquals(3, credentials(admin).version());
            }

            try (var app = startBackend()) {
                String base = base(app);
                for (String previous : List.of(firstSession, secondSession, thirdSession)) {
                    assertEquals(401, access(base, previous), "Las sesiones viejas siguen inválidas tras reiniciar");
                }
                assertEquals(3, credentials(admin).version());
                assertEquals(200, access(base, activeSession), "El token de la versión actual sigue vigente");
                assertEquals(200, access(base, login(base, admin, activePassword)));
                assertEquals(200, access(base, studentSession));

                Credentials studentBeforeEdit = credentials(student);
                var profileUpdate = send(base, "PUT", "/api/estudiante/v1/" + student.id(), activeSession,
                        Map.of("nombre", "PruebaEditada", "apellido", "Perfil", "email", student.email(),
                                "fechaNacimiento", "01/01/2000"));
                assertEquals(200, profileUpdate.statusCode(), "La edición de perfil no exige contraseña");
                Credentials studentAfterEdit = credentials(student);
                assertEquals(0L, studentAfterEdit.version(), "La edición ordinaria no incrementa version_credenciales");
                assertEquals(studentBeforeEdit.hash(), studentAfterEdit.hash(), "La edición ordinaria conserva el hash");
                assertEquals(200, access(base, studentSession), "La sesión existente del estudiante sigue vigente");
                assertEquals(200, access(base, login(base, student, OLD)), "La contraseña actual sigue funcionando");
                assertEquals(200, access(base, activeSession));
            }
        } finally {
            removeFixture(student);
            removeFixture(admin);
        }
    }

    private ConfigurableApplicationContext startBackend() {
        return SpringApplication.run(PdBackendApplication.class,
                "--server.address=127.0.0.1", "--server.port=0", "--spring.datasource.url=" + url,
                "--spring.datasource.username=" + dbUser, "--spring.datasource.password=" + dbPassword,
                "--spring.jpa.hibernate.ddl-auto=validate", "--spring.main.banner-mode=off",
                "--spring.devtools.restart.enabled=false", "--logging.level.root=WARN",
                "--security.jwt.secret=auth02-isolated-integration-key-1234567890123456789");
    }

    private String base(ConfigurableApplicationContext app) {
        return "http://127.0.0.1:" + app.getEnvironment().getProperty("local.server.port");
    }

    private String login(String base, Account account, String password) throws Exception {
        var response = send(base, "POST", "/api/auth/v1/login", null,
                Map.of("email", account.email(), "password", password));
        assertEquals(200, response.statusCode(), "Login con la contraseña vigente");
        String token = JSON.readTree(response.body()).path("token").asText();
        assertFalse(token.isBlank());
        return token;
    }

    private int change(String base, String token, String current, String next) throws Exception {
        return send(base, "PUT", "/api/auth/v1/password", token,
                Map.of("currentPassword", current, "newPassword", next)).statusCode();
    }

    private int access(String base, String token) throws Exception {
        var request = HttpRequest.newBuilder(URI.create(base + "/api/estudiante/v1"))
                .timeout(Duration.ofSeconds(15)).header("Authorization", "Bearer " + token).GET().build();
        return http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    private HttpResponse<String> send(String base, String method, String path, String token,
                                      Map<String, String> body) throws Exception {
        return http.send(request(base, method, path, token, body), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest request(String base, String method, String path, String token,
                                Map<String, String> body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json");
        if (token != null) request.header("Authorization", "Bearer " + token);
        return request.method(method, HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))).build();
    }

    private Connection connect() throws Exception {
        return DriverManager.getConnection(url, dbUser, dbPassword);
    }

    private Account createAccount(String role, boolean student) throws Exception {
        String unique = UUID.randomUUID().toString().replace("-", "");
        String email = "auth02-" + unique + "@example.invalid";
        long id;
        try (var db = connect(); var insert = db.prepareStatement("""
                INSERT INTO proyecto.usuarios (nombre, apellido, email, cedula, password, activo, id_rol)
                VALUES ('Prueba', 'Auth', ?, ?, ?, true,
                        (SELECT id_rol FROM proyecto.roles WHERE nombre = ?)) RETURNING id_usuario
                """)) {
            insert.setString(1, email);
            insert.setString(2, unique.substring(0, 20));
            insert.setString(3, BCRYPT.encode(OLD));
            insert.setString(4, role);
            try (var row = insert.executeQuery()) {
                assertTrue(row.next());
                id = row.getLong(1);
            }
            if (student) {
                try (var child = db.prepareStatement("INSERT INTO proyecto.estudiantes (id_estudiante, fecha_nacimiento) VALUES (?, DATE '2000-01-01')")) {
                    child.setLong(1, id);
                    child.executeUpdate();
                }
            }
        }
        return new Account(id, email);
    }

    private Credentials credentials(Account account) throws Exception {
        try (var db = connect(); var query = db.prepareStatement("SELECT version_credenciales, password FROM proyecto.usuarios WHERE id_usuario = ?")) {
            db.setReadOnly(true);
            query.setLong(1, account.id());
            try (var row = query.executeQuery()) {
                assertTrue(row.next());
                return new Credentials(row.getLong(1), row.getString(2));
            }
        }
    }

    private void removeFixture(Account account) throws Exception {
        if (account == null) return;
        try (var db = connect()) {
            for (String sql : List.of(
                    "DELETE FROM proyecto.auditoria WHERE id_entidad = ? AND entidad IN ('Usuario', 'Estudiante')",
                    "DELETE FROM proyecto.estudiantes WHERE id_estudiante = ?",
                    "DELETE FROM proyecto.usuarios WHERE id_usuario = ?")) {
                try (var delete = db.prepareStatement(sql)) {
                    delete.setLong(1, account.id());
                    delete.executeUpdate();
                }
            }
        }
    }
}
