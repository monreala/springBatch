package org.example.mapper;

import org.example.domain.TradeRecord;
import org.springframework.batch.item.file.mapping.FieldSetMapper;
import org.springframework.batch.item.file.transform.FieldSet;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Превращает разобранную строку CSV ({@link FieldSet}) в объект {@link TradeRecord}.
 * <p>
 * Ключевая идея: парсинг НЕ бросает исключение на битых значениях, а кладёт null.
 * Так одна кривая строка не рушит весь Job — невалидные записи спокойно
 * отсеются дальше в {@code ValidationItemProcessor} через {@code isValid()}.
 */
public class TradeRecordFieldSetMapper implements FieldSetMapper<TradeRecord> {

    /** Формат даты в файле: 01/01/2015 -> день/месяц/год. */
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    public TradeRecord mapFieldSet(FieldSet fs) {
        TradeRecord record = new TradeRecord();
        record.setDirection(trim(fs.readString("Direction")));
        record.setYear(parseInt(fs.readString("Year")));
        record.setDate(parseDate(fs.readString("Date")));
        record.setWeekday(trim(fs.readString("Weekday")));
        record.setCountry(trim(fs.readString("Country")));
        record.setCommodity(trim(fs.readString("Commodity")));
        record.setTransportMode(trim(fs.readString("Transport_Mode")));
        record.setMeasure(trim(fs.readString("Measure")));
        record.setValue(parseLong(fs.readString("Value")));
        record.setCumulative(parseLong(fs.readString("Cumulative")));
        return record;
    }

    private String trim(String s) {
        return s == null ? null : s.trim();
    }

    private Integer parseInt(String s) {
        try {
            return Integer.valueOf(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private Long parseLong(String s) {
        try {
            return Long.valueOf(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private LocalDate parseDate(String s) {
        try {
            return LocalDate.parse(s.trim(), DATE_FORMAT);
        } catch (Exception e) {
            return null;
        }
    }
}
