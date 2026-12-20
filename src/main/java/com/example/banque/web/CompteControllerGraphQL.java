package com.example.banque.web;

import com.example.banque.dto.*;
import com.example.banque.entities.Compte;
import com.example.banque.entities.Transaction;
import com.example.banque.service.BanqueService;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.*;
import org.springframework.stereotype.Controller;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class CompteControllerGraphQL {
    private final BanqueService service;

    @QueryMapping
    public List<Compte> allComptes() { return service.allComptes(); }

    @QueryMapping
    public Compte compteById(@Argument Long id) { return service.compteById(id); }

    @QueryMapping
    public SoldeStats totalSolde() { return service.totalSolde(); }

    @MutationMapping
    public Compte saveCompte(@Argument CompteRequest compte) { return service.saveCompte(compte); }

    @QueryMapping
    public List<Transaction> compteTransactions(@Argument Long id) { return service.compteTransactions(id); }

    @QueryMapping
    public List<Transaction> allTransactions() { return service.allTransactions(); }

    @MutationMapping
    public Transaction addTransaction(@Argument TransactionRequest transaction) { return service.addTransaction(transaction); }

    @QueryMapping
    public TransactionStats transactionStats() { return service.transactionStats(); }

    @SchemaMapping(typeName = "Compte", field = "dateCreation")
    public String dateCreation(Compte compte) { return compte.getDateCreation().toString(); }

    @SchemaMapping(typeName = "Transaction", field = "date")
    public String dateTransaction(Transaction transaction) { return transaction.getDate().toString(); }
}
