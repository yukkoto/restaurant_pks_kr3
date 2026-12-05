package ru.mirea.restaurant;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
@SpringBootTest(properties={"app.demo-data=false","app.bootstrap.email=","app.bootstrap.password="})
@ActiveProfiles("test")
class ContextTest { @Test void contextLoads() { } }
