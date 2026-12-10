package uy.topcat.pd_backend.service;

import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uy.topcat.pd_backend.dto.RolRequestDto;
import uy.topcat.pd_backend.exception.BusinessException;
import uy.topcat.pd_backend.mapper.RolMapper;
import uy.topcat.pd_backend.model.Rol;
import uy.topcat.pd_backend.repository.PermisoRepository;
import uy.topcat.pd_backend.repository.RolRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RolServiceTest {
    @Mock RolRepository roles;
    @Mock PermisoRepository permisos;
    @Mock RolMapper mapper;
    @InjectMocks RolService service;

    private Rol rol(String nombre) {
        Rol rol = new Rol();
        rol.setId(1L);
        rol.setNombre(nombre);
        rol.setActivo(true);
        return rol;
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "FUNCIONARIO", "ESTUDIANTE", "INVITADO"})
    void sistema_noSeRenombraNiSeDaDeBaja(String nombre) {
        Rol rol = rol(nombre);
        when(roles.findById(1L)).thenReturn(Optional.of(rol));
        assertThrows(BusinessException.class, () -> service.actualizar(1L, new RolRequestDto("OTRO")));
        assertThrows(BusinessException.class, () -> service.eliminar(1L));
        assertEquals(nombre, rol.getNombre());
        assertTrue(rol.getActivo());
        verify(roles, never()).save(any());
        verifyNoInteractions(mapper);
    }

    @ParameterizedTest
    @ValueSource(strings = {" admin ", "funcionario", "Estudiante", " invitado "})
    void noPermiteSuplantarNombresReservados(String nombre) {
        assertThrows(BusinessException.class, () -> service.crear(new RolRequestDto(nombre)));
        when(roles.findById(1L)).thenReturn(Optional.of(rol("COORDINADOR")));
        assertThrows(BusinessException.class, () -> service.actualizar(1L, new RolRequestDto(nombre)));
        verify(roles, never()).save(any());
    }

    @Test
    void rolPersonalizado_siPermiteBajaLogica() {
        Rol rol = rol("COORDINADOR");
        when(roles.findById(1L)).thenReturn(Optional.of(rol));
        service.eliminar(1L);
        assertFalse(rol.getActivo());
        verify(roles).save(rol);
    }

    @Test
    void invitado_noRecibePermisosEducativos() {
        when(roles.findById(1L)).thenReturn(Optional.of(rol("INVITADO")));
        assertThrows(BusinessException.class, () -> service.asignarPermisos(1L, Set.of(1L)));
        verifyNoInteractions(permisos);
        verify(roles, never()).save(any());
    }

    @Test
    void nombreDuplicadoNormalizado_noSeGuarda() {
        when(roles.existeNombreNormalizado("COORDINADOR", null)).thenReturn(true);
        assertThrows(BusinessException.class, () -> service.crear(new RolRequestDto(" coordinador ")));
        verify(roles, never()).save(any());
    }

    @Test
    void nuevoRolPersonalizado_seGuardaConNombreNormalizado() {
        Rol rol = rol("COORDINADOR");
        when(mapper.toEntity(any())).thenReturn(rol);
        service.crear(new RolRequestDto(" coordinador "));
        verify(mapper).toEntity(argThat(dto -> dto.getNombre().equals("COORDINADOR")));
        verify(roles).save(rol);
        assertTrue(rol.getActivo());
    }
}
