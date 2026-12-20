package com.example.banque.repositories;

import com.example.banque.entities.Compte;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface CompteRepository extends JpaRepository<Compte, Long> {
    List<Compte> findAllByOrderByIdAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Compte c where c.id = :id")
    Optional<Compte> findLockedById(@Param("id") Long id);

    @Query("select coalesce(sum(c.solde), 0) from Compte c")
    BigDecimal sumSoldes();

    interface Total {
        Long getNombre();
        BigDecimal getSomme();
    }

    // Une seule requête SQL pour conserver la cohérence du nombre et de la somme.
    @Query("select count(c) as nombre, sum(c.solde) as somme from Compte c")
    Total totals();
}
