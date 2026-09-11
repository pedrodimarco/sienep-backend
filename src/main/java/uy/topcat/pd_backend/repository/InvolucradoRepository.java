package uy.topcat.pd_backend.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uy.topcat.pd_backend.model.Involucrado;

@Repository
public interface InvolucradoRepository extends JpaRepository<Involucrado, Long> {

  List<Involucrado> findAllByIncidenciaId(Long idIncidencia);
}
