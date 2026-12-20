package com.example.banque;

import com.example.banque.entities.Compte;
import com.example.banque.entities.TypeCompte;
import com.example.banque.repositories.CompteRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import java.math.BigDecimal;
import java.time.LocalDate;

@SpringBootApplication
public class BanqueServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(BanqueServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner init(CompteRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                repository.save(new Compte(null, new BigDecimal("1500.00"), LocalDate.of(2024, 11, 18), TypeCompte.COURANT));
                repository.save(new Compte(null, new BigDecimal("3000.00"), LocalDate.of(2024, 11, 17), TypeCompte.EPARGNE));
            }
        };
    }
}
