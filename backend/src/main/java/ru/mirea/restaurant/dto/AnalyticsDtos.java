package ru.mirea.restaurant.dto;
import java.math.BigDecimal;
import java.util.Map;
public record AnalyticsDtos(long total,long active,long archived,long vip,BigDecimal averageTotal,BigDecimal paidRevenue,
    Map<String,Long> byCustomer,Map<String,Long> byStatus,Map<String,Long> byPriority) { }
