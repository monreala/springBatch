package it.gepo.bon.jobs.service;

/**
 * Абстракция над отправкой сигнала в Kogito.
 *
 * Зачем интерфейс: writer не должен знать, как именно шлётся сигнал (REST, Kafka,
 * заглушка в тестах). Это отделяет "решение что послать" (BPMN-логика) от
 * "как послать" (транспорт) и позволяет мокать в юнит-тестах.
 */
public interface KogitoSignalService {

    /**
     * Сигнал OK по конкретной практике.
     * @param numeroPratica correlation key — по нему Kogito находит нужный
     *                      экземпляр процесса, который спит на Signal Catch Event.
     */
    void sendOk(String numeroPratica);

    /**
     * Сигнал KO по практике вместе с причиной (Dettaglio Esito).
     */
    void sendKo(String numeroPratica, String dettaglio);
}
