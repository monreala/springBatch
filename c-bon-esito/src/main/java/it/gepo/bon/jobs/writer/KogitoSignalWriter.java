package it.gepo.bon.jobs.writer;

import it.gepo.bon.jobs.model.EsitoRecord;
import it.gepo.bon.jobs.service.KogitoSignalService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.ItemWriter;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * ItemWriter, который на каждую строку CSV реализует развилку из BPMN:
 * Esito == OK -> сигнал OK, Esito == KO -> сигнал KO.
 *
 * Сигнатура write(List<...>) — это Spring Batch 4.x. На Spring Batch 5.x метод
 * называется write(Chunk<? extends EsitoRecord> chunk) — тогда переименуй
 * параметр и итерируйся по chunk.getItems(). Логика тела не меняется.
 */
@Component("kogitoSignalWriter")
public class KogitoSignalWriter implements ItemWriter<EsitoRecord> {

    private static final Logger log = LoggerFactory.getLogger(KogitoSignalWriter.class);

    private final KogitoSignalService signalService;

    // Инъекция через конструктор: явные зависимости, легко тестировать, поле final.
    public KogitoSignalWriter(KogitoSignalService signalService) {
        this.signalService = signalService;
    }

    @Override
    public void write(List<? extends EsitoRecord> items) throws Exception {
        for (EsitoRecord row : items) {
            String pratica = row.getNumeroPratica();

            if (row.isOk()) {
                signalService.sendOk(pratica);
            } else if (row.isKo()) {
                signalService.sendKo(pratica, row.getDettaglioEsito());
            } else {
                // Не OK/KO и не пусто — это порча данных. Не роняем весь chunk из-за
                // одной строки, но громко логируем, чтобы попало в мониторинг/алерты.
                // При необходимости подключить SkipListener и завести skip-файл.
                log.warn("Неизвестный Esito='{}' для практики {} — строка пропущена",
                        row.getEsito(), pratica);
            }
        }
    }
}
