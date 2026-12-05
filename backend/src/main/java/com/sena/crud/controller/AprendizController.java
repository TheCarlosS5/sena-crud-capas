package com.sena.crud.controller;

import com.sena.crud.exception.GlobalExceptionHandler;
import com.sena.crud.model.Aprendiz;
import com.sena.crud.repository.AprendizRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    public List<Aprendiz> listar() {
        return repository.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    @GetMapping("/buscar")
    public List<Aprendiz> buscar(@RequestParam(defaultValue = "") String texto) {
        String filtro = texto.trim();
        if (filtro.isEmpty()) {
            return listar();
        }
        return repository.buscarPorTexto(filtro);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable Long id) {
        Aprendiz aprendiz = repository.findById(id).orElse(null);
        if (aprendiz == null) {
            return notFound(id);
        }
        return ResponseEntity.ok(aprendiz);
    }

    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Aprendiz payload) {
        payload.setId(null);
        payload.normalizar();

        Map<String, String> errores = validar(payload, null);
        if (!errores.isEmpty()) {
            return badRequest(errores);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(repository.save(payload));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Long id, @RequestBody Aprendiz payload) {
        return guardarCambios(id, payload, false);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<?> actualizarParcial(@PathVariable Long id, @RequestBody Aprendiz payload) {
        return guardarCambios(id, payload, true);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id) {
        if (!repository.existsById(id)) {
            return notFound(id);
        }
        repository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Aprendiz eliminado correctamente.", "id", id));
    }

    private ResponseEntity<?> guardarCambios(Long id, Aprendiz payload, boolean soloEnviados) {
        Aprendiz actual = repository.findById(id).orElse(null);
        if (actual == null) {
            return notFound(id);
        }

        actual.copiarDesde(payload, soloEnviados);
        actual.normalizar();

        Map<String, String> errores = validar(actual, id);
        if (!errores.isEmpty()) {
            return badRequest(errores);
        }
        return ResponseEntity.ok(repository.save(actual));
    }

    private Map<String, String> validar(Aprendiz item, Long idActual) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (estaVacio(item.getDocumento())) errores.put("documento", "El documento es obligatorio.");
        if (estaVacio(item.getNombres())) errores.put("nombres", "Los nombres son obligatorios.");
        if (estaVacio(item.getApellidos())) errores.put("apellidos", "Los apellidos son obligatorios.");
        if (estaVacio(item.getCorreo())) errores.put("correo", "El correo es obligatorio.");
        if (estaVacio(item.getTelefono())) errores.put("telefono", "El teléfono es obligatorio.");
        if (item.getFechaNacimiento() == null) errores.put("fechaNacimiento", "La fecha de nacimiento es obligatoria.");
        if (estaVacio(item.getCiudad())) errores.put("ciudad", "La ciudad es obligatoria.");

        if (!errores.isEmpty()) {
            return errores;
        }

        boolean documentoExiste = idActual == null
                ? repository.existsByDocumento(item.getDocumento())
                : repository.existsByDocumentoAndIdNot(item.getDocumento(), idActual);
        if (documentoExiste) {
            errores.put("documento", "Este número de documento ya está registrado.");
        }

        boolean correoExiste = idActual == null
                ? repository.existsByCorreoIgnoreCase(item.getCorreo())
                : repository.existsByCorreoIgnoreCaseAndIdNot(item.getCorreo(), idActual);
        if (correoExiste) {
            errores.put("correo", "Este correo ya está registrado.");
        }
        return errores;
    }

    private boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }

    private ResponseEntity<?> notFound(Long id) {
        return GlobalExceptionHandler.buildError(
                HttpStatus.NOT_FOUND, "No se encontró el aprendiz con id " + id + ".", null);
    }

    private ResponseEntity<?> badRequest(Map<String, String> errores) {
        String primerMensaje = errores.values().iterator().next();
        return GlobalExceptionHandler.buildError(HttpStatus.BAD_REQUEST, primerMensaje, errores);
    }
}
