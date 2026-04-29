package be.lars.backendservice.domain;

import java.util.List;

public record ImportSummary(
        List<Transaction> transactions,
        int totalRowsInFile,
        int successfullyParsed,
        List<String> errors
) {}
