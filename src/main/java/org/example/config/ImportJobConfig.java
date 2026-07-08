package org.example.config;

import org.example.domain.TradeRecord;
import org.example.mapper.TradeRecordFieldSetMapper;
import org.example.processor.ValidationItemProcessor;
import org.example.tasklet.FileMoveTasklet;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.database.JdbcBatchItemWriter;
import org.springframework.batch.item.database.builder.JdbcBatchItemWriterBuilder;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * JOB №1: импорт CSV -> база данных.
 * <p>
 * Состоит из двух шагов:
 *  1) importStep  — chunk-ориентированный: reader(CSV) -> processor(валидация) -> writer(БД);
 *  2) moveFileStep — tasklet: переносит обработанный файл в архивную папку.
 * <p>
 * Каждый бин отвечает ровно за одну вещь (reader/processor/writer/tasklet/step/job),
 * что делает конфигурацию слабосвязанной и лёгкой для тестирования.
 */
@Configuration
public class ImportJobConfig {

    /** Названия колонок CSV — должны совпадать с заголовком файла. */
    private static final String[] CSV_COLUMNS = {
            "Direction", "Year", "Date", "Weekday", "Country",
            "Commodity", "Transport_Mode", "Measure", "Value", "Cumulative"
    };

    private static final int CHUNK_SIZE = 1000;

    private final AppProperties props;

    public ImportJobConfig(AppProperties props) {
        this.props = props;
    }

    /**
     * Reader: читает CSV построчно и через маппер превращает строки в TradeRecord.
     * DelimitedLineTokenizer по умолчанию понимает кавычки, поэтому запятые внутри
     * "Milk, butter and cheese" не ломают разбор на 10 колонок.
     */
    @Bean
    public FlatFileItemReader<TradeRecord> tradeRecordReader() {
        return new FlatFileItemReaderBuilder<TradeRecord>()
                .name("tradeRecordReader")
                .resource(new FileSystemResource(props.getInputFile()))
                .linesToSkip(1) // пропускаем строку-заголовок
                .delimited()
                .names(CSV_COLUMNS)
                .fieldSetMapper(new TradeRecordFieldSetMapper())
                .build();
    }

    /**
     * Writer: пакетная вставка валидных записей в таблицу TRADE_RECORD.
     * Параметры (:direction, :year, ...) берутся из свойств бина TradeRecord.
     */
    @Bean
    public JdbcBatchItemWriter<TradeRecord> tradeRecordWriter(DataSource dataSource) {
        return new JdbcBatchItemWriterBuilder<TradeRecord>()
                .dataSource(dataSource)
                .sql("""
                        INSERT INTO trade_record
                            (direction, trade_year, trade_date, weekday, country,
                             commodity, transport_mode, measure, trade_value, cumulative)
                        VALUES
                            (:direction, :year, :date, :weekday, :country,
                             :commodity, :transportMode, :measure, :value, :cumulative)
                        """)
                .beanMapped() // сопоставляет :имя -> getИмя() у TradeRecord
                .build();
    }

    /** Шаг 1: chunk-обработка CSV -> БД с валидацией по пути. */
    @Bean
    public Step importStep(JobRepository jobRepository,
                           PlatformTransactionManager txManager,
                           FlatFileItemReader<TradeRecord> tradeRecordReader,
                           ValidationItemProcessor validationItemProcessor,
                           JdbcBatchItemWriter<TradeRecord> tradeRecordWriter) {
        return new StepBuilder("importStep", jobRepository)
                .<TradeRecord, TradeRecord>chunk(CHUNK_SIZE, txManager)
                .reader(tradeRecordReader)
                .processor(validationItemProcessor)
                .writer(tradeRecordWriter)
                .build();
    }

    /** Бин tasklet-а: перемещает входной файл в архивную папку. */
    @Bean
    public FileMoveTasklet fileMoveTasklet() {
        Path source = Paths.get(props.getInputFile());
        Path targetDir = Paths.get(props.getProcessedDir());
        return new FileMoveTasklet(source, targetDir);
    }

    /** Шаг 2: tasklet перемещения файла после импорта. */
    @Bean
    public Step moveFileStep(JobRepository jobRepository,
                             PlatformTransactionManager txManager,
                             FileMoveTasklet fileMoveTasklet) {
        return new StepBuilder("moveFileStep", jobRepository)
                .tasklet(fileMoveTasklet, txManager)
                .build();
    }

    /** Собственно Job импорта: importStep -> moveFileStep. */
    @Bean
    public Job importJob(JobRepository jobRepository, Step importStep, Step moveFileStep) {
        return new JobBuilder("importJob", jobRepository)
                .incrementer(new RunIdIncrementer()) // позволяет перезапускать с новыми параметрами
                .start(importStep)
                .next(moveFileStep)
                .build();
    }
}
