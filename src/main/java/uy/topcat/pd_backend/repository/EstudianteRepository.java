package uy.topcat.pd_backend.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import uy.topcat.pd_backend.model.Estudiante;

@Repository
public interface EstudianteRepository extends JpaRepository<Estudiante, Long> {

  Boolean existsByCedula(String cedula);

  Boolean existsByEmail(String email);

  Optional<Estudiante> findByCedula(String cedula);

  Optional<Estudiante> findByEmail(String email);

  List<Estudiante> findAllByActivoTrue();

  @Query("SELECT e FROM Estudiante e WHERE e.activo = true AND ("
      + "LOWER(e.nombre) LIKE LOWER(CONCAT('%', :q, '%')) OR "
      + "LOWER(e.apellido) LIKE LOWER(CONCAT('%', :q, '%')) OR "
      + "LOWER(e.cedula) LIKE LOWER(CONCAT('%', :q, '%')))")
  List<Estudiante> buscar(@Param("q") String q);
}
