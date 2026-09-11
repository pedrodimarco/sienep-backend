package uy.topcat.pd_backend.service;

import uy.topcat.pd_backend.dto.CalendarEventDto;

import java.util.Optional;

public interface CalendarService {

    Optional<String> crearEvento(CalendarEventDto event);

    void actualizarEvento(String eventId, CalendarEventDto event);

    void eliminarEvento(String eventId);
}
