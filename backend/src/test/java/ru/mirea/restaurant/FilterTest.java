package ru.mirea.restaurant;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import ru.mirea.restaurant.repository.*;
import ru.mirea.restaurant.domain.*;
import ru.mirea.restaurant.filter.*;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest @ActiveProfiles("test")
class FilterTest {
    @Autowired CustomerRepository customers;
    @Autowired OrderRepository orders;
    @BeforeEach void prepare(){
        Customer c=customers.saveAndFlush(new Customer("Анна","+79000000001"));
        RestaurantOrder o=new RestaurantOrder("TEST-1");o.setCustomer(c);o.setTableNumber(1);o.setDescription("Суп");o.setTotal(new BigDecimal("1500"));o.setVip(true);o.setPriority(Priority.HIGH);o.setTags(Set.of("обед"));orders.saveAndFlush(o);
    }
    @Test void combinesSearchStatusVipPriorityTagAndAmount(){
        var f=new OrderFilter("АННА",null,OrderStatus.NEW,true,Priority.HIGH,"обед","ACTIVE",new BigDecimal("1000"),"GT");
        assertEquals(1,orders.findAll(OrderSpecifications.from(f)).size());
    }
    @Test void treatsSqlAndWildcardInputAsText(){
        for(String q:List.of("' OR 1=1 --","%","_"))assertEquals(0,orders.findAll(OrderSpecifications.from(new OrderFilter(q,null,null,null,null,null,null,null,null))).size());
    }
}
