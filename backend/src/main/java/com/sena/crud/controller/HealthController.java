package com.sena.crud.controller;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    private static final Logger logger = LoggerFactory.getLogger(HealthController.class);
    private final DataSource dataSource;

    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> response = new LinkedHashMap<>();
        try (var conn = dataSource.getConnection()) {
            boolean dbValid = conn.isValid(2);
            response.put("status", dbValid ? "UP" : "DOWN");
            response.put("servicio", "Backend Spring Boot - Gestión Académica SENA");
            response.put("baseDeDatos", dbValid ? "PostgreSQL conectado" : "PostgreSQL sin respuesta");
            response.put("timestamp", Instant.now().toString());
            return ResponseEntity.status(dbValid ? HttpStatus.OK : HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        } catch (SQLException ex) {
            logger.error("La verificación de PostgreSQL falló.", ex);
            response.put("status", "DOWN");
            response.put("message", "No hay conexión con PostgreSQL.");
            response.put("timestamp", Instant.now().toString());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}
