package org.example.processor;

import org.example.domain.TradeRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Процессор-валидатор в chunk-ориентированном шаге импорта.
 * <p>
 * Контракт Spring Batch ItemProcessor:
 *   - вернуть объект  -> он пойдёт дальше во writer (будет записан в БД);
 *   - вернуть null    -> Spring Batch ОТФИЛЬТРУЕТ запись (в БД не попадёт),
 *                        и увеличит счётчик filterCount в статистике шага.
 * <p>
 * Здесь мы просто спрашиваем у самой записи {@code isValid()} — вся бизнес-логика
 * валидации живёт в {@link TradeRecord}, поэтому процессор остаётся тонким и слабо связанным.
 */
@Component
public class ValidationItemProcessor implements ItemProcessor<TradeRecord, TradeRecord> {

    private static final Logger log = LoggerFactory.getLogger(ValidationItemProcessor.class);

    /** Счётчик отброшенных записей (для итогового лога). */
    private final AtomicLong rejected = new AtomicLong();

    @Override
    public TradeRecord process(TradeRecord item) {
        if (item.isValid()) {
            return item; // валидна -> пропускаем во writer
        }
        long total = rejected.incrementAndGet();
        // Логируем только первые несколько причин, чтобы не засорять вывод на большом файле
        if (total <= 20) {
            log.warn("Отброшена невалидная запись #{}: {} | причины: {}", total, item, item.validationErrors());
        } else if (total == 21) {
            log.warn("...дальнейшие невалидные записи логироваться не будут (порог 20).");
        }
        return null; // невалидна -> фильтруем
    }

    public long getRejectedCount() {
        return rejected.get();
    }
}
