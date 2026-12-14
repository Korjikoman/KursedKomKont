# ИС "КомКонт"

## Запуск

Пример `.env` для docker-compose:

```dotenv
POSTGRES_PORT=5432
POSTGRES_USER=user
POSTGRES_PASSWORD=user
```

Из каталога проекта:

```bash
docker compose up --build
```

Далее запусти Spring-проект. Параметры подключения к PostgreSQL перечислены в `src/main/resources/application.yml`.

Открой [КомКонт](http://localhost:8080/). Spring отдаёт HTML, CSS и JavaScript вместе с API. Для локального входа используется профиль `dev`.

## Ключи JWT

Для локальной проверки запусти приложение с `SPRING_PROFILES_ACTIVE=dev`. Оно создаст временную пару RSA-ключей при запуске. Чтобы токены переживали перезапуск, задай постоянную пару ключей. Вне профиля `dev` она обязательна.

```bash
mkdir -p "$HOME/.komkont"
chmod 700 "$HOME/.komkont"
umask 077
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "$HOME/.komkont/jwt-private.pem"
openssl pkey -in "$HOME/.komkont/jwt-private.pem" -pubout -out "$HOME/.komkont/jwt-public.pem"
```

Передай приложению пути к файлам через `KOMKONT_JWT_PRIVATE_KEY` и `KOMKONT_JWT_PUBLIC_KEY`. Оставь закрытый ключ вне репозитория. При запуске через IntelliJ IDEA укажи эти переменные в конфигурации запуска. Для создания первого администратора можно также передать `KOMKONT_ADMIN_LOGIN` и `KOMKONT_ADMIN_PASSWORD`.

## Остановка

1) Останавливаем Spring проект

2) Удаляем контейнеры: 
```bash
docker compose down
```

Данные сохраняются в томе. Команда `docker compose down -v` удаляет том
вместе со всеми данными; используйте её для намеренного сброса базы.

## Проверка API

[Примеры всех запросов и запуск Postman](POSTMAN.md)
