package uy.topcat.pd_backend.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import uy.topcat.pd_backend.model.Incidencia;
import uy.topcat.pd_backend.model.Instancia;

@Repository
public interface InstanciaRepository extends JpaRepository<Instancia, Long> {

  List<Instancia> findAllByActivaTrue();

  List<Instancia> findAllByEstudianteId(Long idEstudiante);

  /** Historial de incidencias activas (subtipo Incidencia de la jerarquía JOINED). */
  @Query("SELECT i FROM Incidencia i WHERE i.activa = true ORDER BY i.fechaHora DESC")
  List<Incidencia> findIncidenciasActivas();

  /** Mayor código de instancia existente (para generar uno nuevo al clonar). */
  @Query("SELECT COALESCE(MAX(i.codigoInstancia), 0) FROM Instancia i")
  Long maxCodigo();
}
