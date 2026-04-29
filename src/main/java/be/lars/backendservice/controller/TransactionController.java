package be.lars.backendservice.controller;

import be.lars.backendservice.domain.ImportSummary;
import be.lars.backendservice.domain.Transaction;
import be.lars.backendservice.service.CsvService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@RestController
@RequestMapping("/api/transactions")
@CrossOrigin(origins = "http://localhost:5173") // Fix voor je CORS error
public class TransactionController {

    private final CsvService csvService;
    private List<Transaction> currentTransactions = new ArrayList<>();
    public TransactionController(CsvService csvService) {
        this.csvService = csvService;
    }

    @PostMapping("/upload")
    public ResponseEntity<ImportSummary> upload(@RequestParam("file") MultipartFile file) {
        ImportSummary summary = csvService.parseCsv(file);
        this.currentTransactions = performMatching(summary.transactions());
        return ResponseEntity.ok(new ImportSummary(currentTransactions, summary.totalRowsInFile(), summary.successfullyParsed(), summary.errors()));
    }

    @PatchMapping("/{id}/name")
    public ResponseEntity<Void> updateName(@PathVariable long id, @RequestBody String newName) {
        for (int i = 0; i < currentTransactions.size(); i++) {
            Transaction t = currentTransactions.get(i);
            if (t.id() == id) {
                currentTransactions.set(i, new Transaction(t.id(), newName, t.amount(), t.category(), t.matched()));
                return ResponseEntity.ok().build();
            }
        }
        return ResponseEntity.notFound().build();
    }

    private List<Transaction> performMatching(List<Transaction> input) {
        Map<Double, List<Transaction>> storage = new HashMap<>();
        List<Transaction> results = new ArrayList<>();

        for (Transaction t : input) {
            double target = -t.amount();
            // Als we de tegenpool vinden, markeren we beiden als 'matched'
            if (storage.containsKey(target) && !storage.get(target).isEmpty()) {
                Transaction partner = storage.get(target).removeFirst();
                results.add(t.withMatched(true));
                results.add(partner.withMatched(true));
            } else {
                storage.computeIfAbsent(t.amount(), k -> new ArrayList<>()).add(t);
            }
        }
        storage.values().forEach(results::addAll);
        return results.stream().sorted(Comparator.comparingLong(Transaction::id)).toList();
    }
}