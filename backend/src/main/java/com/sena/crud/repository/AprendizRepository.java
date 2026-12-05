package com.sena.crud.repository;

import com.sena.crud.model.Aprendiz;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AprendizRepository extends JpaRepository<Aprendiz, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Aprendiz a WHERE a.id = :id")
    Optional<Aprendiz> findForUpdate(@Param("id") long id);

    boolean existsByDocumento(String documento);

    boolean existsByDocumentoAndIdNot(String documento, Long id);

    @Query("SELECT COUNT(a) > 0 FROM Aprendiz a WHERE LOWER(a.correo) = LOWER(:correo)")
    boolean existsByCorreoIgnoreCase(@Param("correo") String correo);

    @Query("SELECT COUNT(a) > 0 FROM Aprendiz a WHERE LOWER(a.correo) = LOWER(:correo) AND a.id <> :id")
    boolean existsByCorreoIgnoreCaseAndIdNot(@Param("correo") String correo, @Param("id") Long id);

    List<Aprendiz> findByIdGreaterThanOrderByIdAsc(long after, Pageable pageable);

    @Query("SELECT a FROM Aprendiz a WHERE a.id > :after AND ("
            + "LOWER(a.nombres) LIKE LOWER(CONCAT('%', :texto, '%')) ESCAPE '!' OR "
            + "LOWER(a.apellidos) LIKE LOWER(CONCAT('%', :texto, '%')) ESCAPE '!' OR "
            + "LOWER(CONCAT(a.nombres, ' ', a.apellidos)) LIKE LOWER(CONCAT('%', :texto, '%')) ESCAPE '!' OR "
            + "LOWER(a.documento) LIKE LOWER(CONCAT('%', :texto, '%')) ESCAPE '!' "
            + ") ORDER BY a.id ASC")
    List<Aprendiz> buscarPorTexto(@Param("texto") String texto, @Param("after") long after, Pageable pageable);
}
