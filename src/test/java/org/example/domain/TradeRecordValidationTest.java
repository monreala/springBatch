package org.example.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Демонстрирует работу бизнес-валидации isValid(),
 * которую вызывает ValidationItemProcessor перед записью в БД.
 */
class TradeRecordValidationTest {

    private TradeRecord validRecord() {
        TradeRecord r = new TradeRecord();
        r.setDirection("Exports");
        r.setYear(2015);
        r.setDate(LocalDate.of(2015, 1, 1));
        r.setWeekday("Thursday");
        r.setCountry("All");
        r.setCommodity("All");
        r.setTransportMode("All");
        r.setMeasure("$");
        r.setValue(104_000_000L);
        r.setCumulative(104_000_000L);
        return r;
    }

    @Test
    void корректнаяЗаписьВалидна() {
        assertTrue(validRecord().isValid());
    }

    @Test
    void неизвестноеНаправлениеОтбраковывается() {
        TradeRecord r = validRecord();
        r.setDirection("Smuggling");
        assertFalse(r.isValid());
    }

    @Test
    void отрицательнаяСтоимостьОтбраковывается() {
        TradeRecord r = validRecord();
        r.setValue(-5L);
        assertFalse(r.isValid());
    }

    @Test
    void нераспарсеннаяДатаИЗначениеОтбраковываются() {
        TradeRecord r = validRecord();
        r.setDate(null);   // как будто дата не распарсилась в маппере
        r.setValue(null);  // как будто value не распарсился
        assertFalse(r.isValid());
        assertTrue(r.validationErrors().size() >= 2);
    }
}
