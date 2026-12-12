

# PaymentReport

Отчёт студента о платежах, остатке по договорам и просрочке

## Properties

| Name | Type | Description | Notes |
|------------ | ------------- | ------------- | -------------|
|**responseCode** | **Integer** | HTTP-статус операции |  [optional] |
|**response** | **String** | Краткая сводка об оплате и задолженности |  [optional] |
|**fullName** | **String** | Фамилия, имя и отчество студента для отчёта |  [optional] |
|**paidAmount** | **BigDecimal** | Сумма проведённых платежей в рублях |  [optional] |
|**remainingToPay** | **BigDecimal** | Сумма, которую ещё нужно оплатить по договорам |  [optional] |
|**lastPaidMonth** | **String** | Последний полностью оплаченный период в формате год-месяц |  [optional] |
|**debtAmount** | **BigDecimal** | Просроченная сумма, если график известен |  [optional] |



