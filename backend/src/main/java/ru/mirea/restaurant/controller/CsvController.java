package ru.mirea.restaurant.controller;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.access.prepost.PreAuthorize;
import ru.mirea.restaurant.dto.ImportDtos.*;
import ru.mirea.restaurant.filter.OrderFilter;
import ru.mirea.restaurant.service.CsvOrderService;

@RestController @RequestMapping("/api/orders")
public class CsvController {
    private final CsvOrderService csv;public CsvController(CsvOrderService csv){this.csv=csv;}
    @GetMapping("/export") public ResponseEntity<byte[]> export(@Valid @ModelAttribute OrderFilter filter){
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=orders.csv").contentType(MediaType.parseMediaType("text/csv;charset=UTF-8")).body(csv.export(filter));
    }
    @PostMapping(value="/import/preview",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @PreAuthorize("hasAnyRole('ADMIN','EDITOR')")
    public Preview preview(@RequestParam MultipartFile file,@RequestParam(defaultValue="CREATE_ONLY") Mode mode){return csv.preview(file,mode);}
    @PostMapping("/import/apply") @PreAuthorize("hasAnyRole('ADMIN','EDITOR')")
    public Result apply(@Valid @RequestBody ApplyRequest request){return csv.apply(request.previewId());}
}
