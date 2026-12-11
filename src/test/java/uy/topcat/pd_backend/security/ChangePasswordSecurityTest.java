package uy.topcat.pd_backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import uy.topcat.pd_backend.config.AuditAspect;
import uy.topcat.pd_backend.config.SecurityConfig;
import uy.topcat.pd_backend.controller.AuthController;
import uy.topcat.pd_backend.exception.GlobalExceptionHandler;
import uy.topcat.pd_backend.model.Rol;
import uy.topcat.pd_backend.model.Usuario;
import uy.topcat.pd_backend.repository.UsuarioRepository;
import uy.topcat.pd_backend.service.AuditoriaService;
import uy.topcat.pd_backend.service.AuthService;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Prueba HTTP con filtros JWT, BCrypt, servicio y aspecto reales; sin escribir en PostgreSQL. */
@SpringJUnitConfig(ChangePasswordSecurityTest.TestConfig.class)
@WebAppConfiguration
@TestPropertySource(properties = {
        "security.jwt.secret=" + ChangePasswordSecurityTest.SECRET,
        "security.jwt.expiration-minutes=120"
})
class ChangePasswordSecurityTest {

    static final String SECRET = "auth-01-test-secret-key-auth-01-test-secret-key-123456";
    private static final String CURRENT = "Anterior123";
    private static final String NEW = "Distinta456";
    private static final String PATH = "/api/auth/v1/password";

    @TestConfiguration
    @EnableWebMvc
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    @Import({SecurityConfig.class, AuthController.class, AuthService.class,
            UsuarioDetailService.class, JwtService.class, JwtAuthenticationFilter.class,
            AuditAspect.class, GlobalExceptionHandler.class})
    static class TestConfig {
        @Bean
        UsuarioRepository usuarioRepository() {
            return mock(UsuarioRepository.class);
        }

        @Bean
        AuditoriaService auditoriaService() {
            return mock(AuditoriaService.class);
        }

        @Bean
        TokenBlacklistService tokenBlacklistService() {
            return mock(TokenBlacklistService.class);
        }
    }

    @Autowired private WebApplicationContext context;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private AuditoriaService auditoriaService;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;
    @Autowired private TokenBlacklistService blacklist;

    private final ObjectMapper json = new ObjectMapper();
    private MockMvc mvc;
    private Usuario usuario;
    private String originalHash;

    @BeforeEach
    void setUp() {
        reset(usuarioRepository, auditoriaService, blacklist);
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        Rol rol = new Rol();
        rol.setNombre("ESTUDIANTE");
        rol.setActivo(true);
        usuario = new Usuario();
        usuario.setId(42L);
        usuario.setEmail("ana@example.com");
        usuario.setNombre("Ana");
        usuario.setActivo(true);
        usuario.setRol(rol);
        originalHash = passwordEncoder.encode(CURRENT);
        usuario.setPassword(originalHash);

        when(usuarioRepository.findById(42L)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.findByEmail(usuario.getEmail())).thenReturn(Optional.of(usuario));
        when(usuarioRepository.findByEmailAndActivoTrue(usuario.getEmail()))
                .thenAnswer(inv -> Boolean.TRUE.equals(usuario.getActivo())
                        ? Optional.of(usuario) : Optional.empty());
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void loginAuditaUnaSolaVez_laCuentaDeLasCredencialesAunqueHayaOtraSesion() throws Exception {
        Usuario otra = new Usuario();
        otra.setId(99L);
        otra.setEmail("otra@example.com");
        otra.setActivo(true);
        otra.setRol(usuario.getRol());
        when(usuarioRepository.findByEmailAndActivoTrue(otra.getEmail())).thenReturn(Optional.of(otra));
        String otraSesion = jwtService.generateToken(UsuarioPrincipal.fromUsuario(otra));

        mvc.perform(post("/api/auth/v1/login").header(HttpHeaders.AUTHORIZATION, "Bearer " + otraSesion)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", usuario.getEmail(), "password", CURRENT))))
                .andExpect(status().isOk());

        verify(auditoriaService).registrarLoginExitoso(42L, usuario.getEmail());
        verifyNoMoreInteractions(auditoriaService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"passwordIncorrecta", "cuentaInexistente", "cuentaInactiva"})
    void loginRechazado_registraSoloElIntentoNoAutenticado(String caso) throws Exception {
        String password = CURRENT;
        if (caso.equals("passwordIncorrecta")) password = "Incorrecta789";
        if (caso.equals("cuentaInexistente")) {
            when(usuarioRepository.findByEmail(usuario.getEmail())).thenReturn(Optional.empty());
        }
        if (caso.equals("cuentaInactiva")) usuario.setActivo(false);

        mvc.perform(post("/api/auth/v1/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", usuario.getEmail(), "password", password))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.token").doesNotExist());

        verify(auditoriaService).registrarLoginFallido(usuario.getEmail());
        verifyNoMoreInteractions(auditoriaService);
    }

    @Test
    void loginConAuditoriaNoDisponible_noDevuelveTokenNiCredenciales() throws Exception {
        doThrow(new IllegalStateException("Error interno " + CURRENT + " " + originalHash))
                .when(auditoriaService).registrarLoginExitoso(42L, usuario.getEmail());

        mvc.perform(post("/api/auth/v1/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", usuario.getEmail(), "password", CURRENT))))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(content().string(not(containsString(CURRENT))))
                .andExpect(content().string(not(containsString(originalHash))));

        verify(auditoriaService).registrarLoginExitoso(42L, usuario.getEmail());
        verifyNoMoreInteractions(auditoriaService);
    }

    @Test
    void loginMalFormado_noSeRegistraComoIntentoDeAutenticacion() throws Exception {
        mvc.perform(post("/api/auth/v1/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", usuario.getEmail(), "password", ""))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(usuarioRepository, auditoriaService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "FUNCIONARIO", "ESTUDIANTE", "INVITADO"})
    void rolDesactivado_rechazaSesionAnteriorYNuevoLogin(String rol) throws Exception {
        usuario.getRol().setNombre(rol);
        String auth = bearer();
        usuario.getRol().setActivo(false);
        mvc.perform(get("/api/auth/v1/me").header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(auditoriaService);
        mvc.perform(post("/api/auth/v1/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", usuario.getEmail(), "password", CURRENT))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.token").doesNotExist());
        verify(auditoriaService).registrarLoginFallido(usuario.getEmail());
        verifyNoMoreInteractions(auditoriaService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"INVITADO", "COORDINADOR"})
    void invitadoYPersonalizado_soloConsultanSuCuenta_yNoHeredanAcceso(String rol) throws Exception {
        usuario.getRol().setNombre(rol);
        String auth = bearer();
        mvc.perform(get("/api/auth/v1/me").header(HttpHeaders.AUTHORIZATION, auth).param("id", "999"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.rol").value(rol)).andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.versionCredenciales").doesNotExist());
        for (String path : java.util.List.of("/api/estudiante/v1", "/api/rol/v1", "/api/instancia/v1",
                "/api/reporte/v1", "/api/auditoria/v1", "/api/permiso/v1", "/api/no-configurada")) {
            mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, auth)).andExpect(status().isForbidden());
        }
        verifyNoInteractions(auditoriaService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "FUNCIONARIO", "ESTUDIANTE", "INVITADO"})
    void cambiaPasswordPropiaParaCualquierRol_yAuditaSinCredenciales(String rol) throws Exception {
        usuario.getRol().setNombre(rol);

        mvc.perform(put(PATH).header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(body(CURRENT, NEW)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        assertNotEquals(NEW, usuario.getPassword());
        assertTrue(passwordEncoder.matches(NEW, usuario.getPassword()));
        assertFalse(passwordEncoder.matches(CURRENT, usuario.getPassword()));
        verify(usuarioRepository).findById(42L);
        verify(usuarioRepository).save(usuario);
        verify(auditoriaService).registrar(eq(usuario.getEmail()), eq("MODIFICACION"),
                eq("Usuario"), eq(42L), eq("{}"), anyString(), eq(true));
    }

    @Test
    void despuesDelCambio_loginRechazaPasswordAnterior_yAceptaLaNueva() throws Exception {
        mvc.perform(put(PATH).header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(body(CURRENT, NEW)))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/auth/v1/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", usuario.getEmail(), "password", CURRENT))))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/auth/v1/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", usuario.getEmail(), "password", NEW))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(content().string(not(containsString(NEW))));
    }

    @Test
    void cambioInvalidaDosSesiones_yElNuevoTokenPermiteOperar() throws Exception {
        String primera = bearer();
        String segunda = bearer();
        mvc.perform(put(PATH).header(HttpHeaders.AUTHORIZATION, primera)
                        .contentType(MediaType.APPLICATION_JSON).content(body(CURRENT, NEW)))
                .andExpect(status().isNoContent());

        for (String anterior : java.util.List.of(primera, segunda)) {
            mvc.perform(put(PATH).header(HttpHeaders.AUTHORIZATION, anterior)
                            .contentType(MediaType.APPLICATION_JSON).content(body(NEW, CURRENT)))
                    .andExpect(status().isUnauthorized());
        }
        assertTrue(passwordEncoder.matches(NEW, usuario.getPassword()));
        verify(usuarioRepository, times(1)).save(usuario);

        var login = mvc.perform(post("/api/auth/v1/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", usuario.getEmail(), "password", NEW))))
                .andExpect(status().isOk()).andReturn();
        String nuevoToken = json.readTree(login.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(put(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + nuevoToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body(NEW, CURRENT)))
                .andExpect(status().isNoContent());
        assertTrue(passwordEncoder.matches(CURRENT, usuario.getPassword()));
    }

    @Test
    void passwordActualIncorrecta_noModificaNiExponeCredenciales() throws Exception {
        mvc.perform(put(PATH).header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(body("Incorrecta789", NEW)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La contraseña actual es incorrecta."))
                .andExpect(content().string(not(containsString("Incorrecta789"))))
                .andExpect(content().string(not(containsString(NEW))));

        assertTrue(passwordEncoder.matches(CURRENT, usuario.getPassword()));
        verify(usuarioRepository, never()).save(any());
        verify(auditoriaService).registrarFallo(eq(usuario.getEmail()), eq("MODIFICACION"),
                eq("Usuario"), isNull(), eq("{\"error\":\"La operación no pudo completarse\"}"),
                anyString());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "corta", "abcdefghijklmnopqrstu"})
    void nuevaPasswordInvalida_rechazaSinModificar(String nueva) throws Exception {
        mvc.perform(put(PATH).header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(body(CURRENT, nueva)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("newPassword"))
                .andExpect(content().string(not(containsString(CURRENT))));

        verify(usuarioRepository, never()).save(any());
        assertTrue(passwordEncoder.matches(CURRENT, usuario.getPassword()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void passwordActualVacia_rechazaSinModificar(String actual) throws Exception {
        mvc.perform(put(PATH).header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(body(actual, NEW)))
                .andExpect(status().isBadRequest());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void mismaPassword_rechazaSinModificar() throws Exception {
        mvc.perform(put(PATH).header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(body(CURRENT, CURRENT)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La nueva contraseña debe ser distinta de la actual."));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void sinToken_rechazaAntesDeConsultarUsuario() throws Exception {
        mvc.perform(put(PATH).contentType(MediaType.APPLICATION_JSON).content(body(CURRENT, NEW)))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(usuarioRepository, auditoriaService);
    }

    @Test
    void tokenInvalido_rechazaAntesDeCambiarPassword() throws Exception {
        mvc.perform(put(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer token-invalido")
                        .contentType(MediaType.APPLICATION_JSON).content(body(CURRENT, NEW)))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(usuarioRepository, auditoriaService);
    }

    @Test
    void tokenVencido_rechazaAntesDeCambiarPassword() throws Exception {
        String token = new JwtService(SECRET, -1).generateToken(UsuarioPrincipal.fromUsuario(usuario));
        mvc.perform(put(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body(CURRENT, NEW)))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(usuarioRepository, auditoriaService);
    }

    @Test
    void tokenRevocado_rechazaAntesDeCambiarPassword() throws Exception {
        String token = jwtService.generateToken(UsuarioPrincipal.fromUsuario(usuario));
        when(blacklist.estaRevocado(jwtService.extractJti(token))).thenReturn(true);
        mvc.perform(put(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body(CURRENT, NEW)))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(usuarioRepository, auditoriaService);
    }

    @Test
    void cuentaDadaDeBaja_rechazaInclusoConTokenAnterior() throws Exception {
        String auth = bearer();
        usuario.setActivo(false);
        mvc.perform(put(PATH).header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON).content(body(CURRENT, NEW)))
                .andExpect(status().isUnauthorized());
        verify(usuarioRepository, never()).save(any());
        verifyNoInteractions(auditoriaService);
    }

    @Test
    void errorInterno_noExponeCredencialesEnRespuestaNiAuditoria() throws Exception {
        when(usuarioRepository.save(any())).thenThrow(new IllegalStateException("Error " + CURRENT + " " + NEW));
        mvc.perform(put(PATH).header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(body(CURRENT, NEW)))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(not(containsString(CURRENT))))
                .andExpect(content().string(not(containsString(NEW))));
        verify(auditoriaService).registrarFallo(eq(usuario.getEmail()), eq("MODIFICACION"), eq("Usuario"),
                isNull(), eq("{\"error\":\"La operación no pudo completarse\"}"), anyString());
    }

    private String bearer() {
        return "Bearer " + jwtService.generateToken(UsuarioPrincipal.fromUsuario(usuario));
    }

    private String body(String actual, String nueva) throws Exception {
        Map<String, String> request = new HashMap<>();
        request.put("currentPassword", actual);
        request.put("newPassword", nueva);
        return json.writeValueAsString(request);
    }
}
