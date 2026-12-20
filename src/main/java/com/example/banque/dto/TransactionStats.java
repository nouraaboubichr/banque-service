package com.example.banque.dto;

import java.math.BigDecimal;

public record TransactionStats(int count, BigDecimal sumDepots, BigDecimal sumRetraits) {}
