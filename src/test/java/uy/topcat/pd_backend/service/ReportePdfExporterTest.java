package uy.topcat.pd_backend.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import uy.topcat.pd_backend.dto.ReporteAgrupadoDto;
import uy.topcat.pd_backend.dto.ReporteFiltroDto;
import uy.topcat.pd_backend.dto.ReporteResponseDto;

class ReportePdfExporterTest {

    private final ReportePdfExporter exporter = new ReportePdfExporter();

    private ReporteResponseDto reporte(List<ReporteAgrupadoDto> porCarrera, List<ReporteAgrupadoDto> porGrupo) {
        return ReporteResponseDto.builder()
                .filtro(ReporteFiltroDto.builder()
                        .desde(LocalDate.of(2026, 1, 1))
                        .hasta(LocalDate.of(2026, 3, 31))
                        .idCarrera(2L)
                        .build())
                .generadoEn(LocalDateTime.of(2026, 6, 17, 10, 30))
                .totalInstancias(10L)
                .totalIncidencias(3L)
                .totalComunes(6L)
                .totalRecordatorios(7L)
                .porCarrera(porCarrera)
                .porGrupo(porGrupo)
                .build();
    }

    @Test
    void exportar_conDatos_devuelvePdfValido() {
        ReporteAgrupadoDto fila = ReporteAgrupadoDto.builder()
                .id(1L).nombre("Sistemas")
                .totalInstancias(8L).totalIncidencias(2L).totalComunes(5L).totalRecordatorios(4L)
                .build();

        byte[] pdf = exporter.exportar(reporte(List.of(fila), List.of(fila)));

        assertTrue(pdf.length > 0, "el PDF no debe estar vacío");
        byte[] cabecera = Arrays.copyOf(pdf, 4);
        assertArrayEquals("%PDF".getBytes(StandardCharsets.US_ASCII), cabecera,
                "debe comenzar con la firma %PDF");
    }

    @Test
    void exportar_sinDatos_noFalla() {
        byte[] pdf = exporter.exportar(reporte(List.of(), List.of()));

        assertTrue(pdf.length > 0);
        byte[] cabecera = Arrays.copyOf(pdf, 4);
        assertArrayEquals("%PDF".getBytes(StandardCharsets.US_ASCII), cabecera);
    }
}
