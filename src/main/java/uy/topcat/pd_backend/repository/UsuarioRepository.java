package uy.topcat.pd_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import uy.topcat.pd_backend.model.Usuario;

import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    @EntityGraph(attributePaths = "rol")
    Optional<Usuario> findByEmail(String email);
    @EntityGraph(attributePaths = "rol")
    Optional<Usuario> findByEmailAndActivoTrue(String email);
    boolean existsByEmail(String email);

    /** Bloquea la fila base antes de leer/modificar credenciales en una transacción. */
    @Query(value = "SELECT id_usuario FROM proyecto.usuarios WHERE id_usuario = :id FOR UPDATE", nativeQuery = true)
    Optional<Long> bloquearPorId(@Param("id") Long id);
}
