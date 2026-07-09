# Spring Batch — импорт CSV в БД и экспорт из двух таблиц в CSV

Учебный проект на **Spring Boot 3 + Spring Batch 5**, показывающий полный цикл пакетной обработки: Goal: To be able to create and modify Vaadin Views and UI elements, use data binding

Task:   Create Model-View-Presenter (MVP) pattern application to interact with DB

Evaluation: Code review with questions

Resources:
https://vaadin.com/docs/-/part/framework/advanced/advanced-architecture.html

1. **Job импорта** читает большой CSV-файл, валидирует каждую строку, пишет её в базу данных, а затем перемещает обработанный файл в архив.
2. **Job экспорта** читает данные из **двух** таблиц БД (JOIN + агрегация) и выгружает итог в плоский CSV-файл.

Данные — реальный датасет «Effects of COVID-19 on trade» (внешняя торговля Новой Зеландии, ~111 тыс. строк).

---

## Оглавление

- [Что такое Spring Batch (концепции)](#концепции)
- [Структура проекта](#структура)
- [Как запустить](#запуск)
- [Job №1 — импорт CSV → БД](#job-импорта)
- [Job №2 — две таблицы БД → CSV](#job-экспорта)
- [Валидация через isValid()](#валидация)
- [Tasklet перемещения файла](#tasklet)
- [Модель данных](#модель-данных)
- [Соответствие заданию](#задание)

---

## <a name="концепции"></a>1. Концепции Spring Batch

Spring Batch — фреймворк для пакетной (batch) обработки больших объёмов данных. Ключевые понятия:

| Термин | Что это |
|---|---|
| **Job** | Целостный пакетный процесс (например, «импортировать файл»). Состоит из шагов. |
| **Step** | Один шаг Job. Бывает двух видов: **chunk-ориентированный** и **tasklet**. |
| **Chunk-Step** | Обрабатывает данные порциями (chunk): цикл `Reader → Processor → Writer`. Читает по одному элементу, обрабатывает, накапливает `chunk` штук и разом пишет в одной транзакции. Идеально для «прочитать файл → записать в БД». |
| **Tasklet-Step** | Выполняет одно цельное действие за раз (например, переместить файл, вызвать процедуру). |
| **ItemReader** | Источник данных: строка CSV, строка БД и т.п. |
| **ItemProcessor** | Преобразование/фильтрация элемента. Вернёт `null` → элемент отбрасывается (не пишется). |
| **ItemWriter** | Приёмник данных: вставка в БД, запись в файл. |
| **JobRepository** | Служебное хранилище (таблицы `BATCH_*`), где Batch фиксирует статусы, счётчики, параметры запусков. Позволяет перезапуски и отслеживание. |
| **JobLauncher** | Запускает Job с параметрами. |

Почему порции (chunk), а не «всё сразу»? Файл на 111 тыс. строк не грузится в память целиком — читается по строке, пишется пачками по `chunk` (у нас 1000) в отдельных транзакциях. Память константна, а сбой отражается в статистике шага.

В этом проекте **вся конфигурация — на аннотациях** (Java Config, `@Configuration`/`@Bean`), без XML. Spring Boot сам создаёт `JobRepository`, `JobLauncher`, `PlatformTransactionManager` и инициализирует служебные таблицы Batch — поэтому аннотация `@EnableBatchProcessing` намеренно **не** используется (в Spring Boot 3 она бы отключила эту автоконфигурацию).

---

## <a name="структура"></a>2. Структура проекта

```
springBatch/
├── pom.xml                          Maven: Spring Boot parent + starter-batch + H2
├── effects-...-provisional.csv      ЭТАЛОННЫЙ исходный CSV (лежит в корне, не трогается)
├── data/
│   ├── input/                       рабочая копия, из неё читает импорт
│   ├── processed/                   архив: сюда tasklet перемещает файл после импорта
│   └── output/                      результат экспорта: trade-summary.csv
└── src/main/
    ├── java/org/example/
    │   ├── SpringBatchApplication.java   точка входа (@SpringBootApplication)
    │   ├── domain/
    │   │   ├── TradeRecord.java          строка CSV + бизнес-валидация isValid()
    │   │   └── TradeSummary.java         строка итогового отчёта (результат JOIN)
    │   ├── mapper/
    │   │   └── TradeRecordFieldSetMapper.java  CSV FieldSet -> TradeRecord (устойчив к мусору)
    │   ├── processor/
    │   │   └── ValidationItemProcessor.java    процессор-валидатор (вызывает isValid())
    │   ├── tasklet/
    │   │   └── FileMoveTasklet.java            перемещение файла после импорта
    │   ├── config/
    │   │   ├── AppProperties.java              пути к файлам (префикс app.*)
    │   │   ├── ImportJobConfig.java            Job №1: CSV -> БД + tasklet
    │   │   └── ExportJobConfig.java            Job №2: две таблицы -> CSV
    │   └── runner/
    │       └── BatchAppRunner.java             запускает оба джоба по порядку
    └── resources/
        ├── application.properties       настройки БД, путей, запуска
        ├── schema.sql                   бизнес-таблицы: trade_record, country
        └── data.sql                     наполнение справочника country
```

**Принцип разделения ответственности (низкая связанность):** каждый класс делает ровно одно. Reader только читает, Processor только валидирует, Writer только пишет, Tasklet только двигает файл. Бизнес-правила валидации живут в самой доменной модели (`TradeRecord.isValid()`), поэтому процессор остаётся «тонким» и ничего не знает о конкретных полях. Пути вынесены в `AppProperties`, поэтому конфиги джобов не привязаны к строковым константам.

---

## <a name="запуск"></a>3. Как запустить

Требования: **JDK 17+** и **Maven** (проверено на JDK 21 + Maven 3.9).

```bash
# из корня проекта
mvn spring-boot:run
```

Что произойдёт при запуске:
1. Поднимется встроенная БД **H2 в памяти**, создадутся служебные таблицы Batch, бизнес-таблицы (`schema.sql`) и наполнится справочник стран (`data.sql`).
2. `BatchAppRunner` убедится, что рабочая копия файла есть в `data/input/` (если нет — скопирует эталон из корня).
3. Запустится **importJob**: CSV → БД, затем файл переедет в `data/processed/`.
4. Запустится **exportJob**: JOIN двух таблиц → `data/output/trade-summary.csv`.
5. В лог выведется статистика каждого шага (прочитано / записано / отфильтровано).

Проект **повторно запускаемый**: на каждом старте рабочая копия восстанавливается из эталона, а уникальный параметр `run.id` создаёт новый экземпляр Job.

Запуск тестов:
```bash
mvn test
```

---

## <a name="job-импорта"></a>4. Job №1 — импорт CSV → БД

Конфигурация: `config/ImportJobConfig.java`. Job состоит из двух шагов:

```
importJob
 ├─ Step 1: importStep   (chunk = 1000)
 │     Reader     FlatFileItemReader     — читает CSV построчно
 │       ↓
 │     Processor  ValidationItemProcessor — isValid(): валидна → дальше, иначе → null (отброс)
 │       ↓
 │     Writer     JdbcBatchItemWriter    — пакетный INSERT в trade_record
 │
 └─ Step 2: moveFileStep (tasklet)
       FileMoveTasklet — переносит CSV в data/processed/ с меткой времени
```

**Reader.** `FlatFileItemReader` со стандартным `DelimitedLineTokenizer`, который понимает кавычки. Это важно: в колонке `Commodity` встречаются значения с запятыми внутри — `"Milk, butter and cheese"`. Благодаря учёту кавычек строка корректно бьётся ровно на 10 колонок. Заголовок пропускается (`linesToSkip(1)`).

**Writer.** `JdbcBatchItemWriter` с `beanMapped()` — именованные параметры SQL (`:direction`, `:year`, …) автоматически заполняются из геттеров `TradeRecord`. Вставка идёт пачками (batch insert), а не по одной строке.

Результат прогона: **прочитано 111 438, записано 111 438, отфильтровано 0** (датасет чистый).

---

## <a name="job-экспорта"></a>5. Job №2 — две таблицы БД → CSV

Конфигурация: `config/ExportJobConfig.java`. Это пункт **5\*** задания.

```
exportJob
 └─ Step: exportStep (chunk = 100)
      Reader  JdbcCursorItemReader   — SQL с JOIN двух таблиц + агрегация
        ↓
      Writer  FlatFileItemWriter     — пишет строки в data/output/trade-summary.csv
```

**Reader** выполняет запрос, объединяющий таблицу фактов `trade_record` со справочником `country` и агрегирующий суммы по региону и направлению:

```sql
SELECT c.region        AS region,
       tr.direction    AS direction,
       SUM(tr.trade_value) AS totalValue,
       COUNT(*)        AS recordCount
FROM trade_record tr
JOIN country c ON tr.country = c.name
GROUP BY c.region, tr.direction
ORDER BY c.region, tr.direction
```

Каждая строка результата маппится в `TradeSummary` через `DataClassRowMapper`.

**Writer** сериализует объекты в CSV: заголовок задаётся через `headerCallback`, поля извлекаются `BeanWrapperFieldExtractor`, склеиваются `DelimitedLineAggregator` через запятую.

Пример результата (`data/output/trade-summary.csv`):

```
region,direction,total_value,record_count
Aggregate,Exports,1375203349000,35574
Aggregate,Imports,1230889000000,15243
Asia,Exports,305215710000,30277
Europe,Imports,11125000000,2539
Oceania,Exports,58810000000,2541
...
```

---

## <a name="валидация"></a>6. Валидация через isValid()

Требование задания — **вызвать `isValid()` перед вставкой в БД**.

Реализовано так: метод `isValid()` живёт в самой доменной модели `TradeRecord` (`domain/TradeRecord.java`) и проверяет бизнес-правила:

- `direction` ∈ {Exports, Imports, Reimports};
- `year` в разумном диапазоне;
- `date` успешно распарсилась;
- `measure` не пустой;
- `value` распарсился и не отрицателен.

`ValidationItemProcessor` (`processor/ValidationItemProcessor.java`) — процессор в chunk-шаге:

```java
public TradeRecord process(TradeRecord item) {
    if (item.isValid()) {
        return item;   // валидна -> пойдёт во writer (в БД)
    }
    // невалидна -> логируем причину и возвращаем null
    return null;       // Spring Batch отфильтрует запись (filterCount++)
}
```

Возврат `null` — это штатный механизм Spring Batch: элемент не попадает во writer и учитывается в счётчике `filterCount`. Причина невалидности берётся из `TradeRecord.validationErrors()` и пишется в лог (первые 20, чтобы не засорять вывод).

Так как исходный датасет чистый, на нём отбраковывается 0 строк. Чтобы доказать, что механизм работает, есть юнит-тесты `TradeRecordValidationTest` (некорректное направление, отрицательная сумма, нераспарсенные дата/значение — все отбраковываются). Устойчивость к мусору обеспечивает и `TradeRecordFieldSetMapper`: при ошибке парсинга он кладёт `null` вместо падения, а валидатор такую строку отсеет.

> Замечание про «install» из задания: изначально `isValid()` часто делают через Bean Validation (Hibernate Validator, аннотации `@NotNull` и т.д.). Здесь выбран более прозрачный вариант — обычный метод в доменном классе, без дополнительной зависимости. При желании легко заменить на `jakarta.validation` + `spring-boot-starter-validation`.

---

## <a name="tasklet"></a>7. Tasklet перемещения файла

`tasklet/FileMoveTasklet.java` — отдельный шаг `moveFileStep`, выполняющийся **после** успешного импорта. Он перемещает обработанный CSV из `data/input/` в `data/output`-архив `data/processed/`, добавляя к имени метку времени:

```
data/input/effects-...-provisional.csv
   ↓ (после импорта)
data/processed/20260708-205440_effects-...-provisional.csv
```

Tasklet **идемпотентен**: если файла уже нет (повторный запуск), он не падает, а просто логирует предупреждение и завершает шаг. Так один и тот же файл не будет случайно импортирован дважды, а в архиве остаётся след загрузки.

---

## <a name="модель-данных"></a>8. Модель данных

`schema.sql` создаёт две бизнес-таблицы:

**`trade_record`** — таблица фактов (заполняется импортом):

| колонка | тип | источник (колонка CSV) |
|---|---|---|
| id | BIGINT (PK, auto) | — |
| direction | VARCHAR | Direction |
| trade_year | INT | Year |
| trade_date | DATE | Date (формат `dd/MM/yyyy`) |
| weekday | VARCHAR | Weekday |
| country | VARCHAR | Country |
| commodity | VARCHAR | Commodity |
| transport_mode | VARCHAR | Transport_Mode |
| measure | VARCHAR | Measure |
| trade_value | BIGINT | Value |
| cumulative | BIGINT | Cumulative |

**`country`** — справочник (наполняется `data.sql`): `name` → `region`. Это **вторая таблица** для JOIN в Job экспорта.

БД — H2 in-memory (`jdbc:h2:mem:tradedb`). Так как оба джоба выполняются за один запуск JVM, данные доступны экспорту сразу. Чтобы данные сохранялись между запусками (и их можно было смотреть через H2-консоль), в `application.properties` достаточно заменить URL на файловый, например `jdbc:h2:file:./data/db/tradedb`.

---

## <a name="задание"></a>9. Соответствие заданию

| Пункт задания | Где реализовано |
|---|---|
| 1. Spring Batch приложение (аннотации/конфигурация) | `SpringBatchApplication`, конфиги в `config/` (Java Config, без XML) |
| 2. Job импорта CSV → БД | `ImportJobConfig` (`importJob` / `importStep`) |
| 3. Чтение из файла + запись в БД, рефакторинг, низкая связанность | Reader/Processor/Writer как отдельные бины; правила в домене; пути в `AppProperties` |
| 3. `isValid()` перед вставкой | `TradeRecord.isValid()` + `ValidationItemProcessor` |
| 4. Процессор-валидатор | `ValidationItemProcessor` |
| 5. Tasklet перемещения файла после импорта | `FileMoveTasklet` + шаг `moveFileStep` |
| 5\*. Второй Job: две таблицы БД → плоский CSV | `ExportJobConfig` (`exportJob`, JOIN `trade_record`+`country`) |

---

## Полезные детали реализации

- **Порядок запуска джобов** контролирует `BatchAppRunner` (а не автозапуск Spring Boot — он отключён через `spring.batch.job.enabled=false`), потому что экспорт зависит от того, что импорт уже отработал.
- **Повторяемость**: `run.id = System.currentTimeMillis()` делает каждый запуск новым `JobInstance`; рабочая копия входного файла восстанавливается из эталона автоматически.
- **Chunk size** 1000 для импорта (крупные пачки на большом файле) и 100 для экспорта (немного строк) — компромисс между размером транзакции и потреблением памяти.
