package ru.mirea.restaurant.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.web.cors.*;
import ru.mirea.restaurant.security.*;
import ru.mirea.restaurant.dto.ApiError;
import java.time.Instant;
import java.util.*;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }
    @Bean public SecurityFilterChain chain(HttpSecurity http, JwtAuthenticationFilter jwt,
            PasswordChangeRequiredFilter password, ObjectMapper json) throws Exception {
        http.csrf(c -> c.disable()).cors(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/", "/index.html", "/app.js", "/styles.css", "/favicon.svg", "/error", "/actuator/health/**").permitAll()
                .requestMatchers("/api/auth/login", "/api/auth/refresh", "/api/auth/logout").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers(org.springframework.http.HttpMethod.POST,"/api/customers","/api/customers/**").hasRole("ADMIN")
                .requestMatchers(org.springframework.http.HttpMethod.PUT,"/api/customers/**").hasRole("ADMIN")
                .requestMatchers(org.springframework.http.HttpMethod.DELETE,"/api/orders/*/permanent").hasRole("ADMIN")
                .requestMatchers(org.springframework.http.HttpMethod.POST,"/api/orders","/api/orders/**").hasAnyRole("ADMIN","EDITOR")
                .requestMatchers(org.springframework.http.HttpMethod.PUT,"/api/orders/**").hasAnyRole("ADMIN","EDITOR")
                .requestMatchers(org.springframework.http.HttpMethod.DELETE,"/api/orders/**").hasAnyRole("ADMIN","EDITOR")
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/actuator/**").hasRole("ADMIN")
                .requestMatchers("/api/**").authenticated().anyRequest().permitAll())
            .exceptionHandling(e -> e
                .authenticationEntryPoint((q,r,x) -> {
                    r.setStatus(401); r.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    json.writeValue(r.getOutputStream(), new ApiError(Instant.now(),401,"UNAUTHORIZED","Требуется вход",q.getRequestURI(),r.getHeader("X-Correlation-ID"),Map.of()));
                })
                .accessDeniedHandler((q,r,x) -> {
                    r.setStatus(403); r.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    json.writeValue(r.getOutputStream(), new ApiError(Instant.now(),403,"FORBIDDEN","Недостаточно прав",q.getRequestURI(),r.getHeader("X-Correlation-ID"),Map.of()));
                }))
            .headers(h -> h.contentSecurityPolicy(c -> c.policyDirectives("default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; connect-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'")))
            .addFilterBefore(jwt, UsernamePasswordAuthenticationFilter.class)
            .addFilterAfter(password, JwtAuthenticationFilter.class);
        return http.build();
    }
    // Эти фильтры уже включены в SecurityFilterChain; не регистрируем их повторно как servlet filters.
    @Bean public FilterRegistrationBean<JwtAuthenticationFilter> jwtRegistration(JwtAuthenticationFilter f) {
        var registration = new FilterRegistrationBean<>(f); registration.setEnabled(false); return registration;
    }
    @Bean public FilterRegistrationBean<PasswordChangeRequiredFilter> passwordRegistration(PasswordChangeRequiredFilter f) {
        var registration = new FilterRegistrationBean<>(f); registration.setEnabled(false); return registration;
    }
    @Bean public CorsConfigurationSource cors(AppProperties p) {
        var c = new CorsConfiguration(); c.setAllowedOrigins(p.cors().asList());
        c.setAllowedMethods(List.of("GET","POST","PUT","DELETE","OPTIONS"));
        c.setAllowedHeaders(List.of("Authorization","Content-Type","X-Correlation-ID","X-Confirm-Delete"));
        c.setExposedHeaders(List.of("X-Correlation-ID","Content-Disposition")); c.setAllowCredentials(true);
        var source = new UrlBasedCorsConfigurationSource(); source.registerCorsConfiguration("/**",c); return source;
    }
}
