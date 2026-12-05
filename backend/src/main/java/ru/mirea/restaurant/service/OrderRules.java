package ru.mirea.restaurant.service;
import ru.mirea.restaurant.domain.*;
import ru.mirea.restaurant.error.BadRequestException;
import java.math.BigDecimal;
import java.util.*;

/** Чистые бизнес-правила удобно объяснять и проверять отдельно от HTTP и БД. */
public final class OrderRules {
    private OrderRules() { }
    public static Priority priority(OrderStatus status,boolean vip,BigDecimal total) {
        if(status==OrderStatus.PAID || status==OrderStatus.CANCELLED) return Priority.NONE;
        if(vip || total.compareTo(new BigDecimal("5000"))>=0) return Priority.HIGH;
        return total.compareTo(new BigDecimal("1500"))>=0 ? Priority.MEDIUM : Priority.LOW;
    }
    public static void transition(OrderStatus from,OrderStatus to) {
        if(from==to) return;
        boolean allowed=switch(from) {
            case NEW -> to==OrderStatus.COOKING || to==OrderStatus.CANCELLED;
            case COOKING -> to==OrderStatus.SERVED || to==OrderStatus.CANCELLED;
            case SERVED -> to==OrderStatus.PAID;
            default -> false;
        };
        if(!allowed) throw new BadRequestException("Допустимый путь: Новый → Готовится → Подан → Оплачен; отмена только до подачи");
    }
    public static Set<String> tags(Set<String> values) {
        Set<String> result=new TreeSet<>();
        if(values!=null) for(String value:values) {
            if(value==null || value.isBlank() || value.trim().length()>50) throw new BadRequestException("Тег: от 1 до 50 символов");
            result.add(value.trim().toLowerCase(Locale.ROOT));
        }
        if(result.size()>20) throw new BadRequestException("Не более 20 тегов");
        return result;
    }
}
