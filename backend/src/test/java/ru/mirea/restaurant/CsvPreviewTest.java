package ru.mirea.restaurant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import ru.mirea.restaurant.domain.*;
import ru.mirea.restaurant.repository.CustomerRepository;
import ru.mirea.restaurant.security.CurrentUserService;
import ru.mirea.restaurant.service.CsvOrderService;
import ru.mirea.restaurant.dto.ImportDtos.Mode;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Регрессия: ошибочная строка не должна откатывать весь предпросмотр. */
@SpringBootTest(properties={"app.demo-data=false","app.bootstrap.email=","app.bootstrap.password=",
    "spring.datasource.url=jdbc:h2:mem:csvpreview;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"})
@ActiveProfiles("test")
class CsvPreviewTest {
    @Autowired CsvOrderService csv;
    @Autowired CustomerRepository customers;
    @MockBean CurrentUserService current;
    @Test void mixedFileReportsRowsWithoutUnexpectedRollback(){
        // Это объект-заглушка в памяти unit-test, а не учётная запись работающего сервера.
        when(current.requireEntity()).thenReturn(new UserAccount(UUID.randomUUID(),"mock@example.org","Mock","unused",Set.of(Role.VIEWER)));
        customers.saveAndFlush(new Customer("Клиент CSV","+79000000999"));
        String text="externalId;customerPhone;tableNumber;description;total;status;vip;tags;version\n"
            +"CSV-1;+79000000999;1;Чай;100;NEW;false;обед;\n"
            +"CSV-2;+79000000999;21;Чай;-1;NEW;false;;\n";
        var file=new MockMultipartFile("file","orders.csv","text/csv",text.getBytes(StandardCharsets.UTF_8));
        var preview=csv.preview(file,Mode.CREATE_ONLY);
        assertEquals(2,preview.totalRows());assertEquals(1,preview.validRows());assertEquals(1,preview.invalidRows());
    }
}
