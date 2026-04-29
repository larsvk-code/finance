package be.lars.backendservice.service;

import be.lars.backendservice.domain.ImportSummary;
import be.lars.backendservice.domain.Transaction;
import be.lars.backendservice.dto.TransactionCsvDTO;
import be.lars.backendservice.mapper.TransactionMapper;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class CsvService {

    private final TransactionMapper transactionMapper;

    // Constructor injection: Uncle Bob approved
    public CsvService(TransactionMapper transactionMapper) {
        this.transactionMapper = transactionMapper;
    }

    public ImportSummary parseCsv(MultipartFile file) {
        List<Transaction> transactions = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        int inputLineCount = 0;

        try (BufferedReader fileReader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
             CSVParser csvParser = createCsvParser(fileReader)) {

            for (CSVRecord csvRecord : csvParser) {
                inputLineCount++;
                try {
                    // Stap 1: Ruwe data naar DTO (Vangt de CSV-kolomnamen op één plek)
                    TransactionCsvDTO dto = mapToDto(csvRecord);

                    // Stap 2: DTO naar Domein (Business logica gedelegeerd naar Mapper)
                    Transaction domainModel = transactionMapper.mapToDomain(csvRecord.getRecordNumber(), dto);

                    transactions.add(domainModel);
                } catch (Exception e) {
                    errors.add("Regel " + inputLineCount + " mislukt: " + e.getMessage());
                }
            }

            return new ImportSummary(transactions, inputLineCount, transactions.size(), errors);

        } catch (IOException e) {
            throw new RuntimeException("Kritieke fout bij openen bestand", e);
        }
    }

    private CSVParser createCsvParser(BufferedReader reader) throws IOException {
        return CSVFormat.DEFAULT.builder()
                .setDelimiter(';')
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreHeaderCase(true)
                .setTrim(true)
                .build()
                .parse(reader);
    }

    private TransactionCsvDTO mapToDto(CSVRecord record) {
        // Hier isoleren we de exacte namen uit je KBC/bank export
        return new TransactionCsvDTO(
                record.get("Naam tegenpartij"),
                record.get("Omschrijving"),
                record.get("Vrije mededeling"),
                record.get("Bedrag")
        );
    }
}