

# ApplicantRatingDto

Ответ с конкурсным рейтингом абитуриентов по выбранному направлению

## Properties

| Name | Type | Description | Notes |
|------------ | ------------- | ------------- | -------------|
|**responseCode** | **Integer** | HTTP-статус операции |  [optional] |
|**applicantsData** | [**List&lt;ApplicantsRatingFromRepoDto&gt;**](ApplicantsRatingFromRepoDto.md) | Упорядоченный список записей конкурсного рейтинга |  [optional] |
|**isError** | **Boolean** | Признак ошибки при обработке запроса |  [optional] |
|**error** | **String** | Текст ошибки, если она возникла |  [optional] |



