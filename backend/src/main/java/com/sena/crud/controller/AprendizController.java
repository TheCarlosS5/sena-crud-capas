package com.sena.crud.controller;

import com.sena.crud.model.Aprendiz;
import com.sena.crud.repository.AprendizRepository;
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
@RequestMapping("/api/aprendices")
public class AprendizController {

    private final AprendizRepository repository;

    public AprendizController(AprendizRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public ResponseEntity<List<Aprendiz>> listar() {
        return ResponseEntity.ok(repository.findAll(Sort.by(Sort.Direction.ASC, "id")));
    }

    @GetMapping("/buscar")
    public ResponseEntity<List<Aprendiz>> buscar(@RequestParam(defaultValue = "") String texto) {
        String filtro = texto == null ? "" : texto.trim();
        if (filtro.isEmpty()) {
            return ResponseEntity.ok(repository.findAll(Sort.by(Sort.Direction.ASC, "id")));
        }
        return ResponseEntity.ok(repository.buscarPorTexto(filtro));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable Long id) {
        Optional<Aprendiz> found = repository.findById(id);
        if (found.isEmpty()) {
            return errorResponse(HttpStatus.NOT_FOUND, "No se encontró el aprendiz con id " + id + ".", null);
        }
        return ResponseEntity.ok(found.get());
    }

    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Aprendiz payload) {
        Map<String, String> fields = validateAndNormalize(payload, null, false);
        if (!fields.isEmpty()) {
            return errorResponse(HttpStatus.BAD_REQUEST, fields.values().iterator().next(), fields);
        }
        if (payload.getEstado() == null || payload.getEstado().isBlank()) {
            payload.setEstado("Activo");
        }
        payload.setId(null);
        Aprendiz guardado = repository.save(payload);
        return ResponseEntity.status(HttpStatus.CREATED).body(guardado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Long id, @RequestBody Aprendiz payload) {
        return applyUpdate(id, payload, false);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<?> actualizarParcial(@PathVariable Long id, @RequestBody Aprendiz payload) {
        return applyUpdate(id, payload, true);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id) {
        Optional<Aprendiz> found = repository.findById(id);
        if (found.isEmpty()) {
            return errorResponse(HttpStatus.NOT_FOUND, "No se encontró el aprendiz con id " + id + ".", null);
        }
        repository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Aprendiz eliminado correctamente.", "id", id));
    }

    private ResponseEntity<?> applyUpdate(Long id, Aprendiz payload, boolean partial) {
        Optional<Aprendiz> found = repository.findById(id);
        if (found.isEmpty()) {
            return errorResponse(HttpStatus.NOT_FOUND, "No se encontró el aprendiz con id " + id + ".", null);
        }
        Aprendiz actual = found.get();
        Aprendiz candidato = mergeCandidate(actual, payload, partial);
        Map<String, String> fields = validateAndNormalize(candidato, id, false);
        if (!fields.isEmpty()) {
            return errorResponse(HttpStatus.BAD_REQUEST, fields.values().iterator().next(), fields);
        }
        candidato.setId(id);
        return ResponseEntity.ok(repository.save(candidato));
    }

    private Aprendiz mergeCandidate(Aprendiz actual, Aprendiz incoming, boolean partial) {
        Aprendiz merged = new Aprendiz();
        merged.setDocumento(incoming.getDocumento() != null || !partial ? incoming.getDocumento() : actual.getDocumento());
        merged.setNombres(incoming.getNombres() != null || !partial ? incoming.getNombres() : actual.getNombres());
        merged.setApellidos(incoming.getApellidos() != null || !partial ? incoming.getApellidos() : actual.getApellidos());
        merged.setCorreo(incoming.getCorreo() != null || !partial ? incoming.getCorreo() : actual.getCorreo());
        merged.setTelefono(incoming.getTelefono() != null || !partial ? incoming.getTelefono() : actual.getTelefono());
        merged.setFechaNacimiento(incoming.getFechaNacimiento() != null || !partial ? incoming.getFechaNacimiento() : actual.getFechaNacimiento());
        merged.setCiudad(incoming.getCiudad() != null || !partial ? incoming.getCiudad() : actual.getCiudad());
        String estado = incoming.getEstado();
        if (estado == null || estado.isBlank()) {
            estado = actual.getEstado();
        }
        merged.setEstado(estado);
        return merged;
    }

    private Map<String, String> validateAndNormalize(Aprendiz item, Long existingId, boolean allowPartial) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (item.getDocumento() != null) {
            item.setDocumento(item.getDocumento().trim());
        }
        if (item.getNombres() != null) {
            item.setNombres(item.getNombres().trim());
        }
        if (item.getApellidos() != null) {
            item.setApellidos(item.getApellidos().trim());
        }
        if (item.getCorreo() != null) {
            item.setCorreo(item.getCorreo().trim());
        }
        if (item.getTelefono() != null) {
            item.setTelefono(item.getTelefono().trim());
        }
        if (item.getCiudad() != null) {
            item.setCiudad(item.getCiudad().trim());
        }

        if (!allowPartial) {
            if (isBlank(item.getDocumento())) errors.put("documento", "El documento es obligatorio.");
            if (isBlank(item.getNombres())) errors.put("nombres", "Los nombres son obligatorios.");
            if (isBlank(item.getApellidos())) errors.put("apellidos", "Los apellidos son obligatorios.");
            if (isBlank(item.getCorreo())) errors.put("correo", "El correo es obligatorio.");
            if (isBlank(item.getTelefono())) errors.put("telefono", "El teléfono es obligatorio.");
            if (item.getFechaNacimiento() == null) errors.put("fechaNacimiento", "La fecha de nacimiento es obligatoria.");
            if (isBlank(item.getCiudad())) errors.put("ciudad", "La ciudad es obligatoria.");
        }

        if (!errors.isEmpty()) {
            return errors;
        }

        boolean docTaken = existingId == null
                ? repository.existsByDocumento(item.getDocumento())
                : repository.existsByDocumentoAndIdNot(item.getDocumento(), existingId);
        if (docTaken) {
            errors.put("documento", "Este número de documento ya está registrado.");
        }

        boolean emailTaken = existingId == null
                ? repository.existsByCorreoIgnoreCase(item.getCorreo())
                : repository.existsByCorreoIgnoreCaseAndIdNot(item.getCorreo(), existingId);
        if (emailTaken) {
            errors.put("correo", "Este correo ya está registrado.");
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
