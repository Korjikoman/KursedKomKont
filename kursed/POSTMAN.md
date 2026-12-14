# Проверка API в Postman

## Запуск

В каталоге `kursed` запусти PostgreSQL и приложение с профилем `dev`.

```bash
docker compose up -d
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

В IntelliJ IDEA при запуске `KursedApplication` укажи `SPRING_PROFILES_ACTIVE=dev`. При необходимости добавь `POSTGRES_DB_URL`, `POSTGRES_DB_USERNAME` и `POSTGRES_DB_PASSWORD`. В `dev` приложение создаёт временную пару RSA-ключей, поэтому после перезапуска нужно войти заново. Для постоянных ключей см. [настройку запуска](README.md#ключи-jwt).

В Postman используй базовый адрес `http://localhost:8080`. Для каждого раздела сначала войди под нужной ролью.

## Вход и обновление

В Postman выбери **No Auth** для `POST /auth/login` и отправь JSON.

```json
{
  "login": "student",
  "password": "Kedr7!Volna42#"
}
```

Ответ `200` содержит `accessToken` на час и `refreshToken` на 30 дней. JWT подписан RSA-ключом через RS256. В `sub` записан `user_account.account_id`.

В защищённых запросах выбери **Authorization → Bearer Token** и вставь `accessToken`. В [Swagger](http://localhost:8080/swagger-ui.html) вставь этот токен в **Authorize**. Запрос `GET /auth/me` возвращает `{"accountId":"..."}` для любой авторизованной роли.

Когда access-токен истечёт, отправь `POST /auth/refresh` с **No Auth** и телом `{"refreshToken":"..."}`. Ответ содержит новый `accessToken`. Сохрани исходный refresh-токен до истечения его 30 дней. У refresh-токена есть отдельное назначение, а его срок считается от входа. Удаление аккаунта или всех его ролей закрывает доступ. Отзыв конкретного refresh-токена отдельно от аккаунта не предусмотрен.

Пароль перечисленных учётных записей в `dev` — `Kedr7!Volna42#`.

| Логин | Что проверяет |
| --- | --- |
| `applicant` | Рейтинг и свой профиль |
| `student` | Сведения об учёбе, оплату, справку и программу |
| `accountant` | Договор, список студентов и должников |
| `admissions` | Регистрацию, документы, зачисление и отчисление |
| `admin` | Создание сотрудников, права и выдачу учётных записей |

Профиль `dev` также добавляет 15 абитуриентов кампании 2026/2027 с баллами экзаменов и тремя приоритетами. Для логинов от `applicant.2026.01` до `applicant.2026.15` используется тот же пароль.

## Абитуриент и студент

| Запрос | Что проверить |
| --- | --- |
| `GET /applicant/applicants/rating?professionCode=09.03.04` | `200`, массив `applicantsData` |
| `GET /applicant/profile` | `200`, имя «Анна» и серия паспорта `0120` под `applicant` |
| `GET /student/info` | `200`, группа «ПИ-26-01» под `student` |
| `GET /student/documents/payment` | `200`, оплаченная сумма, остаток и просроченный долг |
| `GET /student/documents/certificate` | `200`, HTML-файл в `certificate.content` в Base64 |
| `GET /student/program` | `200`, «Программная инженерия», срок обучения 4 года |

Для профиля и студенческих запросов достаточно токена. Бэкенд определяет студента по `student.account_id`. Для чужой роли ожидай `403`, для просроченного Bearer-токена — `401`.

## Бухгалтер

| Запрос | Что проверить |
| --- | --- |
| `GET /accountant/documents/payment/48371625?directionCode=09.03.04` | `200`, `totalCost: 720000` |
| `POST /accountant/documents/payment/{{newStudentId}}` | `{"paymentPeriodicity":"SEMESTER"}`. Допустимы `MONTHLY`, `SEMESTER`, `YEARLY`, `FULL_TERM`. Ответ `201` содержит реквизиты договора и периодичность. Для повторного заключения вернётся `409`. |
| `GET /accountant/report/allStudentsBySpeciality?specialityCode=09.03.04` | `200`, список в поле `student` |
| `GET /accountant/report/studentsByContract?hasContract=false` | Действующие студенты без договора. Для списка с договорами передай `hasContract=true`. |
| `GET /accountant/report/debtStudents?specialityCode=09.03.04` | `200`, список в поле `debtor` |
| `GET /accountant/report/debtStudents` | `200`, действующие студенты с остатком к оплате по всем специальностям. `paymentPeriodicity` показывает периодичность оплаты. `debt` содержит рассчитанную просрочку или `null`, если график неизвестен. |

## Приёмная комиссия

Для регистрации отправь `POST /applicant/documents/baseAdd` под `admissions` с JSON-данными анкеты. Для повторной регистрации меняй номер паспорта и СНИЛС. Файл передаётся как JSON с `filename`, `contentType` и `content` в Base64. Если задан `size`, он должен совпадать с размером декодированного файла.

В `programPriorities` передай массив из трёх UUID программ в порядке предпочтения. Каталог выдаёт `GET /admissions/programs`. Например, `"programPriorities": ["1bb0078c-daae-5377-87a3-67bf4b0a62ba", "5e46b1ee-f77f-57fa-8b4d-d39d840851d6", "a4e3c17d-84c3-5064-b2fa-63fe8bed911e"]`.

Результаты можно передать сразу или сохранить через `PATCH /applicant/documents/edit/{{newApplicantId}}`. Например, `{"examResults":[{"examType":"Математика","score":85,"examYear":2026}]}`. При изменении баллов передавай весь список, который должен остаться. Если меняешь только анкету, пропусти `examResults`, чтобы сохранить прежние баллы. В рейтинг входят абитуриенты с открытым заявлением и баллами за год кампании. Средний балл в профиле считается по всем сохранённым результатам.

Ответ `201` содержит `createRequest.applicantId`, `createRequest.login` и `createRequest.password`. Эти логин и пароль можно сразу использовать в `POST /auth/login` и показать комиссии после нажатия «Добавить». Пароль сохраняется в базе в виде хеша.

| Запрос | Что передать |
| --- | --- |
| `POST /admissions/applicants/search` | Одно или несколько полей из `name`, `surname`, `patronymic`, `passportSeries`, `passportNumber`, `snilsNumber`, `directionCode`. Например, `{"directionCode":"09.03.04"}` находит абитуриентов с открытыми заявлениями, в том числе до ввода баллов. |
| `GET /admissions/students` | Список действующих студентов с номерами билетов, направлениями, группами и датами зачисления |
| `GET /admissions/exam-subjects` | Названия предметов для выбора при заполнении результатов |
| `GET /admissions/applicants/{{newApplicantId}}/priorities` | Сохранённые направления с приоритетами |
| `GET /admissions/applicants/{{newApplicantId}}/enrollment-groups` | Группы для программ открытого заявления и года его кампании. Выбери `groupId` из строки с нужным `programId`. |
| `POST /applicant/documents/add/{{newApplicantId}}` | `{"attestatNumber":"POSTMAN-01"}` |
| `PUT /applicant/documents/edit/{{newApplicantId}}` | Полная анкета |
| `PATCH /applicant/documents/edit/{{newApplicantId}}` | `{"placeOfBirth":"Тестоград"}` |
| `POST /applicant/documents/changeStatus` | `{"applicantId":"{{newApplicantId}}","programId":"5e46b1ee-f77f-57fa-8b4d-d39d840851d6","groupId":"0a0808ac-e529-564f-8231-e9038a376f69"}`. Ответ содержит `studentId`, восьмизначный номер билета `recordBookNumber` и название группы `group`. |
| `POST /applicant/documents/expel` | `{"studentId":"{{newStudentId}}"}`. Снимает роль студента и сохраняет учебные и финансовые записи. |
| `DELETE /applicant/documents/deleteApplicant/{{newApplicantId}}` | Заголовок `Content-Type: application/json`. Для анкеты с закрытым заявлением или студенческой записью вернётся `409`. |

## Администратор

Все запросы отправляй с Bearer-токеном `admin`.

| Запрос | Тело |
| --- | --- |
| `POST /admin/create/employee` | `{"login":"employee.example","password":"Sosna9!Reka47","roles":[{"role":"ADMISSIONS","permission":"READ"}]}` |
| `GET /admin/employees/get` | JSON с `userId` или `login` сотрудника |
| `PATCH /admin/employees/change/` | `{"userData":{"login":"employee.example"},"roles":[{"role":"ACCOUNTANT","permission":"READ_WRITE"}]}` |
| `PATCH /admin/employees/{{employeeId}}/credentials` | `{"login":"employee.new","password":"Ozero7!Vesna64"}`. Можно передать только логин или только пароль. |
| `DELETE /admin/employees/{{employeeId}}` | Без тела. Ответ `204` после удаления сотрудника. |
| `POST /admin/portalAccount/create` | `{"applicantId":"{{newApplicantId}}","login":"applicant.portal","password":"Sosna9!Reka47","role":"APPLICANT"}` |

При замене ролей передавай непустой список `roles`. Для сотрудника с одной ролью можно передать только `role` или `permission` вместе с `userData`.
