package uy.topcat.pd_backend.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uy.topcat.pd_backend.model.Grupo;

@Repository
public interface GrupoRepository extends JpaRepository<Grupo, Long> {

  List<Grupo> findAllByActivoTrue();

  List<Grupo> findAllByCarreraId(Long idCarrera);
}
