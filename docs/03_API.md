# REST API ресторана

Базовый адрес после стандартного запуска: `http://localhost:8080/api`.

Все UUID ниже берутся из ответов API. `id` в JSON — UUID; `legacyId` — сохранённый integer ID первой работы. Entity напрямую не возвращаются.

## Роли

| Действие | VIEWER | EDITOR | ADMIN |
|---|---|---|---|
| Читать заказы/клиентов/заметки/аналитику, экспорт CSV | Да | Да | Да |
| Создавать и менять заказы, архив/восстановление, массовые действия, импорт | Нет | Да | Да |
| Создавать заметки | Нет | Да | Да |
| Менять/удалять свою заметку | Нет | Да | Да |
| Менять/удалять чужую заметку | Нет | Нет | Да |
| Менять справочник клиентов | Нет | Нет | Да |
| Пользователи, аудит, Swagger | Нет | Нет | Да |
| Окончательно удалять заказы | Нет | Нет | Только при включённой настройке и соблюдении правил |

## Авторизация

| Метод и путь | Назначение |
|---|---|
| POST /auth/login | `{email,password,clientType:"WEB" или "NATIVE"}` |
| POST /auth/refresh | Для native `{refreshToken}`; web использует HttpOnly cookie |
| POST /auth/logout | Отзывает refresh-сессию и очищает cookie |
| GET /auth/me | Актуальный пользователь и роли |
| POST /auth/change-initial-password | `{newPassword}`; обязателен после создания/сброса |
| POST /auth/change-password | `{currentPassword,newPassword}` |

Ответ входа: accessToken, accessExpiresAt, refreshToken, refreshExpiresAt, user. В WEB refreshToken в JSON — null; сам токен находится в HttpOnly cookie. В NATIVE refresh находится в JSON для безопасного хранения мобильным клиентом.

Для обычных запросов:

```http
Authorization: Bearer <accessToken>
```

Сроки: access 15 минут, refresh до 14 дней. Refresh ротируется. После смены пароля выполните новый вход. Отключённые пользователи и устаревшая authVersion токена не принимаются.

## Заказы

| Метод и путь | Назначение |
|---|---|
| GET /orders | Страница заказов |
| GET /orders/{id} | Одна карточка |
| POST /orders | Создание, 201 |
| PUT /orders/{id} | Изменение с version |
| DELETE /orders/{id}?version=N | Архивирование |
| POST /orders/{id}/restore?version=N | Восстановление |
| DELETE /orders/{id}/permanent?version=N | Физическое удаление |
| POST /orders/bulk | Массовое действие |
| GET /orders/export | CSV по текущим фильтрам |
| POST /orders/import/preview | Проверка CSV |
| POST /orders/import/apply | Применение предпросмотра |

Пример тела создания; замените customerId на реальный UUID:

```json
{
  "externalId": "ORDER-001",
  "customerId": "00000000-0000-0000-0000-000000000001",
  "tableNumber": 12,
  "description": "Суп и чай",
  "total": 500.50,
  "status": "NEW",
  "vip": false,
  "tags": ["обед"],
  "version": null
}
```

При PUT передаётся весь набор редактируемых полей и фактическая version из последнего ответа. UUID, приоритет и даты задаются сервером.

Статусы: NEW → COOKING → SERVED → PAID; отмена CANCELLED из NEW/COOKING. Менять состав, номер, клиента, стол, сумму можно только у NEW. У завершённого/обслуживаемого заказа могут меняться допустимый статус, VIP и теги; архивный сначала восстанавливается.

Архив сохраняет запись независимо от статуса. Окончательно удалить можно только архивный NEW/CANCELLED, администратором, при `PERMANENT_DELETE_ENABLED=true` и заголовке `X-Confirm-Delete: DELETE`.

Приоритет вычисляется сервером:

- PAID/CANCELLED → NONE.
- VIP либо сумма от 5000 → HIGH.
- Сумма от 1500 → MEDIUM.
- Остальные → LOW.

## Фильтры и страницы

| Параметр | Значения / смысл |
|---|---|
| q | Подстрока номера, состава, имени или телефона клиента |
| customerId | UUID клиента |
| status | NEW, COOKING, SERVED, PAID, CANCELLED |
| vip | true / false |
| priority | NONE, LOW, MEDIUM, HIGH |
| tag | Точное имя нормализованного тега |
| archive | ACTIVE по умолчанию; ARCHIVED; ALL |
| total + totalOp | Число и EQ / GT / GTE / LT / LTE |
| page | От 0 |
| size | 1–100, по умолчанию 20 |
| sort | createdAt, updatedAt, total, externalId, status, tableNumber + asc/desc |

Пример:

```http
GET /api/orders?status=NEW&vip=true&total=500&totalOp=GTE&page=0&size=20&sort=total,desc
```

Все условия объединяются. SQL/JPQL из пользовательской строки не собирается. Поля сортировки проверяются по whitelist. Символы `%` и `_` текстового поиска не превращаются в произвольные wildcard-условия.

## Клиенты — справочник

GET `/customers`, POST `/customers`, PUT `/customers/{id}`.

Пример изменения:

```json
{"name":"Анна Петрова","phone":"+79001234567","active":true,"version":0}
```

Создание/изменение — ADMIN. Отключение выполняется `active:false`. Физического удаления справочника нет. Неактивного клиента нельзя назначить новому заказу; история существующих заказов сохраняется.

## Заметки

GET/POST `/orders/{orderId}/notes`, PUT/DELETE `/orders/{orderId}/notes/{id}`.

```json
{"body":"Подать без сахара","pinned":true,"version":0}
```

Создание не требует version; изменение требует. Автор и даты назначаются сервером. Удалить/изменить может автор с правом редактирования либо ADMIN.

## Массовые действия

```json
{
  "ids": ["00000000-0000-0000-0000-000000000001"],
  "versions": {"00000000-0000-0000-0000-000000000001": 0},
  "action": "ADD_TAG",
  "tag": "банкет"
}
```

UUID заменяются реальными. Действия: ARCHIVE, RESTORE, SET_STATUS, ADD_TAG, REMOVE_TAG. Для SET_STATUS нужен status. Максимум 200 UUID. На каждый передайте известную version.

Ответ: requested, succeeded, failures с UUID и понятным сообщением. Каждая запись меняется в отдельной транзакции.

## CSV

UTF-8, разделитель `;`. Заголовки:

```text
externalId;customerPhone;tableNumber;description;total;status;vip;tags;version
```

`customerPhone` соответствует существующему клиенту. `tags` разделяются `|`. `vip` — строго true/false. Для новой строки version пустая, status NEW. Для обновления существующей строки — её актуальная version.

1. POST `/orders/import/preview`: multipart поля `file` и `mode`.
2. mode: CREATE_ONLY или UPDATE_BY_CODE.
3. Ответ содержит previewId, totalRows, validRows, invalidRows, issues.
4. POST `/orders/import/apply`: JSON `{"previewId":"UUID"}`.
5. Результат: totalRows, created, updated, skipped, issues.

Предпросмотр не записывает заказы. Он привязан к пользователю, хранится в памяти сервера 10 минут и применяется один раз. После перезапуска backend нужно проверить файл заново. В применении версии проверяются повторно: чужие изменения не затираются.

Экспорт GET `/orders/export` принимает те же фильтры, что список, и выгружает все подходящие строки, а не только текущую страницу. Порядок экспорта стабилен по дате/UUID; отдельный sort списка не передаётся. Начало потенциальной формулы защищается апострофом; импорт нашего формата снимает такое экранирование.

Файл максимум 2 МБ и 1000 строк. Встроенные образцы: `examples/orders-new.csv`, `examples/orders-with-errors.csv`. Для своей базы замените телефоны существующими.

## Аналитика, пользователи и аудит

GET `/analytics/summary`: всего, активных, архивных, VIP, средняя сумма, выручка PAID, группировки по клиенту/статусу/приоритету. По всей базе, включая архив.

GET `/admin/users?page=0&size=20&sort=email,asc`; POST `/admin/users`; PUT `/admin/users/{id}`; POST `/admin/users/{id}/reset-password`.

Создание пользователя:

```json
{"email":"operator@example.org","displayName":"Оператор","temporaryPassword":"ВашСильныйПароль1!","roles":["EDITOR"]}
```

Это схема примера, не действующие реквизиты. Для PUT добавляются enabled и version; сброс пароля принимает temporaryPassword и снова включает обязательную смену.

GET `/admin/audit?q=ORDER&page=0&size=20&sort=occurred,desc`. Сортировки: occurred, actor, event. Содержит пользователя, тип события/сущности, UUID, время, описание и correlationId.

GET `/settings` возвращает доступность физического удаления. Секретов и паролей в ответе нет.

## Ошибки

```json
{
 "timestamp":"2026-11-05T12:00:00Z",
 "status":409,
 "code":"CONFLICT",
 "message":"Запись уже изменена. Обновите данные",
 "path":"/api/orders/UUID",
 "correlationId":"идентификатор запроса",
 "validationErrors":{}
}
```

400 — неверные данные; 401 — аутентификация; 403 — права/временный пароль; 404 — нет записи; 409 — версия/уникальность. SQL, stack trace и BCrypt-хеши клиенту не возвращаются.
