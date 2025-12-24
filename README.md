# ДЗ-4

**ФИО:** Матусевич Дмитрий Сергеевич  
**Группа:** БПИ-243  
**Вариант:** I (Frontend на +2 балла)

## Описание

Асинхронная микросервисная архитектура интернет-магазина с обработкой платежей через Kafka.

## Технологии

- Java 21
- Spring Boot
- Spring Cloud Gateway
- Apache Kafka
- PostgreSQL
- Docker

## Запуск проекта

### Вариант 1: Полная сборка в Docker

Gradle собирает проект внутри Docker-контейнеров (multi-stage build).

```bash
docker compose up -d --build
```

**Особенности:**
- Не требует локальной установки Java/Gradle
- Первый запуск или после изменения кода: ~5-10 минут
- Повторный запуск без изменений: ~30 секунд (используется кэш Docker)

**Сброс кэша (если нужен полный пересборк):**
```bash
docker compose build --no-cache
docker compose up -d
```

### Вариант 2: Быстрая сборка

Gradle собирает проект локально, Docker копирует готовые JAR-файлы.

```bash
# Сборка локально
gradlew clean build

# Запуск с готовыми JAR
docker compose -f docker-compose.fast.yml up -d --build
```

**Особенности:**
- Требует Java 21 и Gradle на локальной машине
- Время: ~1-2 минуты
- Удобно для разработки

### Остановка

```bash
docker compose down
```

### Полная очистка

```bash
# Удаляет контейнеры и volumes (база данных)
docker compose down -v
```

## Доступ к сервисам

| Сервис | Адрес |
|--------|-------|
| Frontend | http://localhost:3000 |
| API Gateway | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Orders Service | http://localhost:8081 |
| Payments Service | http://localhost:8082 |

## Swagger UI

Документация API: http://localhost:8080/swagger-ui.html

В правом верхнем углу выберите сервис из списка:
- **Сервис Заказов** (Orders Service)
- **Сервис Платежей** (Payments Service)

## Архитектура

### Компоненты

- **Orders Service** - создание и управление заказами
- **Payments Service** - управление балансом пользователей
- **API Gateway** - единая точка входа
- **Frontend** - веб-интерфейс
- **Kafka** - брокер сообщений
- **PostgreSQL** - база данных (2 схемы: orders_db, payments_db)

### Паттерны

**Transactional Outbox (Orders Service):**
- Запись заказа и события в одной транзакции
- Scheduler отправляет pending события в Kafka каждые 2 секунды
- Гарантия отправки события

**Transactional Inbox (Payments Service):**
- Проверка `processed_messages` перед обработкой
- Идемпотентная обработка платежей
- Exactly-once semantics

### Kafka Topics

- `orders.topic` - Orders → Payments
- `orders.result.topic` - Payments → Orders

## Функционал

### Базовые требования (8 баллов)

**Payments Service:**
- `GET /api/v1/payments/balance?userId={id}` - баланс (автосоздание счета)
- `POST /api/v1/payments/topup?userId={id}&amount={amount}` - пополнение

**Orders Service:**
- `POST /api/v1/orders` - создание (body: `{"userId": 1, "amount": 500}`)
- `GET /api/v1/orders/{id}` - получение по ID
- `GET /api/v1/orders?userId={id}` - список заказов

**Асинхронность:**
- Обработка через Kafka
- Статусы: NEW → FINISHED / CANCELLED

**Exactly-Once:**
- Transactional Outbox/Inbox
- Дедупликация через `processed_messages`

### Вариант I - Frontend (+2 балла)

http://localhost:3000

- Отображение баланса
- Пополнение счета
- Создание заказов
- История заказов (сортировка по дате)
- Цветовая индикация статусов