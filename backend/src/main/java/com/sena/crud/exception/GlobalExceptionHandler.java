package com.sena.crud.exception;

import com.sena.crud.controller.ApiInput;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    public static ResponseEntity<Map<String, Object>> buildError(
            HttpStatus status, String message, Map<String, String> fields) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("message", message);
        if (fields != null && !fields.isEmpty()) {
            body.put("fields", fields);
        }
        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler(ApiInput.Invalid.class)
    public ResponseEntity<Map<String, Object>> handleBadInput(ApiInput.Invalid ex) {
        return buildError(HttpStatus.BAD_REQUEST, ex.getMessage(), ex.getFields());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataIntegrity(DataIntegrityViolationException ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
                return buildError(HttpStatus.BAD_REQUEST, "Ya existe un registro con ese dato único.", null);
            }
        }
        return handleGeneric(ex);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String message = switch (status.value()) {
            case 400 -> ex instanceof HttpMessageNotReadableException
                    ? "Envía un objeto JSON válido."
                    : "Los datos de la solicitud no son válidos.";
            case 404 -> "El recurso solicitado no existe.";
            case 405 -> "El método HTTP no está permitido para este recurso.";
            case 413 -> "El cuerpo de la solicitud supera el tamaño permitido.";
            case 415 -> "El formato del contenido no es compatible.";
            default -> status.is5xxServerError() ? "Error interno en el servidor." : "No se pudo procesar la solicitud.";
        };
        if (status.is5xxServerError()) {
            log.error("Error al procesar la solicitud de la API.", ex);
        }
        return super.handleExceptionInternal(ex, Map.of("message", message), headers, status, request);
    }

    @ExceptionHandler({
            TransientDataAccessException.class, DataAccessResourceFailureException.class,
            CannotCreateTransactionException.class
    })
    public ResponseEntity<Map<String, Object>> handleDatabaseUnavailable(Exception ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .header(HttpHeaders.RETRY_AFTER, "1")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(Map.of("message", "La base de datos está temporalmente ocupada o sin conexión."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
        log.error("Error al procesar la solicitud de la API.", ex);
        return buildError(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno en el servidor.", null);
    }
}
