package uy.topcat.pd_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import uy.topcat.pd_backend.repository.RolRepository;
import uy.topcat.pd_backend.model.Rol;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import uy.topcat.pd_backend.dto.EstudianteDto;
import uy.topcat.pd_backend.dto.EstudianteResponseDto;
import uy.topcat.pd_backend.dto.EstudianteUpdateDto;
import uy.topcat.pd_backend.exception.BusinessException;
import uy.topcat.pd_backend.exception.NotFoundException;
import uy.topcat.pd_backend.mapper.EstudianteMapper;
import uy.topcat.pd_backend.model.Estudiante;
import uy.topcat.pd_backend.repository.EstudianteRepository;
import uy.topcat.pd_backend.repository.UsuarioRepository;
import uy.topcat.pd_backend.security.ControlAccesoSensible;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EstudianteServiceTest {

    @Mock
    private EstudianteRepository estudianteRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private RolRepository rolRepository;

    @Mock
    private EstudianteMapper estudianteMapper;

    @Mock
    private ControlAccesoSensible controlAccesoSensible;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private EstudianteService estudianteService;

    private EstudianteDto nuevoDto() {
        EstudianteDto dto = new EstudianteDto();
        dto.setCedula("12345672");
        dto.setEmail("ana@example.com");
        dto.setNombre("Ana");
        return dto;
    }

    /** Hace que controlAccesoSensible.aplicar(...) devuelva el mismo dto recibido. */
    private void aplicarDevuelveElMismo() {
        when(controlAccesoSensible.aplicar(any(EstudianteResponseDto.class)))
                .thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void crear_cedulaDuplicada_lanzaBusinessException() {
        when(estudianteRepository.existsByCedula("12345672")).thenReturn(true);

        assertThrows(BusinessException.class, () -> estudianteService.crear(nuevoDto()));
        verify(estudianteRepository).existsByCedula("12345672");
        verify(estudianteRepository, never()).save(any());
    }

    @Test
    void crear_cedulaFormateadaOInvalida_lanzaBusinessExceptionSinPersistir() {
        EstudianteDto conFormato = nuevoDto();
        conFormato.setCedula("1.234.567-2");
        assertThrows(BusinessException.class, () -> estudianteService.crear(conFormato));

        EstudianteDto dvInvalido = nuevoDto();
        dvInvalido.setCedula("12345678");
        assertThrows(BusinessException.class, () -> estudianteService.crear(dvInvalido));

        verify(estudianteRepository, never()).existsByCedula(any());
        verify(estudianteRepository, never()).save(any());
    }

    @Test
    void crear_emailDuplicado_lanzaBusinessException() {
        when(estudianteRepository.existsByCedula(any())).thenReturn(false);
        when(estudianteRepository.existsByEmail("ana@example.com")).thenReturn(true);

        assertThrows(BusinessException.class, () -> estudianteService.crear(nuevoDto()));
        verify(estudianteRepository, never()).save(any());
    }

    @Test
    void crear_ok_marcaActivoYGuarda() {
        EstudianteDto dto = nuevoDto();
        Estudiante entidad = new Estudiante();
        EstudianteResponseDto response = new EstudianteResponseDto();

        when(estudianteRepository.existsByCedula(any())).thenReturn(false);
        when(estudianteRepository.existsByEmail(any())).thenReturn(false);
        when(estudianteMapper.toEntity(dto)).thenReturn(entidad);
        Rol rol = new Rol();
        rol.setNombre("ESTUDIANTE");
        rol.setActivo(true);
        when(rolRepository.findByNombre("ESTUDIANTE")).thenReturn(Optional.of(rol));
        when(estudianteRepository.save(entidad)).thenReturn(entidad);
        when(estudianteMapper.toResponse(entidad)).thenReturn(response);
        aplicarDevuelveElMismo();

        EstudianteResponseDto resultado = estudianteService.crear(dto);

        assertSame(response, resultado);
        assertEquals("12345672", entidad.getCedula(), "la cédula debe guardarse normalizada");
        assertTrue(entidad.getActivo(), "el estudiante nuevo debe quedar activo");
        assertSame(rol, entidad.getRol(), "El rol debe persistirse explícitamente");
        verify(estudianteRepository).existsByCedula("12345672");
        verify(estudianteRepository).save(entidad);
    }

    @Test
    void listarActivos_devuelveLista() {
        when(estudianteRepository.findAllByActivoTrue())
                .thenReturn(List.of(new Estudiante(), new Estudiante()));
        when(estudianteMapper.toResponseList(any()))
                .thenReturn(List.of(new EstudianteResponseDto(), new EstudianteResponseDto()));

        List<EstudianteResponseDto> resultado = estudianteService.listarActivos();

        assertEquals(2, resultado.size());
        verify(controlAccesoSensible, times(2)).aplicar(any(EstudianteResponseDto.class));
    }

    @Test
    void buscarPorId_inexistente_lanzaNotFound() {
        when(estudianteRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> estudianteService.buscarPorId(99L));
    }

    @Test
    void buscarPorId_existente_aplicaControlAcceso() {
        Estudiante entidad = new Estudiante();
        EstudianteResponseDto response = new EstudianteResponseDto();

        when(estudianteRepository.findById(1L)).thenReturn(Optional.of(entidad));
        when(estudianteMapper.toResponse(entidad)).thenReturn(response);
        aplicarDevuelveElMismo();

        EstudianteResponseDto resultado = estudianteService.buscarPorId(1L);

        assertSame(response, resultado);
        verify(controlAccesoSensible).aplicar(response);
    }

    @Test
    void buscarPorCedula_normalizaAntesDeConsultar() {
        Estudiante entidad = new Estudiante();
        EstudianteResponseDto response = new EstudianteResponseDto();
        when(estudianteRepository.findByCedula("50000033")).thenReturn(Optional.of(entidad));
        when(estudianteMapper.toResponse(entidad)).thenReturn(response);
        aplicarDevuelveElMismo();

        EstudianteResponseDto resultado = estudianteService.buscarPorCedula("5.000.003-3");

        assertSame(response, resultado);
        verify(estudianteRepository).findByCedula("50000033");
    }

    @Test
    void buscarPorCedula_inexistente_lanzaNotFound() {
        when(estudianteRepository.findByCedula("00000000")).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> estudianteService.buscarPorCedula("0.000.000-0"));
        verify(estudianteRepository).findByCedula("00000000");
    }

    @Test
    void actualizar_emailDuplicado_lanzaBusinessException() {
        Estudiante entidad = new Estudiante();
        entidad.setEmail("old@example.com");

        EstudianteUpdateDto dto = new EstudianteUpdateDto();
        dto.setEmail("nuevo@example.com");

        when(estudianteRepository.findById(1L)).thenReturn(Optional.of(entidad));
        when(estudianteRepository.existsByEmail("nuevo@example.com")).thenReturn(true);

        assertThrows(BusinessException.class, () -> estudianteService.actualizar(1L, dto));
        verify(estudianteRepository, never()).save(any());
    }

    @Test
    void actualizar_ok_devuelveResponse() {
        Estudiante entidad = new Estudiante();
        entidad.setEmail("ana@example.com");

        EstudianteUpdateDto dto = new EstudianteUpdateDto();
        dto.setEmail("ana@example.com"); // mismo email: no chequea duplicados

        EstudianteResponseDto response = new EstudianteResponseDto();

        when(estudianteRepository.findById(1L)).thenReturn(Optional.of(entidad));
        when(estudianteRepository.save(entidad)).thenReturn(entidad);
        when(estudianteMapper.toResponse(entidad)).thenReturn(response);
        aplicarDevuelveElMismo();

        EstudianteResponseDto resultado = estudianteService.actualizar(1L, dto);

        assertSame(response, resultado);
        verify(estudianteMapper).updateEntity(dto, entidad);
        verify(estudianteRepository).save(entidad);
    }

    @Test
    void actualizar_preservaPasswordYVersionCredenciales() {
        Estudiante entidad = new Estudiante();
        entidad.setNombre("Ana");
        entidad.setApellido("Pérez");
        entidad.setEmail("ana@example.com");
        entidad.setPassword("$2a$hashExistente");
        entidad.setVersionCredenciales(3L);

        EstudianteUpdateDto dto = new EstudianteUpdateDto();
        dto.setNombre("Ana María");
        dto.setApellido("Gómez");
        dto.setEmail("ana.gomez@example.com");

        when(estudianteRepository.findById(1L)).thenReturn(Optional.of(entidad));
        when(estudianteRepository.existsByEmail("ana.gomez@example.com")).thenReturn(false);
        when(estudianteRepository.save(entidad)).thenReturn(entidad);
        when(estudianteMapper.toResponse(entidad)).thenReturn(new EstudianteResponseDto());
        doAnswer(inv -> {
            EstudianteUpdateDto source = inv.getArgument(0);
            Estudiante target = inv.getArgument(1);
            target.setNombre(source.getNombre());
            target.setApellido(source.getApellido());
            target.setEmail(source.getEmail());
            return null;
        }).when(estudianteMapper).updateEntity(dto, entidad);
        aplicarDevuelveElMismo();

        estudianteService.actualizar(1L, dto);

        assertEquals("Ana María", entidad.getNombre());
        assertEquals("Gómez", entidad.getApellido());
        assertEquals("ana.gomez@example.com", entidad.getEmail());
        assertEquals("$2a$hashExistente", entidad.getPassword(),
                "la edición ordinaria no debe modificar el hash de contraseña");
        assertEquals(3L, entidad.getVersionCredenciales(),
                "la edición ordinaria no debe invalidar sesiones existentes");
        verify(usuarioRepository).bloquearPorId(1L);
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void crear_cifraLaPasswordAntesDeGuardar() {
        EstudianteDto dto = nuevoDto();
        dto.setPassword("ClaveInicial1");
        Estudiante entidad = new Estudiante();

        when(estudianteRepository.existsByCedula(any())).thenReturn(false);
        when(estudianteRepository.existsByEmail(any())).thenReturn(false);
        when(estudianteMapper.toEntity(dto)).thenReturn(entidad);
        Rol rol = new Rol();
        rol.setNombre("ESTUDIANTE");
        rol.setActivo(true);
        when(rolRepository.findByNombre("ESTUDIANTE")).thenReturn(Optional.of(rol));
        when(estudianteRepository.save(entidad)).thenReturn(entidad);
        when(estudianteMapper.toResponse(entidad)).thenReturn(new EstudianteResponseDto());
        when(passwordEncoder.encode("ClaveInicial1")).thenReturn("$2a$hashSimulado");
        aplicarDevuelveElMismo();

        estudianteService.crear(dto);

        assertEquals("$2a$hashSimulado", entidad.getPassword(),
                "la password debe guardarse cifrada, nunca en texto plano");
    }

    @Test
    void eliminarLogico_inexistente_lanzaNotFound() {
        when(estudianteRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> estudianteService.eliminarLogico(99L));
    }

    @Test
    void eliminarLogico_ok_marcaInactivo() {
        Estudiante entidad = new Estudiante();
        entidad.setActivo(true);

        when(estudianteRepository.findById(1L)).thenReturn(Optional.of(entidad));

        estudianteService.eliminarLogico(1L);

        assertFalse(entidad.getActivo(), "la baja lógica debe dejar el estudiante inactivo");
        verify(estudianteRepository).save(entidad);
    }

    @Test
    void buscar_devuelveListaMapeada() {
        List<Estudiante> entidades = List.of(new Estudiante());
        List<EstudianteResponseDto> responses = List.of(new EstudianteResponseDto());

        when(estudianteRepository.buscar("ana")).thenReturn(entidades);
        when(estudianteMapper.toResponseList(entidades)).thenReturn(responses);

        List<EstudianteResponseDto> resultado = estudianteService.buscar("ana");

        assertSame(responses, resultado);
        verify(estudianteRepository).buscar("ana");
        verify(controlAccesoSensible).aplicar(any(EstudianteResponseDto.class));
    }

    @Test
    void buscar_conCedulaFormateada_consultaSoloDigitos() {
        List<Estudiante> entidades = List.of(new Estudiante());
        List<EstudianteResponseDto> responses = List.of(new EstudianteResponseDto());

        when(estudianteRepository.buscar("50000033")).thenReturn(entidades);
        when(estudianteMapper.toResponseList(entidades)).thenReturn(responses);

        List<EstudianteResponseDto> resultado = estudianteService.buscar("5.000.003-3");

        assertSame(responses, resultado);
        verify(estudianteRepository).buscar("50000033");
    }
}
