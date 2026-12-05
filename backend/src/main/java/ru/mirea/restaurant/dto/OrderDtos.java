package ru.mirea.restaurant.dto;
import jakarta.validation.constraints.*;
import ru.mirea.restaurant.domain.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

public final class OrderDtos {
    public record OrderRequest(
        @NotBlank @Size(max=100) String externalId,
        @NotNull UUID customerId,
        @Min(1) @Max(20) int tableNumber,
        @NotBlank @Size(max=500) String description,
        @NotNull @DecimalMin("0.01") @DecimalMax("99999999.99") @Digits(integer=8,fraction=2) BigDecimal total,
        @NotNull OrderStatus status, boolean vip,
        @Size(max=20) Set<@NotBlank @Size(max=50) String> tags,
        @PositiveOrZero Long version) { }
    public record OrderResponse(UUID id,Integer legacyId,String externalId,UUID customerId,String customerName,String customerPhone,
        int tableNumber,String description,BigDecimal total,OrderStatus status,boolean vip,Priority priority,
        Set<String> tags,boolean archived,LocalDateTime createdAt,LocalDateTime updatedAt,long version) { }
    public enum BulkAction { ARCHIVE, RESTORE, SET_STATUS, ADD_TAG, REMOVE_TAG }
    public record BulkRequest(@NotEmpty @Size(max=200) Set<UUID> ids, @NotNull BulkAction action,
        OrderStatus status,@Size(max=50) String tag,@NotNull Map<UUID,@PositiveOrZero Long> versions) { }
    public record BulkFailure(UUID id,String message) { }
    public record BulkResult(int requested,int succeeded,List<BulkFailure> failures) { }
}
