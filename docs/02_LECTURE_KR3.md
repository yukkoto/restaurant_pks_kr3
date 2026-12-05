# На чём основана КР №3: конспект по лекции и нашему ресторану

Основа — «Программирование корпоративных систем.pdf». Основные разделы: **230–251 — Spring Boot; 252–273 — MVC; 274–293 — REST; 294–305 — безопасность; 306 — тесты; 307 — итоговая архитектура**. Номера совпадают с номерами слайдов в PDF.

Код с пометкой «Из лекции» сохраняет классы и идею преподавателя. Комментарии и номера строк сокращены для читаемости. Эти фрагменты не являются отдельными готовыми Maven-проектами: часть вспомогательных классов показана на других слайдах. «В нашем проекте» — уже рабочая реализация ресторана, а не цитата лекции.

## 1. Что именно меняется в третьей работе

В КР №1 человек работал через консоль Java; в КР №2 — через настольное окно JavaFX. В КР №3 появляется сервер и браузерный интерфейс.

**Backend** — сервер: принимает запросы, проверяет пользователя и правила, читает/изменяет PostgreSQL, возвращает результат. **Frontend** — то, что человек видит в браузере: формы, таблицы, фильтры, кнопки. Наш frontend отправляет HTTP-запросы через JavaScript fetch.

```text
Браузер → HTTP / JSON → Spring Security → REST Controller
                                         ↓
                                      Service
                                         ↓
                                  JPA Repository
                                         ↓
                                  Hibernate / JDBC
                                         ↓
                                    PostgreSQL
```

Это соответствует финальной схеме **слайда 307**: клиент → контроллер → сервис → репозиторий → PostgreSQL, с безопасностью, DTO и проверками вокруг этого пути.

Тема сохраняется: основная сущность — заказ RestaurantOrder, связанный справочник — клиент Customer. Студенты и учебные группы остаются только в исходных примерах преподавателя.

## 2. Какие слайды учить в первую очередь

| Приоритет | Слайды | Что уметь объяснить | Где это у нас |
|---|---|---|---|
| 1 | 240–241, 244 | IoC, DI, bean, запуск Spring Boot | RestaurantApplication, конструкторы сервисов |
| 1 | 245, 248–251 | Entity, Repository, ORM, транзакция | domain, repository, service |
| 1 | 276, 283–284 | HTTP-методы, коды, REST Controller | OrderController |
| 1 | 288–290 | DTO, @Valid, единая ошибка | OrderDtos, GlobalExceptionHandler |
| 1 | 294–305 | Вход, роли, JWT, access/refresh | security, AuthService |
| 2 | 291–293 | Фильтры, серверные страницы, сортировка, curl | filter, PageableFactory |
| 2 | 306–307 | Тестирование и общий путь запроса | src/test, архитектура проекта |
| Для понимания | 252–258 | Отличие серверной HTML-страницы от JSON API | У нас статический HTML + fetch, а не Thymeleaf |

Изучать Android для защиты именно КР №3 не требуется. Важно понимать, что он сможет обращаться к тому же REST API в КР №4.

## 3. Spring и Spring Boot

**Слайды 230–239.** Spring — набор инструментов для корпоративного Java-приложения: управление объектами, доступ к данным, транзакции, web и тестирование.

Spring Boot помогает быстро собрать запускаемое приложение с автоконфигурацией и встроенным web-сервером. В нашем проекте подключены starters: web, security, data-jpa, validation, actuator.

Не нужно вручную писать сетевой HTTP-сервер или создавать каждую зависимость через new. Но бизнес-правила ресторана Spring за нас не выдумывает: их пишем в OrderService и OrderRules.

### Точка входа — пример преподавателя

**Слайд 244, StudentManagerApplication:**

```java
@SpringBootApplication
public class StudentManagerApplication {
    public static void main(String[] args) {
        SpringApplication.run(StudentManagerApplication.class, args);
    }
}
```

`@SpringBootApplication` включает конфигурацию приложения, автоконфигурацию и сканирование компонентов. `run` создаёт контекст Spring и запускает приложение.

**В нашем проекте:** тот же механизм находится в `RestaurantApplication.java`. Дополнительно сканируется AppProperties; стандартный автоматически генерируемый пользователь Spring отключён, потому что у нас собственные учётные записи и вход.

## 4. IoC, DI и bean

**Слайды 233, 240–241.**

**IoC — Inversion of Control:** создание и связывание объектов берёт на себя контейнер Spring. **DI — Dependency Injection:** нужные зависимости передаются объекту извне. **Bean** — объект, которым управляет Spring.

### Пример преподавателя, слайд 240

```java
@Service
public final class RequestService {
    private final RequestRepository repository;
    private final NotificationSender notificationSender;

    public RequestService(RequestRepository repository,
                          NotificationSender notificationSender) {
        this.repository = repository;
        this.notificationSender = notificationSender;
    }
}
```

Построчно:

1. `@Service` отмечает бизнес-компонент.
2. Поля final хранят зависимости.
3. Конструктор требует репозиторий и отправителя уведомлений.
4. Spring находит подходящие beans и передаёт их в конструктор.
5. Внутри сервиса не требуется `new RequestRepository()`.

**В нашем проекте:** `CustomerService(CustomerRepository customers, AuditService audit, EntityManager em)` получает нужные объекты таким же способом. `OrderController` получает OrderService, BulkService и PageableFactory через конструктор.

Это удобно для переиспользования и тестирования: вместо настоящего компонента в тесте можно передать заглушку.

### Аннотации со слайда 241

| Аннотация | Значение |
|---|---|
| `@Component` | Общий компонент Spring |
| `@Service` | Компонент бизнес-логики |
| `@Repository` | Компонент доступа к данным; Spring Data репозитории создаются по интерфейсам |
| `@Controller` | Обычно MVC-контроллер HTML-представлений |
| `@RestController` | Контроллер, возвращающий данные HTTP-ответа, например JSON |
| `@Configuration` | Класс настройки beans |
| `@Bean` | Метод, создающий конкретный управляемый объект |

У нас `@Bean` создаёт BCryptPasswordEncoder и SecurityFilterChain. Директория `config` не просто хранит текстовые файлы — в ней есть Java-классы настройки Spring.

## 5. Entity, JPA, Hibernate и Repository

**Слайды 234–235, 245–248.**

**JPA** — спецификация отображения Java-объектов на реляционные данные. **Hibernate** — реализация JPA, используемая в нашем приложении. **ORM** — подход, связывающий объекты и таблицы. **Spring Data JPA** создаёт реализации типовых репозиториев и упрощает CRUD/запросы.

Связь с JDBC сохраняется: Hibernate формирует SQL и выполняет его через JDBC-драйвер PostgreSQL. Нельзя говорить, что JPA «заменила PostgreSQL» или что база теперь не использует SQL.

### Пример преподавателя, слайд 245

```java
@Entity
@Table(name = "service_request")
public class ServiceRequestEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestStatus status;

    @Version
    private long version;
}
```

- `@Entity` объявляет JPA-сущность.
- `@Table` задаёт таблицу.
- `@Id` — идентификатор сущности.
- `@GeneratedValue` в этом лекционном примере задаёт генерацию числового ID.
- `@Column` задаёт параметры отображения столбца.
- `@Enumerated(EnumType.STRING)` сохраняет имя enum, например NEW.
- `@Version` включает контроль конкурентного изменения.

**В нашем проекте:** RestaurantOrder соответствует `restaurant_orders`; Customer — `customers`. UUID `api_id` является JPA-идентификатором и после V4 первичным ключом БД. Старый целочисленный `id` сохранён как уникальный legacyId, чтобы не потерять данные и работу прежних клиентов.

Связь заказа с клиентом описана `@ManyToOne` и `@JoinColumn`. Теги — `@ElementCollection` в `order_tag`. Даты и версия вынесены в абстрактный базовый RestaurantRecord. Пользователи и заметки используют общий AuditedVersionedEntity.

### Репозиторий преподавателя, слайд 245

```java
public interface RequestRepository
        extends JpaRepository<ServiceRequestEntity, Long> {
    Page<ServiceRequestEntity> findByStatus(
            RequestStatus status, Pageable pageable);
}
```

Первый параметр — тип Entity, второй — тип ID. Из JpaRepository получаем готовые методы `findById`, `findAll`, `save`, `delete`. Spring создаёт реализацию интерфейса.

**В нашем проекте:**

```java
public interface OrderRepository
        extends JpaRepository<RestaurantOrder, UUID>,
                JpaSpecificationExecutor<RestaurantOrder> {
    Optional<RestaurantOrder> findByExternalIdIgnoreCase(String externalId);
}
```

Это фрагмент настоящего интерфейса. `findByExternalIdIgnoreCase` означает поиск по номеру без учёта регистра. JpaSpecificationExecutor нужен для комбинируемых фильтров через Criteria API.

На слайде 248 преподаватель также показывает `@Query` с параметром `:keyword`. Важно именно связывание значения как параметра, а не подстановка пользовательского текста внутрь готовой строки JPQL.

## 6. Service и транзакции

**Слайды 249–251.** Контроллер получает HTTP-запрос, а сервис отвечает за смысл операции: можно ли менять заказ, допустим ли статус, активен ли клиент.

### Пример преподавателя, слайд 249

```java
@Transactional
public ServiceRequestEntity changeStatus(long id,
                                        RequestStatus newStatus) {
    ServiceRequestEntity request = repository.findById(id)
        .orElseThrow(() -> new RequestNotFoundException(id));
    request.changeStatus(newStatus);
    return request;
}
```

Spring открывает транзакцию. Entity загружается в persistence context. Изменения управляемого объекта обнаруживаются Hibernate — **dirty checking** — и сохраняются при flush/commit. Поэтому отсутствие отдельного save в таком сценарии не обязательно означает отсутствие записи в БД.

При откате изменения этой транзакции не фиксируются. Транзакция должна охватывать целую бизнес-операцию.

**В нашем проекте:** OrderService проверяет version, состояние архива, изменение состава и переход статуса. Затем обновляет Entity и делает `orders.flush()`, чтобы в ответ попали уже актуальные version/даты и чтобы ошибки ограничений возникли до возврата DTO.

Массовая операция выполняет каждый UUID в отдельной транзакции REQUIRES_NEW. Поэтому одна ошибка не отменяет успешные изменения остальных заказов. Метод вызывается через другой Spring-компонент BulkService, а не обычным внутренним вызовом к самому себе.

В CSV-предпросмотре ожидаемые ошибки строки не должны помечать всю внешнюю транзакцию на откат. В checkImport для них задан noRollbackFor; регрессионный тест проверяет смешанный файл с одной хорошей и одной плохой строкой.

**Коротко для ответа:** «Service содержит бизнес-правила, а @Transactional задаёт границу фиксации и отката связанных действий».

## 7. HTTP, REST и JSON

**Слайды 274–283.** REST — архитектурный стиль взаимодействия с ресурсами через единообразный интерфейс. HTTP задаёт методы, URL, заголовки, статусы и тело запроса/ответа. JSON — формат представления данных.

| Метод | Смысл в лекции | Пример ресторана |
|---|---|---|
| GET | Чтение | GET /api/orders |
| POST | Создание ресурса или отдельная операция | POST /api/orders |
| PUT | Полное обновление редактируемой модели | PUT /api/orders/{id} |
| PATCH | Частичное изменение | В нашем API отдельно не нужен |
| DELETE | Удаление представленного активного ресурса | У нас переводит заказ в архив |

Значение DELETE в собственной работе уточнено заданием: обычное удаление — архивирование, физическое вынесено в отдельный административный маршрут.

**Stateless** не означает, что у приложения нет базы или что refresh-сессии запрещены. Обычный запрос к REST API содержит свой access Bearer token; сервер не требует предыдущего HTTP-запроса для понимания тела операции. При этом пользователи, бизнес-данные и механизм отзыва refresh хранятся на сервере.

### HTTP-статусы со слайда 283 и из задания

| Статус | Пример |
|---|---|
| 200 | Получен список либо результат изменения |
| 201 | Создан заказ/клиент/заметка/пользователь |
| 204 | Успешный ответ без тела, например удаление заметки |
| 400 | Неверный стол, сумма, формат запроса |
| 401 | Нет действительной аутентификации |
| 403 | Не хватает роли либо требуется заменить временный пароль |
| 404 | UUID записи отсутствует |
| 409 | Номер/телефон занят либо версия устарела |

Разницу 401/403 нужно понимать: «не вошёл» и «вошёл, но операция запрещена» — разные ситуации.

## 8. REST Controller

**Слайды 284–287.**

### Пример преподавателя, слайд 284

```java
@RestController
@RequestMapping("/api/v1/requests")
public final class RestRequestController {
    private final RequestService service;

    @GetMapping("/{id}")
    public RequestResponse findById(@PathVariable long id) {
        return RequestMapper.toResponse(service.findById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RequestResponse create(
            @Valid @RequestBody CreateRequest request) {
        return RequestMapper.toResponse(service.create(request));
    }
}
```

Показан фрагмент слайда; инициализация зависимости находится в полном окружении примера. В рабочем классе зависимость должна быть передана конструктором.

`@RequestMapping` задаёт общий путь. `@GetMapping`/`@PostMapping` — метод и дополнительный путь. `@PathVariable` читает значение из URL. `@RequestBody` преобразует JSON в DTO. `@Valid` запускает проверку ограничений DTO. `@RestController` приводит к сериализации возвращённого объекта в тело HTTP-ответа.

**Настоящий фрагмент нашего OrderController:**

```java
@GetMapping("/{id}")
public OrderResponse get(@PathVariable UUID id) {
    return orders.get(id);
}
```

Контроллер не составляет SQL и не проверяет вручную все правила статусов. Он делегирует это сервису.

## 9. DTO и Bean Validation

**Слайды 257, 288–289.** DTO — отдельная модель обмена через API. Entity описывает хранение, DTO — договор с клиентом.

### Пример преподавателя, слайд 288

```java
public record CreateRequest(
        @NotBlank @Size(max = 200) String title,
        @NotNull Priority priority,
        Long assigneeId) { }
```

Record создаёт компактный тип данных с конструктором и методами доступа. Аннотации задают правила, но проверка должна быть вызвана через @Valid либо Validator.

**В нашем проекте:** OrderRequest содержит внешний номер, UUID клиента, стол, состав, сумму, статус, VIP, теги и version. @Min/@Max ограничивают стол, @DecimalMin/@DecimalMax/@Digits — деньги, @NotBlank/@Size — текст. У CustomerRequest есть проверка формата `+7` и ещё 10 цифр.

OrderResponse дополнительно содержит имя/телефон клиента, рассчитанный приоритет, дату, архивный признак. Хеши паролей и JPA-прокси наружу не возвращаются.

**Важное различие внутри лекции:** упрощённые примеры 285–287 местами возвращают Student Entity напрямую. Слайд 288 объясняет выделение DTO, а задание КР №3 прямо запрещает возвращать Entity. В нашей работе применяется именно DTO-подход.

## 10. Единая обработка ошибок

**Слайды 287, 290.**

### Пример преподавателя, слайд 290

```java
@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(RequestNotFoundException.class)
    ResponseEntity<ProblemDetail> notFound(
            RequestNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatus(404);
        problem.setTitle("Заявка не найдена");
        problem.setDetail(ex.getMessage());
        return ResponseEntity.status(404).body(problem);
    }
}
```

`@RestControllerAdvice` централизует обработку исключений. `@ExceptionHandler` указывает тип ошибки. Вместо случайных текстов и stack trace клиент получает предсказуемую структуру.

**У нас:** GlobalExceptionHandler возвращает ApiError с timestamp, status, code, message, path, correlationId и validationErrors. Для Bean Validation возвращаются конкретные поля. Технический stack trace остаётся в журнале сервера.

Это не точная копия формата ProblemDetail со слайда, а единый собственный формат, допустимый по заданию и удобный для web/Android.

## 11. Пагинация, фильтрация и сортировка

**Слайд 291. Пример преподавателя:**

```http
GET /api/v1/requests?status=IN_PROGRESS&priority=HIGH&assigneeId=42&page=0&size=20&sort=createdAt,desc
```

`page=0` — первая страница; `size=20` — до 20 записей в ответе; sort задаёт поле и направление.

**У нас:**

```http
GET /api/orders?status=COOKING&vip=true&priority=HIGH&page=0&size=20&sort=total,desc
```

Пагинация выполняется на сервере, а не скрывает часть уже скачанных строк JavaScript. PageResponse содержит content, page, size, totalElements, totalPages, first, last.

PageableFactory разрешает только заранее известные поля сортировки и size 1–100. OrderSpecifications строит условия Criteria API. Значения поиска связываются как параметры, а `%` и `_` свободного поиска экранируются для буквального поиска.

Нельзя собирать SQL/JPQL конкатенацией пользовательской строки. Составление URL или LIKE-шаблона для параметра не равно подстановке кода SQL.

## 12. Аутентификация, авторизация и роли

**Слайды 294–301.**

**Аутентификация** отвечает на вопрос «кто вы?»: сервер проверил реквизиты и установил пользователя. **Авторизация** — «что вам разрешено?»: может ли этот пользователь менять заказ или смотреть аудит.

Путь со слайда 294: Login → Token/Session → Filter Chain → Method Security → Controller.

В нашем проекте:

- AuthService проверяет пароль через BCryptPasswordEncoder.matches.
- JwtService создаёт подписанный короткоживущий access JWT.
- JwtAuthenticationFilter проверяет токен и загружает актуального пользователя.
- SecurityConfig проверяет URL/HTTP-метод до чтения бизнес-операции.
- @PreAuthorize защищает методы контроллеров.
- NoteService дополнительно проверяет автора заметки.

Роли: VIEWER читает; EDITOR меняет заказы/заметки и импортирует; ADMIN управляет клиентами, пользователями, аудитом и разрешённым физическим удалением.

Отключённый пользователь не проходит фильтр. После пяти неверных попыток известная учётная запись временно блокируется. При смене/сбросе пароля увеличивается authVersion: старый JWT больше не принимается.

## 13. JWT, access и refresh

**Слайды 298–305.** JWT обычно состоит из трёх частей:

```text
header.payload.signature
```

Header описывает алгоритм, payload — утверждения о пользователе и сроке действия, signature позволяет проверить подлинность и целостность.

Обычный подписанный JWT **не шифрует** payload. Не нужно помещать туда пароль. Клиент не может сам изменить роль в payload и получить права: подпись станет недействительной.

В запросах токен передаётся:

```http
Authorization: Bearer <accessToken>
```

Это тот же способ, который преподаватель показывает на слайде 305.

### Слайды 302–303: зачем два токена

| Токен | Назначение в нашем проекте |
|---|---|
| Access JWT | Обычные запросы; срок 15 минут |
| Refresh | Получение нового access; срок до 14 дней, серверная сессия |

Наш refresh — случайная непрозрачная строка, а не второй access JWT. В БД хранится только SHA-256-хеш. При обновлении старый refresh отзывается и выдаётся новый. Повторное использование заменённого токена отзывает активные refresh-сессии пользователя. Logout отзывает предъявленную refresh-сессию.

В web-клиенте access хранится в памяти JavaScript, refresh — в HttpOnly SameSite=Strict cookie. Для localhost без HTTPS COOKIE_SECURE=false; при HTTPS его требуется включить. Для Android clientType=NATIVE получает refresh в JSON и должен хранить его безопасно на устройстве.

Redis в лекции упоминается как возможное серверное хранилище. У нас он не требуется: refresh-сессии находятся в PostgreSQL. Это соответствует заданию.

## 14. Что добавлено по требованиям КР №3, а не взято из отдельного примера лекции

В данном PDF не найдены отдельные примеры **Flyway, Docker, Swagger и BCrypt**. Не следует приписывать их несуществующим слайдам. Они прямо требуются текстом контрольной и показаны в серверном Student Hub из архива.

**Flyway** выполняет SQL-файлы по версиям и хранит историю с контрольными суммами. У нас V1 — схема КР1, V2 — новые поля и таблицы, V3 — совместимость прежнего SQL, V4 — UUID-первичные ключи с сохранением старых ID.

**Hibernate validate** проверяет соответствие Entity таблицам; сам не создаёт и не изменяет рабочую схему.

**Docker Compose** запускает два сервиса: PostgreSQL и Java backend. Frontend находится внутри ресурсов backend и выдаётся тем же сервером. PostgreSQL хранит данные в volume, который остаётся после обычного down.

**Swagger/OpenAPI** документирует HTTP API и позволяет выполнять пробные запросы. Вход на страницу документации разрешён администратору.

**BCrypt** хеширует пароли. Хеширование пароля не равно кодированию JWT в Base64; у этих механизмов разные задачи.

**Двухэтапный CSV, аудит, заметки и массовые действия** — прикладные сценарии из требований задания. Они строятся на разобранных в лекции сервисах, транзакциях, DTO, коллекциях и безопасности.

### Не копировать настройки слайда 243 без проверки задания

В учебном слайде есть `ddl-auto=update` и `server.error.include-message=always`. Для собственной КР №3 требования строже: **Flyway + ddl-auto=validate**, ошибки без stack trace. Именно так настроен наш сервер.

В примере строки JDBC на слайде также виден пробел перед 5432; в рабочем URL пробела быть не должно.

## 15. Как frontend работает с backend

Раздел MVC на слайдах 252–273 показывает вариант, в котором Controller возвращает имя HTML-шаблона и данные Model, а Thymeleaf строит страницу на сервере.

В нашей работе выбран другой разрешённый вариант: статический HTML/CSS/JavaScript. REST Controller возвращает JSON. JavaScript получает его через fetch и обновляет DOM.

Последовательность создания заказа:

1. Человек заполняет форму.
2. app.js собирает OrderRequest и отправляет POST /api/orders.
3. Фильтры безопасности проверяют токен и роль.
4. Bean Validation проверяет входные поля.
5. OrderService проверяет бизнес-правила и клиента.
6. Hibernate выполняет INSERT через JDBC.
7. PostgreSQL назначает старый integer ID, сохраняет UUID и проверяет ограничения.
8. Сервис формирует OrderResponse, контроллер возвращает 201.
9. JavaScript повторно загружает список и показывает результат.

В браузере нет подключения JDBC и пароля PostgreSQL. База доступна серверу; браузер работает только с HTTP API.

## 16. Что проверять тестами

**Слайд 306:** unit, slice и integration.

- Unit: вычисляемый приоритет, переходы статусов, нормализация тегов, политика пароля, whitelist сортировки.
- Slice: FilterTest с @DataJpaTest проверяет JPA-поиск на H2.
- Context: @SpringBootTest проверяет запуск компонентов вместе.
- Regression: CsvPreviewTest защищает от отката всего предпросмотра из-за плохой строки.
- HTTP/PostgreSQL: отдельно проверены реальные роли, version, архив, CSV, refresh и миграция существующей базы.

H2 полезна для быстрых тестов, но не доказывает, что PostgreSQL-миграции правильны. Поэтому перенос старой базы и SQL-триггеры проверяются на PostgreSQL 17.

## 17. Что отвечать на защите

**Где бизнес-логика?** В service, прежде всего OrderService/OrderRules. Controller не должен самостоятельно составлять SQL.

**Где база создаётся?** Миграциями Flyway; Hibernate настроен на validate.

**Почему не возвращаете Entity?** Чтобы не связывать API с ORM, не раскрывать служебные поля и не сериализовать ленивые отношения случайно.

**Почему есть старый integer ID и UUID?** Работа продолжает КР1. Старые значения сохраняют совместимость, UUID используется новым API и является первичным ключом после миграции V4.

**Что делает @Version?** Обнаруживает конкурентное изменение. Клиент передаёт известную версию, сервер сверяет её; Hibernate также проверяет версию при UPDATE. Конфликт — 409.

**Почему JWT не хранит пароль?** Payload читаем. Подпись защищает целостность, а пароль проверяется при входе через BCrypt.

**Что происходит при logout?** Сервер отзывает refresh-сессию, браузер очищает cookie и access в памяти. Уже выданный access JWT обычно живёт до истечения срока; отдельная смена/сброс пароля меняет authVersion и прекращает его действие раньше.

**Почему нужны DTO и @Valid, если БД тоже проверяет?** DTO даёт раннюю понятную ошибку, Service проверяет правила, ограничения PostgreSQL защищают целостность независимо от клиента.

**Почему успешная массовая операция не откатывается из-за другого UUID?** Для каждого UUID отдельная транзакция через Spring proxy.

**Зачем версия в CSV?** Чтобы обновление по номеру не затёрло изменения, сделанные после экспорта/предпросмотра.

**Какие темы лекции являются основой работы?** IoC/DI, JPA и Repository, Service и транзакции, HTTP/REST Controller, DTO/валидация, Filter Chain/роли/JWT, пагинация и тестирование.

## 18. Короткое вступление для защиты

«В третьей работе я перенёс ресторан на Spring Boot и REST API. PostgreSQL и данные первой работы сохранены через миграции Flyway. Контроллеры принимают DTO, сервисы проверяют бизнес-правила, JPA-репозитории работают с БД. Браузер отправляет JSON через fetch. Доступ защищён ролями, BCrypt и access/refresh-токенами. Для редактирования проверяется version; обычное удаление заменено архивом. Этот же API можно использовать в Android-приложении следующей работы».

## 19. Какие файлы открыть для лайвкодинга

| Если просят показать | Откройте |
|---|---|
| Точку входа и bean | RestaurantApplication, CustomerService |
| Entity и связь | domain/RestaurantOrder, domain/Customer |
| Абстрактный класс | domain/RestaurantRecord, domain/AuditedVersionedEntity |
| Repository | repository/OrderRepository |
| GET/POST/PUT | controller/OrderController |
| DTO и валидацию | dto/OrderDtos |
| Транзакцию и dirty checking | service/OrderService.update |
| Поиск | filter/OrderSpecifications |
| Страницы и безопасную сортировку | web/PageableFactory |
| Роли и фильтры | config/SecurityConfig, security/JwtAuthenticationFilter |
| JWT и refresh | security/JwtService, service/AuthService |
| Ошибку 404/409 | error/GlobalExceptionHandler |
| Версии схемы | resources/db/migration/V1–V4 |
| Запрос из браузера | resources/static/app.js, функция api |

Все Java-пути начинаются с `backend/src/main/java/ru/mirea/restaurant/`.
