package uy.topcat.pd_backend.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import uy.topcat.pd_backend.annotation.Auditable;
import uy.topcat.pd_backend.annotation.Operacion;
import uy.topcat.pd_backend.service.AuditoriaService;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Aspect
@Component
// Dentro de TransactionConfig: la auditoría exitosa participa en la transacción de negocio.
@Order(Ordered.LOWEST_PRECEDENCE)
public class AuditAspect {

    private static final Logger LOG = LoggerFactory.getLogger(AuditAspect.class);
    private static final Set<String> CAMPOS_SENSIBLES = Set.of("password", "contrase", "clave", "secret", "token");
    private static final String VALOR_ENMASCARADO = "***";

    private final AuditoriaService auditoriaService;
    private final ObjectMapper objectMapper;

    public AuditAspect(AuditoriaService auditoriaService) {
        this.auditoriaService = auditoriaService;
        this.objectMapper = new ObjectMapper()
                .findAndRegisterModules()
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @Around("@annotation(auditable)")
    public Object audit(ProceedingJoinPoint joinPoint, Auditable auditable) throws Throwable {
        String usuarioEmail = obtenerEmailUsuario();
        String direccionIp = obtenerIpCliente();
        String entidad = auditable.entidad().isEmpty() ? inferirEntidad(joinPoint) : auditable.entidad();
        Long idEntidad = extraerIdDeArgs(joinPoint.getArgs());

        if (auditable.operacion() == Operacion.ALTA) {
            idEntidad = null;
        }

        String detalle = auditable.incluirDetalle()
                ? construirDetalle(joinPoint.getArgs(), auditable.operacion())
                : "{}";

        try {
            Object resultado = joinPoint.proceed();

            if (auditable.operacion() == Operacion.ALTA && resultado != null) {
                idEntidad = extraerIdDeResultado(resultado);
            }

            auditoriaService.registrar(usuarioEmail, auditable.operacion().name(), entidad,
                    idEntidad, detalle, direccionIp, true);
            return resultado;

        } catch (Exception e) {
            // Los errores de persistencia también pueden incluir valores sensibles.
            String detalleError = auditable.incluirDetalle()
                    ? "{\"error\": \"" + sanitizar(e.getMessage()) + "\"}"
                    : "{\"error\":\"La operación no pudo completarse\"}";
            try {
                auditoriaService.registrarFallo(usuarioEmail, auditable.operacion().name(), entidad,
                        null, detalleError, direccionIp);
            } catch (Exception errorAuditoria) {
                // Conservar el error original y no exponer mensajes que puedan contener credenciales.
                if (errorAuditoria != e) {
                    e.addSuppressed(errorAuditoria);
                }
                LOG.error("No se pudo persistir la auditoría fallida de {} en {}",
                        auditable.operacion().name(), entidad);
            }
            throw e;
        }
    }

    private String obtenerEmailUsuario() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return "ANÓNIMO";
        }
        return auth.getName();
    }

    private String obtenerIpCliente() {
        try {
            HttpServletRequest request = ((ServletRequestAttributes)
                    RequestContextHolder.currentRequestAttributes()).getRequest();
            String ip = request.getHeader("X-Forwarded-For");
            if (ip == null || ip.isBlank()) {
                ip = request.getRemoteAddr();
            }
            return ip;
        } catch (Exception e) {
            return "DESCONOCIDA";
        }
    }

    private String inferirEntidad(ProceedingJoinPoint joinPoint) {
        String nombreClase = joinPoint.getTarget().getClass().getSimpleName();
        if (nombreClase.endsWith("Service")) {
            return nombreClase.replace("Service", "");
        }
        return nombreClase;
    }

    private Long extraerIdDeArgs(Object[] args) {
        for (Object arg : args) {
            if (arg instanceof Long) {
                return (Long) arg;
            }
        }
        return null;
    }

    private Long extraerIdDeResultado(Object resultado) {
        try {
            Method getId = resultado.getClass().getMethod("getId");
            Object id = getId.invoke(resultado);
            if (id instanceof Long) {
                return (Long) id;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private String construirDetalle(Object[] args, Operacion operacion) {
        try {
            if (operacion == Operacion.BAJA) {
                Long id = extraerIdDeArgs(args);
                return id != null ? objectMapper.writeValueAsString(Map.of("id", id)) : "{}";
            }

            for (Object arg : args) {
                if (arg != null && !(arg instanceof Long)) {
                    JsonNode detalle = objectMapper.valueToTree(arg);
                    enmascararCamposSensibles(detalle);
                    return objectMapper.writeValueAsString(detalle);
                }
            }
            return "{}";
        } catch (Exception e) {
            return "{}";
        }
    }

    private void enmascararCamposSensibles(JsonNode nodo) {
        if (nodo instanceof ObjectNode objeto) {
            List<String> nombres = new ArrayList<>();
            objeto.fieldNames().forEachRemaining(nombres::add);
            for (String nombre : nombres) {
                if (esCampoSensible(nombre) && !objeto.get(nombre).isNull()) {
                    objeto.put(nombre, VALOR_ENMASCARADO);
                } else {
                    enmascararCamposSensibles(objeto.get(nombre));
                }
            }
        } else if (nodo instanceof ArrayNode arreglo) {
            arreglo.forEach(this::enmascararCamposSensibles);
        }
    }

    private boolean esCampoSensible(String nombreCampo) {
        String nombre = nombreCampo.toLowerCase();
        return CAMPOS_SENSIBLES.stream().anyMatch(nombre::contains);
    }

    private String sanitizar(String mensaje) {
        if (mensaje == null) return "";
        return mensaje
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
