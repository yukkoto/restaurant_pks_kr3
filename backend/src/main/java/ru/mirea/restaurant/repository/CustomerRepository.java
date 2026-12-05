package ru.mirea.restaurant.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.restaurant.domain.Customer;
import java.util.*;
public interface CustomerRepository extends JpaRepository<Customer,UUID> {
    List<Customer> findAllByOrderByNameAsc();
    boolean existsByPhoneAndIdNot(String phone,UUID id);
    Optional<Customer> findByPhone(String phone);
}
