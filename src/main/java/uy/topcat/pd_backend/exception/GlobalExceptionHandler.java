package uy.topcat.pd_backend.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.time.temporal.Temporal;
import java.util.Arrays;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import uy.topcat.pd_backend.dto.ErrorResponse;

/**
 * Manejo global de excepciones. Toda excepción se traduce a un {@link ErrorResponse} JSON
 * uniforme (timestamp/status/error/message/path), con {@code fieldErrors} en validaciones.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final String MENSAJE_FECHA_INVALIDA =
      "El valor no es una fecha válida (formato esperado: aaaa-MM-dd)";
  private static final String MENSAJE_VALOR_INVALIDO = "El valor enviado no tiene un formato válido";

  @ExceptionHandler(BusinessException.class)
  public ResponseEntity<ErrorResponse> manejarBusinessException(BusinessException ex, HttpServletRequest request) {
    return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
  }

  @ExceptionHandler(AuthenticationException.class)
  public ResponseEntity<ErrorResponse> manejarAutenticacion(AuthenticationException ex, HttpServletRequest request) {
    // No propagar mensajes que revelen existencia, estado o detalles internos de una cuenta.
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
        .header("WWW-Authenticate", "Bearer")
        .body(ErrorResponse.of(HttpStatus.UNAUTHORIZED, "Credenciales inválidas.", request.getRequestURI()));
  }

  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<ErrorResponse> manejarAccesoDenegado(AccessDeniedException ex, HttpServletRequest request) {
    return build(HttpStatus.FORBIDDEN, "No tiene permisos para acceder a este recurso", request);
  }

  @ExceptionHandler(NotFoundException.class)
  public ResponseEntity<ErrorResponse> manejarNotFoundException(NotFoundException ex, HttpServletRequest request) {
    return build(HttpStatus.NOT_FOUND, ex.getMessage(), request);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> manejarErrorValidacion(MethodArgumentNotValidException ex,
                                                              HttpServletRequest request) {
    return buildValidacion(ex.getBindingResult().getFieldErrors(), request);
  }

  @ExceptionHandler(BindException.class)
  public ResponseEntity<ErrorResponse> manejarErrorDeBinding(BindException ex,
                                                             HttpServletRequest request) {
    return buildValidacion(ex.getBindingResult().getFieldErrors(), request);
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ErrorResponse> manejarTipoInvalido(MethodArgumentTypeMismatchException ex,
                                                           HttpServletRequest request) {
    String mensaje = esTemporal(ex.getRequiredType()) ? MENSAJE_FECHA_INVALIDA : MENSAJE_VALOR_INVALIDO;
    return buildValidacionConItems(List.of(new ErrorResponse.FieldErrorItem(ex.getName(), mensaje)), request);
  }

  private ResponseEntity<ErrorResponse> buildValidacion(List<FieldError> errores,
                                                        HttpServletRequest request) {
    return buildValidacionConItems(errores.stream()
        .map(fe -> new ErrorResponse.FieldErrorItem(fe.getField(), mensajeDeError(fe)))
        .toList(), request);
  }

  private ResponseEntity<ErrorResponse> buildValidacionConItems(List<ErrorResponse.FieldErrorItem> fieldErrors,
                                                                HttpServletRequest request) {
    ErrorResponse body = ErrorResponse.builder()
        .timestamp(LocalDateTime.now())
        .status(HttpStatus.BAD_REQUEST.value())
        .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
        .message("Error de validación en los datos enviados")
        .path(request.getRequestURI())
        .fieldErrors(fieldErrors.isEmpty() ? null : fieldErrors)
        .build();

    return ResponseEntity.badRequest().body(body);
  }

  private String mensajeDeError(FieldError error) {
    if (!error.isBindingFailure()) {
      return error.getDefaultMessage();
    }
    return esFechaSegunCodigos(error.getCodes()) ? MENSAJE_FECHA_INVALIDA : MENSAJE_VALOR_INVALIDO;
  }

  private boolean esFechaSegunCodigos(String[] codigos) {
    return codigos != null && Arrays.stream(codigos).anyMatch(codigo -> codigo.contains("LocalDate"));
  }

  private boolean esTemporal(Class<?> tipo) {
    return tipo != null && Temporal.class.isAssignableFrom(tipo);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ErrorResponse> manejarJsonMalFormado(HttpMessageNotReadableException ex,
                                                             HttpServletRequest request) {
    return build(HttpStatus.BAD_REQUEST, "El JSON enviado tiene datos inválidos o mal formateados", request);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> manejarExceptionGeneral(Exception ex, HttpServletRequest request) {
    return build(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error interno", request);
  }

  private ResponseEntity<ErrorResponse> build(HttpStatus status, String message, HttpServletRequest request) {
    return ResponseEntity.status(status).body(ErrorResponse.of(status, message, request.getRequestURI()));
  }
}
