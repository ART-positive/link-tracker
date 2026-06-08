## LinkTracker

LinkTracker – Telegram-бот, который отслеживает изменения на веб-страницах и оперативно информирует пользователя о них.

Это шаблон проекта, который вам необходимо взять за основу для разработки своей системы.
В данном файле должна находиться инструкция для ассистента по запуску и настройке бота.

Полезную для разработки проекта информацию вы можете найти в файле [HELP.md](./HELP.md).

### Запуск и выполнение команд

Используем Maven для автоматической сборки проекта.

Перед запуском `scrapper`, `ai-agent` и `bot` поднимаем PostgreSQL, Kafka и Valkey:

```shell
docker compose up -d postgres kafka-1 kafka-2 kafka-3 kafka-init kafka-ui valkey-1 valkey-2 valkey-3
```

Миграции Liquibase лежат в каталоге `migrations/` и применяются приложением при старте `scrapper`.

По умолчанию `scrapper` отправляет сырые уведомления в `ai-agent` через Kafka, а `ai-agent` после фильтрации и суммаризации отправляет обработанные уведомления в `bot`.
Для локального просмотра сообщений доступен Kafka UI:

```text
http://localhost:8090
```

Топики `link.raw-updates` и `link.processed-updates` создаются сервисом `kafka-init`: 3 partitions и replication factor 3. Партиции позволяют распределять обработку уведомлений между consumer'ами, replication factor 3 соответствует трём брокерам и сохраняет данные при падении одного брокера.

AI Agent читает обновления из `link.raw-updates`, фильтрует их по стоп-словам, исключённым авторам и минимальной длине текста. Если описание длиннее настроенного порога, то текст обрезается до `threshold` символов и дополняется `...`. Прошедшие обработку сообщения публикуются в `link.processed-updates`.

Valkey используется для кэширования ответа Scrapper API `GET /list`. Ключ строится по заголовку `Tg-Chat-Id` в формате `links:{chatId}`, значение хранится в JSON. TTL задаётся через конфигурацию. Кэш инвалидируется при добавлении и удалении ссылки пользователя.

Для исходящих HTTP-запросов настроены timeout, retry и circuit breaker через Resilience4j. Rate limiting работает на публичных endpoint Scrapper по IP и возвращает HTTP 429 при превышении лимита. Если Bot недоступен, Scrapper выполняет fallback и отправляет уведомление через Kafka.

### Основные переменные окружения:

|         Переменная         |                       Значение по умолчанию                       |
|----------------------------|-------------------------------------------------------------------|
| `ACCESS_TYPE`              | `SQL`, можно переключить на `ORM`                                 |
| `MESSAGE_TRANSPORT`        | `KAFKA`, можно переключить на `HTTP`                              |
| `SCRAPPER_DB_URL`          | `jdbc:postgresql://localhost:5432/link_tracker`                   |
| `SCRAPPER_DB_USERNAME`     | `link_tracker`                                                    |
| `SCRAPPER_DB_PASSWORD`     | `link_tracker`                                                    |
| `KAFKA_BOOTSTRAP_SERVERS`  | `localhost:19092,localhost:19093,localhost:19094`                 |
| `KAFKA_UPDATES_TOPIC`      | `link.raw-updates` для Scrapper, `link.processed-updates` для Bot |
| `AI_AGENT_RAW_TOPIC`       | `link.raw-updates`                                                |
| `AI_AGENT_PROCESSED_TOPIC` | `link.processed-updates`                                          |
| `VALKEY_HOST`              | `localhost`                                                       |
| `VALKEY_PORT`              | `6379`                                                            |
| `BOT_UPDATES_URL`          | `http://localhost:8080/updates`                                   |
| `GITHUB_TOKEN`             | токен GitHub API                                                  |
| `STACKOVERFLOW_KEY`        | ключ StackOverflow API                                            |

Дополнительные настройки scheduler, cache TTL, AI-фильтрации, timeout, retry, circuit breaker и rate limit имеют безопасные значения по умолчанию в `application.yaml` соответствующего сервиса и могут быть переопределены через переменные окружения при необходимости.

Собираем проект и проверяем его корректность:

```shell
mvn clean verify
```

Автоматически форматируем код:

```shell
mvn spotless:apply
```

Можем отдельно запустить тесты:

```shell
mvn test
```

Проверка Kafka-интеграции через Testcontainers:

```shell
mvn -Denforcer.skip=true -pl bot -am -Dtest=ScrapperKafkaBotIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Проверка кэширования `GET /links` в Valkey через Testcontainers:

```shell
mvn -Denforcer.skip=true -pl scrapper -Dtest=LinkListCacheTest test
```

Проверка AI Agent: фильтрация, суммаризация и Kafka `link.raw-updates -> link.processed-updates` через Testcontainers:

```shell
mvn -pl ai-agent -am test
```

Не забываем проверить код линтерами:

```shell
mvn clean compile -am spotless:check modernizer:modernizer spotbugs:check pmd:check pmd:cpd-check
```

### Описание проделанной работы согласно основным требованиям

#### ДЗ 3: Работа с базой данных, часть 1

Сделал PostgreSQL-хранилище вместо in-memory, SQL-миграции Liquibase, CRUD-слой для чатов, ссылок, подписок и тегов, две реализации доступа к данным (`SQL` и `ORM`) с выбором через конфигурацию.

- [x] FR-1.1: приложение сохраняет пользователей, ссылки, подписки и теги в PostgreSQL между перезапусками
- [x] FR-1.2: реализованы CRUD-операции для работы с данными
- [x] NFR: PostgreSQL поднимается через `compose.yaml`
- [x] NFR: тесты используют PostgreSQL через Testcontainers
- [x] NFR: миграции написаны на SQL и лежат в каталоге `migrations/`
- [x] NFR: миграции применяются через Liquibase при старте `scrapper`
- [x] NFR: реализованы две реализации репозитория: raw SQL и ORM/JPA
- [x] NFR: выбор реализации задаётся конфигурацией `ACCESS_TYPE=SQL|ORM`
- [x] NFR: операции с несколькими таблицами выполняются в транзакциях
- [x] Tests: CRUD и duplicate-сценарии покрыты тестами
- [x] Tests: ORM-режим отдельно проверяется через `OrmLinkServiceTest`

#### ДЗ 4: Работа с базой данных, часть 2

Добавил бизнес-логику Scrapper для пакетной проверки ссылок, обработку GitHub и StackOverflow обновлений, формирование сообщений с требуемыми полями и отдельную абстракцию отправки уведомлений.

- [x] FR-2.1: Scrapper реагирует на новые GitHub Issue/PR
- [x] FR-2.1: Scrapper реагирует на новые StackOverflow ответы/комментарии
- [x] FR-2.2: сообщение содержит название/тему обновления
- [x] FR-2.2: сообщение содержит автора
- [x] FR-2.2: сообщение содержит время создания
- [x] FR-2.2: сообщение содержит preview до 200 символов
- [x] NFR: ссылки загружаются пакетами, размер батча задаётся через `SCHEDULER_BATCH_SIZE`
- [x] NFR: ошибка обработки одной ссылки не прерывает обработку остальных
- [x] NFR: планировщик и отправка уведомлений разделены по сервисам
- [x] NFR: объявлен интерфейс `MessageSender`
- [x] Tests: Scheduler, GitHubClient и StackOverflowClient покрыты тестами

#### ДЗ 5: Асинхронное взаимодействие через Kafka

Реализовал Kafka для уведомлений Scrapper -> Bot, JSON-сообщения, Kafka-кластер из трёх брокеров в `compose.yaml`, создание topic при старте и интеграционные тесты через Testcontainers.

- [x] FR: Scrapper может отправлять уведомления в Kafka
- [x] FR: Bot получает уведомления из Kafka
- [x] NFR: сообщения передаются в JSON-формате
- [x] NFR: транспорт уведомлений задаётся конфигурацией `MESSAGE_TRANSPORT`
- [x] NFR: по умолчанию используется Kafka
- [x] NFR: Kafka bootstrap servers и topic задаются в конфигурации
- [x] NFR: `compose.yaml` содержит Kafka-кластер из трёх брокеров
- [x] NFR: Kafka topic создаётся при старте `kafka-init`
- [x] Tests: Kafka producer/consumer покрыты Testcontainers-тестами
- [x] Tests: есть integration-тест Scrapper -> Kafka -> Bot

#### ДЗ 6: Кэширование в Valkey

Сделал кэширование списка ссылок пользователя в Valkey с TTL, JSON-значением, ключом по `Tg-Chat-Id`, инвалидацией при изменении подписок и тестами через Testcontainers.

- [x] FR: Scrapper API `GET /list` кэшируется в Valkey
- [x] NFR: ключ кэша строится по `Tg-Chat-Id` в формате `links:{chatId}`
- [x] NFR: значение кэша хранится как JSON тела ответа
- [x] NFR: параметры подключения к Valkey вынесены в конфигурацию
- [x] NFR: TTL кэша задаётся через `LINKS_CACHE_TTL`
- [x] NFR: кэш инвалидируется при добавлении ссылки
- [x] NFR: кэш инвалидируется при удалении ссылки
- [x] NFR: `compose.yaml` содержит три Valkey-ноды
- [x] Tests: кэширование, TTL и инвалидация покрыты Testcontainers-тестами

#### ДЗ 7: Отказоустойчивость приложения

Добавил timeout, retry с constant backoff, circuit breaker, rate limiting по IP и fallback HTTP -> Kafka для отправки уведомлений при недоступности Bot.

- [x] FR-1: внешний HTTP-запрос завершается timeout при превышении лимита ожидания
- [x] FR-2: retry выполняется для retryable HTTP-статусов
- [x] FR-3: retry не выполняется для non-retryable HTTP-статусов
- [x] FR-4: при превышении лимита запросов с IP возвращается HTTP 429
- [x] FR-5: Circuit Breaker переходит в OPEN при превышении уровня ошибок
- [x] FR-6: в OPEN вызовы завершаются без обращения к внешнему сервису
- [x] FR-7: после `waitDurationInOpenState` выполняются HALF_OPEN-пробы
- [x] FR-8: успешные HALF_OPEN-пробы переводят Circuit Breaker в CLOSED
- [x] FR-9: неуспешные HALF_OPEN-пробы возвращают Circuit Breaker в OPEN
- [x] FR-10: при недоступности HTTP-уведомлений используется Kafka fallback
- [x] NFR: timeout, retry, circuit breaker и rate limit настраиваются через конфигурацию
- [x] NFR: retry использует constant backoff
- [x] NFR: retryable HTTP-статусы задаются в конфигурации
- [x] NFR: Circuit Breaker работает со sliding window
- [x] NFR: используются библиотечные реализации Resilience4j
- [x] Tests: timeout, retry, circuit breaker, rate limiting и fallback покрыты тестами

#### ДЗ 8: AI Agent Service, получение и обработка сообщений

Добавил отдельный AI Agent Service, который читает сырые обновления из Kafka, фильтрует их по стоп-словам, авторам и минимальной длине, суммаризирует длинные описания заглушкой и публикует обработанные сообщения для Bot.

- [x] FR-1: AI Agent получает события из Kafka topic `link.raw-updates`
- [x] FR-2: AI Agent фильтрует обновления по стоп-словам
- [x] FR-3: AI Agent фильтрует обновления по исключённым авторам
- [x] FR-4: AI Agent игнорирует обновления меньше минимальной длины
- [x] FR-5: AI Agent суммаризирует длинные обновления заглушкой
- [x] NFR: коммуникация Scrapper -> AI Agent -> Bot выполняется через Kafka
- [x] NFR: фильтрация и суммаризация задаются через конфигурацию `ai-agent`
- [x] NFR: AI Agent публикует обработанные сообщения в `link.processed-updates`
- [x] Tests: unit-тесты покрывают фильтрацию и суммаризацию
- [x] Tests: integration-тест через Testcontainers проверяет корректное сообщение
- [x] Tests: integration-тест проверяет некорректный JSON/структуру без падения сервиса

### Подробная демонстрация выполненной работы:

#### Порты сервисов:

|       Сервис       | Порт  |
|--------------------|-------|
| Bot                | 8080  |
| Scrapper           | 8081  |
| AI Agent           | 8082  |
| Frontend эмулятора | 3000  |
| Backend эмулятора  | 3001  |
| Kafka UI           | 8090  |
| Kafka broker 1     | 19092 |
| Kafka broker 2     | 19093 |
| Kafka broker 3     | 19094 |
| Valkey primary     | 6379  |
| Valkey replica 1   | 6380  |
| Valkey replica 2   | 6381  |

#### Команды бота:

|  Команда   |           Описание            |
|------------|-------------------------------|
| `/start`   | Начать работу с ботом         |
| `/help`    | Показать список команд        |
| `/track`   | Начать отслеживание ссылки    |
| `/untrack` | Прекратить отслеживание       |
| `/list`    | Показать отслеживаемые ссылки |
| `/cancel`  | Отменить текущий диалог       |
| `/skip`    | Пропустить ввод тегов         |

Видео-демонстрация работы бота по первому модулю: [link](https://drive.google.com/file/d/1OqlJbXwlHpVxgIzhYC_7WUZKQjAH3SvY/view?usp=sharing)

Всё постарался реализовать согласно тз:

- Команды `/track`, `/untrack`, `/list`, `/start`, `/help`, вспомогательные `/skip`, `/cancel`
- Токен бота и ключи доступа задаю через переменные окружения запуска (environment variables)
- Обработка корректных и некорректных ссылок, валидация, проверка дубликатов с уведомлением
- Просмотр активных подписок, с возможностью фильтрации по тегам
- Реализовал scrapper, с фоновым отслеживанием обновлений по ссылкам, частота отслеживания задаётся через SCHEDULER_INTERVAL
- Основные процессы сопровождаются структурным логированием в формате [ECS](https://docs.spring.io/spring-boot/reference/features/logging.html#features.logging.structured.ecs)
- Реализовал юнит тесты для основных классов bot и scrapper
- Scrapper публикует сырые обновления в Kafka topic `link.raw-updates`
- AI Agent читает сырые обновления из Kafka, фильтрует по стоп-словам/авторам/минимальной длине, суммаризирует длинные описания и публикует результат в `link.processed-updates`
- Bot получает обработанные обновления из Kafka topic `link.processed-updates`
- Scrapper кэширует список ссылок пользователя в Valkey с TTL и инвалидирует кэш при изменении подписок
- Локально отключаю авторегистрацию команд, так как в эмуляторе нет поддержки данной функции (см. демонстрацию)

