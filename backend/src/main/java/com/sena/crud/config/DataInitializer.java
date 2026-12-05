package com.sena.crud.config;

import com.sena.crud.model.Aprendiz;
import com.sena.crud.model.Programa;
import com.sena.crud.repository.AprendizRepository;
import com.sena.crud.repository.ProgramaRepository;
import java.time.LocalDate;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seedInitialData(ProgramaRepository programaRepo, AprendizRepository aprendizRepo) {
        return args -> {
            if (programaRepo.count() == 0) {
                programaRepo.save(new Programa(
                        "Análisis y Desarrollo de Software",
                        "1001",
                        "Tecnólogo",
                        24,
                        true));
                programaRepo.save(new Programa(
                        "Sistemas Teleinformáticos",
                        "1002",
                        "Técnico",
                        15,
                        true));
            }

            if (aprendizRepo.count() == 0) {
                aprendizRepo.save(new Aprendiz(
                        "1079178510",
                        "Carlos Stiven",
                        "Gutierrez Ramirez",
                        "carlosstivengutierrez0@gmail.com",
                        "3502931654",
                        LocalDate.of(2009, 1, 8),
                        "Neiva",
                        "Activo"));
                aprendizRepo.save(new Aprendiz(
                        "1007452391",
                        "Laura Sofia",
                        "Mendoza Vargas",
                        "laura.mendoza@sena.edu.co",
                        "3145678901",
                        LocalDate.of(2005, 6, 14),
                        "Pitalito",
                        "Activo"));
            }
        };
    }
}
