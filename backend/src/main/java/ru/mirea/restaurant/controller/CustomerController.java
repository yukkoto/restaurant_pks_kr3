package ru.mirea.restaurant.controller;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import ru.mirea.restaurant.dto.CustomerDtos.*;
import ru.mirea.restaurant.service.CustomerService;
import java.util.*;

@RestController @RequestMapping("/api/customers")
public class CustomerController {
    private final CustomerService customers;
    public CustomerController(CustomerService customers){this.customers=customers;}
    @GetMapping public List<CustomerResponse> list(){return customers.list();}
    @PostMapping @ResponseStatus(org.springframework.http.HttpStatus.CREATED) @PreAuthorize("hasRole('ADMIN')")
    public CustomerResponse create(@Valid @RequestBody CustomerRequest request){return customers.create(request);}
    @PutMapping("/{id}") @PreAuthorize("hasRole('ADMIN')")
    public CustomerResponse update(@PathVariable UUID id,@Valid @RequestBody CustomerRequest request){return customers.update(id,request);}
}
