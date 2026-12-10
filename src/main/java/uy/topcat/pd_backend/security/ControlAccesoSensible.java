package uy.topcat.pd_backend.security;

import java.util.Set;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import uy.topcat.pd_backend.dto.EstudianteResponseDto;
import uy.topcat.pd_backend.dto.InstanciaResponseDto;

/**
 * Centraliza el control de acceso a los datos de un estudiante.
 *
 * <p>Roles privilegiados (ADMIN y FUNCIONARIO) tienen acceso total. El rol ESTUDIANTE solo
 * puede acceder a sus propios datos: las consultas por id ajeno se rechazan con 403 y los
 * listados se filtran para dejar únicamente su propia ficha/instancias. Además, los campos
 * sensibles del estudiante y el comentario confidencial de la instancia se redactan
 * ({@code null}) para cualquier rol no privilegiado. Todo opera sobre los DTOs ya mapeados,
 * de modo que es indiferente al endpoint que los produzca.
 */
@Component
public class ControlAccesoSensible {

    private static final Set<String> ROLES_PRIVILEGIADOS = Set.of("ROLE_ADMIN", "ROLE_FUNCIONARIO");

    /**
     * {@code true} para ADMIN y FUNCIONARIO. El funcionario, aunque su entidad no tenga
     * propiedades propias, se resuelve como {@code Usuario} base con rol FUNCIONARIO y por
     * lo tanto conserva acceso completo.
     */
    public boolean esPrivilegiado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(ROLES_PRIVILEGIADOS::contains);
    }

    public boolean puedeVerDatosSensibles() {
        return esPrivilegiado();
    }

    /** Id del usuario autenticado (en la jerarquía JOINED el id del estudiante == id de usuario). */
    public Long idUsuarioAutenticado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UsuarioPrincipal principal) {
            return principal.getUsuario().getId();
        }
        return null;
    }

    /** Un privilegiado accede a cualquier estudiante; un estudiante solo al propio. */
    public boolean puedeAccederAEstudiante(Long idEstudiante) {
        if (esPrivilegiado()) {
            return true;
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getAuthorities().stream()
                .noneMatch(authority -> "ROLE_ESTUDIANTE".equals(authority.getAuthority()))) {
            return false;
        }
        Long propio = idUsuarioAutenticado();
        return propio != null && propio.equals(idEstudiante);
    }

    /**
     * Predicado para {@code @PostFilter}/{@code @PostAuthorize}: ¿puede el solicitante ver este
     * estudiante? Privilegiados ven a cualquiera; un estudiante solo a sí mismo.
     */
    public boolean puedeVerEstudiante(EstudianteResponseDto dto) {
        return dto != null && puedeAccederAEstudiante(dto.getId());
    }

    /**
     * Predicado para {@code @PostFilter}/{@code @PostAuthorize}: ¿puede el solicitante ver esta
     * instancia? Se decide según el estudiante dueño de la instancia.
     */
    public boolean puedeVerInstancia(InstanciaResponseDto dto) {
        return dto != null && dto.getEstudiante() != null
                && puedeAccederAEstudiante(dto.getEstudiante().getId());
    }

    /**
     * Redacta los campos sensibles del estudiante cuando el solicitante no está autorizado.
     * Devuelve el mismo dto (mutado) para facilitar su uso en streams.
     */
    public EstudianteResponseDto aplicar(EstudianteResponseDto dto) {
        if (dto != null && !puedeVerDatosSensibles()) {
            dto.setDireccion(null);
            dto.setSistemaSalud(null);
            dto.setMotivoDerivacion(null);
            dto.setObservaciones(null);
            dto.setObservacionesConfidenciales(null);
        }
        return dto;
    }

    /**
     * Redacta el comentario confidencial de la instancia y los datos sensibles del estudiante
     * embebido cuando el solicitante no está autorizado.
     */
    public InstanciaResponseDto aplicar(InstanciaResponseDto dto) {
        if (dto == null) {
            return null;
        }
        if (!puedeVerDatosSensibles()) {
            dto.setComentarioConfidencial(null);
        }
        aplicar(dto.getEstudiante());
        return dto;
    }
}
