package ru.mirea.restaurant.web;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Component;
import ru.mirea.restaurant.error.BadRequestException;
import java.util.*;

@Component
public class PageableFactory {
    public Pageable orders(int p,int s,String sort) { return create(p,s,sort,Map.of("createdAt","createdAt","updatedAt","updatedAt","total","total","externalId","externalId","status","status","tableNumber","tableNumber")); }
    public Pageable users(int p,int s,String sort) { return create(p,s,sort,Map.of("email","email","name","displayName","created","createdAt","updated","updatedAt")); }
    public Pageable audit(int p,int s,String sort) { return create(p,s,sort,Map.of("occurred","occurredAt","actor","actorEmail","event","eventType")); }
    private Pageable create(int page,int size,String sort,Map<String,String> fields) {
        if(page<0 || size<1 || size>100) throw new BadRequestException("page >= 0; size от 1 до 100");
        String[] parts = sort.split(",",-1);
        if(parts.length != 2 || !fields.containsKey(parts[0]) || !Set.of("asc","desc").contains(parts[1])) throw new BadRequestException("Недопустимая сортировка");
        return PageRequest.of(page,size,Sort.by(Sort.Direction.fromString(parts[1]),fields.get(parts[0])).and(Sort.by("id")));
    }
}
