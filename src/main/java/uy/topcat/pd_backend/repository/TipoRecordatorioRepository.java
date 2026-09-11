package uy.topcat.pd_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uy.topcat.pd_backend.model.TipoRecordatorio;

@Repository
public interface TipoRecordatorioRepository extends JpaRepository<TipoRecordatorio, Long> {

  boolean existsByNombreIgnoreCase(String nombre);

  boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
}
