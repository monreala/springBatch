package org.example.tasklet;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Tasklet — простой шаг Spring Batch, выполняющий одно действие целиком
 * (в отличие от chunk-шага "читать/обрабатывать/писать по кусочкам").
 * <p>
 * Задача: после успешного импорта переместить исходный CSV из входной папки
 * в архивную папку {@code processed}, добавив к имени метку времени —
 * чтобы файл не обрабатывался повторно и остался след того, что было загружено.
 */
public class FileMoveTasklet implements Tasklet {

    private static final Logger log = LoggerFactory.getLogger(FileMoveTasklet.class);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final Path source;
    private final Path targetDir;

    public FileMoveTasklet(Path source, Path targetDir) {
        this.source = source;
        this.targetDir = targetDir;
    }

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws IOException {
        if (!Files.exists(source)) {
            // Идемпотентность: если файл уже перемещён (напр., повторный запуск) — не падаем.
            log.warn("Исходный файл не найден, перемещать нечего: {}", source.toAbsolutePath());
            return RepeatStatus.FINISHED;
        }

        Files.createDirectories(targetDir);

        String stamped = STAMP.format(LocalDateTime.now()) + "_" + source.getFileName();
        Path target = targetDir.resolve(stamped);

        Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        log.info("Файл перемещён после импорта: {} -> {}", source.toAbsolutePath(), target.toAbsolutePath());

        return RepeatStatus.FINISHED;
    }
}
