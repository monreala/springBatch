package org.example;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Точка входа. @SpringBootApplication включает автоконфигурацию Spring Boot,
 * которая (благодаря spring-boot-starter-batch) сама создаёт JobRepository,
 * JobLauncher, PlatformTransactionManager и инициализирует служебные таблицы Batch.
 * <p>
 * Поэтому аннотация @EnableBatchProcessing здесь НЕ нужна (в Spring Boot 3 она,
 * наоборот, отключила бы часть автоконфигурации).
 */
@SpringBootApplication
public class SpringBatchApplication {

    public static void main(String[] args) {
        SpringApplication.run(SpringBatchApplication.class, args);
    }
}
