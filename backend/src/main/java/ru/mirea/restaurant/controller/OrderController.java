package ru.mirea.restaurant.controller;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import ru.mirea.restaurant.dto.*;
import ru.mirea.restaurant.dto.OrderDtos.*;
import ru.mirea.restaurant.filter.OrderFilter;
import ru.mirea.restaurant.service.*;
import ru.mirea.restaurant.web.PageableFactory;
import java.util.UUID;

@RestController @RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orders;private final BulkService bulk;private final PageableFactory pages;
    public OrderController(OrderService orders,BulkService bulk,PageableFactory pages){this.orders=orders;this.bulk=bulk;this.pages=pages;}
    @GetMapping public PageResponse<OrderResponse> list(@Valid @ModelAttribute OrderFilter filter,@RequestParam(defaultValue="0") int page,
        @RequestParam(defaultValue="20") int size,@RequestParam(defaultValue="createdAt,desc") String sort){return PageResponse.from(orders.search(filter,pages.orders(page,size,sort)));}
    @GetMapping("/{id}") public OrderResponse get(@PathVariable UUID id){return orders.get(id);}
    @PostMapping @ResponseStatus(org.springframework.http.HttpStatus.CREATED) @PreAuthorize("hasAnyRole('ADMIN','EDITOR')")
    public OrderResponse create(@Valid @RequestBody OrderRequest request){return orders.create(request);}
    @PutMapping("/{id}") @PreAuthorize("hasAnyRole('ADMIN','EDITOR')")
    public OrderResponse update(@PathVariable UUID id,@Valid @RequestBody OrderRequest request){return orders.update(id,request);}
    @DeleteMapping("/{id}") @PreAuthorize("hasAnyRole('ADMIN','EDITOR')")
    public OrderResponse archive(@PathVariable UUID id,@RequestParam Long version){return orders.archive(id,version,true);}
    @PostMapping("/{id}/restore") @PreAuthorize("hasAnyRole('ADMIN','EDITOR')")
    public OrderResponse restore(@PathVariable UUID id,@RequestParam Long version){return orders.archive(id,version,false);}
    @DeleteMapping("/{id}/permanent") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) @PreAuthorize("hasRole('ADMIN')")
    public void permanent(@PathVariable UUID id,@RequestParam Long version,@RequestHeader(value="X-Confirm-Delete",required=false) String confirmation){orders.permanent(id,version,confirmation);}
    @PostMapping("/bulk") @PreAuthorize("hasAnyRole('ADMIN','EDITOR')")
    public BulkResult bulk(@Valid @RequestBody BulkRequest request){return bulk.apply(request);}
}
