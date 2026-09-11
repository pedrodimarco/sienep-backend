package uy.topcat.pd_backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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

@ExtendWith(MockitoExtension.class)
class ReporteServiceTest {

    @Mock
    private ReporteRepository reporteRepository;

    @Mock
    private CarreraRepository carreraRepository;

    @Mock
    private GrupoRepository grupoRepository;

    @Mock
    private EstudianteRepository estudianteRepository;

    @InjectMocks
    private ReporteService reporteService;

    private MetricaInstancia totales(long instancias, Long incidencias, Long comunes) {
        MetricaInstancia m = mock(MetricaInstancia.class);
        lenient().when(m.getTotalInstancias()).thenReturn(instancias);
        lenient().when(m.getTotalIncidencias()).thenReturn(incidencias);
        lenient().when(m.getTotalComunes()).thenReturn(comunes);
        return m;
    }

    private MetricaInstanciaAgrupada agrupada(Long id, String nombre, long inst, Long inc, Long com) {
        MetricaInstanciaAgrupada m = mock(MetricaInstanciaAgrupada.class);
        lenient().when(m.getId()).thenReturn(id);
        lenient().when(m.getNombre()).thenReturn(nombre);
        lenient().when(m.getTotalInstancias()).thenReturn(inst);
        lenient().when(m.getTotalIncidencias()).thenReturn(inc);
        lenient().when(m.getTotalComunes()).thenReturn(com);
        return m;
    }

    private ConteoAgrupado conteo(Long id, long total) {
        ConteoAgrupado c = mock(ConteoAgrupado.class);
        lenient().when(c.getId()).thenReturn(id);
        lenient().when(c.getTotal()).thenReturn(total);
        return c;
    }

    @Test
    void generar_sinFiltros_consolidaTotalesYDesgloses() {
        MetricaInstancia totales = totales(10L, 3L, 6L);
        MetricaInstanciaAgrupada carrera = agrupada(1L, "Sistemas", 8L, 2L, 5L);
        MetricaInstanciaAgrupada grupo = agrupada(20L, "Grupo A", 8L, 2L, 5L);
        ConteoAgrupado recordatorioCarrera = conteo(1L, 4L);

        when(reporteRepository.totalesInstancias(any(), any(), any(), any(), any())).thenReturn(totales);
        when(reporteRepository.totalRecordatorios(any(), any(), any(), any(), any())).thenReturn(7L);
        when(reporteRepository.instanciasPorCarrera(any(), any(), any(), any(), any()))
                .thenReturn(List.of(carrera));
        when(reporteRepository.recordatoriosPorCarrera(any(), any(), any(), any(), any()))
                .thenReturn(List.of(recordatorioCarrera));
        when(reporteRepository.instanciasPorGrupo(any(), any(), any(), any(), any()))
                .thenReturn(List.of(grupo));
        // Grupo sin recordatorios: debe quedar en 0, no romper.
        when(reporteRepository.recordatoriosPorGrupo(any(), any(), any(), any(), any()))
                .thenReturn(List.of());

        ReporteResponseDto reporte = reporteService.generar(new ReporteFiltroDto());

        assertEquals(10L, reporte.getTotalInstancias());
        assertEquals(3L, reporte.getTotalIncidencias());
        assertEquals(6L, reporte.getTotalComunes());
        assertEquals(7L, reporte.getTotalRecordatorios());

        assertEquals(1, reporte.getPorCarrera().size());
        assertEquals("Sistemas", reporte.getPorCarrera().get(0).getNombre());
        assertEquals(4L, reporte.getPorCarrera().get(0).getTotalRecordatorios());

        assertEquals(1, reporte.getPorGrupo().size());
        assertEquals(0L, reporte.getPorGrupo().get(0).getTotalRecordatorios());
    }

    @Test
    void generar_incidenciasNull_seNormalizaACero() {
        MetricaInstancia totales = totales(0L, null, null);
        when(reporteRepository.totalesInstancias(any(), any(), any(), any(), any())).thenReturn(totales);
        when(reporteRepository.totalRecordatorios(any(), any(), any(), any(), any())).thenReturn(0L);
        when(reporteRepository.instanciasPorCarrera(any(), any(), any(), any(), any())).thenReturn(List.of());
        when(reporteRepository.recordatoriosPorCarrera(any(), any(), any(), any(), any())).thenReturn(List.of());
        when(reporteRepository.instanciasPorGrupo(any(), any(), any(), any(), any())).thenReturn(List.of());
        when(reporteRepository.recordatoriosPorGrupo(any(), any(), any(), any(), any())).thenReturn(List.of());

        ReporteResponseDto reporte = reporteService.generar(new ReporteFiltroDto());

        assertEquals(0L, reporte.getTotalIncidencias());
        assertEquals(0L, reporte.getTotalComunes());
    }

    @Test
    void generar_desdePosteriorAHasta_lanzaBusiness() {
        ReporteFiltroDto filtro = new ReporteFiltroDto();
        filtro.setDesde(LocalDate.of(2026, 3, 31));
        filtro.setHasta(LocalDate.of(2026, 1, 1));

        assertThrows(BusinessException.class, () -> reporteService.generar(filtro));
        verify(reporteRepository, never()).totalesInstancias(any(), any(), any(), any(), any());
    }

    @Test
    void generar_carreraInexistente_lanzaNotFound() {
        ReporteFiltroDto filtro = new ReporteFiltroDto();
        filtro.setIdCarrera(99L);
        when(carreraRepository.existsById(99L)).thenReturn(false);

        assertThrows(NotFoundException.class, () -> reporteService.generar(filtro));
        verify(reporteRepository, never()).totalesInstancias(any(), any(), any(), any(), any());
    }

    @Test
    void generar_estudianteInexistente_lanzaNotFound() {
        ReporteFiltroDto filtro = new ReporteFiltroDto();
        filtro.setIdEstudiante(50L);
        when(estudianteRepository.existsById(50L)).thenReturn(false);

        assertThrows(NotFoundException.class, () -> reporteService.generar(filtro));
    }
}
