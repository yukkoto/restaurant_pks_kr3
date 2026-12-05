package ru.mirea.restaurant.repository;
import org.springframework.data.jpa.repository.*;
import ru.mirea.restaurant.domain.RestaurantOrder;
import java.util.*;
public interface OrderRepository extends JpaRepository<RestaurantOrder,UUID>,JpaSpecificationExecutor<RestaurantOrder> {
    Optional<RestaurantOrder> findByExternalIdIgnoreCase(String externalId);
    boolean existsByExternalIdIgnoreCaseAndIdNot(String code,UUID id);
}
