

# Change

Поля для изменения роли и прав юзера

## Properties

| Name | Type | Description | Notes |
|------------ | ------------- | ------------- | -------------|
|**userData** | [**UserData**](UserData.md) | Информация о юзере, чтобы его можно бвло найти |  [optional] |
|**role** | [**RoleEnum**](#RoleEnum) | Новая роль, если её нужно изменить |  [optional] |
|**permission** | [**PermissionEnum**](#PermissionEnum) | Новый уровень прав, если его нужно изменить |  [optional] |
|**roles** | [**List&lt;AssignedRole&gt;**](AssignedRole.md) | Полный список ролей с правами. Для нескольких ролей передайте этот список |  [optional] |



## Enum: RoleEnum

| Name | Value |
|---- | -----|
| APPLICANT | &quot;APPLICANT&quot; |
| STUDENT | &quot;STUDENT&quot; |
| ADMISSIONS | &quot;ADMISSIONS&quot; |
| ACCOUNTANT | &quot;ACCOUNTANT&quot; |
| ADMIN | &quot;ADMIN&quot; |



## Enum: PermissionEnum

| Name | Value |
|---- | -----|
| READ | &quot;READ&quot; |
| READ_WRITE | &quot;READ_WRITE&quot; |



