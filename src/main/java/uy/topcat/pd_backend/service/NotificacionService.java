package uy.topcat.pd_backend.service;

import java.time.LocalDateTime;

public interface NotificacionService {

    void notificarCreacionInstancia(String emailDestino, Long idInstancia, String titulo);

    void notificarRecordatorioProximo(String emailDestino, Long idRecordatorio, String titulo,
                                      LocalDateTime fechaHora);
}
