package com.sena.crud.repository;

import com.sena.crud.model.Programa;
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
public interface ProgramaRepository extends JpaRepository<Programa, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Programa p WHERE p.id = :id")
    Optional<Programa> findForUpdate(@Param("id") long id);

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, Long id);

    List<Programa> findByIdGreaterThanOrderByIdAsc(long after, Pageable pageable);

    @Query("SELECT p FROM Programa p WHERE p.id > :after AND ("
            + "LOWER(p.nombre) LIKE LOWER(CONCAT('%', :texto, '%')) ESCAPE '!' OR "
            + "LOWER(p.codigo) LIKE LOWER(CONCAT('%', :texto, '%')) ESCAPE '!' OR "
            + "LOWER(p.nivel) LIKE LOWER(CONCAT('%', :texto, '%')) ESCAPE '!' "
            + ") ORDER BY p.id ASC")
    List<Programa> buscarPorTexto(@Param("texto") String texto, @Param("after") long after, Pageable pageable);
}
