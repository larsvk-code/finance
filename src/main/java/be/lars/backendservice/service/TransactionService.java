package be.lars.backendservice.service;

import be.lars.backendservice.domain.Transaction;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TransactionService {
    public List<Transaction> getAllTransactions() {
        // Hier komt straks je CSV-logica!
        return List.of(
                new Transaction(1L, "Albert", -45.20, "Boodschappen", false)
        );
    }
}
