package uy.topcat.pd_backend.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uy.topcat.pd_backend.repository.UsuarioRepository;

@Service
@RequiredArgsConstructor
public class UsuarioDetailService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return usuarioRepository.findByEmailAndActivoTrue(email)
                .map(UsuarioPrincipal::fromUsuario)
                .filter(UsuarioPrincipal::isEnabled)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
    }
}
