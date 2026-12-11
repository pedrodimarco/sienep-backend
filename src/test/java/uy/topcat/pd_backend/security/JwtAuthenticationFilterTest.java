package uy.topcat.pd_backend.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import uy.topcat.pd_backend.model.Usuario;
import uy.topcat.pd_backend.model.Rol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {

    private static final String SECRET = "dev-secret-key-dev-secret-key-dev-secret-key-123456";

    private JwtService jwtService;
    private TokenBlacklistService tokenBlacklistService;
    private JwtAuthenticationFilter filter;
    private String token;

    @BeforeEach
    void setUp() throws Exception {
        SecurityContextHolder.clearContext();

        jwtService = new JwtService(SECRET, 120);
        tokenBlacklistService = mock(TokenBlacklistService.class);

        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setEmail("ana@example.com");
        usuario.setNombre("Ana");
        usuario.setPassword("hashed");
        usuario.setActivo(true);
        Rol rol = new Rol();
        rol.setNombre("ESTUDIANTE");
        rol.setActivo(true);
        usuario.setRol(rol);
        UsuarioPrincipal principal = UsuarioPrincipal.fromUsuario(usuario);

        UserDetailsService userDetailsService = mock(UserDetailsService.class);
        when(userDetailsService.loadUserByUsername(anyString())).thenReturn(principal);

        filter = new JwtAuthenticationFilter(jwtService, userDetailsService, tokenBlacklistService);
        token = jwtService.generateToken(principal);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void tokenValido_autenticaLaRequest() throws Exception {
        ejecutarFiltro(token);

        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals("ana@example.com",
                SecurityContextHolder.getContext().getAuthentication().getName());
    }

    @Test
    void tokenRevocadoPorLogout_noAutenticaAunqueNoHayaExpirado() throws Exception {
        when(tokenBlacklistService.estaRevocado(jwtService.extractJti(token))).thenReturn(true);

        ejecutarFiltro(token);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void tokenGenerado_traeJtiParaPoderRevocarlo() {
        assertNotNull(jwtService.extractJti(token));
    }

    @Test
    void falloAlConsultarRevocaciones_noAutenticaElToken() throws Exception {
        when(tokenBlacklistService.estaRevocado(anyString())).thenThrow(new IllegalStateException("Base no disponible"));
        ejecutarFiltro(token);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    private void ejecutarFiltro(String tokenHeader) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/estudiante/v1");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + tokenHeader);
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        assertNotNull(chain.getRequest());
    }
}
