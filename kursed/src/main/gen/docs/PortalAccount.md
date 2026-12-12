

# PortalAccount

Подтверждение создания учётной записи портала для указанного профиля

## Properties

| Name | Type | Description | Notes |
|------------ | ------------- | ------------- | -------------|
|**accountId** | **UUID** | UUID созданной учётной записи |  [optional] |
|**applicantId** | **UUID** | UUID анкеты абитуриента или профиля студента |  [optional] |
|**login** | **String** | Имя пользователя для входа |  [optional] |
|**role** | [**RoleEnum**](#RoleEnum) | Роль созданной учётной записи портала |  [optional] |



## Enum: RoleEnum

| Name | Value |
|---- | -----|
| APPLICANT | &quot;APPLICANT&quot; |
| STUDENT | &quot;STUDENT&quot; |
| ADMISSIONS | &quot;ADMISSIONS&quot; |
| ACCOUNTANT | &quot;ACCOUNTANT&quot; |
| ADMIN | &quot;ADMIN&quot; |



