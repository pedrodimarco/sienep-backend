package uy.topcat.pd_backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import uy.topcat.pd_backend.dto.ReporteResponseDto;
import uy.topcat.pd_backend.service.ReportePdfExporter;
import uy.topcat.pd_backend.service.ReporteService;

@ExtendWith(MockitoExtension.class)
class ReporteControllerTest {

    MockMvc mockMvc;

    @Mock
    ReporteService reporteService;

    @Mock
    ReportePdfExporter pdfExporter;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ReporteController(reporteService, pdfExporter)).build();
    }

    @Test
    void generar_json_200() throws Exception {
        ReporteResponseDto reporte = ReporteResponseDto.builder()
                .totalInstancias(10L)
                .totalIncidencias(3L)
                .totalComunes(6L)
                .totalRecordatorios(7L)
                .build();
        when(reporteService.generar(any())).thenReturn(reporte);

        mockMvc.perform(get("/api/reporte/v1").param("idCarrera", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalInstancias").value(10))
                .andExpect(jsonPath("$.totalIncidencias").value(3))
                .andExpect(jsonPath("$.totalComunes").value(6))
                .andExpect(jsonPath("$.totalRecordatorios").value(7));
    }

    @Test
    void generarPdf_200_devuelveArchivo() throws Exception {
        when(reporteService.generar(any())).thenReturn(ReporteResponseDto.builder().build());
        when(pdfExporter.exportar(any())).thenReturn(new byte[]{'%', 'P', 'D', 'F'});

        mockMvc.perform(get("/api/reporte/v1/pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"reporte.pdf\""));
    }
}
