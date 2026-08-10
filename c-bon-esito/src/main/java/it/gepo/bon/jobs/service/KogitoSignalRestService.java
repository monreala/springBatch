package it.gepo.bon.jobs.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Заглушка реализации отправки сигнала в Kogito.
 *
 * TODO: заменить логирование на реальный REST-вызов к Kogito, например:
 *   POST {kogitoBaseUrl}/{processId}/instances/{correlationKey}/{signalName}
 * с телом = payload (для KO — причина отказа).
 *
 * ВАЖНО про идемпотентность: chunk в Spring Batch может переотправиться при
 * retry/restart. Один и тот же сигнал не должен дважды двигать процесс. Поэтому
 * либо Kogito-эндпоинт делаем идемпотентным по (numeroPratica, signalName),
 * либо ведём таблицу уже отправленных сигналов и проверяем перед вызовом.
 */
@Service
public class KogitoSignalRestService implements KogitoSignalService {

    private static final Logger log = LoggerFactory.getLogger(KogitoSignalRestService.class);

    // @Autowired private RestTemplate restTemplate;   // или WebClient
    // private final String kogitoBaseUrl;             // из jobParameters / конфига

    @Override
    public void sendOk(String numeroPratica) {
        log.info("[Kogito] Практика {}: отправляю сигнал OK", numeroPratica);
        // restTemplate.postForEntity(url("Signal_OK", numeroPratica), null, Void.class);
    }

    @Override
    public void sendKo(String numeroPratica, String dettaglio) {
        log.info("[Kogito] Практика {}: отправляю сигнал KO. Причина: {}", numeroPratica, dettaglio);
        // restTemplate.postForEntity(url("Signal_KO", numeroPratica), body(dettaglio), Void.class);
    }
}
