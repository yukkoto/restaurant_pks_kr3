package ru.mirea.restaurant.service;
import org.springframework.stereotype.Service;
import ru.mirea.restaurant.dto.OrderDtos.*;
import ru.mirea.restaurant.error.*;
import java.util.*;

@Service
public class BulkService {
    private final OrderService orders;
    public BulkService(OrderService orders){this.orders=orders;}
    public BulkResult apply(BulkRequest request){
        List<BulkFailure> failures=new ArrayList<>();int succeeded=0;
        for(UUID id:request.ids())try{orders.bulkOne(id,request.versions().get(id),request);succeeded++;}
        catch(RuntimeException e){failures.add(new BulkFailure(id,safe(e)));}
        return new BulkResult(request.ids().size(),succeeded,List.copyOf(failures));
    }
    public static String safe(RuntimeException e){return e instanceof BadRequestException || e instanceof ConflictException || e instanceof NotFoundException?e.getMessage():"Конфликт данных. Обновите запись и повторите";}
}
