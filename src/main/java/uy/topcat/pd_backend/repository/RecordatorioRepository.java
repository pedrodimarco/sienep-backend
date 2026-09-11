package uy.topcat.pd_backend.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uy.topcat.pd_backend.model.Recordatorio;

@Repository
public interface RecordatorioRepository extends JpaRepository<Recordatorio, Long> {

  Boolean existsByCodRecordatorio(Long codRecordatorio);

  Optional<Recordatorio> findByCodRecordatorio(Long codRecordatorio);

  List<Recordatorio> findAllByActivoTrue();

  List<Recordatorio> findAllByInstanciaId(Long idInstancia);

  boolean existsByTipoId(Long idTipoRecordatorio);

  /** Recordatorios activos cuya fecha cae dentro de la ventana indicada (para el scheduler). */
  List<Recordatorio> findByActivoTrueAndFechaHoraBetween(LocalDateTime desde, LocalDateTime hasta);
}
