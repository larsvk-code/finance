package be.lars.backendservice.controller;

import be.lars.backendservice.service.MappingService;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/mapping")
public class MappingController {

    private final MappingService mappingService;

    public MappingController(MappingService mappingService) {
        this.mappingService = mappingService;
    }

    @PostMapping("/rules")
    public void updateRules(@RequestBody String rawRules) {
        System.out.println("Ontvangen regels: " + rawRules);
        mappingService.updateRules(rawRules);
    }

    @GetMapping("/rules")
    public String getRulesAsText() {
        StringBuilder sb = new StringBuilder();
        mappingService.getAllAliases().forEach((k, v) -> sb.append(k).append(" = ").append(v).append("\n"));
        return sb.toString();
    }
}