package uy.topcat.pd_backend.repository;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import uy.topcat.pd_backend.model.Auditoria;

@Repository
public interface AuditoriaRepository extends JpaRepository<Auditoria, Long> {

    @Query("""
            SELECT a FROM Auditoria a
            WHERE (cast(:desde as LocalDateTime) IS NULL OR a.fechaHora >= :desde)
              AND (cast(:hasta as LocalDateTime) IS NULL OR a.fechaHora <= :hasta)
            ORDER BY a.fechaHora DESC
            """)
    List<Auditoria> listarPorPeriodo(@Param("desde") LocalDateTime desde,
                                     @Param("hasta") LocalDateTime hasta);
}
