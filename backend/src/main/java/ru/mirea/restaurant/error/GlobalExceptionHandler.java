package ru.mirea.restaurant.error;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.*;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import ru.mirea.restaurant.dto.ApiError;
import java.time.Instant;
import java.util.*;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    @ExceptionHandler(NotFoundException.class) ResponseEntity<ApiError> missing(NotFoundException e,HttpServletRequest r) { return answer(404,e.getMessage(),r,Map.of()); }
    @ExceptionHandler(NoResourceFoundException.class) ResponseEntity<ApiError> resource(Exception e,HttpServletRequest r) { return answer(404,"Ресурс не найден",r,Map.of()); }
    @ExceptionHandler({ConflictException.class, OptimisticLockingFailureException.class, jakarta.persistence.OptimisticLockException.class})
    ResponseEntity<ApiError> conflict(Exception e,HttpServletRequest r) { return answer(409,e instanceof ConflictException ? e.getMessage() : "Запись уже изменена. Обновите данные",r,Map.of()); }
    @ExceptionHandler({BadRequestException.class,ConstraintViolationException.class}) ResponseEntity<ApiError> bad(Exception e,HttpServletRequest r) { return answer(400,e.getMessage(),r,Map.of()); }
    @ExceptionHandler({MethodArgumentTypeMismatchException.class,HttpMessageNotReadableException.class,MissingServletRequestParameterException.class})
    ResponseEntity<ApiError> malformed(Exception e,HttpServletRequest r) { return answer(400,"Проверьте формат и обязательные параметры запроса",r,Map.of()); }
    @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<ApiError> validation(MethodArgumentNotValidException e,HttpServletRequest r) {
        Map<String,String> fields = new LinkedHashMap<>(); e.getBindingResult().getFieldErrors().forEach(x -> fields.putIfAbsent(x.getField(),x.getDefaultMessage()));
        return answer(400,"Проверьте заполнение полей",r,fields);
    }
    @ExceptionHandler(AuthenticationFailedException.class) ResponseEntity<ApiError> login(Exception e,HttpServletRequest r) { return answer(401,"Неверные реквизиты, блокировка или истёкшая сессия",r,Map.of()); }
    @ExceptionHandler(AccessDeniedException.class) ResponseEntity<ApiError> forbidden(Exception e,HttpServletRequest r) { return answer(403,"Недостаточно прав",r,Map.of()); }
    @ExceptionHandler(DataIntegrityViolationException.class) ResponseEntity<ApiError> integrity(Exception e,HttpServletRequest r) { return answer(409,"Конфликт: повторный номер, телефон или нарушение связи",r,Map.of()); }
    @ExceptionHandler(MaxUploadSizeExceededException.class) ResponseEntity<ApiError> large(Exception e,HttpServletRequest r) { return answer(413,"Файл больше 2 МБ",r,Map.of()); }
    @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class) ResponseEntity<ApiError> method(Exception e,HttpServletRequest r) { return answer(405,"Метод не поддерживается",r,Map.of()); }
    @ExceptionHandler(Exception.class) ResponseEntity<ApiError> unexpected(Exception e,HttpServletRequest r) {
        log.error("Ошибка запроса {}",MDC.get("correlationId"),e); return answer(500,"Ошибка сервера. Сообщите correlation ID",r,Map.of());
    }
    private ResponseEntity<ApiError> answer(int status,String message,HttpServletRequest r,Map<String,String> fields) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(new ApiError(Instant.now(),status,HttpStatus.valueOf(status).name(),message,r.getRequestURI(),MDC.get("correlationId"),fields));
    }
}
