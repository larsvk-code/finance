package be.lars.backendservice.dto;

public record TransactionCsvDTO(
        String tegenpartij,
        String omschrijving,
        String mededeling,
        String bedragRaw
) {}
