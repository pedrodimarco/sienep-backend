package uy.topcat.pd_backend.dto;

import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Reporte RF30 generado: totales consolidados del filtro aplicado más el desglose
 * por carrera y por grupo. Se cumple {@code totalInstancias >= totalIncidencias + totalComunes}
 * (la diferencia son instancias base sin subtipo).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReporteResponseDto {

    private ReporteFiltroDto filtro;
    private LocalDateTime generadoEn;

    private long totalInstancias;
    private long totalIncidencias;
    private long totalComunes;
    private long totalRecordatorios;

    private List<ReporteAgrupadoDto> porCarrera;
    private List<ReporteAgrupadoDto> porGrupo;
}
