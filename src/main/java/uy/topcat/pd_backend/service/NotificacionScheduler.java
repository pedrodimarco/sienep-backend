package uy.topcat.pd_backend.service;

import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import uy.topcat.pd_backend.model.Recordatorio;
import uy.topcat.pd_backend.repository.RecordatorioRepository;

/**
 * Tarea programada que detecta recordatorios próximos (activos dentro de la ventana definida)
 * y dispara una notificación por cada uno. La notificación se delega en {@link NotificacionService}
 * (hoy una simulación por log; ver NotificacionServiceStub).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificacionScheduler {

    private final RecordatorioRepository recordatorioRepository;
    private final NotificacionService notificacionService;

    /** Corre periódicamente (por defecto cada hora) y notifica recordatorios de las próximas 24h. */
    @Scheduled(fixedRateString = "${app.scheduler.recordatorios-ms:3600000}")
    @Transactional(readOnly = true)
    public void notificarRecordatoriosProximos() {
        LocalDateTime ahora = LocalDateTime.now();
        LocalDateTime limite = ahora.plusHours(24);

        List<Recordatorio> proximos =
                recordatorioRepository.findByActivoTrueAndFechaHoraBetween(ahora, limite);

        for (Recordatorio recordatorio : proximos) {
            String email = recordatorio.getInstancia().getEstudiante().getEmail();
            notificacionService.notificarRecordatorioProximo(
                    email, recordatorio.getId(), recordatorio.getTitulo(), recordatorio.getFechaHora());
        }

        log.info("[Scheduler] {} recordatorios próximos notificados.", proximos.size());
    }
}
