package uy.topcat.pd_backend.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import uy.topcat.pd_backend.dto.CalendarEventDto;

import java.util.Optional;

@Slf4j
@Service
@ConditionalOnProperty(value = "google.calendar.enabled", havingValue = "false", matchIfMissing = true)
public class CalendarServiceStub implements CalendarService {

    @Override
    public Optional<String> crearEvento(CalendarEventDto event) {
        log.info("[CalendarStub] crearEvento: {} - {} ({} #{})",
                event.getTitulo(), event.getFechaHora(), event.getEntidadTipo(), event.getEntidadId());
        return Optional.empty();
    }

    @Override
    public void actualizarEvento(String eventId, CalendarEventDto event) {
        log.info("[CalendarStub] actualizarEvento id={}: {} - {}", eventId, event.getTitulo(), event.getFechaHora());
    }

    @Override
    public void eliminarEvento(String eventId) {
        log.info("[CalendarStub] eliminarEvento id={}", eventId);
    }
}
