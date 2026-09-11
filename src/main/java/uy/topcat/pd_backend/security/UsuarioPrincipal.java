package uy.topcat.pd_backend.security;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import uy.topcat.pd_backend.model.Rol;
import uy.topcat.pd_backend.model.Usuario;

@Getter
public class UsuarioPrincipal implements UserDetails {

    private final Usuario usuario;
    private final List<GrantedAuthority> authorities;

    private UsuarioPrincipal(Usuario usuario, List<GrantedAuthority> authorities) {
        this.usuario = usuario;
        this.authorities = authorities;
    }

    public static UsuarioPrincipal fromUsuario(Usuario usuario) {
        return new UsuarioPrincipal(usuario, buildAuthorities(usuario));
    }

    public List<String> getRoleNames() {
        return authorities.stream()
                .map(GrantedAuthority::getAuthority)
                .map(auth -> auth.replaceFirst("^ROLE_", ""))
                .toList();
    }

    private static List<GrantedAuthority> buildAuthorities(Usuario usuario) {
        return List.of(new SimpleGrantedAuthority("ROLE_" + extractRoleName(usuario.getRol())));
    }

    private static String extractRoleName(Rol rol) {
        if (Objects.isNull(rol) || Objects.isNull(rol.getNombre()) || rol.getNombre().isBlank()) {
            return "ESTUDIANTE";
        }

        String normalized = rol.getNombre().trim().toUpperCase();

        if (normalized.equals("ADMIN") || normalized.equals("FUNCIONARIO") || normalized.equals("ESTUDIANTE")) {
            return normalized;
        }

        return "ESTUDIANTE"; // Default
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return usuario.getPassword();
    }

    @Override
    public String getUsername() {
        return usuario.getEmail();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return Boolean.TRUE.equals(usuario.getActivo());
    }
}