package com.example.banque.dto;

import java.math.BigDecimal;

public record SoldeStats(int count, BigDecimal sum, BigDecimal average) {}
