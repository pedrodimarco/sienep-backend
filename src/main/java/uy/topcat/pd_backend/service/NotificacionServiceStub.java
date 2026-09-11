package uy.topcat.pd_backend.service;

import java.time.LocalDateTime;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@ConditionalOnProperty(value = "app.notificaciones.enabled", havingValue = "false", matchIfMissing = true)
public class NotificacionServiceStub implements NotificacionService {

    @Override
    public void notificarCreacionInstancia(String emailDestino, Long idInstancia, String titulo) {
        log.info("[NotificacionStub] Enviar notificación a {}: instancia #{} - '{}' creada.",
                emailDestino, idInstancia, titulo);
    }

    @Override
    public void notificarRecordatorioProximo(String emailDestino, Long idRecordatorio, String titulo,
                                             LocalDateTime fechaHora) {
        log.info("[NotificacionStub] Recordatorio próximo para {}: #{} - '{}' el {}.",
                emailDestino, idRecordatorio, titulo, fechaHora);
    }
}
