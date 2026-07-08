package org.example.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Доменная модель одной строки CSV-файла с данными о торговле.
 * Соответствует таблице TRADE_RECORD в базе данных.
 * <p>
 * Класс сам отвечает за свою валидность через метод {@link #isValid()} —
 * это держит бизнес-правила рядом с данными и снижает связанность
 * (процессору не нужно знать деталей, он лишь спрашивает "ты валиден?").
 */
public class TradeRecord {

    /** Допустимые направления торговли (данные вне этого набора считаем мусором). */
    private static final Set<String> ALLOWED_DIRECTIONS = Set.of("Exports", "Imports", "Reimports");

    private String direction;
    private Integer year;
    private LocalDate date;
    private String weekday;
    private String country;
    private String commodity;
    private String transportMode;
    private String measure;
    private Long value;
    private Long cumulative;

    /**
     * Проверка бизнес-правил перед записью в БД.
     * Возвращает true, только если запись пригодна для вставки.
     */
    public boolean isValid() {
        return validationErrors().isEmpty();
    }

    /**
     * Собирает список причин невалидности. Пустой список = запись валидна.
     * Вынесено отдельно, чтобы процессор мог залогировать, ЧТО именно не так.
     */
    public List<String> validationErrors() {
        List<String> errors = new ArrayList<>();

        if (direction == null || !ALLOWED_DIRECTIONS.contains(direction)) {
            errors.add("direction должен быть одним из " + ALLOWED_DIRECTIONS + ", а получили: " + direction);
        }
        if (year == null || year < 2000 || year > 2100) {
            errors.add("year вне разумного диапазона: " + year);
        }
        if (date == null) {
            errors.add("date не распарсился (пусто или неверный формат)");
        }
        if (measure == null || measure.isBlank()) {
            errors.add("measure пустой");
        }
        if (value == null) {
            errors.add("value не распарсился");
        } else if (value < 0) {
            errors.add("value отрицательный: " + value);
        }
        return errors;
    }

    // --- getters / setters ---

    public String getDirection() {
        return direction;
    }

    public void setDirection(String direction) {
        this.direction = direction;
    }

    public Integer getYear() {
        return year;
    }

    public void setYear(Integer year) {
        this.year = year;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public String getWeekday() {
        return weekday;
    }

    public void setWeekday(String weekday) {
        this.weekday = weekday;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getCommodity() {
        return commodity;
    }

    public void setCommodity(String commodity) {
        this.commodity = commodity;
    }

    public String getTransportMode() {
        return transportMode;
    }

    public void setTransportMode(String transportMode) {
        this.transportMode = transportMode;
    }

    public String getMeasure() {
        return measure;
    }

    public void setMeasure(String measure) {
        this.measure = measure;
    }

    public Long getValue() {
        return value;
    }

    public void setValue(Long value) {
        this.value = value;
    }

    public Long getCumulative() {
        return cumulative;
    }

    public void setCumulative(Long cumulative) {
        this.cumulative = cumulative;
    }

    @Override
    public String toString() {
        return "TradeRecord{" +
                "direction='" + direction + '\'' +
                ", year=" + year +
                ", date=" + date +
                ", country='" + country + '\'' +
                ", value=" + value +
                '}';
    }
}
