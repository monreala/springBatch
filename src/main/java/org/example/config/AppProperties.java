package org.example.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Типобезопасный доступ к настройкам из application.properties (префикс "app").
 * Собирает все внешние пути в одном месте — job-конфиги от них не зависят напрямую.
 */
@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    /** Эталонный файл (лежит в корне проекта, не трогается). */
    private String masterFile;

    /** Рабочая копия, из которой реально читает Job импорта. */
    private String inputFile;

    /** Папка-архив, куда tasklet перемещает файл после импорта. */
    private String processedDir;

    /** Итоговый CSV-файл, который создаёт Job экспорта. */
    private String outputFile;

    public String getMasterFile() {
        return masterFile;
    }

    public void setMasterFile(String masterFile) {
        this.masterFile = masterFile;
    }

    public String getInputFile() {
        return inputFile;
    }

    public void setInputFile(String inputFile) {
        this.inputFile = inputFile;
    }

    public String getProcessedDir() {
        return processedDir;
    }

    public void setProcessedDir(String processedDir) {
        this.processedDir = processedDir;
    }

    public String getOutputFile() {
        return outputFile;
    }

    public void setOutputFile(String outputFile) {
        this.outputFile = outputFile;
    }
}
