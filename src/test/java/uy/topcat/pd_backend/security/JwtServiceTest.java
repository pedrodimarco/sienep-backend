package uy.topcat.pd_backend.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import uy.topcat.pd_backend.model.Usuario;
import uy.topcat.pd_backend.model.Rol;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    private static final String SECRET = "auth02-jwt-test-key-auth02-jwt-test-key-123456789012";
    private final JwtService jwt = new JwtService(SECRET, 120);

    @Test
    void cambiarCredenciales_invalidaTodasLasSesiones_yPermiteUnNuevoLogin() {
        Usuario usuario = usuario(1L, "ana@example.com", 0);
        String primera = jwt.generateToken(UsuarioPrincipal.fromUsuario(usuario));
        String segunda = jwt.generateToken(UsuarioPrincipal.fromUsuario(usuario));
        assertNotEquals(jwt.extractJti(primera), jwt.extractJti(segunda));
        assertTrue(valido(primera, usuario));
        assertTrue(valido(segunda, usuario));

        usuario.cambiarPasswordHash("hash-nuevo");

        assertFalse(valido(primera, usuario));
        assertFalse(valido(segunda, usuario));
        assertTrue(valido(jwt.generateToken(UsuarioPrincipal.fromUsuario(usuario)), usuario));
    }

    @Test
    void versionCargadaDeLaBase_enOtroObjetoConservaLaInvalidacion() {
        String token = jwt.generateToken(UsuarioPrincipal.fromUsuario(usuario(1L, "ana@example.com", 3)));
        assertFalse(valido(token, usuario(1L, "ana@example.com", 4)));
        assertTrue(valido(token, usuario(1L, "ana@example.com", 3)));
    }

    @Test
    void cambiarUnaCuenta_noInvalidaOtrasCuentas() {
        Usuario ana = usuario(1L, "ana@example.com", 0);
        Usuario otro = usuario(2L, "otro@example.com", 0);
        String token = jwt.generateToken(UsuarioPrincipal.fromUsuario(otro));
        ana.cambiarPasswordHash("hash-nuevo");
        assertTrue(valido(token, otro));
    }

    @Test
    void mismoEmailEnOtraCuenta_noPermiteReutilizarElToken() {
        String token = jwt.generateToken(UsuarioPrincipal.fromUsuario(usuario(1L, "ana@example.com", 0)));
        assertFalse(valido(token, usuario(2L, "ana@example.com", 0)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"userId", "credentialVersion"})
    void tokenSinIdentidadOVersion_seRechazaAunqueEsteFirmado(String faltante) {
        Map<String, Object> claims = new HashMap<>(Map.of("userId", 1L, "credentialVersion", 0L));
        claims.remove(faltante);
        assertFalse(valido(firmar(claims), usuario(1L, "ana@example.com", 0)));
    }

    @Test
    void tokenAnteriorALaImplementacion_sinClaimsNuevos_seRechaza() {
        assertFalse(valido(firmar(Map.of("roles", java.util.List.of("ESTUDIANTE"))),
                usuario(1L, "ana@example.com", 0)));
    }

    @Test
    void versionDecimalOTexto_noSeTruncaNiSeConvierteAUnaVersionValida() {
        assertFalse(valido(firmar(Map.of("userId", 1L, "credentialVersion", 0.5)),
                usuario(1L, "ana@example.com", 0)));
        assertFalse(valido(firmar(Map.of("userId", 1L, "credentialVersion", "0")),
                usuario(1L, "ana@example.com", 0)));
    }

    private String firmar(Map<String, ?> claims) {
        return Jwts.builder().setClaims(claims).setSubject("ana@example.com")
                .setExpiration(new Date(System.currentTimeMillis() + 60000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();
    }

    private boolean valido(String token, Usuario usuario) {
        return jwt.isTokenValid(token, UsuarioPrincipal.fromUsuario(usuario));
    }

    private Usuario usuario(Long id, String email, long version) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setEmail(email);
        usuario.setActivo(true);
        Rol rol = new Rol();
        rol.setNombre("ESTUDIANTE");
        rol.setActivo(true);
        usuario.setRol(rol);
        usuario.setVersionCredenciales(version);
        return usuario;
    }
}
