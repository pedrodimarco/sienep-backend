package uy.topcat.pd_backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Habilita las tareas programadas (scheduler de notificaciones de recordatorios). */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
