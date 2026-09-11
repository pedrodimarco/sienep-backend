package uy.topcat.pd_backend.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uy.topcat.pd_backend.model.Archivo;

@Repository
public interface ArchivoRepository extends JpaRepository<Archivo, Long> {

  List<Archivo> findAllByEstudianteId(Long idEstudiante);
}
