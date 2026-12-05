package ru.mirea.restaurant.controller;
import org.springframework.web.bind.annotation.*;
import ru.mirea.restaurant.config.AppProperties;
import java.util.Map;
@RestController
public class SettingsController {
    private final AppProperties properties;public SettingsController(AppProperties properties){this.properties=properties;}
    @GetMapping("/api/settings") public Map<String,Boolean> settings(){return Map.of("permanentDeleteEnabled",properties.permanentDeleteEnabled());}
}
