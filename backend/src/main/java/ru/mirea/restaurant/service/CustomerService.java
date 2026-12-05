package ru.mirea.restaurant.service;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.restaurant.domain.Customer;
import ru.mirea.restaurant.dto.CustomerDtos.*;
import ru.mirea.restaurant.repository.CustomerRepository;
import ru.mirea.restaurant.error.*;
import java.util.*;

@Service
public class CustomerService {
    private final CustomerRepository customers;
    private final AuditService audit;
    private final EntityManager em;
    public CustomerService(CustomerRepository customers,AuditService audit,EntityManager em){this.customers=customers;this.audit=audit;this.em=em;}
    @Transactional(readOnly=true) public List<CustomerResponse> list(){return customers.findAllByOrderByNameAsc().stream().map(CustomerService::dto).toList();}
    @Transactional public CustomerResponse create(CustomerRequest r) {
        checkPhone(r.phone(),new UUID(0,0));
        Customer c=customers.saveAndFlush(new Customer(r.name().trim(),r.phone())); c.setActive(r.active()); customers.flush(); em.refresh(c);
        audit.record("CUSTOMER_CREATED","CUSTOMER",c.getId(),"Добавлен клиент",Map.of()); return dto(c);
    }
    @Transactional public CustomerResponse update(UUID id,CustomerRequest r) {
        Customer c=require(id); version(r.version(),c.getVersion()); checkPhone(r.phone(),id);
        c.setName(r.name().trim());c.setPhone(r.phone());c.setActive(r.active());customers.flush();
        audit.record("CUSTOMER_UPDATED","CUSTOMER",id,"Изменён клиент",Map.of("active",c.isActive()));return dto(c);
    }
    public Customer require(UUID id){return customers.findById(id).orElseThrow(()->new NotFoundException("Клиент не найден"));}
    private void checkPhone(String phone,UUID id){if(customers.existsByPhoneAndIdNot(phone,id))throw new ConflictException("Телефон уже используется");}
    public static void version(Long requested,long actual){if(requested==null)throw new BadRequestException("Для изменения требуется version");if(requested!=actual)throw new ConflictException("Запись уже изменена. Обновите данные");}
    public static CustomerResponse dto(Customer c){return new CustomerResponse(c.getId(),c.getLegacyId(),c.getName(),c.getPhone(),c.isActive(),c.getCreatedAt(),c.getUpdatedAt(),c.getVersion());}
}
