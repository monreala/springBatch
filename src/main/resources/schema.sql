-- Бизнес-таблицы приложения. Выполняется Spring Boot при старте (spring.sql.init.mode=always).
-- DROP + CREATE делает запуск повторяемым (in-memory БД в любом случае пустая при старте).

DROP TABLE IF EXISTS trade_record;
DROP TABLE IF EXISTS country;

-- Таблица фактов: сюда Job импорта пишет строки из CSV.
CREATE TABLE trade_record (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    direction      VARCHAR(20),
    trade_year     INT,
    trade_date     DATE,
    weekday        VARCHAR(20),
    country        VARCHAR(100),
    commodity      VARCHAR(255),
    transport_mode VARCHAR(50),
    measure        VARCHAR(20),
    trade_value    BIGINT,
    cumulative     BIGINT
);

-- Справочная таблица: сопоставляет страну её региону.
-- Используется во втором джобе как ВТОРАЯ таблица в JOIN.
CREATE TABLE country (
    name   VARCHAR(100) PRIMARY KEY,
    region VARCHAR(100) NOT NULL
);
