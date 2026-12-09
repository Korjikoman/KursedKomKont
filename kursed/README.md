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

Далее запускаем Spring-проект. Все переменные окружения для него, которые нужно указать, находяться в aplication.yml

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
