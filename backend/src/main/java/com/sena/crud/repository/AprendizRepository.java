package com.sena.crud.repository;

import com.sena.crud.model.Aprendiz;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AprendizRepository extends JpaRepository<Aprendiz, Long> {

    boolean existsByDocumento(String documento);

    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByDocumentoAndIdNot(String documento, Long id);

    boolean existsByCorreoIgnoreCaseAndIdNot(String correo, Long id);

    @Query("SELECT a FROM Aprendiz a WHERE "
            + "LOWER(a.nombres) LIKE LOWER(CONCAT('%', :texto, '%')) OR "
            + "LOWER(a.apellidos) LIKE LOWER(CONCAT('%', :texto, '%')) OR "
            + "LOWER(CONCAT(a.nombres, ' ', a.apellidos)) LIKE LOWER(CONCAT('%', :texto, '%')) OR "
            + "LOWER(a.documento) LIKE LOWER(CONCAT('%', :texto, '%')) "
            + "ORDER BY a.id ASC")
    List<Aprendiz> buscarPorTexto(@Param("texto") String texto);
}
