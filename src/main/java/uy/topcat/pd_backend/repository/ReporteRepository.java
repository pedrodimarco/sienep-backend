package uy.topcat.pd_backend.repository;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import uy.topcat.pd_backend.model.Instancia;

/**
 * Consultas de agregación para los reportes RF30. Todas aceptan filtros opcionales
 * (un parámetro {@code null} desactiva ese criterio) y sólo consideran instancias y
 * recordatorios activos (la baja lógica los excluye del reporte).
 *
 * <p>El período acota por la fecha de la instancia ({@code fec_hora}); los recordatorios
 * se cuentan por la instancia a la que pertenecen.
 *
 * <p>Los filtros opcionales usan el patrón {@code (cast(:p as ...) is null or col = :p)}: el
 * {@code cast} le da tipo explícito al parámetro para que PostgreSQL pueda preparar la
 * sentencia cuando el bind es {@code null} (sin él falla con 42P18, "could not determine data
 * type of parameter"). El {@code cast} no altera la semántica: cuando el parámetro es nulo el
 * {@code OR} cortocircuita y la condición no filtra.
 */
@Repository
public interface ReporteRepository extends JpaRepository<Instancia, Long> {

    /** Totales consolidados de instancias, incidencias y comunes del filtro. */
    interface MetricaInstancia {
        long getTotalInstancias();
        Long getTotalIncidencias();
        Long getTotalComunes();
    }

    /** Métricas de instancias agrupadas por una dimensión (carrera o grupo). */
    interface MetricaInstanciaAgrupada {
        Long getId();
        String getNombre();
        long getTotalInstancias();
        Long getTotalIncidencias();
        Long getTotalComunes();
    }

    /** Conteo simple asociado a un id de dimensión (carrera o grupo). */
    interface ConteoAgrupado {
        Long getId();
        long getTotal();
    }

    @Query("""
            SELECT COUNT(i) AS totalInstancias,
                   SUM(CASE WHEN TYPE(i) = Incidencia THEN 1 ELSE 0 END) AS totalIncidencias,
                   SUM(CASE WHEN TYPE(i) = InstanciaComun THEN 1 ELSE 0 END) AS totalComunes
            FROM Instancia i
              JOIN i.estudiante e
              LEFT JOIN e.carrera c
              LEFT JOIN e.grupo g
            WHERE i.activa = true
              AND (cast(:desde as LocalDateTime) IS NULL OR i.fechaHora >= :desde)
              AND (cast(:hasta as LocalDateTime) IS NULL OR i.fechaHora <= :hasta)
              AND (cast(:idCarrera as Long) IS NULL OR c.id = :idCarrera)
              AND (cast(:idGrupo as Long) IS NULL OR g.id = :idGrupo)
              AND (cast(:idEstudiante as Long) IS NULL OR e.id = :idEstudiante)
            """)
    MetricaInstancia totalesInstancias(@Param("desde") LocalDateTime desde,
                                       @Param("hasta") LocalDateTime hasta,
                                       @Param("idCarrera") Long idCarrera,
                                       @Param("idGrupo") Long idGrupo,
                                       @Param("idEstudiante") Long idEstudiante);

    @Query("""
            SELECT COUNT(r)
            FROM Recordatorio r
              JOIN r.instancia i
              JOIN i.estudiante e
              LEFT JOIN e.carrera c
              LEFT JOIN e.grupo g
            WHERE r.activo = true AND i.activa = true
              AND (cast(:desde as LocalDateTime) IS NULL OR i.fechaHora >= :desde)
              AND (cast(:hasta as LocalDateTime) IS NULL OR i.fechaHora <= :hasta)
              AND (cast(:idCarrera as Long) IS NULL OR c.id = :idCarrera)
              AND (cast(:idGrupo as Long) IS NULL OR g.id = :idGrupo)
              AND (cast(:idEstudiante as Long) IS NULL OR e.id = :idEstudiante)
            """)
    long totalRecordatorios(@Param("desde") LocalDateTime desde,
                            @Param("hasta") LocalDateTime hasta,
                            @Param("idCarrera") Long idCarrera,
                            @Param("idGrupo") Long idGrupo,
                            @Param("idEstudiante") Long idEstudiante);

    @Query("""
            SELECT c.id AS id, c.nombre AS nombre,
                   COUNT(i) AS totalInstancias,
                   SUM(CASE WHEN TYPE(i) = Incidencia THEN 1 ELSE 0 END) AS totalIncidencias,
                   SUM(CASE WHEN TYPE(i) = InstanciaComun THEN 1 ELSE 0 END) AS totalComunes
            FROM Instancia i
              JOIN i.estudiante e
              JOIN e.carrera c
              LEFT JOIN e.grupo g
            WHERE i.activa = true
              AND (cast(:desde as LocalDateTime) IS NULL OR i.fechaHora >= :desde)
              AND (cast(:hasta as LocalDateTime) IS NULL OR i.fechaHora <= :hasta)
              AND (cast(:idCarrera as Long) IS NULL OR c.id = :idCarrera)
              AND (cast(:idGrupo as Long) IS NULL OR g.id = :idGrupo)
              AND (cast(:idEstudiante as Long) IS NULL OR e.id = :idEstudiante)
            GROUP BY c.id, c.nombre
            ORDER BY c.nombre
            """)
    List<MetricaInstanciaAgrupada> instanciasPorCarrera(@Param("desde") LocalDateTime desde,
                                                         @Param("hasta") LocalDateTime hasta,
                                                         @Param("idCarrera") Long idCarrera,
                                                         @Param("idGrupo") Long idGrupo,
                                                         @Param("idEstudiante") Long idEstudiante);

    @Query("""
            SELECT g.id AS id, g.nombre AS nombre,
                   COUNT(i) AS totalInstancias,
                   SUM(CASE WHEN TYPE(i) = Incidencia THEN 1 ELSE 0 END) AS totalIncidencias,
                   SUM(CASE WHEN TYPE(i) = InstanciaComun THEN 1 ELSE 0 END) AS totalComunes
            FROM Instancia i
              JOIN i.estudiante e
              JOIN e.grupo g
              LEFT JOIN e.carrera c
            WHERE i.activa = true
              AND (cast(:desde as LocalDateTime) IS NULL OR i.fechaHora >= :desde)
              AND (cast(:hasta as LocalDateTime) IS NULL OR i.fechaHora <= :hasta)
              AND (cast(:idCarrera as Long) IS NULL OR c.id = :idCarrera)
              AND (cast(:idGrupo as Long) IS NULL OR g.id = :idGrupo)
              AND (cast(:idEstudiante as Long) IS NULL OR e.id = :idEstudiante)
            GROUP BY g.id, g.nombre
            ORDER BY g.nombre
            """)
    List<MetricaInstanciaAgrupada> instanciasPorGrupo(@Param("desde") LocalDateTime desde,
                                                      @Param("hasta") LocalDateTime hasta,
                                                      @Param("idCarrera") Long idCarrera,
                                                      @Param("idGrupo") Long idGrupo,
                                                      @Param("idEstudiante") Long idEstudiante);

    @Query("""
            SELECT c.id AS id, COUNT(r) AS total
            FROM Recordatorio r
              JOIN r.instancia i
              JOIN i.estudiante e
              JOIN e.carrera c
              LEFT JOIN e.grupo g
            WHERE r.activo = true AND i.activa = true
              AND (cast(:desde as LocalDateTime) IS NULL OR i.fechaHora >= :desde)
              AND (cast(:hasta as LocalDateTime) IS NULL OR i.fechaHora <= :hasta)
              AND (cast(:idCarrera as Long) IS NULL OR c.id = :idCarrera)
              AND (cast(:idGrupo as Long) IS NULL OR g.id = :idGrupo)
              AND (cast(:idEstudiante as Long) IS NULL OR e.id = :idEstudiante)
            GROUP BY c.id
            """)
    List<ConteoAgrupado> recordatoriosPorCarrera(@Param("desde") LocalDateTime desde,
                                                 @Param("hasta") LocalDateTime hasta,
                                                 @Param("idCarrera") Long idCarrera,
                                                 @Param("idGrupo") Long idGrupo,
                                                 @Param("idEstudiante") Long idEstudiante);

    @Query("""
            SELECT g.id AS id, COUNT(r) AS total
            FROM Recordatorio r
              JOIN r.instancia i
              JOIN i.estudiante e
              JOIN e.grupo g
              LEFT JOIN e.carrera c
            WHERE r.activo = true AND i.activa = true
              AND (cast(:desde as LocalDateTime) IS NULL OR i.fechaHora >= :desde)
              AND (cast(:hasta as LocalDateTime) IS NULL OR i.fechaHora <= :hasta)
              AND (cast(:idCarrera as Long) IS NULL OR c.id = :idCarrera)
              AND (cast(:idGrupo as Long) IS NULL OR g.id = :idGrupo)
              AND (cast(:idEstudiante as Long) IS NULL OR e.id = :idEstudiante)
            GROUP BY g.id
            """)
    List<ConteoAgrupado> recordatoriosPorGrupo(@Param("desde") LocalDateTime desde,
                                               @Param("hasta") LocalDateTime hasta,
                                               @Param("idCarrera") Long idCarrera,
                                               @Param("idGrupo") Long idGrupo,
                                               @Param("idEstudiante") Long idEstudiante);
}
