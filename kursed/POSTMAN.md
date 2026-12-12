# Проверка API в Postman

## Запуск

В каталоге `kursed` запусти PostgreSQL и приложение с профилем `dev`.

```bash
docker compose up -d
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

В IntelliJ IDEA при запуске `KursedApplication` укажи `SPRING_PROFILES_ACTIVE=dev`. При необходимости добавь `POSTGRES_DB_URL`, `POSTGRES_DB_USERNAME` и `POSTGRES_DB_PASSWORD`. В `dev` приложение создаёт временную пару RSA-ключей, поэтому после перезапуска нужно войти заново. Для постоянных ключей см. [настройку запуска](README.md#ключи-jwt).

Импортируй [коллекцию КомКонт](postman/KomKont.postman_collection.json) и запусти **Run collection**. В начале каждой папки выполняется вход под нужной ролью. Папку «Администратор» запускай после «Приёмной комиссии», чтобы в коллекции уже были данные абитуриента. По умолчанию `baseUrl` — `http://localhost:8080`.

## Вход и обновление

В Postman выбери **No Auth** для `POST /auth/login` и отправь JSON.

```json
{
  "login": "demo.student",
  "password": "KomKont-local-2026"
}
```

Ответ `200` содержит `accessToken` на час и `refreshToken` на 30 дней. JWT подписан RSA-ключом через RS256. В `sub` записан `user_account.account_id`.

В защищённых запросах выбери **Authorization → Bearer Token** и вставь `accessToken`. В [Swagger](http://localhost:8080/swagger-ui.html) вставь этот токен в **Authorize**. Запрос `GET /auth/me` возвращает `{"accountId":"..."}` для любой авторизованной роли.

Когда access-токен истечёт, отправь `POST /auth/refresh` с **No Auth** и телом `{"refreshToken":"..."}`. Ответ содержит новый `accessToken`. Сохрани исходный refresh-токен до истечения его 30 дней. У refresh-токена есть отдельное назначение, а его срок считается от входа. Удаление аккаунта или всех его ролей закрывает доступ. Отзыв конкретного refresh-токена отдельно от аккаунта не предусмотрен.

Пароль демонстрационных аккаунтов в `dev` — `KomKont-local-2026`.

| Логин | Что проверяет |
| --- | --- |
| `demo.applicant` | Рейтинг и свой профиль |
| `demo.student` | Сведения об учёбе, оплату, справку и программу |
| `demo.accountant` | Договор, список студентов и должников |
| `demo.admissions` | Регистрацию, документы, зачисление и отчисление |
| `demo.admin` | Создание сотрудников, права и выдачу учётных записей |

## Абитуриент и студент

| Запрос | Что проверить |
| --- | --- |
| `GET /applicant/applicants/rating?professionCode=09.03.04` | `200`, массив `applicantsData` |
| `GET /applicant/profile` | `200`, имя «Анна» и серия паспорта `0120` под `demo.applicant` |
| `GET /student/info` | `200`, группа «ПИ-26-01» под `demo.student` |
| `GET /student/documents/payment` | `200`, оплаченная сумма, остаток и просроченный долг |
| `GET /student/documents/certificate` | `200`, HTML-файл в `certificate.content` в Base64 |
| `GET /student/program` | `200`, «Программная инженерия», срок обучения 4 года |

Для профиля и студенческих запросов достаточно токена. Бэкенд определяет студента по `student.account_id`. Для чужой роли ожидай `403`, для просроченного Bearer-токена — `401`.

## Бухгалтер

| Запрос | Что проверить |
| --- | --- |
| `GET /accountant/documents/payment/48371625?directionCode=09.03.04` | `200`, `totalCost: 720000` |
| `GET /accountant/report/allStudentsBySpeciality?specialityCode=09.03.04` | `200`, список в поле `student` |
| `GET /accountant/report/debtStudents?specialityCode=09.03.04` | `200`, список в поле `debtor` |
| `GET /accountant/report/debtStudents` | `200`, должники по всем специальностям |

## Приёмная комиссия

Для регистрации отправь `POST /applicant/documents/baseAdd` под `demo.admissions` с JSON-данными анкеты. Готовое тело есть в коллекции. Для повторной регистрации меняй номер паспорта и СНИЛС. Файл передаётся как JSON с `filename`, `contentType` и `content` в Base64. Если задан `size`, он должен совпадать с размером декодированного файла.

Ответ `201` содержит `createRequest.applicantId`, `createRequest.login` и `createRequest.password`. Эти логин и пароль можно сразу использовать в `POST /auth/login` и показать комиссии после нажатия «Добавить». Пароль сохраняется в базе в виде хеша.

| Запрос | Что передать |
| --- | --- |
| `POST /applicant/documents/add/{{newApplicantId}}` | `{"attestatNumber":"POSTMAN-01"}` |
| `PUT /applicant/documents/edit/{{newApplicantId}}` | Полная анкета |
| `PATCH /applicant/documents/edit/{{newApplicantId}}` | `{"placeOfBirth":"Тестоград"}` |
| `POST /applicant/documents/changeStatus` | `{"applicantId":"{{newApplicantId}}"}`. Возвращает `studentId` и добавляет роль студента к существующему аккаунту. |
| `POST /applicant/documents/expel` | `{"studentId":"{{newStudentId}}"}`. Снимает роль студента и сохраняет учебные и финансовые записи. |
| `DELETE /applicant/documents/deleteApplicant/{{newApplicantId}}` | Заголовок `Content-Type: application/json`. Для анкеты с заявлением или студенческой записью вернётся `409`. |

## Администратор

Все запросы отправляй с Bearer-токеном `demo.admin`.

| Запрос | Тело |
| --- | --- |
| `POST /admin/create/employee` | `{"login":"test.employee","password":"KomKont-test-employee","roles":[{"role":"ADMISSIONS","permission":"READ"}]}` |
| `GET /admin/employees/get` | JSON с `userId` или `login` сотрудника |
| `PATCH /admin/employees/change/` | `{"userData":{"login":"test.employee"},"roles":[{"role":"ACCOUNTANT","permission":"READ_WRITE"}]}` |
| `POST /admin/portalAccount/create` | `{"applicantId":"{{newApplicantId}}","login":"test.portal","password":"KomKont-test-employee","role":"APPLICANT"}` |

При замене ролей передавай непустой список `roles`. Для сотрудника с одной ролью можно передать только `role` или `permission` вместе с `userData`.
