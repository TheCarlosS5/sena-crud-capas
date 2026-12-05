package com.sena.crud.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class DatabaseConstraints {

    @Bean
    @Order(0)
    ApplicationRunner correoUnicoSinMayusculas(JdbcTemplate jdbc) {
        return args -> jdbc.execute("""
                CREATE UNIQUE INDEX IF NOT EXISTS aprendices_correo_ci_uniq
                ON aprendices (LOWER(correo))
                """);
    }
}
