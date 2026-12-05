package ru.mirea.restaurant.config;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;
import javax.sql.DataSource;

@Component @Order(100) @ConditionalOnProperty(name="app.demo-data",havingValue="true")
public class DemoData implements CommandLineRunner {
    private final JdbcTemplate jdbc;private final DataSource source;
    public DemoData(JdbcTemplate jdbc,DataSource source){this.jdbc=jdbc;this.source=source;}
    public void run(String...args){
        if(jdbc.queryForObject("SELECT count(*) FROM customers",Long.class)!=0 || jdbc.queryForObject("SELECT count(*) FROM restaurant_orders",Long.class)!=0)return;
        new ResourceDatabasePopulator(new ClassPathResource("demo/kr1-seed.sql")).execute(source);
        jdbc.update("UPDATE restaurant_orders SET priority=CASE WHEN status IN ('PAID','CANCELLED') THEN 'NONE' WHEN total>=5000 THEN 'HIGH' WHEN total>=1500 THEN 'MEDIUM' ELSE 'LOW' END");
    }
}
