

# Create

Данные для создания сотрудника и назначения начальных прав

## Properties

| Name | Type | Description | Notes |
|------------ | ------------- | ------------- | -------------|
|**login** | **String** | Имя пользователя для входа |  [optional] |
|**password** | **String** | Начальный пароль сотрудника |  [optional] |
|**permission** | [**PermissionEnum**](#PermissionEnum) | Право чтения или чтения и записи. По умолчанию разрешены чтение и запись |  [optional] |
|**roles** | [**List&lt;AssignedRole&gt;**](AssignedRole.md) | Полный список ролей с правами. Для нескольких ролей передайте этот список |  [optional] |



## Enum: PermissionEnum

| Name | Value |
|---- | -----|
| READ | &quot;READ&quot; |
| READ_WRITE | &quot;READ_WRITE&quot; |



