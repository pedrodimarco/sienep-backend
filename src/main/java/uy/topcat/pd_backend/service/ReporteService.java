package uy.topcat.pd_backend.service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import uy.topcat.pd_backend.dto.ReporteAgrupadoDto;
import uy.topcat.pd_backend.dto.ReporteFiltroDto;
import uy.topcat.pd_backend.dto.ReporteResponseDto;
import uy.topcat.pd_backend.exception.BusinessException;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.repository.CarreraRepository;
import uy.topcat.pd_backend.repository.EstudianteRepository;
import uy.topcat.pd_backend.repository.GrupoRepository;
import uy.topcat.pd_backend.repository.ReporteRepository;
import uy.topcat.pd_backend.repository.ReporteRepository.ConteoAgrupado;
import uy.topcat.pd_backend.repository.ReporteRepository.MetricaInstancia;
import uy.topcat.pd_backend.repository.ReporteRepository.MetricaInstanciaAgrupada;

/**
 * Genera los reportes RF30: valida los criterios, resuelve el período sobre la fecha de la
 * instancia y consolida métricas de instancias, incidencias, comunes y recordatorios, con
 * desglose por carrera y por grupo.
 */
@Service
@RequiredArgsConstructor
public class ReporteService {

    private final ReporteRepository reporteRepository;
    private final CarreraRepository carreraRepository;
    private final GrupoRepository grupoRepository;
    private final EstudianteRepository estudianteRepository;

    public ReporteResponseDto generar(ReporteFiltroDto filtro) {
        ReporteFiltroDto criterios = filtro == null ? new ReporteFiltroDto() : filtro;
        validarFiltro(criterios);

        LocalDateTime desde = criterios.getDesde() == null ? null : criterios.getDesde().atStartOfDay();
        LocalDateTime hasta = criterios.getHasta() == null ? null : criterios.getHasta().atTime(LocalTime.MAX);
        Long idCarrera = criterios.getIdCarrera();
        Long idGrupo = criterios.getIdGrupo();
        Long idEstudiante = criterios.getIdEstudiante();

        MetricaInstancia totales =
                reporteRepository.totalesInstancias(desde, hasta, idCarrera, idGrupo, idEstudiante);
        long totalRecordatorios =
                reporteRepository.totalRecordatorios(desde, hasta, idCarrera, idGrupo, idEstudiante);

        List<ReporteAgrupadoDto> porCarrera = combinar(
                reporteRepository.instanciasPorCarrera(desde, hasta, idCarrera, idGrupo, idEstudiante),
                reporteRepository.recordatoriosPorCarrera(desde, hasta, idCarrera, idGrupo, idEstudiante));
        List<ReporteAgrupadoDto> porGrupo = combinar(
                reporteRepository.instanciasPorGrupo(desde, hasta, idCarrera, idGrupo, idEstudiante),
                reporteRepository.recordatoriosPorGrupo(desde, hasta, idCarrera, idGrupo, idEstudiante));

        return ReporteResponseDto.builder()
                .filtro(criterios)
                .generadoEn(LocalDateTime.now())
                .totalInstancias(totales.getTotalInstancias())
                .totalIncidencias(nz(totales.getTotalIncidencias()))
                .totalComunes(nz(totales.getTotalComunes()))
                .totalRecordatorios(totalRecordatorios)
                .porCarrera(porCarrera)
                .porGrupo(porGrupo)
                .build();
    }

    private void validarFiltro(ReporteFiltroDto f) {
        if (f.getDesde() != null && f.getHasta() != null && f.getDesde().isAfter(f.getHasta())) {
            throw new BusinessException("La fecha 'desde' no puede ser posterior a la fecha 'hasta'.");
        }
        if (f.getIdCarrera() != null && !carreraRepository.existsById(f.getIdCarrera())) {
            throw new NotFoundException("Carrera no encontrada.");
        }
        if (f.getIdGrupo() != null && !grupoRepository.existsById(f.getIdGrupo())) {
            throw new NotFoundException("Grupo no encontrado.");
        }
        if (f.getIdEstudiante() != null && !estudianteRepository.existsById(f.getIdEstudiante())) {
            throw new NotFoundException("Estudiante no encontrado.");
        }
    }

    private List<ReporteAgrupadoDto> combinar(List<MetricaInstanciaAgrupada> instancias,
                                              List<ConteoAgrupado> recordatorios) {
        Map<Long, Long> recordatoriosPorId = recordatorios.stream()
                .collect(Collectors.toMap(ConteoAgrupado::getId, ConteoAgrupado::getTotal));

        return instancias.stream()
                .map(m -> ReporteAgrupadoDto.builder()
                        .id(m.getId())
                        .nombre(m.getNombre())
                        .totalInstancias(m.getTotalInstancias())
                        .totalIncidencias(nz(m.getTotalIncidencias()))
                        .totalComunes(nz(m.getTotalComunes()))
                        .totalRecordatorios(recordatoriosPorId.getOrDefault(m.getId(), 0L))
                        .build())
                .toList();
    }

    private long nz(Long valor) {
        return valor == null ? 0L : valor;
    }
}
