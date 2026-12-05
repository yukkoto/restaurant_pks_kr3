package ru.mirea.restaurant;
import org.junit.jupiter.api.Test;
import ru.mirea.restaurant.security.PasswordPolicy;
import ru.mirea.restaurant.web.PageableFactory;
import ru.mirea.restaurant.error.BadRequestException;
import static org.junit.jupiter.api.Assertions.*;
class SecurityAndPagingTest {
    @Test void passwordsNeedStrengthAndRespectBcryptBytes(){
        PasswordPolicy p=new PasswordPolicy();p.validate("GoodStudy1!abcdef","admin@example.org");
        for(String bad:new String[]{"short","onlylowercase12345!","ADMINlower12345!","Я".repeat(40)+"a1!"})
            assertThrows(BadRequestException.class,()->p.validate(bad,"admin@example.org"));
    }
    @Test void paginationAndSortHaveWhitelist(){
        PageableFactory p=new PageableFactory();assertEquals(20,p.orders(0,20,"total,desc").getPageSize());
        assertThrows(BadRequestException.class,()->p.orders(0,101,"total,asc"));
        assertThrows(BadRequestException.class,()->p.orders(-1,20,"total,asc"));
        assertThrows(BadRequestException.class,()->p.orders(0,20,"total;DROP TABLE,asc"));
        assertThrows(BadRequestException.class,()->p.orders(0,20,"total,unknown"));
    }
}
