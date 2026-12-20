package com.example.banque.exceptions;

public class CompteNotFoundException extends RuntimeException {
    public CompteNotFoundException(Long id) {
        super("Compte " + id + " not found");
    }
}
