package uy.topcat.pd_backend.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uy.topcat.pd_backend.model.Estudiante;
import uy.topcat.pd_backend.model.Instancia;
import uy.topcat.pd_backend.model.Recordatorio;
import uy.topcat.pd_backend.repository.RecordatorioRepository;

@ExtendWith(MockitoExtension.class)
class NotificacionSchedulerTest {

    @Mock
    private RecordatorioRepository recordatorioRepository;

    @Mock
    private NotificacionService notificacionService;

    @InjectMocks
    private NotificacionScheduler scheduler;

    @Test
    void notificarRecordatoriosProximos_notificaCadaRecordatorioProximo() {
        Estudiante estudiante = new Estudiante();
        estudiante.setEmail("alumno@example.com");

        Instancia instancia = new Instancia();
        instancia.setEstudiante(estudiante);

        Recordatorio recordatorio = new Recordatorio();
        recordatorio.setId(7L);
        recordatorio.setTitulo("Entrevista de seguimiento");
        recordatorio.setFechaHora(LocalDateTime.of(2026, 6, 23, 10, 0));
        recordatorio.setInstancia(instancia);

        when(recordatorioRepository.findByActivoTrueAndFechaHoraBetween(any(), any()))
                .thenReturn(List.of(recordatorio));

        scheduler.notificarRecordatoriosProximos();

        verify(notificacionService).notificarRecordatorioProximo(
                "alumno@example.com", 7L, "Entrevista de seguimiento", recordatorio.getFechaHora());
    }
}
