package ru.mirea.restaurant.service;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.restaurant.repository.OrderRepository;
import ru.mirea.restaurant.dto.AnalyticsDtos;
import ru.mirea.restaurant.domain.*;
import java.math.*;
import java.util.*;

@Service
public class AnalyticsService {
    private final OrderRepository orders;
    public AnalyticsService(OrderRepository orders){this.orders=orders;}
    @Transactional(readOnly=true) public AnalyticsDtos summary(){
        var all=orders.findAll();long archived=0,vip=0;BigDecimal sum=BigDecimal.ZERO,revenue=BigDecimal.ZERO;
        Map<String,Long> customers=new TreeMap<>(),statuses=new LinkedHashMap<>(),priorities=new LinkedHashMap<>();
        for(OrderStatus s:OrderStatus.values())statuses.put(s.name(),0L);
        for(Priority p:Priority.values())priorities.put(p.name(),0L);
        for(var o:all){
            if(o.isArchived())archived++;if(o.isVip())vip++;sum=sum.add(o.getTotal());if(o.getStatus()==OrderStatus.PAID)revenue=revenue.add(o.getTotal());
            customers.merge(o.getCustomer().getName()+" • "+o.getCustomer().getPhone(),1L,Long::sum);statuses.merge(o.getStatus().name(),1L,Long::sum);priorities.merge(o.getPriority().name(),1L,Long::sum);
        }
        return new AnalyticsDtos(all.size(),all.size()-archived,archived,vip,all.isEmpty()?BigDecimal.ZERO:sum.divide(BigDecimal.valueOf(all.size()),2,RoundingMode.HALF_UP),revenue,customers,statuses,priorities);
    }
}
