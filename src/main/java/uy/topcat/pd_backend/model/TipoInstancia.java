package uy.topcat.pd_backend.model;

/**
 * Discrimina el tipo de instancia que se crea en el alta. Si el request no envía tipo,
 * se mantiene el comportamiento previo (instancia base).
 */
public enum TipoInstancia {
    COMUN,
    INCIDENCIA
}
