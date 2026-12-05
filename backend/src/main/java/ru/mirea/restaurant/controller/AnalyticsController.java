package ru.mirea.restaurant.controller;
import org.springframework.web.bind.annotation.*;
import ru.mirea.restaurant.dto.AnalyticsDtos;
import ru.mirea.restaurant.service.AnalyticsService;
@RestController @RequestMapping("/api/analytics")
public class AnalyticsController {
    private final AnalyticsService analytics;public AnalyticsController(AnalyticsService analytics){this.analytics=analytics;}
    @GetMapping("/summary") public AnalyticsDtos summary(){return analytics.summary();}
}
