# TherdTask

Full-stack проект: Ktor backend + Android (Jetpack Compose) клиент.

## Что реализовано

- Backend на Ktor:
- JWT аутентификация (`/api/auth/register`, `/api/auth/login`)
- H2 база с 3 связанными таблицами: `users`, `categories`, `tasks`
- CRUD для `tasks` и `categories` (под JWT)
- Обработка ошибок через `StatusPages`
- Логирование через Logback
- Переменные окружения через `.env`
- Unit и integration тесты + JaCoCo coverage verification (`>= 60%`)

- Android клиент:
- MVVM (отдельные `ViewModel` для auth/list/detail/edit экранов)
- Repository pattern
- `StateFlow` для UI state
- Ktor HTTP Client + ContentNegotiation + Auth Bearer plugin
- Обработка 401/404 и loading/error states
- 4 экрана: Login/Register, список задач, детальный экран, создание/редактирование
- JWT хранится в DataStore, есть автологин и logout

## Требования

- JDK 17+
- Android Studio (для запуска клиента)

## Переменные окружения

Скопируйте `.env.example` в `.env` и при необходимости измените:

- `PORT`
- `JWT_SECRET`, `JWT_ISSUER`, `JWT_AUDIENCE`, `JWT_REALM`
- `DB_URL`, `DB_USER`, `DB_PASSWORD`
- `CORS_ANY_HOST`, `CORS_HOST`

## Запуск backend

```bash
cd app/src/server
../../../gradlew run
```

Сервер будет доступен на `http://localhost:18080`.

## Тесты и покрытие backend

```bash
cd app/src/server
../../../gradlew test jacocoTestReport jacocoTestCoverageVerification
```

HTML-отчёт coverage:

`app/src/server/build/reports/jacoco/test/html/index.html`

## Запуск Android

1. Откройте проект в Android Studio.
2. Убедитесь, что backend запущен.
3. Запустите приложение на эмуляторе/устройстве.

По умолчанию клиент использует `http://10.0.2.2:18080` (эмулятор Android до localhost хоста).

## API коллекция

Postman коллекция:

`postman/TherdTask.postman_collection.json`
# 4ktKotlin
