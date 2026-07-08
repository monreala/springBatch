package org.example.domain;

/**
 * Доменная модель строки итогового отчёта (второй Job — экспорт).
 * Это результат JOIN двух таблиц: TRADE_RECORD (факты) + COUNTRY (справочник регионов),
 * агрегированный по региону и направлению торговли.
 */
public class TradeSummary {

    /** Регион (берётся из справочной таблицы COUNTRY). */
    private String region;

    /** Направление торговли (из таблицы TRADE_RECORD). */
    private String direction;

    /** Суммарная стоимость по региону и направлению (SUM). */
    private Long totalValue;

    /** Количество исходных записей, попавших в агрегат (COUNT). */
    private Long recordCount;

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getDirection() {
        return direction;
    }

    public void setDirection(String direction) {
        this.direction = direction;
    }

    public Long getTotalValue() {
        return totalValue;
    }

    public void setTotalValue(Long totalValue) {
        this.totalValue = totalValue;
    }

    public Long getRecordCount() {
        return recordCount;
    }

    public void setRecordCount(Long recordCount) {
        this.recordCount = recordCount;
    }
}
