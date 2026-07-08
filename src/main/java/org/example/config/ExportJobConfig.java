package org.example.config;

import org.example.domain.TradeSummary;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.database.JdbcCursorItemReader;
import org.springframework.batch.item.database.builder.JdbcCursorItemReaderBuilder;
import org.springframework.batch.item.file.FlatFileItemWriter;
import org.springframework.batch.item.file.builder.FlatFileItemWriterBuilder;
import org.springframework.batch.item.file.transform.BeanWrapperFieldExtractor;
import org.springframework.batch.item.file.transform.DelimitedLineAggregator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;

/**
 * JOB №2: чтение из ДВУХ таблиц БД (TRADE_RECORD + COUNTRY) -> запись в плоский CSV.
 * <p>
 * Reader выполняет SQL с JOIN и агрегацией (SUM/COUNT) по региону и направлению,
 * writer сериализует результат в CSV-файл с заголовком.
 */
@Configuration
public class ExportJobConfig {

    private static final int CHUNK_SIZE = 100;

    /** JOIN двух таблиц + агрегация: витрина "итоги по региону и направлению". */
    private static final String SUMMARY_SQL = """
            SELECT c.region        AS region,
                   tr.direction    AS direction,
                   SUM(tr.trade_value) AS totalValue,
                   COUNT(*)        AS recordCount
            FROM trade_record tr
            JOIN country c ON tr.country = c.name
            GROUP BY c.region, tr.direction
            ORDER BY c.region, tr.direction
            """;

    private final AppProperties props;

    public ExportJobConfig(AppProperties props) {
        this.props = props;
    }

    /**
     * Reader: курсорное чтение результата JOIN-запроса.
     * DataClassRowMapper сопоставляет колонки (region, direction, totalValue, recordCount)
     * со свойствами TradeSummary по именам.
     */
    @Bean
    public JdbcCursorItemReader<TradeSummary> tradeSummaryReader(DataSource dataSource) {
        return new JdbcCursorItemReaderBuilder<TradeSummary>()
                .name("tradeSummaryReader")
                .dataSource(dataSource)
                .sql(SUMMARY_SQL)
                .rowMapper(new DataClassRowMapper<>(TradeSummary.class))
                .build();
    }

    /**
     * Writer: пишет TradeSummary в CSV. Заголовок добавляем через headerCallback,
     * поля извлекаем рефлексией через BeanWrapperFieldExtractor.
     */
    @Bean
    public FlatFileItemWriter<TradeSummary> tradeSummaryWriter() {
        BeanWrapperFieldExtractor<TradeSummary> fieldExtractor = new BeanWrapperFieldExtractor<>();
        fieldExtractor.setNames(new String[]{"region", "direction", "totalValue", "recordCount"});

        DelimitedLineAggregator<TradeSummary> lineAggregator = new DelimitedLineAggregator<>();
        lineAggregator.setDelimiter(",");
        lineAggregator.setFieldExtractor(fieldExtractor);

        return new FlatFileItemWriterBuilder<TradeSummary>()
                .name("tradeSummaryWriter")
                .resource(new FileSystemResource(props.getOutputFile()))
                .lineAggregator(lineAggregator)
                .headerCallback(writer -> writer.write("region,direction,total_value,record_count"))
                .build();
    }

    /** Шаг экспорта: читаем из БД пачками -> пишем в CSV. Процессор не нужен. */
    @Bean
    public Step exportStep(JobRepository jobRepository,
                           PlatformTransactionManager txManager,
                           JdbcCursorItemReader<TradeSummary> tradeSummaryReader,
                           FlatFileItemWriter<TradeSummary> tradeSummaryWriter) {
        return new StepBuilder("exportStep", jobRepository)
                .<TradeSummary, TradeSummary>chunk(CHUNK_SIZE, txManager)
                .reader(tradeSummaryReader)
                .writer(tradeSummaryWriter)
                .build();
    }

    /** Job экспорта: единственный шаг exportStep. */
    @Bean
    public Job exportJob(JobRepository jobRepository, Step exportStep) {
        return new JobBuilder("exportJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(exportStep)
                .build();
    }
}
