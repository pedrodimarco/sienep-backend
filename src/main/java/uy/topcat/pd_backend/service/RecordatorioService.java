package uy.topcat.pd_backend.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uy.topcat.pd_backend.dto.CalendarEventDto;
import uy.topcat.pd_backend.annotation.Auditable;
import uy.topcat.pd_backend.annotation.Operacion;
import uy.topcat.pd_backend.dto.InstanciaDesdeRecordatorioDto;
import uy.topcat.pd_backend.dto.InstanciaRequestDto;
import uy.topcat.pd_backend.dto.InstanciaResponseDto;
import uy.topcat.pd_backend.dto.RecordatorioRequestDto;
import uy.topcat.pd_backend.dto.RecordatorioResponseDto;
import uy.topcat.pd_backend.exception.BusinessException;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.mapper.RecordatorioMapper;
import uy.topcat.pd_backend.model.FrecuenciaRecordatorio;
import uy.topcat.pd_backend.model.Recordatorio;
import uy.topcat.pd_backend.repository.InstanciaRepository;
import uy.topcat.pd_backend.repository.RecordatorioRepository;
import uy.topcat.pd_backend.repository.TipoRecordatorioRepository;

@Service
@RequiredArgsConstructor
public class RecordatorioService {

  private final RecordatorioRepository recordatorioRepository;

  private final InstanciaRepository instanciaRepository;

  private final TipoRecordatorioRepository tipoRecordatorioRepository;

  private final RecordatorioMapper recordatorioMapper;

  private final CalendarService calendarService;

  private final InstanciaService instanciaService;


  @Auditable(operacion = Operacion.ALTA, entidad = "Recordatorio")
  public RecordatorioResponseDto crear(RecordatorioRequestDto dto) {
    if (recordatorioRepository.existsByCodRecordatorio(dto.getCodRecordatorio())) {
      throw new BusinessException("Ya existe un recordatorio con ese código");
    }

    if (!instanciaRepository.existsById(dto.getIdInstancia())) {
      throw new NotFoundException("Instancia no encontrada");
    }

    validarTipo(dto);

    Recordatorio recordatorio = recordatorioMapper.toEntity(dto);
    recordatorio.setActivo(true);
    if (recordatorio.getFrecuencia() == null) {
      recordatorio.setFrecuencia(FrecuenciaRecordatorio.NINGUNA);
    }
    if (recordatorio.getFrecuencia() != FrecuenciaRecordatorio.NINGUNA
        && recordatorio.getFechaFin() != null
        && recordatorio.getFechaFin().isBefore(recordatorio.getFechaHora())) {
      throw new BusinessException("La fecha de fin de la recurrencia no puede ser anterior a la fecha del recordatorio.");
    }

    RecordatorioResponseDto response = recordatorioMapper.toResponse(recordatorioRepository.save(recordatorio));

    CalendarEventDto eventDto = CalendarEventDto.builder()
            .titulo(recordatorio.getTitulo())
            .descripcion("Recordatorio: " + recordatorio.getTitulo())
            .fechaHora(recordatorio.getFechaHora())
            .usuarioEmail("sistema@pd_backend")
            .entidadTipo("Recordatorio")
            .entidadId(recordatorio.getId())
            .build();
    calendarService.crearEvento(eventDto);

    return response;
  }

  public List<RecordatorioResponseDto> listarActivos() {
    return recordatorioMapper.toResponseList(recordatorioRepository.findAllByActivoTrue());
  }

  public RecordatorioResponseDto buscarPorId(Long id) {
    Recordatorio recordatorio = recordatorioRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Recordatorio no encontrado"));

    return recordatorioMapper.toResponse(recordatorio);
  }

  @Auditable(operacion = Operacion.MODIFICACION, entidad = "Recordatorio")
  public RecordatorioResponseDto actualizar(Long id, RecordatorioRequestDto dto) {
    Recordatorio recordatorio = recordatorioRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Recordatorio no encontrado"));

    if (!instanciaRepository.existsById(dto.getIdInstancia())) {
      throw new NotFoundException("Instancia no encontrada");
    }

    validarTipo(dto);

    recordatorioMapper.updateEntity(dto, recordatorio);

    RecordatorioResponseDto response = recordatorioMapper.toResponse(recordatorioRepository.save(recordatorio));

    CalendarEventDto eventDto = CalendarEventDto.builder()
            .titulo(recordatorio.getTitulo())
            .descripcion("Recordatorio: " + recordatorio.getTitulo())
            .fechaHora(recordatorio.getFechaHora())
            .usuarioEmail("sistema@pd_backend")
            .entidadTipo("Recordatorio")
            .entidadId(recordatorio.getId())
            .build();
    calendarService.crearEvento(eventDto);

    return response;
  }

  /** Genera una instancia a partir de un recordatorio (título, fecha y estudiante del recordatorio). */
  @Transactional
  @Auditable(operacion = Operacion.ALTA, entidad = "Instancia")
  public InstanciaResponseDto crearInstanciaDesdeRecordatorio(Long idRecordatorio, InstanciaDesdeRecordatorioDto dto) {
    Recordatorio recordatorio = recordatorioRepository.findById(idRecordatorio)
        .orElseThrow(() -> new NotFoundException("Recordatorio no encontrado"));

    Long idEstudiante = recordatorio.getInstancia().getEstudiante().getId();

    InstanciaRequestDto req = new InstanciaRequestDto();
    req.setCodigoInstancia(dto.getCodigoInstancia());
    req.setTitulo(recordatorio.getTitulo());
    req.setDescripcion(dto.getDescripcion());
    req.setActiva(true);
    req.setComentarioConfidencial(dto.getComentarioConfidencial());
    req.setIdEstudiante(idEstudiante);
    req.setFechaHora(recordatorio.getFechaHora());

    return instanciaService.crear(req);
  }

  private void validarTipo(RecordatorioRequestDto dto) {
    if (dto.getIdTipoRecordatorio() != null
        && !tipoRecordatorioRepository.existsById(dto.getIdTipoRecordatorio())) {
      throw new NotFoundException("Tipo de recordatorio no encontrado");
    }
  }

  @Auditable(operacion = Operacion.BAJA, entidad = "Recordatorio")
  public void eliminar(Long id) {
    Recordatorio recordatorio = recordatorioRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Recordatorio no encontrado"));

    recordatorio.setActivo(false);
    recordatorioRepository.save(recordatorio);

    CalendarEventDto eventDto = CalendarEventDto.builder()
            .titulo(recordatorio.getTitulo())
            .descripcion("Recordatorio: " + recordatorio.getTitulo())
            .fechaHora(recordatorio.getFechaHora())
            .entidadTipo("Recordatorio")
            .entidadId(recordatorio.getId())
            .build();
    calendarService.crearEvento(eventDto);
  }
}
