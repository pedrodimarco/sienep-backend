package uy.topcat.pd_backend.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uy.topcat.pd_backend.model.Carrera;

@Repository
public interface CarreraRepository extends JpaRepository<Carrera, Long> {

  List<Carrera> findAllByActivoTrue();
}
