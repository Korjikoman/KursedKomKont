

# ApplicantProfileInfoDto

Анкета для просмотра личных данных, баллов и приложенных документов абитуриента

## Properties

| Name | Type | Description | Notes |
|------------ | ------------- | ------------- | -------------|
|**passportSeries** | **String** | Серия паспорта с сохранением ведущих нулей |  [optional] |
|**passportNumber** | **String** | Номер паспорта с сохранением ведущих нулей |  [optional] |
|**kemVidan** | **String** | Наименование органа, выдавшего паспорт |  [optional] |
|**dataVidachi** | **LocalDate** | Дата выдачи паспорта |  [optional] |
|**codePodrazdelenia** | **String** | Код подразделения, выдавшего паспорт |  [optional] |
|**birthDate** | **LocalDate** | Дата рождения по паспорту |  [optional] |
|**address** | **String** | Адрес регистрации абитуриента |  [optional] |
|**name** | **String** | Имя абитуриента |  [optional] |
|**surname** | **String** | Фамилия абитуриента |  [optional] |
|**patronymic** | **String** | Отчество абитуриента, если указано |  [optional] |
|**gender** | **Integer** | Код пола в анкете, 1 для мужского и 2 для женского |  [optional] |
|**placeOfBirth** | **String** | Место рождения по паспортным данным |  [optional] |
|**snils** | **String** | Номер страхового свидетельства СНИЛС |  [optional] |
|**attestatNumber** | **String** | Номер аттестата об образовании |  [optional] |
|**rating** | **BigDecimal** | Средний балл абитуриента по результатам экзаменов |  [optional] |
|**passportFile** | [**FileResponseDto**](FileResponseDto.md) | Скан паспорта, прикреплённый к анкете |  [optional] |
|**snilsFile** | [**FileResponseDto**](FileResponseDto.md) | Скан СНИЛС, прикреплённый к анкете |  [optional] |
|**attestatFile** | [**FileResponseDto**](FileResponseDto.md) | Скан аттестата, прикреплённый к анкете |  [optional] |



