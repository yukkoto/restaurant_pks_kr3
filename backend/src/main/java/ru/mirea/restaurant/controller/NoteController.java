package ru.mirea.restaurant.controller;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import ru.mirea.restaurant.dto.NoteDtos.*;
import ru.mirea.restaurant.service.NoteService;
import java.util.*;

@RestController @RequestMapping("/api/orders/{orderId}/notes")
public class NoteController {
    private final NoteService notes;public NoteController(NoteService notes){this.notes=notes;}
    @GetMapping public List<NoteResponse> list(@PathVariable UUID orderId){return notes.list(orderId);}
    @PostMapping @ResponseStatus(org.springframework.http.HttpStatus.CREATED) @PreAuthorize("hasAnyRole('ADMIN','EDITOR')")
    public NoteResponse create(@PathVariable UUID orderId,@Valid @RequestBody NoteRequest request){return notes.create(orderId,request);}
    @PutMapping("/{id}") @PreAuthorize("hasAnyRole('ADMIN','EDITOR')")
    public NoteResponse update(@PathVariable UUID orderId,@PathVariable UUID id,@Valid @RequestBody NoteRequest request){return notes.update(orderId,id,request);}
    @DeleteMapping("/{id}") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) @PreAuthorize("hasAnyRole('ADMIN','EDITOR')")
    public void delete(@PathVariable UUID orderId,@PathVariable UUID id){notes.delete(orderId,id);}
}
