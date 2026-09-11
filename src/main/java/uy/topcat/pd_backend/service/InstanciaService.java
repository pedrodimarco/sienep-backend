package uy.topcat.pd_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PostAuthorize;
import org.springframework.security.access.prepost.PostFilter;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import uy.topcat.pd_backend.annotation.Auditable;
import uy.topcat.pd_backend.annotation.Operacion;
import uy.topcat.pd_backend.dto.CalendarEventDto;
import uy.topcat.pd_backend.dto.InstanciaFichaDto;
import uy.topcat.pd_backend.dto.InstanciaRequestDto;
import uy.topcat.pd_backend.dto.InstanciaResponseDto;
import uy.topcat.pd_backend.exception.BusinessException;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.mapper.InstanciaMapper;
import uy.topcat.pd_backend.model.Categoria;
import uy.topcat.pd_backend.model.Estudiante;
import uy.topcat.pd_backend.model.Incidencia;
import uy.topcat.pd_backend.model.Instancia;
import uy.topcat.pd_backend.model.InstanciaComun;
import uy.topcat.pd_backend.model.Involucrado;
import uy.topcat.pd_backend.repository.CategoriaRepository;
import uy.topcat.pd_backend.repository.EstudianteRepository;
import uy.topcat.pd_backend.repository.InstanciaRepository;
import uy.topcat.pd_backend.repository.InvolucradoRepository;
import uy.topcat.pd_backend.security.ControlAccesoSensible;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InstanciaService {

    private final InstanciaRepository instanciaRepository;
    private final EstudianteRepository estudianteRepository;
    private final CategoriaRepository categoriaRepository;
    private final InvolucradoRepository involucradoRepository;
    private final InstanciaMapper instanciaMapper;
    private final NotificacionService notificacionService;
    private final CalendarService calendarService;
    private final ControlAccesoSensible controlAccesoSensible;

    @Auditable(operacion = Operacion.ALTA, entidad = "Instancia")
    public InstanciaResponseDto crear(InstanciaRequestDto dto){
        Estudiante estudiante = obtenerEstudiante(dto.getIdEstudiante());

        Instancia instancia = construirInstancia(dto);
        instancia.setEstudiante(estudiante);
        Instancia guardada = instanciaRepository.save(instancia);

        // Involucrados solo aplican a incidencias y se registran en el alta.
        if (guardada instanceof Incidencia incidencia && dto.getInvolucrados() != null) {
            for (String nombre : dto.getInvolucrados()) {
                Involucrado involucrado = new Involucrado();
                involucrado.setNombre(nombre);
                involucrado.setIncidencia(incidencia);
                involucradoRepository.save(involucrado);
            }
        }

        calendarService.crearEvento(eventoDe(guardada, estudiante.getEmail()));
        notificacionService.notificarCreacionInstancia(
                estudiante.getEmail(), guardada.getId(), guardada.getTitulo());

        return controlAccesoSensible.aplicar(instanciaMapper.toResponse(guardada));
    }

    @Auditable(operacion = Operacion.ALTA, entidad = "Instancia")
    public InstanciaResponseDto crearDesdeEstudiante(Long idEstudiante, InstanciaFichaDto dto){
        Estudiante estudiante = obtenerEstudiante(idEstudiante);
        return persistirNueva(instanciaMapper.toEntity(dto), estudiante);
    }

    @PostFilter("@controlAccesoSensible.puedeVerInstancia(filterObject)")
    public List<InstanciaResponseDto> listarActivas(){
        return aplicarAcceso(instanciaMapper.toResponseList(instanciaRepository.findAllByActivaTrue()));
    }

    /** Historial de incidencias activas. Solo equipo educativo. */
    @PreAuthorize("hasAnyRole('ADMIN','FUNCIONARIO')")
    public List<InstanciaResponseDto> listarIncidencias(){
        return instanciaRepository.findIncidenciasActivas().stream()
                .map(instanciaMapper::toResponse)
                .map(controlAccesoSensible::aplicar)
                .toList();
    }

    @PreAuthorize("@controlAccesoSensible.puedeAccederAEstudiante(#idEstudiante)")
    public List<InstanciaResponseDto> listarPorEstudiante(Long idEstudiante){
        return aplicarAcceso(instanciaMapper.toResponseList(instanciaRepository.findAllByEstudianteId(idEstudiante)));
    }

    @PostAuthorize("@controlAccesoSensible.puedeVerInstancia(returnObject)")
    public InstanciaResponseDto buscarPorId(Long id){
        Instancia instancia = instanciaRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Instancia no encontrada."));

        return controlAccesoSensible.aplicar(instanciaMapper.toResponse(instancia));
    }

    @Auditable(operacion = Operacion.MODIFICACION, entidad = "Instancia")
    public InstanciaResponseDto actualizar(Long id, InstanciaRequestDto dto){
        Instancia instancia = instanciaRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Instancia no encontrada."));

        Estudiante estudiante = obtenerEstudiante(dto.getIdEstudiante());

        instanciaMapper.updateEntity(dto, instancia);
        instancia.setEstudiante(estudiante);

        Instancia guardada = instanciaRepository.save(instancia);
        calendarService.crearEvento(eventoDe(guardada, estudiante.getEmail()));

        return controlAccesoSensible.aplicar(instanciaMapper.toResponse(guardada));
    }

    /** Clona una instancia: solo la instancia (nuevo código, activa, fecha actual). */
    @PreAuthorize("hasAnyRole('ADMIN','FUNCIONARIO')")
    @Auditable(operacion = Operacion.ALTA, entidad = "Instancia")
    public InstanciaResponseDto clonar(Long id){
        Instancia original = instanciaRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Instancia no encontrada."));

        Instancia copia = copiarInstancia(original, instanciaRepository.maxCodigo() + 1);
        copia.setEstudiante(original.getEstudiante());

        Instancia guardada = instanciaRepository.save(copia);
        calendarService.crearEvento(eventoDe(guardada, original.getEstudiante().getEmail()));

        return controlAccesoSensible.aplicar(instanciaMapper.toResponse(guardada));
    }

    @Auditable(operacion = Operacion.BAJA, entidad = "Instancia")
    public void eliminar(Long id){
        Instancia instancia = instanciaRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Instancia no encontrada."));

        instancia.setActiva(false);
        instanciaRepository.save(instancia);

        calendarService.crearEvento(eventoDe(instancia, null));
    }

    private Estudiante obtenerEstudiante(Long idEstudiante){
        return estudianteRepository.findById(idEstudiante)
                .orElseThrow(() -> new NotFoundException("Estudiante no encontrado."));
    }

    /** Construye el subtipo correcto según el tipo del request. Sin tipo -> instancia base. */
    private Instancia construirInstancia(InstanciaRequestDto dto){
        if (dto.getTipo() == null) {
            return instanciaMapper.toEntity(dto);
        }
        return switch (dto.getTipo()) {
            case INCIDENCIA -> {
                if (dto.getLugar() == null || dto.getLugar().isBlank()) {
                    throw new BusinessException("El lugar es obligatorio para una incidencia.");
                }
                yield Incidencia.builder()
                        .codigoInstancia(dto.getCodigoInstancia())
                        .titulo(dto.getTitulo())
                        .descripcion(dto.getDescripcion())
                        .activa(dto.getActiva())
                        .fechaHora(dto.getFechaHora())
                        .comentarioConfidencial(dto.getComentarioConfidencial())
                        .lugar(dto.getLugar())
                        .build();
            }
            case COMUN -> {
                if (dto.getIdCategoria() == null) {
                    throw new BusinessException("La categoría es obligatoria para una instancia común.");
                }
                Categoria categoria = categoriaRepository.findById(dto.getIdCategoria())
                        .orElseThrow(() -> new NotFoundException("Categoría no encontrada."));
                yield InstanciaComun.builder()
                        .codigoInstancia(dto.getCodigoInstancia())
                        .titulo(dto.getTitulo())
                        .descripcion(dto.getDescripcion())
                        .activa(dto.getActiva())
                        .fechaHora(dto.getFechaHora())
                        .comentarioConfidencial(dto.getComentarioConfidencial())
                        .categoria(categoria)
                        .build();
            }
        };
    }

    /** Copia los datos propios de la instancia, preservando el subtipo, sin involucrados ni recordatorios. */
    private Instancia copiarInstancia(Instancia original, Long nuevoCodigo){
        String titulo = original.getTitulo() + " (copia)";
        if (original instanceof Incidencia incidencia) {
            return Incidencia.builder()
                    .codigoInstancia(nuevoCodigo).titulo(titulo)
                    .descripcion(original.getDescripcion()).activa(true).fechaHora(LocalDateTime.now())
                    .comentarioConfidencial(original.getComentarioConfidencial())
                    .lugar(incidencia.getLugar()).build();
        }
        if (original instanceof InstanciaComun comun) {
            return InstanciaComun.builder()
                    .codigoInstancia(nuevoCodigo).titulo(titulo)
                    .descripcion(original.getDescripcion()).activa(true).fechaHora(LocalDateTime.now())
                    .comentarioConfidencial(original.getComentarioConfidencial())
                    .categoria(comun.getCategoria()).build();
        }
        Instancia copia = new Instancia();
        copia.setCodigoInstancia(nuevoCodigo);
        copia.setTitulo(titulo);
        copia.setDescripcion(original.getDescripcion());
        copia.setActiva(true);
        copia.setFechaHora(LocalDateTime.now());
        copia.setComentarioConfidencial(original.getComentarioConfidencial());
        return copia;
    }

    private InstanciaResponseDto persistirNueva(Instancia instancia, Estudiante estudiante){
        instancia.setEstudiante(estudiante);
        Instancia guardada = instanciaRepository.save(instancia);

        calendarService.crearEvento(eventoDe(guardada, estudiante.getEmail()));

        notificacionService.notificarCreacionInstancia(
                estudiante.getEmail(), guardada.getId(), guardada.getTitulo());

        return controlAccesoSensible.aplicar(instanciaMapper.toResponse(guardada));
    }

    private CalendarEventDto eventoDe(Instancia instancia, String emailEstudiante){
        return CalendarEventDto.builder()
                .titulo(instancia.getTitulo())
                .descripcion(instancia.getDescripcion())
                .fechaHora(instancia.getFechaHora())
                .usuarioEmail(emailEstudiante)
                .entidadTipo("Instancia")
                .entidadId(instancia.getId())
                .build();
    }

    private List<InstanciaResponseDto> aplicarAcceso(List<InstanciaResponseDto> instancias){
        instancias.forEach(controlAccesoSensible::aplicar);
        return instancias;
    }
}
