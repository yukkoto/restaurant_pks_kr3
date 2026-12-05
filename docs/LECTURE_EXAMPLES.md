# Фрагменты лекции для КР №3

Текст извлечён из предоставленного PDF. Это справочная копия слайдов, не самостоятельный Java-проект. Нумерация строк/комментарии сохранены в извлечённом виде. Основной объясняющий конспект — 02_LECTURE_KR3.md.

## Слайд 240

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING BOOT
IoC и Dependency Injection
Spring Boot
КОНСТРУКТОРНОЕ ВНЕДРЕНИЕ
1 @Service // Регистрируем сервис Spring.
2 public final class RequestService { // Объявляем класс.
3     private final RequestRepository repository; // Объявляем поле класса.
4     private final NotificationSender notificationSender; // Объявляем поле класса.
5 
6     public RequestService( // Описываем шаг алгоритма.
7         RequestRepository repository, // Описываем шаг алгоритма.
8         NotificationSender notificationSender) { // Описываем шаг алгоритма.
9         this.repository = repository; // Сохраняем значение в поле.
10         this.notificationSender = notificationSender; // Сохраняем значение в поле.
11     } // Завершаем блок.
12 } // Завершаем блок.
IoC
Контейнер Spring управляет созданием и 
связыванием объектов.
DI
Зависимости передаются извне, а не создаются 
через new внутри сервиса.
Преимущество
Компонент проще заменить, протестировать и 
переиспользовать.
240
```

## Слайд 241

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING BOOT
Beans и стереотипы компонентов
Spring Boot
@Component
универсальный компонент
@Service
бизнес-логика и сценарии
@Repository доступ к данным и перевод 
исключений
@Controller MVC-контроллер, возвращает 
представление
@RestController
HTTP API, возвращает данные
@Configuration / 
@Bean явное создание и настройка 
объектов
Spring сканирует классы, создает beans и хранит их в ApplicationContext.
241
```

## Слайд 243

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING BOOT · 
Spring Boot: конфигурация application.properties
Spring Boot 243
РЕЗУЛЬТАТ ВЫПОЛНЕНИЯ
# application.properties ▶ ⋮
1
2
3
4
5
6
7
8
9
10
11
12
13
spring.application.name=student-manager ⟵ Задаем имя приложения.
spring.datasource.url=jdbc:postgresql://localhost: 5432/student_manager ⟵ Указываем адрес базы данных.
spring.datasource.username=postgres ⟵ Задаем пользователя БД.
spring.datasource.password=postgres ⟵ Задаем пароль БД.
spring.jpa.hibernate.ddl-auto=update ⟵ Настраиваем обновление схемы.
spring.jpa.open-in-view=false ⟵ Отключаем Open Session in View.
spring.jpa.show-sql=true ⟵ Включаем вывод SQL.
spring.jpa.properties.hibernate.format_sql=true ⟵ Форматируем SQL в журнале.
server.error.include-message=always ⟵ Добавляем сообщение ошибки в ответ.
spring.thymeleaf.cache=false ⟵ Отключаем кэш шаблонов.
```

## Слайд 244

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING BOOT · 
Точка входа StudentManagerApplication
Spring Boot 244
РЕЗУЛЬТАТ ВЫПОЛНЕНИЯ
J StudentManagerApplication.java ▶ ⋮
1
2
3
4
5
6
7
8
9
10
11
package com.example.studentmanager; // Объявляем пакет класса.
import org.springframework.boot.SpringApplication; // Подключаем необходимый тип.
import org.springframework.boot.autoconfigure.SpringBootApplication; // Подключаем необходимый тип.
@SpringBootApplication // Включаем автоконфигурацию Spring Boot.
public class StudentManagerApplication { // Объявляем класс.
public static void main(String[] args) { // Точка входа в программу.
SpringApplication.run(StudentManagerApplication.class, args); // Выполняем инструкцию.
} // Завершаем блок.
} // Завершаем блок.
```

## Слайд 245

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING BOOT
JPA-сущность и репозиторий
Spring Boot
ENTITY
1 @Entity // Объявляем JPA-сущность.
2 @Table(name = "service_request") // Связываем класс с таблицей.
3 public class ServiceRequestEntity { // Объявляем класс.
4     @Id // Помечаем первичный ключ.
5     @GeneratedValue(strategy = GenerationType.IDENTITY) // Настраиваем генерацию ID.
6     private Long id; // Объявляем поле класса.
7 
8     @Column(nullable = false, length = 200) // Настраиваем столбец таблицы.
9     private String title; // Объявляем поле класса.
10 
11     @Enumerated(EnumType.STRING) // Сохраняем enum как строку.
12     @Column(nullable = false) // Настраиваем столбец таблицы.
13     private RequestStatus status; // Объявляем поле класса.
14 
15     @Version // Включаем оптимистическую блокировку.
16     private long version; // Объявляем поле класса.
17 } // Завершаем блок.
REPOSITORY
1 public interface RequestRepository // Объявляем поле класса.
2 extends JpaRepository<ServiceRequestEntity, Long> { // Описываем шаг алгоритма.
3 
4     Page<ServiceRequestEntity> findByStatus( // Описываем шаг алгоритма.
5         RequestStatus status, // Описываем шаг алгоритма.
6         Pageable pageable // Описываем шаг алгоритма.
7     ); // Завершаем блок.
8 } // Завершаем блок.
Что дает Spring Data JPA
готовые CRUD-операции;
генерация запросов по имени метода;
Pageable и сортировка;
поддержка @Query для сложных выборок.
245
```

## Слайд 248

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING BOOT · 
Репозиторий StudentRepository
Spring Boot 248
РЕЗУЛЬТАТ ВЫПОЛНЕНИЯ
J StudentRepository.java ▶ ⋮
1
2
3
4
5
6
7
8
9
10
11
12
13
14
15
16
17
18
package com.example.studentmanager.student; // Объявляем пакет класса.
import org.springframework.data.jpa.repository.JpaRepository; // Подключаем необходимый тип.
import org.springframework.data.jpa.repository.Query; // Подключаем необходимый тип.
import org.springframework.data.repository.query.Param; // Подключаем необходимый тип.
import java.util.List; // Подключаем необходимый тип.
public interface StudentRepository extends JpaRepository<Student, Long> { // Интерфейс.
@Query("""
// Настраиваем поведение аннотацией.
select s from Student s // Описываем шаг алгоритма.
where lower(s.firstName) like lower(concat('%', :keyword, '%')) // Объявляем метод интерфейса.
or lower(s.lastName) like lower(concat('%', :keyword, '%')) // Объявляем метод интерфейса.
or lower(s.studentNumber) like lower(concat('%', :keyword, '%')) // Объявляем метод интерфейса.
order by s.lastName, s.firstName // Описываем шаг алгоритма.
""")
// Описываем шаг алгоритма.
List<Student> search(@Param("keyword") String keyword); // Объявляем метод интерфейса.
} // Завершаем блок.
```

## Слайд 249

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING BOOT
Сервисный слой и транзакции
Spring Boot
RequestService.java
1 @Service // Регистрируем сервис Spring.
2 @Transactional(readOnly = true) // Задаем границу транзакции.
3 public final class RequestService { // Объявляем класс.
4     private final RequestRepository repository; // Объявляем поле класса.
5 
6     public RequestService(RequestRepository repository) { // Объявляем конструктор.
7         this.repository = repository; // Сохраняем значение в поле.
8     } // Завершаем блок.
9 
10     @Transactional // Задаем границу транзакции.
11     public ServiceRequestEntity changeStatus( // Объявляем метод.
12         long id, RequestStatus newStatus) { // Создаем переменную или объект.
13         ServiceRequestEntity request = repository.findById(id) // Получаем данные из репозитория.
14             .orElseThrow(() -> new RequestNotFoundException(id)); // Выполняем инструкцию.
15         request.changeStatus(newStatus); // Выполняем инструкцию.
16         return request; // Возвращаем результат.
17     } // Завершаем блок.
18 } // Завершаем блок.
@Transactional
Spring открывает, фиксирует или откатывает 
транзакцию.
Dirty checking
Измененная сущность сохраняется при 
завершении транзакции.
Граница сценария
Транзакция должна охватывать бизнес-
операцию, а не один SQL-вызов.
249
```

## Слайд 257

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING MVC + THYMELEAF
Формы и серверная валидация
Spring MVC + Thymeleaf
RequestForm.java
1 public record RequestForm( // Объявляем метод.
2     @NotBlank // Проверяем непустое значение.
3     @Size(max = 200) // Ограничиваем длину значения.
4     String title, // Создаем переменную или объект.
5 
6     @NotNull // Запрещаем null.
7     Priority priority // Описываем шаг алгоритма.
8 ) {} // Описываем шаг алгоритма.
POST /requests
1 @PostMapping // Назначаем POST-маршрут.
2 public String create( // Объявляем метод.
3     @Valid @ModelAttribute("form") RequestForm form, // Запускаем валидацию объекта.
4     BindingResult errors) { // Описываем шаг алгоритма.
5     if (errors.hasErrors()) { // Проверяем условие.
6         return "requests/new"; // Возвращаем результат.
7     } // Завершаем блок.
8     service.create(form); // Выполняем инструкцию.
9     return "redirect:/requests"; // Возвращаем результат.
10 } // Завершаем блок.
Поток обработки формы
Браузер отправляет POST-запрос.
Spring связывает поля с RequestForm.
Bean Validation проверяет ограничения.
Ошибки возвращаются в тот же шаблон.
При успехе вызывается Service и выполняется redirect.
257
```

## Слайд 276

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING REST API · АВТОРСКАЯ ТЕОРИЯ
Spring REST API
HTTP-методы REST и связь с CRUD
Основные HTTP-методы в RESTfulAPI:
1. GET. Назначение: получить данные. Примеры: GET /students - получить список студентов, GET /students/5 - получить студента с id=
5. Связь с CRUD: Read.
2. POST. Назначение: создать новый ресурс или создать новую запись. Пример: POST /students.Связь с CRUD:Create.
3. PUT. Назначение: полностью обновит ресурс или запись. Пример: PUT /students/5 - полностью заменить данные студента с id=
5. Связь с CRUD: UPDATE. Важно. PUT обычно понимают как полное обновление объекта. То есть если у объекта было 10 полей, обычно 
передают весь объект целиком.
4. PATCH. Назначение: частично изменить ресурс. Пример: PATCH /students/5 - изменить только часть данных студента, например только 
фамилию. Связь с CRUD: UPDATE. Разница между PUT и PATCH: PUT - полная изменение объекта или строки, PATCH - частичное 
изменение объекта или строки.
5. DELETE. Назначение: удалить ресурс. Пример: DELETE /students/5 - удалить студента с id=
5. Связь с CRUD: DELETE.
Дополнительные HTTP-методы в RESTfulAPI:
6. HEAD. Назначение: получить только заголовки ответа, без тела.
7. OPTIONS. Назначение: узнать, какие методы поддерживает ресурс. Пример: сервер может ответить, что для /students/5 доступны 
методы GET, PUT, PATCH, DELETE.
8. TRACE. Назначение: диагностический метод для проверки прохождения запроса. На практике фактически не используется.
9. CONNECT. Назначение: установить туннель к серверу. На практике: нужен в основном для прокси-соединений и к обычным методам 
RESTful API почти не относится.
276
```

## Слайд 283

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING REST API
HTTP-методы и статусы ответа
Spring REST API
GET
без изменения состояния
Типичные статусы: 200 / 404
POST
создание ресурса
Типичные статусы: 201 / 400 / 409
PUT / PATCH
изменение ресурса
Типичные статусы: 200 / 204 / 400 / 404
DELETE
удаление ресурса
Типичные статусы: 204 / 404
Клиент должен понимать результат по статусу и структуре ответа, а не по тексту сообщения.
283
```

## Слайд 284

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING REST API
REST Controller
Spring REST API
RestRequestController.java
1 @RestController // Объявляем REST-контроллер.
2 @RequestMapping("/api/v1/requests") // Задаем базовый HTTP-маршрут.
3 public final class RestRequestController { // Объявляем класс.
4     private final RequestService service; // Объявляем поле класса.
5 
6     @GetMapping("/{id}") // Назначаем GET-маршрут.
7     public RequestResponse findById(@PathVariable long id) { // Объявляем метод.
8         return RequestMapper.toResponse(service.findById(id)); // Возвращаем результат.
9     } // Завершаем блок.
10 
11     @PostMapping // Назначаем POST-маршрут.
12     @ResponseStatus(HttpStatus.CREATED) // Настраиваем поведение аннотацией.
13     public RequestResponse create( // Объявляем метод.
14         @Valid @RequestBody CreateRequest request) { // Запускаем валидацию объекта.
15         return RequestMapper.toResponse(service.create(request)); // Возвращаем результат.
16     } // Завершаем блок.
17 } // Завершаем блок.
@RestController
Возвращает объект, который сериализуется 
в JSON.
@RequestBody
Преобразует JSON-запрос в DTO.
@ResponseStatus
Явно задает корректный HTTP-статус.
284
```

## Слайд 285

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING REST API · 
StudentApiController - часть 1: GET и POST
Spring REST API 285
РЕЗУЛЬТАТ ВЫПОЛНЕНИЯ
J StudentApiController.java ▶ ⋮
1
2
3
4
5
6
7
8
9
10
11
12
13
14
15
16
17
18
19
20
21
22
23
24
25
26
27
28
29
30
package com.example.studentmanager.api; // Объявляем пакет класса.
import com.example.studentmanager.student.Student; // Подключаем необходимый тип.
import com.example.studentmanager.student.StudentService; // Подключаем необходимый тип.
import jakarta.validation.Valid; // Подключаем необходимый тип.
import org.springframework.http.HttpStatus; // Подключаем необходимый тип.
import org.springframework.http.ResponseEntity; // Подключаем необходимый тип.
import org.springframework.web.bind.annotation.*; // Подключаем необходимый тип.
import java.util.List; // Подключаем необходимый тип.
@RestController // Объявляем REST-контроллер.
@RequestMapping("/api/students") // Задаем базовый HTTP-маршрут.
public class StudentApiController { // Объявляем класс.
private final StudentService service; // Объявляем поле класса.
public StudentApiController(StudentService service) { // Объявляем конструктор.
this.service = service; // Сохраняем значение в поле.
} // Завершаем блок.
@GetMapping // Назначаем GET-маршрут.
public List<Student> getAll(@RequestParam(required = false) String keyword) { // Метод.
return service.listAll(keyword); // Возвращаем результат.
} // Завершаем блок.
@PostMapping // Назначаем POST-маршрут.
public ResponseEntity<Student> create(@Valid @RequestBody Student student) { // Метод.
student.setId(null); // Выполняем инструкцию.
return ResponseEntity.status(HttpStatus.CREATED).body(service.save(student)); // Возврат.
} // Завершаем блок.
```

## Слайд 286

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING REST API · 
StudentApiController - часть 2: GET по ID и PUT
Spring REST API 286
РЕЗУЛЬТАТ ВЫПОЛНЕНИЯ
J Main.java ▶ ⋮
1
2
3
4
5
6
7
8
9
10
11
12
13
14
15
16
17
@GetMapping("/{id}") // Назначаем GET-маршрут.
public Student getById(@PathVariable long id) { // Объявляем метод.
return service.get(id); // Возвращаем результат.
} // Завершаем блок.
@PutMapping("/{id}") // Назначаем PUT-маршрут.
public Student update( // Объявляем метод.
@PathVariable long id, // Читаем параметр пути.
@Valid @RequestBody Student request // Запускаем валидацию объекта.
) { // Завершаем блок.
Student student = service.get(id); // Получаем значение.
student.setFirstName(request.getFirstName()); // Выполняем инструкцию.
student.setLastName(request.getLastName()); // Выполняем инструкцию.
student.setStudentNumber(request.getStudentNumber()); // Выполняем инструкцию.
student.setAverageGrade(request.getAverageGrade()); // Выполняем инструкцию.
return service.save(student); // Возвращаем результат.
} // Завершаем блок.
```

## Слайд 287

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING REST API · 
StudentApiController - часть 3: DELETE
Spring REST API 287
РЕЗУЛЬТАТ ВЫПОЛНЕНИЯ
J ApiExceptionHandler.java ▶ ⋮
1
2
3
4
5
6
7
8
9
10
11
12
13
14
15
16
17
18
19
@DeleteMapping("/{id}") // Назначаем DELETE-маршрут.
public ResponseEntity<Void> delete(@PathVariable long id) { // Объявляем метод.
service.delete(id); // Удаляем элемент или запись.
return ResponseEntity.noContent().build(); // Возвращаем результат.
} // Завершаем блок.
} // Завершаем блок.
@RestControllerAdvice // Объявляем REST-контроллер.
class ApiExceptionHandler { // Объявляем класс.
@ExceptionHandler(StudentNotFoundException.class) // Перехватываем исключение.
ResponseEntity<ProblemDetail> handleNotFound(StudentNotFoundException exception) { // Логика строки.
ProblemDetail problem = ProblemDetail.forStatusAndDetail( // Вычисляем и сохраняем значение.
HttpStatus.NOT_FOUND, // Описываем шаг алгоритма.
exception.getMessage() // Описываем шаг алгоритма.
); // Завершаем блок.
problem.setTitle("Студент не найден"); // Выполняем инструкцию.
return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem); // Возвращаем результат.
} // Завершаем блок.
} // Завершаем блок.
```

## Слайд 288

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING REST API
DTO: API-контракт отдельно от Entity
Spring REST API
API DTOs
1 public record CreateRequest( // Объявляем метод.
2     @NotBlank @Size(max = 200) String title, // Проверяем непустое значение.
3     @NotNull Priority priority, // Запрещаем null.
4     Long assigneeId // Создаем переменную или объект.
5 ) {} // Описываем шаг алгоритма.
6 
7 public record RequestResponse( // Объявляем метод.
8     long id, // Создаем переменную или объект.
9     String title, // Создаем переменную или объект.
10     RequestStatus status, // Описываем шаг алгоритма.
11     Priority priority, // Описываем шаг алгоритма.
12     Instant createdAt, // Описываем шаг алгоритма.
13     UserSummary assignee // Описываем шаг алгоритма.
14 ) {} // Описываем шаг алгоритма.
Не отдавать Entity напрямую
Иначе API становится связанным со схемой БД и ORM.
Разные DTO для разных операций
Create, Update, Response могут иметь разные поля и 
правила.
Mapper
Явно преобразует DTO ↔ доменную модель / Entity.
288
```

## Слайд 289

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING REST API · 
REST: POST, изменение Entity и Service
Spring REST API 289
РЕЗУЛЬТАТ ВЫПОЛНЕНИЯ
J CreateStudentRequest.java ▶ ⋮
1
2
3
4
5
6
7
8
9
10
11
12
13
14
15
16
17
18
19
20
21
22
23
public record CreateStudentRequest( // Объявляем метод.
@NotBlank String firstName, // Проверяем непустое значение.
@NotBlank String lastName, // Проверяем непустое значение.
@NotBlank String studentNumber, // Проверяем непустое значение.
@DecimalMin("0.0") @DecimalMax("5.0") double averageGrade // Задаем нижнюю границу.
) { // Завершаем блок.
} // Завершаем блок.
@PostMapping // Назначаем POST-маршрут.
public ResponseEntity<Student> create( // Объявляем метод.
@Valid @RequestBody CreateStudentRequest request // Запускаем валидацию объекта.
) { // Завершаем блок.
Student student = new Student( // Создаем переменную или объект.
request.firstName(), // Описываем шаг алгоритма.
request.lastName(), // Описываем шаг алгоритма.
request.studentNumber(), // Описываем шаг алгоритма.
request.averageGrade() // Описываем шаг алгоритма.
); // Завершаем блок.
Student saved = service.save(student); // Сохраняем данные.
URI location = URI.create("/api/students/" + saved.getId()); // Вычисляем и сохраняем значение.
return ResponseEntity.created(location).body(saved); // Возвращаем результат.
} // Завершаем блок.
```

## Слайд 290

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING REST API
Валидация и единый формат ошибок
Spring REST API
GLOBAL EXCEPTION HANDLER
1 @RestControllerAdvice // Объявляем REST-контроллер.
2 public class ApiExceptionHandler { // Объявляем класс.
3     @ExceptionHandler(RequestNotFoundException.class) // Перехватываем исключение.
4     ResponseEntity<ProblemDetail> notFound( // Описываем шаг алгоритма.
5         RequestNotFoundException ex) { // Описываем шаг алгоритма.
6         ProblemDetail problem = ProblemDetail.forStatus(404); // Вычисляем и сохраняем значение.
7         problem.setTitle("Заявка не найдена"); // Выполняем инструкцию.
8         problem.setDetail(ex.getMessage()); // Выполняем инструкцию.
9         return ResponseEntity.status(404).body(problem); // Возвращаем результат.
10     } // Завершаем блок.
11 } // Завершаем блок.
application/problem+json
{ ⟵ JSON.
"type": "about:blank", ⟵ Поле.
"title": "Заявка не найдена", ⟵ Поле.
"status": 404, ⟵ Поле.
"detail": "Request id=125 not found", ⟵ Поле.
"instance": "/api/v1/requests/125" ⟵ Поле.
} ⟵ JSON.
Одинаковая структура ошибок упрощает 
разработку клиентских приложений.
290
```

## Слайд 291

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING REST API
Пагинация, фильтрация и сортировка
Spring REST API
ПРИМЕР ЗАПРОСА
1 GET /api/v1/requests
⟵ Поясняем назначение строки.
2     ?status=IN_PROGRESS
⟵ Поясняем назначение строки.
3     &priority=HIGH
⟵ Поясняем назначение строки.
4     &assigneeId=42
⟵ Поясняем назначение строки.
5     &page=0
⟵ Поясняем назначение строки.
6     &size=20
⟵ Поясняем назначение строки.
7     &sort=createdAt,desc
⟵ Поясняем назначение строки.
Пагинация
Не возвращаем тысячи строк одним ответом.
Фильтрация
Параметры должны быть документированы и проверены.
Сортировка
Разрешаем только безопасный набор полей.
Ответ должен содержать не только content, но и 
метаданные: totalElements, totalPages, number, size.
291
```

## Слайд 294

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING REST API
Authentication и Authorization в API
Spring REST API
1
Login
проверка учетных данных
2
Token / Session
идентификатор клиента
3
Filter Chain
проверка запроса
4
Method Security
проверка прав
5
Controller
выполнение операции
Authentication - кто вы
сессия для MVC;
Bearer token для API;
пароли не хранятся в открытом виде;
секреты передаются через окружение.
Authorization - что вам разрешено
URL-level правила;
@PreAuthorize на методах;
проверка владельца ресурса;
аудит чувствительных операций.
294
```

## Слайд 304

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SECURITY · 
JWT: header, payload и signature
Spring REST API 304
РЕЗУЛЬТАТ ВЫПОЛНЕНИЯ
{ response.json ▶ ⋮
1
2
3
4
5
6
7
8
9
10
11
12
13
14
15
16
17
18
19
20
21
22
// JWT состоит из трех Base64URL-частей: header.payload.signature
// header
{ ⟵ Открываем структуру JSON.
"alg": "HS256", ⟵ Задаем поле alg.
"typ": "JWT" ⟵ Задаем поле typ.
} ⟵ Закрываем структуру JSON.
// payload
{ ⟵ Открываем структуру JSON.
"sub": "15", ⟵ Задаем поле sub.
"login": "student1", ⟵ Задаем поле login.
"roles": ["STUDENT"], ⟵ Задаем поле roles.
"iat": 1735689600, ⟵ Задаем поле iat.
"exp": 1735693200 ⟵ Задаем поле exp.
} ⟵ Закрываем структуру JSON.
// signature (псевдокод)
HMACSHA256( ⟵ Описываем значение JSON.
base64Url(header) + "." + base64Url(payload), ⟵ Описываем значение JSON.
secretKey ⟵ Описываем значение JSON.
) ⟵ Описываем значение JSON.
```

## Слайд 305

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SECURITY · 
JWT: токен в ответе и заголовок Authorization
Spring REST API 305
РЕЗУЛЬТАТ ВЫПОЛНЕНИЯ
{ response.json ▶ ⋮
1
2
3
4
5
6
7
8
9
10
11
12
13
14
15
16
17
18
19
// 1. Клиент отправляет учетные данные.
POST /api/auth/login ⟵ Описываем значение JSON.
Content-Type: application/json ⟵ Описываем значение JSON.
{ ⟵ Открываем структуру JSON.
"login": "student1", ⟵ Задаем поле login.
"password": "strong-password" ⟵ Задаем поле password.
} ⟵ Закрываем структуру JSON.
// 2. Сервер возвращает токены.
{ ⟵ Открываем структуру JSON.
"accessToken": "eyJhbGciOiJIUzI1NiJ9...", ⟵ Задаем поле accessToken.
"refreshToken": "8b8416cf-...", ⟵ Задаем поле refreshToken.
"tokenType": "Bearer", ⟵ Задаем поле tokenType.
"expiresIn": 900 ⟵ Задаем поле expiresIn.
} ⟵ Закрываем структуру JSON.
// 3. Клиент передает access token в защищенном запросе.
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9... ⟵ Описываем значение JSON.
```

## Слайд 306

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
SPRING REST API
Тестирование корпоративного приложения
Spring REST API
UNIT
SLICE
INTEGRATION
Unit tests
Проверяют бизнес-логику без Spring и базы данных.
Slice tests
@WebMvcTest, @DataJpaTest - отдельный слой приложения.
Integration tests
Полный контекст, Testcontainers, реальные HTTP и БД.
306
```

## Слайд 307

```text
МИРЭА
РОССИЙСКИЙ ТЕХНОЛОГИЧЕСКИЙ УНИВЕРСИТЕТ
ИТОГ КУРСА
Финальная архитектура корпоративной системы
Итог курса
Browser / Client
HTML или JSON
MVC Controller
Thymeleaf
REST Controller
JSON API
Service Layer
бизнес-правила
Repository
JPA / SQL
DB
PostgreSQL
Cross-cutting
Security · Logging · Validation
Integration
HTTP-контракты · Messaging · External 
services
Quality
Tests · Metrics · Error handling
307
```
