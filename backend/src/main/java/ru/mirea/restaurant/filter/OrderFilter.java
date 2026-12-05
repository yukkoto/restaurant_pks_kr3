package ru.mirea.restaurant.filter;
import jakarta.validation.constraints.*;
import ru.mirea.restaurant.domain.*;
import java.math.BigDecimal;
import java.util.UUID;

public record OrderFilter(@Size(max=200) String q,UUID customerId,OrderStatus status,Boolean vip,Priority priority,
    @Size(max=50) String tag,@Pattern(regexp="ACTIVE|ARCHIVED|ALL") String archive,
    @DecimalMin("0") @DecimalMax("99999999.99") BigDecimal total,
    @Pattern(regexp="EQ|GT|GTE|LT|LTE") String totalOp) { }
