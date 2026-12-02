# HomeTask #2 — Power BI

Отчёт по WideWorldImporters: модель «звезда» вокруг `Fact.Sale`, четыре страницы
(Overview, States Statistic, Details, Sales Performance), вычисления и условное форматирование.
Ниже — что сделано на каждом шаге задания и код, который для этого использован.

## 1. Подключение к данным

`Get Data → SQL Server`, сервер `localhost`, база `WideWorldImporters`, режим Import.
Если базы нет — восстанавливается из `WideWorldImporters-Full.bak`.

Загружены только нужные таблицы: `Fact.Sale`, `Dimension.City`, `Dimension.Customer`,
`Dimension.Date`, `Dimension.Employee`, `Dimension.StockItem`, `Warehouse.Colors`,
`Application.StateProvinces`, `Application.Countries`.

## 2. Трансформация и очистка

По каждой таблице проверил типы и пустые значения, лишнее убрал. Главное:

| Таблица | Что сделано |
|---|---|
| Fact.Sale | `InvoiceDateKey`, `SalespersonKey`, `CityKey`, `StockItemKey`, `CustomerKey` → целые; `TotalIncludingTax`, `Profit` → decimal; удалены `WWIInvoiceID`, `Description`, `Package`, `TaxRate`, `TaxAmount` |
| Dimension.Date | `Date` → Date; удалены `NextMonth`, `IsWeekend`, `Holiday` (в отчёте не нужны) |
| Dimension.Employee | оставлены `EmployeeID`, `EmployeeName`, `PreferredName`, `IsSalesperson`; фото, логин и телефон удалены |
| Dimension.StockItem | удалены `Barcode`, `LeadTimeDays`, `QuantityPerOuter`, `IsChillerStock`; `UnitPrice`, `RetailPrice` → decimal |
| Dimension.Customer | удалены адреса доставки и контакты, оставлены `CustomerName`, `CustomerCategoryID` |
| Warehouse.Colors | переделана, см. ниже |
| Application.* | оставлены только ключи и названия (State/Country) |

Замены значений: пустой `ColorID` в `StockItem` → `N/A`, пустой `StateProvinceName` → `Unknown`,
null в `PreferredName` → `EmployeeName`. Даты, приехавшие текстом, приведены к Date, ключи — к Int64.

**Таблица Color.** В базе у цветов только названия, hex-кодов нет, поэтому собрал палитру
и подтянул её merge-ем:

```m
let
    Source   = Sql.Database("localhost", "WideWorldImporters"),
    Colors   = Source{[Schema="Warehouse", Item="Colors"]}[Data],
    Renamed  = Table.RenameColumns(Colors, {{"ColorName", "Color"}}),
    Palette  = Table.FromRows({
        {"Black","000000"}, {"Blue","1F4E79"}, {"Grey","808080"}, {"Silver","C0C0C0"},
        {"White","FFFFFF"}, {"Red","C00000"},  {"Yellow","FFC000"}, {"Green","00B050"},
        {"Orange","ED7D31"}, {"Purple","7030A0"}, {"Brown","A0522D"}, {"Pink","FF99CC"},
        {"Cyan","00B0F0"}, {"Tan","D2B48C"}, {"Multi","7F7F7F"}, {"N/A","D9D9D9"}
    }, {"Color", "Hex"}),
    Merged   = Table.NestedJoin(Renamed, {"Color"}, Palette, {"Color"}, "P", JoinKind.LeftOuter),
    Expanded = Table.ExpandTableColumn(Merged, "P", {"Hex"}),
    Filled   = Table.ReplaceValue(Expanded, null, "808080", Replacer.ReplaceValue, {"Hex"}),
    BgColor  = Table.AddColumn(Filled, "Background Color Format", each "#" & [Hex], type text),
    FontCol  = Table.AddColumn(BgColor, "Font Color Format", each
                  if List.Contains({"FFFFFF","C0C0C0","FFC000","D9D9D9","FF99CC"}, [Hex])
                  then "#000000" else "#FFFFFF", type text),
    Final    = Table.SelectColumns(FontCol, {"ColorID", "Color", "Background Color Format", "Font Color Format"})
in
    Final
```

`ColorID` оставил четвёртой колонкой (скрытой в модели) — без неё не сделать merge с `StockItem`.

## 3. Отношения

`DimEmployee` отфильтрован по `IsSalesperson = true`, переименован в **Salesperson**,
служебные поля из него убраны. Все связи — many-to-one, фильтр идёт от измерения к факту.

| Из | В |
|---|---|
| Fact.Sale[InvoiceDateKey] | Date[Date] |
| Fact.Sale[SalespersonKey] | Salesperson[EmployeeID] |
| Fact.Sale[CityKey] | Geography[CityID] |
| Fact.Sale[CustomerKey] | Customer[CustomerID] |
| Fact.Sale[StockItemKey] | StockItem[StockItemID] |

```mermaid
erDiagram
    Date ||--o{ "Fact.Sale" : date
    Salesperson ||--o{ "Fact.Sale" : sells
    Geography ||--o{ "Fact.Sale" : place
    Customer ||--o{ "Fact.Sale" : buys
    StockItem ||--o{ "Fact.Sale" : item
    Country ||--o{ Geography : contains
```

`Geography` — отдельная таблица вместо трёх: `City` смержен с `StateProvinces` и `Countries`,
в ней `CityID` (ключ), `City`, `StateProvince`, `Country`. Так иерархию можно повесить на одну таблицу.

## 4. Расчёты

**DimDate** дополнен вычисляемыми колонками в Power Query, ровно как в примере из задания:

| Колонка | Формула |
|---|---|
| Day number | `Date.Day([Date])` |
| Month number | `Date.Month([Date])` |
| Month | `Date.MonthName([Date])` |
| Month short | `Text.Start(Date.MonthName([Date]), 3)` |
| Year number | `Date.Year([Date])` |
| Calendar Year | `"CY" & Text.From(Date.Year([Date]))` |
| Calendar Month | `[Calendar Year] & "-" & [Month short]` |

Меры (папка `Sales` в Display folders):

```dax
Order Total = SUM ( 'Fact.Sale'[TotalIncludingTax] )

Total by State =
CALCULATE ( [Order Total], REMOVEFILTERS ( Geography[City] ) )

Sales YTD =
TOTALYTD ( [Order Total], 'Date'[Date] )

Items Sold = SUM ( 'Fact.Sale'[Quantity] )
```

`Total by State` снимает фильтр по городу и оставляет штат — в таблице по штатам видно
полную сумму штата, даже если сверху выбран город.

## 5. Семантическая модель

- Иерархия **Geography**: Country → State Province → City (на таблице `Geography`).
- Иерархия **Calendar**: Calendar Year → Calendar Month (на `Date`).
- `Colors` смержен с `StockItem`: после merge в `StockItem` появились
  `Background Color Format` и `Font Color Format`, `ColorID` скрыт.
- Ключи скрыты и помечены `Summarize by = Don't summarize`, меры лежат в папке `Sales`,
  у сумм формат `#,##0`.

## 6. Визуализации

**Overview** — фильтр страницы `Date` с 01.01.2013 по 31.03.2013 плюс slicers по
Calendar Month и Salesperson:

| Визуал | Поля |
|---|---|
| Card | `Order Total` |
| Line chart | Axis `Date` (по месяцам), Values `Order Total` |
| Pie chart | Legend `Salesperson[EmployeeName]`, Values `Count of Fact.Sale` (число заказов) |
| Map (bubble) | Location `Geography[StateProvince]`, Size `Items Sold` |

**States Statistic** — матрица «штат × месяц»: строки `StateProvince`, колонки `Calendar Month`,
значения `Order Total`, итоги по строкам и колонкам, сортировка по сумме штата.

## 7. Условное форматирование

**Details** — таблица по товарам: `StockItemName`, `Color`, `Quantity`, `Profit`.
Фон ячейки `Color` берётся из `Background Color Format`, шрифт — из `Font Color Format`
(Cell elements → Background color → Field value). Сортировка по `Profit` по убыванию,
Top N = 20 — самые прибыльные сверху.

**Sales Performance** — матрица: строки `Salesperson`, колонки `Calendar Month`, значения `Order Total`.
Фон по правилам: ≥ 250 000 — зелёный, 100 000–250 000 — жёлтый, меньше 100 000 — красный.
Пороги подобраны по фактическим суммам в модели.

## 8. Файл

Отчёт сохраняется как `Name_Surname.pbix` и загружается в Teams.
