package uy.topcat.pd_backend.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PostAuthorize;
import org.springframework.security.access.prepost.PostFilter;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uy.topcat.pd_backend.annotation.Auditable;
import uy.topcat.pd_backend.annotation.Operacion;
import uy.topcat.pd_backend.dto.EstudianteDto;
import uy.topcat.pd_backend.dto.EstudianteResponseDto;
import uy.topcat.pd_backend.dto.EstudianteUpdateDto;
import uy.topcat.pd_backend.exception.BusinessException;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.mapper.EstudianteMapper;
import uy.topcat.pd_backend.model.Estudiante;
import uy.topcat.pd_backend.repository.EstudianteRepository;
import uy.topcat.pd_backend.repository.UsuarioRepository;
import uy.topcat.pd_backend.repository.RolRepository;
import uy.topcat.pd_backend.security.ControlAccesoSensible;
import uy.topcat.pd_backend.validation.CedulaUruguaya;

@Service
@RequiredArgsConstructor
public class EstudianteService {

    private final EstudianteRepository estudianteRepository;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final EstudianteMapper estudianteMapper;
    private final ControlAccesoSensible controlAccesoSensible;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    @Auditable(operacion = Operacion.ALTA, entidad = "Estudiante")
    public EstudianteResponseDto crear(EstudianteDto estudianteDto) {
        String cedulaNormalizada = CedulaUruguaya.normalizar(estudianteDto.getCedula());
        if (estudianteRepository.existsByCedula(cedulaNormalizada)) {
            throw new BusinessException("Ya existe un estudiante con esa cédula");
        }

        if (estudianteRepository.existsByEmail(estudianteDto.getEmail())) {
            throw new BusinessException("Ya existe un estudiante con ese email");
        }

        Estudiante estudiante = estudianteMapper.toEntity(estudianteDto);
        estudiante.setCedula(cedulaNormalizada);
        String encode = passwordEncoder.encode(estudianteDto.getPassword());
        estudiante.setPassword(encode);
        estudiante.setActivo(true);
        estudiante.setRol(rolRepository.findByNombre("ESTUDIANTE")
                .filter(rol -> Boolean.TRUE.equals(rol.getActivo()))
                .orElseThrow(() -> new BusinessException("El rol ESTUDIANTE no está disponible.")));

        Estudiante save = estudianteRepository.save(estudiante);
        return controlAccesoSensible.aplicar(estudianteMapper.toResponse(save));
    }

    @PostFilter("@controlAccesoSensible.puedeVerEstudiante(filterObject)")
    public List<EstudianteResponseDto> listarActivos() {
        return aplicarAcceso(estudianteMapper.toResponseList(estudianteRepository.findAllByActivoTrue()));
    }

    @PostFilter("@controlAccesoSensible.puedeVerEstudiante(filterObject)")
    public List<EstudianteResponseDto> buscar(String q) {
        return aplicarAcceso(estudianteMapper.toResponseList(
                estudianteRepository.buscar(CedulaUruguaya.normalizarParaBusqueda(q))));
    }

    @PreAuthorize("@controlAccesoSensible.puedeAccederAEstudiante(#id)")
    public EstudianteResponseDto buscarPorId(Long id) {
        Estudiante estudiante = estudianteRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Estudiante no encontrado"));

        return controlAccesoSensible.aplicar(estudianteMapper.toResponse(estudiante));
    }

    @PostAuthorize("@controlAccesoSensible.puedeVerEstudiante(returnObject)")
    public EstudianteResponseDto buscarPorCedula(String cedula) {
        String cedulaNormalizada = CedulaUruguaya.normalizarParaBusqueda(cedula);
        Estudiante estudiante = estudianteRepository.findByCedula(cedulaNormalizada)
                .orElseThrow(() -> new NotFoundException("Estudiante no encontrado"));

        return controlAccesoSensible.aplicar(estudianteMapper.toResponse(estudiante));
    }

    @Transactional
    @Auditable(operacion = Operacion.MODIFICACION, entidad = "Estudiante")
    public EstudianteResponseDto actualizar(Long id, EstudianteUpdateDto estudianteUpdateDto) {
        usuarioRepository.bloquearPorId(id);
        Estudiante estudiante = estudianteRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Estudiante no encontrado"));

        if (!estudiante.getEmail().equals(estudianteUpdateDto.getEmail())
                && estudianteRepository.existsByEmail(estudianteUpdateDto.getEmail())) {
            throw new BusinessException("Ya existe un estudiante con ese email");
        }

        estudianteMapper.updateEntity(estudianteUpdateDto, estudiante);
        estudiante.cambiarPasswordHash(passwordEncoder.encode(estudianteUpdateDto.getPassword()));

        return controlAccesoSensible.aplicar(estudianteMapper.toResponse(estudianteRepository.save(estudiante)));
    }

    @Transactional
    @Auditable(operacion = Operacion.BAJA, entidad = "Estudiante")
    public void eliminarLogico(Long id) {
        usuarioRepository.bloquearPorId(id);
        Estudiante estudiante = estudianteRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Estudiante no encontrado"));

        estudiante.setActivo(false);

        estudianteRepository.save(estudiante);
    }

    private List<EstudianteResponseDto> aplicarAcceso(List<EstudianteResponseDto> estudiantes) {
        estudiantes.forEach(controlAccesoSensible::aplicar);
        return estudiantes;
    }
}
