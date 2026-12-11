package uy.topcat.pd_backend.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import uy.topcat.pd_backend.dto.ErrorResponse;
import uy.topcat.pd_backend.security.JwtAuthenticationFilter;
import uy.topcat.pd_backend.security.UsuarioDetailService;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final UsuarioDetailService usuarioDetailService;
    private final ObjectMapper errorMapper = new ObjectMapper().findAndRegisterModules()
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, error) ->
                                escribirError(request, response, HttpStatus.UNAUTHORIZED, "Autenticación ausente o inválida."))
                        .accessDeniedHandler((request, response, error) ->
                                escribirError(request, response, HttpStatus.FORBIDDEN, "No tiene permisos para acceder a este recurso")))
                .authorizeHttpRequests(auth -> auth
                        // Rutas públicas
                        .requestMatchers(HttpMethod.POST, "/api/auth/v1/login", "/api/auth/v1/logout").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/api/auth/v1/password").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/auth/v1/me").authenticated()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/error").permitAll()

                        // Catálogos: solo ADMIN y FUNCIONARIO
                        .requestMatchers("/api/rol/v1/**").hasAnyRole("ADMIN", "FUNCIONARIO")
                        .requestMatchers("/api/carrera/v1/**").hasAnyRole("ADMIN", "FUNCIONARIO")
                        .requestMatchers("/api/grupo/v1/**").hasAnyRole("ADMIN", "FUNCIONARIO")
                        .requestMatchers("/api/categoria/v1/**").hasAnyRole("ADMIN", "FUNCIONARIO")
                        .requestMatchers("/api/recordatorio/v1/**").hasAnyRole("ADMIN", "FUNCIONARIO")
                        .requestMatchers("/api/tipo-recordatorio/v1/**").hasAnyRole("ADMIN", "FUNCIONARIO")
                        .requestMatchers("/api/telefono/v1/**").hasAnyRole("ADMIN", "FUNCIONARIO")

                        // Archivos adjuntos (RF09): informes médicos y otros documentos de la
                        // ficha, solo para el equipo educativo
                        .requestMatchers("/api/archivo/v1/**").hasAnyRole("ADMIN", "FUNCIONARIO")

                        // Reportes (RF30): solo el equipo educativo (ADMIN y FUNCIONARIO)
                        .requestMatchers("/api/reporte/v1/**").hasAnyRole("ADMIN", "FUNCIONARIO")

                        // Bitácora de auditoría: solo ADMIN
                        .requestMatchers("/api/auditoria/v1/**").hasRole("ADMIN")

                        // Estudiantes: lectura para todos los roles (el service limita al propio
                        // estudiante sus datos), escritura para ADMIN y FUNCIONARIO
                        .requestMatchers(HttpMethod.GET, "/api/estudiante/v1/**")
                        .hasAnyRole("ADMIN", "FUNCIONARIO", "ESTUDIANTE")
                        .requestMatchers(HttpMethod.POST, "/api/estudiante/v1/**")
                        .hasAnyRole("ADMIN", "FUNCIONARIO")
                        .requestMatchers(HttpMethod.PUT, "/api/estudiante/v1/**")
                        .hasAnyRole("ADMIN", "FUNCIONARIO")
                        .requestMatchers(HttpMethod.DELETE, "/api/estudiante/v1/**")
                        .hasAnyRole("ADMIN", "FUNCIONARIO")

                        // Instancias: lectura para todos los roles (el service limita al propio
                        // estudiante sus instancias), escritura solo para ADMIN y FUNCIONARIO
                        .requestMatchers(HttpMethod.GET, "/api/instancia/v1/**")
                        .hasAnyRole("ADMIN", "FUNCIONARIO", "ESTUDIANTE")
                        .requestMatchers(HttpMethod.POST, "/api/instancia/v1/**")
                        .hasAnyRole("ADMIN", "FUNCIONARIO")
                        .requestMatchers(HttpMethod.PUT, "/api/instancia/v1/**")
                        .hasAnyRole("ADMIN", "FUNCIONARIO")
                        .requestMatchers(HttpMethod.DELETE, "/api/instancia/v1/**")
                        .hasAnyRole("ADMIN", "FUNCIONARIO")

                        // INVITADO y roles personalizados no heredan acceso por autenticarse.
                        // Los permisos de roles personalizados se implementarán en ADM-01.
                        .requestMatchers("/api/**").hasAnyRole("ADMIN", "FUNCIONARIO", "ESTUDIANTE")
                        .anyRequest().denyAll())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    private void escribirError(HttpServletRequest request, HttpServletResponse response,
                              HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        if (status == HttpStatus.UNAUTHORIZED) response.setHeader("WWW-Authenticate", "Bearer");
        errorMapper.writeValue(response.getOutputStream(), ErrorResponse.of(status, message, request.getRequestURI()));
    }
}
