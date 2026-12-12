

# Profile

Анкета и файлы для регистрации абитуриента или обновления его документов

## Properties

| Name | Type | Description | Notes |
|------------ | ------------- | ------------- | -------------|
|**passportSeries** | **String** | Серия паспорта с сохранением ведущих нулей |  [optional] |
|**passportNumber** | **String** | Номер паспорта с сохранением ведущих нулей |  [optional] |
|**kemVidan** | **String** | Наименование органа, выдавшего паспорт |  [optional] |
|**dataVidachi** | **LocalDate** | Дата выдачи паспорта |  [optional] |
|**codePodrazdelenia** | **String** | Код подразделения, выдавшего паспорт |  [optional] |
|**name** | **String** | Имя абитуриента |  [optional] |
|**surname** | **String** | Фамилия абитуриента |  [optional] |
|**patronymic** | **String** | Отчество абитуриента, если указано |  [optional] |
|**gender** | **Integer** | Код пола в анкете, 1 для мужского и 2 для женского |  [optional] |
|**placeOfBirth** | **String** | Место рождения по паспортным данным |  [optional] |
|**birthDate** | **LocalDate** | Дата рождения по паспорту |  [optional] |
|**address** | **String** | Адрес регистрации абитуриента |  [optional] |
|**snilsNumber** | **String** | Номер СНИЛС для сохранения в анкете |  [optional] |
|**attestatNumber** | **String** | Номер аттестата об образовании |  [optional] |
|**attestatUploadDate** | **LocalDate** | Дата загрузки аттестата |  [optional] |
|**pasportFile** | [**Upload**](Upload.md) | Скан паспорта, прикреплённый к анкете |  [optional] |
|**snilsFile** | [**Upload**](Upload.md) | Скан СНИЛС, прикреплённый к анкете |  [optional] |
|**attestatFile** | [**Upload**](Upload.md) | Скан аттестата, прикреплённый к анкете |  [optional] |



