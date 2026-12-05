package ru.mirea.restaurant;
import org.junit.jupiter.api.Test;
import ru.mirea.restaurant.domain.*;
import ru.mirea.restaurant.service.OrderRules;
import ru.mirea.restaurant.error.BadRequestException;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class OrderRulesTest {
    @Test void priorityUsesVipAmountAndCompletion(){
        assertEquals(Priority.LOW,OrderRules.priority(OrderStatus.NEW,false,new BigDecimal("1499.99")));
        assertEquals(Priority.MEDIUM,OrderRules.priority(OrderStatus.NEW,false,new BigDecimal("1500")));
        assertEquals(Priority.HIGH,OrderRules.priority(OrderStatus.NEW,false,new BigDecimal("5000")));
        assertEquals(Priority.HIGH,OrderRules.priority(OrderStatus.NEW,true,BigDecimal.ONE));
        assertEquals(Priority.NONE,OrderRules.priority(OrderStatus.PAID,true,new BigDecimal("9000")));
    }
    @Test void transitionsPreserveKr1Rules(){
        OrderRules.transition(OrderStatus.NEW,OrderStatus.COOKING);OrderRules.transition(OrderStatus.COOKING,OrderStatus.CANCELLED);
        OrderRules.transition(OrderStatus.SERVED,OrderStatus.PAID);
        assertThrows(BadRequestException.class,()->OrderRules.transition(OrderStatus.NEW,OrderStatus.PAID));
        assertThrows(BadRequestException.class,()->OrderRules.transition(OrderStatus.PAID,OrderStatus.NEW));
        assertThrows(BadRequestException.class,()->OrderRules.transition(OrderStatus.SERVED,OrderStatus.CANCELLED));
    }
    @Test void tagsAreNormalizedAndLimited(){
        assertEquals(Set.of("обед"),OrderRules.tags(Set.of(" ОБЕД ","обед")));
        assertThrows(BadRequestException.class,()->OrderRules.tags(Set.of(" ")));
        Set<String> many=new HashSet<>();for(int i=0;i<21;i++)many.add("tag"+i);
        assertThrows(BadRequestException.class,()->OrderRules.tags(many));
    }
}
