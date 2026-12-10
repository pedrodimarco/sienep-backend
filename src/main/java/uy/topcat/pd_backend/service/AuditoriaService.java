package uy.topcat.pd_backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import uy.topcat.pd_backend.dto.AuditoriaFiltroDto;
import uy.topcat.pd_backend.dto.AuditoriaResponseDto;
import uy.topcat.pd_backend.exception.BusinessException;
import uy.topcat.pd_backend.mapper.AuditoriaMapper;
import uy.topcat.pd_backend.model.Auditoria;
import uy.topcat.pd_backend.repository.AuditoriaRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final AuditoriaRepository auditoriaRepository;
    private final AuditoriaMapper auditoriaMapper;

    public void registrar(String usuarioEmail, String operacion, String entidad, Long idEntidad,
                          String detalle, String direccionIp, boolean exitoso) {
        Auditoria auditoria = Auditoria.builder()
                .usuarioEmail(usuarioEmail)
                .operacion(operacion)
                .entidad(entidad)
                .idEntidad(idEntidad)
                .detalle(detalle)
                .direccionIp(direccionIp)
                .fechaHora(LocalDateTime.now())
                .exitoso(exitoso)
                .build();
        auditoriaRepository.save(auditoria);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarFallo(String usuarioEmail, String operacion, String entidad, Long idEntidad,
                               String detalle, String direccionIp) {
        registrar(usuarioEmail, operacion, entidad, idEntidad, detalle, direccionIp, false);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarLoginExitoso(Long idUsuario, String emailAutenticado) {
        registrar(emailAutenticado, "LOGIN", "Usuario", idUsuario, "{}", ipLogin(), true);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarLoginFallido(String emailIntentado) {
        String detalle = JSON.createObjectNode()
                .put("emailIntentado", emailIntentado)
                .put("motivo", "CREDENCIALES_INVALIDAS")
                .toString();
        registrar("ANÓNIMO", "LOGIN", "Usuario", null, detalle, ipLogin(), false);
    }

    private String ipLogin() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            // Utiliza la dirección resuelta por el servidor, sin confiar en un X-Forwarded-For arbitrario.
            String ip = attributes.getRequest().getRemoteAddr();
            if (ip != null && !ip.isBlank() && ip.length() <= 50) {
                return ip;
            }
        }
        return "DESCONOCIDA";
    }

    @Transactional(readOnly = true)
    public List<AuditoriaResponseDto> listar(AuditoriaFiltroDto filtro) {
        AuditoriaFiltroDto criterios = filtro == null ? new AuditoriaFiltroDto() : filtro;
        validarFiltro(criterios);

        LocalDateTime desde = criterios.getFechaInicio() == null
                ? null
                : criterios.getFechaInicio().atStartOfDay();
        LocalDateTime hasta = criterios.getFechaFin() == null
                ? null
                : criterios.getFechaFin().atTime(LocalTime.MAX);

        return auditoriaMapper.toResponseList(auditoriaRepository.listarPorPeriodo(desde, hasta));
    }

    private void validarFiltro(AuditoriaFiltroDto filtro) {
        LocalDate hoy = LocalDate.now();

        if (filtro.getFechaInicio() != null && filtro.getFechaInicio().isAfter(hoy)) {
            throw new BusinessException("La fecha de inicio no puede ser posterior a la fecha actual.");
        }

        if (filtro.getFechaFin() != null && filtro.getFechaFin().isBefore(hoy)) {
            throw new BusinessException("La fecha de fin no puede ser anterior a la fecha actual.");
        }
    }
}
