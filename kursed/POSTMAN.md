# Проверка API в Postman

## Запуск

В каталоге `kursed` запусти PostgreSQL и приложение с профилем `dev`.

```bash
docker compose up -d
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

В IntelliJ IDEA можно запустить `KursedApplication` с переменной окружения `SPRING_PROFILES_ACTIVE=dev`. Если у PostgreSQL заданы другие порт или реквизиты подключения, передай приложению `POSTGRES_DB_URL`, `POSTGRES_DB_USERNAME` и `POSTGRES_DB_PASSWORD`. При старте Liquibase применит миграции к выбранной базе.

В Postman выбери **Import** и укажи [коллекцию КомКонт](postman/KomKont.postman_collection.json). Её можно запустить целиком через **Run collection** или открывать запросы вручную. Выполняй папки «Приёмная комиссия» и «Администратор» по порядку. Коллекция сохраняет UUID созданного абитуриента и сотрудника, а последующие запросы подставляют их в URL. Пароль, роли, тела и ожидаемые HTTP-статусы уже заданы.

Swagger доступен по адресу [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html). В **Authorize** введи логин и пароль выбранной роли. [Описание OpenAPI](http://localhost:8080/v3/api-docs)

## Данные из миграций

Пароль всех перечисленных учётных записей в профиле `dev` — `KomKont-local-2026`.

| Логин | Что проверяет |
| --- | --- |
| `demo.applicant` | Рейтинг и свой профиль |
| `demo.accountant` | Договор, список студентов и должников |
| `demo.student` | Оплату, факультет, справку и программу |
| `demo.admissions` | Регистрацию, загрузку и замену документов |
| `demo.admin` | Создание сотрудников, права и выдачу учётных записей |

| Переменная коллекции | Пример |
| --- | --- |
| `applicantId` | `d90a72ce-bf2c-5e0d-9fb9-836159aacf31` |
| `studentId` | `19f03b95-4440-5ea0-a6b4-61c91888876e` |
| `studentNumber` | `48371625` |
| `directionCode` | `09.03.04` |
| `specialtyId` | `61db0f16-d1fd-510b-88ee-314796504527` |

При ручной настройке выбери **Authorization → Basic Auth**. Для JSON-запросов выбери **Body → raw → JSON**. В примерах ниже пути начинаются после `http://localhost:8080`.

## Абитуриент

| Запрос | Что проверить |
| --- | --- |
| `GET /applicants/rating?professionCode=09.03.04` | `200` и массив `applicantsData` с ФИО, СНИЛС, приоритетом и суммой баллов. Доступен и прежний путь `/applicant/applicants/rating`. Для выборки по UUID можно передать `specialtyId`. |
| `GET /applicant/{{applicantId}}/profile` | `200`, имя «Анна», серия паспорта `0120` и средний балл. Поддерживается прежний путь `/applicant/profile/{{studentId}}`. У файлов без загрузки значение `null`. |
| Любой из этих запросов без авторизации | `403` с `isError: true`. Чужой профиль под ролью абитуриента также возвращает `403`. |

## Бухгалтер

| Запрос | Что проверить |
| --- | --- |
| `GET /accountant/documents/payment/{{studentId}}?directionCode=09.03.04` | `200`, данные договора, срок в днях и `totalCost: 720000`. Если опустить `directionCode`, вернутся данные последнего договора студента. |
| `GET /booker/report/allStudentsBySpeciality?specialityCode={{specialtyId}}` | `200`, список студентов специальности, их средние баллы, сумма баллов и оплата за текущий год. |
| `GET /accountant/report/debtStudents?specialityCode=09.03.04` | `200`, положительные суммы просроченного долга по указанной специальности. |
| `GET /accountant/report/debtStudents` | `200`, должники по всем специальностям, отсортированные по убыванию долга. |

Оба отчёта принимают UUID или код в `specialityCode`. Размер долга зависит от текущей даты PostgreSQL. `debtAmount: null` в отчёте студента означает, что по имеющимся данным график определить нельзя.

## Студент

В `studentId` можно подставить UUID или номер студенческого билета.

| Запрос | Что проверить |
| --- | --- |
| `GET /student/{{studentId}}/documents/payment?studentNumber=48371625` | `200`, сумма полученных платежей, остаток, просроченный долг и последний полностью оплаченный период в формате `ГГГГ-ММ`. |
| `GET /student/info/{{studentId}}` | `200`, `Faculty`, `Napravlenie`, `group: "ПИ-26-01"` и средний балл. |
| `GET /student/{{studentId}}/documents/certificate` | `200`, объект `certificate` с HTML-файлом в Base64. Декодируй `certificate.content`, сохрани его как `study-certificate.html` и открой в браузере для просмотра или печати. |
| `GET /student/{{studentId}}/program` | `200`, «Программная инженерия», срок обучения 4 года и очная форма. |

В исходном описании платежи и программа использовали один URL. Программа доступна по отдельному маршруту `/program`. Текстовые коды, UUID в запросах и строки для номеров с ведущими нулями соответствуют типам данных в PostgreSQL. Параметры чтения можно задавать в строке запроса. Для маршрутов из исходной спецификации также поддерживаются необязательные JSON-тела GET.

## Приёмная комиссия

Для файлов отправляй JSON с именем, MIME-типом и Base64. `size` можно пропустить. Если он передан, он должен совпадать с количеством байтов после декодирования. Лимит одного файла — 5 МБ.

```json
{
  "filename": "test.txt",
  "contentType": "text/plain",
  "size": 4,
  "content": "VGVzdA=="
}
```

Пример основных данных для `POST /applicant/documents/baseAdd`. Для повторной регистрации меняй номер паспорта и СНИЛС. Коллекция делает это автоматически.

```json
{
  "passportSeries": "9992",
  "passportNumber": "900012",
  "kemVidan": "Учебный отдел",
  "dataVidachi": "2024-01-15",
  "codePodrazdelenia": "000-001",
  "name": "Алексей",
  "surname": "Тестов",
  "patronymic": "Иванович",
  "Gender": 1,
  "placeOfBirth": "Примерск",
  "birthDate": "2007-03-12",
  "address": "г. Примерск, ул. Учебная, д. 1",
  "snilsNumber": "999-929-000 12",
  "pasportFile": {
    "filename": "test.txt",
    "contentType": "text/plain",
    "size": 4,
    "content": "VGVzdA=="
  }
}
```

| Запрос | Тело и ожидаемый результат |
| --- | --- |
| `POST /applicant/documents/baseAdd` | Основные данные. `201` и новый `applicantId`. |
| `POST /applicant/documents/baseAdd/{{newApplicantId}}` | Основные данные и при необходимости `pasportFile`, `snilsFile`, `attestatFile`. `200`. |
| `POST /applicant/documents/add/{{newApplicantId}}` | `{"attestatNumber":"POSTMAN-01"}` и при необходимости `attestatFile`, `attestatUploadDate`. `200`. |
| `PUT /applicant/documents/edit/{{newApplicantId}}` | Основные данные целиком и передаваемые файлы. Например, добавь `"attestatNumber":"POSTMAN-02"` для замены номера аттестата. `200`. |
| `PATCH /applicant/documents/edit/{{newApplicantId}}` | Только изменяемые поля или файлы, например `{"placeOfBirth":"Тестоград"}`. `200`. |
| `GET /applicant/{{newApplicantId}}/profile` | `200`, в профиле видны «Тестоград», номер аттестата и загруженные файлы. |

В документных маршрутах параметр `studentId` из исходной спецификации содержит UUID **абитуриента**. Поля файла и отчества, пол, место и дата рождения, адрес и аттестат можно передавать при наличии. При добавлении профиля обязательны серия и номер паспорта, кем и когда выдан, код подразделения, имя, фамилия и СНИЛС. Номера хранятся строками, чтобы сохранять ведущие нули.

## Администратор

При создании сотрудника обязательно укажи роль `ADMISSIONS`, `ACCOUNTANT` или `ADMIN`. Права сотрудника — `READ` или `READ_WRITE`. В карточке сотрудника поле `roles` содержит список ролей с правами. Пароли в ответах отсутствуют.

| Запрос | Тело и ожидаемый результат |
| --- | --- |
| `POST /admin/employees` | `{"login":"admissions.test","password":"KomKont-test-employee","role":"ADMISSIONS","permission":"READ_WRITE"}`. `201` и `employeeId`. Без роли сервер возвращает `400`, с занятым логином — `409`. |
| `GET /admin/employees/{{employeeId}}` | `200`, карточка сотрудника. |
| `PATCH /admin/employees/{{employeeId}}` | `{"permission":"READ"}`. `200`. Запись от лица сотрудника после этой операции возвращает `403`. |
| `GET /admin/employees/{{employeeId}}/role` | `200` с действующей ролью и правами. |
| `PATCH /admin/employees/{{employeeId}}/role` | `{"role":"ACCOUNTANT"}`. `200`, роль меняется, права чтения сохраняются. |
| `POST /admin/portal-accounts` | `{"applicantId":"{{newApplicantId}}","login":"applicant.test","password":"KomKont-test-employee","role":"APPLICANT"}`. `201`. У зачисленного студента аккаунт уже связан через `student.account_id`. Повторное создание возвращает `409`. Для тестовых студентов можно использовать `demo.student` для номера `48371625` и `seed.student.<номер билета>` для остальных. Пароль — `KomKont-local-2026`. |

Для запуска вне профиля `dev` задай `KOMKONT_ADMIN_LOGIN` и `KOMKONT_ADMIN_PASSWORD` для создания первого администратора. Пароли хранятся в виде хешей. Профиль `dev` создаёт демонстрационные учётные записи для локальной проверки. В текущей схеме они сохраняются в общей таблице аккаунтов.

При создании сотрудника и изменении его прав можно передать полный список ролей. Поля `role` и `permission` при этом опускаются.

```json
{
  "roles": [
    {"role": "ADMISSIONS", "permission": "READ"},
    {"role": "ACCOUNTANT", "permission": "READ_WRITE"}
  ]
}
```

Список должен содержать хотя бы одну роль. В ответе роли возвращаются в массиве `roles`. Для сотрудника с одной ролью также принимаются прежние поля `role` и `permission`.
