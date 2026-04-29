package be.lars.backendservice.mapper;

import be.lars.backendservice.domain.Transaction;
import be.lars.backendservice.dto.TransactionCsvDTO;
import be.lars.backendservice.service.MappingService;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class TransactionMapper {

    private final MappingService mappingService;

    public TransactionMapper(MappingService mappingService) {
        this.mappingService = mappingService;
    }

    public Transaction mapToDomain(long id, TransactionCsvDTO dto) {
        double bedrag = parseBedrag(dto.bedragRaw());
        String naam = bepaalNaam(dto);

        // De dynamische mapping-regels (woord = woord) als laatste stap
        naam = pasAliasToe(naam);

        String categorie = bepaalCategorie(dto, naam);

        return new Transaction(id, naam.toLowerCase(), bedrag, categorie.toLowerCase(), false);
    }

    private String bepaalNaam(TransactionCsvDTO dto) {
        String tegenpartijRaw = (dto.tegenpartij() != null) ? dto.tegenpartij().trim() : "";
        String omschrijvingRaw = (dto.omschrijving() != null) ? dto.omschrijving().trim() : "";
        String mededelingRaw = (dto.mededeling() != null) ? dto.mededeling().trim() : "";

        String tegenpartijLower = tegenpartijRaw.toLowerCase();
        String omschrijvingLower = omschrijvingRaw.toLowerCase();

        // 1. Check op Lars/Laure overschrijvingen
        if ((tegenpartijLower.contains("laure") || tegenpartijLower.contains("lars"))
                && !mededelingRaw.isEmpty()
                && !mededelingRaw.equalsIgnoreCase("maandelijks")) {
            return mededelingRaw;
        }

        // 2. Extractie na 'uur' (voor kaartbetalingen)
        if (omschrijvingLower.contains("uur")) {
            String extra = extraheerWoordNaUur(omschrijvingRaw);
            if (!extra.isEmpty()) {
                return tegenpartijRaw.isEmpty() ? extra : tegenpartijRaw + " " + extra;
            }
        }

        // 3. Extractie voor bijdrages/terugbetalingen
        if (omschrijvingLower.startsWith("bijdrage") || omschrijvingLower.startsWith("terugbetaling")) {
            String extra = extraheerEersteWoord(omschrijvingRaw);
            if (!extra.isEmpty()) {
                return tegenpartijRaw.isEmpty() ? extra : tegenpartijRaw + " " + extra;
            }
        }

        // 4. Fallbacks
        if (!tegenpartijRaw.isEmpty()) return tegenpartijRaw;
        return !omschrijvingRaw.isEmpty() ? omschrijvingRaw : "onbekend";
    }

    private String extraheerWoordNaUur(String omschrijving) {
        // 1. We zoeken naar 'uur'
        // 2. We skippen alles wat geen letter is: [^a-zA-Z&]*
        // 3. We pakken het eerste woord dat we tegenkomen: ([a-zA-Z&]+)
        Pattern pattern = Pattern.compile("uur[^a-zA-Z&]*([a-zA-Z&]+)", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(omschrijving);

        if (matcher.find()) {
            String eerste = matcher.group(1);

            // Filter: als het gevonden woord 'MET' of 'INFO' is, zijn we te ver doorgeschoten
            if (eerste.equalsIgnoreCase("met") || eerste.equalsIgnoreCase("info")) {
                return "";
            }

            // Als het eerste woord kort is (< 3 letters), plakken we het volgende woord erbij
            if (eerste.length() < 3) {
                // We zoeken opnieuw in de omschrijving naar wat er direct na dit korte woord komt
                Pattern nextWordPattern = Pattern.compile(Pattern.quote(eerste) + "\\s+([a-zA-Z&]+)", Pattern.CASE_INSENSITIVE);
                Matcher nextMatcher = nextWordPattern.matcher(omschrijving);
                if (nextMatcher.find()) {
                    return eerste + " " + nextMatcher.group(1);
                }
            }
            return eerste;
        }
        return "";
    }

    private String extraheerEersteWoord(String omschrijving) {
        String[] woorden = omschrijving.split("[^a-zA-Z&]+");

        for (int i = 0; i < woorden.length; i++) {
            String w = woorden[i];
            if (w.isEmpty() || w.equalsIgnoreCase("bijdrage") || w.equalsIgnoreCase("terugbetaling")) continue;

            if (w.length() >= 3) {
                return w;
            }

            // Check of tweede woord direct volgt (slechts 1 spatie verschil in de brontekst)
            if (i + 1 < woorden.length) {
                String volgend = woorden[i+1];
                if (omschrijving.toLowerCase().contains(w.toLowerCase() + " " + volgend.toLowerCase())) {
                    return w + " " + volgend;
                }
            }
            return w;
        }
        return "";
    }

    private String pasAliasToe(String huidigeNaam) {
        String naamLower = huidigeNaam.toLowerCase();
        // Checkt of een van de opgeslagen keys (links van =) voorkomt in de naam
        for (Map.Entry<String, String> entry : mappingService.getAllAliases().entrySet()) {
            if (naamLower.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return huidigeNaam;
    }

    private String bepaalCategorie(String dtoText, String naam) {
        String context = (naam + " " + dtoText).toLowerCase();
        if (context.contains("kbc mobile") || context.contains("instantoverschrijving")) return "mobiel";
        if (context.contains("albert heijn") || context.contains("delhaize") || context.contains("pluxee")) return "boodschappen";
        return "overig";
    }

    // Helper om categorie aan te roepen met DTO data
    private String bepaalCategorie(TransactionCsvDTO dto, String naam) {
        return bepaalCategorie(dto.omschrijving() + " " + dto.mededeling(), naam);
    }

    private double parseBedrag(String bedragRaw) {
        if (bedragRaw == null) return 0.0;
        try {
            return Double.parseDouble(bedragRaw.replace(",", ".").trim());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
}