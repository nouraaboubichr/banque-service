package com.example.banque.dto;

import com.example.banque.entities.TypeTransaction;
import java.math.BigDecimal;

public record TransactionRequest(Long compteId, BigDecimal montant, String date, TypeTransaction type) {}
