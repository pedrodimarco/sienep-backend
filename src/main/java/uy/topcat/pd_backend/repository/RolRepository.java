package uy.topcat.pd_backend.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uy.topcat.pd_backend.model.Rol;

@Repository
public interface RolRepository extends JpaRepository<Rol, Long> {

  Boolean existsByNombre(String nombre);

  @Query("select count(r) > 0 from Rol r where upper(trim(r.nombre)) = :nombre and (:excluir is null or r.id <> :excluir)")
  boolean existeNombreNormalizado(@Param("nombre") String nombre, @Param("excluir") Long excluir);

  Optional<Rol> findByNombre(String nombre);

  List<Rol> findAllByActivoTrue();
}
