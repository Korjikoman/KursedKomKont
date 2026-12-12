

# PortalCreate

Данные для выдачи доступа к порталу абитуриенту или зачисленному студенту

## Properties

| Name | Type | Description | Notes |
|------------ | ------------- | ------------- | -------------|
|**applicantId** | **UUID** | UUID анкеты абитуриента или профиля студента |  [optional] |
|**login** | **String** | Имя пользователя для входа |  [optional] |
|**password** | **String** | Пароль для входа в портал |  [optional] |
|**role** | [**RoleEnum**](#RoleEnum) | Роль юзера |  [optional] |



## Enum: RoleEnum

| Name | Value |
|---- | -----|
| APPLICANT | &quot;APPLICANT&quot; |
| STUDENT | &quot;STUDENT&quot; |
| ADMISSIONS | &quot;ADMISSIONS&quot; |
| ACCOUNTANT | &quot;ACCOUNTANT&quot; |
| ADMIN | &quot;ADMIN&quot; |



