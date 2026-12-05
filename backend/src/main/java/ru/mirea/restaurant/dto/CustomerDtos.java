package ru.mirea.restaurant.dto;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.UUID;

public final class CustomerDtos {
    public record CustomerRequest(@NotBlank @Size(max=100) String name,
        @NotBlank @Pattern(regexp="^\\+7[0-9]{10}$",message="Телефон: +7 и 10 цифр") String phone,
        boolean active, @PositiveOrZero Long version) { }
    public record CustomerResponse(UUID id,Integer legacyId,String name,String phone,boolean active,
        LocalDateTime createdAt,LocalDateTime updatedAt,long version) { }
}
