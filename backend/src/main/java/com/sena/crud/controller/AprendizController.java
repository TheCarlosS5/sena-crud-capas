package com.sena.crud.controller;

import com.sena.crud.exception.GlobalExceptionHandler;
import com.sena.crud.model.Aprendiz;
import com.sena.crud.repository.AprendizRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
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
import tools.jackson.databind.node.ObjectNode;

@RestController
@RequestMapping("/api/aprendices")
public class AprendizController {

    private final AprendizRepository repository;

    public AprendizController(AprendizRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public ResponseEntity<List<Aprendiz>> listar(@RequestParam(required = false) String despuesDe,
            @RequestParam(required = false) String limite) {
        ApiPage page = ApiPage.from(despuesDe, limite);
        return listarPagina(page);
    }

    @GetMapping("/buscar")
    public ResponseEntity<List<Aprendiz>> buscar(@RequestParam(defaultValue = "") String texto,
            @RequestParam(required = false) String despuesDe, @RequestParam(required = false) String limite) {
        ApiPage page = ApiPage.from(despuesDe, limite);
        String filtro = ApiInput.filtro(texto);
        if (filtro.isEmpty()) {
            return listarPagina(page);
        }
        return page.response(
                repository.buscarPorTexto(ApiInput.escaparLike(filtro), page.after(), page.queryLimit()),
                Aprendiz::getId);
    }

    private ResponseEntity<List<Aprendiz>> listarPagina(ApiPage page) {
        return page.response(repository.findByIdGreaterThanOrderByIdAsc(page.after(), page.queryLimit()),
                Aprendiz::getId);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable String id) {
        long registroId = ApiInput.id(id);
        Aprendiz aprendiz = repository.findById(registroId).orElse(null);
        return aprendiz == null ? notFound(registroId) : ResponseEntity.ok(aprendiz);
    }

    @PostMapping
    public ResponseEntity<?> crear(@RequestBody ObjectNode datos) {
        Aprendiz payload = ApiInput.aprendiz(datos, false);
        if (payload.getEstado() == null) {
            payload.setEstado("Activo");
        }
        verificarUnicidad(payload, null);
        return ResponseEntity.status(HttpStatus.CREATED).body(repository.save(payload));
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<?> actualizar(@PathVariable String id, @RequestBody ObjectNode datos) {
        return guardarCambios(ApiInput.id(id), datos, false);
    }

    @PatchMapping("/{id}")
    @Transactional
    public ResponseEntity<?> actualizarParcial(@PathVariable String id, @RequestBody ObjectNode datos) {
        return guardarCambios(ApiInput.id(id), datos, true);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<?> eliminar(@PathVariable String id) {
        long registroId = ApiInput.id(id);
        Aprendiz actual = repository.findForUpdate(registroId).orElse(null);
        if (actual == null) {
            return notFound(registroId);
        }
        repository.delete(actual);
        return ResponseEntity.ok(Map.of("message", "Aprendiz eliminado correctamente.", "id", registroId));
    }

    private ResponseEntity<?> guardarCambios(long id, ObjectNode datos, boolean parcial) {
        Aprendiz actual = repository.findForUpdate(id).orElse(null);
        if (actual == null) {
            return notFound(id);
        }

        Aprendiz payload = ApiInput.aprendiz(datos, parcial);
        verificarUnicidad(payload, id);
        actual.copiarDesde(payload, parcial);
        repository.flush();
        return ResponseEntity.ok(actual);
    }

    private void verificarUnicidad(Aprendiz item, Long id) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (item.getDocumento() != null && (id == null
                ? repository.existsByDocumento(item.getDocumento())
                : repository.existsByDocumentoAndIdNot(item.getDocumento(), id))) {
            errores.put("documento", "Este número de documento ya está registrado.");
        }
        if (item.getCorreo() != null && (id == null
                ? repository.existsByCorreoIgnoreCase(item.getCorreo())
                : repository.existsByCorreoIgnoreCaseAndIdNot(item.getCorreo(), id))) {
            errores.put("correo", "Este correo ya está registrado.");
        }
        if (!errores.isEmpty()) {
            throw new ApiInput.Invalid(errores.values().iterator().next(), errores);
        }
    }

    private ResponseEntity<?> notFound(long id) {
        return GlobalExceptionHandler.buildError(
                HttpStatus.NOT_FOUND, "No se encontró el aprendiz con id " + id + ".", null);
    }
}
