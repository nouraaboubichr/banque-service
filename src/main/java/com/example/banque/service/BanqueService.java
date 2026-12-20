package com.example.banque.service;

import com.example.banque.dto.*;
import com.example.banque.entities.*;
import com.example.banque.exceptions.CompteNotFoundException;
import com.example.banque.repositories.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BanqueService {
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final BigDecimal MAX = new BigDecimal("99999999999999.99");
    private final CompteRepository compteRepository;
    private final TransactionRepository transactionRepository;

    public List<Compte> allComptes() {
        return compteRepository.findAllByOrderByIdAsc();
    }

    public Compte compteById(Long id) {
        if (id == null) throw new IllegalArgumentException("Identifiant de compte requis");
        return compteRepository.findById(id).orElseThrow(() -> new CompteNotFoundException(id));
    }

    @Transactional
    public Compte saveCompte(CompteRequest request) {
        if (request == null || request.type() == null) throw new IllegalArgumentException("Type de compte requis");
        BigDecimal solde = money(request.solde(), false);
        LocalDate date = parseDate(request.dateCreation());
        if (request.id() == null) {
            return compteRepository.save(new Compte(null, solde, date, request.type()));
        }
        Compte compte = lockedCompte(request.id());
        // Évite de réinitialiser le solde d'un compte dont des opérations ont déjà été enregistrées.
        if (compte.getSolde().compareTo(solde) != 0 && transactionRepository.existsByCompteId(compte.getId())) {
            throw new IllegalArgumentException("Utilisez addTransaction pour modifier le solde après une transaction");
        }
        compte.setSolde(solde);
        compte.setDateCreation(date);
        compte.setType(request.type());
        return compteRepository.save(compte);
    }

    public SoldeStats totalSolde() {
        var total = compteRepository.totals();
        int count = Math.toIntExact(total.getNombre());
        BigDecimal sum = total.getSomme() == null ? ZERO : total.getSomme();
        BigDecimal average = count == 0 ? ZERO : sum.divide(BigDecimal.valueOf(count), 10, RoundingMode.HALF_UP);
        return new SoldeStats(count, sum, average);
    }

    @Transactional
    public Transaction addTransaction(TransactionRequest request) {
        if (request == null || request.compteId() == null || request.type() == null) {
            throw new IllegalArgumentException("Compte et type de transaction requis");
        }
        BigDecimal montant = money(request.montant(), true);
        LocalDate date = parseDate(request.date());
        Compte compte = lockedCompte(request.compteId());
        BigDecimal nouveauSolde = request.type() == TypeTransaction.DEPOT
                ? compte.getSolde().add(montant) : compte.getSolde().subtract(montant);
        if (nouveauSolde.signum() < 0) throw new IllegalArgumentException("Solde insuffisant");
        if (nouveauSolde.compareTo(MAX) > 0) throw new IllegalArgumentException("Solde maximal dépassé");

        // Le compte est verrouillé et l'opération + le nouveau solde sont enregistrés atomiquement.
        compte.setSolde(nouveauSolde);
        return transactionRepository.save(new Transaction(null, montant, date, request.type(), compte));
    }

    public List<Transaction> compteTransactions(Long id) {
        compteById(id);
        return transactionRepository.findByCompteIdOrderByIdAsc(id);
    }

    public List<Transaction> allTransactions() {
        return transactionRepository.findAllByOrderByIdAsc();
    }

    public TransactionStats transactionStats() {
        long count = 0;
        BigDecimal depots = ZERO, retraits = ZERO;
        for (var group : transactionRepository.totalsByType()) {
            count += group.getNombre();
            if (group.getType() == TypeTransaction.DEPOT) depots = group.getSomme();
            else retraits = group.getSomme();
        }
        return new TransactionStats(Math.toIntExact(count), depots, retraits);
    }

    private Compte lockedCompte(Long id) {
        return compteRepository.findLockedById(id).orElseThrow(() -> new CompteNotFoundException(id));
    }

    private static BigDecimal money(BigDecimal value, boolean strictlyPositive) {
        if (value == null || value.signum() < 0 || (strictlyPositive && value.signum() == 0)
                || value.compareTo(MAX) > 0) {
            throw new IllegalArgumentException(strictlyPositive ? "Montant strictement positif requis" : "Solde invalide");
        }
        try {
            return value.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Deux décimales au maximum");
        }
    }

    private static LocalDate parseDate(String value) {
        if (value == null) throw new IllegalArgumentException("Date requise (yyyy-MM-dd)");
        try {
            // Accepte les deux formats présents dans l'énoncé : 2024-11-18 et 2024/11/18.
            return LocalDate.parse(value.trim().replace('/', '-'));
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Date invalide : utiliser yyyy-MM-dd ou yyyy/MM/dd");
        }
    }
}
