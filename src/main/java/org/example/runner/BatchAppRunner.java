package org.example.runner;

import org.example.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * Запускает оба джоба по порядку при старте приложения:
 *   1) importJob — CSV -> БД (+ перемещение файла);
 *   2) exportJob — две таблицы БД -> итоговый CSV.
 * <p>
 * Автозапуск джобов средствами Spring Boot отключён (spring.batch.job.enabled=false),
 * чтобы полностью контролировать порядок и параметры запуска здесь.
 */
@Component
public class BatchAppRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(BatchAppRunner.class);

    private final JobLauncher jobLauncher;
    private final Job importJob;
    private final Job exportJob;
    private final AppProperties props;

    public BatchAppRunner(JobLauncher jobLauncher, Job importJob, Job exportJob, AppProperties props) {
        this.jobLauncher = jobLauncher;
        this.importJob = importJob;
        this.exportJob = exportJob;
        this.props = props;
    }

    @Override
    public void run(String... args) throws Exception {
        prepareInputFile();

        log.info("==================== ЗАПУСК JOB ИМПОРТА ====================");
        runJob(importJob);

        log.info("==================== ЗАПУСК JOB ЭКСПОРТА ===================");
        runJob(exportJob);

        log.info("Готово. Итоговый файл: {}", Paths.get(props.getOutputFile()).toAbsolutePath());
    }

    /**
     * Гарантирует наличие рабочего входного файла: если его нет (первый запуск
     * или tasklet уже переместил прошлую копию) — копируем эталон из корня проекта.
     * Так демо повторно запускается без ручных действий.
     */
    private void prepareInputFile() throws Exception {
        Path input = Paths.get(props.getInputFile());
        Path master = Paths.get(props.getMasterFile());

        if (Files.exists(input)) {
            return;
        }
        if (!Files.exists(master)) {
            throw new IllegalStateException("Не найден ни рабочий файл " + input.toAbsolutePath()
                    + ", ни эталон " + master.toAbsolutePath());
        }
        Files.createDirectories(input.getParent());
        Files.copy(master, input, StandardCopyOption.REPLACE_EXISTING);
        log.info("Рабочая копия входного файла восстановлена из эталона: {}", input.toAbsolutePath());
    }

    private void runJob(Job job) throws Exception {
        // Уникальный параметр -> каждый запуск приложения = новый JobInstance,
        // поэтому Job не падает с "already completed" при повторном старте.
        JobParameters params = new JobParametersBuilder()
                .addLong("run.id", System.currentTimeMillis())
                .toJobParameters();
        JobExecution execution = jobLauncher.run(job, params);

        log.info("Job '{}' завершился со статусом {}", job.getName(), execution.getStatus());
        execution.getStepExecutions().forEach(step ->
                log.info("  шаг '{}': прочитано={}, записано={}, отфильтровано(невалидных)={}, пропущено={}",
                        step.getStepName(),
                        step.getReadCount(),
                        step.getWriteCount(),
                        step.getFilterCount(),
                        step.getSkipCount()));
    }
}
