package ru.mirea.restaurant.service;

import jakarta.persistence.EntityManager;
import jakarta.validation.Validator;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.security.access.AccessDeniedException;
import ru.mirea.restaurant.domain.*;
import ru.mirea.restaurant.dto.OrderDtos.*;
import ru.mirea.restaurant.filter.*;
import ru.mirea.restaurant.repository.*;
import ru.mirea.restaurant.config.AppProperties;
import ru.mirea.restaurant.error.*;
import java.util.*;

@Service
public class OrderService {
    private final OrderRepository orders;
    private final CustomerService customers;
    private final OrderNoteRepository notes;
    private final AuditService audit;
    private final AppProperties properties;
    private final EntityManager em;
    private final Validator validator;
    public OrderService(OrderRepository orders,CustomerService customers,OrderNoteRepository notes,AuditService audit,AppProperties properties,EntityManager em,Validator validator){
        this.orders=orders;this.customers=customers;this.notes=notes;this.audit=audit;this.properties=properties;this.em=em;this.validator=validator;
    }
    @Transactional(readOnly=true) public Page<OrderResponse> search(OrderFilter filter,Pageable page){return orders.findAll(OrderSpecifications.from(filter),page).map(OrderService::dto);}
    @Transactional(readOnly=true) public OrderResponse get(UUID id){return dto(require(id));}
    @Transactional public OrderResponse create(OrderRequest r){
        validate(r);
        if(r.status()!=OrderStatus.NEW)throw new BadRequestException("Новый заказ должен иметь статус NEW");
        RestaurantOrder o=new RestaurantOrder(r.externalId().trim());
        fill(o,r); o=orders.saveAndFlush(o);em.refresh(o);
        audit.record("ORDER_CREATED","ORDER",o.getId(),"Добавлен заказ "+o.getExternalId(),Map.of());return dto(o);
    }
    @Transactional public OrderResponse update(UUID id,OrderRequest r){
        validate(r);RestaurantOrder o=require(id);editable(o);CustomerService.version(r.version(),o.getVersion());
        if(o.getStatus()!=OrderStatus.NEW && (!o.getCustomer().getId().equals(r.customerId()) || o.getTableNumber()!=r.tableNumber()
            || !o.getDescription().equals(r.description().trim()) || o.getTotal().compareTo(r.total())!=0 || !o.getExternalId().equals(r.externalId().trim())))
            throw new BadRequestException("Клиента, стол, состав, сумму и номер можно менять только у нового заказа");
        OrderRules.transition(o.getStatus(),r.status());fill(o,r);orders.flush();
        audit.record("ORDER_UPDATED","ORDER",id,"Изменён заказ "+o.getExternalId(),Map.of("status",o.getStatus().name()));return dto(o);
    }
    @Transactional public OrderResponse archive(UUID id,Long version,boolean archived){
        RestaurantOrder o=require(id);CustomerService.version(version,o.getVersion());o.setArchived(archived);orders.flush();
        audit.record(archived?"ORDER_ARCHIVED":"ORDER_RESTORED","ORDER",id,archived?"Заказ перемещён в архив":"Заказ восстановлен",Map.of());return dto(o);
    }
    @Transactional public void permanent(UUID id,Long version,String confirmation){
        if(!properties.permanentDeleteEnabled())throw new AccessDeniedException("Окончательное удаление выключено настройкой");
        if(!"DELETE".equals(confirmation))throw new BadRequestException("Требуется подтверждение X-Confirm-Delete: DELETE");
        RestaurantOrder o=require(id);CustomerService.version(version,o.getVersion());
        if(!o.isArchived())throw new BadRequestException("Сначала переместите заказ в архив");
        if(o.getStatus()!=OrderStatus.NEW && o.getStatus()!=OrderStatus.CANCELLED)throw new BadRequestException("Физически удалить можно только новый или отменённый заказ");
        notes.deleteByOrderId(id);orders.delete(o);orders.flush();
        audit.record("ORDER_DELETED","ORDER",id,"Заказ удалён окончательно",Map.of());
    }
    // Вызывается из другого Spring-компонента: каждый UUID имеет отдельную транзакцию.
    @Transactional(propagation=Propagation.REQUIRES_NEW) public void bulkOne(UUID id,Long version,BulkRequest r){
        RestaurantOrder o=require(id);CustomerService.version(version,o.getVersion());
        switch(r.action()) {
            case ARCHIVE -> o.setArchived(true);
            case RESTORE -> o.setArchived(false);
            case SET_STATUS -> {editable(o);if(r.status()==null)throw new BadRequestException("Выберите статус");OrderRules.transition(o.getStatus(),r.status());o.setStatus(r.status());}
            case ADD_TAG,REMOVE_TAG -> {
                editable(o);Set<String> tags=new LinkedHashSet<>(o.getTags());
                if(r.tag()==null || r.tag().isBlank())throw new BadRequestException("Введите тег");
                String tag=OrderRules.tags(Set.of(r.tag())).iterator().next();
                if(r.action()==BulkAction.ADD_TAG)tags.add(tag);else tags.remove(tag);o.setTags(OrderRules.tags(tags));
            }
        }
        o.setPriority(OrderRules.priority(o.getStatus(),o.isVip(),o.getTotal()));orders.flush();
        audit.record("ORDER_BULK_"+r.action(),"ORDER",id,"Массовое действие с заказом",Map.of());
    }
    @Transactional(propagation=Propagation.REQUIRES_NEW) public boolean importOne(OrderRequest request,boolean updateExisting){
        RestaurantOrder existing=orders.findByExternalIdIgnoreCase(request.externalId().trim()).orElse(null);
        if(existing==null){create(request);return true;}
        if(!updateExisting)throw new ConflictException("Номер заказа уже существует");
        update(existing.getId(),request);return false;
    }
    // Предпросмотр проверяет те же бизнес-правила, но не выполняет записи.
    @Transactional(readOnly=true,noRollbackFor={BadRequestException.class,ConflictException.class,NotFoundException.class}) public OrderRequest checkImport(OrderRequest r,boolean update){
        validate(r);RestaurantOrder old=orders.findByExternalIdIgnoreCase(r.externalId().trim()).orElse(null);
        if(old!=null && !update)throw new ConflictException("Номер заказа уже существует");
        if(old!=null) {
            editable(old);CustomerService.version(r.version(),old.getVersion());
            if(old.getStatus()!=OrderStatus.NEW && (!old.getCustomer().getId().equals(r.customerId()) || old.getTableNumber()!=r.tableNumber()
                || !old.getDescription().equals(r.description().trim()) || old.getTotal().compareTo(r.total())!=0 || !old.getExternalId().equals(r.externalId().trim())))
                throw new BadRequestException("Состав завершённого или обслуживаемого заказа менять нельзя");
            OrderRules.transition(old.getStatus(),r.status());
        } else if(r.status()!=OrderStatus.NEW)throw new BadRequestException("Новые заказы импортируются только со статусом NEW");
        Customer c=customers.require(r.customerId());
        if(!c.isActive() && (old==null || !old.getCustomer().getId().equals(c.getId())))throw new BadRequestException("Клиент отключён");
        OrderRules.tags(r.tags());return r;
    }
    private void fill(RestaurantOrder o,OrderRequest r){
        if(orders.existsByExternalIdIgnoreCaseAndIdNot(r.externalId().trim(),o.getId()))throw new ConflictException("Номер заказа уже используется");
        Customer c=customers.require(r.customerId());
        if(!c.isActive() && (o.getCustomer()==null || !o.getCustomer().getId().equals(c.getId())))throw new BadRequestException("Нельзя назначить отключённого клиента");
        o.setExternalId(r.externalId().trim());o.setCustomer(c);o.setTableNumber(r.tableNumber());o.setDescription(r.description().trim());
        o.setTotal(r.total());o.setStatus(r.status());o.setVip(r.vip());o.setTags(OrderRules.tags(r.tags()));o.setPriority(OrderRules.priority(r.status(),r.vip(),r.total()));
    }
    private void validate(OrderRequest r){var errors=validator.validate(r);if(!errors.isEmpty())throw new BadRequestException(errors.iterator().next().getPropertyPath()+": "+errors.iterator().next().getMessage());}
    private void editable(RestaurantOrder o){if(o.isArchived())throw new BadRequestException("Сначала восстановите заказ из архива");}
    public RestaurantOrder require(UUID id){return orders.findById(id).orElseThrow(()->new NotFoundException("Заказ не найден"));}
    public static OrderResponse dto(RestaurantOrder o){return new OrderResponse(o.getId(),o.getLegacyId(),o.getExternalId(),o.getCustomer().getId(),o.getCustomer().getName(),o.getCustomer().getPhone(),o.getTableNumber(),o.getDescription(),o.getTotal(),o.getStatus(),o.isVip(),o.getPriority(),Set.copyOf(o.getTags()),o.isArchived(),o.getCreatedAt(),o.getUpdatedAt(),o.getVersion());}
}
