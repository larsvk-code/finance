package be.lars.backendservice.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class MappingService {

    private final Map<String, String> aliasMap = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String FILE_PATH = "mapping_rules.json";

    @PostConstruct
    public void init() {
        File file = new File(FILE_PATH);
        if (file.exists()) {
            try {
                Map<String, String> loaded = objectMapper.readValue(file, new TypeReference<>() {});
                aliasMap.putAll(loaded);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public void updateRules(String rawRules) {
        aliasMap.clear();
        if (rawRules != null && !rawRules.isBlank()) {
            String[] lines = rawRules.split("\\R");
            for (String line : lines) {
                if (line.contains("=")) {
                    String[] parts = line.split("=");
                    if (parts.length == 2) {
                        aliasMap.put(parts[0].trim().toLowerCase(), parts[1].trim().toLowerCase());
                    }
                }
            }
        }
        try {
            objectMapper.writeValue(new File(FILE_PATH), aliasMap);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public Map<String, String> getAllAliases() {
        return aliasMap;
    }
}