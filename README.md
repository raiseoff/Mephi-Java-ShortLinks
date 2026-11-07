# README.md

# MephiProjectShortLinks

Консольный сервис сокращения ссылок с TTL, лимитом переходов, UUID-идентификацией пользователей и уведомлениями.

## Возможности

- **Сокращение ссылок** — алгоритм Base62 поверх монотонного счётчика, гарантирующий уникальность кодов.
- **Редирект из консоли** — открывает исходный URL в браузере по короткому коду или по полному короткому URL.
- **Лимит переходов** — на каждую ссылку можно задать `maxVisits` (или «без ограничений»). По достижении лимита ссылка блокируется для новых переходов.
- **TTL и автоудаление** — у каждой ссылки есть срок жизни; фоновый поток каждые `N` секунд удаляет просроченные ссылки.
- **UUID-идентификация** — при первом запуске генерируется UUID и сохраняется в файл `.shortener_user_id`. Все операции с конкретной ссылкой (редактирование, удаление) разрешены только её владельцу.
- **Уведомления** — при исчерпании лимита или истечении срока действия владельцу начисляется сообщение; список можно получить командой `notifications`.
- **Конфигурация через `application.properties`** — TTL, интервал фоновой проверки, стартовое значение счётчика кодов, домен.
- **Мультипользовательский режим** — каждый пользователь видит только свои ссылки; можно держать несколько ссылок на одного пользователя.

## Требования

- **Java 22** (или новее)
- **Maven 3.8+** (или встроенный Maven в IntelliJ IDEA)

## Сборка и запуск

### Через терминал

```bash
mvn clean package
java -cp target/classes com.example.shortener.Main
```

Или из jar:

```bash
java -jar target/MephiProjectShortLinks-1.0-SNAPSHOT.jar
```

### Через IntelliJ IDEA

1. Откройте проект (`File → Open`, укажите папку с `pom.xml`).
2. Дождитесь импорта Maven-зависимостей.
3. Откройте `src/main/java/com/example/shortener/Main.java`.
4. Правой кнопкой → **Run 'Main.main()'**.

Если в терминале IDEA команда `mvn` не находится — используйте встроенный Maven через панель **Maven** справа (`Lifecycle → test` / `package`) или настройте `Maven home path = Bundled (Maven 3)` в `Settings → Build, Execution, Deployment → Build Tools → Maven`.

## Конфигурация

Файл `src/main/resources/application.properties`:

```properties
shortener.ttl.minutes=1440
shortener.check.seconds=30
shortener.code.start=100000
shortener.domain=http://short.local/
```

| Ключ | Описание | Значение по умолчанию |
|---|---|---|
| `shortener.ttl.minutes` | Время жизни ссылки в минутах | `1` |
| `shortener.check.seconds` | Интервал фоновой проверки на истечение TTL | `60` |
| `shortener.code.start` | Стартовое значение счётчика для генерации кодов | `100000` |
| `shortener.domain` | Домен, который подставляется к коду в выводе и уведомлениях | `http://short.local/` |

Файл подхватывается из classpath. Если файла нет — используются значения по умолчанию из кода.

## Использование

Запустите приложение — откроется интерактивная консоль:

```
=== Сервис сокращения ссылок ===
Ваш UUID: 3f2a1b4c-...
Введите help для списка команд.
> 
```

### Команды

| Команда | Описание |
|---|---|
| `create <url> [maxVisits]` | Создать короткую ссылку. `maxVisits` — опционально; без него ссылка без ограничения переходов |
| `list` | Показать список ваших ссылок (код, переходы, лимит, статус, URL) |
| `open <код\|URL>` | Перейти по короткой ссылке — откроется исходный URL в браузере |
| `edit <код> <maxVisits>` | Изменить лимит переходов (только владелец, `maxVisits >= 1`) |
| `delete <код>` | Удалить ссылку (только владелец) |
| `notifications` | Показать и очистить накопленные уведомления |
| `whoami` | Показать ваш UUID |
| `help` | Список команд |
| `exit` | Выход |

### Пример сценария

```
> create https://habr.com/ru/ 3
Короткая ссылка: http://short.local/2J
Код: 2J
Действует до: 2025-01-15T12:30:00Z
Лимит переходов: 3

> open 2J
Открываю: https://habr.com/ru/

> edit 2J 10
Лимит обновлён: 10

> list
Код      Переходы   Лимит      Истекает                  Статус          URL
2J       1/10       10         2025-01-15T12:30:00Z      ACTIVE          https://habr.com/ru/

> delete 2J
Ссылка удалена.
```

## Архитектура

Проект разбит на слои с чёткими контрактами между ними:

```
com.example.shortener
├── Main                      — точка входа, DI + запуск фонового потока
├── cli.ConsoleApp            — REPL: парсинг команд, вывод
├── config.AppConfig          — чтение application.properties
├── service.ShortenerService  — бизнес-логика: create / access / edit / delete / notify
├── model
│   ├── ShortLink             — сущность: visits, limit, TTL, флаги уведомлений
│   ├── CreatedLink, LinkInfo — DTO наружу
│   ├── AccessResult / AccessStatus
│   └── LinkStatus
├── repository
│   ├── LinkRepository        — интерфейс
│   └── InMemoryLinkRepository — HashMap + ownerIndex (Map<UUID, Set<code>>)
├── notification
│   ├── NotificationService   — интерфейс
│   └── InMemoryNotificationService — Map<UUID, Queue<String>>
├── storage.UserIdStore       — load/create UUID в .shortener_user_id
└── util
    ├── Base62                — кодирование счётчика в base62
    ├── SequenceCodeGenerator — монотонный счётчик + Base62
    ├── CodeNormalizer        — извлечение кода из короткого URL
    └── UrlValidator          — проверка scheme + host
```

## Тестирование

### Запуск

```bash
mvn test
```

Ожидаемый результат:

```
Tests run: 16, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

### Покрытые сценарии

Тесты лежат в `src/test/java/com/example/shortener`:

| Файл | Что проверяет |
|---|---|
| `CoreTest` | Base62, `UrlValidator`, `CodeNormalizer`, уникальность `SequenceCodeGenerator` |
| `ShortLinkTest` | Подсчёт переходов, блокировка по лимиту, истечение TTL, границы |
| `RepositoryTest` | Сохранение/поиск/удаление, изоляция по владельцу, `findAll` как снимок |
| `ShortenerServiceTest` | `create` (валидация + уникальность), `access`, `editLimit`, `delete`, `checkAndNotify`, права владельца |
| `EndToEndTest` | Полный жизненный цикл: create → visit → limit → notify → edit → delete; мультипользовательская изоляция |

## Лицензия

Учебный проект. Свободное использование в образовательных целях.

