package uy.topcat.pd_backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import uy.topcat.pd_backend.dto.EstudianteDto;
import uy.topcat.pd_backend.dto.EstudianteResponseDto;
import uy.topcat.pd_backend.dto.EstudianteUpdateDto;
import uy.topcat.pd_backend.dto.InstanciaFichaDto;
import uy.topcat.pd_backend.dto.InstanciaResponseDto;
import uy.topcat.pd_backend.service.EstudianteService;
import uy.topcat.pd_backend.service.InstanciaService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/estudiante/v1")
@Tag(name = "Estudiantes", description = "CRUD de estudiantes y fichas asociadas")
public class EstudiantesController {

  private final EstudianteService estudianteService;
  private final InstanciaService instanciaService;

  @Operation(summary = "Obtener estudiante por ID",
      description = "Retorna los datos del estudiante. Los datos sensibles se redactan si el rol es ESTUDIANTE.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Estudiante encontrado",
          content = @Content(schema = @Schema(implementation = EstudianteResponseDto.class))),
      @ApiResponse(responseCode = "404", description = "Estudiante no encontrado")
  })
  @GetMapping("/{id}")
  public EstudianteResponseDto buscarPorId(@PathVariable Long id) {
    return estudianteService.buscarPorId(id);
  }

  @Operation(summary = "Crear estudiante",
      description = "Crea un nuevo estudiante en el sistema. La cédula debe ingresarse como 6 a 8 dígitos, sin puntos ni guión.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Estudiante creado exitosamente",
          content = @Content(schema = @Schema(implementation = EstudianteResponseDto.class))),
      @ApiResponse(responseCode = "400", description = "Datos inválidos")
  })
  @PostMapping
  public EstudianteResponseDto crearEstudiante(@Valid @RequestBody EstudianteDto dto) {
    return estudianteService.crear(dto);
  }

  @Operation(summary = "Listar estudiantes activos",
      description = "Retorna todos los estudiantes activos del sistema")
  @ApiResponse(responseCode = "200", description = "Lista de estudiantes activos")
  @GetMapping
  public List<EstudianteResponseDto> listarActivos() {
    return estudianteService.listarActivos();
  }

  @Operation(summary = "Buscar estudiantes",
      description = "Busca estudiantes por nombre, apellido o cédula (admite cédulas con o sin puntos y guión)")
  @ApiResponse(responseCode = "200", description = "Resultados de la búsqueda")
  @GetMapping("/buscar")
  public List<EstudianteResponseDto> buscar(@RequestParam("q") String q) {
    return estudianteService.buscar(q);
  }

  @Operation(summary = "Actualizar estudiante",
      description = "Actualiza los datos de un estudiante existente sin modificar su contraseña ni invalidar sus sesiones. "
          + "El cambio de credenciales corresponde a PUT /api/auth/v1/password.")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Estudiante actualizado",
          content = @Content(schema = @Schema(implementation = EstudianteResponseDto.class))),
      @ApiResponse(responseCode = "404", description = "Estudiante no encontrado"),
      @ApiResponse(responseCode = "400", description = "Datos inválidos")
  })
  @PutMapping("/{id}")
  public EstudianteResponseDto actualizar(@PathVariable Long id, @Valid @RequestBody EstudianteUpdateDto dto) {
    return estudianteService.actualizar(id, dto);
  }

  @Operation(summary = "Buscar estudiante por cédula",
      description = "Busca un estudiante por su número de cédula (admite formatos con o sin puntos y guión)")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Estudiante encontrado",
          content = @Content(schema = @Schema(implementation = EstudianteResponseDto.class))),
      @ApiResponse(responseCode = "404", description = "Estudiante no encontrado")
  })
  @GetMapping("/cedula/{cedula}")
  public EstudianteResponseDto buscarPorCedula(@PathVariable String cedula) {
    return estudianteService.buscarPorCedula(cedula);
  }

  @Operation(summary = "Dar de baja estudiante",
      description = "Realiza una baja lógica del estudiante")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Estudiante dado de baja"),
      @ApiResponse(responseCode = "404", description = "Estudiante no encontrado")
  })
  @DeleteMapping("/{id}")
  public void bajaEstudiante(@PathVariable Long id){
    estudianteService.eliminarLogico(id);
  }

  @Operation(summary = "Crear instancia desde ficha de estudiante",
      description = "Crea una nueva instancia asociada a un estudiante existente")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Instancia creada",
          content = @Content(schema = @Schema(implementation = InstanciaResponseDto.class))),
      @ApiResponse(responseCode = "404", description = "Estudiante no encontrado"),
      @ApiResponse(responseCode = "400", description = "Datos inválidos")
  })
  @PostMapping("/{id}/instancias")
  public InstanciaResponseDto crearInstancia(@PathVariable Long id, @Valid @RequestBody InstanciaFichaDto dto) {
    return instanciaService.crearDesdeEstudiante(id, dto);
  }
}
