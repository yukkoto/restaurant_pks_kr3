package ru.mirea.restaurant.service;

import org.apache.commons.csv.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import ru.mirea.restaurant.dto.ImportDtos.*;
import ru.mirea.restaurant.dto.OrderDtos.*;
import ru.mirea.restaurant.domain.*;
import ru.mirea.restaurant.repository.*;
import ru.mirea.restaurant.security.CurrentUserService;
import ru.mirea.restaurant.filter.*;
import ru.mirea.restaurant.error.*;
import ru.mirea.restaurant.config.AppProperties;
import java.io.*;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CsvOrderService {
    private static final String[] HEADERS={"externalId","customerPhone","tableNumber","description","total","status","vip","tags","version"};
    private final OrderService orders;private final OrderRepository repository;private final CustomerRepository customers;
    private final CurrentUserService current;private final AppProperties properties;
    private final Map<UUID,Draft> drafts=new ConcurrentHashMap<>();
    private record Row(long number,OrderRequest request) { }
    private record Draft(UUID actor,Instant expires,Mode mode,int total,List<Row> rows,List<RowIssue> issues) { }
    public CsvOrderService(OrderService orders,OrderRepository repository,CustomerRepository customers,CurrentUserService current,AppProperties properties){
        this.orders=orders;this.repository=repository;this.customers=customers;this.current=current;this.properties=properties;
    }
    @Transactional(readOnly=true) public Preview preview(MultipartFile file,Mode mode){
        if(file==null || file.isEmpty() || file.getSize()>2*1024*1024)throw new BadRequestException("Выберите CSV до 2 МБ");
        UUID actor=current.requireEntity().getId();Mode selected=mode==null?Mode.CREATE_ONLY:mode;
        List<Row> rows=new ArrayList<>();List<RowIssue> issues=new ArrayList<>();Set<String> codes=new HashSet<>();int total=0;
        try {
            String text=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(file.getBytes())).toString();
            if(text.startsWith("\uFEFF"))text=text.substring(1);
            CSVFormat format=CSVFormat.DEFAULT.builder().setDelimiter(';').setHeader().setSkipHeaderRecord(true).setIgnoreEmptyLines(true).setTrim(true).get();
            try(CSVParser csv=CSVParser.parse(text,format)){
                for(String header:HEADERS)if(!csv.getHeaderMap().containsKey(header))throw new BadRequestException("Отсутствует колонка "+header);
                for(CSVRecord record:csv){
                    total++;if(total>properties.importLimits().maxRows())throw new BadRequestException("Не более "+properties.importLimits().maxRows()+" строк");
                    long line=record.getRecordNumber()+1;
                    try {
                        String code=value(record,"externalId");if(code.isBlank())throw new BadRequestException("Не заполнен номер заказа");
                        if(!codes.add(code.toLowerCase(Locale.ROOT)))throw new BadRequestException("Повторный номер внутри файла");
                        String phone=value(record,"customerPhone");
                        Customer customer=customers.findByPhone(phone).orElseThrow(()->new BadRequestException("Не найден клиент с телефоном "+phone));
                        Set<String> tags=new LinkedHashSet<>();for(String tag:value(record,"tags").split("\\|"))if(!tag.isBlank())tags.add(tag);
                        String version=value(record,"version");
                        String flag=value(record,"vip").toLowerCase(Locale.ROOT);
                        if(!Set.of("true","false").contains(flag))throw new BadRequestException("vip должен быть true или false");
                        OrderRequest request=new OrderRequest(code,customer.getId(),Integer.parseInt(value(record,"tableNumber")),value(record,"description"),
                            new BigDecimal(value(record,"total").replace(',','.')),OrderStatus.valueOf(value(record,"status")),Boolean.parseBoolean(flag),tags,version.isEmpty()?null:Long.valueOf(version));
                        orders.checkImport(request,selected==Mode.UPDATE_BY_CODE);rows.add(new Row(line,request));
                    } catch(RuntimeException e){issues.add(new RowIssue(line,e instanceof IllegalArgumentException?"Проверьте число, статус и version":BulkService.safe(e)));}
                }
            }
        }catch(IOException|UncheckedIOException e){throw new BadRequestException("Не удалось прочитать CSV в UTF-8");}
        drafts.entrySet().removeIf(e->e.getValue().expires().isBefore(Instant.now()));
        if(drafts.size()>=100)throw new BadRequestException("Слишком много предпросмотров; повторите позже");
        UUID id=UUID.randomUUID();drafts.put(id,new Draft(actor,Instant.now().plusSeconds(600),selected,total,List.copyOf(rows),List.copyOf(issues)));
        return new Preview(id,total,rows.size(),issues.size(),List.copyOf(issues));
    }
    public Result apply(UUID id){
        Draft draft=drafts.get(id);UUID actor=current.requireEntity().getId();
        if(draft==null || draft.expires().isBefore(Instant.now()) || !draft.actor().equals(actor))throw new BadRequestException("Предпросмотр не найден или истёк. Снова проверьте файл");
        if(!drafts.remove(id,draft))throw new BadRequestException("Этот предпросмотр уже применён");
        int created=0,updated=0;List<RowIssue> issues=new ArrayList<>(draft.issues());
        for(Row row:draft.rows())try{
            boolean added=orders.importOne(row.request(),draft.mode()==Mode.UPDATE_BY_CODE);if(added)created++;else updated++;
        }catch(RuntimeException e){issues.add(new RowIssue(row.number(),BulkService.safe(e)));}
        return new Result(draft.total(),created,updated,issues.size(),List.copyOf(issues));
    }
    @Transactional(readOnly=true) public byte[] export(OrderFilter filter){
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try {
            bytes.write("\uFEFF".getBytes(StandardCharsets.UTF_8));
            try(var writer=new OutputStreamWriter(bytes,StandardCharsets.UTF_8);
                var csv=new CSVPrinter(writer,CSVFormat.DEFAULT.builder().setDelimiter(';').setHeader(HEADERS).get())){
                int page=0;
                while(true){
                    var batch=repository.findAll(OrderSpecifications.from(filter),PageRequest.of(page++,200,Sort.by("createdAt","id")));
                    for(RestaurantOrder o:batch){var d=OrderService.dto(o);csv.printRecord(safe(d.externalId()),safe(d.customerPhone()),d.tableNumber(),safe(d.description()),d.total().toPlainString(),d.status(),d.vip(),safe(String.join("|",new TreeSet<>(d.tags()))),d.version());}
                    if(batch.isLast())break;
                }
            }
        }catch(IOException e){throw new IllegalStateException("CSV write failed",e);}
        return bytes.toByteArray();
    }
    private static String value(CSVRecord r,String key){String value=r.get(key).trim();return value.startsWith("'") && value.length()>1 && "=+-@".indexOf(value.charAt(1))>=0?value.substring(1):value;}
    private static String safe(String s){String t=s.stripLeading();return !t.isEmpty() && "=+-@".indexOf(t.charAt(0))>=0?"'"+s:s;}
}
