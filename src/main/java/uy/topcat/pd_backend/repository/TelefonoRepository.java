package uy.topcat.pd_backend.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uy.topcat.pd_backend.model.Telefono;

@Repository
public interface TelefonoRepository extends JpaRepository<Telefono, Long> {

  List<Telefono> findAllByActivoTrue();

  List<Telefono> findAllByEstudianteId(Long idEstudiante);
}
