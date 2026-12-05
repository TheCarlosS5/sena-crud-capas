package com.sena.crud.controller;

import com.sena.crud.model.Programa;
import com.sena.crud.repository.ProgramaRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/programas")
public class ProgramaController {

    private final ProgramaRepository repository;

    public ProgramaController(ProgramaRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public ResponseEntity<List<Programa>> listar() {
        return ResponseEntity.ok(repository.findAll(Sort.by(Sort.Direction.ASC, "id")));
    }

    @GetMapping("/buscar")
    public ResponseEntity<List<Programa>> buscar(@RequestParam(defaultValue = "") String texto) {
        String filtro = texto == null ? "" : texto.trim();
        if (filtro.isEmpty()) {
            return ResponseEntity.ok(repository.findAll(Sort.by(Sort.Direction.ASC, "id")));
        }
        return ResponseEntity.ok(repository.buscarPorTexto(filtro));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable Long id) {
        Optional<Programa> found = repository.findById(id);
        if (found.isEmpty()) {
            return errorResponse(HttpStatus.NOT_FOUND, "No se encontró el programa con id " + id + ".", null);
        }
        return ResponseEntity.ok(found.get());
    }

    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Programa payload) {
        Map<String, String> fields = validateAndNormalize(payload, null);
        if (!fields.isEmpty()) {
            return errorResponse(HttpStatus.BAD_REQUEST, fields.values().iterator().next(), fields);
        }
        if (payload.getEstado() == null) {
            payload.setEstado(true);
        }
        payload.setId(null);
        Programa guardado = repository.save(payload);
        return ResponseEntity.status(HttpStatus.CREATED).body(guardado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Long id, @RequestBody Programa payload) {
        return applyUpdate(id, payload, false);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<?> actualizarParcial(@PathVariable Long id, @RequestBody Programa payload) {
        return applyUpdate(id, payload, true);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id) {
        Optional<Programa> found = repository.findById(id);
        if (found.isEmpty()) {
            return errorResponse(HttpStatus.NOT_FOUND, "No se encontró el programa con id " + id + ".", null);
        }
        repository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Programa eliminado correctamente.", "id", id));
    }

    private ResponseEntity<?> applyUpdate(Long id, Programa payload, boolean partial) {
        Optional<Programa> found = repository.findById(id);
        if (found.isEmpty()) {
            return errorResponse(HttpStatus.NOT_FOUND, "No se encontró el programa con id " + id + ".", null);
        }
        Programa actual = found.get();
        Programa candidato = new Programa();
        candidato.setNombre(payload.getNombre() != null || !partial ? payload.getNombre() : actual.getNombre());
        candidato.setCodigo(payload.getCodigo() != null || !partial ? payload.getCodigo() : actual.getCodigo());
        candidato.setNivel(payload.getNivel() != null || !partial ? payload.getNivel() : actual.getNivel());
        candidato.setDuracion(payload.getDuracion() != null || !partial ? payload.getDuracion() : actual.getDuracion());
        candidato.setEstado(payload.getEstado() != null ? payload.getEstado() : actual.getEstado());

        Map<String, String> fields = validateAndNormalize(candidato, id);
        if (!fields.isEmpty()) {
            return errorResponse(HttpStatus.BAD_REQUEST, fields.values().iterator().next(), fields);
        }
        candidato.setId(id);
        return ResponseEntity.ok(repository.save(candidato));
    }

    private Map<String, String> validateAndNormalize(Programa item, Long existingId) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (item.getNombre() != null) {
            item.setNombre(item.getNombre().trim());
        }
        if (item.getCodigo() != null) {
            item.setCodigo(item.getCodigo().trim());
        }
        if (item.getNivel() != null) {
            item.setNivel(item.getNivel().trim());
        }

        if (isBlank(item.getNombre())) errors.put("nombre", "El nombre del programa es obligatorio.");
        if (isBlank(item.getCodigo())) errors.put("codigo", "El código es obligatorio.");
        if (isBlank(item.getNivel())) errors.put("nivel", "El nivel de formación es obligatorio.");
        if (item.getDuracion() == null || item.getDuracion() <= 0) {
            errors.put("duracion", "La duración debe ser mayor a 0 meses.");
        }

        if (!errors.isEmpty()) {
            return errors;
        }

        boolean codigoTaken = existingId == null
                ? repository.existsByCodigo(item.getCodigo())
                : repository.existsByCodigoAndIdNot(item.getCodigo(), existingId);
        if (codigoTaken) {
            errors.put("codigo", "Ya existe un programa con este código.");
        }

        return errors;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private ResponseEntity<Map<String, Object>> errorResponse(
            HttpStatus status, String message, Map<String, String> fields) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("message", message);
        if (fields != null && !fields.isEmpty()) {
            body.put("fields", fields);
        }
        return ResponseEntity.status(status).body(body);
    }
}
