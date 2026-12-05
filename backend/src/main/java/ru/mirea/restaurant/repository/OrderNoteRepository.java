package ru.mirea.restaurant.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.restaurant.domain.OrderNote;
import java.util.*;
public interface OrderNoteRepository extends JpaRepository<OrderNote,UUID> {
    List<OrderNote> findByOrderIdOrderByPinnedDescCreatedAtDesc(UUID orderId);
    void deleteByOrderId(UUID orderId);
}
