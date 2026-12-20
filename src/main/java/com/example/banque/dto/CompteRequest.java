package com.example.banque.dto;

import com.example.banque.entities.TypeCompte;
import java.math.BigDecimal;

/** Sans id : création. Avec id : modification d'un compte existant. */
public record CompteRequest(Long id, BigDecimal solde, String dateCreation, TypeCompte type) {}
