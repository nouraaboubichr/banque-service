package com.example.banque.repositories;

import com.example.banque.entities.Transaction;
import com.example.banque.entities.TypeTransaction;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    @EntityGraph(attributePaths = "compte")
    List<Transaction> findByCompteIdOrderByIdAsc(Long compteId);

    @EntityGraph(attributePaths = "compte")
    List<Transaction> findAllByOrderByIdAsc();

    boolean existsByCompteId(Long compteId);

    @Query("select coalesce(sum(t.montant), 0) from OperationBancaire t where t.type = :type")
    BigDecimal sumByType(@Param("type") TypeTransaction type);

    interface Groupe {
        TypeTransaction getType();
        Long getNombre();
        BigDecimal getSomme();
    }

    @Query("select t.type as type, count(t) as nombre, sum(t.montant) as somme from OperationBancaire t group by t.type")
    List<Groupe> totalsByType();
}
