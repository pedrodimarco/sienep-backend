package uy.topcat.pd_backend.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uy.topcat.pd_backend.model.Rol;

@Repository
public interface RolRepository extends JpaRepository<Rol, Long> {

  Boolean existsByNombre(String nombre);

  Optional<Rol> findByNombre(String nombre);

  List<Rol> findAllByActivoTrue();
}
