package uy.topcat.pd_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Una fila de desglose del reporte (una carrera o un grupo) con sus métricas.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReporteAgrupadoDto {

    private Long id;
    private String nombre;
    private long totalInstancias;
    private long totalIncidencias;
    private long totalComunes;
    private long totalRecordatorios;
}
