package ru.mirea.restaurant.filter;
import org.springframework.data.jpa.domain.Specification;
import ru.mirea.restaurant.domain.RestaurantOrder;
import ru.mirea.restaurant.error.BadRequestException;
import jakarta.persistence.criteria.Predicate;
import java.util.*;

public final class OrderSpecifications {
    private OrderSpecifications() { }
    public static Specification<RestaurantOrder> from(OrderFilter f) {
        if((f.total()==null)!=(f.totalOp()==null))throw new BadRequestException("Укажите total вместе с totalOp");
        return (root,query,cb) -> {
            List<Predicate> p=new ArrayList<>();
            String archive=f.archive()==null?"ACTIVE":f.archive();
            if(!archive.equals("ALL"))p.add(cb.equal(root.get("archived"),archive.equals("ARCHIVED")));
            if(f.q()!=null && !f.q().isBlank()) {
                String like="%"+escape(f.q().trim().toLowerCase(Locale.ROOT))+"%";
                var customer=root.join("customer");
                p.add(cb.or(cb.like(cb.lower(root.get("description")),like,'\\'),cb.like(cb.lower(root.get("externalId")),like,'\\'),
                    cb.like(cb.lower(customer.get("name")),like,'\\'),cb.like(customer.get("phone"),like,'\\')));
            }
            if(f.customerId()!=null)p.add(cb.equal(root.get("customer").get("id"),f.customerId()));
            if(f.status()!=null)p.add(cb.equal(root.get("status"),f.status()));
            if(f.vip()!=null)p.add(cb.equal(root.get("vip"),f.vip()));
            if(f.priority()!=null)p.add(cb.equal(root.get("priority"),f.priority()));
            if(f.tag()!=null && !f.tag().isBlank())p.add(cb.isMember(f.tag().trim().toLowerCase(Locale.ROOT),root.get("tags")));
            if(f.total()!=null) p.add(switch(f.totalOp()) {
                case "GT" -> cb.greaterThan(root.get("total"),f.total());
                case "GTE" -> cb.greaterThanOrEqualTo(root.get("total"),f.total());
                case "LT" -> cb.lessThan(root.get("total"),f.total());
                case "LTE" -> cb.lessThanOrEqualTo(root.get("total"),f.total());
                default -> cb.equal(root.get("total"),f.total());
            });
            return cb.and(p.toArray(Predicate[]::new));
        };
    }
    private static String escape(String s){return s.replace("\\","\\\\").replace("%","\\%").replace("_","\\_");}
}
